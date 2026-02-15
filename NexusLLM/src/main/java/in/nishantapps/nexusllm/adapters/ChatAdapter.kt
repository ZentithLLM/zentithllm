package `in`.nishantapps.nexusllm.adapters

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.cardview.widget.CardView
import androidx.recyclerview.widget.RecyclerView
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.ChatMessage
import io.noties.markwon.AbstractMarkwonPlugin
import io.noties.markwon.Markwon
import io.noties.markwon.core.MarkwonTheme
import io.noties.markwon.ext.tables.TablePlugin
import io.noties.markwon.html.HtmlPlugin
import io.noties.markwon.linkify.LinkifyPlugin
import io.noties.markwon.syntax.Prism4jThemeDarkula
import io.noties.markwon.syntax.SyntaxHighlightPlugin
import io.noties.prism4j.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatAdapter(context: Context?) : RecyclerView.Adapter<ChatAdapter.ChatViewHolder>() {
    private val messages: MutableList<ChatMessage> = ArrayList<ChatMessage>()
    private val inflater: LayoutInflater = LayoutInflater.from(context)
    private var isThinkingEnabled: Boolean = true

    private val markwon: Markwon = Markwon.builder(context!!)
            .usePlugin(HtmlPlugin.create())
            .usePlugin(LinkifyPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(SyntaxHighlightPlugin.create(Prism4j(try {
                val name = "in.nishantapps.nexusllm.utils.AppPrismBundleGrammarLocator"
                Class.forName(name).getDeclaredConstructor().newInstance() as GrammarLocator
            } catch (_: Throwable) {
                object : GrammarLocator {
                    override fun grammar(prism4j: Prism4j, language: String): Prism4j.Grammar? = null
                    override fun languages(): Set<String> = emptySet()
                }
            }), Prism4jThemeDarkula.create()))
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder.codeBlockBackgroundColor(Color.BLACK)
                           .codeBlockTextColor(Color.parseColor("#d4d4d4"))
                }
            })
            .build()

    fun setThinkingEnabled(enabled: Boolean) {
        this.isThinkingEnabled = enabled
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val v: View = inflater.inflate(R.layout.item_chat_message, parent, false)
        return ChatViewHolder(v)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val msg: ChatMessage = messages.get(position)
        val container = holder.messageContainer
        container.removeAllViews()

        // Helper for LayoutParams
        val containerParams = container.getLayoutParams() as LinearLayout.LayoutParams
        val timeParams = holder.timestampText.getLayoutParams() as LinearLayout.LayoutParams

        if (msg.role == ChatMessage.Role.USER) {
            container.gravity = Gravity.END
            containerParams.gravity = Gravity.END

            val textView = TextView(container.context)
            textView.setTextColor(Color.parseColor("#E0E0E0"))
            textView.textSize = 16f
            if (msg.text != null) {
                markwon.setMarkdown(textView, msg.text!!)
            } else {
                textView.text = ""
            }
            container.addView(textView)

            holder.thinkingBox.visibility = View.GONE
            holder.stopThinkingAnimation()
        } else {
            // Assistant Message: Left Aligned, With Thinking Logic
            container.gravity = Gravity.START
            containerParams.gravity = Gravity.START
            timeParams.gravity = Gravity.START

            val fullText: String? = msg.text
            var thinkingContent: String? = null
            var mainContent = fullText ?: ""

            var endIndex = -1
            var hasThinking = false

            if (fullText != null) {
                val startIndex = fullText.indexOf("<think>")
                if (startIndex != -1) {
                    if (isThinkingEnabled) {
                        hasThinking = true
                    }

                    endIndex = fullText.indexOf("</think>")
                    if (endIndex != -1) {
                        // Thinking block is complete
                        thinkingContent = fullText.substring(startIndex + 7, endIndex)
                        // Content before and after the thinking block
                        mainContent = (fullText.substring(0, startIndex) + fullText.substring(endIndex + 8)).trim()
                    } else {
                        // Thinking block is ongoing
                        thinkingContent = fullText.substring(startIndex + 7)
                        mainContent = fullText.substring(0, startIndex).trim()
                    }
                }
            }


            if (hasThinking) {
                holder.thinkingBox.visibility = View.VISIBLE
                val content = thinkingContent ?: ""
                markwon.setMarkdown(holder.thinkingText, content)

                if (endIndex == -1) {
                    holder.startThinkingAnimation(holder.thinkingAnimation)
                } else {
                    holder.stopThinkingAnimation()
                    holder.thinkingAnimation.text = "Thought for ${msg.thinkingDuration / 1000}s"
                }

                if (msg.isThinkingExpanded) {
                    holder.thinkingContainer.visibility = View.VISIBLE
                    holder.thinkingArrow.rotation = 90f
                } else {
                    holder.thinkingContainer.visibility = View.GONE
                    holder.thinkingArrow.rotation = 0f
                }

                holder.thinkingBox.getChildAt(0).setOnClickListener {
                    msg.isThinkingExpanded = !msg.isThinkingExpanded
                    notifyItemChanged(position)
                }
            } else {
                holder.thinkingBox.visibility = View.GONE
            }

            if (!mainContent.isEmpty()) {
                // Parse and split code blocks for mixed content
                 val parts = mainContent.split("```")
                 val filteredParts = parts.filterIndexed { index, part ->
                     if (index % 2 == 0) part.trim().isNotEmpty() else true
                 }

                 // If structure mismatch, rebuild everything
                 if (container.childCount != filteredParts.size) {
                     container.removeAllViews()
                 }
                 var childIndex = 0
                 for (i in parts.indices) {
                     val part = parts[i]
                     val isOddIndex = (i % 2 != 0)
                     val isClosedCode = isOddIndex && (i < parts.size - 1)
                     // Show WebView only if code block is closed AND generation is finished
                     val showWebView = isClosedCode && !msg.isGenerating
                     val isText = !showWebView
                     if (!isOddIndex && part.trim().isEmpty()) continue

                     // Check if valid view generally exists at this index
                     val existingView = if (childIndex < container.childCount) container.getChildAt(childIndex) else null

                     if (isText) {
                         var textToShow = part
                         // If this is an open code block (odd index), wrap it in backticks so Markwon renders it as a code block
                         if (isOddIndex) {
                             textToShow = "```$part"
                             // If it is closed but we are showing as text (because generating), add closing backticks for better rendering
                             if (isClosedCode) {
                                 textToShow += "\n```"
                             }
                         }

                         if (existingView is TextView) {
                             // Update existing TextView
                             // Only setMarkdown if text changed to avoid flicker
                             if (existingView.tag != textToShow) { // Use tag to store raw text for comparison
                                 existingView.setTextColor(Color.parseColor("#E0E0E0"))
                                 existingView.textSize = 16f
                                 markwon.setMarkdown(existingView, textToShow)
                                 existingView.tag = textToShow
                             }
                         } else {
                             // Type mismatch or new view needed
                             if (existingView != null) container.removeViewAt(childIndex)
                             val textView = TextView(container.context)
                             textView.setTextColor(Color.parseColor("#E0E0E0"))
                             textView.textSize = 16f
                             markwon.setMarkdown(textView, textToShow)
                             textView.tag = textToShow
                             container.addView(textView, childIndex)
                         }
                     } else {
                         // CODE PART (Closed block -> WebView)
                         val newlineIndex = part.indexOf('\n')
                         var lang = "javascript"
                         var code = part
                         if (newlineIndex != -1) {
                             lang = part.substring(0, newlineIndex).trim()
                             if (lang.isEmpty()) lang = "text"
                             code = part.substring(newlineIndex + 1)
                         }

                         if (existingView is android.webkit.WebView) {
                             val escapedCode = code.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
                             val escapedLang = lang.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
                             existingView.evaluateJavascript("updateEditor(\"$escapedCode\", \"$escapedLang\", false);", null)
                             val lines = code.split('\n').size
                             val heightDp = (lines * 20) + 50
                             val density = container.context.resources.displayMetrics.density
                             val heightPx = (heightDp * density).toInt()
                             if (existingView.layoutParams.height != heightPx) {
                                 existingView.layoutParams.height = heightPx
                                 existingView.requestLayout()
                             }
                         } else {
                             if (existingView != null) container.removeViewAt(childIndex)

                             val webView = android.webkit.WebView(container.context)
                             val webSettings = webView.getSettings()
                             @SuppressLint("SetJavaScriptEnabled")
                             webSettings.javaScriptEnabled = true
                             webSettings.domStorageEnabled = true
                             webSettings.allowFileAccess = true
                             webSettings.allowContentAccess = true

                             val lines = code.split('\n').size
                             val heightDp = (lines * 20) + 50
                             val density = container.context.resources.displayMetrics.density
                             val heightPx = (heightDp * density).toInt()

                             val layoutParams = LinearLayout.LayoutParams(
                                 LinearLayout.LayoutParams.MATCH_PARENT,
                                 heightPx
                             )
                             layoutParams.setMargins(0, 16, 0, 16)
                             webView.layoutParams = layoutParams

                             webView.setWebViewClient(object : android.webkit.WebViewClient() {
                                 override fun onPageFinished(view: android.webkit.WebView?, url: String?) {
                                     super.onPageFinished(view, url)
                                     val escapedCode = code.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
                                     val escapedLang = lang.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
                                     view?.evaluateJavascript("updateEditor(\"$escapedCode\", \"$escapedLang\", false);", null)
                                 }
                             })
                             webView.loadUrl("file:///android_asset/monaco/index.html")
                             container.addView(webView, childIndex)
                         }
                     }
                     childIndex++
                 }

                 // Remove any excess children
                 while (container.childCount > childIndex) {
                     container.removeViewAt(childIndex)
                 }
            }
        }

        // Apply LayoutParams
        holder.messageContainer.setLayoutParams(containerParams)
        holder.timestampText.setLayoutParams(timeParams)

        holder.timestampText.setText(formatTimestamp(msg.timestamp))
    }

    override fun getItemCount(): Int {
        return messages.size
    }

    fun addMessage(message: ChatMessage) {
        messages.add(message)
        notifyItemInserted(messages.size - 1)
    }

    fun updateMessage(position: Int, message: ChatMessage) {
        if (position >= 0 && position < messages.size) {
            messages.set(position, message)
            notifyItemChanged(position)
        }
    }

    fun getMessage(position: Int): ChatMessage? {
        if (position >= 0 && position < messages.size) {
            return messages.get(position)
        }
        return null
    }

    fun clear() {
        messages.clear()
        notifyDataSetChanged()
    }

    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var messageContainer: LinearLayout
        var timestampText: TextView
        var thinkingBox: LinearLayout
        var thinkingAnimation: TextView
        var thinkingArrow: ImageView
        var thinkingContainer: CardView
        var thinkingText: TextView

        private val handler = Handler(Looper.getMainLooper())
        private var isAnimating = false
        private var animationRunnable: Runnable? = null

        init {
            messageContainer = itemView.findViewById<LinearLayout>(R.id.messageContainer)
            timestampText = itemView.findViewById<TextView>(R.id.messageTimestamp)
            thinkingBox = itemView.findViewById(R.id.thinkingBox)
            thinkingAnimation = itemView.findViewById(R.id.thinking_animation)
            thinkingArrow = itemView.findViewById(R.id.thinking_box_open_close)
            thinkingContainer = itemView.findViewById(R.id.thinking_container)
            thinkingText = itemView.findViewById(R.id.thinking_text)
        }

        fun startThinkingAnimation(textView: TextView) {
            if (isAnimating) return
            isAnimating = true

            animationRunnable = object : Runnable {
                override fun run() {
                    if (!isAnimating) return
                    val dots = "•".repeat(((System.currentTimeMillis() / 500) % 4).toInt())
                    textView.text = "Thinking $dots"
                    handler.postDelayed(this, 500)
                }
            }
            handler.post(animationRunnable!!)
        }

        fun stopThinkingAnimation() {
            isAnimating = false
            animationRunnable?.let { handler.removeCallbacks(it) }
            animationRunnable = null
        }
    }
}

package `in`.nishantapps.nexusllm.adapters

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

class ChatAdapter(context: Context?) : RecyclerView.Adapter<ChatAdapter.MessageViewHolder?>() {
    private val messages: MutableList<ChatMessage> = ArrayList<ChatMessage>()
    private val inflater: LayoutInflater
    private var isThinkingEnabled: Boolean = true

    private val markwon: Markwon

    init {
        this.inflater = LayoutInflater.from(context)

        val grammarLocator = try {
            val name = "in.nishantapps.nexusllm.utils.AppPrismBundleGrammarLocator"
            Class.forName(name).newInstance() as GrammarLocator
        } catch (t: Throwable) {
            object : GrammarLocator {
                override fun grammar(prism4j: Prism4j, language: String): Prism4j.Grammar? = null
                override fun languages(): Set<String> = emptySet()
            }
        }

        val prism4j = Prism4j(grammarLocator)

        markwon = Markwon.builder(context!!)
            .usePlugin(HtmlPlugin.create())
            .usePlugin(LinkifyPlugin.create())
            .usePlugin(TablePlugin.create(context))
            .usePlugin(SyntaxHighlightPlugin.create(prism4j, Prism4jThemeDarkula.create()))
            .usePlugin(object : AbstractMarkwonPlugin() {
                override fun configureTheme(builder: MarkwonTheme.Builder) {
                    builder.codeBlockBackgroundColor(Color.BLACK)
                           .codeBlockTextColor(Color.parseColor("#d4d4d4"))
                }
            })
            .build()
    }

    fun setThinkingEnabled(enabled: Boolean) {
        this.isThinkingEnabled = enabled
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val v: View = inflater.inflate(R.layout.item_chat_message, parent, false)
        return MessageViewHolder(v)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val msg: ChatMessage = messages.get(position)
        val container = holder.messageContainer
        container.removeAllViews()

        // Helper for LayoutParams
        val containerParams = container.getLayoutParams() as LinearLayout.LayoutParams
        val timeParams = holder.timestampText.getLayoutParams() as LinearLayout.LayoutParams

        if (msg.role == ChatMessage.Role.USER) {
            // User Message: Right Aligned, No Thinking Logic
            container.gravity = Gravity.END
            containerParams.gravity = Gravity.END
            timeParams.gravity = Gravity.END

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

                 // Smart View Reuse: Check if structure matches
                 // Note: parts contains empty strings if text starts/ends with code block or double newlines.
                 // We filter empty parts in creation loop, so we must filter here too to match indices.
                 val filteredParts = parts.filterIndexed { index, part ->
                     // Logic mimics creation: text parts (even) are kept if trimmed not empty, code parts (odd) always kept
                     if (index % 2 == 0) part.trim().isNotEmpty() else true
                 }

                 // If structure mismatch, rebuild everything
                 if (container.childCount != filteredParts.size) {
                     container.removeAllViews()
                     filteredParts.forEachIndexed { i, partVal ->
                         // Re-calc original index or just process filtered list knowing context?
                         // Issue: we need to know if it is TEXT or CODE.
                         // filteredParts doesn't preserve strict odd/even property if we removed items.
                         // Better approach: Re-iterate original 'parts' and decide actions.
                     }
                     // Let's stick to full rebuild if count differs or simplifed logic for now
                     container.removeAllViews() // Clear for rebuild
                 }

                 // To implement reuse correctly, we need a consistent mapping.
                 // Let's iterate 'parts' again and match with container children one by one.
                 // If container is empty (cleared or new), we create. If not, we update.

                 var childIndex = 0
                 for (i in parts.indices) {
                     val part = parts[i]
                     val isCode = (i % 2 != 0)
                     val isText = !isCode

                     if (isText && part.trim().isEmpty()) continue // Skip empty text parts

                     // Check if valid view generally exists at this index
                     val existingView = if (childIndex < container.childCount) container.getChildAt(childIndex) else null

                     if (isText) {
                         if (existingView is TextView) {
                             // Update existing TextView
                             // Only setMarkdown if text changed to avoid flicker
                             if (existingView.tag != part) { // Use tag to store raw text for comparison
                                 existingView.setTextColor(Color.parseColor("#E0E0E0"))
                                 existingView.textSize = 16f
                                 markwon.setMarkdown(existingView, part)
                                 existingView.tag = part
                             }
                         } else {
                             // Type mismatch or new view needed
                             if (existingView != null) container.removeViewAt(childIndex)
                             val textView = TextView(container.context)
                             textView.setTextColor(Color.parseColor("#E0E0E0"))
                             textView.textSize = 16f
                             markwon.setMarkdown(textView, part)
                             textView.tag = part
                             container.addView(textView, childIndex)
                         }
                     } else {
                         // CODE PART
                         val newlineIndex = part.indexOf('\n')
                         var lang = "javascript"
                         var code = part
                         if (newlineIndex != -1) {
                             lang = part.substring(0, newlineIndex).trim()
                             if (lang.isEmpty()) lang = "javascript"
                             code = part.substring(newlineIndex + 1)
                         }

                         if (existingView is android.webkit.WebView) {
                             // Update existing WebView
                             val escapedCode = code.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "")
                             // Call updateEditor with append=false (full update) but rely on JS check
                             existingView.evaluateJavascript("updateEditor(\"$escapedCode\", \"$lang\", false);", null)

                             // Update height if lines changed significantly?
                             // Monaco resizes automatically if layout is good, but WebView height is fixed in LayoutParams currently.
                             // We might need to resize WebView container.
                             val lines = code.split('\n').size
                             val heightDp = (lines * 20) + 50
                             val density = container.context.resources.displayMetrics.density
                             val heightPx = (heightDp * density).toInt()

                             if (existingView.layoutParams.height != heightPx) {
                                 existingView.layoutParams.height = heightPx
                                 existingView.requestLayout()
                             }
                         } else {
                             // Create new WebView
                             if (existingView != null) container.removeViewAt(childIndex)

                             val webView = android.webkit.WebView(container.context)
                             val webSettings = webView.getSettings()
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
                                     view?.evaluateJavascript("updateEditor(\"$escapedCode\", \"$lang\", false);", null)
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

    private fun formatTimestamp(timestamp: Long): String {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    class MessageViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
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

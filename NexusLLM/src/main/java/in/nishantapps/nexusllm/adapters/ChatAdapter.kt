package `in`.nishantapps.nexusllm.adapters

import android.content.Context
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatAdapter(context: Context?) : RecyclerView.Adapter<ChatAdapter.MessageViewHolder?>() {
    private val messages: MutableList<ChatMessage> = ArrayList<ChatMessage>()
    private val inflater: LayoutInflater

    init {
        this.inflater = LayoutInflater.from(context)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): MessageViewHolder {
        val v: View = inflater.inflate(R.layout.item_chat_message, parent, false)
        return MessageViewHolder(v)
    }

    override fun onBindViewHolder(holder: MessageViewHolder, position: Int) {
        val msg: ChatMessage = messages.get(position)

        // Helper for LayoutParams
        val params = holder.messageText.getLayoutParams() as LinearLayout.LayoutParams
        val timeParams = holder.timestampText.getLayoutParams() as LinearLayout.LayoutParams

        if (msg.role == ChatMessage.Role.USER) {
            // User Message: Right Aligned, No Thinking Logic
            params.gravity = Gravity.END
            timeParams.gravity = Gravity.END

            holder.messageText.setVisibility(View.VISIBLE)
            holder.messageText.setText(msg.text)

            holder.thinkingBox.visibility = View.GONE
            holder.stopThinkingAnimation()
        } else {
            // Assistant Message: Left Aligned, With Thinking Logic
            params.gravity = Gravity.START
            timeParams.gravity = Gravity.START

            val fullText: String? = msg.text
            var thinkingContent: String? = null
            var mainContent = fullText ?: ""

            var endIndex = -1
            var hasThinking = false

            if (fullText != null) {
                val startIndex = fullText.indexOf("<think>")
                if (startIndex != -1) {
                    hasThinking = true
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
                holder.thinkingText.text = thinkingContent ?: ""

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

            if (mainContent.isEmpty() && hasThinking) {
                holder.messageText.setVisibility(View.GONE)
            } else {
                holder.messageText.setVisibility(View.VISIBLE)
                holder.messageText.setText(mainContent)
            }
        }

        // Apply LayoutParams
        holder.messageText.setLayoutParams(params)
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
        var messageText: TextView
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
            messageText = itemView.findViewById<TextView>(R.id.messageText)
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

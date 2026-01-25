package `in`.nishantapps.nexusllm.adapters

import android.content.Context
import android.view.Gravity
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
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

            // Hide thinking container for user
            if (holder.thinkingContainer != null) {
                holder.thinkingContainer!!.setVisibility(View.GONE)
            }
        } else {
            // Assistant Message: Left Aligned, With Thinking Logic
            params.gravity = Gravity.START
            timeParams.gravity = Gravity.START

            val fullText: String? = msg.text
            var thinkingContent: String? = null
            var mainContent = fullText ?: ""

            if (fullText != null && fullText.startsWith("<think>")) {
                val endIndex = fullText.indexOf("</think>")
                if (endIndex != -1) {
                    // Thinking block is complete
                    thinkingContent = fullText.substring(7, endIndex)
                    mainContent = fullText.substring(endIndex + 8).trim { it <= ' ' }
                } else {
                    // Thinking block is ongoing
                    thinkingContent = fullText.substring(7)
                    mainContent = ""
                }
            }

            if (thinkingContent != null && !thinkingContent.isEmpty()) {
                if (holder.thinkingContainer != null) {
                    holder.thinkingContainer!!.setVisibility(View.VISIBLE)
                }
                holder.thinkingText.setText(thinkingContent)
            } else {
                if (holder.thinkingContainer != null) {
                    holder.thinkingContainer!!.setVisibility(View.GONE)
                }
            }

            if (mainContent.isEmpty() && (thinkingContent != null && !thinkingContent.isEmpty())) {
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
        var thinkingText: TextView
        var timestampText: TextView
        var thinkingContainer: View?

        init {
            messageText = itemView.findViewById<TextView>(R.id.messageText)
            thinkingText = itemView.findViewById<TextView>(R.id.thinkingText)
            timestampText = itemView.findViewById<TextView>(R.id.messageTimestamp)
            thinkingContainer = itemView.findViewById<View?>(R.id.thinkingContainer)
        }
    }
}

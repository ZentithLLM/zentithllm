package `in`.nishantapps.nexusllm.adapters

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.ChatItem
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ChatHistoryAdapter(private val context: Context?, chatItems: MutableList<ChatItem>) :
    RecyclerView.Adapter<ChatHistoryAdapter.ChatViewHolder?>() {
    private var chatItems: MutableList<ChatItem>
    private var onChatClickListener: OnChatClickListener? = null
    private var onChatDeleteListener: OnChatDeleteListener? = null
    private var onChatLongClickListener: OnChatLongClickListener? = null

    interface OnChatClickListener {
        fun onChatClick(chatItem: ChatItem?)
    }

    interface OnChatDeleteListener {
        fun onChatDelete(chatItem: ChatItem?)
    }

    interface OnChatLongClickListener {
        fun onChatLongClick(view: View, chatItem: ChatItem?): Boolean
    }

    init {
        this.chatItems = chatItems
    }

    fun setOnChatClickListener(listener: OnChatClickListener?) {
        this.onChatClickListener = listener
    }

    fun setOnChatDeleteListener(listener: OnChatDeleteListener?) {
        this.onChatDeleteListener = listener
    }

    fun setOnChatLongClickListener(listener: OnChatLongClickListener?) {
        this.onChatLongClickListener = listener
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ChatViewHolder {
        val view: View = LayoutInflater.from(context).inflate(R.layout.chat_item, parent, false)
        return ChatViewHolder(view)
    }

    override fun onBindViewHolder(holder: ChatViewHolder, position: Int) {
        val chatItem: ChatItem = chatItems[position]

        // Set chat title
        val title = chatItem.title
        holder.chatTitle.text = if (title.isNullOrEmpty()) "New Chat" else title

        // Set chat preview
        var preview: String = chatItem.preview ?: ""
        if (preview.length > 50) {
            preview = preview.substring(0, 50) + "..."
        }
        holder.chatPreview.text = if (preview.isEmpty()) "No messages" else preview

        // Set timestamp
        holder.chatTimestamp.text = formatTimestamp(chatItem.timestamp)

        // Set click listeners
        holder.itemView.setOnClickListener {
            onChatClickListener?.onChatClick(chatItem)
        }

        holder.itemView.setOnLongClickListener {
            onChatLongClickListener?.onChatLongClick(it, chatItem) ?: false
        }

        holder.deleteChat.setOnClickListener {
            onChatDeleteListener?.onChatDelete(chatItem)
        }
    }

    override fun getItemCount(): Int {
        return chatItems.size
    }

    private fun formatTimestamp(timestamp: Long): String {
        val now = System.currentTimeMillis()
        val diff = now - timestamp

        // Less than 1 minute
        if (diff < 60000) {
            return "Just now"
        } else if (diff < 3600000) {
            val minutes = diff / 60000
            return minutes.toString() + (if (minutes == 1L) " minute ago" else " minutes ago")
        } else if (diff < 86400000) {
            val hours = diff / 3600000
            return hours.toString() + (if (hours == 1L) " hour ago" else " hours ago")
        } else if (diff < 604800000) {
            val days = diff / 86400000
            return days.toString() + (if (days == 1L) " day ago" else " days ago")
        } else {
            val sdf = SimpleDateFormat("MMM dd, yyyy", Locale.getDefault())
            return sdf.format(Date(timestamp))
        }
    }

    fun updateChatItems(newChatItems: MutableList<ChatItem>) {
        this.chatItems = newChatItems
        notifyDataSetChanged()
    }

    public class ChatViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        var chatTitle: TextView
        var chatTimestamp: TextView
        var chatPreview: TextView
        var deleteChat: ImageView

        init {
            chatTitle = itemView.findViewById<TextView>(R.id.chat_title)
            chatTimestamp = itemView.findViewById<TextView>(R.id.chat_timestamp)
            chatPreview = itemView.findViewById<TextView>(R.id.chat_preview)
            deleteChat = itemView.findViewById<ImageView>(R.id.delete_chat)
        }
    }
}
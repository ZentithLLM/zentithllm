package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.ChatItem;

public class ChatHistoryAdapter extends RecyclerView.Adapter<ChatHistoryAdapter.ChatViewHolder> {
    
    private List<ChatItem> chatItems;
    private Context context;
    private OnChatClickListener onChatClickListener;
    private OnChatDeleteListener onChatDeleteListener;
    
    public interface OnChatClickListener {
        void onChatClick(ChatItem chatItem);
    }
    
    public interface OnChatDeleteListener {
        void onChatDelete(ChatItem chatItem);
    }
    
    public ChatHistoryAdapter(Context context, List<ChatItem> chatItems) {
        this.context = context;
        this.chatItems = chatItems;
    }
    
    public void setOnChatClickListener(OnChatClickListener listener) {
        this.onChatClickListener = listener;
    }
    
    public void setOnChatDeleteListener(OnChatDeleteListener listener) {
        this.onChatDeleteListener = listener;
    }
    
    @NonNull
    @Override
    public ChatViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.chat_item, parent, false);
        return new ChatViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ChatViewHolder holder, int position) {
        ChatItem chatItem = chatItems.get(position);
        
        // Set chat title
        holder.chatTitle.setText(chatItem.getTitle().isEmpty() ? "New Chat" : chatItem.getTitle());
        
        // Set chat preview
        String preview = chatItem.getPreview();
        if (preview.length() > 50) {
            preview = preview.substring(0, 50) + "...";
        }
        holder.chatPreview.setText(preview.isEmpty() ? "No messages" : preview);
        
        // Set timestamp
        holder.chatTimestamp.setText(formatTimestamp(chatItem.getTimestamp()));
        
        // Set click listeners
        holder.itemView.setOnClickListener(v -> {
            if (onChatClickListener != null) {
                onChatClickListener.onChatClick(chatItem);
            }
        });
        
        holder.deleteChat.setOnClickListener(v -> {
            if (onChatDeleteListener != null) {
                onChatDeleteListener.onChatDelete(chatItem);
            }
        });
    }
    
    @Override
    public int getItemCount() {
        return chatItems.size();
    }
    
    private String formatTimestamp(long timestamp) {
        long now = System.currentTimeMillis();
        long diff = now - timestamp;
        
        // Less than 1 minute
        if (diff < 60000) {
            return "Just now";
        }
        // Less than 1 hour
        else if (diff < 3600000) {
            long minutes = diff / 60000;
            return minutes + (minutes == 1 ? " minute ago" : " minutes ago");
        }
        // Less than 1 day
        else if (diff < 86400000) {
            long hours = diff / 3600000;
            return hours + (hours == 1 ? " hour ago" : " hours ago");
        }
        // Less than 1 week
        else if (diff < 604800000) {
            long days = diff / 86400000;
            return days + (days == 1 ? " day ago" : " days ago");
        }
        // Older than a week
        else {
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.getDefault());
            return sdf.format(new Date(timestamp));
        }
    }
    
    public void updateChatItems(List<ChatItem> newChatItems) {
        this.chatItems = newChatItems;
        notifyDataSetChanged();
    }
    
    static class ChatViewHolder extends RecyclerView.ViewHolder {
        TextView chatTitle;
        TextView chatTimestamp;
        TextView chatPreview;
        ImageView deleteChat;
        
        ChatViewHolder(View itemView) {
            super(itemView);
            chatTitle = itemView.findViewById(R.id.chat_title);
            chatTimestamp = itemView.findViewById(R.id.chat_timestamp);
            chatPreview = itemView.findViewById(R.id.chat_preview);
            deleteChat = itemView.findViewById(R.id.delete_chat);
        }
    }
}
package in.nishantapps.llama_feature.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import in.nishantapps.llama_feature.R;
import in.nishantapps.llama_feature.models.ChatMessage;

public class ChatAdapter extends RecyclerView.Adapter<ChatAdapter.MessageViewHolder> {

    private final List<ChatMessage> messages = new ArrayList<>();
    private final LayoutInflater inflater;

    public ChatAdapter(Context context) {
        this.inflater = LayoutInflater.from(context);
    }

    @NonNull
    @Override
    public MessageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = inflater.inflate(R.layout.item_chat_msg, parent, false);
        return new MessageViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull MessageViewHolder holder, int position) {
        ChatMessage msg = messages.get(position);
        holder.messageText.setText(msg.getText());
        holder.timestampText.setText(formatTimestamp(msg.getTimestamp()));

        if (holder.loadingIndicator != null) {
            if (msg.isLoading()) {
                holder.loadingIndicator.setVisibility(View.VISIBLE);
                holder.messageText.setVisibility(View.GONE);
            } else {
                holder.loadingIndicator.setVisibility(View.GONE);
                holder.messageText.setVisibility(View.VISIBLE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void addMessage(ChatMessage message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public void updateMessage(int position, ChatMessage message) {
        if (position >= 0 && position < messages.size()) {
            messages.set(position, message);
            notifyItemChanged(position);
        }
    }

    public ChatMessage getMessage(int position) {
        if (position >= 0 && position < messages.size()) {
            return messages.get(position);
        }
        return null;
    }

    private String formatTimestamp(long timestamp) {
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    static class MessageViewHolder extends RecyclerView.ViewHolder {
        TextView messageText;
        TextView timestampText;
        View loadingIndicator;

        MessageViewHolder(@NonNull View itemView) {
            super(itemView);
            messageText = itemView.findViewById(R.id.messageText);
            timestampText = itemView.findViewById(R.id.messageTimestamp);
            loadingIndicator = itemView.findViewById(R.id.loadingIndicator);
        }
    }
}

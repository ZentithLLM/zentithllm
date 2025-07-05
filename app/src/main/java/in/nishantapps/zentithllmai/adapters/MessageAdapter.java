package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.DiffUtil;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.ResponseOptionsBottomSheet;
import in.nishantapps.zentithllmai.models.Message;
import io.noties.markwon.Markwon;
import pl.droidsonroids.gif.GifImageView;

/**
 * Optimized MessageAdapter with improved performance and memory efficiency
 */
public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private List<Message> messages;
    private static final int TYPE_USER = 0;
    private static final int TYPE_AI = 1;

    private final Context context;
    private final Markwon markwon;
    private static final Pattern THINK_PATTERN = Pattern.compile("<think>(.*?)</think>", Pattern.DOTALL);
    
    // Interface listeners
    private OnRegenerateListener regenerateListener;
    private OnReadAloudListener readAloudListener;

    // Cache for ViewHolders to reduce findViewById calls
    private static final int VIEW_HOLDER_CACHE_SIZE = 10;

    public interface OnRegenerateListener {
        void onRegenerate(int position);
    }

    public interface OnReadAloudListener {
        void onReadAloud(String text);
    }

    public MessageAdapter(Context context, List<Message> messages) {
        this.context = context;
        this.messages = messages;
        this.markwon = Markwon.create(context);
        setHasStableIds(true); // Enable stable IDs for better performance
    }

    public void setOnRegenerateListener(OnRegenerateListener listener) {
        this.regenerateListener = listener;
    }

    public void setOnReadAloudListener(OnReadAloudListener listener) {
        this.readAloudListener = listener;
    }

    @Override
    public long getItemId(int position) {
        // Use message hash as stable ID
        return messages.get(position).hashCode();
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isUser() ? TYPE_USER : TYPE_AI;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        
        if (viewType == TYPE_USER) {
            View view = inflater.inflate(R.layout.usermessage, parent, false);
            return new UserViewHolder(view);
        } else {
            View view = inflater.inflate(R.layout.airesponse, parent, false);
            return new AIViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg = messages.get(position);

        if (holder instanceof UserViewHolder) {
            bindUserMessage((UserViewHolder) holder, msg);
        } else if (holder instanceof AIViewHolder) {
            bindAIMessage((AIViewHolder) holder, msg, position);
        }
    }

    /**
     * Optimized user message binding
     */
    private void bindUserMessage(UserViewHolder holder, Message message) {
        holder.usermessage.setText(message.getText());
    }

    /**
     * Optimized AI message binding with reduced complexity
     */
    private void bindAIMessage(AIViewHolder holder, Message msg, int position) {
        // Reset visibility states efficiently
        resetAIViewHolderState(holder);

        // Handle empty message state (show dot animation)
        if (msg.getText().isEmpty() && msg.getThinkingText().isEmpty()) {
            holder.dotAnimation.setVisibility(View.VISIBLE);
            return;
        }

        holder.dotAnimation.setVisibility(View.GONE);

        // Handle thinking text
        if (!msg.getThinkingText().isEmpty()) {
            holder.thinkingText.setVisibility(View.VISIBLE);
            holder.thinkingText.setText(msg.getThinkingText());
        }

        // Handle main AI response text
        if (!msg.getText().isEmpty()) {
            setupAIResponseText(holder, msg, position);
            setupResponseMetrics(holder, msg);
        }

        setupStatsToggle(holder, msg, position);
    }

    /**
     * Efficiently reset AI ViewHolder state
     */
    private void resetAIViewHolderState(AIViewHolder holder) {
        holder.dotAnimation.setVisibility(View.GONE);
        holder.responseContainer.setVisibility(View.GONE);
        holder.thinkingText.setVisibility(View.GONE);
        holder.totalResponseTime.setVisibility(View.GONE);
        holder.statsToggleContainer.setVisibility(View.GONE);
        holder.statsContainer.setVisibility(View.GONE);
        holder.streamLoader.setVisibility(View.GONE);
    }

    /**
     * Setup AI response text with optimized rendering
     */
    private void setupAIResponseText(AIViewHolder holder, Message msg, int position) {
        holder.responseContainer.setVisibility(View.VISIBLE);
        holder.textAI.setVisibility(View.VISIBLE);
        
        // Use markwon for markdown rendering
        markwon.setMarkdown(holder.textAI, msg.getText());

        // Set long press listener only once to avoid multiple listeners
        holder.textAI.setOnLongClickListener(v -> {
            showResponseOptions(msg.getText(), position);
            return true;
        });
    }

    /**
     * Setup response metrics display
     */
    private void setupResponseMetrics(AIViewHolder holder, Message msg) {
        if (msg.getResponseTime() > 0) {
            holder.totalResponseTime.setVisibility(View.VISIBLE);
            holder.totalResponseTime.setText(String.format("%.1f s", msg.getResponseTime() / 1000.0));
            holder.statsToggleContainer.setVisibility(View.VISIBLE);

            // Update detailed stats if they exist
            if (msg.getFirstTokenTime() > 0) {
                updateDetailedStats(holder, msg);
            }
        } else {
            holder.streamLoader.setVisibility(View.VISIBLE); // Show loader when streaming
        }
    }

    /**
     * Update detailed performance statistics
     */
    private void updateDetailedStats(AIViewHolder holder, Message msg) {
        holder.firstTokenTime.setText(String.format("%.2f sec", msg.getFirstTokenTime()));
        holder.prefillSpeed.setText(String.format("%.2f ", msg.getPrefillSpeed()));
        holder.decodeSpeed.setText(String.format("%.2f ", msg.getDecodeSpeed()));
        holder.latency.setText(String.format(" %.2f ", msg.getLatency()));
        
        Log.d("MessageAdapter", String.format("Stats - First Token: %.2f, Prefill: %.2f, Decode: %.2f, Latency: %.2f",
                msg.getFirstTokenTime(), msg.getPrefillSpeed(), msg.getDecodeSpeed(), msg.getLatency()));
    }

    /**
     * Setup stats toggle functionality
     */
    private void setupStatsToggle(AIViewHolder holder, Message msg, int position) {
        holder.statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);
        
        // Set click listener only once to avoid multiple listeners
        holder.hideStatsButton.setOnClickListener(v -> {
            msg.setShowStats(!msg.isShowStats());
            holder.statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);
            // Only notify for this specific item to avoid unnecessary redraws
            notifyItemChanged(position, "stats_toggle");
        });
    }

    /**
     * Show response options bottom sheet
     */
    private void showResponseOptions(String text, int position) {
        ResponseOptionsBottomSheet bottomSheet = ResponseOptionsBottomSheet.newInstance(text);
        
        bottomSheet.setOnRegenerateListener(() -> {
            if (regenerateListener != null) {
                regenerateListener.onRegenerate(position);
            }
        });
        
        bottomSheet.setOnReadAloudListener(() -> {
            if (readAloudListener != null) {
                readAloudListener.onReadAloud(text);
            }
        });
        
        bottomSheet.show(((AppCompatActivity) context).getSupportFragmentManager(), "response_options");
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    /**
     * Optimized method to add message with animation
     */
    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    /**
     * Optimized AI message update with partial payload
     */
    public void updateAIMessage(int position, String newTextWithThinking, long responseTime, 
                               double firstTokenTime, double prefillSpeed, double decodeSpeed, 
                               double latency, boolean done) {
        if (position >= 0 && position < messages.size()) {
            Message message = messages.get(position);
            
            // Parse thinking text
            String thinkingText = "";
            String mainText = newTextWithThinking;

            Matcher matcher = THINK_PATTERN.matcher(newTextWithThinking);
            if (matcher.find()) {
                thinkingText = matcher.group(1).trim();
                mainText = newTextWithThinking.replace(matcher.group(0), "").trim();
            }

            // Update message data
            message.setText(mainText);
            message.setThinkingText(thinkingText);
            message.setResponseTime(responseTime);
            message.setFirstTokenTime(firstTokenTime);
            message.setPrefillSpeed(prefillSpeed);
            message.setDecodeSpeed(decodeSpeed);
            message.setLatency(latency);
            message.setDone(done);

            // Use partial update payload for better performance
            notifyItemChanged(position, "content_update");
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
        } else {
            // Handle partial updates for better performance
            for (Object payload : payloads) {
                if ("content_update".equals(payload) && holder instanceof AIViewHolder) {
                    Message msg = messages.get(position);
                    updateAIMessageContent((AIViewHolder) holder, msg);
                } else if ("stats_toggle".equals(payload) && holder instanceof AIViewHolder) {
                    Message msg = messages.get(position);
                    ((AIViewHolder) holder).statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);
                }
            }
        }
    }

    /**
     * Partial update for AI message content only
     */
    private void updateAIMessageContent(AIViewHolder holder, Message msg) {
        if (!msg.getText().isEmpty()) {
            markwon.setMarkdown(holder.textAI, msg.getText());
        }
        
        if (!msg.getThinkingText().isEmpty()) {
            holder.thinkingText.setText(msg.getThinkingText());
        }
        
        setupResponseMetrics(holder, msg);
    }

    /**
     * Update messages list using DiffUtil for better performance
     */
    public void updateMessages(List<Message> newMessages) {
        MessageDiffCallback diffCallback = new MessageDiffCallback(this.messages, newMessages);
        DiffUtil.DiffResult diffResult = DiffUtil.calculateDiff(diffCallback);
        
        this.messages = newMessages;
        diffResult.dispatchUpdatesTo(this);
    }

    /**
     * DiffUtil callback for efficient list updates
     */
    private static class MessageDiffCallback extends DiffUtil.Callback {
        private final List<Message> oldList;
        private final List<Message> newList;

        public MessageDiffCallback(List<Message> oldList, List<Message> newList) {
            this.oldList = oldList;
            this.newList = newList;
        }

        @Override
        public int getOldListSize() {
            return oldList.size();
        }

        @Override
        public int getNewListSize() {
            return newList.size();
        }

        @Override
        public boolean areItemsTheSame(int oldItemPosition, int newItemPosition) {
            return oldList.get(oldItemPosition).equals(newList.get(newItemPosition));
        }

        @Override
        public boolean areContentsTheSame(int oldItemPosition, int newItemPosition) {
            Message oldMessage = oldList.get(oldItemPosition);
            Message newMessage = newList.get(newItemPosition);
            return oldMessage.getText().equals(newMessage.getText()) &&
                   oldMessage.getResponseTime() == newMessage.getResponseTime();
        }
    }

    // Optimized ViewHolder classes
    static class UserViewHolder extends RecyclerView.ViewHolder {
        final TextView usermessage;

        UserViewHolder(View itemView) {
            super(itemView);
            usermessage = itemView.findViewById(R.id.usermessage);
        }
    }

    static class AIViewHolder extends RecyclerView.ViewHolder {
        final TextView textAI;
        final GifImageView dotAnimation;
        final ProgressBar streamLoader;
        final LinearLayout responseContainer;
        final TextView totalResponseTime;
        final CardView hideStatsButton;
        final CardView statsToggleContainer;
        final CardView statsContainer;
        final TextView firstTokenTime;
        final TextView prefillSpeed;
        final TextView decodeSpeed;
        final TextView latency;
        final TextView thinkingText;

        AIViewHolder(View itemView) {
            super(itemView);
            textAI = itemView.findViewById(R.id.airesponse);
            dotAnimation = itemView.findViewById(R.id.dotAnimation);
            streamLoader = itemView.findViewById(R.id.streamLoader);
            responseContainer = itemView.findViewById(R.id.responseContainer);
            totalResponseTime = itemView.findViewById(R.id.totalResponseTime);
            hideStatsButton = itemView.findViewById(R.id.hideStatsButton);
            statsToggleContainer = itemView.findViewById(R.id.statsToggleContainer);
            statsContainer = itemView.findViewById(R.id.statsContainer);
            firstTokenTime = itemView.findViewById(R.id.firstTokenTime);
            prefillSpeed = itemView.findViewById(R.id.prefillSpeed);
            decodeSpeed = itemView.findViewById(R.id.decodeSpeed);
            latency = itemView.findViewById(R.id.latency);
            thinkingText = itemView.findViewById(R.id.thinkingText);
        }
    }
}

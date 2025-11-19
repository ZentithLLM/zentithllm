package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.content.res.Resources;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.loadingindicator.LoadingIndicator;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.activities.MainActivity;
import in.nishantapps.zentithllmai.extras.ResponseOptionsBottomSheet;
import in.nishantapps.zentithllmai.models.Message;
import in.nishantapps.zentithllmai.theme.ThemeManager;
import in.nishantapps.zentithllmai.models.YouTubeVideo;
import in.nishantapps.zentithllmai.adapters.YouTubeVideoAdapter;
import in.nishantapps.zentithllmai.utils.LanguageUtils;
import io.noties.markwon.Markwon;
import pl.droidsonroids.gif.GifImageView;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private List<Message> messages;
    private static final int TYPE_USER = 0;
    private static final int TYPE_AI = 1;
    public static final String PAYLOAD_TEXT_UPDATE = "PAYLOAD_TEXT_UPDATE";

    private Context context;
    private Markwon markwon;
    private ThemeManager themeManager;
    private static final Pattern THINK_PATTERN = Pattern.compile("<think>(.*?)</think>", Pattern.DOTALL);
    private OnRegenerateListener regenerateListener;
    private OnReadAloudListener readAloudListener;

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
        this.themeManager = ThemeManager.getInstance(context);
    }

    public void setOnRegenerateListener(OnRegenerateListener listener) {
        this.regenerateListener = listener;
    }

    public void setOnReadAloudListener(OnReadAloudListener listener) {
        this.readAloudListener = listener;
    }

    @Override
    public int getItemViewType(int position) {
        return messages.get(position).isUser() ? TYPE_USER : TYPE_AI;
    }

    @NonNull
    @Override
    public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        if (viewType == TYPE_USER) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.usermessage, parent, false);
            UserViewHolder holder = new UserViewHolder(view);
            applyThemeToUserMessage(holder);
            return holder;
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.airesponse, parent, false);
            AIViewHolder holder = new AIViewHolder(view);
            applyThemeToAIMessage(holder);
            return holder;
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg = messages.get(position);

        if (holder instanceof UserViewHolder) {
            ((UserViewHolder) holder).usermessage.post(() -> {
                int screenWidth = Resources.getSystem().getDisplayMetrics().widthPixels;
                int maxWidth = (int) (0.6 * screenWidth);
                ((UserViewHolder) holder).usermessage.setMaxWidth(maxWidth);
            });
            ((UserViewHolder) holder).usermessage.setText(msg.getText());
            // Handle image attachment
            UserViewHolder uvh = (UserViewHolder) holder;
            if (msg.getImageUri() != null && !msg.getImageUri().isEmpty()) {
                try {
                    uvh.userAttachments.setVisibility(View.VISIBLE);
                    uvh.userAttachmentImage.setImageURI(android.net.Uri.parse(msg.getImageUri()));
                } catch (Exception e) {
                    Log.e("MessageAdapter", "Failed to load image uri: " + msg.getImageUri(), e);
                    uvh.userAttachments.setVisibility(View.GONE);
                }
            } else {
                uvh.userAttachments.setVisibility(View.GONE);
            }

        } else if (holder instanceof AIViewHolder) {
            AIViewHolder aiHolder = (AIViewHolder) holder;
            String cautionText = LanguageUtils.getTranslation(
                    context,
                    "chat_screen[0].response[0].response_caution_text"
            );
        if(cautionText != null && !cautionText.isEmpty()) aiHolder.aiDisclaimer.setText(cautionText);

        boolean hasYouTubeVideos = msg.getYoutubeVideos() != null && !msg.getYoutubeVideos().isEmpty();
        boolean isLoadingYouTube = msg.isLoadingYouTubeResults();
        boolean isInitialLoading = msg.getText().isEmpty() && msg.getThinkingText().isEmpty()
            && !isLoadingYouTube && !hasYouTubeVideos;
        boolean hasThinkingText = !msg.getThinkingText().isEmpty();
        boolean hasMainText = !msg.getText().isEmpty();
        boolean isResponseComplete = msg.getResponseTime() > 0;

        aiHolder.dotAnimation.setVisibility((isInitialLoading || isLoadingYouTube) ? View.VISIBLE : View.GONE);
            if (!isInitialLoading && hasThinkingText) { // Show thinking text only if not in initial loading
                aiHolder.thinkingText.setText(msg.getThinkingText());
                aiHolder.thinkingText.setVisibility(View.VISIBLE);
            } else {
                aiHolder.thinkingText.setVisibility(View.GONE);
            }

            // Manage main response container and its contents
            if (hasMainText || isLoadingYouTube || hasYouTubeVideos) {
                aiHolder.responseContainer.setVisibility(View.VISIBLE);

                if (hasYouTubeVideos) {
                    // Show app icon layout for YouTube results
                    aiHolder.appIconLayout.setVisibility(View.VISIBLE);
                    aiHolder.textAI.setVisibility(View.VISIBLE);
                    aiHolder.youtubeRecyclerView.setVisibility(View.VISIBLE);
                    
                    // Hide loading indicator and set background color when results are shown
                    if (aiHolder.iconProgress != null) {
                        aiHolder.iconProgress.setVisibility(View.GONE);
                    }
                    if (aiHolder.iconBg != null) {
                        aiHolder.iconBg.setCardBackgroundColor(context.getResources().getColor(R.color.textarea_bg));
                    }

                    String keyword = msg.getYoutubeSearchKeyword();
                    String headerText = msg.getText().isEmpty() ? "" : msg.getText();
                    if (!headerText.isEmpty()) {
                        markwon.setMarkdown(aiHolder.textAI, headerText);
                        aiHolder.textAI.setAlpha(1f);
                    } else {
                        aiHolder.textAI.setText("");
                        aiHolder.textAI.setAlpha(0f);
                    }

                    aiHolder.youtubeRecyclerView.setLayoutManager(new LinearLayoutManager(context));
                    YouTubeVideoAdapter youtubeAdapter = new YouTubeVideoAdapter(context, msg.getYoutubeVideos());
                    youtubeAdapter.setEnableAnimations(true);
                    aiHolder.youtubeRecyclerView.setAdapter(youtubeAdapter);
                    
                    // Trigger animation for YouTube items
                    aiHolder.youtubeRecyclerView.post(() -> animateYouTubeItemsInRecyclerView(aiHolder.youtubeRecyclerView));
                } else if (isLoadingYouTube) {
                    // Show app icon layout while loading YouTube results
                    aiHolder.appIconLayout.setVisibility(View.VISIBLE);
                    aiHolder.textAI.setVisibility(View.GONE);
                    aiHolder.youtubeRecyclerView.setVisibility(View.GONE);
                    
                    // Show loading indicator and keep background transparent while loading
                    if (aiHolder.iconProgress != null) {
                        aiHolder.iconProgress.setVisibility(View.VISIBLE);
                    }
                    if (aiHolder.iconBg != null) {
                        aiHolder.iconBg.setCardBackgroundColor(android.graphics.Color.TRANSPARENT);
                    }
                } else {
                    // Normal text response
                    aiHolder.appIconLayout.setVisibility(View.GONE);
                    aiHolder.textAI.setVisibility(View.VISIBLE);
                    aiHolder.youtubeRecyclerView.setVisibility(View.GONE);
                    markwon.setMarkdown(aiHolder.textAI, msg.getText());
                }

                aiHolder.textAI.setOnLongClickListener(v -> {
                    ResponseOptionsBottomSheet bottomSheet = ResponseOptionsBottomSheet.newInstance(msg.getText());
                    bottomSheet.setOnRegenerateListener(() -> {
                        if (regenerateListener != null) {
                            // Use holder.getAdapterPosition() to get current position safely
                            int currentPosition = holder.getAdapterPosition();
                            if (currentPosition != RecyclerView.NO_POSITION) {
                                regenerateListener.onRegenerate(currentPosition);
                            }
                        }
                    });
                    bottomSheet.setOnReadAloudListener(() -> {
                        if (readAloudListener != null) {
                            readAloudListener.onReadAloud(msg.getText());
                        }
                    });
                    bottomSheet.show(((AppCompatActivity) context).getSupportFragmentManager(), "response_options");
                    return true;
                });

                if (isResponseComplete) {
                    // Response is complete, show stats summary, hide loader
                    aiHolder.totalResponseTime.setText(String.format("%.1f s", msg.getResponseTime() / 1000.0));
                    aiHolder.totalResponseTime.setVisibility(View.VISIBLE);

                    aiHolder.statsToggleContainer.setVisibility(View.VISIBLE);
                    aiHolder.statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);

                    if (msg.isShowStats() && msg.getFirstTokenTime() > 0) {
                        aiHolder.firstTokenTime.setText(String.format("%.2f sec", msg.getFirstTokenTime()));
                        aiHolder.prefillSpeed.setText(String.format("%.2f t/s", msg.getPrefillSpeed()));
                        aiHolder.decodeSpeed.setText(String.format("%.2f t/s", msg.getDecodeSpeed()));
                        aiHolder.latency.setText(String.format("%.2f ms", msg.getLatency()));
                        Log.d("Dta","First Token Time: " + msg.getFirstTokenTime() + ", Prefill Speed: " + msg.getPrefillSpeed() + ", Decode Speed: " + msg.getDecodeSpeed() + ", Latency: " + msg.getLatency());
                    } else if (!msg.isShowStats() || msg.getFirstTokenTime() <= 0) {
                        // Clear stats text if not shown or not available, to prevent stale data
                        aiHolder.firstTokenTime.setText("");
                        aiHolder.prefillSpeed.setText("");
                        aiHolder.decodeSpeed.setText("");
                        aiHolder.latency.setText("");
                    }

                    aiHolder.streamLoader.setVisibility(View.GONE);
                } else {
                    // Response is streaming or hasn\'t fully processed, show loader, hide stats summary
                    aiHolder.totalResponseTime.setVisibility(View.GONE);
                    aiHolder.statsToggleContainer.setVisibility(View.GONE);
                    aiHolder.statsContainer.setVisibility(View.GONE);
                    aiHolder.streamLoader.setVisibility(View.VISIBLE);
                }
            } else {
                // No main text (could be initial loading, or just thinking text, or cleared state)
                aiHolder.responseContainer.setVisibility(View.GONE);
                aiHolder.textAI.setVisibility(View.GONE); // textAI is likely inside responseContainer

                // Hide all elements that depend on main text or completed response
                aiHolder.totalResponseTime.setVisibility(View.GONE);
                aiHolder.statsToggleContainer.setVisibility(View.GONE);
                aiHolder.statsContainer.setVisibility(View.GONE);
                aiHolder.streamLoader.setVisibility(View.GONE); // Ensure loader is hidden if no main text
            }

            // Manage hide/show stats button listener
            // Ensure this button is only visible when appropriate (e.g., when statsToggleContainer is visible)
            aiHolder.hideStatsButton.setVisibility(aiHolder.statsToggleContainer.getVisibility());
            aiHolder.hideStatsButton.setOnClickListener(v -> {
                msg.setShowStats(!msg.isShowStats());
                // Use holder.getAdapterPosition() to get current position safely
                int currentPosition = holder.getAdapterPosition();
                if (currentPosition != RecyclerView.NO_POSITION) {
                    notifyItemChanged(currentPosition);
                }
            });
        }
    }

    @Override
    public int getItemCount() {
        return messages.size();
    }

    public void addMessage(Message message) {
        messages.add(message);
        notifyItemInserted(messages.size() - 1);
    }

    public void updateAIMessage(int position, String newTextWithThinking, long responseTime, double firstTokenTime, double prefillSpeed, double decodeSpeed, double latency, boolean done) {
        if (position >= 0 && position < messages.size()) {
            Message msg = messages.get(position);
            String oldText = msg.getText();
            String oldThinkingText = msg.getThinkingText();
            boolean wasDone = msg.isDone();

            String thinkingText = "";
            String mainText = newTextWithThinking;

            Matcher matcher = THINK_PATTERN.matcher(newTextWithThinking);
            if (matcher.find()) {
                thinkingText = matcher.group(1).trim();
                mainText = newTextWithThinking.replace(matcher.group(0), "").trim();
            }

            msg.setText(mainText);
            msg.setThinkingText(thinkingText);
            msg.setResponseTime(responseTime);
            msg.setFirstTokenTime(firstTokenTime);
            msg.setPrefillSpeed(prefillSpeed);
            msg.setDecodeSpeed(decodeSpeed);
            msg.setLatency(latency);
            msg.setDone(done);

            // Determine if this is a minor text update or a more significant state change
            boolean significantChange = done != wasDone || // Response completion status changed
                    (oldText.isEmpty() && !mainText.isEmpty()) || // Main text just appeared
                    (!oldThinkingText.isEmpty() && thinkingText.isEmpty()); // Thinking text just disappeared

            if (significantChange) {
                notifyItemChanged(position);
            } else {
                notifyItemChanged(position, PAYLOAD_TEXT_UPDATE);
            }
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.isEmpty()) {
            super.onBindViewHolder(holder, position, payloads);
            return;
        }

        // Handle partial updates more efficiently
        if (holder instanceof AIViewHolder && payloads.contains(PAYLOAD_TEXT_UPDATE)) {
            AIViewHolder aiHolder = (AIViewHolder) holder;
            Message msg = messages.get(position);

            // Only update the text content without triggering full layout changes
            if (!msg.getText().isEmpty()) {
                // Use efficient text update that minimizes layout jiggle
                String currentText = aiHolder.textAI.getText().toString();
                if (!currentText.equals(msg.getText())) {
                    // Update text without triggering layout changes
                    markwon.setMarkdown(aiHolder.textAI, msg.getText());
                }
            }

            // Update thinking text efficiently with minimal layout changes
            String currentThinking = aiHolder.thinkingText.getText().toString();
            if (!currentThinking.equals(msg.getThinkingText())) {
                if (!msg.getThinkingText().isEmpty()) {
                    aiHolder.thinkingText.setText(msg.getThinkingText());
                    if (aiHolder.thinkingText.getVisibility() != View.VISIBLE) {
                        aiHolder.thinkingText.setVisibility(View.VISIBLE);
                    }
                } else if (aiHolder.thinkingText.getVisibility() == View.VISIBLE) {
                    aiHolder.thinkingText.setVisibility(View.GONE);
                }
            }

            return;
        }

        super.onBindViewHolder(holder, position, payloads);
    }

    /**
     * Apply theme to user message ViewHolder
     */
    private void applyThemeToUserMessage(UserViewHolder holder) {
        // Theme temporarily disabled
        return;
        
        /*
        if (themeManager != null && themeManager.getCurrentTheme() != null) {
            try {
                // Apply theme to user message text
                holder.usermessage.setTextColor(themeManager.getColorFromTheme("text"));
                
                // Make background transparent
                View itemView = holder.itemView;
                if (itemView instanceof CardView) {
                    CardView cardView = (CardView) itemView;
                    cardView.setCardBackgroundColor(android.graphics.Color.TRANSPARENT);
                    cardView.setRadius(themeManager.getCurrentTheme().isRoundedCorners() ? 16f : 4f);
                } else {
                    // Apply transparent background to the itemView itself
                    itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                }
                
            } catch (Exception e) {
                Log.e("MessageAdapter", "Error applying theme to user message", e);
            }
        }
        */
    }

    /**
     * Apply theme to AI message ViewHolder
     */
    private void applyThemeToAIMessage(AIViewHolder holder) {
        // Theme temporarily disabled
        return;
        
        /*
        if (themeManager != null && themeManager.getCurrentTheme() != null) {
            try {
                // Apply theme to AI response text
                holder.textAI.setTextColor(themeManager.getColorFromTheme("text"));
                holder.aiDisclaimer.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                holder.thinkingText.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                
                // Apply theme to stats text views
                holder.totalResponseTime.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                holder.firstTokenTime.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                holder.prefillSpeed.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                holder.decodeSpeed.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                holder.latency.setTextColor(themeManager.getColorFromTheme("textSecondary"));
                
                // Apply theme to card views
                holder.hideStatsButton.setCardBackgroundColor(themeManager.getColorFromTheme("accent"));
                holder.hideStatsButton.setRadius(themeManager.getCurrentTheme().isRoundedCorners() ? 12f : 4f);
                
                holder.statsToggleContainer.setCardBackgroundColor(themeManager.getColorFromTheme("surface"));
                holder.statsToggleContainer.setRadius(themeManager.getCurrentTheme().isRoundedCorners() ? 12f : 4f);
                
                holder.statsContainer.setCardBackgroundColor(themeManager.getColorFromTheme("surface"));
                holder.statsContainer.setRadius(themeManager.getCurrentTheme().isRoundedCorners() ? 12f : 4f);
                
                // Apply theme to containers - make transparent
                holder.responseContainer.setBackgroundColor(android.graphics.Color.TRANSPARENT);

                // Make the root item view background transparent
                View itemView = holder.itemView;
                if (itemView instanceof CardView) {
                    CardView cardView = (CardView) itemView;
                    cardView.setCardBackgroundColor(android.graphics.Color.TRANSPARENT);
                    cardView.setRadius(themeManager.getCurrentTheme().isRoundedCorners() ? 16f : 4f);
                } else {
                    itemView.setBackgroundColor(android.graphics.Color.TRANSPARENT);
                }
                
                // Apply theme to progress indicators
                if (holder.streamLoader != null) {
                    holder.streamLoader.getIndeterminateDrawable().setColorFilter(
                        themeManager.getColorFromTheme("accent"), 
                        android.graphics.PorterDuff.Mode.SRC_IN
                    );
                }
                
            } catch (Exception e) {
                Log.e("MessageAdapter", "Error applying theme to AI message", e);
            }
        }
        */
    }

    /**
     * Refresh themes for all visible items
     */
    public void refreshThemes() {
        // Theme temporarily disabled - just refresh data
        notifyDataSetChanged();
    }

    /**
     * Animate YouTube items appearing one by one with fade-in animation
     * @param messagePosition Position of the message containing YouTube items
     */
    public void animateYouTubeItemsAtPosition(int messagePosition) {
        notifyItemChanged(messagePosition);
    }

    /**
     * Animate YouTube items in a RecyclerView one by one with fade-in
     */
    private void animateYouTubeItemsInRecyclerView(RecyclerView recyclerView) {
        if (recyclerView == null || recyclerView.getAdapter() == null) return;
        
        int itemCount = recyclerView.getAdapter().getItemCount();
        android.os.Handler handler = new android.os.Handler();
        
        for (int i = 0; i < itemCount; i++) {
            final int position = i;
            final long delay = i * 150; // 150ms delay between each item
            
            handler.postDelayed(() -> {
                RecyclerView.ViewHolder itemHolder = recyclerView.findViewHolderForAdapterPosition(position);
                if (itemHolder != null) {
                    View itemView = itemHolder.itemView;
                    itemView.setAlpha(0f);
                    itemView.setVisibility(View.VISIBLE);
                    itemView.animate()
                        .alpha(1f)
                        .setDuration(300)
                        .start();
                }
            }, delay);
        }
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView usermessage;
        CardView userAttachments;
        ImageView userAttachmentImage;

        UserViewHolder(View itemView) {
            super(itemView);
            usermessage = itemView.findViewById(R.id.usermessage);
            userAttachments = itemView.findViewById(R.id.user_attachments);
            userAttachmentImage = itemView.findViewById(R.id.user_attachment_image);
        }
    }

    static class AIViewHolder extends RecyclerView.ViewHolder {
        TextView textAI, aiDisclaimer;
        GifImageView dotAnimation;
        ProgressBar streamLoader;
        LinearLayout responseContainer;
        TextView totalResponseTime;
        CardView hideStatsButton;
        CardView statsToggleContainer;
        CardView statsContainer;
        TextView firstTokenTime;
        TextView prefillSpeed;
        TextView decodeSpeed;
        TextView latency;
        TextView thinkingText;
        RecyclerView youtubeRecyclerView;
        androidx.constraintlayout.widget.ConstraintLayout appIconLayout;
        LoadingIndicator iconProgress;
        CardView iconBg;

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
            aiDisclaimer = itemView.findViewById(R.id.aiDisclaimer);
            youtubeRecyclerView = itemView.findViewById(R.id.list_recyclerview);
            appIconLayout = itemView.findViewById(R.id.app_icon);
            iconProgress = itemView.findViewById(R.id.icon_progress);
            iconBg = itemView.findViewById(R.id.icon_bg);
        }
    }
}


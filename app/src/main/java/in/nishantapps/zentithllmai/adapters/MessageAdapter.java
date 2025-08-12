package in.nishantapps.zentithllmai.adapters;

import static android.content.ContentValues.TAG;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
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
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.ResponseOptionsBottomSheet;
import in.nishantapps.zentithllmai.models.Message;
import io.noties.markwon.Markwon;
import pl.droidsonroids.gif.GifImageView;

public class MessageAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {

    private List<Message> messages;
    private static final int TYPE_USER = 0;
    private static final int TYPE_AI = 1;

    private Context context;
    private Markwon markwon;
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
        setHasStableIds(true);
    }

    @Override
    public long getItemId(int position) {
        Message message = messages.get(position);
        return message.getId();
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
            return new UserViewHolder(view);
        } else {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.airesponse, parent, false);
            return new AIViewHolder(view);
        }
    }

    @Override
    public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
        Message msg = messages.get(position);

        if (holder instanceof UserViewHolder) {
            ((UserViewHolder) holder).usermessage.setText(msg.getText());
        } else if (holder instanceof AIViewHolder) {
            AIViewHolder aiHolder = (AIViewHolder) holder;

            if (holder.isRecyclable()) {
                aiHolder.stopTyping();
                aiHolder.textAI.setText("");
                aiHolder.textAI.setVisibility(View.GONE);
            }

            boolean hasMainText = !msg.getText().isEmpty();
            boolean hasThinkingText = !msg.getThinkingText().isEmpty();
            boolean isMessageDone = msg.isDone();

            if (hasThinkingText) {
                aiHolder.thinkingText.setText(msg.getThinkingText());
                aiHolder.thinkingText.setVisibility(View.VISIBLE);
            } else {
                aiHolder.thinkingText.setVisibility(View.GONE);
            }

            if (hasMainText) {
                aiHolder.dotAnimation.setVisibility(View.GONE);
                aiHolder.responseContainer.setVisibility(View.VISIBLE);

                if (!msg.isAnimationComplete() || !msg.getLastAnimatedText().equals(msg.getText())) {
                    aiHolder.animateText(msg.getText(), markwon, msg);
                } else {
                    markwon.setMarkdown(aiHolder.textAI, msg.getText());
                    aiHolder.textAI.setVisibility(View.VISIBLE);
                }
            } else {
                aiHolder.animateText(null, markwon, msg);
                aiHolder.responseContainer.setVisibility(View.GONE);

                if (isMessageDone) {
                    aiHolder.dotAnimation.setVisibility(View.GONE);
                    aiHolder.streamLoader.setVisibility(View.GONE);
                } else {
                    if (hasThinkingText) {
                        aiHolder.dotAnimation.setVisibility(View.GONE);
                        aiHolder.streamLoader.setVisibility(View.VISIBLE);
                    } else {
                        aiHolder.dotAnimation.setVisibility(View.VISIBLE);
                        aiHolder.streamLoader.setVisibility(View.GONE);
                    }
                }
            }

            if (hasMainText && isMessageDone && msg.getResponseTime() > 0) {
                aiHolder.totalResponseTime.setVisibility(View.VISIBLE);
                aiHolder.totalResponseTime.setText(String.format("%.1f s", msg.getResponseTime() / 1000.0));
                aiHolder.statsToggleContainer.setVisibility(View.VISIBLE);
                aiHolder.statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);

                if (msg.getFirstTokenTime() > 0) {
                    aiHolder.firstTokenTime.setText(String.format("%.2f sec", msg.getFirstTokenTime()));
                    aiHolder.prefillSpeed.setText(String.format("%.2f ", msg.getPrefillSpeed()));
                    aiHolder.decodeSpeed.setText(String.format("%.2f ", msg.getDecodeSpeed()));
                    aiHolder.latency.setText(String.format(" %.2f ", msg.getLatency()));
                }
                aiHolder.textAI.setOnLongClickListener(v -> {
                    ResponseOptionsBottomSheet bottomSheet = ResponseOptionsBottomSheet.newInstance(msg.getText());
                    bottomSheet.setOnRegenerateListener(() -> {
                        if (regenerateListener != null) {
                            regenerateListener.onRegenerate(holder.getBindingAdapterPosition());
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
            } else {
                aiHolder.totalResponseTime.setVisibility(View.GONE);
                aiHolder.statsToggleContainer.setVisibility(View.GONE);
                aiHolder.statsContainer.setVisibility(View.GONE);
                if (hasMainText) {
                    aiHolder.textAI.setOnLongClickListener(v -> {
                        ResponseOptionsBottomSheet bottomSheet = ResponseOptionsBottomSheet.newInstance(msg.getText());
                        bottomSheet.setOnRegenerateListener(() -> {
                            if (regenerateListener != null) {
                                regenerateListener.onRegenerate(holder.getBindingAdapterPosition());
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
                } else {
                    aiHolder.textAI.setOnLongClickListener(null);
                }
            }

            aiHolder.hideStatsButton.setOnClickListener(v -> {
                msg.setShowStats(!msg.isShowStats());
                notifyItemChanged(holder.getBindingAdapterPosition());
            });
        }
    }

    @Override
    public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder instanceof AIViewHolder) {
            ((AIViewHolder) holder).stopTyping();
            ((AIViewHolder) holder).textAI.setText("");
            ((AIViewHolder) holder).textAI.setVisibility(View.GONE);
            ((AIViewHolder) holder).thinkingText.setText("");
            ((AIViewHolder) holder).thinkingText.setVisibility(View.GONE);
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
            String thinkingText = "";
            String mainText = newTextWithThinking;

            Matcher matcher = THINK_PATTERN.matcher(newTextWithThinking);
            if (matcher.find()) {
                thinkingText = matcher.group(1).trim();
                mainText = newTextWithThinking.replace(matcher.group(0), "").trim();
            }

            Message currentMessage = messages.get(position);
            currentMessage.setText(mainText);
            currentMessage.setThinkingText(thinkingText);
            currentMessage.setResponseTime(responseTime);
            currentMessage.setFirstTokenTime(firstTokenTime);
            currentMessage.setPrefillSpeed(prefillSpeed);
            currentMessage.setDecodeSpeed(decodeSpeed);
            currentMessage.setLatency(latency);
            currentMessage.setDone(done);
            notifyItemChanged(position);
        }
    }

    static class UserViewHolder extends RecyclerView.ViewHolder {
        TextView usermessage;

        UserViewHolder(View itemView) {
            super(itemView);
            usermessage = itemView.findViewById(R.id.usermessage);
        }
    }

    static class AIViewHolder extends RecyclerView.ViewHolder {
        TextView textAI;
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

        private Handler animationHandler = new Handler(Looper.getMainLooper());
        private Runnable typingRunnable;
        private int currentCharIndex;
        private static final long CHARACTER_DELAY = 30;
        private Markwon localMarkwonInstance;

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

        public void animateText(final String newText, Markwon markwon, Message message) {
            // Cancel any old animation
            stopTyping();

            // If nothing new or animation already done, just set the text instantly
            if (newText == null || newText.isEmpty()) {
                message.setLastAnimatedText(null);
                message.setAnimationComplete(false);
                textAI.setText("");
                textAI.setVisibility(View.GONE);
                return;
            }

            // Prevent restarting animation if already completed with same text
            if (message.isAnimationComplete() && newText.equals(message.getLastAnimatedText())) {
                textAI.setVisibility(View.VISIBLE);
                markwon.setMarkdown(textAI, newText);
                return;
            }

            message.setLastAnimatedText(newText);
            message.setAnimationComplete(false);
            currentCharIndex = 0;
            localMarkwonInstance = markwon;

            textAI.setText("");
            textAI.setVisibility(View.VISIBLE);

            typingRunnable = new Runnable() {
                @Override
                public void run() {
                    if (currentCharIndex < newText.length()) {
                        String partialText = newText.substring(0, currentCharIndex + 1);
                        if (localMarkwonInstance != null) {
                            localMarkwonInstance.setMarkdown(textAI, partialText);
                        } else {
                            textAI.setText(partialText);
                        }
                        currentCharIndex++;
                        animationHandler.postDelayed(this, CHARACTER_DELAY);
                    } else {
                        // Final render
                        if (localMarkwonInstance != null) {
                            localMarkwonInstance.setMarkdown(textAI, newText);
                        }
                        message.setAnimationComplete(true);
                        typingRunnable = null;
                    }
                }
            };
            animationHandler.postDelayed(typingRunnable, CHARACTER_DELAY);
        }

        public void stopTyping() {
            if (typingRunnable != null) {
                animationHandler.removeCallbacksAndMessages(null);
                typingRunnable = null;
            }
        }

    }
}

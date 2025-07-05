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
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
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

            // Handle empty message state (show dot animation)
            if (msg.getText().isEmpty() && msg.getThinkingText().isEmpty()) {
                aiHolder.dotAnimation.setVisibility(View.VISIBLE);
                aiHolder.responseContainer.setVisibility(View.GONE);
                aiHolder.thinkingText.setVisibility(View.GONE);
                aiHolder.totalResponseTime.setVisibility(View.GONE);
                aiHolder.statsToggleContainer.setVisibility(View.GONE);
                aiHolder.statsContainer.setVisibility(View.GONE);
                aiHolder.streamLoader.setVisibility(View.GONE);
            } else {
                aiHolder.dotAnimation.setVisibility(View.GONE);

                // Handle thinking text
                if (!msg.getThinkingText().isEmpty()) {
                    aiHolder.thinkingText.setVisibility(View.VISIBLE);
                    aiHolder.thinkingText.setText(msg.getThinkingText());
                } else {
                    aiHolder.thinkingText.setVisibility(View.GONE);
                }

                // Handle main AI response text
                if (!msg.getText().isEmpty()) {
                    aiHolder.responseContainer.setVisibility(View.VISIBLE);
                    aiHolder.textAI.setVisibility(View.VISIBLE);
                    markwon.setMarkdown(aiHolder.textAI, msg.getText());

                    // Add long press listener for the AI response
                    aiHolder.textAI.setOnLongClickListener(v -> {
                        ResponseOptionsBottomSheet bottomSheet = ResponseOptionsBottomSheet.newInstance(msg.getText());
                        bottomSheet.setOnRegenerateListener(() -> {
                            if (regenerateListener != null) {
                                regenerateListener.onRegenerate(position);
                            }
                        });
                        // Add a listener for 'Read Aloud'
                        bottomSheet.setOnReadAloudListener(() -> {
                            if (readAloudListener != null) {
                                readAloudListener.onReadAloud(msg.getText());
                            }
                        });
                        bottomSheet.show(((AppCompatActivity) context).getSupportFragmentManager(), "response_options");
                        return true;
                    });

                    // Show response time and stats only when we have the full response
                    if (msg.getResponseTime() > 0) {
                        aiHolder.totalResponseTime.setVisibility(View.VISIBLE);
                        aiHolder.totalResponseTime.setText(String.format("%.1f s", msg.getResponseTime() / 1000.0));
                        aiHolder.statsToggleContainer.setVisibility(View.VISIBLE);

                        // Set stats container visibility based on the Message object's state
                        aiHolder.statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);

                        if (msg.getFirstTokenTime() > 0) {
                            aiHolder.firstTokenTime.setText(String.format("%.2f sec", msg.getFirstTokenTime()));
                            aiHolder.prefillSpeed.setText(String.format("%.2f ", msg.getPrefillSpeed()));
                            aiHolder.decodeSpeed.setText(String.format("%.2f ", msg.getDecodeSpeed()));
                            aiHolder.latency.setText(String.format(" %.2f ", msg.getLatency()));
                            Log.d("Dta","First Token Time: " + msg.getFirstTokenTime() + ", Prefill Speed: " + msg.getPrefillSpeed() + ", Decode Speed: " + msg.getDecodeSpeed() + ", Latency: " + msg.getLatency());
                        }
                    } else {
                        aiHolder.totalResponseTime.setVisibility(View.GONE);
                        aiHolder.statsToggleContainer.setVisibility(View.GONE);
                        aiHolder.statsContainer.setVisibility(View.GONE);
                        aiHolder.streamLoader.setVisibility(View.VISIBLE); // Show loader when streaming
                    }
                } else {
                    aiHolder.responseContainer.setVisibility(View.GONE);
                    aiHolder.textAI.setVisibility(View.GONE);
                    aiHolder.totalResponseTime.setVisibility(View.GONE);
                    aiHolder.statsToggleContainer.setVisibility(View.GONE);
                    aiHolder.statsContainer.setVisibility(View.GONE);
                }

                aiHolder.hideStatsButton.setOnClickListener(v -> {
                    // Toggle the showStats state in the Message object
                    msg.setShowStats(!msg.isShowStats());
                    // Update the UI based on the new state
                    aiHolder.statsContainer.setVisibility(msg.isShowStats() ? View.VISIBLE : View.GONE);
                    // Notify adapter to rebind this specific item to ensure layout updates smoothly
                    notifyItemChanged(position);
                });
            }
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

            messages.get(position).setText(mainText);
            messages.get(position).setThinkingText(thinkingText);
            messages.get(position).setResponseTime(responseTime);
            messages.get(position).setFirstTokenTime(firstTokenTime);
            messages.get(position).setPrefillSpeed(prefillSpeed);
            messages.get(position).setDecodeSpeed(decodeSpeed);
            messages.get(position).setLatency(latency);
            messages.get(position).setDone(done);
            // Do not change showStats here, it should be controlled by user interaction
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

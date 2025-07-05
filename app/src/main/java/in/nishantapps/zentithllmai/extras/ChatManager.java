package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import android.provider.Settings;
import android.util.Log;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession;
import com.google.mediapipe.tasks.genai.llminference.ProgressListener;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

import in.nishantapps.zentithllmai.models.Message;

/**
 * Manages chat operations including message generation, help system, and Firebase integration.
 * This class separates chat logic from UI concerns.
 */
public class ChatManager {
    private static final String TAG = "ChatManager";
    
    private final Context context;
    private final ModelManager modelManager;
    private final AtomicBoolean isGenerating = new AtomicBoolean(false);
    
    // Help system variables
    private boolean helpConnected = false;
    private String helpSessionCode = null;
    private String deviceId = null;
    private DatabaseReference helpSessionRef = null;
    private ValueEventListener helpChatListener = null;
    
    public interface ChatResponseListener {
        void onPartialResponse(String partialText, boolean isDone);
        void onResponseComplete(String fullText, long responseTime, double firstTokenTime, 
                               double prefillSpeed, double decodeSpeed, double latency);
        void onError(String error);
    }
    
    public interface HelpSystemListener {
        void onHelpSessionConnected(String sessionCode);
        void onHelpSessionDisconnected();
        void onHelpMessageReceived(String message);
    }
    
    public ChatManager(Context context) {
        this.context = context;
        this.modelManager = ModelManager.getInstance(context);
        this.deviceId = Settings.Secure.getString(context.getContentResolver(), Settings.Secure.ANDROID_ID);
    }
    
    /**
     * Generates a response to user input
     */
    public void generateResponse(String userInput, ChatResponseListener listener) {
        if (isGenerating.get()) {
            listener.onError("Please wait for the current response to complete");
            return;
        }
        
        if (!modelManager.isModelReady()) {
            listener.onError("Model not ready yet");
            return;
        }
        
        // Handle help system
        if (helpConnected && helpSessionCode != null && deviceId != null) {
            sendHelpMessage(userInput);
        }
        
        // Special commands
        if (userInput.equalsIgnoreCase("help")) {
            // Handle help command - this would trigger help dialog in UI
            listener.onError("help_command");
            return;
        }
        
        if (userInput.equalsIgnoreCase("gradient")) {
            // Handle gradient command - this would trigger glyph effect
            listener.onError("gradient_command");
            return;
        }
        
        generateLLMResponse(userInput, listener);
    }
    
    /**
     * Generates LLM response using session
     */
    private void generateLLMResponse(String userInput, ChatResponseListener listener) {
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            isGenerating.set(true);
            long startTime = System.currentTimeMillis();
            final long[] firstTokenReceivedTimestamp = {0};
            
            try (LlmInferenceSession session = modelManager.createSession()) {
                session.addQueryChunk(userInput);
                session.generateResponseAsync(new ProgressListener<String>() {
                    final StringBuilder streamBuilder = new StringBuilder();
                    
                    @Override
                    public void run(String partialResult, boolean done) {
                        AppLogger.getInstance().log("Received partial result: " + partialResult);
                        streamBuilder.append(partialResult);

                        if (firstTokenReceivedTimestamp[0] == 0 && !partialResult.isEmpty()) {
                            firstTokenReceivedTimestamp[0] = System.currentTimeMillis();
                        }

                        // Calculate metrics
                        long responseTimeMs = System.currentTimeMillis() - startTime;
                        double firstTokenTimeSec = (firstTokenReceivedTimestamp[0] != 0) ? 
                            (firstTokenReceivedTimestamp[0] - startTime) / 1000.0 : 0.0;

                        double totalTokens = streamBuilder.toString().split("\\s+").length;
                        double prefillSpeed = (firstTokenReceivedTimestamp[0] != 0) ? 1.0 / firstTokenTimeSec : 0.0;
                        double decodeSpeed = (totalTokens > 1) ? 
                            (totalTokens - 1) / ((responseTimeMs / 1000.0) - firstTokenTimeSec) : 0.0;
                        double latency = firstTokenTimeSec;

                        listener.onPartialResponse(streamBuilder.toString(), done);
                        
                        if (done) {
                            isGenerating.set(false);
                            listener.onResponseComplete(streamBuilder.toString(), responseTimeMs, 
                                firstTokenTimeSec, prefillSpeed, decodeSpeed, latency);
                        }
                    }
                });
            } catch (Exception e) {
                isGenerating.set(false);
                Log.e(TAG, "Error generating response", e);
                listener.onError("Error generating response: " + e.getMessage());
            }
        });
    }
    
    /**
     * Regenerates response for a given message
     */
    public void regenerateResponse(String originalPrompt, ChatResponseListener listener) {
        if (isGenerating.get()) {
            listener.onError("Please wait for the current response to complete");
            return;
        }
        
        generateLLMResponse(originalPrompt, listener);
    }
    
    /**
     * Connects to help session
     */
    public void connectToHelpSession(String sessionCode, HelpSystemListener listener) {
        if (deviceId == null) {
            listener.onHelpSessionDisconnected();
            return;
        }
        
        this.helpSessionCode = sessionCode;
        helpSessionRef = FirebaseDatabase.getInstance().getReference()
                .child("sessions").child(sessionCode)
                .child("devices").child(deviceId);
        
        // Listen for admin responses
        helpChatListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.child("admin_messages").exists()) {
                    for (DataSnapshot msgSnapshot : snapshot.child("admin_messages").getChildren()) {
                        String message = msgSnapshot.child("text").getValue(String.class);
                        if (message != null) {
                            listener.onHelpMessageReceived(message);
                        }
                    }
                }
            }
            
            @Override
            public void onCancelled(DatabaseError error) {
                Log.e(TAG, "Help session cancelled", error.toException());
                disconnectFromHelpSession();
                listener.onHelpSessionDisconnected();
            }
        };
        
        helpSessionRef.addValueEventListener(helpChatListener);
        helpConnected = true;
        listener.onHelpSessionConnected(sessionCode);
    }
    
    /**
     * Sends message to help system
     */
    private void sendHelpMessage(String message) {
        if (helpSessionRef != null) {
            DatabaseReference userMsgRef = helpSessionRef.child("user_messages").push();
            Map<String, Object> msg = new HashMap<>();
            msg.put("from", "user");
            msg.put("text", message);
            msg.put("timestamp", System.currentTimeMillis());
            userMsgRef.setValue(msg);
        }
    }
    
    /**
     * Disconnects from help session
     */
    public void disconnectFromHelpSession() {
        if (helpChatListener != null && helpSessionRef != null) {
            helpSessionRef.removeEventListener(helpChatListener);
        }
        helpConnected = false;
        helpSessionCode = null;
        helpSessionRef = null;
        helpChatListener = null;
    }
    
    /**
     * Gets the last user prompt for a given AI response
     */
    public String getLastUserPromptForResponse(String aiResponse) {
        // This would need to be implemented based on message history
        // For now, return empty string
        return "";
    }
    
    // Getters
    public boolean isGenerating() { return isGenerating.get(); }
    public boolean isHelpConnected() { return helpConnected; }
    public String getHelpSessionCode() { return helpSessionCode; }
    
    /**
     * Cleanup resources
     */
    public void cleanup() {
        disconnectFromHelpSession();
        isGenerating.set(false);
    }
}
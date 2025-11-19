package in.nishantapps.zentithllmai.managers;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.ImageView;
import android.widget.Toast;

import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession;
import com.google.mediapipe.tasks.genai.llminference.ProgressListener;

import java.util.concurrent.atomic.AtomicBoolean;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.extras.AppStartupInitializer;
import in.nishantapps.zentithllmai.extras.Llama;
import in.nishantapps.zentithllmai.models.Message;

/**
 * Handles all inference operations for both MediaPipe and llama.cpp models
 */
public class InferenceHandler {
    private final Context context;
    private final ModelManager modelManager;
    
    private boolean isGenerating = false;
    private AtomicBoolean stopRequested = new AtomicBoolean(false);
    private LlmInferenceSession currentSession = null;
    
    private InferenceCallback callback;
    private ImageView askButton;
    
    public interface InferenceCallback {
        void onInferenceStart();
        void onInferenceProgress(int aiMessageIndex, String currentText, long responseTimeMs, 
                                double firstTokenTimeSec, double prefillSpeed, double decodeSpeed, 
                                double latency, boolean done);
        void onInferenceComplete();
        void onInferenceError(String error);
    }
    
    public InferenceHandler(Context context, ModelManager modelManager) {
        this.context = context;
        this.modelManager = modelManager;
    }
    
    public void setCallback(InferenceCallback callback) {
        this.callback = callback;
    }
    
    public void setAskButton(ImageView askButton) {
        this.askButton = askButton;
    }
    
    /**
     * Handles inference using the appropriate model type
     */
    public void handleInference(String chatHistory, Message aiMessage, long startTime) {
        if (!modelManager.isModelReady()) {
            if (callback != null) {
                callback.onInferenceError("Model not ready");
            }
            return;
        }
        
        // Change ask button to stop icon
        if (askButton != null) {
            new Handler(Looper.getMainLooper()).post(() -> {
                askButton.setImageResource(R.drawable.baseline_stop_circle_24);
                AppLogger.getInstance().log("Ask button icon changed to stop");
            });
        }
        
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            isGenerating = true;
            stopRequested.set(false);
            
            if (callback != null) {
                callback.onInferenceStart();
            }
            
            if (modelManager.isUsingLlamaCpp()) {
                // Use LLama.cpp for GGUF models
                handleLlamaCppInference(chatHistory, aiMessage, startTime);
            } else {
                // Use MediaPipe LLM for .task models
                handleMediaPipeInference(chatHistory, aiMessage, startTime);
            }
        });
    }
    
    /**
     * Handles inference using MediaPipe LLM for .task models
     */
    private void handleMediaPipeInference(String chatHistory, Message aiMessage, long startTime) {
        final long[] firstTokenReceivedTimestamp = {0};
        
        try (LlmInferenceSession session = LlmInferenceSession.createFromOptions(
                modelManager.getLlmInference(), 
                modelManager.getSessionOptions())) {
            currentSession = session;
            session.addQueryChunk(chatHistory);

            session.generateResponseAsync(new ProgressListener<String>() {
                final StringBuilder streamBuilder = new StringBuilder();
                @Override
                public void run(String partialResult, boolean done) {
                    // Check if stop was requested
                    if (stopRequested.get()) {
                        return;
                    }
                    
                    AppLogger.getInstance().log("MediaPipe received partial result: " + partialResult);
                    streamBuilder.append(partialResult);

                    if (firstTokenReceivedTimestamp[0] == 0 && !partialResult.isEmpty()) {
                        firstTokenReceivedTimestamp[0] = System.currentTimeMillis();
                    }

                    long responseTimeMs = System.currentTimeMillis() - startTime;
                    double firstTokenTimeSec = (firstTokenReceivedTimestamp[0] != 0) ? 
                        (firstTokenReceivedTimestamp[0] - startTime) / 1000.0 : 0.0;

                    double totalTokens = streamBuilder.toString().split("\\s+").length;
                    double prefillSpeed = (firstTokenReceivedTimestamp[0] != 0) ? 1.0 / firstTokenTimeSec : 0.0;
                    double decodeSpeed = (totalTokens > 1) ? 
                        (totalTokens - 1) / ((responseTimeMs / 1000.0) - firstTokenTimeSec) : 0.0;
                    double latency = firstTokenTimeSec;

                    if (callback != null) {
                        // Find the message index (would need to be passed or tracked)
                        callback.onInferenceProgress(-1, streamBuilder.toString(), responseTimeMs, 
                            firstTokenTimeSec, prefillSpeed, decodeSpeed, latency, done);
                    }
                    
                    if (done || stopRequested.get()) {
                        finishInference();
                    }
                }
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("Error in MediaPipe inference: " + e.getMessage());
            isGenerating = false;
            e.printStackTrace();
            
            if (callback != null) {
                callback.onInferenceError("Error generating response: " + e.getMessage());
            }
            
            resetAskButton();
        }
    }
    
    /**
     * Handles inference using LLama.cpp for .gguf models
     */
    private void handleLlamaCppInference(String chatHistory, Message aiMessage, long startTime) {
        final long[] firstTokenReceivedTimestamp = {0};
        final long[] lastTokenReceivedTimestamp = {0};
        final StringBuilder streamBuilder = new StringBuilder();
        final int[] tokenCount = {0};
        final boolean[] inferenceCompleted = {false};
        
        AppLogger.getInstance().log("=== LLama.cpp Inference Starting ===");
        AppLogger.getInstance().log("Chat history length: " + chatHistory.length() + " characters");
        
        Llama llamaInstance = modelManager.getLlamaCppInstance();
        
        // Double-check model state
        boolean modelStateOk = false;
        try {
            modelStateOk = llamaInstance.isModelLoaded();
            AppLogger.getInstance().log("Model state verification: " + modelStateOk);
        } catch (Exception e) {
            AppLogger.getInstance().log("Model state check failed: " + e.getMessage());
            modelStateOk = modelManager.isModelReady() && modelManager.isUsingLlamaCpp();
        }
        
        if (!modelStateOk) {
            AppLogger.getInstance().log("ERROR: LLama.cpp model not in loaded state");
            if (callback != null) {
                callback.onInferenceError("Model not properly loaded. Please try reloading the model.");
            }
            return;
        }
        
        try {
            llamaInstance.send(chatHistory, true, token -> {
                long tokenReceiveTime = System.currentTimeMillis();
                tokenCount[0]++;
                
                if (stopRequested.get()) {
                    AppLogger.getInstance().log("Stop requested, aborting inference at token " + tokenCount[0]);
                    inferenceCompleted[0] = true;
                    return;
                }
                
                // Record first token time
                if (firstTokenReceivedTimestamp[0] == 0) {
                    firstTokenReceivedTimestamp[0] = tokenReceiveTime;
                    long timeToFirstToken = tokenReceiveTime - startTime;
                    AppLogger.getInstance().log("FIRST TOKEN received after " + timeToFirstToken + "ms");
                }
                
                lastTokenReceivedTimestamp[0] = tokenReceiveTime;
                streamBuilder.append(token);
                
                // Calculate stats
                long totalTime = tokenReceiveTime - startTime;
                double tokensPerSecond = tokenCount[0] > 0 ? (tokenCount[0] * 1000.0) / totalTime : 0;
                
                if (callback != null) {
                    callback.onInferenceProgress(-1, streamBuilder.toString(), totalTime, 
                        (firstTokenReceivedTimestamp[0] - startTime) / 1000.0, 
                        0, tokensPerSecond, 0, false);
                }
                
                // Check for end tokens
                if (token.trim().isEmpty() || token.equals("</s>") || token.equals("<|endoftext|>")) {
                    AppLogger.getInstance().log("End token detected - inference complete");
                    inferenceCompleted[0] = true;
                    finishInference();
                }
            });
            
        } catch (Exception e) {
            inferenceCompleted[0] = true;
            AppLogger.getInstance().log("=== LLama.cpp Inference Error ===");
            AppLogger.getInstance().log("Error message: " + e.getMessage());
            e.printStackTrace();
            
            isGenerating = false;
            if (callback != null) {
                callback.onInferenceError("Error generating response with LLama.cpp: " + e.getMessage());
            }
            resetAskButton();
        }
    }
    
    /**
     * Stops the current response generation
     */
    public void stopCurrentGeneration() {
        AppLogger.getInstance().log("stopCurrentGeneration called");
        stopRequested.set(true);
        isGenerating = false;
        
        // Stop llama.cpp if it's being used
        if (modelManager.isUsingLlamaCpp()) {
            AppLogger.getInstance().log("Stopped GGUF model generation");
        }
        
        // Close current MediaPipe session if it exists
        if (currentSession != null) {
            try {
                currentSession.close();
                currentSession = null;
                AppLogger.getInstance().log("Closed MediaPipe LLM session");
            } catch (Exception e) {
                AppLogger.getInstance().log("Error closing MediaPipe session: " + e.getMessage());
            }
        }
        
        resetAskButton();
        
        // Show feedback to user
        new Handler(Looper.getMainLooper()).post(() -> {
            Toast.makeText(context, "Response generation stopped", Toast.LENGTH_SHORT).show();
        });
        
        AppLogger.getInstance().log("Response generation stopped by user");
    }
    
    /**
     * Common method to finish inference for both model types
     */
    private void finishInference() {
        isGenerating = false;
        currentSession = null;
        
        if (callback != null) {
            callback.onInferenceComplete();
        }
        
        resetAskButton();
    }
    
    private void resetAskButton() {
        if (askButton != null) {
            new Handler(Looper.getMainLooper()).post(() -> {
                askButton.setImageResource(android.R.drawable.ic_menu_send);
                AppLogger.getInstance().log("Ask button icon reset to send");
            });
        }
    }
    
    public boolean isGenerating() {
        return isGenerating;
    }
}

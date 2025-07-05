package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import com.google.mediapipe.tasks.genai.llminference.LlmInference.LlmInferenceOptions;
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession;
import com.google.mediapipe.tasks.genai.llminference.ProgressListener;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.util.concurrent.CompletableFuture;


/**
 * Manages LLM model operations including loading, configuration, and session management.
 * This class encapsulates all model-related functionality to reduce complexity in activities.
 */
public class ModelManager {
    private static final String TAG = "ModelManager";
    private static ModelManager instance;
    
    private LlmInference llmInference;
    private LlmInferenceSession.LlmInferenceSessionOptions sessionOptions;
    private boolean isModelReady = false;
    private String currentModelName;
    private Context context;
    
    private ModelManager(Context context) {
        this.context = context.getApplicationContext();
        initializeSessionOptions();
    }
    
    public static synchronized ModelManager getInstance(Context context) {
        if (instance == null) {
            instance = new ModelManager(context);
        }
        return instance;
    }
    
    private void initializeSessionOptions() {
        sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTopK(64)
                .setTemperature(0.8f)
                .setRandomSeed(101)
                .build();
    }
    
    /**
     * Loads a model asynchronously from the specified file
     */
    public CompletableFuture<Boolean> loadModelAsync(File modelFile, String modelName) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                AppLogger.getInstance().log("Loading model from file: " + modelFile.getAbsolutePath());
                
                LlmInferenceOptions options = LlmInferenceOptions.builder()
                        .setModelPath(modelFile.getAbsolutePath())
                        .setMaxTopK(64)
                        .build();

                LlmInference tempLlm = LlmInference.createFromOptions(context, options);
                
                // Load model configuration
                File modelDir = modelFile.getParentFile();
                String modelFileName = modelFile.getName();
                JSONObject config = loadModelConfig(modelDir, modelFileName);
                
                if (config != null) {
                    updateSessionOptionsFromConfig(config);
                }
                
                // If successful, update instance variables
                llmInference = tempLlm;
                currentModelName = modelName;
                isModelReady = true;
                
                AppLogger.getInstance().log("Model loaded successfully: " + modelName);
                return true;
                
            } catch (Exception e) {
                Log.e(TAG, "Error loading model: " + e.getMessage(), e);
                AppLogger.getInstance().log("Error loading model: " + e.getMessage());
                isModelReady = false;
                return false;
            }
        }, AppStartupInitializer.getBackgroundExecutor());
    }
    
    /**
     * Loads the default model if one is set in preferences
     */
    public CompletableFuture<Boolean> loadDefaultModel() {
        return CompletableFuture.supplyAsync(() -> {
            SharedPreferences prefs = context.getSharedPreferences("default_model", Context.MODE_PRIVATE);
            String defaultModelName = prefs.getString("modelName", null);
            String defaultModelFileName = prefs.getString("modelFileName", null);
            
            if (defaultModelName != null && defaultModelFileName != null) {
                AppLogger.getInstance().log("Loading default model: " + defaultModelName);
                File modelDir = new File(context.getFilesDir(), "llms/" + defaultModelName.toLowerCase().replace(" ", "-").split("\\.")[0]);
                File modelFile = new File(modelDir, defaultModelFileName);
                
                if (modelFile.exists()) {
                    return loadModelAsync(modelFile, defaultModelName).join();
                } else {
                    AppLogger.getInstance().log("Default model file not found: " + modelFile.getAbsolutePath());
                }
            }
            
            // Auto-load the first available model if no default is set
            return autoLoadFirstAvailableModel();
        }, AppStartupInitializer.getBackgroundExecutor());
    }
    
    /**
     * Auto-loads the first available model found in the llms directory
     */
    private boolean autoLoadFirstAvailableModel() {
        File llmsDir = new File(context.getFilesDir(), "llms");
        if (llmsDir.exists() && llmsDir.isDirectory()) {
            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs != null && modelDirs.length > 0) {
                File firstModelDir = modelDirs[0];
                File[] modelFiles = firstModelDir.listFiles((dir, name) -> name.endsWith(".tflite"));
                if (modelFiles != null && modelFiles.length > 0) {
                    File modelFile = modelFiles[0];
                    String modelName = firstModelDir.getName();
                    AppLogger.getInstance().log("Auto-loading model: " + modelName);
                    return loadModelAsync(modelFile, modelName).join();
                }
            }
        }
        return false;
    }
    
    /**
     * Creates a new inference session for chat
     */
    public LlmInferenceSession createSession() {
        if (!isModelReady || llmInference == null) {
            throw new IllegalStateException("Model not ready. Call loadModel first.");
        }
        return LlmInferenceSession.createFromOptions(llmInference, sessionOptions);
    }
    
    /**
     * Generates a response using the current model
     */
    public void generateResponse(String prompt, ProgressListener<String> progressListener) {
        if (!isModelReady || llmInference == null) {
            throw new IllegalStateException("Model not ready. Call loadModel first.");
        }
        llmInference.generateResponseAsync(prompt, progressListener);
    }
    
    /**
     * Updates session options from model configuration
     */
    private void updateSessionOptionsFromConfig(JSONObject config) {
        try {
            float temperature = (float) config.optDouble("temperature", 0.8);
            int topK = config.optInt("topK", 64);
            
            sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                    .setTopK(topK)
                    .setTemperature(temperature)
                    .setRandomSeed(101)
                    .build();
                    
            AppLogger.getInstance().log("Updated session options from config - Temperature: " + temperature + ", TopK: " + topK);
        } catch (Exception e) {
            Log.w(TAG, "Error updating session options from config", e);
        }
    }
    
    /**
     * Loads model configuration from JSON file
     */
    private JSONObject loadModelConfig(File modelDir, String modelFileName) {
        try {
            File configFile = new File(modelDir, modelFileName.replace(".tflite", "_config.json"));
            if (!configFile.exists()) {
                configFile = new File(modelDir, "model_config.json");
            }
            
            if (configFile.exists()) {
                StringBuilder content = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new FileReader(configFile))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        content.append(line);
                    }
                }
                return new JSONObject(content.toString());
            }
        } catch (Exception e) {
            Log.w(TAG, "Error loading model config", e);
        }
        return null;
    }
    
    /**
     * Saves model configuration to JSON file
     */
    public void saveModelConfig(File modelDir, String modelFileName, JSONObject config) {
        try {
            File configFile = new File(modelDir, modelFileName.replace(".tflite", "_config.json"));
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(config.toString(4));
            }
            AppLogger.getInstance().log("Model config saved: " + configFile.getAbsolutePath());
        } catch (Exception e) {
            Log.e(TAG, "Error saving model config", e);
        }
    }
    
    // Getters
    public boolean isModelReady() { return isModelReady; }
    public String getCurrentModelName() { return currentModelName; }
    public LlmInference getLlmInference() { return llmInference; }
    public LlmInferenceSession.LlmInferenceSessionOptions getSessionOptions() { return sessionOptions; }
    
    /**
     * Cleanup resources
     */
    public void cleanup() {
        if (llmInference != null) {
            try {
                llmInference.close();
            } catch (Exception e) {
                Log.w(TAG, "Error closing LLM inference", e);
            }
        }
        isModelReady = false;
        currentModelName = null;
    }
}
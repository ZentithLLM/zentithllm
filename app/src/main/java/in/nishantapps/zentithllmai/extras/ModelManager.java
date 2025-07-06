package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.tracing.Trace;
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
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Map;


/**
 * Manages LLM model operations including loading, configuration, and session management.
 * This class encapsulates all model-related functionality to reduce complexity in activities.
 */
public class ModelManager {
    private static final String TAG = "ModelManager";
    private static volatile ModelManager instance;
    private static final Object lock = new Object();
    
    private final Context context;
    private final Map<String, ModelInfo> modelCache = new ConcurrentHashMap<>();
    private final AtomicBoolean isInitialized = new AtomicBoolean(false);
    
    // Lazy initialization for model loading
    private volatile LlmInference currentModel;
    private volatile LlmInferenceSession.LlmInferenceSessionOptions sessionOptions;
    private volatile String currentModelPath;
    private final AtomicBoolean isModelLoading = new AtomicBoolean(false);
    
    private static class ModelInfo {
        final String name;
        final String fileName;
        final File file;
        final boolean exists;
        
        ModelInfo(String name, String fileName, File file) {
            this.name = name;
            this.fileName = fileName;
            this.file = file;
            this.exists = file.exists();
        }
    }
    
    public interface ModelLoadCallback {
        void onModelLoaded(LlmInference model, LlmInferenceSession.LlmInferenceSessionOptions options);
        void onModelLoadFailed(Exception error);
    }
    
    private ModelManager(Context context) {
        this.context = context.getApplicationContext();
    }
    
    public static ModelManager getInstance(Context context) {
        if (instance == null) {
            synchronized (lock) {
                if (instance == null) {
                    instance = new ModelManager(context);
                }
            }
        }
        return instance;
    }
    
    /**
     * Initialize the model manager - fast, non-blocking operation
     */
    public void initialize() {
        if (isInitialized.getAndSet(true)) {
            return;
        }
        
        Trace.beginSection("ModelManager.initialize");
        try {
            // Pre-scan models in background
            AppStartupInitializer.getIOExecutor().submit(this::preloadModelCache);
        } finally {
            Trace.endSection();
        }
    }
    
    /**
     * Get currently loaded model without blocking
     */
    public LlmInference getCurrentModel() {
        return currentModel;
    }
    
    /**
     * Get current session options without blocking
     */
    public LlmInferenceSession.LlmInferenceSessionOptions getSessionOptions() {
        return sessionOptions;
    }
    
    /**
     * Check if a model is currently loaded
     */
    public boolean isModelLoaded() {
        return currentModel != null;
    }
    
    /**
     * Check if model is currently loading
     */
    public boolean isModelLoading() {
        return isModelLoading.get();
    }
    
    /**
     * Load model asynchronously with callback
     */
    public void loadModelAsync(String modelName, String modelFileName, ModelLoadCallback callback) {
        if (isModelLoading.getAndSet(true)) {
            callback.onModelLoadFailed(new IllegalStateException("Model is already loading"));
            return;
        }
        
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            Trace.beginSection("ModelManager.loadModelAsync");
            try {
                File modelFile = getModelFile(modelName, modelFileName);
                if (!modelFile.exists()) {
                    callback.onModelLoadFailed(new IllegalArgumentException("Model file not found: " + modelFile.getAbsolutePath()));
                    return;
                }
                
                LlmInferenceOptions options = LlmInferenceOptions.builder()
                        .setModelPath(modelFile.getAbsolutePath())
                        .setMaxTopK(64)
                        .build();
                
                LlmInference model = LlmInference.createFromOptions(context, options);
                
                // Load or create session options
                LlmInferenceSession.LlmInferenceSessionOptions sessionOpts = loadOrCreateSessionOptions(modelFile);
                
                // Update current model atomically
                synchronized (lock) {
                    if (currentModel != null) {
                        try {
                            currentModel.close();
                        } catch (Exception e) {
                            AppLogger.getInstance().log("Error closing previous model: " + e.getMessage());
                        }
                    }
                    currentModel = model;
                    sessionOptions = sessionOpts;
                    currentModelPath = modelFile.getAbsolutePath();
                }
                
                // Cache model info
                cacheModelInfo(modelName, modelFileName, modelFile);
                
                callback.onModelLoaded(model, sessionOpts);
                
            } catch (Exception e) {
                callback.onModelLoadFailed(e);
            } finally {
                isModelLoading.set(false);
                Trace.endSection();
            }
        });
    }
    
    /**
     * Load default model asynchronously
     */
    public void loadDefaultModelAsync(ModelLoadCallback callback) {
        SharedPreferences prefs = context.getSharedPreferences("default_model", Context.MODE_PRIVATE);
        String defaultModelName = prefs.getString("modelName", null);
        String defaultModelFileName = prefs.getString("modelFileName", null);
        
        if (defaultModelName != null && defaultModelFileName != null) {
            loadModelAsync(defaultModelName, defaultModelFileName, callback);
        } else {
            // Auto-load first available model
            autoLoadFirstAvailableModel(callback);
        }
    }
    
    /**
     * Auto-load the first available model
     */
    private void autoLoadFirstAvailableModel(ModelLoadCallback callback) {
        AppStartupInitializer.getIOExecutor().submit(() -> {
            File llmsDir = new File(context.getFilesDir(), "llms");
            if (llmsDir.exists() && llmsDir.isDirectory()) {
                File[] modelDirs = llmsDir.listFiles(File::isDirectory);
                if (modelDirs != null && modelDirs.length > 0) {
                    File firstModelDir = modelDirs[0];
                    File[] modelFiles = firstModelDir.listFiles((dir, name) -> name.endsWith(".tflite"));
                    if (modelFiles != null && modelFiles.length > 0) {
                        String modelName = firstModelDir.getName();
                        String modelFileName = modelFiles[0].getName();
                        loadModelAsync(modelName, modelFileName, callback);
                        return;
                    }
                }
            }
            callback.onModelLoadFailed(new IllegalStateException("No models available"));
        });
    }
    
    /**
     * Get available models (from cache if available)
     */
    public CompletableFuture<ModelInfo[]> getAvailableModelsAsync() {
        return CompletableFuture.supplyAsync(() -> {
            if (modelCache.isEmpty()) {
                preloadModelCache();
            }
            return modelCache.values().toArray(new ModelInfo[0]);
        }, AppStartupInitializer.getIOExecutor());
    }
    
    private void preloadModelCache() {
        try {
            File llmsDir = new File(context.getFilesDir(), "llms");
            if (llmsDir.exists() && llmsDir.isDirectory()) {
                File[] modelDirs = llmsDir.listFiles(File::isDirectory);
                if (modelDirs != null) {
                    for (File modelDir : modelDirs) {
                        File[] modelFiles = modelDir.listFiles((dir, name) -> name.endsWith(".tflite"));
                        if (modelFiles != null) {
                            for (File modelFile : modelFiles) {
                                String modelName = modelDir.getName();
                                String modelFileName = modelFile.getName();
                                cacheModelInfo(modelName, modelFileName, modelFile);
                            }
                        }
                    }
                }
            }
            AppLogger.getInstance().log("Model cache preloaded with " + modelCache.size() + " models");
        } catch (Exception e) {
            AppLogger.getInstance().log("Error preloading model cache: " + e.getMessage());
        }
    }
    
    private void cacheModelInfo(String modelName, String modelFileName, File modelFile) {
        String key = modelName + "/" + modelFileName;
        modelCache.put(key, new ModelInfo(modelName, modelFileName, modelFile));
    }
    
    private File getModelFile(String modelName, String modelFileName) {
        File modelDir = new File(context.getFilesDir(), "llms/" + modelName.toLowerCase().replace(" ", "-").split("\\.")[0]);
        return new File(modelDir, modelFileName);
    }
    
    private LlmInferenceSession.LlmInferenceSessionOptions loadOrCreateSessionOptions(File modelFile) {
        try {
            File modelDir = modelFile.getParentFile();
            String modelFileName = modelFile.getName();
            JSONObject config = loadModelConfig(modelDir, modelFileName);
            
            if (config != null) {
                return LlmInferenceSession.LlmInferenceSessionOptions.builder()
                        .setTemperature((float) config.optDouble("temperature", 0.8))
                        .setTopK(config.optInt("topK", 40))
                        .setTopP((float) config.optDouble("topP", 0.95))
                        .setRandomSeed(config.optInt("randomSeed", 101))
                        .build();
            }
        } catch (Exception e) {
            AppLogger.getInstance().log("Error loading model config: " + e.getMessage());
        }
        
        // Default session options
        return LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTemperature(0.8f)
                .setTopK(40)
                .setTopP(0.95f)
                .setRandomSeed(101)
                .build();
    }
    
    private JSONObject loadModelConfig(File modelDir, String modelFileName) {
        try {
            String baseName = modelFileName.replace(".tflite", "");
            File configFile = new File(modelDir, baseName + "_config.json");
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
            AppLogger.getInstance().log("Error loading model config: " + e.getMessage());
        }
        return null;
    }
    
    /**
     * Creates a new inference session for chat
     */
    public LlmInferenceSession createSession() {
        if (!isModelLoaded() || currentModel == null) {
            throw new IllegalStateException("Model not ready. Call loadModel first.");
        }
        return LlmInferenceSession.createFromOptions(currentModel, sessionOptions);
    }
    
    /**
     * Generates a response using the current model
     */
    public void generateResponse(String prompt, ProgressListener<String> progressListener) {
        if (!isModelLoaded() || currentModel == null) {
            throw new IllegalStateException("Model not ready. Call loadModel first.");
        }
        currentModel.generateResponseAsync(prompt, progressListener);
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
    public boolean isModelReady() { return isModelLoaded(); }
    public String getCurrentModelName() { return currentModel != null ? currentModel.getName() : null; }
    public LlmInference getLlmInference() { return currentModel; }
    
    /**
     * Cleanup resources
     */
    public void cleanup() {
        synchronized (lock) {
            if (currentModel != null) {
                try {
                    currentModel.close();
                } catch (Exception e) {
                    AppLogger.getInstance().log("Error cleaning up model: " + e.getMessage());
                }
                currentModel = null;
            }
            sessionOptions = null;
            currentModelPath = null;
        }
        modelCache.clear();
        isInitialized.set(false);
    }
}
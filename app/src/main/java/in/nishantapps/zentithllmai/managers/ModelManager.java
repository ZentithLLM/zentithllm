package in.nishantapps.zentithllmai.managers;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.cardview.widget.CardView;

import com.google.mediapipe.tasks.genai.llminference.GraphOptions;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession;

import org.json.JSONObject;

import java.io.File;
import java.io.FileWriter;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.extras.AppStartupInitializer;
import in.nishantapps.zentithllmai.extras.Llama;
import in.nishantapps.zentithllmai.extras.urlParser;

/**
 * Manages model loading, validation, and configuration for both MediaPipe and llama.cpp models
 */
public class ModelManager {
    private final Context context;
    private LlmInference llmInference;
    private Llama llamaCppInstance;
    private boolean isModelReady = false;
    private boolean usingLlamaCpp = false;
    private boolean ggufExperimentEnabled = false;
    private LlmInferenceSession.LlmInferenceSessionOptions sessionOptions;
    
    // UI references
    private CardView modelStatus;
    private TextView modelName;
    private ImageView bgImg;
    
    // Callbacks
    private ModelLoadCallback loadCallback;
    
    public interface ModelLoadCallback {
        void onModelLoadStart();
        void onModelLoadSuccess(String modelType, String modelDisplayName);
        void onModelLoadError(String error);
    }
    
    public ModelManager(Context context) {
        this.context = context;
        this.llamaCppInstance = new Llama();
        
        // Load experiment flags
        SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        ggufExperimentEnabled = prefs.getBoolean("gguf_experiment_enabled", false);
        AppLogger.getInstance().log("GGUF experiment loaded from preferences: " + ggufExperimentEnabled);
    }
    
    public void setUIReferences(CardView modelStatus, TextView modelName, ImageView bgImg) {
        this.modelStatus = modelStatus;
        this.modelName = modelName;
        this.bgImg = bgImg;
    }
    
    public void setLoadCallback(ModelLoadCallback callback) {
        this.loadCallback = callback;
    }
    
    /**
     * Loads a model file (detects type based on extension)
     */
    public void loadModel(File modelFile) {
        if (modelStatus != null) {
            modelStatus.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_orange_light));
        }
        if (loadCallback != null) {
            loadCallback.onModelLoadStart();
        }
        
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            try {
                AppLogger.getInstance().log("Loading model from file: " + modelFile.getAbsolutePath());
                
                // Determine model type based on file extension
                String fileName = modelFile.getName().toLowerCase();
                boolean isGGUFModel = fileName.endsWith(".gguf");
                boolean isTaskModel = fileName.endsWith(".task");
                
                if (isGGUFModel) {
                    // Check if GGUF experiment is enabled
                    if (!ggufExperimentEnabled) {
                        throw new IllegalArgumentException("GGUF model support is disabled. Enable with: experiment:gguf:enable");
                    }
                    // Load GGUF model using llama.cpp
                    loadGGUFModel(modelFile);
                } else if (isTaskModel) {
                    // Load .task model using MediaPipe LLM Inference
                    loadTaskModel(modelFile);
                } else {
                    throw new IllegalArgumentException("Unsupported model file type: " + fileName + 
                        ". Supported types: .task (MediaPipe LLM), .gguf (LLama.cpp)");
                }
                
            } catch (Exception e) {
                AppLogger.getInstance().log("Error loading model: " + e.getMessage());
                e.printStackTrace();
                handleLoadError(e.getMessage());
            }
        });
    }
    
    /**
     * Loads a .task model using MediaPipe LLM Inference
     */
    private void loadTaskModel(File modelFile) throws Exception {
        AppLogger.getInstance().log("Loading .task model: " + modelFile.getAbsolutePath());
        
        LlmInference.LlmInferenceOptions options = LlmInference.LlmInferenceOptions.builder()
                .setModelPath(modelFile.getAbsolutePath())
                .setMaxTopK(64)
                .build();

        LlmInference tempLlm = LlmInference.createFromOptions(context, options);

        // Try to load config for this model
        File modelDir = modelFile.getParentFile();
        String modelFileName = modelFile.getName();
        JSONObject config = loadModelConfig(modelDir, modelFileName);
        
        // Also try to load model info if available
        JSONObject modelInfo = loadModelInfo(modelDir);
        if (modelInfo != null) {
            AppLogger.getInstance().log("Loaded model info: " + modelInfo.toString());
        }
        
        if (config == null) {
            AppLogger.getInstance().log("No config found for " + modelFileName + ". Creating default config.");
            config = new JSONObject();
            try {
                config.put("topK", 40);
                config.put("topP", 0.95f);
                config.put("temperature", 0.99f);
                config.put("maxTokens", 4096);
                config.put("useGpu", false);
                config.put("randomSeed", 0);
                saveModelConfig(modelDir, modelFileName, config);
            } catch (Exception jsonEx) {
                jsonEx.printStackTrace();
            }
        }

        // Prefill sessionOptions for chat
        int topK = config.optInt("topK", 40);
        float topP = (float) config.optDouble("topP", 0.95f);
        float temperature = (float) config.optDouble("temperature", 0.99f);
        int randomSeed = config.optInt("randomSeed", 0);
        this.sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                .setTopK(topK)
                .setTopP(topP)
                .setTemperature(temperature)
                .setRandomSeed(randomSeed)
                .setGraphOptions(GraphOptions.builder().setEnableVisionModality(false).build())
                .build();

        llmInference = tempLlm;
        isModelReady = true;
        usingLlamaCpp = false; // Using MediaPipe LLM
        
        String displayName = modelFile.getName().replace(".task", "") + " (MediaPipe)";
        handleLoadSuccess("MediaPipe", displayName);
        
        AppLogger.getInstance().log("MediaPipe LLM model loaded successfully: " + modelFile.getName());
    }
    
    /**
     * Loads a .gguf model using llama.cpp
     */
    private void loadGGUFModel(File modelFile) throws Exception {
        AppLogger.getInstance().log("Loading .gguf model: " + modelFile.getAbsolutePath());
        
        // Load using llama.cpp
        llamaCppInstance.load(modelFile.getAbsolutePath())
            .thenRun(() -> {
                AppLogger.getInstance().log("GGUF model load completed, updating UI...");
                
                isModelReady = true;
                usingLlamaCpp = true; // Using LLama.cpp
                llmInference = null; // Clear MediaPipe instance when using llama.cpp
                
                // Update model name to indicate it's a GGUF model
                String displayName = modelFile.getName().replace(".gguf", "") + " (GGUF)";
                handleLoadSuccess("GGUF", displayName);
                
                AppLogger.getInstance().log("GGUF model loaded successfully: " + modelFile.getName());
                AppLogger.getInstance().log("Model ready flag set: isModelReady=" + isModelReady + ", usingLlamaCpp=" + usingLlamaCpp);
                
                // Verify model state asynchronously after UI update
                new Thread(() -> {
                    try {
                        Thread.sleep(500); // Give some time for everything to settle
                        boolean actuallyLoaded = llamaCppInstance.isModelLoaded();
                        AppLogger.getInstance().log("Post-load verification: " + actuallyLoaded);
                        
                        if (!actuallyLoaded) {
                            AppLogger.getInstance().log("WARNING: Model verification failed after loading");
                        }
                    } catch (Exception e) {
                        AppLogger.getInstance().log("Post-load verification error: " + e.getMessage());
                    }
                }).start();
            })
            .exceptionally(throwable -> {
                isModelReady = false;
                usingLlamaCpp = false;
                
                String errorMsg = "Failed to load GGUF model: " + throwable.getMessage();
                AppLogger.getInstance().log(errorMsg);
                handleLoadError(errorMsg);
                return null;
            });
    }
    
    private void handleLoadSuccess(String modelType, String displayName) {
        if (modelStatus != null) {
            modelStatus.post(() -> {
                modelStatus.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_green_light));
            });
        }
        if (modelName != null) {
            modelName.post(() -> modelName.setText(displayName));
        }
        if (loadCallback != null) {
            loadCallback.onModelLoadSuccess(modelType, displayName);
        }
    }
    
    private void handleLoadError(String error) {
        isModelReady = false;
        llmInference = null;
        usingLlamaCpp = false;
        
        if (modelStatus != null) {
            modelStatus.post(() -> {
                modelStatus.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_red_light));
            });
        }
        if (loadCallback != null) {
            loadCallback.onModelLoadError(error);
        }
    }
    
    /**
     * Validates model file existence and structure
     */
    public boolean validateModelFile(File modelFile) {
        try {
            if (modelFile == null) {
                AppLogger.getInstance().log("Model file is null");
                return false;
            }
            
            if (!modelFile.exists()) {
                AppLogger.getInstance().log("Model file does not exist: " + modelFile.getAbsolutePath());
                return false;
            }
            
            if (!modelFile.isFile()) {
                AppLogger.getInstance().log("Model path is not a file: " + modelFile.getAbsolutePath());
                return false;
            }
            
            String fileName = modelFile.getName().toLowerCase();
            if (!fileName.endsWith(".task") && !fileName.endsWith(".gguf")) {
                AppLogger.getInstance().log("Model file is not a .task or .gguf file: " + modelFile.getAbsolutePath());
                return false;
            }
            
            if (modelFile.length() == 0) {
                AppLogger.getInstance().log("Model file is empty: " + modelFile.getAbsolutePath());
                return false;
            }
            
            AppLogger.getInstance().log("Model file validation passed: " + modelFile.getAbsolutePath());
            return true;
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error validating model file: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Gets model file using the same structure as DownloadService
     */
    public File getModelFile(String modelName, String modelFileName) {
        try {
            if (modelName == null || modelName.isEmpty() || modelFileName == null || modelFileName.isEmpty()) {
                AppLogger.getInstance().log("Model name or file name is null or empty");
                return null;
            }
            
            // Extract base model name (remove file identifier in parentheses if present)
            String baseModelName = modelName;
            if (modelName.contains(" (") && modelName.endsWith(")")) {
                baseModelName = modelName.substring(0, modelName.indexOf(" ("));
            }
            
            // Use the same directory structure as DownloadService
            String modelDirName = baseModelName.toLowerCase().replace(" ", "-").split("\\.")[0];
            File modelDir = new File(context.getFilesDir(), "llms/" + modelDirName);
            
            if (!modelDir.exists()) {
                AppLogger.getInstance().log("Model directory does not exist: " + modelDir.getAbsolutePath());
                return null;
            }
            
            File modelFile = new File(modelDir, modelFileName);
            AppLogger.getInstance().log("Resolved model file path: " + modelFile.getAbsolutePath());
            return modelFile;
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting model file: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Gets the first available model file
     */
    public File getFirstAvailableModel() {
        try {
            File llmsDir = new File(context.getFilesDir(), "llms");
            if (!llmsDir.exists() || !llmsDir.isDirectory()) {
                AppLogger.getInstance().log("LLMs directory does not exist: " + llmsDir.getAbsolutePath());
                return null;
            }
            
            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs == null || modelDirs.length == 0) {
                AppLogger.getInstance().log("No model directories found in: " + llmsDir.getAbsolutePath());
                return null;
            }
            
            // Look through each model directory for both .task and .gguf files
            for (File modelDir : modelDirs) {
                // First check for .task files (MediaPipe)
                File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                if (taskFiles != null && taskFiles.length > 0) {
                    AppLogger.getInstance().log("Found .task model file: " + taskFiles[0].getAbsolutePath());
                    return taskFiles[0];
                }
                
                // Then check for .gguf files (LLama.cpp)
                File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
                if (ggufFiles != null && ggufFiles.length > 0) {
                    AppLogger.getInstance().log("Found .gguf model file: " + ggufFiles[0].getAbsolutePath());
                    return ggufFiles[0];
                }
            }
            
            AppLogger.getInstance().log("No .task or .gguf files found in any model directory");
            return null;
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting first available model: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Gets all available models with their metadata
     */
    public List<JSONObject> getAllAvailableModels() {
        List<JSONObject> models = new ArrayList<>();
        try {
            File llmsDir = new File(context.getFilesDir(), "llms");
            if (!llmsDir.exists() || !llmsDir.isDirectory()) {
                return models;
            }
            
            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs == null) {
                return models;
            }
            
            for (File modelDir : modelDirs) {
                JSONObject modelInfo = loadModelInfo(modelDir);
                if (modelInfo != null) {
                    models.add(modelInfo);
                } else {
                    // Create basic info for both .task and .gguf files
                    addModelsFromDirectory(modelDir, models);
                }
            }
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting all available models: " + e.getMessage());
        }
        return models;
    }
    
    private void addModelsFromDirectory(File modelDir, List<JSONObject> models) {
        // Handle .task files (MediaPipe)
        File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
        if (taskFiles != null && taskFiles.length > 0) {
            for (File taskFile : taskFiles) {
                try {
                    JSONObject basicInfo = new JSONObject();
                    String baseModelName = modelDir.getName().replace("-", " ");
                    String fileName = taskFile.getName().replace(".task", "");
                    String uniqueModelName = baseModelName + " (" + fileName + ") [MediaPipe]";
                    
                    basicInfo.put("modelName", uniqueModelName);
                    basicInfo.put("modelOnDeviceName", taskFile.getName());
                    basicInfo.put("modelFileName", taskFile.getName());
                    basicInfo.put("modelDir", modelDir.getName());
                    basicInfo.put("modelType", "task");
                    basicInfo.put("isDownloaded", true);
                    models.add(basicInfo);
                    AppLogger.getInstance().log("Added MediaPipe model: " + uniqueModelName);
                } catch (Exception e) {
                    AppLogger.getInstance().log("Error creating basic model info for " + taskFile.getName());
                }
            }
        }
        
        // Handle .gguf files (LLama.cpp)
        File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
        if (ggufFiles != null && ggufFiles.length > 0) {
            for (File ggufFile : ggufFiles) {
                try {
                    JSONObject basicInfo = new JSONObject();
                    String baseModelName = modelDir.getName().replace("-", " ");
                    String fileName = ggufFile.getName().replace(".gguf", "");
                    String uniqueModelName = baseModelName + " (" + fileName + ") [GGUF]";
                    
                    basicInfo.put("modelName", uniqueModelName);
                    basicInfo.put("modelOnDeviceName", ggufFile.getName());
                    basicInfo.put("modelFileName", ggufFile.getName());
                    basicInfo.put("modelDir", modelDir.getName());
                    basicInfo.put("modelType", "gguf");
                    basicInfo.put("isDownloaded", true);
                    models.add(basicInfo);
                    AppLogger.getInstance().log("Added GGUF model: " + uniqueModelName);
                } catch (Exception e) {
                    AppLogger.getInstance().log("Error creating basic model info for " + ggufFile.getName());
                }
            }
        }
    }
    
    private void saveModelConfig(File modelDir, String modelFileName, JSONObject config) {
        try {
            File configFile = new File(modelDir, "model_configs.json");
            JSONObject allConfigs = new JSONObject();
            if (configFile.exists()) {
                String content = new String(java.nio.file.Files.readAllBytes(configFile.toPath()));
                allConfigs = new JSONObject(content);
            }
            allConfigs.put(modelFileName, config);
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(allConfigs.toString(2));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    
    public JSONObject loadModelConfig(File modelDir, String modelFileName) {
        try {
            File configFile = new File(modelDir, "model_configs.json");
            if (configFile.exists()) {
                String content = new String(java.nio.file.Files.readAllBytes(configFile.toPath()));
                JSONObject allConfigs = new JSONObject(content);
                if (allConfigs.has(modelFileName)) {
                    return allConfigs.getJSONObject(modelFileName);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }
    
    private JSONObject loadModelInfo(File modelDir) {
        try {
            if (modelDir == null || !modelDir.exists() || !modelDir.isDirectory()) {
                return null;
            }
            
            File modelInfoFile = new File(modelDir, "model_info.json");
            if (!modelInfoFile.exists()) {
                return null;
            }
            
            String content = new String(java.nio.file.Files.readAllBytes(modelInfoFile.toPath()));
            JSONObject modelInfo = new JSONObject(content);
            AppLogger.getInstance().log("Loaded model info from: " + modelInfoFile.getAbsolutePath());
            return modelInfo;
        } catch (Exception e) {
            AppLogger.getInstance().log("Error loading model info: " + e.getMessage());
            return null;
        }
    }
    
    // Getters
    public LlmInference getLlmInference() {
        return llmInference;
    }
    
    public Llama getLlamaCppInstance() {
        return llamaCppInstance;
    }
    
    public boolean isModelReady() {
        return isModelReady;
    }
    
    public boolean isUsingLlamaCpp() {
        return usingLlamaCpp;
    }
    
    public boolean isGgufExperimentEnabled() {
        return ggufExperimentEnabled;
    }
    
    public void setGgufExperimentEnabled(boolean enabled) {
        this.ggufExperimentEnabled = enabled;
        // Save to SharedPreferences
        SharedPreferences prefs = context.getSharedPreferences("app_prefs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("gguf_experiment_enabled", enabled);
        editor.apply();
        AppLogger.getInstance().log("GGUF experiment " + (enabled ? "enabled" : "disabled"));
    }
    
    public LlmInferenceSession.LlmInferenceSessionOptions getSessionOptions() {
        return sessionOptions;
    }
}

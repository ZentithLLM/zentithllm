package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

/**
 * Manager for storing and retrieving downloaded model information in downloaded_models.json
 */
public class DownloadedModelsManager {
    private static final String TAG = "DownloadedModelsManager";
    private static final String MODELS_FILE = "downloaded_models.json";
    
    private Context context;
    private Gson gson;
    
    public static class ModelInfo {
        public String modelId;          // filename (e.g., "model.gguf")
        public String repo;             // HuggingFace repo (e.g., "TheBloke/Llama-2-7B-GGUF")
        public String filePath;         // absolute file path
        public long fileSize;           // file size in bytes
        public String format;           // "gguf" or "task"
        public String displayName;      // human-readable name
        public long downloadTime;       // timestamp when downloaded
        public String quantization;     // quantization format (e.g., "Q4_K_M")
        
        public ModelInfo() {}
        
        public ModelInfo(String modelId, String repo, String filePath, long fileSize, 
                        String format, String displayName, String quantization) {
            this.modelId = modelId;
            this.repo = repo;
            this.filePath = filePath;
            this.fileSize = fileSize;
            this.format = format;
            this.displayName = displayName;
            this.downloadTime = System.currentTimeMillis();
            this.quantization = quantization;
        }
    }
    
    public DownloadedModelsManager(Context context) {
        this.context = context.getApplicationContext();
        this.gson = new GsonBuilder().setPrettyPrinting().create();
    }
    
    /**
     * Get the file object for downloaded_models.json
     */
    private File getModelsFile() {
        File modelsDir = new File(context.getFilesDir(), "models");
        if (!modelsDir.exists()) {
            modelsDir.mkdirs();
        }
        return new File(modelsDir, MODELS_FILE);
    }
    
    /**
     * Load all downloaded models from the JSON file
     */
    public List<ModelInfo> getAllModels() {
        File file = getModelsFile();
        if (!file.exists()) {
            Log.d(TAG, "downloaded_models.json does not exist yet");
            return new ArrayList<>();
        }
        
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            Type listType = new TypeToken<List<ModelInfo>>(){}.getType();
            List<ModelInfo> models = gson.fromJson(reader, listType);
            return models != null ? models : new ArrayList<>();
        } catch (IOException e) {
            Log.e(TAG, "Error reading downloaded_models.json", e);
            return new ArrayList<>();
        }
    }
    
    /**
     * Save all downloaded models to the JSON file
     */
    private void saveAllModels(List<ModelInfo> models) {
        File file = getModelsFile();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            String json = gson.toJson(models);
            writer.write(json);
            Log.d(TAG, "Saved " + models.size() + " models to downloaded_models.json");
        } catch (IOException e) {
            Log.e(TAG, "Error writing to downloaded_models.json", e);
        }
    }
    
    /**
     * Add or update a downloaded model in the JSON file
     */
    public void addOrUpdateModel(ModelInfo modelInfo) {
        List<ModelInfo> models = getAllModels();
        
        // Check if model already exists (by modelId and repo)
        boolean found = false;
        for (int i = 0; i < models.size(); i++) {
            ModelInfo existing = models.get(i);
            if (existing.modelId.equals(modelInfo.modelId) && 
                existing.repo.equals(modelInfo.repo)) {
                // Update existing model
                models.set(i, modelInfo);
                found = true;
                Log.d(TAG, "Updated model: " + modelInfo.modelId);
                break;
            }
        }
        
        if (!found) {
            models.add(modelInfo);
            Log.d(TAG, "Added new model: " + modelInfo.modelId);
        }
        
        saveAllModels(models);
    }
    
    /**
     * Remove a model from the JSON file
     */
    public void removeModel(String modelId, String repo) {
        List<ModelInfo> models = getAllModels();
        models.removeIf(model -> 
            model.modelId.equals(modelId) && model.repo.equals(repo)
        );
        saveAllModels(models);
        Log.d(TAG, "Removed model: " + modelId);
    }
    
    /**
     * Check if a model exists in the JSON file
     */
    public boolean modelExists(String modelId, String repo) {
        List<ModelInfo> models = getAllModels();
        return models.stream().anyMatch(model ->
            model.modelId.equals(modelId) && model.repo.equals(repo)
        );
    }
    
    /**
     * Get a specific model by modelId and repo
     */
    public ModelInfo getModel(String modelId, String repo) {
        List<ModelInfo> models = getAllModels();
        return models.stream()
            .filter(model -> model.modelId.equals(modelId) && model.repo.equals(repo))
            .findFirst()
            .orElse(null);
    }
    
    /**
     * Clear all models from the JSON file
     */
    public void clearAllModels() {
        saveAllModels(new ArrayList<>());
        Log.d(TAG, "Cleared all models from downloaded_models.json");
    }
}

package in.nishantapps.zentithllmai.storage;

import android.content.Context;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import in.nishantapps.zentithllmai.models.ModelSpec;
import in.nishantapps.zentithllmai.utils.DownloadedModelsManager;

public class ModelStorage {

    /**
     * Gets available models from downloaded_models.json and file system
     * Priority: downloaded_models.json > file system scan
     */
    public static List<ModelSpec> getAvailableModels(Context context) {
        List<ModelSpec> models = new ArrayList<>();
        Set<String> addedModelIds = new HashSet<>();
        
        // First, load from downloaded_models.json (primary source)
        DownloadedModelsManager manager = new DownloadedModelsManager(context);
        List<DownloadedModelsManager.ModelInfo> downloadedModels = manager.getAllModels();
        
        for (DownloadedModelsManager.ModelInfo modelInfo : downloadedModels) {
            // Verify the file still exists
            File file = new File(modelInfo.filePath);
            if (file.exists() && file.isFile() && file.length() > 0) {
                ModelSpec model = new ModelSpec();
                model.modelId = modelInfo.modelId;
                model.displayName = modelInfo.displayName;
                model.format = modelInfo.format;
                model.localPath = modelInfo.filePath;
                models.add(model);
                addedModelIds.add(modelInfo.modelId);
            }
        }
        
        // Try loading from cache
        ModelListCache cache = new ModelListCache(context);
        List<ModelSpec> cached = cache.loadFromCache();
        if (cached != null && !cached.isEmpty()) {
            // Filter to only include models not already from JSON
            for (ModelSpec cachedModel : cached) {
                if (!addedModelIds.contains(cachedModel.modelId)) {
                    models.add(cachedModel);
                    addedModelIds.add(cachedModel.modelId);
                }
            }
            return models;
        }
        
        // Fallback: scan file system for any models not in JSON
        try {
            // Scan internal app storage "models" directory (flat files)
            File modelsDir = new File(context.getFilesDir(), "models");
            if (modelsDir.exists() && modelsDir.isDirectory()) {
                File[] flatFiles = modelsDir.listFiles((dir, name) -> name.endsWith(".gguf") || name.endsWith(".task"));
                if (flatFiles != null) {
                    for (File f : flatFiles) {
                        // Skip the downloaded_models.json file
                        if (f.getName().equals("downloaded_models.json")) {
                            continue;
                        }
                        
                        // Only include files that exist and have content (size > 0)
                        if (!f.exists() || !f.isFile() || f.length() == 0) {
                            continue;
                        }
                        
                        // Only add if not already in our list
                        if (addedModelIds.contains(f.getName())) {
                            continue;
                        }
                        
                        ModelSpec model = new ModelSpec();
                        model.modelId = f.getName();
                        String base = f.getName();
                        if (base.endsWith(".gguf")) {
                            model.displayName = base.replace(".gguf", "") + " (GGUF)";
                            model.format = "gguf";
                        } else if (base.endsWith(".task")) {
                            model.displayName = base.replace(".task", "") + " (MediaPipe)";
                            model.format = "task";
                        } else {
                            model.displayName = base;
                            model.format = "unknown";
                        }
                        model.localPath = f.getAbsolutePath();
                        models.add(model);
                        addedModelIds.add(f.getName());
                    }
                }
            }

            // Legacy folder structure: scan "llms/{model}/..."
            File llmsDir = new File(context.getFilesDir(), "llms");
            if (llmsDir.exists() && llmsDir.isDirectory()) {
                File[] modelDirs = llmsDir.listFiles(File::isDirectory);
                if (modelDirs != null) {
                    for (File modelDir : modelDirs) {
                        // Look for .task and .gguf files
                        File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                        File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
                        
                        if (taskFiles != null) {
                            for (File taskFile : taskFiles) {
                                // Only include files that exist and have content (size > 0)
                                if (!taskFile.exists() || !taskFile.isFile() || taskFile.length() == 0) {
                                    continue;
                                }
                                
                                String modelId = modelDir.getName() + "/" + taskFile.getName();
                                if (addedModelIds.contains(modelId)) {
                                    continue;
                                }
                                
                                ModelSpec model = new ModelSpec();
                                model.modelId = modelId;
                                model.displayName = modelDir.getName() + " (MediaPipe)";
                                model.format = "task";
                                model.localPath = taskFile.getAbsolutePath();
                                models.add(model);
                                addedModelIds.add(modelId);
                            }
                        }
                        
                        if (ggufFiles != null) {
                            for (File ggufFile : ggufFiles) {
                                // Only include files that exist and have content (size > 0)
                                if (!ggufFile.exists() || !ggufFile.isFile() || ggufFile.length() == 0) {
                                    continue;
                                }
                                
                                String modelId = modelDir.getName() + "/" + ggufFile.getName();
                                if (addedModelIds.contains(modelId)) {
                                    continue;
                                }
                                
                                ModelSpec model = new ModelSpec();
                                model.modelId = modelId;
                                model.displayName = modelDir.getName() + " (GGUF)";
                                model.format = "gguf";
                                model.localPath = ggufFile.getAbsolutePath();
                                models.add(model);
                                addedModelIds.add(modelId);
                            }
                        }
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        // Save to cache after successful scan
        if (!models.isEmpty()) {
            cache.saveToCache(models);
        }
        
        return models;
    }
    
    /**
     * Get only downloaded models from downloaded_models.json
     * This returns models that were explicitly downloaded via HuggingFaceDownloader
     */
    public static List<ModelSpec> getDownloadedModels(Context context) {
        List<ModelSpec> models = new ArrayList<>();
        
        DownloadedModelsManager manager = new DownloadedModelsManager(context);
        List<DownloadedModelsManager.ModelInfo> downloadedModels = manager.getAllModels();
        
        for (DownloadedModelsManager.ModelInfo modelInfo : downloadedModels) {
            // Verify the file still exists
            File file = new File(modelInfo.filePath);
            if (file.exists() && file.isFile() && file.length() > 0) {
                ModelSpec model = new ModelSpec();
                model.modelId = modelInfo.modelId;
                model.displayName = modelInfo.displayName;
                model.format = modelInfo.format;
                model.localPath = modelInfo.filePath;
                models.add(model);
            }
        }
        
        return models;
    }
    
    /**
     * Legacy method for backward compatibility
     */
    public static List<ModelSpec> getAvailableModels() {
        // Return empty list - caller should use getAvailableModels(Context) instead
        return new ArrayList<>();
    }
}

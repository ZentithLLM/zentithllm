package in.nishantapps.zentithllmai.storage;

import android.content.Context;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.models.ModelSpec;

public class ModelStorage {

    /**
     * Gets available models from the file system (llms directory)
     */
    public static List<ModelSpec> getAvailableModels(Context context) {
        List<ModelSpec> models = new ArrayList<>();
        
        // Try loading from cache first
        ModelListCache cache = new ModelListCache(context);
        List<ModelSpec> cached = cache.loadFromCache();
        if (cached != null && !cached.isEmpty()) {
            return cached;
        }
        
        try {
            // New: also scan internal app storage "models" directory (flat files)
            File modelsDir = new File(context.getFilesDir(), "models");
            if (modelsDir.exists() && modelsDir.isDirectory()) {
                File[] flatFiles = modelsDir.listFiles((dir, name) -> name.endsWith(".gguf") || name.endsWith(".task"));
                if (flatFiles != null) {
                    for (File f : flatFiles) {
                        // Only include files that exist and have content (size > 0)
                        if (!f.exists() || !f.isFile() || f.length() == 0) {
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
                                
                                ModelSpec model = new ModelSpec();
                                model.modelId = modelDir.getName() + "/" + taskFile.getName();
                                model.displayName = modelDir.getName() + " (MediaPipe)";
                                model.format = "task";
                                model.localPath = taskFile.getAbsolutePath();
                                models.add(model);
                            }
                        }
                        
                        if (ggufFiles != null) {
                            for (File ggufFile : ggufFiles) {
                                // Only include files that exist and have content (size > 0)
                                if (!ggufFile.exists() || !ggufFile.isFile() || ggufFile.length() == 0) {
                                    continue;
                                }
                                
                                ModelSpec model = new ModelSpec();
                                model.modelId = modelDir.getName() + "/" + ggufFile.getName();
                                model.displayName = modelDir.getName() + " (GGUF)";
                                model.format = "gguf";
                                model.localPath = ggufFile.getAbsolutePath();
                                models.add(model);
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
     * Legacy method for backward compatibility
     */
    public static List<ModelSpec> getAvailableModels() {
        // Return empty list - caller should use getAvailableModels(Context) instead
        return new ArrayList<>();
    }
}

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
                // Look for .task and .gguf files
                File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
                
                if (taskFiles != null) {
                    for (File taskFile : taskFiles) {
                        ModelSpec model = new ModelSpec();
                        model.modelId = modelDir.getName() + "/" + taskFile.getName();
                        model.displayName = modelDir.getName() + " (MediaPipe)";
                        model.format = "task";
                        model.localPath = taskFile.getAbsolutePath();
                        // Size will be calculated asynchronously
                        models.add(model);
                    }
                }
                
                if (ggufFiles != null) {
                    for (File ggufFile : ggufFiles) {
                        ModelSpec model = new ModelSpec();
                        model.modelId = modelDir.getName() + "/" + ggufFile.getName();
                        model.displayName = modelDir.getName() + " (GGUF)";
                        model.format = "gguf";
                        model.localPath = ggufFile.getAbsolutePath();
                        // Size will be calculated asynchronously
                        models.add(model);
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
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

package in.nishantapps.zentithllmai.storage;

import android.content.Context;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.models.ModelSpec;

/**
 * Persists the complete model list to model_list.json in app files directory.
 * Includes all model data (name, format, size, path, RAM requirements).
 * Stored permanently—no expiration.
 */
public class ModelListCache {
    private static final String TAG = "ModelListCache";
    private static final String CACHE_FILE_NAME = "model_list.json";
    
    private final Context context;
    private final Gson gson;
    
    public ModelListCache(Context context) {
        this.context = context;
        this.gson = new Gson();
    }
    
    /**
     * Load models from storage file if it exists (permanent storage, no expiration)
     */
    public List<ModelSpec> loadFromCache() {
        try {
            File cacheFile = getCacheFile();
            if (!cacheFile.exists()) {
                Log.d(TAG, "Storage file does not exist");
                return null;
            }
            
            try (FileReader reader = new FileReader(cacheFile)) {
                Type listType = new TypeToken<List<ModelSpec>>(){}.getType();
                List<ModelSpec> models = gson.fromJson(reader, listType);
                Log.d(TAG, "Loaded " + (models != null ? models.size() : 0) + " models from permanent storage");
                return models;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error loading storage", e);
            return null;
        }
    }
    
    /**
     * Save the complete model list to permanent storage file
     */
    public void saveToCache(List<ModelSpec> models) {
        try {
            File cacheFile = getCacheFile();
            if (!cacheFile.getParentFile().exists()) {
                cacheFile.getParentFile().mkdirs();
            }
            
            try (FileWriter writer = new FileWriter(cacheFile)) {
                gson.toJson(models, writer);
                Log.d(TAG, "Saved " + (models != null ? models.size() : 0) + " models to permanent storage");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error saving storage", e);
        }
    }
    
    /**
     * Clear the storage file
     */
    public void clearCache() {
        try {
            File cacheFile = getCacheFile();
            if (cacheFile.exists()) {
                cacheFile.delete();
                Log.d(TAG, "Storage cleared");
            }
        } catch (Exception e) {
            Log.e(TAG, "Error clearing storage", e);
        }
    }
    
    private File getCacheFile() {
        return new File(context.getFilesDir(), CACHE_FILE_NAME);
    }
}

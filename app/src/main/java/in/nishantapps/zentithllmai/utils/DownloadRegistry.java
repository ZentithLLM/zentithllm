package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.HashMap;
import java.util.Map;

/**
 * Registry to track downloaded models and their metadata
 */
public class DownloadRegistry {
    private static final String TAG = "DownloadRegistry";
    private static final String PREFS_NAME = "DownloadRegistry";
    private static final String KEY_DOWNLOADS = "downloaded_models";
    
    private SharedPreferences prefs;
    private Gson gson;
    private Map<String, DownloadRecord> records;
    
    public static class DownloadRecord {
        public String repo;           // e.g., "TheBloke/Llama-2-7B-GGUF"
        public String fileName;       // e.g., "llama-2-7b.Q4_K_M.gguf"
        public String filePath;       // Full file path in app storage
        public long fileSize;         // Size in bytes
        public long downloadTime;     // Timestamp of download
        public String status;         // "completed", "failed", etc.
        public String quantization;   // e.g., "Q4_K_M"
        public String sha256;         // SHA-256 hash of the file

        public DownloadRecord(String repo, String fileName, String filePath) {
            this.repo = repo;
            this.fileName = fileName;
            this.filePath = filePath;
            this.downloadTime = System.currentTimeMillis();
            this.status = "completed";
        }
    }
    
    public DownloadRegistry(Context context) {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        this.gson = new Gson();
        this.records = loadRecords();
    }
    
    /**
     * Load all download records from SharedPreferences
     */
    private Map<String, DownloadRecord> loadRecords() {
        try {
            String json = prefs.getString(KEY_DOWNLOADS, "{}");
            Type mapType = new TypeToken<Map<String, DownloadRecord>>(){}.getType();
            Map<String, DownloadRecord> loaded = gson.fromJson(json, mapType);
            return loaded != null ? loaded : new HashMap<>();
        } catch (Exception e) {
            Log.e(TAG, "Error loading records", e);
            return new HashMap<>();
        }
    }
    
    /**
     * Save all records to SharedPreferences
     */
    private void saveRecords() {
        try {
            String json = gson.toJson(records);
            prefs.edit().putString(KEY_DOWNLOADS, json).apply();
            Log.d(TAG, "Saved " + records.size() + " download records");
        } catch (Exception e) {
            Log.e(TAG, "Error saving records", e);
        }
    }
    
    /**
     * Register a downloaded model
     */
    public void registerDownload(String repo, String fileName, String filePath, long fileSize) {
        registerDownload(repo, fileName, filePath, fileSize, null);
    }

    /**
     * Register a downloaded model with SHA-256 hash
     */
    public void registerDownload(String repo, String fileName, String filePath, long fileSize, String sha256) {
        DownloadRecord record = new DownloadRecord(repo, fileName, filePath);
        record.fileSize = fileSize;
        record.sha256 = sha256;

        // Extract quantization from filename
        record.quantization = extractQuantization(fileName);

        String key = repo + "|" + fileName;
        records.put(key, record);
        saveRecords();

        Log.d(TAG, "Registered download: " + key);
    }
    
    /**
     * Check if a model is downloaded
     */
    public boolean isDownloaded(String repo, String fileName) {
        String key = repo + "|" + fileName;
        return records.containsKey(key);
    }
    
    /**
     * Get download record for a model
     */
    public DownloadRecord getRecord(String repo, String fileName) {
        String key = repo + "|" + fileName;
        return records.get(key);
    }
    
    /**
     * Get all downloaded records
     */
    public Map<String, DownloadRecord> getAllRecords() {
        return new HashMap<>(records);
    }
    
    /**
     * Remove a download record
     */
    public void removeRecord(String repo, String fileName) {
        String key = repo + "|" + fileName;
        records.remove(key);
        saveRecords();
        Log.d(TAG, "Removed record: " + key);
    }
    
    /**
     * Extract quantization from filename (e.g., "Q4_K_M" from "model.Q4_K_M.gguf")
     */
    private String extractQuantization(String fileName) {
        String[] quants = {"Q2_K", "Q3_K_S", "Q3_K_M", "Q3_K_L", "Q4_0", "Q4_K_S", "Q4_K_M", 
                         "Q5_0", "Q5_K_S", "Q5_K_M", "Q6_K", "Q8_0", "IQ1_S", "IQ2_XXS", 
                         "IQ2_XS", "IQ3_XXS", "IQ3_XS", "IQ4_XS"};
        
        String upper = fileName.toUpperCase();
        for (String quant : quants) {
            if (upper.contains(quant)) {
                return quant;
            }
        }
        return "Q4_K_M"; // Default
    }
    
    /**
     * Clear all records (for reset/cleanup)
     */
    public void clearAll() {
        records.clear();
        saveRecords();
        Log.d(TAG, "Cleared all download records");
    }
}

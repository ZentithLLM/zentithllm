package in.nishantapps.zentithllmai.utils;

import android.os.Handler;
import android.os.Looper;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import in.nishantapps.zentithllmai.models.ModelSpec;

/**
 * Utility class to calculate file sizes for models in the background
 * Uses a thread pool to efficiently process multiple files without blocking the UI
 */
public class ModelFileSizeCalculator {
    
    private static final ExecutorService executor = Executors.newFixedThreadPool(2);
    private static final Handler mainHandler = new Handler(Looper.getMainLooper());
    
    /**
     * Callback interface for file size calculation results
     */
    public interface FileSizeCallback {
        /**
         * Called when file size is calculated
         * @param modelSpec The model with updated file size
         * @param fileSizeBytes The file size in bytes
         */
        void onFileSizeCalculated(ModelSpec modelSpec, long fileSizeBytes);
    }
    
    /**
     * Calculate file sizes for multiple models in the background
     * @param models List of models to calculate sizes for
     * @param callback Callback to be called for each calculated file size
     */
    public static void calculateFileSizesAsync(List<ModelSpec> models, FileSizeCallback callback) {
        if (models == null || models.isEmpty()) {
            return;
        }
        
        for (ModelSpec model : models) {
            calculateFileSizeAsync(model, callback);
        }
    }
    
    /**
     * Calculate file size for a single model in the background
     * @param model The model to calculate file size for
     * @param callback Callback to be called when calculation is complete
     */
    public static void calculateFileSizeAsync(ModelSpec model, FileSizeCallback callback) {
        if (model == null || callback == null) {
            return;
        }
        
        executor.submit(() -> {
            try {
                long fileSize = 0;
                
                // Try to get size from localPath first
                if (model.localPath != null && !model.localPath.isEmpty()) {
                    File file = new File(model.localPath);
                    if (file.exists() && file.isFile()) {
                        fileSize = file.length();
                    }
                }
                
                // Update the model with the calculated size
                final long finalFileSize = fileSize;
                mainHandler.post(() -> {
                    model.fileSizeBytes = finalFileSize;
                    callback.onFileSizeCalculated(model, finalFileSize);
                });
                
            } catch (Exception e) {
                e.printStackTrace();
                // Call callback with 0 size on error
                mainHandler.post(() -> {
                    model.fileSizeBytes = 0;
                    callback.onFileSizeCalculated(model, 0);
                });
            }
        });
    }
    
    /**
     * Get human-readable file size string
     * @param bytes File size in bytes
     * @return Human-readable string (e.g., "2.5 GB", "512 MB")
     */
    public static String formatFileSize(long bytes) {
        if (bytes <= 0) return "0 B";
        
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        
        if (digitGroups >= units.length) {
            digitGroups = units.length - 1;
        }
        
        return String.format("%.2f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }
    
    /**
     * Shutdown the executor service (call when app is closing)
     */
    public static void shutdown() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown();
        }
    }
}

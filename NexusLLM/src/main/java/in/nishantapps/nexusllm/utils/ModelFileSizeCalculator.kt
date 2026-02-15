package `in`.nishantapps.nexusllm.utils

import android.os.Handler
import android.os.Looper
import `in`.nishantapps.nexusllm.models.ModelSpec
import java.io.File
import java.util.Locale
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.log10
import kotlin.math.pow

/**
 * Utility class to calculate file sizes for models in the background
 * Uses a thread pool to efficiently process multiple files without blocking the UI
 */
object ModelFileSizeCalculator {
    private val executor: ExecutorService? = Executors.newFixedThreadPool(2)
    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * Calculate file sizes for multiple models in the background
     * @param models List of models to calculate sizes for
     * @param callback Callback to be called for each calculated file size
     */
    fun calculateFileSizesAsync(models: MutableList<ModelSpec?>?, callback: FileSizeCallback?) {
        if (models == null || models.isEmpty()) {
            return
        }

        for (model in models) {
            calculateFileSizeAsync(model, callback)
        }
    }

    /**
     * Calculate file size for a single model in the background
     * @param model The model to calculate file size for
     * @param callback Callback to be called when calculation is complete
     */
    fun calculateFileSizeAsync(model: ModelSpec?, callback: FileSizeCallback?) {
        if (model == null || callback == null) {
            return
        }

        executor!!.submit {
            try {
                var fileSize: Long = 0


                // Try to get size from localPath first
                val localPath = model.localPath
                if (!localPath.isNullOrEmpty()) {
                    val file = File(localPath)
                    if (file.exists() && file.isFile()) {
                        fileSize = file.length()
                    }
                }


                // Update the model with the calculated size
                val finalFileSize = fileSize
                mainHandler.post {
                    model.fileSizeBytes = finalFileSize
                    callback.onFileSizeCalculated(model, finalFileSize)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                // Call callback with 0 size on error
                mainHandler.post {
                    model.fileSizeBytes = 0
                    callback.onFileSizeCalculated(model, 0)
                }
            }
        }
    }

    /**
     * Get human-readable file size string
     * @param bytes File size in bytes
     * @return Human-readable string (e.g., "2.5 GB", "512 MB")
     */
    fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"

        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()

        if (digitGroups >= units.size) {
            digitGroups = units.size - 1
        }

        return String.format(
            Locale.getDefault(),
            "%.2f %s",
            bytes / 1024.0.pow(digitGroups.toDouble()),
            units[digitGroups]
        )
    }

    /**
     * Shutdown the executor service (call when app is closing)
     */
    fun shutdown() {
        if (executor != null && !executor.isShutdown()) {
            executor.shutdown()
        }
    }

    /**
     * Callback interface for file size calculation results
     */
    interface FileSizeCallback {
        /**
         * Called when file size is calculated
         * @param modelSpec The model with updated file size
         * @param fileSizeBytes The file size in bytes
         */
        fun onFileSizeCalculated(modelSpec: ModelSpec?, fileSizeBytes: Long)
    }
}

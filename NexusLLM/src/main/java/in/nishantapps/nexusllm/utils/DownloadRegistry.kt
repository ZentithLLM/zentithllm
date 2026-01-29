package `in`.nishantapps.nexusllm.utils

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.util.Locale

/**
 * Registry to track downloaded models and their metadata
 */
class DownloadRegistry(context: Context) {
    private val prefs: SharedPreferences
    private val gson: Gson
    private val records: MutableMap<String?, DownloadRecord?>

    class DownloadRecord(// e.g., "TheBloke/Llama-2-7B-GGUF"
        var repo: String?, // e.g., "llama-2-7b.Q4_K_M.gguf"
        var fileName: String?, // Full file path in app storage
        var filePath: String?
    ) {
        var fileSize: Long = 0 // Size in bytes
        var downloadTime: Long // Timestamp of download
        var status: String? = "completed" // "completed", "failed", etc.
        var quantization: String? = null // e.g., "Q4_K_M"
        var sha256: String? = null

        init {
            this.downloadTime = System.currentTimeMillis()
        }
    }

    init {
        this.prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        this.gson = Gson()
        this.records = loadRecords()
    }

    /**
     * Load all download records from SharedPreferences
     */
    private fun loadRecords(): MutableMap<String?, DownloadRecord?> {
        try {
            val json: String = prefs.getString(KEY_DOWNLOADS, "{}")!!
            val mapType = object : TypeToken<MutableMap<String?, DownloadRecord?>?>() {}.getType()
            val loaded = gson.fromJson<MutableMap<String?, DownloadRecord?>?>(json, mapType)
            return if (loaded != null) loaded else HashMap<String?, DownloadRecord?>()
        } catch (e: Exception) {
            Log.e(TAG, "Error loading records", e)
            return HashMap<String?, DownloadRecord?>()
        }
    }

    /**
     * Save all records to SharedPreferences
     */
    private fun saveRecords() {
        try {
            val json = gson.toJson(records)
            prefs.edit().putString(KEY_DOWNLOADS, json).apply()
            Log.d(TAG, "Saved " + records.size + " download records")
        } catch (e: Exception) {
            Log.e(TAG, "Error saving records", e)
        }
    }

    /**
     * Register a downloaded model
     */
    fun registerDownload(repo: String?, fileName: String, filePath: String?, fileSize: Long, sha256: String? = null) {
        val record = DownloadRecord(repo, fileName, filePath)
        record.fileSize = fileSize
        record.sha256 = sha256

        // Extract quantization from filename
        record.quantization = extractQuantization(fileName)

        val key = repo + "|" + fileName
        records.put(key, record)
        saveRecords()

        Log.d(TAG, "Registered download: " + key)
    }

    /**
     * Check if a model is downloaded
     */
    fun isDownloaded(repo: String?, fileName: String?): Boolean {
        val key = repo + "|" + fileName
        return records.containsKey(key)
    }

    /**
     * Get download record for a model
     */
    fun getRecord(repo: String?, fileName: String?): DownloadRecord? {
        val key = repo + "|" + fileName
        return records.get(key)
    }

    val allRecords: MutableMap<String?, DownloadRecord?>
        /**
         * Get all downloaded records
         */
        get() = HashMap<String?, DownloadRecord?>(records)

    /**
     * Remove a download record
     */
    fun removeRecord(repo: String?, fileName: String?) {
        val key = repo + "|" + fileName
        records.remove(key)
        saveRecords()
        Log.d(TAG, "Removed record: " + key)
    }

    /**
     * Extract quantization from filename (e.g., "Q4_K_M" from "model.Q4_K_M.gguf")
     */
    private fun extractQuantization(fileName: String): String {
        val quants = arrayOf<String?>(
            "Q2_K", "Q3_K_S", "Q3_K_M", "Q3_K_L", "Q4_0", "Q4_K_S", "Q4_K_M",
            "Q5_0", "Q5_K_S", "Q5_K_M", "Q6_K", "Q8_0", "IQ1_S", "IQ2_XXS",
            "IQ2_XS", "IQ3_XXS", "IQ3_XS", "IQ4_XS"
        )

        val upper = fileName.uppercase(Locale.getDefault())
        for (quant in quants) {
            if (upper.contains(quant!!)) {
                return quant
            }
        }
        return "Q4_K_M" // Default
    }

    /**
     * Clear all records (for reset/cleanup)
     */
    fun clearAll() {
        records.clear()
        saveRecords()
        Log.d(TAG, "Cleared all download records")
    }

    companion object {
        private const val TAG = "DownloadRegistry"
        private const val PREFS_NAME = "DownloadRegistry"
        private const val KEY_DOWNLOADS = "downloaded_models"
    }
}

package `in`.nishantapps.nexusllm.storage

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.utils.SecureStorage
import java.io.BufferedReader
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.IOException

/**
 * Persists the complete model list to model_list.json in app files directory.
 * Includes all model data (name, format, size, path, RAM requirements).
 * Stored permanently—no expiration.
 */
class ModelListCache(private val context: Context) {
    private val gson: Gson

    init {
        this.gson = Gson()
    }

    /**
     * Load models from storage file if it exists (permanent storage, no expiration)
     */
    fun loadFromCache(): MutableList<ModelSpec?>? {
        try {
            val cacheFile = this.cacheFile
            if (!cacheFile.exists()) {
                Log.d(TAG, "Storage file does not exist")
                return null
            }

            // Try encrypted read first
            try {
                val encryptedFile = SecureStorage.getEncryptedFile(context, cacheFile)
                val inputStream = encryptedFile.openFileInput()
                BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    val listType = object : TypeToken<MutableList<ModelSpec?>?>() {}.getType()
                    val models = gson.fromJson<MutableList<ModelSpec?>?>(reader, listType)
                    Log.d(
                        TAG,
                        "Loaded " + (if (models != null) models.size else 0) + " models from encrypted storage"
                    )
                    return models
                }
            } catch (e: Exception) {
                // Fallback to plain text read (migration)
                FileReader(cacheFile).use { reader ->
                    val listType = object : TypeToken<MutableList<ModelSpec?>?>() {}.getType()
                    val models = gson.fromJson<MutableList<ModelSpec?>?>(reader, listType)
                    Log.d(
                        TAG,
                        "Loaded " + (if (models != null) models.size else 0) + " models from plain storage (migrating)"
                    )
                    // Save as encrypted immediately to complete migration
                    if (models != null) {
                        saveToCache(models)
                    }
                    return models
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error loading storage", e)
            return null
        }
    }

    /**
     * Save the complete model list to permanent storage file
     */
    fun saveToCache(models: MutableList<ModelSpec?>?) {
        try {
            val cacheFile = this.cacheFile
            cacheFile.parentFile?.let { parent ->
                if (!parent.exists()) {
                    parent.mkdirs()
                }
            }

            val encryptedFile = SecureStorage.getEncryptedFile(context, cacheFile)
            val outputStream = encryptedFile.openFileOutput()
            OutputStreamWriter(outputStream).use { writer ->
                gson.toJson(models, writer)
                Log.d(
                    TAG,
                    "Saved " + (if (models != null) models.size else 0) + " models to encrypted storage"
                )
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error saving storage", e)
        }
    }

    /**
     * Clear the storage file
     */
    fun clearCache() {
        try {
            val cacheFile = this.cacheFile
            if (cacheFile.exists()) {
                cacheFile.delete()
                Log.d(TAG, "Storage cleared")
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing storage", e)
        }
    }

    private val cacheFile: File
        get() = File(context.getFilesDir(), CACHE_FILE_NAME)

    companion object {
        private const val TAG = "ModelListCache"
        private const val CACHE_FILE_NAME = "model_list.json"
    }
}

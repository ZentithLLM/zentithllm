package `in`.nishantapps.nexusllm.storage

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.nishantapps.nexusllm.models.ModelSpec
import java.io.File
import java.io.FileReader
import java.io.FileWriter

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

            FileReader(cacheFile).use { reader ->
                val listType = object : TypeToken<MutableList<ModelSpec?>?>() {}.getType()
                val models = gson.fromJson<MutableList<ModelSpec?>?>(reader, listType)
                Log.d(
                    TAG,
                    "Loaded " + (if (models != null) models.size else 0) + " models from permanent storage"
                )
                return models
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
            if (!cacheFile.getParentFile().exists()) {
                cacheFile.getParentFile().mkdirs()
            }

            FileWriter(cacheFile).use { writer ->
                gson.toJson(models, writer)
                Log.d(
                    TAG,
                    "Saved " + (if (models != null) models.size else 0) + " models to permanent storage"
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

package `in`.nishantapps.nexusllm.utils

import android.content.Context
import android.util.Log
import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.google.gson.reflect.TypeToken
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.File
import java.io.FileReader
import java.io.FileWriter
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.io.IOException

/**
 * Manager for storing and retrieving downloaded model information in downloaded_models.json
 */
class DownloadedModelsManager(context: Context) {
    private val context: Context
    private val gson: Gson

    class ModelInfo {
        var modelId: String? = null // filename (e.g., "model.gguf")
        var repo: String? = null // HuggingFace repo (e.g., "TheBloke/Llama-2-7B-GGUF")
        var filePath: String? = null // absolute file path
        var fileSize: Long = 0 // file size in bytes
        var format: String? = null // "gguf" or "task"
        var displayName: String? = null // human-readable name
        var downloadTime: Long = 0 // timestamp when downloaded
        var quantization: String? = null // quantization format (e.g., "Q4_K_M")

        constructor()

        constructor(
            modelId: String, repo: String, filePath: String?, fileSize: Long,
            format: String?, displayName: String?, quantization: String?
        ) {
            this.modelId = modelId
            this.repo = repo
            this.filePath = filePath
            this.fileSize = fileSize
            this.format = format
            this.displayName = displayName
            this.downloadTime = System.currentTimeMillis()
            this.quantization = quantization
        }
    }

    init {
        this.context = context.getApplicationContext()
        this.gson = GsonBuilder().setPrettyPrinting().create()
    }

    private val modelsFile: File
        /**
         * Get the file object for downloaded_models.json
         */
        get() {
            val modelsDir = File(context.getFilesDir(), "models")
            if (!modelsDir.exists()) {
                modelsDir.mkdirs()
            }
            return File(modelsDir, MODELS_FILE)
        }

    val allModels: MutableList<ModelInfo>
        /**
         * Load all downloaded models from the JSON file
         */
        get() {
            val file = this.modelsFile
            if (!file.exists()) {
                Log.d(
                    TAG,
                    "downloaded_models.json does not exist yet"
                )
                return ArrayList<ModelInfo>()
            }

            try {
                // Try encrypted read first
                val encryptedFile = SecureStorage.getEncryptedFile(context, file)
                val inputStream = encryptedFile.openFileInput()
                return BufferedReader(InputStreamReader(inputStream)).use { reader ->
                    val listType = object : TypeToken<MutableList<ModelInfo>>() {}.type
                    val models = gson.fromJson<MutableList<ModelInfo>?>(reader, listType)
                    models ?: ArrayList<ModelInfo>()
                }
            } catch (e: Exception) {
                // Fallback to plain text (migration)
                try {
                    BufferedReader(FileReader(file)).use { reader ->
                        val listType = object : TypeToken<MutableList<ModelInfo>>() {}.type
                        val models = gson.fromJson<MutableList<ModelInfo>?>(reader, listType)
                        val result = models ?: ArrayList<ModelInfo>()

                        // If migration successful (and not empty), save encrypted immediately
                        if (result.isNotEmpty()) {
                            saveAllModels(result)
                        }
                        return result
                    }
                } catch (ioe: IOException) {
                    Log.e(TAG, "Error reading downloaded_models.json", ioe)
                    return ArrayList<ModelInfo>()
                }
            }
        }

    /**
     * Save all downloaded models to the JSON file
     */
    private fun saveAllModels(models: MutableList<ModelInfo>) {
        val file = this.modelsFile
        try {
            val encryptedFile = SecureStorage.getEncryptedFile(context, file)
            val outputStream = encryptedFile.openFileOutput()
            BufferedWriter(OutputStreamWriter(outputStream)).use { writer ->
                val json = gson.toJson(models)
                writer.write(json)
                Log.d(TAG, "Saved " + models.size + " models to encrypted downloaded_models.json")
            }
        } catch (e: IOException) {
            Log.e(TAG, "Error writing to downloaded_models.json", e)
        }
    }

    /**
     * Add or update a downloaded model in the JSON file
     */
    fun addOrUpdateModel(modelInfo: ModelInfo) {
        val models =
            this.allModels


        // Check if model already exists (by modelId and repo)
        var found = false
        for (i in models.indices) {
            val existing = models.get(i)
            if (existing.modelId == modelInfo.modelId &&
                existing.repo == modelInfo.repo
            ) {
                // Update existing model
                models.set(i, modelInfo)
                found = true
                Log.d(TAG, "Updated model: " + modelInfo.modelId)
                break
            }
        }

        if (!found) {
            models.add(modelInfo)
            Log.d(TAG, "Added new model: " + modelInfo.modelId)
        }

        saveAllModels(models)
    }

    /**
     * Remove a model from the JSON file
     */
    fun removeModel(modelId: String?, repo: String?) {
        val models =
            this.allModels
        models.removeIf { model: ModelInfo? -> model!!.modelId == modelId && model.repo == repo }
        saveAllModels(models)
        Log.d(TAG, "Removed model: " + modelId)
    }

    /**
     * Check if a model exists in the JSON file
     */
    fun modelExists(modelId: String?, repo: String?): Boolean {
        val models =
            this.allModels
        return models.stream()
            .anyMatch { model: ModelInfo? -> model!!.modelId == modelId && model.repo == repo }
    }

    /**
     * Get a specific model by modelId and repo
     */
    fun getModel(modelId: String?, repo: String?): ModelInfo? {
        val models =
            this.allModels
        return models.stream()
            .filter { model: ModelInfo? -> model!!.modelId == modelId && model.repo == repo }
            .findFirst()
            .orElse(null)
    }

    /**
     * Clear all models from the JSON file
     */
    fun clearAllModels() {
        saveAllModels(ArrayList<ModelInfo>())
        Log.d(TAG, "Cleared all models from downloaded_models.json")
    }

    companion object {
        private const val TAG = "DownloadedModelsManager"
        private const val MODELS_FILE = "downloaded_models.json"
    }
}

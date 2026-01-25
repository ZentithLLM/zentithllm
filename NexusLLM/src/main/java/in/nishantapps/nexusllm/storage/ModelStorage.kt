package `in`.nishantapps.nexusllm.storage

import android.content.Context
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.utils.DownloadedModelsManager
import java.io.File


object ModelStorage {
    /**
     * Gets available models from downloaded_models.json and file system
     * Priority: downloaded_models.json > file system scan
     */
    fun getAvailableModels(context: Context): MutableList<ModelSpec?> {
        val models: MutableList<ModelSpec?> = ArrayList<ModelSpec?>()
        val addedModelIds: MutableSet<String?> = HashSet<String?>()


        // First, load from downloaded_models.json (primary source)
        val manager = DownloadedModelsManager(context)
        val downloadedModels = manager.allModels

        for (modelInfo in downloadedModels) {
            // Verify the file still exists
            if (modelInfo.filePath == null) continue
            val file = File(modelInfo.filePath!!)
            if (file.exists() && file.isFile && file.length() > 0) {
                val model = ModelSpec()
                model.modelId = modelInfo.modelId
                model.displayName = modelInfo.displayName
                model.format = modelInfo.format
                model.localPath = modelInfo.filePath
                models.add(model)
                addedModelIds.add(modelInfo.modelId)
            }
        }


        // Try loading from cache
        val cache = ModelListCache(context)
        val cached = cache.loadFromCache()
        if (cached != null && !cached.isEmpty()) {
            // Filter to only include models not already from JSON
            for (cachedModel in cached) {
                if (cachedModel != null && !addedModelIds.contains(cachedModel.modelId)) {
                    models.add(cachedModel)
                    addedModelIds.add(cachedModel.modelId)
                }
            }
            return models
        }


        // Fallback: scan file system for any models not in JSON
        try {
            // Scan internal app storage "models" directory (flat files)
            val modelsDir = File(context.getFilesDir(), "models")
            if (modelsDir.exists() && modelsDir.isDirectory()) {
                val flatFiles = modelsDir.listFiles { dir: File?, name: String? ->
                    name!!.endsWith(".gguf") || name.endsWith(".task")
                }
                if (flatFiles != null) {
                    for (f in flatFiles) {
                        // Skip the downloaded_models.json file
                        if (f.getName() == "downloaded_models.json") {
                            continue
                        }


                        // Only include files that exist and have content (size > 0)
                        if (!f.exists() || !f.isFile() || f.length() == 0L) {
                            continue
                        }


                        // Only add if not already in our list
                        if (addedModelIds.contains(f.getName())) {
                            continue
                        }

                        val model = ModelSpec()
                        model.modelId = f.getName()
                        val base = f.getName()
                        if (base.endsWith(".gguf")) {
                            model.modelName = base.replace(".gguf", "") + " (GGUF)"
                            model.format = "gguf"
                        } else if (base.endsWith(".task")) {
                            model.modelName = base.replace(".task", "") + " (MediaPipe)"
                            model.format = "task"
                        } else {
                            model.modelName = base
                            model.format = "unknown"
                        }
                        model.localPath = f.getAbsolutePath()
                        models.add(model)
                        addedModelIds.add(f.getName())
                    }
                }
            }

            // Legacy folder structure: scan "llms/{model}/..."
            val llmsDir = File(context.getFilesDir(), "llms")
            if (llmsDir.exists() && llmsDir.isDirectory()) {
                val modelDirs = llmsDir.listFiles { obj: File? -> obj!!.isDirectory() }
                if (modelDirs != null) {
                    for (modelDir in modelDirs) {
                        // Look for .task and .gguf files
                        val taskFiles =
                            modelDir.listFiles { dir: File?, name: String? ->
                                name!!.endsWith(".task")
                            }
                        val ggufFiles =
                            modelDir.listFiles { dir: File?, name: String? ->
                                name!!.endsWith(".gguf")
                            }

                        if (taskFiles != null) {
                            for (taskFile in taskFiles) {
                                // Only include files that exist and have content (size > 0)
                                if (!taskFile.exists() || !taskFile.isFile() || taskFile.length() == 0L) {
                                    continue
                                }

                                val modelId = modelDir.getName() + "/" + taskFile.getName()
                                if (addedModelIds.contains(modelId)) {
                                    continue
                                }

                                val model = ModelSpec()
                                model.modelId = modelId
                                model.modelName = modelDir.getName() + " (MediaPipe)"
                                model.format = "task"
                                model.localPath = taskFile.getAbsolutePath()
                                models.add(model)
                                addedModelIds.add(modelId)
                            }
                        }

                        if (ggufFiles != null) {
                            for (ggufFile in ggufFiles) {
                                // Only include files that exist and have content (size > 0)
                                if (!ggufFile.exists() || !ggufFile.isFile() || ggufFile.length() == 0L) {
                                    continue
                                }

                                val modelId = modelDir.getName() + "/" + ggufFile.getName()
                                if (addedModelIds.contains(modelId)) {
                                    continue
                                }

                                val model = ModelSpec()
                                model.modelId = modelId
                                model.modelName = modelDir.getName() + " (GGUF)"
                                model.format = "gguf"
                                model.localPath = ggufFile.getAbsolutePath()
                                models.add(model)
                                addedModelIds.add(modelId)
                            }
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }


        // Save to cache after successful scan
        if (!models.isEmpty()) {
            cache.saveToCache(models)
        }

        return models
    }

    /**
     * Get only downloaded models from downloaded_models.json
     * This returns models that were explicitly downloaded via HuggingFaceDownloader
     */
    fun getDownloadedModels(context: Context): MutableList<ModelSpec?> {
        val models: MutableList<ModelSpec?> = ArrayList<ModelSpec?>()

        val manager = DownloadedModelsManager(context)
        val downloadedModels = manager.allModels

        for (modelInfo in downloadedModels) {
            // Verify the file still exists
            if (modelInfo.filePath == null) continue
            val file = File(modelInfo.filePath!!)
            if (file.exists() && file.isFile && file.length() > 0) {
                val model = ModelSpec()
                model.modelId = modelInfo.modelId
                model.modelName = modelInfo.displayName
                model.format = modelInfo.format
                model.localPath = modelInfo.filePath
                models.add(model)
            }
        }

        return models
    }

    val availableModels: MutableList<ModelSpec?>
        /**
         * Legacy method for backward compatibility
         */
        get() =// Return empty list - caller should use getAvailableModels(Context) instead
            ArrayList<ModelSpec?>()
}

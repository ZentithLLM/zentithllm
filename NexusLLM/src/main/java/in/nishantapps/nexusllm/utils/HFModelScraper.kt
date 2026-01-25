package `in`.nishantapps.nexusllm.utils

import android.content.Context
import com.google.android.gms.tasks.OnFailureListener
import com.google.android.gms.tasks.OnSuccessListener
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.QuerySnapshot
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.nishantapps.nexusllm.models.FirestoreGGUFModel
import `in`.nishantapps.nexusllm.models.GGUFModelFile
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

/**
 * Scrapes HuggingFace models and collects at least 400 model files
 */
class HFModelScraper(private val context: Context, private val callback: ScraperCallback) {
    private val collectedModels: MutableList<FirestoreGGUFModel?>

    interface ScraperCallback {
        fun onLog(message: String?)
        fun onProgress(current: Int, total: Int)
        fun onComplete(totalModels: Int)
        fun onError(errorMessage: String?)
    }

    interface FirestoreCallback {
        fun onLog(message: String?)
        fun onProgress(current: Int, total: Int)
        fun onComplete()
        fun onError(errorMessage: String?)
    }

    init {
        this.collectedModels = ArrayList<FirestoreGGUFModel?>()
    }

    fun startScraping() {
        Thread(Runnable {
            try {
                callback.onLog("Fetching models from Firestore...")
                scrapeModelsFromFirestore()
            } catch (e: Exception) {
                callback.onError(e.message)
                e.printStackTrace()
            }
        }).start()
    }

    private fun scrapeModelsFromFirestore() {
        val firestore = FirebaseFirestore.getInstance()

        firestore.collection("gguf_models")
            .get()
            .addOnSuccessListener(OnSuccessListener { querySnapshot: QuerySnapshot? ->
                callback.onLog("Found " + querySnapshot!!.size() + " models in Firestore")
                Thread(Runnable {
                    try {
                        var processedCount = 0
                        var updatedCount = 0

                        for (doc in querySnapshot.getDocuments()) {
                            try {
                                val repoId = doc.getString("repo_id")
                                val totalSizeGb = doc.getDouble("total_size_gb")

                                if (repoId == null) continue


                                // Skip if already has size
                                if (totalSizeGb != null && totalSizeGb > 0) {
                                    callback.onLog(
                                        "[SKIP] " + repoId + " already has size: " + String.format(
                                            "%.2f GB",
                                            totalSizeGb
                                        )
                                    )
                                    processedCount++
                                    continue
                                }

                                callback.onLog("Fetching .gguf file sizes for: " + repoId)


                                // Fetch only .gguf files
                                val ggufFiles: MutableList<GGUFModelFile> =
                                    fetchGGUFFilesOnly(repoId)
                                if (!ggufFiles.isEmpty()) {
                                    // Calculate total size
                                    var totalSize: Long = 0
                                    for (file in ggufFiles) {
                                        totalSize += file.size_bytes
                                    }
                                    val sizeGB = totalSize / (1024.0 * 1024.0 * 1024.0)

                                    val model: FirestoreGGUFModel = FirestoreGGUFModel()
                                    model.repo_id = repoId
                                    model.downloads =
                                        doc.getLong("downloads") ?: 0L
                                    model.likes =
                                        doc.getLong("likes") ?: 0L
                                    val filesList = ArrayList<GGUFModelFile?>()
                                    filesList.addAll(ggufFiles)
                                    model.files = filesList
                                    model.total_size_gb = sizeGB

                                    collectedModels.add(model)
                                    updatedCount++

                                    callback.onLog(
                                        "Updated: " + repoId + " (" + ggufFiles.size + " .gguf files, " + String.format(
                                            "%.2f GB",
                                            sizeGB
                                        ) + ")"
                                    )
                                } else {
                                    callback.onLog("[WARN] No .gguf files found for: " + repoId)
                                }

                                processedCount++
                                callback.onProgress(processedCount, querySnapshot.size())


                                // Rate limiting
                                Thread.sleep(300)
                            } catch (e: Exception) {
                                callback.onLog("[ERROR] Failed to process model: " + e.message)
                            }
                        }


                        // Save to SharedPreferences
                        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                        val gson = Gson()
                        val json = gson.toJson(collectedModels)
                        prefs.edit().putString(KEY_MODELS, json).apply()

                        callback.onLog("\n[COMPLETE] Processed " + processedCount + " models")
                        callback.onLog("Updated " + updatedCount + " models with .gguf file sizes")
                        callback.onComplete(updatedCount)
                    } catch (e: Exception) {
                        callback.onError("Error processing models: " + e.message)
                        e.printStackTrace()
                    }
                }).start()
            })
            .addOnFailureListener(OnFailureListener { e: Exception? ->
                callback.onError("Failed to fetch from Firestore: " + e!!.message)
            })
    }

    private fun fetchModelsFromAPI(urlString: String?): MutableList<MutableMap<String?, Any?>?>? {
        try {
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.setRequestMethod("GET")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.setConnectTimeout(10000)
            connection.setReadTimeout(10000)

            val responseCode = connection.getResponseCode()
            if (responseCode != 200) {
                callback.onLog("[WARN] API response code: " + responseCode)
                return null
            }

            val reader = BufferedReader(InputStreamReader(connection.getInputStream()))
            val response = StringBuilder()
            var line: String?
            while ((reader.readLine().also { line = it }) != null) {
                response.append(line)
            }
            reader.close()


            // Parse JSON response
            val gson = Gson()
            val listType =
                object : TypeToken<MutableList<MutableMap<String?, Any?>?>?>() {}.getType()
            return gson.fromJson<MutableList<MutableMap<String?, Any?>?>?>(
                response.toString(),
                listType
            )
        } catch (e: Exception) {
            callback.onLog("[ERROR] Failed to fetch from API: " + e.message)
            return null
        }
    }

    private fun fetchModelFiles(modelId: String): MutableList<GGUFModelFile?> {
        val files: MutableList<GGUFModelFile?> = ArrayList<GGUFModelFile?>()
        try {
            val urlString = "https://huggingface.co/api/models/" + modelId + "/tree/main"
            callback.onLog("Files URL: " + urlString)
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.setRequestMethod("GET")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.setConnectTimeout(5000)
            connection.setReadTimeout(5000)

            if (connection.getResponseCode() != 200) {
                callback.onLog("[WARN] Failed to fetch files, HTTP " + connection.getResponseCode())
                return files
            }

            val reader = BufferedReader(InputStreamReader(connection.getInputStream()))
            val response = StringBuilder()
            var line: String?
            while ((reader.readLine().also { line = it }) != null) {
                response.append(line)
            }
            reader.close()

            val gson = Gson()
            val listType =
                object : TypeToken<MutableList<MutableMap<String?, Any?>?>?>() {}.getType()
            val fileList = gson.fromJson<MutableList<MutableMap<String?, Any?>>?>(
                response.toString(),
                listType
            )

            if (fileList != null) {
                for (fileData in fileList) {
                    val type = fileData.get("type") as String?
                    if ("file" == type) {
                        val fileName = fileData.get("name") as String?
                        if (fileName != null && (fileName.endsWith(".gguf") || fileName.endsWith(".safetensors"))) {
                            val modelFile: GGUFModelFile = GGUFModelFile()
                            modelFile.name = fileName
                            modelFile.size_bytes =
                                (fileData.getOrDefault("size", 0) as Number).toLong()
                            files.add(modelFile)
                        }
                    }
                }
            }
        } catch (e: Exception) {
            // Silently fail for individual model files
        }
        return files
    }

    private fun fetchGGUFFilesOnly(modelId: String): MutableList<GGUFModelFile> {
        val files: MutableList<GGUFModelFile> = ArrayList<GGUFModelFile>()
        try {
            val urlString = "https://huggingface.co/api/models/" + modelId + "/tree/main"
            callback.onLog("Fetching from: " + urlString)
            val url = URL(urlString)
            val connection = url.openConnection() as HttpURLConnection
            connection.setRequestMethod("GET")
            connection.setRequestProperty("User-Agent", "Mozilla/5.0")
            connection.setConnectTimeout(10000)
            connection.setReadTimeout(10000)

            if (connection.getResponseCode() != 200) {
                callback.onLog("[WARN] Failed to fetch files, HTTP " + connection.getResponseCode())
                return files
            }

            val reader = BufferedReader(InputStreamReader(connection.getInputStream()))
            val response = StringBuilder()
            var line: String?
            while ((reader.readLine().also { line = it }) != null) {
                response.append(line)
            }
            reader.close()

            val gson = Gson()
            val listType =
                object : TypeToken<MutableList<MutableMap<String?, Any?>?>?>() {}.getType()
            val fileList = gson.fromJson<MutableList<MutableMap<String?, Any?>>?>(
                response.toString(),
                listType
            )

            if (fileList != null) {
                for (fileData in fileList) {
                    val type = fileData.get("type") as String?
                    if ("file" == type) {
                        val fileName = fileData.get("name") as String?
                        // Only process .gguf files
                        if (fileName != null && fileName.endsWith(".gguf")) {
                            val modelFile: GGUFModelFile = GGUFModelFile()
                            modelFile.name = fileName
                            modelFile.size_bytes =
                                (fileData.getOrDefault("size", 0) as Number).toLong()
                            files.add(modelFile)

                            val fileSizeGB: Double =
                                modelFile.size_bytes / (1024.0 * 1024.0 * 1024.0)
                            callback.onLog(
                                "  - " + fileName + " (" + String.format(
                                    "%.2f GB",
                                    fileSizeGB
                                ) + ")"
                            )
                        }
                    }
                }
            }
        } catch (e: Exception) {
            callback.onLog("[ERROR] Failed to fetch files for " + modelId + ": " + e.message)
        }
        return files
    }

    companion object {
        private const val HF_API_URL = "https://huggingface.co/api/models"
        private const val TARGET_FILES = 400
        private const val PREFS_NAME = "hf_scraped_models"
        private const val KEY_MODELS = "scraped_models_json"
        fun uploadCollectedModelsToFirestore(context: Context, callback: FirestoreCallback) {
            Thread(Runnable {
                try {
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    val json = prefs.getString(KEY_MODELS, null)

                    if (json == null) {
                        callback.onError("No scraped models found. Please run scraping first.")
                        return@Runnable
                    }

                    val gson = Gson()
                    val listType =
                        object : TypeToken<MutableList<FirestoreGGUFModel?>?>() {}.getType()
                    val models: MutableList<FirestoreGGUFModel>? =
                        gson.fromJson<MutableList<FirestoreGGUFModel>?>(json, listType)

                    if (models == null || models.isEmpty()) {
                        callback.onError("No models to upload")
                        return@Runnable
                    }

                    callback.onLog("Starting batch upload of " + models.size + " models to Firestore...")
                    callback.onLog("Checking existing models to avoid overwriting data with sizes...")

                    val firestore = FirebaseFirestore.getInstance()


                    // First, check which models already exist in Firestore
                    firestore.collection("gguf_models")
                        .get()
                        .addOnSuccessListener(OnSuccessListener { querySnapshot: QuerySnapshot? ->
                            // Build a set of existing model IDs that have total_size_gb
                            val existingModelsWithSize: MutableSet<String?> = HashSet<String?>()
                            for (doc in querySnapshot!!.getDocuments()) {
                                val repoId = doc.getString("repo_id")
                                val totalSizeGb = doc.getDouble("total_size_gb")
                                if (repoId != null && totalSizeGb != null && totalSizeGb > 0) {
                                    existingModelsWithSize.add(repoId)
                                }
                            }

                            callback.onLog("Found " + existingModelsWithSize.size + " models with existing sizes")


                            // Filter out models that already have sizes
                            val modelsToUpdate: MutableList<FirestoreGGUFModel> =
                                ArrayList<FirestoreGGUFModel>()
                            var skippedCount = 0
                            for (model in models) {
                                if (existingModelsWithSize.contains(model.repo_id)) {
                                    skippedCount++
                                } else {
                                    modelsToUpdate.add(model)
                                }
                            }

                            callback.onLog("Skipping " + skippedCount + " models that already have sizes")
                            callback.onLog("Uploading " + modelsToUpdate.size + " new/updated models")

                            if (modelsToUpdate.isEmpty()) {
                                callback.onLog("[INFO] No new models to upload - all models already have sizes!")
                                callback.onComplete()
                                return@OnSuccessListener
                            }


                            // Use WriteBatch for atomic writes
                            val batch = firestore.batch()

                            for (model in modelsToUpdate) {
                                if (model.repo_id == null) continue
                                val modelMap: MutableMap<String?, Any?> = HashMap<String?, Any?>()
                                modelMap.put("repo_id", model.repo_id)
                                modelMap.put("downloads", model.downloads)
                                modelMap.put("likes", model.likes)

                                val safeFiles = ArrayList<GGUFModelFile>()
                                model.files?.filterNotNullTo(safeFiles)

                                modelMap.put("total_files", safeFiles.size)
                                modelMap.put("total_size_gb", model.total_size_gb)
                                modelMap.put("files", convertFilesToMap(safeFiles))
                                modelMap.put("timestamp", System.currentTimeMillis())

                                val docRef = firestore
                                    .collection("gguf_models")
                                    .document(model.repo_id!!.replace("/", "_"))
                                batch.set(docRef, modelMap)
                            }


                            // Commit the batch
                            batch.commit()
                                .addOnSuccessListener(OnSuccessListener { aVoid: Void? ->
                                    callback.onLog("[SUCCESS] " + modelsToUpdate.size + " models uploaded!")
                                    callback.onProgress(modelsToUpdate.size, modelsToUpdate.size)
                                    callback.onComplete()
                                })
                                .addOnFailureListener(OnFailureListener { e: Exception? ->
                                    callback.onError("Batch upload failed: " + e!!.message)
                                    callback.onLog("[ERROR] Batch commit failed: " + e.message)
                                })
                        })
                        .addOnFailureListener(OnFailureListener { e: Exception? ->
                            callback.onError("Failed to check existing models: " + e!!.message)
                        })
                } catch (e: Exception) {
                    callback.onError(e.message)
                    e.printStackTrace()
                }
            }).start()
        }

        private fun convertFilesToMap(files: MutableList<GGUFModelFile>): MutableList<MutableMap<String?, Any?>?> {
            val result: MutableList<MutableMap<String?, Any?>?> =
                ArrayList<MutableMap<String?, Any?>?>()
            for (file in files) {
                val fileMap: MutableMap<String?, Any?> = HashMap<String?, Any?>()
                fileMap.put("name", file.name)
                fileMap.put("size_bytes", file.size_bytes)
                result.add(fileMap)
            }
            return result
        }
    }
}

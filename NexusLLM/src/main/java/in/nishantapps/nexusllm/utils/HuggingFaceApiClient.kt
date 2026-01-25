package `in`.nishantapps.nexusllm.utils

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import `in`.nishantapps.nexusllm.models.HFFileInfo
import `in`.nishantapps.nexusllm.models.HFModel
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.TimeUnit

class HuggingFaceApiClient {
    private val client: OkHttpClient

    init {
        this.client = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    /**
     * Search for GGUF models on HuggingFace
     */
    @Throws(IOException::class)
    fun searchGgufModels(query: String?, limit: Int): MutableList<HFModel?> {
        return searchModels(query, limit, null, "gguf")
    }

    /**
     * Search for vision models (image-text-to-text) in GGUF format
     */
    @Throws(IOException::class)
    fun searchVisionGgufModels(limit: Int): MutableList<HFModel?> {
        return searchModels("", limit, "image-text-to-text", "gguf")
    }

    /**
     * Generic search method with filters
     * @param query Search query
     * @param limit Maximum number of results
     * @param pipelineTag Pipeline tag filter (e.g., "image-text-to-text", "text-generation")
     * @param library Library filter (e.g., "gguf", "transformers")
     */
    @Throws(IOException::class)
    fun searchModels(
        query: String?,
        limit: Int,
        pipelineTag: String?,
        library: String?
    ): MutableList<HFModel?> {
        val models: MutableList<HFModel?> = ArrayList<HFModel?>()

        try {
            // Build URL with filters
            val urlBuilder: StringBuilder = StringBuilder(API_BASE)
            urlBuilder.append("?limit=").append(limit)

            if (query != null && !query.isEmpty()) {
                urlBuilder.append("&search=").append(query.replace(" ", "%20"))
            }

            if (pipelineTag != null && !pipelineTag.isEmpty()) {
                urlBuilder.append("&pipeline_tag=").append(pipelineTag)
            }

            if (library != null && !library.isEmpty()) {
                urlBuilder.append("&library=").append(library)
            }


            val url = urlBuilder.toString()
            Log.d(TAG, "Fetching from: " + url)

            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "Mozilla/5.0")
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful && response.body != null) {
                val jsonData = response.body!!.string()
                val jsonArray: JsonArray? =
                    gson.fromJson<JsonArray?>(jsonData, JsonArray::class.java)

                if (jsonArray != null) {
                    for (i in 0..<jsonArray.size()) {
                        val obj = jsonArray.get(i).getAsJsonObject()
                        val model: HFModel? = parseModelFromJson(obj)
                        if (model != null) {
                            models.add(model)
                        }
                    }
                }
                Log.d(TAG, "Found " + models.size + " models")
            } else {
                Log.e(TAG, "API Error: " + response.code)
            }
            response.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching models", e)
        }

        return models
    }

    /**
     * Get files for a specific model with detailed information
     */
    @Throws(IOException::class)
    fun getModelFilesWithInfo(repo: String): MutableList<HFFileInfo> {
        val files: MutableList<HFFileInfo> = ArrayList<HFFileInfo>()

        try {
            val url =
                "https://huggingface.co/api/models/" + repo + "?blobs=true" // blobs=true returns LFS metadata and sizes

            val request = Request.Builder()
                .url(url)
                .addHeader("User-Agent", "Mozilla/5.0")
                .build()

            val response = client.newCall(request).execute()

            if (response.isSuccessful && response.body != null) {
                val jsonData = response.body!!.string()
                val obj: JsonObject? = gson.fromJson<JsonObject?>(jsonData, JsonObject::class.java)

                if (obj != null && obj.has("siblings")) {
                    val siblings = obj.getAsJsonArray("siblings")
                    for (i in 0..<siblings.size()) {
                        val file = siblings.get(i).getAsJsonObject()
                        if (!file.has("rfilename")) {
                            continue
                        }

                        val filename = file.get("rfilename").getAsString()
                        // Filter for GGUF and task files only
                        if (!(filename.endsWith(".gguf") || filename.endsWith(".task"))) {
                            continue
                        }

                        val fileInfo = HFFileInfo()
                        fileInfo.filename = filename

                        // Prefer explicit size; else lfs.size if present; else HEAD
                        if (file.has("size")) {
                            fileInfo.size = file.get("size").getAsLong()
                        } else if (file.has("lfs") && file.get("lfs").isJsonObject()) {
                            val lfsObj = file.getAsJsonObject("lfs")
                            if (lfsObj.has("size")) {
                                fileInfo.size = lfsObj.get("size").getAsLong()
                            }
                        }

                        // Capture blobId / oid if present
                        if (file.has("blobId")) {
                            fileInfo.oid = file.get("blobId").getAsString()
                        } else if (file.has("oid")) {
                            fileInfo.oid = file.get("oid").getAsString()
                        }

                        if (fileInfo.size <= 0) {
                            val sizeFromHead = fetchFileSizeHead(repo, filename)
                            fileInfo.size = sizeFromHead
                        }

                        if (fileInfo.size > 0) {
                            files.add(fileInfo)
                        }
                    }
                }


                // Get lastModified from model metadata
                if (obj!!.has("lastModified") && !obj.get("lastModified").isJsonNull()) {
                    val lastModified = obj.get("lastModified").getAsString()
                    for (file in files) {
                        file.lastModified = lastModified
                    }
                }

                Log.d(TAG, "Found " + files.size + " compatible files for " + repo)
            } else {
                Log.e(TAG, "API Error: " + response.code)
            }
            response.close()
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching model files", e)
        }

        return files
    }

    /**
     * Get files for a specific model (legacy method - returns only filenames)
     */
    @Throws(IOException::class)
    fun getModelFiles(repo: String): MutableList<String?> {
        val fileInfos: MutableList<HFFileInfo> = getModelFilesWithInfo(repo)
        val files: MutableList<String?> = ArrayList<String?>()
        for (info in fileInfos) {
            files.add(info.filename)
        }
        return files
    }

    private fun parseModelFromJson(obj: JsonObject): HFModel? {
        try {
            if (!obj.has("id")) return null

            val model = HFModel()
            model.id = obj.get("id").getAsString()

            if (obj.has("author")) {
                model.author = obj.get("author").getAsString()
            }

            if (obj.has("description") && !obj.get("description").isJsonNull()) {
                model.description = obj.get("description").getAsString()
            }

            if (obj.has("downloads")) {
                model.downloads = obj.get("downloads").getAsLong()
            }

            if (obj.has("likes")) {
                model.likes = obj.get("likes").getAsLong()
            }

            if (obj.has("lastModified") && !obj.get("lastModified").isJsonNull()) {
                model.lastModified = obj.get("lastModified").getAsString()
            }

            if (obj.has("createdAt") && !obj.get("createdAt").isJsonNull()) {
                model.createdAt = obj.get("createdAt").getAsString()
            }


            // Check if it's a model (not a dataset)
            if (obj.has("library_name") && !obj.get("library_name").isJsonNull()) {
                model.library = obj.get("library_name").getAsString()
            }


            // Get model type/pipeline tag
            if (obj.has("pipeline_tag") && !obj.get("pipeline_tag").isJsonNull()) {
                model.modelType = obj.get("pipeline_tag").getAsString()
            }

            return model
        } catch (e: Exception) {
            Log.e(TAG, "Error parsing model", e)
            return null
        }
    }

    /**
     * Fetch file size via HEAD request to Hugging Face. Returns -1 if unavailable.
     */
    private fun fetchFileSizeHead(repo: String, filename: String?): Long {
        val url = String.format("https://huggingface.co/%s/resolve/main/%s", repo, filename)
        try {
            val request = Request.Builder()
                .url(url)
                .head()
                .addHeader("User-Agent", "Mozilla/5.0")
                .build()

            val response = client.newCall(request).execute()
            if (response.isSuccessful) {
                val length = response.header("Content-Length")
                if (length != null && !length.isEmpty()) {
                    try {
                        val size = length.toLong()
                        response.close()
                        return size
                    } catch (ignored: NumberFormatException) {
                        // fall through to return -1
                    }
                }
                response.close()
            }
        } catch (e: Exception) {
            Log.w(TAG, "HEAD size fetch failed for " + repo + "/" + filename, e)
        }
        return -1
    }

    companion object {
        private const val TAG = "HFApiClient"
        private const val API_BASE = "https://huggingface.co/api/models"
        private val gson = Gson()
    }
}

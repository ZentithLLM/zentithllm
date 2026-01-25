package `in`.nishantapps.nexusllm.api

import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.nishantapps.nexusllm.models.HuggingFaceModel
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class HuggingFaceAPI {
    private val client: OkHttpClient
    private val gson: Gson
    private val executor: ExecutorService
    private val mainHandler: Handler

    interface ModelsCallback {
        fun onSuccess(models: MutableList<HuggingFaceModel?>?)
        fun onError(error: String?)
    }

    interface ModelDetailsCallback {
        fun onSuccess(model: HuggingFaceModel?)
        fun onError(error: String?)
    }

    init {
        this.client = OkHttpClient.Builder()
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
        this.gson = Gson()
        this.executor = Executors.newSingleThreadExecutor()
        this.mainHandler = Handler(Looper.getMainLooper())
    }

    /**
     * Fetch popular GGUF models from HuggingFace
     */
    fun fetchPopularGGUFModels(callback: ModelsCallback) {
        fetchModels("gguf", "downloads", 50, callback)
    }

    /**
     * Fetch models with specific filters
     * @param tag Filter by tag (e.g., "gguf", "task")
     * @param sort Sort by (e.g., "downloads", "likes", "lastModified")
     * @param limit Number of results
     */
    fun fetchModels(tag: String?, sort: String?, limit: Int, callback: ModelsCallback) {
        executor.execute {
            try {
                val urlBuilder: StringBuilder = StringBuilder(MODELS_ENDPOINT)
                urlBuilder.append("?limit=").append(limit)

                if (tag != null && !tag.isEmpty()) {
                    urlBuilder.append("&filter=").append(tag)
                }

                if (sort != null && !sort.isEmpty()) {
                    urlBuilder.append("&sort=").append(sort)
                    urlBuilder.append("&direction=-1") // descending
                }

                val url = urlBuilder.toString()
                Log.d(TAG, "Fetching models from: " + url)

                val request = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "ZentithLLM/1.0")
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    val error = "HTTP " + response.code + ": " + response.message
                    Log.e(TAG, "Error fetching models: " + error)
                    mainHandler.post { callback.onError(error) }
                    response.close()
                    return@execute
                }

                val responseBody = response.body!!.string()
                response.close()

                val listType = object : TypeToken<MutableList<HuggingFaceModel?>?>() {}.getType()
                val models: MutableList<HuggingFaceModel> =
                    gson.fromJson<MutableList<HuggingFaceModel>>(responseBody, listType)

                // Filter to only models with .gguf or .task files
                val filteredModels: MutableList<HuggingFaceModel?> = ArrayList<HuggingFaceModel?>()
                for (model in models) {
                    if (model.ggufFileCount > 0 || model.taskFileCount > 0) {
                        filteredModels.add(model)
                    }
                }

                Log.d(TAG, "Fetched " + filteredModels.size + " models")
                mainHandler.post { callback.onSuccess(filteredModels) }
            } catch (e: IOException) {
                Log.e(TAG, "Network error", e)
                mainHandler.post { callback.onError("Network error: " + e.message) }
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing response", e)
                mainHandler.post { callback.onError("Error: " + e.message) }
            }
        }
    }

    /**
     * Fetch detailed information about a specific model including its files
     */
    fun fetchModelDetails(modelId: String?, callback: ModelDetailsCallback) {
        executor.execute {
            try {
                val url = MODELS_ENDPOINT + "/" + modelId
                Log.d(TAG, "Fetching model details from: " + url)

                val request = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "ZentithLLM/1.0")
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    val error = "HTTP " + response.code + ": " + response.message
                    Log.e(TAG, "Error fetching model details: " + error)
                    mainHandler.post { callback.onError(error) }
                    response.close()
                    return@execute
                }

                val responseBody = response.body!!.string()
                response.close()

                val model: HuggingFaceModel =
                    gson.fromJson<HuggingFaceModel>(responseBody, HuggingFaceModel::class.java)

                Log.d(TAG, "Fetched details for: " + model.id)
                mainHandler.post { callback.onSuccess(model) }
            } catch (e: IOException) {
                Log.e(TAG, "Network error", e)
                mainHandler.post { callback.onError("Network error: " + e.message) }
            } catch (e: Exception) {
                Log.e(TAG, "Error parsing response", e)
                mainHandler.post { callback.onError("Error: " + e.message) }
            }
        }
    }

    /**
     * Search models by query
     */
    fun searchModels(query: String?, callback: ModelsCallback) {
        executor.execute {
            try {
                val url = MODELS_ENDPOINT + "?search=" + query + "&limit=30"
                Log.d(TAG, "Searching models: " + url)

                val request = Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "ZentithLLM/1.0")
                    .build()

                val response = client.newCall(request).execute()

                if (!response.isSuccessful) {
                    val error = "HTTP " + response.code + ": " + response.message
                    mainHandler.post { callback.onError(error) }
                    response.close()
                    return@execute
                }

                val responseBody = response.body!!.string()
                response.close()

                val listType = object : TypeToken<MutableList<HuggingFaceModel?>?>() {}.getType()
                val models: MutableList<HuggingFaceModel> =
                    gson.fromJson<MutableList<HuggingFaceModel>>(responseBody, listType)

                // Filter to only models with .gguf or .task files
                val filteredModels: MutableList<HuggingFaceModel?> = ArrayList<HuggingFaceModel?>()
                for (model in models) {
                    if (model.ggufFileCount > 0 || model.taskFileCount > 0) {
                        filteredModels.add(model)
                    }
                }

                mainHandler.post { callback.onSuccess(filteredModels) }
            } catch (e: Exception) {
                Log.e(TAG, "Error searching", e)
                mainHandler.post { callback.onError("Error: " + e.message) }
            }
        }
    }

    fun shutdown() {
        executor.shutdown()
    }

    companion object {
        private const val TAG = "HuggingFaceAPI"
        private const val BASE_URL = "https://huggingface.co/api"
        private val MODELS_ENDPOINT: String = BASE_URL + "/models"
    }
}

package in.nishantapps.zentithllmai.api;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import in.nishantapps.zentithllmai.models.HuggingFaceModel;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HuggingFaceAPI {
    private static final String TAG = "HuggingFaceAPI";
    private static final String BASE_URL = "https://huggingface.co/api";
    private static final String MODELS_ENDPOINT = BASE_URL + "/models";

    private final OkHttpClient client;
    private final Gson gson;
    private final ExecutorService executor;
    private final Handler mainHandler;

    public interface ModelsCallback {
        void onSuccess(List<HuggingFaceModel> models);
        void onError(String error);
    }

    public interface ModelDetailsCallback {
        void onSuccess(HuggingFaceModel model);
        void onError(String error);
    }

    public HuggingFaceAPI() {
        this.client = new OkHttpClient.Builder()
                .followRedirects(true)
                .followSslRedirects(true)
                .build();
        this.gson = new Gson();
        this.executor = Executors.newSingleThreadExecutor();
        this.mainHandler = new Handler(Looper.getMainLooper());
    }

    /**
     * Fetch popular GGUF models from HuggingFace
     */
    public void fetchPopularGGUFModels(ModelsCallback callback) {
        fetchModels("gguf", "downloads", 50, callback);
    }

    /**
     * Fetch models with specific filters
     * @param tag Filter by tag (e.g., "gguf", "task")
     * @param sort Sort by (e.g., "downloads", "likes", "lastModified")
     * @param limit Number of results
     */
    public void fetchModels(String tag, String sort, int limit, ModelsCallback callback) {
        executor.execute(() -> {
            try {
                StringBuilder urlBuilder = new StringBuilder(MODELS_ENDPOINT);
                urlBuilder.append("?limit=").append(limit);
                
                if (tag != null && !tag.isEmpty()) {
                    urlBuilder.append("&filter=").append(tag);
                }
                
                if (sort != null && !sort.isEmpty()) {
                    urlBuilder.append("&sort=").append(sort);
                    urlBuilder.append("&direction=-1"); // descending
                }

                String url = urlBuilder.toString();
                Log.d(TAG, "Fetching models from: " + url);

                Request request = new Request.Builder()
                        .url(url)
                        .addHeader("User-Agent", "ZentithLLM/1.0")
                        .build();

                Response response = client.newCall(request).execute();
                
                if (!response.isSuccessful()) {
                    String error = "HTTP " + response.code() + ": " + response.message();
                    Log.e(TAG, "Error fetching models: " + error);
                    mainHandler.post(() -> callback.onError(error));
                    response.close();
                    return;
                }

                String responseBody = response.body().string();
                response.close();

                Type listType = new TypeToken<List<HuggingFaceModel>>(){}.getType();
                List<HuggingFaceModel> models = gson.fromJson(responseBody, listType);

                // Filter to only models with .gguf or .task files
                List<HuggingFaceModel> filteredModels = new ArrayList<>();
                for (HuggingFaceModel model : models) {
                    if (model.getGgufFileCount() > 0 || model.getTaskFileCount() > 0) {
                        filteredModels.add(model);
                    }
                }

                Log.d(TAG, "Fetched " + filteredModels.size() + " models");
                mainHandler.post(() -> callback.onSuccess(filteredModels));

            } catch (IOException e) {
                Log.e(TAG, "Network error", e);
                mainHandler.post(() -> callback.onError("Network error: " + e.getMessage()));
            } catch (Exception e) {
                Log.e(TAG, "Error parsing response", e);
                mainHandler.post(() -> callback.onError("Error: " + e.getMessage()));
            }
        });
    }

    /**
     * Fetch detailed information about a specific model including its files
     */
    public void fetchModelDetails(String modelId, ModelDetailsCallback callback) {
        executor.execute(() -> {
            try {
                String url = MODELS_ENDPOINT + "/" + modelId;
                Log.d(TAG, "Fetching model details from: " + url);

                Request request = new Request.Builder()
                        .url(url)
                        .addHeader("User-Agent", "ZentithLLM/1.0")
                        .build();

                Response response = client.newCall(request).execute();
                
                if (!response.isSuccessful()) {
                    String error = "HTTP " + response.code() + ": " + response.message();
                    Log.e(TAG, "Error fetching model details: " + error);
                    mainHandler.post(() -> callback.onError(error));
                    response.close();
                    return;
                }

                String responseBody = response.body().string();
                response.close();

                HuggingFaceModel model = gson.fromJson(responseBody, HuggingFaceModel.class);
                
                Log.d(TAG, "Fetched details for: " + model.id);
                mainHandler.post(() -> callback.onSuccess(model));

            } catch (IOException e) {
                Log.e(TAG, "Network error", e);
                mainHandler.post(() -> callback.onError("Network error: " + e.getMessage()));
            } catch (Exception e) {
                Log.e(TAG, "Error parsing response", e);
                mainHandler.post(() -> callback.onError("Error: " + e.getMessage()));
            }
        });
    }

    /**
     * Search models by query
     */
    public void searchModels(String query, ModelsCallback callback) {
        executor.execute(() -> {
            try {
                String url = MODELS_ENDPOINT + "?search=" + query + "&limit=30";
                Log.d(TAG, "Searching models: " + url);

                Request request = new Request.Builder()
                        .url(url)
                        .addHeader("User-Agent", "ZentithLLM/1.0")
                        .build();

                Response response = client.newCall(request).execute();
                
                if (!response.isSuccessful()) {
                    String error = "HTTP " + response.code() + ": " + response.message();
                    mainHandler.post(() -> callback.onError(error));
                    response.close();
                    return;
                }

                String responseBody = response.body().string();
                response.close();

                Type listType = new TypeToken<List<HuggingFaceModel>>(){}.getType();
                List<HuggingFaceModel> models = gson.fromJson(responseBody, listType);

                // Filter to only models with .gguf or .task files
                List<HuggingFaceModel> filteredModels = new ArrayList<>();
                for (HuggingFaceModel model : models) {
                    if (model.getGgufFileCount() > 0 || model.getTaskFileCount() > 0) {
                        filteredModels.add(model);
                    }
                }

                mainHandler.post(() -> callback.onSuccess(filteredModels));

            } catch (Exception e) {
                Log.e(TAG, "Error searching", e);
                mainHandler.post(() -> callback.onError("Error: " + e.getMessage()));
            }
        });
    }

    public void shutdown() {
        executor.shutdown();
    }
}

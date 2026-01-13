package in.nishantapps.zentithllmai.utils;

import android.util.Log;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import in.nishantapps.zentithllmai.models.HFModel;
import in.nishantapps.zentithllmai.models.HFFileInfo;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class HuggingFaceApiClient {
    private static final String TAG = "HFApiClient";
    private static final String API_BASE = "https://huggingface.co/api/models";
    private static final Gson gson = new Gson();
    
    private OkHttpClient client;

    public HuggingFaceApiClient() {
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(30, TimeUnit.SECONDS)
                .followRedirects(true)
                .followSslRedirects(true)
                .build();
    }

    /**
     * Search for GGUF models on HuggingFace
     */
    public List<HFModel> searchGgufModels(String query, int limit) throws IOException {
        return searchModels(query, limit, null, "gguf");
    }

    /**
     * Search for vision models (image-text-to-text) in GGUF format
     */
    public List<HFModel> searchVisionGgufModels(int limit) throws IOException {
        return searchModels("", limit, "image-text-to-text", "gguf");
    }

    /**
     * Generic search method with filters
     * @param query Search query
     * @param limit Maximum number of results
     * @param pipelineTag Pipeline tag filter (e.g., "image-text-to-text", "text-generation")
     * @param library Library filter (e.g., "gguf", "transformers")
     */
    public List<HFModel> searchModels(String query, int limit, String pipelineTag, String library) throws IOException {
        List<HFModel> models = new ArrayList<>();
        
        try {
            // Build URL with filters
            StringBuilder urlBuilder = new StringBuilder(API_BASE);
            urlBuilder.append("?limit=").append(limit);
            
            if (query != null && !query.isEmpty()) {
                urlBuilder.append("&search=").append(query.replace(" ", "%20"));
            }
            
            if (pipelineTag != null && !pipelineTag.isEmpty()) {
                urlBuilder.append("&pipeline_tag=").append(pipelineTag);
            }
            
            if (library != null && !library.isEmpty()) {
                urlBuilder.append("&library=").append(library);
            }

            
            String url = urlBuilder.toString();
            Log.d(TAG, "Fetching from: " + url);
            
            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "Mozilla/5.0")
                    .build();
            
            Response response = client.newCall(request).execute();
            
            if (response.isSuccessful() && response.body() != null) {
                String jsonData = response.body().string();
                JsonArray jsonArray = gson.fromJson(jsonData, JsonArray.class);
                
                if (jsonArray != null) {
                    for (int i = 0; i < jsonArray.size(); i++) {
                        JsonObject obj = jsonArray.get(i).getAsJsonObject();
                        HFModel model = parseModelFromJson(obj);
                        if (model != null) {
                            models.add(model);
                        }
                    }
                }
                Log.d(TAG, "Found " + models.size() + " models");
            } else {
                Log.e(TAG, "API Error: " + response.code());
            }
            response.close();
        } catch (Exception e) {
            Log.e(TAG, "Error fetching models", e);
        }
        
        return models;
    }

    /**
     * Get files for a specific model with detailed information
     */
    public List<HFFileInfo> getModelFilesWithInfo(String repo) throws IOException {
        List<HFFileInfo> files = new ArrayList<>();
        
        try {
            String url = "https://huggingface.co/api/models/" + repo + "?blobs=true"; // blobs=true returns LFS metadata and sizes
            
            Request request = new Request.Builder()
                    .url(url)
                    .addHeader("User-Agent", "Mozilla/5.0")
                    .build();
            
            Response response = client.newCall(request).execute();
            
            if (response.isSuccessful() && response.body() != null) {
                String jsonData = response.body().string();
                JsonObject obj = gson.fromJson(jsonData, JsonObject.class);
                
                if (obj != null && obj.has("siblings")) {
                    JsonArray siblings = obj.getAsJsonArray("siblings");
                    for (int i = 0; i < siblings.size(); i++) {
                        JsonObject file = siblings.get(i).getAsJsonObject();
                        if (!file.has("rfilename")) {
                            continue;
                        }

                        String filename = file.get("rfilename").getAsString();
                        // Filter for GGUF and task files only
                        if (!(filename.endsWith(".gguf") || filename.endsWith(".task"))) {
                            continue;
                        }

                        HFFileInfo fileInfo = new HFFileInfo();
                        fileInfo.filename = filename;

                        // Prefer explicit size; else lfs.size if present; else HEAD
                        if (file.has("size")) {
                            fileInfo.size = file.get("size").getAsLong();
                        } else if (file.has("lfs") && file.get("lfs").isJsonObject()) {
                            JsonObject lfsObj = file.getAsJsonObject("lfs");
                            if (lfsObj.has("size")) {
                                fileInfo.size = lfsObj.get("size").getAsLong();
                            }
                        }

                        // Capture blobId / oid if present
                        if (file.has("blobId")) {
                            fileInfo.oid = file.get("blobId").getAsString();
                        } else if (file.has("oid")) {
                            fileInfo.oid = file.get("oid").getAsString();
                        }

                        if (fileInfo.size <= 0) {
                            long sizeFromHead = fetchFileSizeHead(repo, filename);
                            fileInfo.size = sizeFromHead;
                        }

                        if (fileInfo.size > 0) {
                            files.add(fileInfo);
                        }
                    }
                }
                
                // Get lastModified from model metadata
                if (obj.has("lastModified") && !obj.get("lastModified").isJsonNull()) {
                    String lastModified = obj.get("lastModified").getAsString();
                    for (HFFileInfo file : files) {
                        file.lastModified = lastModified;
                    }
                }
                
                Log.d(TAG, "Found " + files.size() + " compatible files for " + repo);
            } else {
                Log.e(TAG, "API Error: " + response.code());
            }
            response.close();
        } catch (Exception e) {
            Log.e(TAG, "Error fetching model files", e);
        }
        
        return files;
    }

    /**
     * Get files for a specific model (legacy method - returns only filenames)
     */
    public List<String> getModelFiles(String repo) throws IOException {
        List<HFFileInfo> fileInfos = getModelFilesWithInfo(repo);
        List<String> files = new ArrayList<>();
        for (HFFileInfo info : fileInfos) {
            files.add(info.filename);
        }
        return files;
    }

    private HFModel parseModelFromJson(JsonObject obj) {
        try {
            if (!obj.has("id")) return null;
            
            HFModel model = new HFModel();
            model.id = obj.get("id").getAsString();
            
            if (obj.has("author")) {
                model.author = obj.get("author").getAsString();
            }
            
            if (obj.has("description") && !obj.get("description").isJsonNull()) {
                model.description = obj.get("description").getAsString();
            }
            
            if (obj.has("downloads")) {
                model.downloads = obj.get("downloads").getAsLong();
            }
            
            if (obj.has("likes")) {
                model.likes = obj.get("likes").getAsLong();
            }
            
            if (obj.has("lastModified") && !obj.get("lastModified").isJsonNull()) {
                model.lastModified = obj.get("lastModified").getAsString();
            }
            
            if (obj.has("createdAt") && !obj.get("createdAt").isJsonNull()) {
                model.createdAt = obj.get("createdAt").getAsString();
            }
            
            // Check if it's a model (not a dataset)
            if (obj.has("library_name") && !obj.get("library_name").isJsonNull()) {
                model.library = obj.get("library_name").getAsString();
            }
            
            // Get model type/pipeline tag
            if (obj.has("pipeline_tag") && !obj.get("pipeline_tag").isJsonNull()) {
                model.modelType = obj.get("pipeline_tag").getAsString();
            }
            
            return model;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing model", e);
            return null;
        }
    }

    /**
     * Fetch file size via HEAD request to Hugging Face. Returns -1 if unavailable.
     */
    private long fetchFileSizeHead(String repo, String filename) {
        String url = String.format("https://huggingface.co/%s/resolve/main/%s", repo, filename);
        try {
            Request request = new Request.Builder()
                    .url(url)
                    .head()
                    .addHeader("User-Agent", "Mozilla/5.0")
                    .build();

            Response response = client.newCall(request).execute();
            if (response != null) {
                if (response.isSuccessful()) {
                    String length = response.header("Content-Length");
                    if (length != null && !length.isEmpty()) {
                        try {
                            long size = Long.parseLong(length);
                            response.close();
                            return size;
                        } catch (NumberFormatException ignored) {
                            // fall through to return -1
                        }
                    }
                }
                response.close();
            }
        } catch (Exception e) {
            Log.w(TAG, "HEAD size fetch failed for " + repo + "/" + filename, e);
        }
        return -1;
    }
}

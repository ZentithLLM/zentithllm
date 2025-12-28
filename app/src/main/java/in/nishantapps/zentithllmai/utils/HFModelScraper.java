package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import in.nishantapps.zentithllmai.models.FirestoreGGUFModel;
import in.nishantapps.zentithllmai.models.GGUFModelFile;

/**
 * Scrapes HuggingFace models and collects at least 400 model files
 */
public class HFModelScraper {
    
    private Context context;
    private ScraperCallback callback;
    private static final String HF_API_URL = "https://huggingface.co/api/models";
    private static final int TARGET_FILES = 400;
    private static final String PREFS_NAME = "hf_scraped_models";
    private static final String KEY_MODELS = "scraped_models_json";
    private List<FirestoreGGUFModel> collectedModels;
    
    public interface ScraperCallback {
        void onLog(String message);
        void onProgress(int current, int total);
        void onComplete(int totalModels);
        void onError(String errorMessage);
    }
    
    public interface FirestoreCallback {
        void onLog(String message);
        void onProgress(int current, int total);
        void onComplete();
        void onError(String errorMessage);
    }
    
    public HFModelScraper(Context context, ScraperCallback callback) {
        this.context = context;
        this.callback = callback;
        this.collectedModels = new ArrayList<>();
    }
    
    public void startScraping() {
        new Thread(() -> {
            try {
                callback.onLog("Fetching models from HuggingFace API...");
                scrapeModels();
            } catch (Exception e) {
                callback.onError(e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }
    
    private void scrapeModels() {
        try {
            int pageSize = 50;
            int pagesNeeded = (TARGET_FILES + pageSize - 1) / pageSize;
            int fileCount = 0;
            int page = 0;
            
            while (fileCount < TARGET_FILES && page < 100) { // Max 100 pages to prevent infinite loop
                String urlString = HF_API_URL + "?limit=" + pageSize + "&skip=" + (page * pageSize) + "&sort=likes&direction=-1&filter=GGUF";
                
                callback.onLog("Fetching page " + (page + 1) + "...");
                
                List<Map<String, Object>> modelsOnPage = fetchModelsFromAPI(urlString);
                if (modelsOnPage == null || modelsOnPage.isEmpty()) {
                    break;
                }
                
                for (Map<String, Object> modelData : modelsOnPage) {
                    try {
                        String modelId = (String) modelData.get("id");
                        if (modelId == null) continue;
                        
                        // Fetch detailed files for this model
                        List<GGUFModelFile> files = fetchModelFiles(modelId);
                        if (!files.isEmpty()) {
                            FirestoreGGUFModel ggufModel = new FirestoreGGUFModel();
                            ggufModel.id = modelId;
                            ggufModel.name = (String) modelData.getOrDefault("name", modelId);
                            ggufModel.description = (String) modelData.getOrDefault("description", "");
                            ggufModel.downloads = ((Number) modelData.getOrDefault("downloads", 0)).longValue();
                            ggufModel.likes = ((Number) modelData.getOrDefault("likes", 0)).longValue();
                            ggufModel.files = files;
                            
                            collectedModels.add(ggufModel);
                            fileCount += files.size();
                            
                            callback.onProgress(fileCount, TARGET_FILES);
                            callback.onLog("Added: " + modelId + " (" + files.size() + " files)");
                            
                            if (fileCount >= TARGET_FILES) {
                                break;
                            }
                        }
                    } catch (Exception e) {
                        callback.onLog("[WARN] Error processing model: " + e.getMessage());
                    }
                }
                
                page++;
                
                // Rate limiting
                Thread.sleep(500);
            }
            
            // Save to SharedPreferences
            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            Gson gson = new Gson();
            String json = gson.toJson(collectedModels);
            prefs.edit().putString(KEY_MODELS, json).apply();
            
            callback.onComplete(collectedModels.size());
            
        } catch (Exception e) {
            callback.onError("Error during scraping: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    private List<Map<String, Object>> fetchModelsFromAPI(String urlString) {
        try {
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                callback.onLog("[WARN] API response code: " + responseCode);
                return null;
            }
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            
            // Parse JSON response
            Gson gson = new Gson();
            java.lang.reflect.Type listType = new com.google.gson.reflect.TypeToken<List<Map<String, Object>>>(){}.getType();
            return gson.fromJson(response.toString(), listType);
            
        } catch (Exception e) {
            callback.onLog("[ERROR] Failed to fetch from API: " + e.getMessage());
            return null;
        }
    }
    
    private List<GGUFModelFile> fetchModelFiles(String modelId) {
        List<GGUFModelFile> files = new ArrayList<>();
        try {
            String urlString = "https://huggingface.co/api/models/" + modelId + "/tree/main";
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            
            if (connection.getResponseCode() != 200) {
                return files;
            }
            
            BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()));
            StringBuilder response = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                response.append(line);
            }
            reader.close();
            
            Gson gson = new Gson();
            java.lang.reflect.Type listType = new com.google.gson.reflect.TypeToken<List<Map<String, Object>>>(){}.getType();
            List<Map<String, Object>> fileList = gson.fromJson(response.toString(), listType);
            
            if (fileList != null) {
                for (Map<String, Object> fileData : fileList) {
                    String type = (String) fileData.get("type");
                    if ("file".equals(type)) {
                        String fileName = (String) fileData.get("name");
                        if (fileName != null && (fileName.endsWith(".gguf") || fileName.endsWith(".safetensors"))) {
                            GGUFModelFile modelFile = new GGUFModelFile();
                            modelFile.name = fileName;
                            modelFile.size_bytes = ((Number) fileData.getOrDefault("size", 0)).longValue();
                            files.add(modelFile);
                        }
                    }
                }
            }
        } catch (Exception e) {
            // Silently fail for individual model files
        }
        return files;
    }
    
    public static void uploadCollectedModelsToFirestore(Context context, FirestoreCallback callback) {
        new Thread(() -> {
            try {
                SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                String json = prefs.getString(KEY_MODELS, null);
                
                if (json == null) {
                    callback.onError("No scraped models found. Please run scraping first.");
                    return;
                }
                
                Gson gson = new Gson();
                java.lang.reflect.Type listType = new com.google.gson.reflect.TypeToken<List<FirestoreGGUFModel>>(){}.getType();
                List<FirestoreGGUFModel> models = gson.fromJson(json, listType);
                
                if (models == null || models.isEmpty()) {
                    callback.onError("No models to upload");
                    return;
                }
                
                callback.onLog("Starting upload of " + models.size() + " models to Firestore...");
                
                FirebaseFirestore firestore = FirebaseFirestore.getInstance();
                AtomicInteger uploadCount = new AtomicInteger(0);
                
                for (FirestoreGGUFModel model : models) {
                    Map<String, Object> modelMap = new HashMap<>();
                    modelMap.put("id", model.id);
                    modelMap.put("name", model.name);
                    modelMap.put("description", model.description);
                    modelMap.put("downloads", model.downloads);
                    modelMap.put("likes", model.likes);
                    modelMap.put("total_files", model.files.size());
                    modelMap.put("files", convertFilesToMap(model.files));
                    modelMap.put("timestamp", System.currentTimeMillis());
                    
                    firestore.collection("gguf_models")
                            .document(model.id)
                            .set(modelMap)
                            .addOnSuccessListener(aVoid -> {
                                int count = uploadCount.incrementAndGet();
                                if (count % 10 == 0) {
                                    callback.onProgress(count, models.size());
                                }
                            })
                            .addOnFailureListener(e -> {
                                callback.onLog("[ERROR] Failed to upload " + model.id + ": " + e.getMessage());
                            });
                }
                
                // Wait for uploads to complete
                Thread.sleep(2000);
                callback.onProgress(models.size(), models.size());
                callback.onComplete();
                
            } catch (Exception e) {
                callback.onError(e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }
    
    private static List<Map<String, Object>> convertFilesToMap(List<GGUFModelFile> files) {
        List<Map<String, Object>> result = new ArrayList<>();
        for (GGUFModelFile file : files) {
            Map<String, Object> fileMap = new HashMap<>();
            fileMap.put("name", file.name);
            fileMap.put("size_bytes", file.size_bytes);
            result.add(fileMap);
        }
        return result;
    }
}

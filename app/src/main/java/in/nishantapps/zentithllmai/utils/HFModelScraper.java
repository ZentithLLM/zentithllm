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
                callback.onLog("Fetching models from Firestore...");
                scrapeModelsFromFirestore();
            } catch (Exception e) {
                callback.onError(e.getMessage());
                e.printStackTrace();
            }
        }).start();
    }
    
    private void scrapeModelsFromFirestore() {
        FirebaseFirestore firestore = FirebaseFirestore.getInstance();
        
        firestore.collection("gguf_models")
                .get()
                .addOnSuccessListener(querySnapshot -> {
                    callback.onLog("Found " + querySnapshot.size() + " models in Firestore");
                    
                    new Thread(() -> {
                        try {
                            int processedCount = 0;
                            int updatedCount = 0;
                            
                            for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot.getDocuments()) {
                                try {
                                    String repoId = doc.getString("repo_id");
                                    Double totalSizeGb = doc.getDouble("total_size_gb");
                                    
                                    if (repoId == null) continue;
                                    
                                    // Skip if already has size
                                    if (totalSizeGb != null && totalSizeGb > 0) {
                                        callback.onLog("[SKIP] " + repoId + " already has size: " + String.format("%.2f GB", totalSizeGb));
                                        processedCount++;
                                        continue;
                                    }
                                    
                                    callback.onLog("Fetching .gguf file sizes for: " + repoId);
                                    
                                    // Fetch only .gguf files
                                    List<GGUFModelFile> ggufFiles = fetchGGUFFilesOnly(repoId);
                                    if (!ggufFiles.isEmpty()) {
                                        // Calculate total size
                                        long totalSize = 0;
                                        for (GGUFModelFile file : ggufFiles) {
                                            totalSize += file.size_bytes;
                                        }
                                        double sizeGB = totalSize / (1024.0 * 1024.0 * 1024.0);
                                        
                                        FirestoreGGUFModel model = new FirestoreGGUFModel();
                                        model.repo_id = repoId;
                                        model.downloads = doc.getLong("downloads") != null ? doc.getLong("downloads") : 0;
                                        model.likes = doc.getLong("likes") != null ? doc.getLong("likes") : 0;
                                        model.files = ggufFiles;
                                        model.total_size_gb = sizeGB;
                                        
                                        collectedModels.add(model);
                                        updatedCount++;
                                        
                                        callback.onLog("Updated: " + repoId + " (" + ggufFiles.size() + " .gguf files, " + String.format("%.2f GB", sizeGB) + ")");
                                    } else {
                                        callback.onLog("[WARN] No .gguf files found for: " + repoId);
                                    }
                                    
                                    processedCount++;
                                    callback.onProgress(processedCount, querySnapshot.size());
                                    
                                    // Rate limiting
                                    Thread.sleep(300);
                                    
                                } catch (Exception e) {
                                    callback.onLog("[ERROR] Failed to process model: " + e.getMessage());
                                }
                            }
                            
                            // Save to SharedPreferences
                            SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
                            Gson gson = new Gson();
                            String json = gson.toJson(collectedModels);
                            prefs.edit().putString(KEY_MODELS, json).apply();
                            
                            callback.onLog("\n[COMPLETE] Processed " + processedCount + " models");
                            callback.onLog("Updated " + updatedCount + " models with .gguf file sizes");
                            callback.onComplete(updatedCount);
                            
                        } catch (Exception e) {
                            callback.onError("Error processing models: " + e.getMessage());
                            e.printStackTrace();
                        }
                    }).start();
                })
                .addOnFailureListener(e -> {
                    callback.onError("Failed to fetch from Firestore: " + e.getMessage());
                });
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
            callback.onLog("Files URL: " + urlString);
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(5000);
            
            if (connection.getResponseCode() != 200) {
                callback.onLog("[WARN] Failed to fetch files, HTTP " + connection.getResponseCode());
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
    
    private List<GGUFModelFile> fetchGGUFFilesOnly(String modelId) {
        List<GGUFModelFile> files = new ArrayList<>();
        try {
            String urlString = "https://huggingface.co/api/models/" + modelId + "/tree/main";
            callback.onLog("Fetching from: " + urlString);
            URL url = new URL(urlString);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestMethod("GET");
            connection.setRequestProperty("User-Agent", "Mozilla/5.0");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);
            
            if (connection.getResponseCode() != 200) {
                callback.onLog("[WARN] Failed to fetch files, HTTP " + connection.getResponseCode());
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
                        // Only process .gguf files
                        if (fileName != null && fileName.endsWith(".gguf")) {
                            GGUFModelFile modelFile = new GGUFModelFile();
                            modelFile.name = fileName;
                            modelFile.size_bytes = ((Number) fileData.getOrDefault("size", 0)).longValue();
                            files.add(modelFile);
                            
                            double fileSizeGB = modelFile.size_bytes / (1024.0 * 1024.0 * 1024.0);
                            callback.onLog("  - " + fileName + " (" + String.format("%.2f GB", fileSizeGB) + ")");
                        }
                    }
                }
            }
        } catch (Exception e) {
            callback.onLog("[ERROR] Failed to fetch files for " + modelId + ": " + e.getMessage());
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
                
                callback.onLog("Starting batch upload of " + models.size() + " models to Firestore...");
                callback.onLog("Checking existing models to avoid overwriting data with sizes...");
                
                FirebaseFirestore firestore = FirebaseFirestore.getInstance();
                
                // First, check which models already exist in Firestore
                firestore.collection("gguf_models")
                        .get()
                        .addOnSuccessListener(querySnapshot -> {
                            // Build a set of existing model IDs that have total_size_gb
                            java.util.Set<String> existingModelsWithSize = new java.util.HashSet<>();
                            for (com.google.firebase.firestore.DocumentSnapshot doc : querySnapshot.getDocuments()) {
                                String repoId = doc.getString("repo_id");
                                Double totalSizeGb = doc.getDouble("total_size_gb");
                                if (repoId != null && totalSizeGb != null && totalSizeGb > 0) {
                                    existingModelsWithSize.add(repoId);
                                }
                            }
                            
                            callback.onLog("Found " + existingModelsWithSize.size() + " models with existing sizes");
                            
                            // Filter out models that already have sizes
                            List<FirestoreGGUFModel> modelsToUpdate = new ArrayList<>();
                            int skippedCount = 0;
                            for (FirestoreGGUFModel model : models) {
                                if (existingModelsWithSize.contains(model.repo_id)) {
                                    skippedCount++;
                                } else {
                                    modelsToUpdate.add(model);
                                }
                            }
                            
                            callback.onLog("Skipping " + skippedCount + " models that already have sizes");
                            callback.onLog("Uploading " + modelsToUpdate.size() + " new/updated models");
                            
                            if (modelsToUpdate.isEmpty()) {
                                callback.onLog("[INFO] No new models to upload - all models already have sizes!");
                                callback.onComplete();
                                return;
                            }
                            
                            // Use WriteBatch for atomic writes
                            com.google.firebase.firestore.WriteBatch batch = firestore.batch();
                            
                            for (FirestoreGGUFModel model : modelsToUpdate) {
                                Map<String, Object> modelMap = new HashMap<>();
                                modelMap.put("repo_id", model.repo_id);
                                modelMap.put("downloads", model.downloads);
                                modelMap.put("likes", model.likes);
                                modelMap.put("total_files", model.files.size());
                                modelMap.put("total_size_gb", model.total_size_gb);
                                modelMap.put("files", convertFilesToMap(model.files));
                                modelMap.put("timestamp", System.currentTimeMillis());
                                
                                com.google.firebase.firestore.DocumentReference docRef = firestore
                                        .collection("gguf_models")
                                        .document(model.repo_id);
                                batch.set(docRef, modelMap);
                            }
                            
                            // Commit the batch
                            batch.commit()
                                    .addOnSuccessListener(aVoid -> {
                                        callback.onLog("[SUCCESS] " + modelsToUpdate.size() + " models uploaded!");
                                        callback.onProgress(modelsToUpdate.size(), modelsToUpdate.size());
                                        callback.onComplete();
                                    })
                                    .addOnFailureListener(e -> {
                                        callback.onError("Batch upload failed: " + e.getMessage());
                                        callback.onLog("[ERROR] Batch commit failed: " + e.getMessage());
                                    });
                        })
                        .addOnFailureListener(e -> {
                            callback.onError("Failed to check existing models: " + e.getMessage());
                        });
                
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

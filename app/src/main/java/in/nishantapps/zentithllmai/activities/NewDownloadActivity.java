package in.nishantapps.zentithllmai.activities;

import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Menu;
import android.view.MenuItem;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import android.graphics.Canvas;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.loadingindicator.LoadingIndicator;
import com.google.android.material.progressindicator.CircularProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.DownloadService;
import in.nishantapps.zentithllmai.extras.urlParser;

public class NewDownloadActivity extends AppCompatActivity {

    private RecyclerView modelsRecyclerView;
    private TextInputLayout searchEditText;
    private ModelsAdapter modelsAdapter;
    private final List<ModelEntry> allModels = new ArrayList<>();
    private LoadingIndicator loadingModelsProgression;

    // Broadcast receiver for download progress
    private BroadcastReceiver downloadProgressReceiver;
    private BroadcastReceiver networkStateReceiver;
    private boolean isDownloadServiceRunning = false;
    private String currentDownloadingUrl = null;
    private SharedPreferences downloadPrefs;
    private Handler networkCheckHandler = new Handler();
    private Runnable networkCheckRunnable;

    // Cache expiry (1 day)
    private static final long CACHE_MAX_AGE = 24 * 60 * 60 * 1000;
    private static final String PROCESSED_MODELS_CACHE = "processed_models.json";
    private boolean isOfflineMode = false;

    // Model filter options
    private static final int FILTER_ALL = 0;
    private static final int FILTER_LITERT_ONLY = 1;
    private static final int FILTER_GGUF_ONLY = 2;
    private int currentModelFilter = FILTER_ALL;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_new_download);

        searchEditText = findViewById(R.id.modelSearch);
        modelsRecyclerView = findViewById(R.id.modelLists);
        loadingModelsProgression = findViewById(R.id.loadingModelsProgression);


        modelsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        modelsAdapter = new ModelsAdapter(new ArrayList<>());
        modelsRecyclerView.setAdapter(modelsAdapter);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Get the EditText from TextInputLayout and add TextWatcher
        if (searchEditText.getEditText() != null) {
            searchEditText.getEditText().addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) {
                    filterModels(s != null ? s.toString() : "");
                }
            });
        }


        // Initialize shared preferences for download state
        downloadPrefs = getSharedPreferences("download_state", MODE_PRIVATE);

        // Check for active downloads and set up broadcast receiver
        setupDownloadMonitoring();
        setupNetworkMonitoring();
        checkForActiveDownload();
        restoreDownloadState();

        // Show initial network status
        showNetworkStatus();

        // Start network monitoring if in offline mode
        startNetworkMonitoring();

        if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.VISIBLE);
        new Thread(this::loadRemoteModels).start();
    }

    private void startNetworkMonitoring() {
        if (networkCheckRunnable == null) {
            networkCheckRunnable = new Runnable() {
                @Override
                public void run() {
                    boolean wasOffline = isOfflineMode;
                    boolean hasNetwork = isNetworkAvailable();

                    // Network state changed
                    if (wasOffline != !hasNetwork) {
                        android.util.Log.d("NewDownloadActivity", "Network state changed. Online: " + hasNetwork);

                        if (!hasNetwork) {
                            // Went offline - show only downloaded models
                            runOnUiThread(() -> {
                                Toast.makeText(NewDownloadActivity.this, "Connection lost - switching to downloaded models only", Toast.LENGTH_SHORT).show();
                                switchToDownloadedModelsOnly();
                            });
                        } else {
                            // Came online - show cached models first, then refresh
                            runOnUiThread(() -> {
                                Toast.makeText(NewDownloadActivity.this, "Connection restored - loading cached models...", Toast.LENGTH_SHORT).show();
                                switchToOnlineMode();
                            });
                        }
                    }

                    isOfflineMode = !hasNetwork;

                    // Schedule next check
                    networkCheckHandler.postDelayed(this, 10000); // Check every 10 seconds
                }
            };
        }

        // Start checking after 10 seconds
        networkCheckHandler.postDelayed(networkCheckRunnable, 10000);
    }

    private void switchToDownloadedModelsOnly() {
        if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.VISIBLE);

        new Thread(() -> {
            List<ModelEntry> downloadedModels = loadDownloadedModelsOnly();
            runOnUiThread(() -> {
                allModels.clear();
                allModels.addAll(downloadedModels);
                String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                filterModels(q);
                if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);

                if (downloadedModels.isEmpty()) {
                    // Keep this toast as it's important information
                    Toast.makeText(NewDownloadActivity.this, "No downloaded models available offline", Toast.LENGTH_LONG).show();
                }
            });
        }).start();
    }

    private void switchToOnlineMode() {
        if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.VISIBLE);

        new Thread(() -> {
            // First load cached models quickly
            List<ModelEntry> cachedModels = loadProcessedModelsFromCache();
            if (!cachedModels.isEmpty()) {
                runOnUiThread(() -> {
                    allModels.clear();
                    allModels.addAll(cachedModels);
                    String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                    filterModels(q);
                    // Don't hide progress here as we're about to refresh
                });

                // Small delay then refresh from server
                try {
                    Thread.sleep(1000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }

            // Now load fresh data from server
            loadRemoteModels();
        }).start();
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        menu.add(0, 1, 0, "Refresh")
                .setIcon(android.R.drawable.ic_popup_sync)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_IF_ROOM);
        menu.add(0, 2, 0, "Network Status")
                .setIcon(android.R.drawable.stat_sys_data_bluetooth)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(0, 3, 0, "Model Filter")
                .setIcon(android.R.drawable.ic_menu_manage)
                .setShowAsAction(MenuItem.SHOW_AS_ACTION_NEVER);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        switch (item.getItemId()) {
            case 1: // Refresh
                if (loadingModelsProgression != null && loadingModelsProgression.getVisibility() == View.VISIBLE) {
                    return true;
                }
                refreshModels();
                return true;
            case 2: // Network Status
                showDetailedNetworkStatus();
                return true;
            case 3: // Model Filter
                showModelFilterDialog();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    private void showDetailedNetworkStatus() {
        boolean hasNetwork = isNetworkAvailable();
        File processedCache = getCacheFile(PROCESSED_MODELS_CACHE);
        File mainCache = getCacheFile("litert_models.json");
        File ggufCache = getCacheFile("gguf_models.json");

        // Count downloaded models
        List<ModelEntry> downloadedModels = loadDownloadedModelsOnly();
        int downloadedCount = downloadedModels.size();

        StringBuilder status = new StringBuilder();
        status.append("Network: ").append(hasNetwork ? "Connected" : "Offline").append("\n");
        status.append("Downloaded Models: ").append(downloadedCount).append("\n");
        status.append("Processed Cache: ").append(processedCache.exists() ? "Available" : "Not Available").append("\n");
        status.append("LiteRT Cache: ").append(mainCache.exists() ? "Available" : "Not Available").append("\n");
        status.append("GGUF Cache: ").append(ggufCache.exists() ? "Available" : "Not Available").append("\n");
        status.append("Current Mode: ").append(isOfflineMode ? "Offline (Downloaded Only)" : "Online (LiteRT + GGUF Models)").append("\n");
        status.append("Models Shown: ").append(allModels.size());

        new MaterialAlertDialogBuilder(this)
                .setTitle("Network & Cache Status")
                .setMessage(status.toString())
                .setPositiveButton("OK", null)
                .setNeutralButton("Clear Cache", (dialog, which) -> {
                    clearAllCache();
                    refreshModels();
                })
                .show();
    }

    private void clearAllCache() {
        try {
            File[] cacheFiles = getCacheDir().listFiles((dir, name) -> name.endsWith(".json"));
            if (cacheFiles != null) {
                for (File file : cacheFiles) {
                    file.delete();
                }
                android.util.Log.d("NewDownloadActivity", "Cleared all cache files");
            }
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error clearing cache", e);
        }
    }

    private void showModelFilterDialog() {
        String[] filterOptions = {"Show All Models", "LiteRT Models Only", "GGUF Models Only"};
        
        new MaterialAlertDialogBuilder(this)
                .setTitle("Model Filter")
                .setSingleChoiceItems(filterOptions, currentModelFilter, (dialog, which) -> {
                    currentModelFilter = which;
                    dialog.dismiss();
                    
                    // Apply the filter by re-filtering current models
                    String q = searchEditText != null && searchEditText.getEditText() != null && 
                              searchEditText.getEditText().getText() != null ? 
                              searchEditText.getEditText().getText().toString() : "";
                    filterModels(q);
                    
                    String filterName = filterOptions[which];
                    Toast.makeText(this, "Filter applied: " + filterName, Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showNetworkStatus() {
        // Network status is now handled silently
        // Users can check detailed status via options menu if needed
    }

    public void refreshModels() {
        if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.VISIBLE);

        // Clear existing caches to force fresh fetch
        try {
            File cacheFile = getCacheFile("litert_models.json");
            if (cacheFile.exists()) {
                cacheFile.delete();
                android.util.Log.d("NewDownloadActivity", "Cleared main cache for refresh");
            }

            // Clear GGUF models cache
            File ggufCacheFile = getCacheFile("gguf_models.json");
            if (ggufCacheFile.exists()) {
                ggufCacheFile.delete();
                android.util.Log.d("NewDownloadActivity", "Cleared GGUF models cache for refresh");
            }

            // Also clear individual model caches (both LiteRT and GGUF)
            File[] cacheFiles = getCacheDir().listFiles((dir, name) -> 
                name.endsWith(".json") && (name.contains("litert-community") || name.startsWith("gguf_")));
            if (cacheFiles != null) {
                for (File file : cacheFiles) {
                    file.delete();
                }
                android.util.Log.d("NewDownloadActivity", "Cleared " + cacheFiles.length + " model cache files");
            }
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error clearing cache for refresh", e);
        }

        new Thread(this::loadRemoteModels).start();
    }

    private File getCacheFile(String name) {
        return new File(getCacheDir(), name);
    }

    private boolean isNetworkAvailable() {
        ConnectivityManager connectivityManager = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (connectivityManager != null) {
            NetworkInfo activeNetworkInfo = connectivityManager.getActiveNetworkInfo();
            return activeNetworkInfo != null && activeNetworkInfo.isConnected();
        }
        return false;
    }

    private String readFile(File file) {
        try (FileInputStream fis = new FileInputStream(file);
             BufferedReader br = new BufferedReader(new InputStreamReader(fis))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void writeFile(File file, String content) {
        try (FileOutputStream fos = new FileOutputStream(file)) {
            fos.write(content.getBytes());
        } catch (Exception ignored) {}
    }

    private void saveProcessedModelsToCache(List<ModelEntry> models) {
        try {
            File cacheFile = getCacheFile(PROCESSED_MODELS_CACHE);
            org.json.JSONArray jsonArray = new org.json.JSONArray();

            for (ModelEntry model : models) {
                org.json.JSONObject modelObj = new org.json.JSONObject();
                modelObj.put("name", model.name);
                modelObj.put("repoId", model.repoId);

                if (model.files != null) {
                    org.json.JSONArray filesArray = new org.json.JSONArray();
                    for (FileEntry file : model.files) {
                        org.json.JSONObject fileObj = new org.json.JSONObject();
                        fileObj.put("displayName", file.displayName);
                        fileObj.put("downloadUrl", file.downloadUrl);
                        fileObj.put("tags", file.tags);
                        fileObj.put("context", file.context);
                        fileObj.put("description", file.description);
                        filesArray.put(fileObj);
                    }
                    modelObj.put("files", filesArray);
                }
                jsonArray.put(modelObj);
            }

            writeFile(cacheFile, jsonArray.toString());
            android.util.Log.d("NewDownloadActivity", "Saved " + models.size() + " processed models to cache");
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error saving processed models to cache", e);
        }
    }

    private List<ModelEntry> loadProcessedModelsFromCache() {
        try {
            File cacheFile = getCacheFile(PROCESSED_MODELS_CACHE);
            if (!cacheFile.exists()) {
                return new ArrayList<>();
            }

            String jsonContent = readFile(cacheFile);
            if (jsonContent == null || jsonContent.isEmpty()) {
                return new ArrayList<>();
            }

            org.json.JSONArray jsonArray = new org.json.JSONArray(jsonContent);
            List<ModelEntry> models = new ArrayList<>();

            for (int i = 0; i < jsonArray.length(); i++) {
                org.json.JSONObject modelObj = jsonArray.optJSONObject(i);
                if (modelObj == null) continue;

                ModelEntry model = new ModelEntry();
                model.name = modelObj.optString("name");
                model.repoId = modelObj.optString("repoId");

                org.json.JSONArray filesArray = modelObj.optJSONArray("files");
                if (filesArray != null) {
                    model.files = new ArrayList<>();
                    for (int j = 0; j < filesArray.length(); j++) {
                        org.json.JSONObject fileObj = filesArray.optJSONObject(j);
                        if (fileObj == null) continue;

                        FileEntry file = new FileEntry();
                        file.displayName = fileObj.optString("displayName");
                        file.downloadUrl = fileObj.optString("downloadUrl");
                        file.tags = fileObj.optString("tags");
                        file.context = fileObj.optInt("context");
                        file.description = fileObj.optString("description");
                        model.files.add(file);
                    }
                }
                models.add(model);
            }

            android.util.Log.d("NewDownloadActivity", "Loaded " + models.size() + " processed models from cache");
            return models;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error loading processed models from cache", e);
            return new ArrayList<>();
        }
    }

    private List<ModelEntry> loadDownloadedModelsOnly() {
        List<ModelEntry> downloadedModels = new ArrayList<>();

        try {
            File llmsDir = new File(getFilesDir(), "llms");
            if (!llmsDir.exists() || !llmsDir.isDirectory()) {
                android.util.Log.d("NewDownloadActivity", "No llms directory found");
                return downloadedModels;
            }

            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs == null) {
                android.util.Log.d("NewDownloadActivity", "No model directories found");
                return downloadedModels;
            }

            for (File modelDir : modelDirs) {
                ModelEntry model = createModelEntryFromDownloadedFiles(modelDir);
                if (model != null && model.files != null && !model.files.isEmpty()) {
                    downloadedModels.add(model);
                }
            }

            android.util.Log.d("NewDownloadActivity", "Found " + downloadedModels.size() + " downloaded models");
            return downloadedModels;

        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error loading downloaded models", e);
            return downloadedModels;
        }
    }

    private ModelEntry createModelEntryFromDownloadedFiles(File modelDir) {
        try {
            String dirName = modelDir.getName();

            // Check if there's a model_info.json file
            File modelInfoFile = new File(modelDir, "model_info.json");
            String modelName = dirName;
            String repoId = "litert-community/" + dirName;

            if (modelInfoFile.exists()) {
                try {
                    String infoContent = readFile(modelInfoFile);
                    if (infoContent != null && !infoContent.isEmpty()) {
                        org.json.JSONObject infoObj = new org.json.JSONObject(infoContent);
                        modelName = infoObj.optString("modelName", dirName);
                        repoId = infoObj.optString("repoId", "litert-community/" + dirName);
                    }
                } catch (Exception e) {
                    android.util.Log.w("NewDownloadActivity", "Error reading model_info.json for " + dirName, e);
                }
            }

            // Look for .task files in the directory (LiteRT models)
            File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
            
            // Look for .gguf files in the directory (GGUF models)
            File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
            
            if ((taskFiles == null || taskFiles.length == 0) && (ggufFiles == null || ggufFiles.length == 0)) {
                android.util.Log.d("NewDownloadActivity", "No .task or .gguf files found in " + dirName);
                return null;
            }

            ModelEntry model = new ModelEntry();
            model.name = modelName;
            model.repoId = repoId;
            model.files = new ArrayList<>();

            // Process .task files (LiteRT models)
            if (taskFiles != null) {
                for (File taskFile : taskFiles) {
                    FileEntry file = new FileEntry();
                    file.displayName = taskFile.getName();
                    // Create a local file URL for downloaded files
                    file.downloadUrl = "file://" + taskFile.getAbsolutePath();

                    // Generate tags and metadata based on filename
                    org.json.JSONObject tagData = generateModelTag(taskFile.getName());
                    file.tags = tagData.optString("tag", "unknown");
                    file.context = tagData.optInt("context", 0);
                    file.description = tagData.optString("description", "Downloaded LiteRT model");

                    model.files.add(file);
                }
            }

            // Process .gguf files (GGUF models)
            if (ggufFiles != null) {
                for (File ggufFile : ggufFiles) {
                    FileEntry file = new FileEntry();
                    file.displayName = ggufFile.getName();
                    // Create a local file URL for downloaded files
                    file.downloadUrl = "file://" + ggufFile.getAbsolutePath();

                    // Generate tags and metadata based on filename
                    org.json.JSONObject tagData = generateGGUFModelTag(ggufFile.getName());
                    file.tags = tagData.optString("tag", "gguf");
                    file.context = tagData.optInt("context", 0);
                    file.description = tagData.optString("description", "Downloaded GGUF model");

                    model.files.add(file);
                }
            }

            android.util.Log.d("NewDownloadActivity", "Created model entry for " + modelName + " with " + model.files.size() + " files");
            return model;

        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error creating model entry for " + modelDir.getName(), e);
            return null;
        }
    }

    private void loadRemoteModels() {
        // Check network connectivity first
        boolean hasNetwork = isNetworkAvailable();
        boolean wasOfflineMode = isOfflineMode;
        isOfflineMode = !hasNetwork;

        android.util.Log.d("NewDownloadActivity", "Loading models - Network available: " + hasNetwork);

        // If no network, show only downloaded models
        if (!hasNetwork) {
            List<ModelEntry> downloadedModels = loadDownloadedModelsOnly();
            android.util.Log.d("NewDownloadActivity", "Loading only downloaded models (offline mode)");
            runOnUiThread(() -> {
                allModels.clear();
                allModels.addAll(downloadedModels);
                String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                filterModels(q);
                if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);

                if (downloadedModels.isEmpty()) {
                    Toast.makeText(NewDownloadActivity.this, "No downloaded models found. Connect to internet to browse and download models.", Toast.LENGTH_LONG).show();
                }
            });
            return;
        }

        // We have network - load cached models first if this is initial load, then fetch fresh data
        boolean isInitialLoad = allModels.isEmpty() && !wasOfflineMode;

        try {
            File cacheFile = getCacheFile("litert_models.json");
            String jsonResponse = null;
            boolean usingCache = false;

            // For initial online load, show cached models first if available
            if (isInitialLoad && cacheFile.exists()) {
                jsonResponse = readFile(cacheFile);
                if (jsonResponse != null && !jsonResponse.isEmpty()) {
                    usingCache = true;
                    android.util.Log.d("NewDownloadActivity", "Loading cached models first for quick display");

                    // Process and show cached data immediately
                    try {
                        org.json.JSONArray arr = new org.json.JSONArray(jsonResponse);
                        List<ModelEntry> cachedModels = new ArrayList<>();
                        for (int i = 0; i < arr.length(); i++) {
                            org.json.JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            String id = o.optString("modelId", o.optString("id", null));
                            if (id == null || !id.startsWith("litert-community/")) continue;
                            ModelEntry entry = new ModelEntry();
                            entry.name = id.substring(id.indexOf('/') + 1);
                            entry.repoId = id;
                            entry.files = fetchModelFiles(id);
                            cachedModels.add(entry);
                        }

                        // Also load cached GGUF models
                        File ggufCacheFile = getCacheFile("gguf_models.json");
                        if (ggufCacheFile.exists()) {
                            try {
                                String ggufCachedData = readFile(ggufCacheFile);
                                if (ggufCachedData != null && !ggufCachedData.isEmpty()) {
                                    org.json.JSONArray ggufArr = new org.json.JSONArray(ggufCachedData);
                                    for (int i = 0; i < ggufArr.length(); i++) {
                                        org.json.JSONObject o = ggufArr.optJSONObject(i);
                                        if (o == null) continue;
                                        String id = o.optString("modelId", o.optString("id", null));
                                        if (id == null) continue;
                                        ModelEntry entry = new ModelEntry();
                                        entry.name = id.contains("/") ? id.substring(id.lastIndexOf('/') + 1) : id;
                                        entry.repoId = id;
                                        entry.files = fetchGGUFFiles(id);
                                        if (entry.files != null && !entry.files.isEmpty()) {
                                            cachedModels.add(entry);
                                        }
                                    }
                                    android.util.Log.d("NewDownloadActivity", "Added cached GGUF models to initial display");
                                }
                            } catch (Exception ggufE) {
                                android.util.Log.e("NewDownloadActivity", "Error processing cached GGUF models", ggufE);
                            }
                        }

                        runOnUiThread(() -> {
                            allModels.clear();
                            allModels.addAll(cachedModels);
                            String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                            filterModels(q);
                            // Don't hide progress loader here as we're about to refresh from server
                        });
                    } catch (Exception e) {
                        android.util.Log.e("NewDownloadActivity", "Error processing cached models", e);
                    }
                }
            }

            // Now try to fetch fresh data from server
            boolean shouldFetchFresh = true;
            if (!isInitialLoad && cacheFile.exists() &&
                    (System.currentTimeMillis() - cacheFile.lastModified()) < CACHE_MAX_AGE) {
                // For non-initial loads, use cache if it's fresh enough
                String cachedData = readFile(cacheFile);
                if (cachedData != null && !cachedData.isEmpty()) {
                    jsonResponse = cachedData;
                    usingCache = true;
                    shouldFetchFresh = false;
                    android.util.Log.d("NewDownloadActivity", "Using fresh cache, skipping network fetch");
                }
            }

            if (shouldFetchFresh) {
                android.util.Log.d("NewDownloadActivity", "Fetching fresh data from API");
                try {
                    URL url = new URL("https://huggingface.co/api/models?author=litert-community&sort=lastModified&direction=-1&limit=100");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    int code = conn.getResponseCode();

                    if (code == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        reader.close();

                        jsonResponse = sb.toString();
                        writeFile(cacheFile, jsonResponse);
                        usingCache = false;
                        android.util.Log.d("NewDownloadActivity", "Successfully fetched and cached fresh data");
                    } else {
                        android.util.Log.w("NewDownloadActivity", "API returned code: " + code);
                        // Try to fall back to any existing cache
                        if (cacheFile.exists()) {
                            jsonResponse = readFile(cacheFile);
                            usingCache = true;
                            android.util.Log.d("NewDownloadActivity", "Falling back to expired cache due to API error");
                        }
                    }
                } catch (Exception networkError) {
                    android.util.Log.e("NewDownloadActivity", "Network error, trying cache fallback", networkError);
                    // Network error - try to use any existing cache
                    if (cacheFile.exists()) {
                        jsonResponse = readFile(cacheFile);
                        usingCache = true;
                        android.util.Log.d("NewDownloadActivity", "Using cache due to network error");
                    }
                }
            }

            // If we still don't have data, try processed cache as last resort
            if (jsonResponse == null || jsonResponse.isEmpty()) {
                List<ModelEntry> cachedModels = loadProcessedModelsFromCache();
                if (!cachedModels.isEmpty()) {
                    android.util.Log.d("NewDownloadActivity", "Using processed cache as last resort");
                    runOnUiThread(() -> {
                        allModels.clear();
                        allModels.addAll(cachedModels);
                        String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                        filterModels(q);
                        if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);
                    });
                    return;
                }

                // No data available at all
                runOnUiThread(() -> {
                    if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);
                    Toast.makeText(NewDownloadActivity.this, "Unable to load models. Please check your internet connection.", Toast.LENGTH_LONG).show();
                });
                return;
            }

            // Process the JSON response for LiteRT models
            org.json.JSONArray arr = new org.json.JSONArray(jsonResponse);
            List<ModelEntry> fetched = new ArrayList<>();
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;
                String id = o.optString("modelId", o.optString("id", null));
                if (id == null || !id.startsWith("litert-community/")) continue;
                ModelEntry entry = new ModelEntry();
                entry.name = id.substring(id.indexOf('/') + 1);
                entry.repoId = id;
                entry.files = fetchModelFiles(id);
                fetched.add(entry);
            }

            // Now also fetch GGUF models
            List<ModelEntry> ggufModels = fetchGGUFModels();
            fetched.addAll(ggufModels);

            final boolean finalUsingCache = usingCache;
            final boolean finalIsInitialLoad = isInitialLoad;
            runOnUiThread(() -> {
                allModels.clear();
                allModels.addAll(fetched);

                // Save processed models to cache for offline use
                saveProcessedModelsToCache(fetched);

                String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                filterModels(q);
                if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);

                // Progress loader hidden automatically by filterModels completion
            });
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error in loadRemoteModels", e);
            // Final fallback to processed cache
            List<ModelEntry> cachedModels = loadProcessedModelsFromCache();
            if (!cachedModels.isEmpty()) {
                runOnUiThread(() -> {
                    allModels.clear();
                    allModels.addAll(cachedModels);
                    String q = searchEditText != null && searchEditText.getEditText() != null && searchEditText.getEditText().getText() != null ? searchEditText.getEditText().getText().toString() : "";
                    filterModels(q);
                    if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);
                });
            } else {
                runOnUiThread(() -> {
                    if (loadingModelsProgression != null) loadingModelsProgression.setVisibility(View.GONE);
                    Toast.makeText(NewDownloadActivity.this, "Failed to load models. Please try again later.", Toast.LENGTH_LONG).show();
                });
            }
        }
    }

    private List<FileEntry> fetchModelFiles(String repoId) {
        try {
            File cacheFile = getCacheFile(repoId.replace("/", "_") + ".json");
            String jsonResponse = null;

            // Check cache first
            if (cacheFile.exists() &&
                    (System.currentTimeMillis() - cacheFile.lastModified()) < CACHE_MAX_AGE) {
                jsonResponse = readFile(cacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cached files for repo: " + repoId);
            }

            // Try to fetch fresh data if no valid cache and network is available
            if ((jsonResponse == null || jsonResponse.isEmpty()) && isNetworkAvailable()) {
                try {
                    android.util.Log.d("NewDownloadActivity", "Fetching files for repo: " + repoId);
                    URL url = new URL("https://huggingface.co/api/models/" + repoId);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    int code = conn.getResponseCode();

                    if (code == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        reader.close();

                        jsonResponse = sb.toString();
                        writeFile(cacheFile, jsonResponse);
                        android.util.Log.d("NewDownloadActivity", "Successfully fetched and cached files for: " + repoId);
                    } else {
                        android.util.Log.w("NewDownloadActivity", "API returned code " + code + " for repo: " + repoId);
                        // Try to use any existing cache even if expired
                        if (cacheFile.exists()) {
                            jsonResponse = readFile(cacheFile);
                            android.util.Log.d("NewDownloadActivity", "Using expired cache for repo: " + repoId);
                        }
                    }
                } catch (Exception networkError) {
                    android.util.Log.e("NewDownloadActivity", "Network error fetching files for " + repoId, networkError);
                    // Try to use any existing cache
                    if (cacheFile.exists()) {
                        jsonResponse = readFile(cacheFile);
                        android.util.Log.d("NewDownloadActivity", "Using cache due to network error for: " + repoId);
                    }
                }
            } else if ((jsonResponse == null || jsonResponse.isEmpty()) && cacheFile.exists()) {
                // No network but cache exists - use it even if expired
                jsonResponse = readFile(cacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cache (offline) for repo: " + repoId);
            }

            // Process the response if we have any data
            if (jsonResponse != null && !jsonResponse.isEmpty()) {
                org.json.JSONObject obj = new org.json.JSONObject(jsonResponse);
                org.json.JSONArray siblings = obj.optJSONArray("siblings");
                List<FileEntry> files = new ArrayList<>();
                if (siblings != null) {
                    for (int i = 0; i < siblings.length(); i++) {
                        org.json.JSONObject s = siblings.optJSONObject(i);
                        if (s == null) continue;
                        String filename = s.optString("rfilename", null);
                        if (filename == null) continue;
                        if (filename.endsWith(".task")) {
                            FileEntry fe = new FileEntry();
                            fe.displayName = filename;
                            fe.downloadUrl = "https://huggingface.co/" + repoId + "/resolve/main/" + filename;
                            org.json.JSONObject tagData = generateModelTag(filename);
                            fe.tags = tagData.optString("tag", "unknown");
                            fe.context = tagData.optInt("context", 0);
                            fe.description = tagData.optString("description", "No description");
                            files.add(fe);
                        }
                    }
                }
                return files;
            } else {
                android.util.Log.w("NewDownloadActivity", "No data available for repo: " + repoId);
                return new ArrayList<>();
            }
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error fetching model files for " + repoId, e);
            return new ArrayList<>();
        }
    }

    private List<ModelEntry> fetchGGUFModels() {
        List<ModelEntry> ggufModels = new ArrayList<>();
        try {
            File ggufCacheFile = getCacheFile("gguf_models.json");
            String jsonResponse = null;

            // Check cache first
            if (ggufCacheFile.exists() &&
                    (System.currentTimeMillis() - ggufCacheFile.lastModified()) < CACHE_MAX_AGE) {
                jsonResponse = readFile(ggufCacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cached GGUF models");
            }

            // Try to fetch fresh GGUF data if no valid cache and network is available
            if ((jsonResponse == null || jsonResponse.isEmpty()) && isNetworkAvailable()) {
                try {
                    android.util.Log.d("NewDownloadActivity", "Fetching GGUF models from API");
                    // Search for GGUF files with popular model types
                    URL url = new URL("https://huggingface.co/api/models?search=gguf&sort=downloads&direction=-1&limit=50&filter=gguf");
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(30000);
                    int code = conn.getResponseCode();

                    if (code == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        reader.close();

                        jsonResponse = sb.toString();
                        writeFile(ggufCacheFile, jsonResponse);
                        android.util.Log.d("NewDownloadActivity", "Successfully fetched and cached GGUF models");
                    } else {
                        android.util.Log.w("NewDownloadActivity", "GGUF API returned code: " + code);
                        // Try to fall back to any existing cache
                        if (ggufCacheFile.exists()) {
                            jsonResponse = readFile(ggufCacheFile);
                            android.util.Log.d("NewDownloadActivity", "Falling back to expired GGUF cache");
                        }
                    }
                } catch (Exception networkError) {
                    android.util.Log.e("NewDownloadActivity", "Network error fetching GGUF models", networkError);
                    // Try to use any existing cache
                    if (ggufCacheFile.exists()) {
                        jsonResponse = readFile(ggufCacheFile);
                        android.util.Log.d("NewDownloadActivity", "Using GGUF cache due to network error");
                    }
                }
            } else if ((jsonResponse == null || jsonResponse.isEmpty()) && ggufCacheFile.exists()) {
                // No network but cache exists - use it even if expired
                jsonResponse = readFile(ggufCacheFile);
                android.util.Log.d("NewDownloadActivity", "Using GGUF cache (offline)");
            }

            // Process the response if we have any data
            if (jsonResponse != null && !jsonResponse.isEmpty()) {
                org.json.JSONArray arr = new org.json.JSONArray(jsonResponse);
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    
                    String id = o.optString("modelId", o.optString("id", null));
                    if (id == null) continue;
                    
                    // Filter out some unwanted models or those without GGUF files
                    if (id.contains("dataset") || id.contains("space") || !hasGGUFFiles(id)) continue;
                    
                    ModelEntry entry = new ModelEntry();
                    entry.name = id.contains("/") ? id.substring(id.lastIndexOf('/') + 1) : id;
                    entry.repoId = id;
                    entry.files = fetchGGUFFiles(id);
                    
                    // Only add if we found GGUF files
                    if (entry.files != null && !entry.files.isEmpty()) {
                        ggufModels.add(entry);
                    }
                }
                android.util.Log.d("NewDownloadActivity", "Loaded " + ggufModels.size() + " GGUF models");
                return ggufModels;
            } else {
                android.util.Log.w("NewDownloadActivity", "No GGUF data available");
                return ggufModels;
            }
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error fetching GGUF models", e);
            return ggufModels;
        }
    }

    private boolean hasGGUFFiles(String repoId) {
        try {
            // For performance, we'll assume popular GGUF model repos have GGUF files
            // and skip the network check during bulk loading
            return true;
        } catch (Exception e) {
            // If we can't check, assume it might have GGUF files
            return true;
        }
    }

    private List<FileEntry> fetchGGUFFiles(String repoId) {
        try {
            File cacheFile = getCacheFile("gguf_" + repoId.replace("/", "_") + ".json");
            String jsonResponse = null;

            // Check cache first
            if (cacheFile.exists() &&
                    (System.currentTimeMillis() - cacheFile.lastModified()) < CACHE_MAX_AGE) {
                jsonResponse = readFile(cacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cached GGUF files for repo: " + repoId);
            }

            // Try to fetch fresh data if no valid cache and network is available
            if ((jsonResponse == null || jsonResponse.isEmpty()) && isNetworkAvailable()) {
                try {
                    android.util.Log.d("NewDownloadActivity", "Fetching GGUF files for repo: " + repoId);
                    URL url = new URL("https://huggingface.co/api/models/" + repoId);
                    HttpURLConnection conn = (HttpURLConnection) url.openConnection();
                    conn.setRequestMethod("GET");
                    conn.setConnectTimeout(15000);
                    conn.setReadTimeout(20000);
                    int code = conn.getResponseCode();

                    if (code == 200) {
                        BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        reader.close();

                        jsonResponse = sb.toString();
                        writeFile(cacheFile, jsonResponse);
                        android.util.Log.d("NewDownloadActivity", "Successfully fetched and cached GGUF files for: " + repoId);
                    } else {
                        android.util.Log.w("NewDownloadActivity", "GGUF API returned code " + code + " for repo: " + repoId);
                        // Try to use any existing cache even if expired
                        if (cacheFile.exists()) {
                            jsonResponse = readFile(cacheFile);
                            android.util.Log.d("NewDownloadActivity", "Using expired GGUF cache for repo: " + repoId);
                        }
                    }
                } catch (Exception networkError) {
                    android.util.Log.e("NewDownloadActivity", "Network error fetching GGUF files for " + repoId, networkError);
                    // Try to use any existing cache
                    if (cacheFile.exists()) {
                        jsonResponse = readFile(cacheFile);
                        android.util.Log.d("NewDownloadActivity", "Using GGUF cache due to network error for: " + repoId);
                    }
                }
            } else if ((jsonResponse == null || jsonResponse.isEmpty()) && cacheFile.exists()) {
                // No network but cache exists - use it even if expired
                jsonResponse = readFile(cacheFile);
                android.util.Log.d("NewDownloadActivity", "Using GGUF cache (offline) for repo: " + repoId);
            }

            // Process the response if we have any data
            if (jsonResponse != null && !jsonResponse.isEmpty()) {
                org.json.JSONObject obj = new org.json.JSONObject(jsonResponse);
                org.json.JSONArray siblings = obj.optJSONArray("siblings");
                List<FileEntry> files = new ArrayList<>();
                if (siblings != null) {
                    for (int i = 0; i < siblings.length(); i++) {
                        org.json.JSONObject s = siblings.optJSONObject(i);
                        if (s == null) continue;
                        String filename = s.optString("rfilename", null);
                        if (filename == null) continue;
                        if (filename.endsWith(".gguf")) {
                            FileEntry fe = new FileEntry();
                            fe.displayName = filename;
                            fe.downloadUrl = "https://huggingface.co/" + repoId + "/resolve/main/" + filename;
                            org.json.JSONObject tagData = generateGGUFModelTag(filename);
                            fe.tags = tagData.optString("tag", "gguf");
                            fe.context = tagData.optInt("context", 0);
                            fe.description = tagData.optString("description", "GGUF model file");
                            files.add(fe);
                        }
                    }
                }
                return files;
            } else {
                android.util.Log.w("NewDownloadActivity", "No GGUF data available for repo: " + repoId);
                return new ArrayList<>();
            }
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error fetching GGUF model files for " + repoId, e);
            return new ArrayList<>();
        }
    }

    private void filterModels(String query) {
        String q = query == null ? "" : query.trim().toLowerCase();
        List<ModelEntry> result = new ArrayList<>();
        
        for (ModelEntry m : allModels) {
            // Apply model type filter first
            if (!shouldIncludeModel(m)) {
                continue;
            }
            
            if (q.isEmpty()) {
                ModelEntry copy = new ModelEntry();
                copy.name = m.name;
                copy.repoId = m.repoId;
                copy.files = m.files != null ? new ArrayList<>(m.files) : new ArrayList<>();
                result.add(copy);
            } else {
                // Apply text search filter
                boolean nameMatches = m.name != null && m.name.toLowerCase().contains(q);
                List<FileEntry> filesMatched = new ArrayList<>();
                if (m.files != null) {
                    for (FileEntry f : m.files) {
                        String base = f.displayName != null ? f.displayName : "";
                        String pretty = prettyName(base);
                        if (base.toLowerCase().contains(q) || pretty.toLowerCase().contains(q)) {
                            filesMatched.add(f);
                        }
                    }
                }
                if (nameMatches || !filesMatched.isEmpty()) {
                    ModelEntry copy = new ModelEntry();
                    copy.name = m.name;
                    copy.repoId = m.repoId;
                    copy.files = nameMatches ? (m.files != null ? new ArrayList<>(m.files) : new ArrayList<>()) : filesMatched;
                    result.add(copy);
                }
            }
        }
        
        modelsAdapter.updateData(result);
        modelsAdapter.expanded.clear();
        if (!q.isEmpty()) {
            for (ModelEntry m : result) modelsAdapter.expanded.add(m.name);
        }
        modelsAdapter.notifyDataSetChanged();
    }

    private boolean shouldIncludeModel(ModelEntry model) {
        if (currentModelFilter == FILTER_ALL) {
            return true;
        }
        
        if (model.files == null || model.files.isEmpty()) {
            return false;
        }
        
        // Check what type of files this model has
        boolean hasLiteRTFiles = false;
        boolean hasGGUFFiles = false;
        
        for (FileEntry file : model.files) {
            if (file.displayName != null) {
                if (file.displayName.endsWith(".task")) {
                    hasLiteRTFiles = true;
                } else if (file.displayName.endsWith(".gguf")) {
                    hasGGUFFiles = true;
                }
            }
        }
        
        switch (currentModelFilter) {
            case FILTER_LITERT_ONLY:
                return hasLiteRTFiles;
            case FILTER_GGUF_ONLY:
                return hasGGUFFiles;
            default:
                return true;
        }
    }

    private class ModelsAdapter extends RecyclerView.Adapter<ModelsAdapter.ModelViewHolder> {
        private final List<ModelEntry> items;
        private final Set<String> expanded = new HashSet<>();

        ModelsAdapter(List<ModelEntry> items) {
            this.items = items != null ? items : new ArrayList<>();
        }

        void updateData(List<ModelEntry> newItems) {
            this.items.clear();
            if (newItems != null) {
                for (ModelEntry m : newItems) {
                    if (m != null && m.files != null && !m.files.isEmpty()) {
                        this.items.add(m);
                    }
                }
            }
            notifyDataSetChanged();
        }

        @Override
        public ModelViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.new_download_ui, parent, false);
            return new ModelViewHolder(view);
        }

        @Override
        public void onBindViewHolder(ModelViewHolder holder, int position) {
            ModelEntry model = items.get(position);
            holder.modelName.setText(prettyModelName(model.name));
            holder.filesRecycler.setLayoutManager(new LinearLayoutManager(holder.itemView.getContext()));
            FilesInnerAdapter filesAdapter = new FilesInnerAdapter(model.files);
            holder.filesRecycler.setAdapter(filesAdapter);

            // Add swipe gesture to files RecyclerView
            ItemTouchHelper itemTouchHelper = new ItemTouchHelper(createSwipeCallback(filesAdapter));
            itemTouchHelper.attachToRecyclerView(holder.filesRecycler);

            boolean isExpanded = expanded.contains(model.name);
            holder.filesRecycler.setVisibility(isExpanded ? View.VISIBLE : View.GONE);
            holder.itemView.setOnClickListener(v -> {
                if (expanded.contains(model.name)) {
                    expanded.remove(model.name);
                } else {
                    expanded.add(model.name);
                }
                notifyItemChanged(holder.getAdapterPosition());
            });
        }

        @Override
        public int getItemCount() { return items.size(); }

        class ModelViewHolder extends RecyclerView.ViewHolder {
            TextView modelName;
            RecyclerView filesRecycler;
            ModelViewHolder(View itemView) {
                super(itemView);
                modelName = itemView.findViewById(R.id.modelNameNew);
                filesRecycler = itemView.findViewById(R.id.avilableFIles);
            }
        }
    }

    private class FilesInnerAdapter extends RecyclerView.Adapter<FilesInnerAdapter.FileVH> {
        private final List<FileEntry> files;
        private RecyclerView recyclerView;

        FilesInnerAdapter(List<FileEntry> files) { this.files = files != null ? files : new ArrayList<>(); }

        @Override
        public void onAttachedToRecyclerView(RecyclerView recyclerView) {
            super.onAttachedToRecyclerView(recyclerView);
            this.recyclerView = recyclerView;
        }

        public RecyclerView getRecyclerView() {
            return recyclerView;
        }

        public List<FileEntry> getFiles() {
            return files;
        }

        @Override
        public FileVH onCreateViewHolder(ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.download_list, parent, false);
            return new FileVH(view);
        }

        @Override
        public void onBindViewHolder(FileVH holder, int position) {
            FileEntry f = files.get(position);
            holder.title.setText(prettyName(f.displayName));
            holder.modelDesc.setText(f.description);
            //convert int to string
            String conxtNo = f.context > 0 ? String.valueOf(f.context) : "N/A";
            holder.contextNumber.setText(conxtNo);
            holder.tagName.setText(f.tags != null ? f.tags : "unknown");



            // Check if this file is currently being downloaded
            boolean isDownloading = currentDownloadingUrl != null && currentDownloadingUrl.equals(f.downloadUrl);
            boolean isFileDownloaded = isFileDownloaded(f);
            android.util.Log.d("NewDownloadActivity", "File: " + f.displayName + ", isDownloading: " + isDownloading + ", isDownloaded: " + isFileDownloaded + ", currentUrl: " + currentDownloadingUrl);

            // Check if any download is active (not just this file)
            boolean anyDownloadActive = currentDownloadingUrl != null;

            if (isDownloading) {
                // Currently downloading - show download progress (blue)
                android.util.Log.d("NewDownloadActivity", "Showing download progress for: " + f.displayName);
                holder.downloadIcon.setVisibility(View.GONE);
                holder.arrowIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.VISIBLE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.fileDownloadProgress.setProgress(0);
                holder.fileProgressPercentage.setText("0%");
                holder.itemView.setTag(f.downloadUrl);
            } else if (isFileDownloaded) {
                // File is downloaded - show arrow button
                holder.downloadIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.GONE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.arrowIcon.setVisibility(View.VISIBLE);
                holder.arrowIcon.setAlpha(1.0f);
                holder.itemView.setTag(null);
                holder.arrowIcon.setOnClickListener(v -> {
                    // Show loading indicator while launching model
                    showModelLoading(holder);

                    // Navigate to NewUIActivity without download parameters to skip download flow
                    Intent uiIntent = new Intent(holder.itemView.getContext(), NewUIActivity.class);
                    // Handle both remote URLs and local file paths
                    String modelPath = f.downloadUrl.startsWith("file://") ?
                            f.downloadUrl.substring(7) : f.downloadUrl; // Remove "file://" prefix for local files
                    uiIntent.putExtra("loaded_model_path", modelPath);
                    uiIntent.putExtra("loaded_model_name", prettyName(f.displayName));
                    holder.itemView.getContext().startActivity(uiIntent);
                });
            } else if (anyDownloadActive) {
                // Another file is downloading, disable this download button
                holder.downloadIcon.setVisibility(View.VISIBLE);
                holder.arrowIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.GONE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.itemView.setTag(null);
                // Make download icon appear disabled
                holder.downloadIcon.setAlpha(0.3f);
                holder.downloadIcon.setOnClickListener(v -> {
                    Toast.makeText(holder.itemView.getContext(), "Another download is in progress. Please wait.", Toast.LENGTH_SHORT).show();
                });
            } else {
                // No downloads active, enable download button
                holder.downloadIcon.setVisibility(View.VISIBLE);
                holder.arrowIcon.setVisibility(View.GONE);
                holder.progressLayout.setVisibility(View.GONE);
                holder.loadingLayout.setVisibility(View.GONE);
                holder.itemView.setTag(null);
                holder.downloadIcon.setAlpha(1.0f);
                holder.downloadIcon.setOnClickListener(v -> {
                    onRemoteFileSelected(f);
                });
            }

            holder.itemView.setOnClickListener(v -> {
                if (isDownloading) {
                    // Do nothing if this file is downloading
                    return;
                } else if (isFileDownloaded) {
                    // Show loading indicator while launching model
                    showModelLoading(holder);

                    // Navigate to NewUIActivity without download parameters to skip download flow
                    Intent uiIntent = new Intent(holder.itemView.getContext(), NewUIActivity.class);
                    // Handle both remote URLs and local file paths
                    String modelPath = f.downloadUrl.startsWith("file://") ?
                            f.downloadUrl.substring(7) : f.downloadUrl; // Remove "file://" prefix for local files
                    uiIntent.putExtra("loaded_model_path", modelPath);
                    uiIntent.putExtra("loaded_model_name", prettyName(f.displayName));
                    holder.itemView.getContext().startActivity(uiIntent);
                } else if (anyDownloadActive) {
                    // Show message if another download is active
                    Toast.makeText(holder.itemView.getContext(), "Another download is in progress. Please wait.", Toast.LENGTH_SHORT).show();
                } else {
                    // No downloads active, allow download
                    onRemoteFileSelected(f);
                }
            });
        }

        @Override
        public int getItemCount() { return files.size(); }

        class FileVH extends RecyclerView.ViewHolder {
            TextView title, modelDesc, contextNumber, tagName;
            ImageView downloadIcon;
            ImageView arrowIcon;
            CircularProgressIndicator fileDownloadProgress;
            TextView fileProgressPercentage;
            View progressLayout;
            CircularProgressIndicator fileLoadingProgress;
            TextView fileLoadingText;
            View loadingLayout;
            View swipeActionBackground;
            ImageView swipeActionIcon;


            public FileVH(View itemView) {
                super(itemView);
                this.title = itemView.findViewById(R.id.fileName);
                this.modelDesc = itemView.findViewById(R.id.model_desc);
                this.contextNumber = itemView.findViewById(R.id.contextNumber);
                this.tagName = itemView.findViewById(R.id.tagName);
                this.downloadIcon = itemView.findViewById(R.id.fileDownload);
                this.arrowIcon = itemView.findViewById(R.id.fileArrow);
                this.progressLayout = itemView.findViewById(R.id.progressLayout);
                this.fileDownloadProgress = itemView.findViewById(R.id.fileDownloadProgress);
                this.fileProgressPercentage = itemView.findViewById(R.id.fileProgressPercentage);
                this.loadingLayout = itemView.findViewById(R.id.loadingLayout);
                this.fileLoadingProgress = itemView.findViewById(R.id.fileLoadingProgress);
                this.fileLoadingText = itemView.findViewById(R.id.fileLoadingText);
                this.swipeActionBackground = itemView.findViewById(R.id.swipeActionBackground);
                this.swipeActionIcon = itemView.findViewById(R.id.swipeActionIcon);
            }
        }
    }

    private String prettyName(String filename) {
        if (filename == null) return "";
        String name = filename;
        int dot = name.lastIndexOf('.');
        if (dot > 0) name = name.substring(0, dot);
        name = name.replace('-', ' ').replace('_', ' ').trim();
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            String out = p.substring(0, 1).toUpperCase() + p.substring(1).toLowerCase();
            if (sb.length() > 0) sb.append(' ');
            sb.append(out);
        }
        return sb.toString();
    }

    private void onRemoteFileSelected(FileEntry file) {
        if (file == null || file.downloadUrl == null) {
            Toast.makeText(this, "Invalid file", Toast.LENGTH_SHORT).show();
            return;
        }

        // Handle local files (already downloaded) - just launch them
        if (file.downloadUrl.startsWith("file://")) {
            String modelPath = file.downloadUrl.substring(7); // Remove "file://" prefix
            Intent uiIntent = new Intent(this, NewUIActivity.class);
            uiIntent.putExtra("loaded_model_path", modelPath);
            uiIntent.putExtra("loaded_model_name", prettyName(file.displayName));
            startActivity(uiIntent);
            return;
        }

        // Set the downloading URL immediately when user selects a file
        currentDownloadingUrl = file.downloadUrl;
        android.util.Log.d("NewDownloadActivity", "Setting currentDownloadingUrl to: " + currentDownloadingUrl);

        // Save download state to preferences
        saveDownloadState(file.downloadUrl);

        // Update UI to show progress state immediately
        modelsAdapter.notifyDataSetChanged();
        Toast.makeText(this, "Starting download...", Toast.LENGTH_SHORT).show();

        // Start download service first
        String modelName = prettyModelName(file.displayName != null ? file.displayName : "Model");
        String fileName = file.displayName != null ? file.displayName : urlParser.getRepoName(file.downloadUrl);

        // Save model name to download state for NewUIActivity
        downloadPrefs.edit()
                .putString("current_model_name", modelName)
                .apply();

        // Also save to the SharedPreferences that NewUIActivity checks
        SharedPreferences uiDownloadPrefs = getSharedPreferences("download_prefs", MODE_PRIVATE);
        uiDownloadPrefs.edit()
                .putString("current_model_name", modelName)
                .apply();

        Intent downloadIntent = new Intent(this, DownloadService.class);
        downloadIntent.putExtra("url", file.downloadUrl);
        downloadIntent.putExtra("fileName", fileName);
        downloadIntent.putExtra("modelName", modelName);
        downloadIntent.putExtra("modelImage", "");
        downloadIntent.putExtra("modelCompany", "LiteRT");
        downloadIntent.putExtra("modelSize", "-");
        downloadIntent.putExtra("modelDownloadUrl", file.downloadUrl);

        startService(downloadIntent);

        // Wait a moment for UI to update, then navigate
        new android.os.Handler().postDelayed(() -> {
            Intent uiIntent = new Intent(this, NewUIActivity.class);
            uiIntent.putExtra("model_url", file.downloadUrl);
            uiIntent.putExtra("model_fileName", fileName);
            uiIntent.putExtra("model_modelName", modelName);
            uiIntent.putExtra("model_modelImage", "");
            uiIntent.putExtra("model_modelCompany", "LiteRT");
            uiIntent.putExtra("model_modelSize", "-");
            uiIntent.putExtra("model_modelDownloadUrl", file.downloadUrl);
            startActivity(uiIntent);
        }, 500); // 500ms delay to see progress bar
    }

    private static class ModelEntry {
        String name;
        List<FileEntry> files;
        String repoId;
    }

    private static class FileEntry {
        int context;
        String description;
        String displayName;
        String downloadUrl;
        String tags;

    }

    private String prettyModelName(String raw) {
        if (raw == null) return "";
        String name = raw.replace('-', ' ').replace('_', ' ').trim();
        String[] parts = name.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            String out = p.substring(0, 1).toUpperCase() + (p.length() > 1 ? p.substring(1).toLowerCase() : "");
            if (sb.length() > 0) sb.append(' ');
            sb.append(out);
        }
        return sb.toString();
    }

    private void showModelLoading(FilesInnerAdapter.FileVH holder) {
        // Hide other UI elements and show loading indicator
        holder.downloadIcon.setVisibility(View.GONE);
        holder.arrowIcon.setVisibility(View.GONE);
        holder.progressLayout.setVisibility(View.GONE);
        holder.loadingLayout.setVisibility(View.VISIBLE);

        // Auto-hide loading after 2 seconds (model should be launching)
        new Handler(getMainLooper()).postDelayed(() -> {
            if (holder.loadingLayout != null) {
                holder.loadingLayout.setVisibility(View.GONE);
                holder.arrowIcon.setVisibility(View.VISIBLE);
            }
        }, 2000);
    }

    private ItemTouchHelper.SimpleCallback createSwipeCallback(FilesInnerAdapter adapter) {
        return new ItemTouchHelper.SimpleCallback(0, ItemTouchHelper.LEFT) {
            @Override
            public boolean onMove(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                if (position >= 0 && position < adapter.files.size()) {
                    FileEntry file = adapter.files.get(position);
                    handleSwipeAction(file, adapter, position);
                }
            }

            @Override
            public void onChildDraw(Canvas c, RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder, float dX, float dY, int actionState, boolean isCurrentlyActive) {
                if (actionState == ItemTouchHelper.ACTION_STATE_SWIPE) {
                    View itemView = viewHolder.itemView;
                    View foregroundCard = itemView.findViewById(R.id.foregroundCard);
                    View swipeBackground = itemView.findViewById(R.id.swipeActionBackground);
                    ImageView swipeIcon = itemView.findViewById(R.id.swipeActionIcon);

                    if (foregroundCard != null && swipeBackground != null && swipeIcon != null) {
                        // Determine which action to show based on file state
                        int position = viewHolder.getAdapterPosition();
                        if (position >= 0 && position < adapter.files.size()) {
                            FileEntry file = adapter.files.get(position);
                            boolean isCurrentlyDownloading = currentDownloadingUrl != null && currentDownloadingUrl.equals(file.downloadUrl);

                            if (isCurrentlyDownloading) {
                                // Show cancel icon and red background
                                swipeBackground.setBackgroundColor(0xFFFF5722); // Red
                                swipeIcon.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);
                            } else if (isFileDownloaded(file)) {
                                // Show delete icon and red background
                                swipeBackground.setBackgroundColor(0xFFFF5722); // Red
                                swipeIcon.setImageResource(android.R.drawable.ic_menu_delete);
                            } else {
                                // Show disabled state
                                swipeBackground.setBackgroundColor(0xFF9E9E9E); // Gray
                                swipeIcon.setImageResource(android.R.drawable.ic_menu_info_details);
                            }
                        }

                        // Limit swipe distance to show partial reveal
                        float maxSwipe = itemView.getWidth() * 0.3f; // 30% of width
                        float clampedDX = Math.max(-maxSwipe, dX);

                        // Show background when swiping left
                        if (clampedDX < 0) {
                            swipeBackground.setVisibility(View.VISIBLE);
                        } else {
                            swipeBackground.setVisibility(View.GONE);
                        }

                        // Move the foreground card
                        foregroundCard.setTranslationX(clampedDX);

                        // Don't call super to prevent default behavior
                        return;
                    }
                }

                super.onChildDraw(c, recyclerView, viewHolder, dX, dY, actionState, isCurrentlyActive);
            }

            @Override
            public float getSwipeThreshold(RecyclerView.ViewHolder viewHolder) {
                return 0.3f; // Trigger action at 30% swipe
            }

            @Override
            public void clearView(RecyclerView recyclerView, RecyclerView.ViewHolder viewHolder) {
                super.clearView(recyclerView, viewHolder);

                // Reset the view position when swipe is released
                View itemView = viewHolder.itemView;
                View foregroundCard = itemView.findViewById(R.id.foregroundCard);
                View swipeBackground = itemView.findViewById(R.id.swipeActionBackground);

                if (foregroundCard != null) {
                    foregroundCard.setTranslationX(0);
                }
                if (swipeBackground != null) {
                    swipeBackground.setVisibility(View.GONE);
                }
            }
        };
    }

    private void handleSwipeAction(FileEntry file, FilesInnerAdapter adapter, int position) {
        boolean isCurrentlyDownloading = currentDownloadingUrl != null && currentDownloadingUrl.equals(file.downloadUrl);

        if (isCurrentlyDownloading) {
            // Cancel download
            showCancelDownloadDialog(adapter, position);
        } else {
            // Check if file is downloaded and show delete option
            if (isFileDownloaded(file)) {
                showDeleteFileDialog(file, adapter, position);
            } else {
                // File not downloaded, restore item
                adapter.notifyItemChanged(position);
                Toast.makeText(this, "File not downloaded yet", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showCancelDownloadDialog(FilesInnerAdapter adapter, int position) {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Cancel Download")
                .setMessage("Are you sure you want to cancel the current download?")
                .setPositiveButton("Yes", (dialog, which) -> {
                    // Send cancel broadcast
                    Intent cancelIntent = new Intent("CANCEL_DOWNLOAD");
                    LocalBroadcastManager.getInstance(this).sendBroadcast(cancelIntent);

                    currentDownloadingUrl = null;
                    clearDownloadState();

                    // Refresh UI
                    runOnUiThread(() -> {
                        modelsAdapter.notifyDataSetChanged();
                        Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show();
                    });
                })
                .setNegativeButton("No", (dialog, which) -> {
                    // Restore item position
                    adapter.notifyItemChanged(position);
                })
                .setOnCancelListener(dialog -> {
                    // Restore item position if dialog is cancelled
                    adapter.notifyItemChanged(position);
                })
                .show();
    }

    private void showDeleteFileDialog(FileEntry file, FilesInnerAdapter adapter, int position) {
        String fileName = file.displayName != null ? file.displayName : "file";
        new MaterialAlertDialogBuilder(this)
                .setTitle("Delete File")
                .setMessage("Are you sure you want to delete " + fileName + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    if (deleteDownloadedFile(file)) {
                        Toast.makeText(this, "File deleted successfully", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Failed to delete file", Toast.LENGTH_SHORT).show();
                    }
                    adapter.notifyItemChanged(position);
                })
                .setNegativeButton("Cancel", (dialog, which) -> {
                    adapter.notifyItemChanged(position);
                })
                .setOnCancelListener(dialog -> {
                    adapter.notifyItemChanged(position);
                })
                .show();
    }

    private boolean isFileDownloaded(FileEntry file) {
        try {
            // Handle local file URLs (for offline downloaded models)
            if (file.downloadUrl.startsWith("file://")) {
                File localFile = new File(file.downloadUrl.substring(7)); // Remove "file://" prefix
                boolean exists = localFile.exists() && localFile.length() > 0;
                android.util.Log.d("NewDownloadActivity", "Checking local file: " + localFile.getAbsolutePath() + ", exists: " + exists);
                return exists;
            }

            // Handle remote URLs (for online models)
            // Use the same URL parsing logic as DownloadService
            String repoName = urlParser.getRepoName(file.downloadUrl);
            String fileName = urlParser.getFilename(file.downloadUrl);

            // Create directory path: llms/reponame_split_by_first_dot_lowercase
            String dirName = repoName.split("\\.")[0].toLowerCase();
            File modelDir = new File(getFilesDir(), "llms/" + dirName);

            if (!modelDir.exists()) {
                android.util.Log.d("NewDownloadActivity", "Model directory doesn't exist: " + modelDir.getAbsolutePath());
                return false;
            }

            File downloadedFile = new File(modelDir, fileName);
            boolean exists = downloadedFile.exists() && downloadedFile.length() > 0;

            android.util.Log.d("NewDownloadActivity", "Checking file: " + downloadedFile.getAbsolutePath() + ", exists: " + exists);
            return exists;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error checking if file is downloaded for URL: " + file.downloadUrl, e);
            return false;
        }
    }

    private boolean deleteDownloadedFile(FileEntry file) {
        try {
            // Handle local file URLs (for offline downloaded models)
            if (file.downloadUrl.startsWith("file://")) {
                File localFile = new File(file.downloadUrl.substring(7)); // Remove "file://" prefix
                File modelDir = localFile.getParentFile();
                File modelInfoFile = new File(modelDir, "model_info.json");

                boolean success = true;
                if (localFile.exists()) {
                    success &= localFile.delete();
                    android.util.Log.d("NewDownloadActivity", "Deleted local model file: " + localFile.getAbsolutePath());
                }
                if (modelInfoFile.exists()) {
                    success &= modelInfoFile.delete();
                    android.util.Log.d("NewDownloadActivity", "Deleted model info file: " + modelInfoFile.getAbsolutePath());
                }

                // Try to delete the directory if it's empty
                if (modelDir != null && modelDir.exists() && modelDir.listFiles() != null && modelDir.listFiles().length == 0) {
                    boolean dirDeleted = modelDir.delete();
                    android.util.Log.d("NewDownloadActivity", "Deleted empty directory: " + modelDir.getAbsolutePath() + ", success: " + dirDeleted);
                }

                return success;
            }

            // Handle remote URLs (for online models)
            // Use the same URL parsing logic as DownloadService
            String repoName = urlParser.getRepoName(file.downloadUrl);
            String fileName = urlParser.getFilename(file.downloadUrl);

            // Create directory path: llms/reponame_split_by_first_dot_lowercase
            String dirName = repoName.split("\\.")[0].toLowerCase();
            File modelDir = new File(getFilesDir(), "llms/" + dirName);

            if (!modelDir.exists()) {
                android.util.Log.d("NewDownloadActivity", "Model directory doesn't exist for deletion: " + modelDir.getAbsolutePath());
                return false;
            }

            File downloadedFile = new File(modelDir, fileName);
            File modelInfoFile = new File(modelDir, "model_info.json");

            boolean success = true;
            if (downloadedFile.exists()) {
                success &= downloadedFile.delete();
                android.util.Log.d("NewDownloadActivity", "Deleted model file: " + downloadedFile.getAbsolutePath());
            }
            if (modelInfoFile.exists()) {
                success &= modelInfoFile.delete();
                android.util.Log.d("NewDownloadActivity", "Deleted model info file: " + modelInfoFile.getAbsolutePath());
            }

            // Try to delete the directory if it's empty
            if (modelDir.exists() && modelDir.listFiles() != null && modelDir.listFiles().length == 0) {
                boolean dirDeleted = modelDir.delete();
                android.util.Log.d("NewDownloadActivity", "Deleted empty directory: " + modelDir.getAbsolutePath() + ", success: " + dirDeleted);
            }

            return success;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error deleting file", e);
            return false;
        }
    }

    private void updateFileProgress(int progress) {
        if (currentDownloadingUrl == null) {
            android.util.Log.d("NewDownloadActivity", "No current downloading URL, skipping progress update");
            return;
        }

        android.util.Log.d("NewDownloadActivity", "Updating progress to " + progress + "% for URL: " + currentDownloadingUrl);

        runOnUiThread(() -> {
            // Find and update all visible file items
            for (int i = 0; i < modelsRecyclerView.getChildCount(); i++) {
                View modelView = modelsRecyclerView.getChildAt(i);
                RecyclerView filesRecycler = modelView.findViewById(R.id.avilableFIles);

                if (filesRecycler != null) {
                    updateProgressInFilesRecycler(filesRecycler, progress);
                }
            }
        });
    }

    private void updateProgressInFilesRecycler(RecyclerView filesRecycler, int progress) {
        for (int j = 0; j < filesRecycler.getChildCount(); j++) {
            View fileView = filesRecycler.getChildAt(j);

            // Check if this view is for the downloading file
            String viewTag = (String) fileView.getTag();
            if (viewTag != null && viewTag.equals(currentDownloadingUrl)) {
                View progressLayout = fileView.findViewById(R.id.progressLayout);
                CircularProgressIndicator progressIndicator = fileView.findViewById(R.id.fileDownloadProgress);
                TextView percentageText = fileView.findViewById(R.id.fileProgressPercentage);

                if (progressLayout != null && progressIndicator != null && percentageText != null) {
                    progressLayout.setVisibility(View.VISIBLE);
                    progressIndicator.setProgress(progress);
                    percentageText.setText(progress + "%");

                    // Hide download icon
                    ImageView downloadIcon = fileView.findViewById(R.id.fileDownload);
                    if (downloadIcon != null) {
                        downloadIcon.setVisibility(View.GONE);
                    }
                }
                break;
            }
        }
    }

    private void updateAdapterForDownloadStart() {
        modelsAdapter.notifyDataSetChanged();
    }

    private void updateAdapterForDownloadEnd() {
        modelsAdapter.notifyDataSetChanged();
    }

    private void setupDownloadMonitoring() {
        downloadProgressReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                String action = intent.getAction();
                if (action == null) return;

                switch (action) {
                    case DownloadService.ACTION_PROGRESS:
                        int progress = intent.getIntExtra(DownloadService.EXTRA_PROGRESS, 0);
                        android.util.Log.d("NewDownloadActivity", "Progress received: " + progress + "% for URL: " + currentDownloadingUrl);
                        updateFileProgress(progress);
                        break;
                    case "DOWNLOAD_STARTED":
                        String downloadUrl = intent.getStringExtra("download_url");
                        android.util.Log.d("NewDownloadActivity", "Download started for URL: " + downloadUrl);
                        if (downloadUrl != null) {
                            currentDownloadingUrl = downloadUrl;
                            runOnUiThread(() -> {
                                modelsAdapter.notifyDataSetChanged();
                                Toast.makeText(NewDownloadActivity.this, "Download started", Toast.LENGTH_SHORT).show();
                            });
                        }
                        isDownloadServiceRunning = true;
                        break;
                    case "DOWNLOAD_COMPLETED":
                        runOnUiThread(() -> {
                            Toast.makeText(NewDownloadActivity.this, "Download completed", Toast.LENGTH_SHORT).show();
                        });
                        // Fall through
                    case "DOWNLOAD_CANCELLED":
                        currentDownloadingUrl = null;
                        isDownloadServiceRunning = false;
                        clearDownloadState();
                        runOnUiThread(() -> {
                            modelsAdapter.notifyDataSetChanged();
                        });
                        break;
                }
            }
        };

        IntentFilter filter = new IntentFilter();
        filter.addAction(DownloadService.ACTION_PROGRESS);
        filter.addAction("DOWNLOAD_STARTED");
        filter.addAction("DOWNLOAD_COMPLETED");
        filter.addAction("DOWNLOAD_CANCELLED");
        LocalBroadcastManager.getInstance(this).registerReceiver(downloadProgressReceiver, filter);
    }

    private void setupNetworkMonitoring() {
        networkStateReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if (ConnectivityManager.CONNECTIVITY_ACTION.equals(intent.getAction())) {
                    boolean wasOffline = isOfflineMode;
                    boolean hasNetwork = isNetworkAvailable();

                    // Only handle actual state changes
                    if (wasOffline != !hasNetwork) {
                        android.util.Log.d("NewDownloadActivity", "Network state changed via broadcast. Online: " + hasNetwork);
                        handleNetworkStateChange(hasNetwork);
                    }
                }
            }
        };

        IntentFilter networkFilter = new IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION);
        registerReceiver(networkStateReceiver, networkFilter);
    }

    private void handleNetworkStateChange(boolean hasNetwork) {
        if (!hasNetwork) {
            // Went offline - show only downloaded models
            isOfflineMode = true;
            switchToDownloadedModelsOnly();
        } else {
            // Came online - show cached models first, then refresh
            isOfflineMode = false;
            switchToOnlineMode();
        }
    }

    private void checkForActiveDownload() {
        // Check if DownloadService is running
        ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
        if (manager != null) {
            for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
                if (DownloadService.class.getName().equals(service.service.getClassName())) {
                    isDownloadServiceRunning = true;
                    showActiveDownloadAlert();
                    break;
                }
            }
        }
    }

    private void showActiveDownloadAlert() {
        new MaterialAlertDialogBuilder(this)
                .setTitle("Active Download Detected")
                .setMessage("There is an active model download in progress. You can see its progress on the downloading file.")
                .setPositiveButton("OK", null)
                .setIcon(android.R.drawable.stat_sys_download)
                .show();
    }

    private void saveDownloadState(String downloadUrl) {
        downloadPrefs.edit()
                .putString("current_download_url", downloadUrl)
                .putBoolean("is_downloading", true)
                .apply();

        // Also save to the SharedPreferences that NewUIActivity checks
        SharedPreferences uiDownloadPrefs = getSharedPreferences("download_prefs", MODE_PRIVATE);
        uiDownloadPrefs.edit()
                .putString("current_download_url", downloadUrl)
                .putBoolean("is_downloading", true)
                .apply();

        android.util.Log.d("NewDownloadActivity", "Saved download state: " + downloadUrl);
    }

    private void clearDownloadState() {
        downloadPrefs.edit()
                .remove("current_download_url")
                .putBoolean("is_downloading", false)
                .apply();

        // Also clear from the SharedPreferences that NewUIActivity checks
        SharedPreferences uiDownloadPrefs = getSharedPreferences("download_prefs", MODE_PRIVATE);
        uiDownloadPrefs.edit()
                .remove("current_download_url")
                .putBoolean("is_downloading", false)
                .apply();

        android.util.Log.d("NewDownloadActivity", "Cleared download state");
    }

    private void restoreDownloadState() {
        if (downloadPrefs.getBoolean("is_downloading", false)) {
            String savedUrl = downloadPrefs.getString("current_download_url", null);
            if (savedUrl != null) {
                // Validate if DownloadService is actually running
                if (isDownloadServiceActuallyRunning()) {
                    currentDownloadingUrl = savedUrl;
                    android.util.Log.d("NewDownloadActivity", "Restored download state: " + savedUrl);
                    modelsAdapter.notifyDataSetChanged();
                } else {
                    // Download service is not running, clear stale state
                    android.util.Log.d("NewDownloadActivity", "Download service not running, clearing stale download state");
                    clearDownloadState();
                    currentDownloadingUrl = null;
                }
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Validate and clean up download state on resume
        validateDownloadState();
        restoreDownloadState();
        if (isDownloadServiceRunning && currentDownloadingUrl != null) {
            modelsAdapter.notifyDataSetChanged();
        }

        // Check cache age and notify user if data might be outdated
        checkCacheAge();
    }

    private void checkCacheAge() {
        File mainCache = getCacheFile("litert_models.json");
        File processedCache = getCacheFile(PROCESSED_MODELS_CACHE);

        if (!isNetworkAvailable() && processedCache.exists()) {
            long cacheAge = System.currentTimeMillis() - processedCache.lastModified();
            long daysOld = cacheAge / (24 * 60 * 60 * 1000);

            if (daysOld > 1) {
                Toast.makeText(this, "Showing " + daysOld + " day(s) old cached data. Connect to internet to update.",
                        Toast.LENGTH_LONG).show();
            }
        }
    }

    /**
     * Validates download state and cleans up if service is not running
     */
    private void validateDownloadState() {
        if (downloadPrefs.getBoolean("is_downloading", false)) {
            if (!isDownloadServiceActuallyRunning()) {
                android.util.Log.d("NewDownloadActivity", "Detected stale download state, cleaning up");
                clearDownloadState();
                currentDownloadingUrl = null;

                // Show toast to inform user
                runOnUiThread(() -> {
                    Toast.makeText(this, "Previous download was interrupted. You can start a new download.", Toast.LENGTH_LONG).show();
                });
            }
        }
    }

    /**
     * Checks if DownloadService is actually running using ActivityManager
     */
    private boolean isDownloadServiceActuallyRunning() {
        try {
            ActivityManager activityManager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (activityManager != null) {
                for (ActivityManager.RunningServiceInfo service : activityManager.getRunningServices(Integer.MAX_VALUE)) {
                    if (DownloadService.class.getName().equals(service.service.getClassName())) {
                        android.util.Log.d("NewDownloadActivity", "DownloadService is running");
                        return true;
                    }
                }
            }
            android.util.Log.d("NewDownloadActivity", "DownloadService is not running");
            return false;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error checking service status: " + e.getMessage());
            return false;
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (downloadProgressReceiver != null) {
            LocalBroadcastManager.getInstance(this).unregisterReceiver(downloadProgressReceiver);
        }

        if (networkStateReceiver != null) {
            try {
                unregisterReceiver(networkStateReceiver);
            } catch (IllegalArgumentException e) {
                // Receiver not registered
                android.util.Log.d("NewDownloadActivity", "Network receiver was not registered");
            }
        }

        // Clean up network monitoring
        if (networkCheckHandler != null && networkCheckRunnable != null) {
            networkCheckHandler.removeCallbacks(networkCheckRunnable);
        }
    }

    private org.json.JSONObject generateModelTag(String fileName) {
        org.json.JSONObject obj = new org.json.JSONObject();
        try {
            if (fileName.contains("f32")) obj.put("tag", "high_quality");
            else if (fileName.contains("q8")) obj.put("tag", "balanced");
            else if (fileName.contains("q4") || fileName.contains("int4")) obj.put("tag", "fast");
            else obj.put("tag", "unknown");

            if (fileName.contains("ekv4096")) obj.put("context", 4096);
            else if (fileName.contains("ekv2048")) obj.put("context", 2048);
            else if (fileName.contains("ekv1280")) obj.put("context", 1280);
            else obj.put("context", 0);

            if (fileName.contains("multi-prefill"))
                obj.put("description", "Optimized for multi-turn chat");
            else
                obj.put("description", "Standard sequential model");

        } catch (org.json.JSONException e) {
            e.printStackTrace();
        }
        return obj;
    }

    private org.json.JSONObject generateGGUFModelTag(String fileName) {
        org.json.JSONObject obj = new org.json.JSONObject();
        try {
            // Analyze quantization level
            if (fileName.toLowerCase().contains("f32")) {
                obj.put("tag", "high_quality");
            } else if (fileName.toLowerCase().contains("f16")) {
                obj.put("tag", "high_quality");
            } else if (fileName.toLowerCase().contains("q8_0") || fileName.toLowerCase().contains("q8")) {
                obj.put("tag", "balanced");
            } else if (fileName.toLowerCase().contains("q6_k")) {
                obj.put("tag", "balanced");
            } else if (fileName.toLowerCase().contains("q5_k_m") || fileName.toLowerCase().contains("q5_k") || fileName.toLowerCase().contains("q5_1") || fileName.toLowerCase().contains("q5_0")) {
                obj.put("tag", "balanced");
            } else if (fileName.toLowerCase().contains("q4_k_m") || fileName.toLowerCase().contains("q4_k") || fileName.toLowerCase().contains("q4_1") || fileName.toLowerCase().contains("q4_0")) {
                obj.put("tag", "fast");
            } else if (fileName.toLowerCase().contains("q3_k_m") || fileName.toLowerCase().contains("q3_k") || fileName.toLowerCase().contains("q3")) {
                obj.put("tag", "very_fast");
            } else if (fileName.toLowerCase().contains("q2_k") || fileName.toLowerCase().contains("q2")) {
                obj.put("tag", "ultra_fast");
            } else {
                obj.put("tag", "gguf");
            }

            // Try to extract context length from filename
            if (fileName.toLowerCase().contains("32k") || fileName.toLowerCase().contains("32768")) {
                obj.put("context", 32768);
            } else if (fileName.toLowerCase().contains("16k") || fileName.toLowerCase().contains("16384")) {
                obj.put("context", 16384);
            } else if (fileName.toLowerCase().contains("8k") || fileName.toLowerCase().contains("8192")) {
                obj.put("context", 8192);
            } else if (fileName.toLowerCase().contains("4k") || fileName.toLowerCase().contains("4096")) {
                obj.put("context", 4096);
            } else if (fileName.toLowerCase().contains("2k") || fileName.toLowerCase().contains("2048")) {
                obj.put("context", 2048);
            } else {
                obj.put("context", 0); // Unknown context
            }

            // Generate description based on filename patterns
            if (fileName.toLowerCase().contains("chat") || fileName.toLowerCase().contains("instruct")) {
                obj.put("description", "Chat/Instruction-tuned GGUF model");
            } else if (fileName.toLowerCase().contains("code")) {
                obj.put("description", "Code generation GGUF model");
            } else if (fileName.toLowerCase().contains("uncensored")) {
                obj.put("description", "Uncensored GGUF model");
            } else if (fileName.toLowerCase().contains("merge") || fileName.toLowerCase().contains("mix")) {
                obj.put("description", "Merged/Mixed GGUF model");
            } else {
                obj.put("description", "GGUF format model file");
            }

        } catch (org.json.JSONException e) {
            e.printStackTrace();
        }
        return obj;
    }

}
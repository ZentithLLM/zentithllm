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
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.DownloadService;
import in.nishantapps.zentithllmai.extras.urlParser;
import in.nishantapps.zentithllmai.utils.ModelNameUtils;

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

    private static final String PROCESSED_MODELS_CACHE = "processed_models.json";
    private boolean isOfflineMode = false;

    // Track URLs being fetched to avoid duplicate requests
    private final Set<String> fetchingSizeUrls = Collections.synchronizedSet(new HashSet<>());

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
            applyOfflineNamingFromCache(downloadedModels, null);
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
        new Thread(this::loadRemoteModels).start();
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
        menu.add(0, 4, 0, "Fetch Missing Sizes")
                .setIcon(android.R.drawable.stat_sys_download)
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
            case 4: // Fetch Missing Sizes
                fetchMissingSizesManually();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    private void fetchMissingSizesManually() {
        if (!isNetworkAvailable()) {
            Toast.makeText(this, "Network connection required to fetch file sizes", Toast.LENGTH_SHORT).show();
            return;
        }

        if (allModels.isEmpty()) {
            Toast.makeText(this, "No models loaded", Toast.LENGTH_SHORT).show();
            return;
        }

        Toast.makeText(this, "Fetching missing file sizes...", Toast.LENGTH_SHORT).show();
        fetchMissingFileSizes(allModels);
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
        if (loadingModelsProgression != null) {
            loadingModelsProgression.setVisibility(View.VISIBLE);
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

    private List<ModelEntry> deepCopyModels(List<ModelEntry> source) {
        List<ModelEntry> result = new ArrayList<>();
        if (source == null) {
            return result;
        }
        for (ModelEntry model : source) {
            if (model == null) continue;
            ModelEntry copy = new ModelEntry();
            copy.name = model.name;
            copy.repoId = model.repoId;
            if (model.files != null) {
                copy.files = new ArrayList<>();
                for (FileEntry file : model.files) {
                    if (file == null) continue;
                    FileEntry fileCopy = new FileEntry();
                    fileCopy.displayName = file.displayName;
                    fileCopy.downloadUrl = file.downloadUrl;
                    fileCopy.tags = file.tags;
                    fileCopy.context = file.context;
                    fileCopy.description = file.description;
                    fileCopy.size = file.size;
                    copy.files.add(fileCopy);
                }
            }
            result.add(copy);
        }
        return result;
    }

    private void sortModelsAlphabetically(List<ModelEntry> models) {
        if (models == null || models.isEmpty()) {
            return;
        }
        Collections.sort(models, (a, b) -> safeCompare(a != null ? a.name : null, b != null ? b.name : null));
        for (ModelEntry model : models) {
            if (model != null && model.files != null && !model.files.isEmpty()) {
                Collections.sort(model.files, (f1, f2) -> safeCompare(
                        f1 != null ? f1.displayName : null,
                        f2 != null ? f2.displayName : null
                ));
            }
        }
    }

    private int safeCompare(String first, String second) {
        if (first == null && second == null) return 0;
        if (first == null) return 1;
        if (second == null) return -1;
        return first.compareToIgnoreCase(second);
    }

    private String serializeModels(List<ModelEntry> models, boolean sortForDeterminism) {
        try {
            List<ModelEntry> workingList = deepCopyModels(models);
            if (sortForDeterminism) {
                sortModelsAlphabetically(workingList);
            }
            org.json.JSONArray jsonArray = new org.json.JSONArray();

            for (ModelEntry model : workingList) {
                if (model == null) continue;
                org.json.JSONObject modelObj = new org.json.JSONObject();
                modelObj.put("name", model.name);
                modelObj.put("repoId", model.repoId);

                if (model.files != null) {
                    org.json.JSONArray filesArray = new org.json.JSONArray();
                    for (FileEntry file : model.files) {
                        if (file == null) continue;
                        org.json.JSONObject fileObj = new org.json.JSONObject();
                        fileObj.put("displayName", file.displayName);
                        fileObj.put("downloadUrl", file.downloadUrl);
                        fileObj.put("tags", file.tags);
                        fileObj.put("context", file.context);
                        fileObj.put("description", file.description);
                        fileObj.put("size", file.size);
                        filesArray.put(fileObj);
                    }
                    modelObj.put("files", filesArray);
                }
                jsonArray.put(modelObj);
            }
            return jsonArray.toString();
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error serializing models", e);
            return null;
        }
    }

    private void applyOfflineNamingFromCache(List<ModelEntry> downloadedModels, List<ModelEntry> cachedReference) {
        if (downloadedModels == null || downloadedModels.isEmpty()) {
            return;
        }
        List<ModelEntry> reference = cachedReference;
        if (reference == null || reference.isEmpty()) {
            reference = loadProcessedModelsFromCache();
        }
        if (reference == null || reference.isEmpty()) {
            sortModelsAlphabetically(downloadedModels);
            return;
        }

        Map<String, String> repoNameMap = new HashMap<>();
        for (ModelEntry cached : reference) {
            if (cached == null || cached.repoId == null || cached.name == null) continue;
            repoNameMap.put(cached.repoId, cached.name);
        }

        for (ModelEntry model : downloadedModels) {
            if (model == null || model.repoId == null) continue;
            if (repoNameMap.containsKey(model.repoId)) {
                model.name = repoNameMap.get(model.repoId);
            }
        }

        sortModelsAlphabetically(downloadedModels);
    }

    private void showModelsOnUi(List<ModelEntry> models, boolean hideLoadingIndicator) {
        if (models == null) {
            return;
        }
        List<ModelEntry> uiModels = deepCopyModels(models);
        runOnUiThread(() -> {
            allModels.clear();
            allModels.addAll(uiModels);
            String q = searchEditText != null && searchEditText.getEditText() != null &&
                    searchEditText.getEditText().getText() != null ?
                    searchEditText.getEditText().getText().toString() : "";
            filterModels(q);
            if (hideLoadingIndicator && loadingModelsProgression != null) {
                loadingModelsProgression.setVisibility(View.GONE);
            }
        });

        // Fetch missing file sizes in background
        fetchMissingFileSizes(allModels);
    }

    private void saveProcessedModelsToCache(List<ModelEntry> models) {
        try {
            File cacheFile = getCacheFile(PROCESSED_MODELS_CACHE);
            String serialized = serializeModels(models, false);
            if (serialized == null) {
                return;
            }
            writeFile(cacheFile, serialized);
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
                        file.size = fileObj.optLong("size", 0);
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

            // GGUF support disabled
            // Look for .gguf files in the directory (GGUF models)
            // File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
            File[] ggufFiles = null;

            if ((taskFiles == null || taskFiles.length == 0) && (ggufFiles == null || ggufFiles.length == 0)) {
                android.util.Log.d("NewDownloadActivity", "No .task files found in " + dirName);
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
                    file.size = taskFile.length(); // Get actual file size from disk

                    // Generate tags and metadata based on filename
                    org.json.JSONObject tagData = generateModelTag(taskFile.getName());
                    file.tags = tagData.optString("tag", "unknown");
                    file.context = tagData.optInt("context", 0);
                    file.description = tagData.optString("description", "Downloaded LiteRT model");

                    model.files.add(file);
                }
            }

            // Process .gguf files (GGUF models) - DISABLED
            // if (ggufFiles != null) {
            //     for (File ggufFile : ggufFiles) {
            //         FileEntry file = new FileEntry();
            //         file.displayName = ggufFile.getName();
            //         // Create a local file URL for downloaded files
            //         file.downloadUrl = "file://" + ggufFile.getAbsolutePath();
            //
            //         // Generate tags and metadata based on filename
            //         org.json.JSONObject tagData = generateGGUFModelTag(ggufFile.getName());
            //         file.tags = tagData.optString("tag", "gguf");
            //         file.context = tagData.optInt("context", 0);
            //         file.description = tagData.optString("description", "Downloaded GGUF model");
            //
            //         model.files.add(file);
            //     }
            // }

            android.util.Log.d("NewDownloadActivity", "Created model entry for " + modelName + " with " + model.files.size() + " files");
            return model;

        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error creating model entry for " + modelDir.getName(), e);
            return null;
        }
    }

    private void loadRemoteModels() {
        boolean hasNetwork = isNetworkAvailable();
        isOfflineMode = !hasNetwork;

        List<ModelEntry> cachedModels = loadProcessedModelsFromCache();
        String canonicalCached = cachedModels.isEmpty() ? null : serializeModels(cachedModels, true);
        boolean displayedLocalData = false;

        // If offline, only show downloaded models
        if (!hasNetwork) {
            List<ModelEntry> downloadedModels = loadDownloadedModelsOnly();
            applyOfflineNamingFromCache(downloadedModels, cachedModels.isEmpty() ? null : cachedModels);
            if (!downloadedModels.isEmpty()) {
                displayedLocalData = true;
                showModelsOnUi(downloadedModels, true);
            } else {
                runOnUiThread(() -> {
                    if (loadingModelsProgression != null) {
                        loadingModelsProgression.setVisibility(View.GONE);
                    }
                    Toast.makeText(NewDownloadActivity.this, "No connection and no downloaded models available.", Toast.LENGTH_LONG).show();
                });
            }
            return;
        }

        // Online - show cached models first if available
        if (!cachedModels.isEmpty()) {
            displayedLocalData = true;
            showModelsOnUi(cachedModels, true);
        } else {
            List<ModelEntry> downloadedModels = loadDownloadedModelsOnly();
            applyOfflineNamingFromCache(downloadedModels, cachedModels.isEmpty() ? null : cachedModels);
            if (!downloadedModels.isEmpty()) {
                displayedLocalData = true;
                showModelsOnUi(downloadedModels, true);
            }
        }

        try {
            List<ModelEntry> fetched = fetchLatestModelsFromNetwork();
            if (fetched.isEmpty()) {
                boolean finalDisplayedLocalData = displayedLocalData;
                runOnUiThread(() -> {
                    if (!finalDisplayedLocalData) {
                        Toast.makeText(NewDownloadActivity.this, "Unable to reach model catalog. Showing local content.", Toast.LENGTH_LONG).show();
                    }
                    if (loadingModelsProgression != null) {
                        loadingModelsProgression.setVisibility(View.GONE);
                    }
                });
                return;
            }

            String canonicalFresh = serializeModels(fetched, true);
            boolean hasChanges = canonicalCached == null || canonicalFresh == null || !canonicalFresh.equals(canonicalCached);

            if (!hasChanges) {
                android.util.Log.d("NewDownloadActivity", "Remote catalog matches cached data, skipping update");
                if (!displayedLocalData) {
                    showModelsOnUi(fetched, true);
                } else {
                    // Even if catalog hasn't changed, still try to fetch missing sizes
                    fetchMissingFileSizes(allModels.isEmpty() ? fetched : allModels);
                    if (loadingModelsProgression != null) {
                        runOnUiThread(() -> loadingModelsProgression.setVisibility(View.GONE));
                    }
                }
                return;
            }

            saveProcessedModelsToCache(fetched);
            showModelsOnUi(fetched, true);
            runOnUiThread(() -> Toast.makeText(NewDownloadActivity.this, "Model catalog updated", Toast.LENGTH_SHORT).show());
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error refreshing models", e);
            if (!displayedLocalData) {
                List<ModelEntry> fallback = loadDownloadedModelsOnly();
                applyOfflineNamingFromCache(fallback, cachedModels.isEmpty() ? null : cachedModels);
                if (!fallback.isEmpty()) {
                    showModelsOnUi(fallback, true);
                } else {
                    runOnUiThread(() -> {
                        if (loadingModelsProgression != null) {
                            loadingModelsProgression.setVisibility(View.GONE);
                        }
                        Toast.makeText(NewDownloadActivity.this, "Failed to load models. Please try again later.", Toast.LENGTH_LONG).show();
                    });
                }
            } else {
                runOnUiThread(() -> {
                    if (loadingModelsProgression != null) {
                        loadingModelsProgression.setVisibility(View.GONE);
                    }
                });
            }
        }
    }

    private List<ModelEntry> fetchLatestModelsFromNetwork() {
        List<ModelEntry> fetched = new ArrayList<>();
        File cacheFile = getCacheFile("litert_models.json");
        String cachedResponse = cacheFile.exists() ? readFile(cacheFile) : null;
        String jsonResponse = null;

        if (isNetworkAvailable()) {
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
                    android.util.Log.d("NewDownloadActivity", "Fetched LiteRT catalog from network");
                } else {
                    android.util.Log.w("NewDownloadActivity", "LiteRT API returned code: " + code);
                }
            } catch (Exception networkError) {
                android.util.Log.e("NewDownloadActivity", "LiteRT network fetch failed", networkError);
            }
        }

        if (jsonResponse == null || jsonResponse.isEmpty()) {
            jsonResponse = cachedResponse;
        }

        if (jsonResponse != null && !jsonResponse.isEmpty()) {
            try {
                org.json.JSONArray arr = new org.json.JSONArray(jsonResponse);
                for (int i = 0; i < arr.length(); i++) {
                    org.json.JSONObject o = arr.optJSONObject(i);
                    if (o == null) continue;
                    String id = o.optString("modelId", o.optString("id", null));
                    if (id == null || !id.startsWith("litert-community/")) continue;
                    ModelEntry entry = new ModelEntry();
                    entry.name = id.substring(id.indexOf('/') + 1);
                    entry.repoId = id;
                    entry.files = fetchModelFiles(id, true);
                    fetched.add(entry);
                }
            } catch (Exception parseError) {
                android.util.Log.e("NewDownloadActivity", "Error parsing LiteRT catalog", parseError);
            }
        }

        // GGUF model fetching disabled
        // List<ModelEntry> ggufModels = fetchGGUFModels(true);
        // if (ggufModels != null && !ggufModels.isEmpty()) {
        //     fetched.addAll(ggufModels);
        // }

        return fetched;
    }

    private List<FileEntry> fetchModelFiles(String repoId) {
        return fetchModelFiles(repoId, false);
    }

    private List<FileEntry> fetchModelFiles(String repoId, boolean forceNetworkRefresh) {
        try {
            File cacheFile = getCacheFile(repoId.replace("/", "_") + ".json");
            String jsonResponse = null;

            if (forceNetworkRefresh) {
                jsonResponse = fetchRepoMetadata(repoId, cacheFile);
            }

            if ((jsonResponse == null || jsonResponse.isEmpty()) && cacheFile.exists()) {
                jsonResponse = readFile(cacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cached files for repo: " + repoId);
            }

            if ((jsonResponse == null || jsonResponse.isEmpty()) && !forceNetworkRefresh) {
                jsonResponse = fetchRepoMetadata(repoId, cacheFile);
            }

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                android.util.Log.w("NewDownloadActivity", "No data available for repo: " + repoId);
                return new ArrayList<>();
            }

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
                        fe.size = s.optLong("size", 0); // Extract file size in bytes
                        org.json.JSONObject tagData = generateModelTag(filename);
                        fe.tags = tagData.optString("tag", "unknown");
                        fe.context = tagData.optInt("context", 0);
                        fe.description = tagData.optString("description", "No description");
                        files.add(fe);
                    }
                }
            }
            return files;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error fetching model files for " + repoId, e);
            return new ArrayList<>();
        }
    }

    private String fetchRepoMetadata(String repoId, File cacheFile) {
        if (!isNetworkAvailable()) {
            return null;
        }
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

                String jsonResponse = sb.toString();
                writeFile(cacheFile, jsonResponse);
                android.util.Log.d("NewDownloadActivity", "Successfully fetched and cached files for: " + repoId);
                return jsonResponse;
            } else {
                android.util.Log.w("NewDownloadActivity", "API returned code " + code + " for repo: " + repoId);
            }
        } catch (Exception networkError) {
            android.util.Log.e("NewDownloadActivity", "Network error fetching files for " + repoId, networkError);
        }
        return null;
    }

    private List<ModelEntry> fetchGGUFModels() {
        return fetchGGUFModels(false);
    }

    private List<ModelEntry> fetchGGUFModels(boolean forceNetworkRefresh) {
        List<ModelEntry> ggufModels = new ArrayList<>();
        try {
            File ggufCacheFile = getCacheFile("gguf_models.json");
            String jsonResponse = null;

            if (forceNetworkRefresh) {
                jsonResponse = fetchGgufCatalog(ggufCacheFile);
            }

            if ((jsonResponse == null || jsonResponse.isEmpty()) && ggufCacheFile.exists()) {
                jsonResponse = readFile(ggufCacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cached GGUF models");
            }

            if ((jsonResponse == null || jsonResponse.isEmpty()) && !forceNetworkRefresh) {
                jsonResponse = fetchGgufCatalog(ggufCacheFile);
            }

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                android.util.Log.w("NewDownloadActivity", "No GGUF data available");
                return ggufModels;
            }

            org.json.JSONArray arr = new org.json.JSONArray(jsonResponse);
            for (int i = 0; i < arr.length(); i++) {
                org.json.JSONObject o = arr.optJSONObject(i);
                if (o == null) continue;

                String id = o.optString("modelId", o.optString("id", null));
                if (id == null) continue;

                if (id.contains("dataset") || id.contains("space") || !hasGGUFFiles(id)) continue;

                ModelEntry entry = new ModelEntry();
                entry.name = id.contains("/") ? id.substring(id.lastIndexOf('/') + 1) : id;
                entry.repoId = id;
                entry.files = fetchGGUFFiles(id, forceNetworkRefresh);

                if (entry.files != null && !entry.files.isEmpty()) {
                    ggufModels.add(entry);
                }
            }
            android.util.Log.d("NewDownloadActivity", "Loaded " + ggufModels.size() + " GGUF models");
            return ggufModels;
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error fetching GGUF models", e);
            return ggufModels;
        }
    }

    private String fetchGgufCatalog(File cacheFile) {
        if (!isNetworkAvailable()) {
            return null;
        }
        try {
            android.util.Log.d("NewDownloadActivity", "Fetching GGUF models from API");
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

                String jsonResponse = sb.toString();
                writeFile(cacheFile, jsonResponse);
                android.util.Log.d("NewDownloadActivity", "Successfully fetched and cached GGUF models");
                return jsonResponse;
            } else {
                android.util.Log.w("NewDownloadActivity", "GGUF API returned code: " + code);
            }
        } catch (Exception networkError) {
            android.util.Log.e("NewDownloadActivity", "Network error fetching GGUF models", networkError);
        }
        return null;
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
        return fetchGGUFFiles(repoId, false);
    }

    private List<FileEntry> fetchGGUFFiles(String repoId, boolean forceNetworkRefresh) {
        try {
            File cacheFile = getCacheFile("gguf_" + repoId.replace("/", "_") + ".json");
            String jsonResponse = null;

            if (forceNetworkRefresh) {
                jsonResponse = fetchRepoMetadata(repoId, cacheFile);
            }

            if ((jsonResponse == null || jsonResponse.isEmpty()) && cacheFile.exists()) {
                jsonResponse = readFile(cacheFile);
                android.util.Log.d("NewDownloadActivity", "Using cached GGUF files for repo: " + repoId);
            }

            if ((jsonResponse == null || jsonResponse.isEmpty()) && !forceNetworkRefresh) {
                jsonResponse = fetchRepoMetadata(repoId, cacheFile);
            }

            if (jsonResponse == null || jsonResponse.isEmpty()) {
                android.util.Log.w("NewDownloadActivity", "No GGUF data available for repo: " + repoId);
                return new ArrayList<>();
            }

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
                        fe.size = s.optLong("size", 0); // Extract file size in bytes
                        org.json.JSONObject tagData = generateGGUFModelTag(filename);
                        fe.tags = tagData.optString("tag", "gguf");
                        fe.context = tagData.optInt("context", 0);
                        fe.description = tagData.optString("description", "GGUF model file");
                        files.add(fe);
                    }
                }
            }
            return files;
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
                        String pretty = ModelNameUtils.prettyModelName(base);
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
            holder.modelName.setText(ModelNameUtils.prettyModelName(model.name));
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
            holder.title.setText(ModelNameUtils.prettyModelName(f.displayName));
            holder.modelDesc.setText(f.description);
            //convert int to string
            String conxtNo = f.context > 0 ? String.valueOf(f.context) : "N/A";
            holder.contextNumber.setText(conxtNo);
            holder.tagName.setText(f.tags != null ? f.tags : "unknown");

            // Display file size in human-readable format
            String sizeText = formatFileSize(f.size);
            holder.sizeNumber.setText(sizeText);

            // Note: Size fetching is handled automatically by fetchMissingFileSizes()
            // which runs when models are loaded/refreshed. No need to fetch per-item.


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
                    // Show loading indicator while navigating model
                    showModelLoading(holder);

                    // Navigate to NewUIActivity without download parameters to skip download flow
                    Intent uiIntent = new Intent(holder.itemView.getContext(), NewUIActivity.class);
                    // Handle both remote URLs and local file paths
                    String modelPath = f.downloadUrl.startsWith("file://") ?
                            f.downloadUrl.substring(7) : f.downloadUrl; // Remove "file://" prefix for local files
                    uiIntent.putExtra("loaded_model_path", modelPath);
                    uiIntent.putExtra("loaded_model_name", ModelNameUtils.prettyModelName(f.displayName));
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
                    // Show loading indicator while navigating model
                    showModelLoading(holder);

                    // Navigate to NewUIActivity without download parameters to skip download flow
                    Intent uiIntent = new Intent(holder.itemView.getContext(), NewUIActivity.class);
                    // Handle both remote URLs and local file paths
                    String modelPath = f.downloadUrl.startsWith("file://") ?
                            f.downloadUrl.substring(7) : f.downloadUrl; // Remove "file://" prefix for local files
                    uiIntent.putExtra("loaded_model_path", modelPath);
                    uiIntent.putExtra("loaded_model_name", ModelNameUtils.prettyModelName(f.displayName));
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
            TextView sizeNumber;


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
                this.sizeNumber = itemView.findViewById(R.id.sizeNumber);
            }
        }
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
            uiIntent.putExtra("loaded_model_name", ModelNameUtils.prettyModelName(file.displayName));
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
        String modelName = ModelNameUtils.prettyModelName(file.displayName != null ? file.displayName : "Model");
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
        long size; // File size in bytes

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
            isOfflineMode = true;
            switchToDownloadedModelsOnly();
        } else {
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

    /**
     * Format file size in bytes to human-readable format (GB, MB, KB, B)
     */
    private String formatFileSize(long sizeInBytes) {
        if (sizeInBytes <= 0) {
            return "N/A";
        }

        final long KB = 1024;
        final long MB = KB * 1024;
        final long GB = MB * 1024;

        if (sizeInBytes >= GB) {
            return String.format(java.util.Locale.US, "%.2f GB", sizeInBytes / (double) GB);
        } else if (sizeInBytes >= MB) {
            return String.format(java.util.Locale.US, "%.2f MB", sizeInBytes / (double) MB);
        } else if (sizeInBytes >= KB) {
            return String.format(java.util.Locale.US, "%.2f KB", sizeInBytes / (double) KB);
        } else {
            return sizeInBytes + " B";
        }
    }

    /**
     * Fetch file size from URL using HTTP HEAD request
     * @param url The URL to fetch size from
     * @return File size in bytes, or -1 if failed
     */
    private long fetchFileSizeFromUrl(String url) {
        if (url == null || url.isEmpty() || url.startsWith("file://")) {
            return -1;
        }

        HttpURLConnection connection = null;
        try {
            URL fileUrl = new URL(url);
            connection = (HttpURLConnection) fileUrl.openConnection();
            connection.setRequestMethod("HEAD");
            connection.setConnectTimeout(10000);
            connection.setReadTimeout(10000);

            int responseCode = connection.getResponseCode();
            if (responseCode == HttpURLConnection.HTTP_OK) {
                String contentLength = connection.getHeaderField("Content-Length");
                if (contentLength != null && !contentLength.isEmpty()) {
                    try {
                        long size = Long.parseLong(contentLength);
                        android.util.Log.d("NewDownloadActivity", "Fetched size for " + url + ": " + size + " bytes");
                        return size;
                    } catch (NumberFormatException e) {
                        android.util.Log.e("NewDownloadActivity", "Invalid Content-Length: " + contentLength, e);
                    }
                }
            } else {
                android.util.Log.w("NewDownloadActivity", "Failed to fetch size, response code: " + responseCode);
            }
        } catch (Exception e) {
            android.util.Log.e("NewDownloadActivity", "Error fetching file size from URL: " + url, e);
        } finally {
            if (connection != null) {
                connection.disconnect();
            }
        }
        return -1;
    }

    /**
     * Fetch file sizes for entries with missing sizes (size <= 0) in background
     * This runs automatically when models are loaded/updated
     */
    private void fetchMissingFileSizes(List<ModelEntry> models) {
        if (models == null || models.isEmpty()) {
            return;
        }

        new Thread(() -> {
            int totalFiles = 0;
            int missingCount = 0;
            int fetchedCount = 0;
            int failedCount = 0;

            // First, count how many files have missing sizes
            for (ModelEntry model : models) {
                if (model == null || model.files == null) continue;
                for (FileEntry file : model.files) {
                    if (file == null) continue;
                    totalFiles++;
                    if (file.size <= 0 && file.downloadUrl != null && !file.downloadUrl.startsWith("file://")) {
                        missingCount++;
                    }
                }
            }

            if (missingCount > 0) {
                android.util.Log.d("NewDownloadActivity", "Found " + missingCount + " files with N/A sizes out of " + totalFiles + " total files. Starting size fetch...");
            } else {
                android.util.Log.d("NewDownloadActivity", "All " + totalFiles + " files have sizes. No fetching needed.");
                return;
            }

            boolean anyUpdates = false;

            for (ModelEntry model : models) {
                if (model == null || model.files == null) continue;

                for (FileEntry file : model.files) {
                    if (file == null || file.size > 0) continue;
                    if (file.downloadUrl == null || file.downloadUrl.startsWith("file://")) continue;

                    // Skip if already being fetched
                    if (fetchingSizeUrls.contains(file.downloadUrl)) {
                        continue;
                    }

                    fetchingSizeUrls.add(file.downloadUrl);

                    // Fetch size from URL
                    android.util.Log.d("NewDownloadActivity", "Fetching size for: " + file.displayName);
                    long size = fetchFileSizeFromUrl(file.downloadUrl);

                    if (size > 0) {
                        file.size = size;
                        anyUpdates = true;
                        fetchedCount++;
                        android.util.Log.d("NewDownloadActivity", "✓ Successfully fetched size for " + file.displayName + ": " + formatFileSize(size));
                    } else {
                        failedCount++;
                        android.util.Log.w("NewDownloadActivity", "✗ Failed to fetch size for " + file.displayName);
                    }

                    fetchingSizeUrls.remove(file.downloadUrl);

                    // Small delay to avoid overwhelming the server
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                        break;
                    }
                }
            }

            // Log summary
            android.util.Log.d("NewDownloadActivity", "Size fetch complete: " + fetchedCount + " fetched, " + failedCount + " failed out of " + missingCount + " missing");

            // If any sizes were updated, save to cache and refresh UI
            if (anyUpdates) {
                saveProcessedModelsToCache(models);
                runOnUiThread(() -> {
                    modelsAdapter.notifyDataSetChanged();
                    android.util.Log.d("NewDownloadActivity", "Updated UI with fetched file sizes");
                });
            }
        }).start();
    }

}

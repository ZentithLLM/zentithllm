package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.HFModelAdapter;
import in.nishantapps.zentithllmai.fragments.FileSelectionBottomSheet;
import in.nishantapps.zentithllmai.models.HFModel;
import in.nishantapps.zentithllmai.models.HFFileInfo;
import in.nishantapps.zentithllmai.models.FirestoreGGUFModel;
import in.nishantapps.zentithllmai.models.ModelSpec;
import in.nishantapps.zentithllmai.utils.HuggingFaceApiClient;
import in.nishantapps.zentithllmai.utils.HuggingFaceDownloader;
import in.nishantapps.zentithllmai.utils.DownloadRegistry;
import in.nishantapps.zentithllmai.models.DownloadItem;
import in.nishantapps.zentithllmai.storage.ModelListCache;

public class ModelBrowserActivity extends AppCompatActivity implements HFModelAdapter.OnModelSelectListener {

    private static final String PREFS_NAME = "GGUFModelsCache";
    private static final String KEY_MODELS = "cached_models";
    private static final String KEY_LAST_UPDATE = "last_update_time";
    private static final long CACHE_VALIDITY_MS = 24 * 60 * 60 * 1000; // 24 hours
    private static final int INITIAL_LOAD_LIMIT = 200; // Load 200 at a time
    private static final int LOAD_MORE_THRESHOLD = 20; // Load more when 20 items from bottom

    private TextInputEditText searchInput;
    private RecyclerView modelsRecycler;
    private ProgressBar loadingProgress;
    private TextView emptyState;
    private TextView storageInfo;
    private ChipGroup filterChips;
    
    private HFModelAdapter adapter;
    private HuggingFaceApiClient apiClient;
    private HuggingFaceDownloader downloader;
    private DownloadRegistry downloadRegistry;
    private FirebaseFirestore firestore;
    private List<FirestoreGGUFModel> firestoreModels;
    private Map<String, Long> downloadIdsByRepo;
    private Map<String, List<HFFileInfo>> fileInfoCache; // Cache file info from HuggingFace API
    private SharedPreferences cache;
    private ModelListCache modelListCache;
    private Gson gson;
    private boolean inlineDownloadMode = true;
    
    // Pagination state
    private com.google.firebase.firestore.DocumentSnapshot lastDocument;
    private boolean isLoadingMore = false;
    private boolean hasMoreData = true;
    
    // Filter state
    private String currentFilter = "all";

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_model_browser);

        inlineDownloadMode = getIntent().getBooleanExtra("inlineDownload", true);
        initializeViews();
        setupRecyclerView();
        setupSearchListener();
        
        apiClient = new HuggingFaceApiClient();
        downloader = new HuggingFaceDownloader(this);
        downloadRegistry = downloader.getRegistry();
        firestore = FirebaseFirestore.getInstance();
        firestoreModels = new ArrayList<>();
        downloadIdsByRepo = new HashMap<>();
        fileInfoCache = new HashMap<>();
        cache = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        modelListCache = new ModelListCache(this);
        gson = new Gson();
        
        // Try loading from cache first, otherwise fetch from Firestore
        loadModels();
    }

    private void initializeViews() {
        searchInput = findViewById(R.id.search_input);
        modelsRecycler = findViewById(R.id.models_recycler);
        loadingProgress = findViewById(R.id.loading_progress);
        emptyState = findViewById(R.id.empty_state);
        storageInfo = findViewById(R.id.storage_info);
        filterChips = findViewById(R.id.filter_chips);
        
        updateStorageInfo();
        setupFilterChips();
    }
    
    private void updateStorageInfo() {
        try {
            StatFs stat = new StatFs(Environment.getDataDirectory().getPath());
            long bytesAvailable = stat.getBlockSizeLong() * stat.getAvailableBlocksLong();
            double gigabytesAvailable = bytesAvailable / (1024.0 * 1024.0 * 1024.0);
            storageInfo.setText(String.format("%.1f GB FREE ON DEVICE", gigabytesAvailable));
        } catch (Exception e) {
            storageInfo.setText("Storage info unavailable");
        }
    }
    
    private void setupFilterChips() {
        filterChips.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                return;
            }
            
            int checkedId = checkedIds.get(0);
            Chip selectedChip = findViewById(checkedId);
            
            if (selectedChip != null) {
                String filterText = selectedChip.getText().toString().toLowerCase();
                
                if (filterText.contains("all")) {
                    currentFilter = "all";
                    adapter.filterBySize(null);
                } else if (filterText.contains("recommended")) {
                    currentFilter = "recommended";
                    adapter.filterByRecommended();
                } else if (filterText.contains("small")) {
                    currentFilter = "small";
                    adapter.filterBySize("small"); // <4GB
                } else if (filterText.contains("medium")) {
                    currentFilter = "medium";
                    adapter.filterBySize("medium"); // 4-8GB
                } else if (filterText.contains("large")) {
                    currentFilter = "large";
                    adapter.filterBySize("large"); // >8GB
                }
            }
        });
        
        // Set default selection
        Chip allChip = findViewById(R.id.chip_all);
        if (allChip != null) {
            allChip.setChecked(true);
        }
    }

    private void setupRecyclerView() {
        adapter = new HFModelAdapter(this);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        modelsRecycler.setLayoutManager(layoutManager);
        modelsRecycler.setAdapter(adapter);
        
        // Setup infinite scroll
        modelsRecycler.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                
                // Only load more if not searching and scrolling down
                if (dy > 0 && searchInput.getText().toString().trim().isEmpty()) {
                    int visibleItemCount = layoutManager.getChildCount();
                    int totalItemCount = layoutManager.getItemCount();
                    int firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition();
                    
                    if (!isLoadingMore && hasMoreData) {
                        if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount - LOAD_MORE_THRESHOLD) {
                            loadMoreModels();
                        }
                    }
                }
            }
        });
    }

    private void setupSearchListener() {
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEARCH ||
                actionId == android.view.inputmethod.EditorInfo.IME_ACTION_DONE ||
                (event != null && event.getAction() == android.view.KeyEvent.ACTION_DOWN &&
                 event.getKeyCode() == android.view.KeyEvent.KEYCODE_ENTER)) {
                
                String query = searchInput.getText().toString().trim();
                if (!query.isEmpty()) {
                    searchFirestore(query);
                } else {
                    // Clear search - reload initial models
                    loadModelsFromFirestore();
                }
                return true;
            }
            return false;
        });
    }

    private void loadModels() {
        loadingProgress.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);

        // Check if we have valid cached data
        long lastUpdate = cache.getLong(KEY_LAST_UPDATE, 0);
        long currentTime = System.currentTimeMillis();
        
        Log.d("ModelBrowser", "Cache check: lastUpdate=" + lastUpdate + ", currentTime=" + currentTime + ", diff=" + (currentTime - lastUpdate));
        
        if (currentTime - lastUpdate < CACHE_VALIDITY_MS && lastUpdate > 0) {
            // Load from cache
            String cachedJson = cache.getString(KEY_MODELS, null);
            Log.d("ModelBrowser", "Cache found: " + (cachedJson != null ? "yes" : "no"));
            
            if (cachedJson != null) {
                try {
                    Type listType = new TypeToken<List<FirestoreGGUFModel>>(){}.getType();
                    firestoreModels = gson.fromJson(cachedJson, listType);
                    
                    if (firestoreModels != null && !firestoreModels.isEmpty()) {
                        Log.d("ModelBrowser", "Loaded " + firestoreModels.size() + " models from cache");
                        enrichModelsWithFileInfo(firestoreModels, () -> {
                            displayModels(firestoreModels);
                            loadingProgress.setVisibility(View.GONE);
                        });
                        return;
                    }
                } catch (Exception e) {
                    Log.e("ModelBrowser", "Cache error: ", e);
                    // If cache is corrupted, fetch from Firestore
                }
            }
        }
        
        // Cache is invalid or doesn't exist, fetch from Firestore
        Log.d("ModelBrowser", "Fetching from Firestore...");
        loadModelsFromFirestore();
    }

    private void searchFirestore(String searchQuery) {
        loadingProgress.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        
        // Search in Firestore using repo_id field
        firestore.collection("gguf_models")
                .orderBy("repo_id")
                .startAt(searchQuery)
                .endAt(searchQuery + "\uf8ff")
                .limit(50)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    firestoreModels.clear();
                    hasMoreData = false; // Disable pagination for search results
                    
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            FirestoreGGUFModel firestoreModel = document.toObject(FirestoreGGUFModel.class);
                            firestoreModels.add(firestoreModel);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                    
                    // Enrich models with file info from HuggingFace API
                    enrichModelsWithFileInfo(firestoreModels, () -> {
                        displayModels(firestoreModels);
                        loadingProgress.setVisibility(View.GONE);
                        
                        if (firestoreModels.isEmpty()) {
                            emptyState.setText("No models found for: " + searchQuery);
                            emptyState.setVisibility(View.VISIBLE);
                        }
                    });
                })
                .addOnFailureListener(e -> {
                    emptyState.setText("Search failed: " + e.getMessage());
                    emptyState.setVisibility(View.VISIBLE);
                    loadingProgress.setVisibility(View.GONE);
                    Toast.makeText(this, "Search failed", Toast.LENGTH_SHORT).show();
                });
    }
    
    private void loadModelsFromFirestore() {
        loadingProgress.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);
        
        firestore.collection("gguf_models")
                .orderBy("likes", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .limit(INITIAL_LOAD_LIMIT)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    firestoreModels.clear();
                    
                    // Store last document for pagination
                    if (!queryDocumentSnapshots.isEmpty()) {
                        lastDocument = queryDocumentSnapshots.getDocuments()
                                .get(queryDocumentSnapshots.size() - 1);
                        hasMoreData = queryDocumentSnapshots.size() >= INITIAL_LOAD_LIMIT;
                    } else {
                        hasMoreData = false;
                    }
                    
                    for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                        try {
                            FirestoreGGUFModel firestoreModel = document.toObject(FirestoreGGUFModel.class);
                            firestoreModels.add(firestoreModel);
                        } catch (Exception e) {
                            // Skip models that fail to parse
                            e.printStackTrace();
                        }
                    }
                    
                    // Enrich models with file info from HuggingFace API in background
                    enrichModelsWithFileInfo(firestoreModels, () -> {
                        // Save to cache after enrichment
                        saveToCache(firestoreModels);
                        
                        // Display models
                        displayModels(firestoreModels);
                        
                        loadingProgress.setVisibility(View.GONE);
                    });
                    
                    // Show info about pagination
                    Toast.makeText(this, 
                        "Loaded " + firestoreModels.size() + " models. Scroll down to load more.", 
                        Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(e -> {
                    emptyState.setText("Error loading models from Firestore: " + e.getMessage());
                    emptyState.setVisibility(View.VISIBLE);
                    loadingProgress.setVisibility(View.GONE);
                    Toast.makeText(this, "Failed to load models", Toast.LENGTH_SHORT).show();
                });
    }
    
    private void loadMoreModels() {
        if (isLoadingMore || !hasMoreData || lastDocument == null) {
            return;
        }
        
        isLoadingMore = true;
        
        firestore.collection("gguf_models")
                .orderBy("likes", com.google.firebase.firestore.Query.Direction.DESCENDING)
                .startAfter(lastDocument)
                .limit(INITIAL_LOAD_LIMIT)
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    if (!queryDocumentSnapshots.isEmpty()) {
                        lastDocument = queryDocumentSnapshots.getDocuments()
                                .get(queryDocumentSnapshots.size() - 1);
                        hasMoreData = queryDocumentSnapshots.size() >= INITIAL_LOAD_LIMIT;
                        
                        List<FirestoreGGUFModel> newModels = new ArrayList<>();
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                FirestoreGGUFModel firestoreModel = document.toObject(FirestoreGGUFModel.class);
                                firestoreModels.add(firestoreModel);
                                newModels.add(firestoreModel);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                        
                        // Enrich new models with file info from HuggingFace API
                        enrichModelsWithFileInfo(newModels, () -> {
                            // Save updated cache after enrichment
                            saveToCache(firestoreModels);
                            
                            // Update display with new models
                            displayModels(firestoreModels);
                            
                            Toast.makeText(this, 
                                "Loaded " + queryDocumentSnapshots.size() + " more models (Total: " + firestoreModels.size() + ")", 
                                Toast.LENGTH_SHORT).show();
                        });
                    } else {
                        hasMoreData = false;
                        Toast.makeText(this, "All models loaded!", Toast.LENGTH_SHORT).show();
                    }
                    
                    isLoadingMore = false;
                })
                .addOnFailureListener(e -> {
                    isLoadingMore = false;
                    Toast.makeText(this, "Failed to load more models", Toast.LENGTH_SHORT).show();
                });
    }

    /**
     * Save models to local cache
     */
    private void saveToCache(List<FirestoreGGUFModel> models) {
        try {
            // Save to SharedPreferences
            String json = gson.toJson(models);
            cache.edit()
                    .putString(KEY_MODELS, json)
                    .putLong(KEY_LAST_UPDATE, System.currentTimeMillis())
                    .apply();
            Log.d("ModelBrowser", "Cache saved to SharedPreferences: " + models.size() + " models, json size: " + json.length() + " bytes");
            
            // Also save to model_list.json file
            List<ModelSpec> specs = new ArrayList<>();
            for (FirestoreGGUFModel model : models) {
                ModelSpec spec = new ModelSpec();
                spec.modelId = model.repo_id;
                spec.displayName = model.repo_id; // Use repo_id as display name
                // Use first file name if available, otherwise use repo_id
                if (model.files != null && !model.files.isEmpty()) {
                    spec.fileName = model.files.get(0).name;
                } else {
                    spec.fileName = model.repo_id;
                }
                spec.fileSizeBytes = (long)(model.total_size_gb * 1024 * 1024 * 1024);
                spec.source = "huggingface";
                specs.add(spec);
            }
            modelListCache.saveToCache(specs);
            Log.d("ModelBrowser", "Models also saved to model_list.json: " + specs.size() + " models");
        } catch (Exception e) {
            Log.e("ModelBrowser", "Cache save error: ", e);
        }
    }

    /**
     * Display models in the UI
     */
    private void displayModels(List<FirestoreGGUFModel> models) {
        List<HFModel> ggufModels = new ArrayList<>();
        
        for (FirestoreGGUFModel firestoreModel : models) {
            // Convert to HFModel format
            HFModel hfModel = firestoreModel.toHFModel();
            ggufModels.add(hfModel);
        }
        
        // Models are already sorted by likes from Firestore query

        if (ggufModels.isEmpty()) {
            emptyState.setText(R.string.label_no_models_found);
            emptyState.setVisibility(View.VISIBLE);
        } else {
            adapter.setModels(ggufModels);
            // Provide downloaded repos so adapter can sort + render tick
            java.util.Set<String> downloadedRepos = new java.util.HashSet<>();
            java.util.Map<String, DownloadRegistry.DownloadRecord> all = downloadRegistry.getAllRecords();
            for (java.util.Map.Entry<String, DownloadRegistry.DownloadRecord> e : all.entrySet()) {
                if (e.getValue() != null && e.getValue().repo != null) {
                    downloadedRepos.add(e.getValue().repo);
                }
            }
            adapter.setDownloadedRepos(downloadedRepos);
            updateEmptyState();
        }
    }

    @Override
    public void onModelSelected(HFModel model) {
        // Show files selection dialog for the selected model
        showFileSelection(model);
    }

    private void showFileSelection(HFModel model) {
        // Check if we have cached file info
        List<HFFileInfo> cachedFiles = fileInfoCache.get(model.id);
        
        if (cachedFiles != null && !cachedFiles.isEmpty()) {
            // Use cached file info
            if (cachedFiles.size() == 1) {
                returnSelectedModel(model, cachedFiles.get(0).filename);
            } else {
                FileSelectionBottomSheet bottomSheet = FileSelectionBottomSheet.newInstanceWithInfo(
                    cachedFiles,
                    model.id,
                    fileName -> returnSelectedModel(model, fileName)
                );
                bottomSheet.show(getSupportFragmentManager(), "file_selection");
            }
            return;
        }
        
        // Fallback: fetch from HuggingFace if not cached
        loadingProgress.setVisibility(View.VISIBLE);
        new Thread(() -> {
            try {
                List<HFFileInfo> fileInfos = apiClient.getModelFilesWithInfo(model.id);
                
                // Cache for future use
                if (!fileInfos.isEmpty()) {
                    fileInfoCache.put(model.id, fileInfos);
                }

                runOnUiThread(() -> {
                    loadingProgress.setVisibility(View.GONE);

                    if (fileInfos.isEmpty()) {
                        Toast.makeText(this, "No GGUF/task files with size info available", Toast.LENGTH_SHORT).show();
                    } else if (fileInfos.size() == 1) {
                        returnSelectedModel(model, fileInfos.get(0).filename);
                    } else {
                        FileSelectionBottomSheet bottomSheet = FileSelectionBottomSheet.newInstanceWithInfo(
                            fileInfos,
                            model.id,
                            fileName -> returnSelectedModel(model, fileName)
                        );
                        bottomSheet.show(getSupportFragmentManager(), "file_selection");
                    }
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    loadingProgress.setVisibility(View.GONE);
                    Toast.makeText(this, "Error loading files from Hugging Face: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
            }
        }).start();
    }

    private void returnSelectedModel(HFModel model, String fileName) {
        if (inlineDownloadMode) {
            startDownload(model, fileName);
        } else {
            Intent resultIntent = new Intent();
            resultIntent.putExtra("repo", model.id);
            resultIntent.putExtra("fileName", fileName);
            setResult(RESULT_OK, resultIntent);
            finish();
        }
    }

    /**
     * Enrich models with file information from HuggingFace API
     * If model_list.json exists, load from it instead of calling API
     */
    private void enrichModelsWithFileInfo(List<FirestoreGGUFModel> models, Runnable onComplete) {
        if (models.isEmpty()) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        
        new Thread(() -> {
            // Try to load from cached model_list.json first
            List<ModelSpec> cachedModelList = modelListCache.loadFromCache();
            
            if (cachedModelList != null && !cachedModelList.isEmpty()) {
                Log.d("ModelBrowser", "Found model_list.json with " + cachedModelList.size() + " models, loading from cache");
                
                // Create a map of cached models by ID for quick lookup
                Map<String, ModelSpec> cachedMap = new HashMap<>();
                for (ModelSpec spec : cachedModelList) {
                    if (spec.modelId != null) {
                        cachedMap.put(spec.modelId, spec);
                    }
                }
                
                // Update firestoreModels with cached sizes
                for (FirestoreGGUFModel model : models) {
                    ModelSpec cached = cachedMap.get(model.repo_id);
                    if (cached != null && cached.fileSizeBytes > 0) {
                        model.total_size_gb = cached.fileSizeBytes / (1024.0 * 1024.0 * 1024.0);
                        Log.d("ModelBrowser", "Updated " + model.repo_id + " with cached size: " + model.total_size_gb + " GB");
                    }
                }
                
                // Display models with cached data
                runOnUiThread(() -> {
                    Log.d("ModelBrowser", "Loaded models from cached model_list.json");
                    
                    // Re-convert to HFModel with updated sizes for accurate filtering
                    List<HFModel> ggufModels = new ArrayList<>();
                    for (FirestoreGGUFModel firestoreModel : models) {
                        HFModel hfModel = firestoreModel.toHFModel();
                        ggufModels.add(hfModel);
                    }
                    
                    // Set the updated models in adapter
                    adapter.setModels(ggufModels);
                    
                    // Provide downloaded repos
                    java.util.Set<String> downloadedRepos = new java.util.HashSet<>();
                    java.util.Map<String, DownloadRegistry.DownloadRecord> all = downloadRegistry.getAllRecords();
                    for (java.util.Map.Entry<String, DownloadRegistry.DownloadRecord> e : all.entrySet()) {
                        if (e.getValue() != null && e.getValue().repo != null) {
                            downloadedRepos.add(e.getValue().repo);
                        }
                    }
                    adapter.setDownloadedRepos(downloadedRepos);
                    
                    if (onComplete != null) {
                        onComplete.run();
                    }
                });
            } else {
                // Cache miss or empty, fetch from API
                Log.d("ModelBrowser", "Cache miss or empty, fetching from HuggingFace API");
                
                int enrichedCount = 0;
                for (FirestoreGGUFModel model : models) {
                    if (model.repo_id == null || model.repo_id.isEmpty()) {
                        continue;
                    }
                    
                    try {
                        // Fetch file info from HuggingFace with blobs=true
                        List<HFFileInfo> fileInfos = apiClient.getModelFilesWithInfo(model.repo_id);

                        if (!fileInfos.isEmpty()) {
                            // Cache the file info
                            fileInfoCache.put(model.repo_id, fileInfos);

                            // Derive total size from files for accurate filtering
                            long totalBytes = 0L;
                            for (HFFileInfo info : fileInfos) {
                                if (info != null && info.size > 0) {
                                    totalBytes += info.size;
                                }
                            }
                            if (totalBytes > 0) {
                                model.total_size_gb = totalBytes / (1024.0 * 1024.0 * 1024.0);
                            }

                            enrichedCount++;
                        }
                    } catch (Exception e) {
                        // Log but continue with other models
                        Log.e("ModelBrowser", "Failed to fetch files for " + model.repo_id, e);
                    }
                }
                
                final int finalCount = enrichedCount;
                runOnUiThread(() -> {
                    Log.d("ModelBrowser", "Enriched " + finalCount + "/" + models.size() + " models with file info");
                    
                    // Re-convert to HFModel with updated sizes for accurate filtering
                    List<HFModel> ggufModels = new ArrayList<>();
                    for (FirestoreGGUFModel firestoreModel : models) {
                        HFModel hfModel = firestoreModel.toHFModel();
                        ggufModels.add(hfModel);
                    }
                    
                    // Set the updated models in adapter
                    adapter.setModels(ggufModels);
                    
                    // Provide downloaded repos
                    java.util.Set<String> downloadedRepos = new java.util.HashSet<>();
                    java.util.Map<String, DownloadRegistry.DownloadRecord> all = downloadRegistry.getAllRecords();
                    for (java.util.Map.Entry<String, DownloadRegistry.DownloadRecord> e : all.entrySet()) {
                        if (e.getValue() != null && e.getValue().repo != null) {
                            downloadedRepos.add(e.getValue().repo);
                        }
                    }
                    adapter.setDownloadedRepos(downloadedRepos);
                    
                    if (onComplete != null) {
                        onComplete.run();
                    }
                });
            }
        }).start();
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            emptyState.setVisibility(View.VISIBLE);
        } else {
            emptyState.setVisibility(View.GONE);
        }
    }

    private void startDownload(HFModel model, String fileName) {
        String repo = model.id;

        if (downloadIdsByRepo.containsKey(repo)) {
            Toast.makeText(this, "Download already in progress", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if file already exists or is registered
        if (downloader.fileExists(fileName) || downloadRegistry.isDownloaded(repo, fileName)) {
            DownloadRegistry.DownloadRecord record = downloadRegistry.getRecord(repo, fileName);
            DownloadItem completed = new DownloadItem(fileName, repo, "");
            completed.progress = 100;
            completed.status = "Completed";
            adapter.updateDownloadState(repo, completed);
            
            String sizeInfo = "";
            if (record != null && record.fileSize > 0) {
                sizeInfo = " (" + formatFileSize(record.fileSize) + ")";
            }
            Toast.makeText(this, "File already downloaded" + sizeInfo, Toast.LENGTH_SHORT).show();
            return;
        }

        DownloadItem downloadItem = new DownloadItem(fileName, repo, "");
        downloadItem.status = "Downloading... 0%";
        adapter.updateDownloadState(repo, downloadItem);

        final long[] downloadIdHolder = new long[1];
        downloadIdHolder[0] = downloader.downloadModel(repo, fileName, new HuggingFaceDownloader.DownloadProgressListener() {
            @Override
            public void onProgress(DownloadItem item) {
                runOnUiThread(() -> adapter.updateDownloadState(repo, item));
            }

            @Override
            public void onComplete(DownloadItem item, String filePath) {
                runOnUiThread(() -> {
                    item.status = "Completed";
                    item.progress = 100;
                    adapter.updateDownloadState(repo, item);
                    downloadIdsByRepo.remove(repo);
                    Toast.makeText(ModelBrowserActivity.this,
                            "Download completed: " + item.fileName,
                            Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onError(DownloadItem item, String error) {
                runOnUiThread(() -> {
                    Toast.makeText(ModelBrowserActivity.this,
                            "Download failed: " + error,
                            Toast.LENGTH_LONG).show();
                    adapter.clearDownloadState(repo);
                    downloadIdsByRepo.remove(repo);
                });
            }
        });

        if (downloadIdHolder[0] == -1) {
            adapter.clearDownloadState(repo);
            Toast.makeText(this, "Unable to start download", Toast.LENGTH_SHORT).show();
            return;
        }

        downloadIdsByRepo.put(repo, downloadIdHolder[0]);
        Toast.makeText(this, "Download started for " + fileName, Toast.LENGTH_SHORT).show();
    }

    /**
     * Format file size in bytes to readable format
     */
    private String formatFileSize(long bytes) {
        if (bytes <= 0) return "0 B";
        final String[] units = new String[]{"B", "KB", "MB", "GB", "TB"};
        int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
        digitGroups = Math.min(digitGroups, units.length - 1);
        return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
    }

    @Override
    public void onCancelDownload(HFModel model) {
        String repo = model.id;
        Long downloadId = downloadIdsByRepo.get(repo);
        if (downloadId != null) {
            downloader.cancelDownload(downloadId);
            adapter.clearDownloadState(repo);
            downloadIdsByRepo.remove(repo);
            Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show();
        }
    }
}

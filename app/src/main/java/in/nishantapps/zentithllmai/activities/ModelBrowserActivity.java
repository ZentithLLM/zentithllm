package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Environment;
import android.os.StatFs;
import android.text.Editable;
import android.text.TextWatcher;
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
import in.nishantapps.zentithllmai.models.GGUFModelFile;
import in.nishantapps.zentithllmai.utils.HuggingFaceApiClient;
import in.nishantapps.zentithllmai.utils.HuggingFaceDownloader;
import in.nishantapps.zentithllmai.models.DownloadItem;

public class ModelBrowserActivity extends AppCompatActivity implements HFModelAdapter.OnModelSelectListener {

    private static final String PREFS_NAME = "GGUFModelsCache";
    private static final String KEY_MODELS = "cached_models";
    private static final String KEY_LAST_UPDATE = "last_update_time";
    private static final long CACHE_VALIDITY_MS = 24 * 60 * 60 * 1000; // 24 hours
    private static final int INITIAL_LOAD_LIMIT = 50; // Reduced to avoid CursorWindow memory issues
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
    private FirebaseFirestore firestore;
    private List<FirestoreGGUFModel> firestoreModels;
    private Map<String, Long> downloadIdsByRepo;
    private SharedPreferences cache;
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
        firestore = FirebaseFirestore.getInstance();
        firestoreModels = new ArrayList<>();
        downloadIdsByRepo = new HashMap<>();
        cache = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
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
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                adapter.filter(s.toString());
                updateEmptyState();
            }
        });
    }

    private void loadModels() {
        loadingProgress.setVisibility(View.VISIBLE);
        emptyState.setVisibility(View.GONE);

        // Check if we have valid cached data
        long lastUpdate = cache.getLong(KEY_LAST_UPDATE, 0);
        long currentTime = System.currentTimeMillis();
        
        if (currentTime - lastUpdate < CACHE_VALIDITY_MS) {
            // Load from cache
            String cachedJson = cache.getString(KEY_MODELS, null);
            if (cachedJson != null) {
                try {
                    Type listType = new TypeToken<List<FirestoreGGUFModel>>(){}.getType();
                    firestoreModels = gson.fromJson(cachedJson, listType);
                    
                    if (firestoreModels != null && !firestoreModels.isEmpty()) {
                        displayModels(firestoreModels);
                        loadingProgress.setVisibility(View.GONE);
                        return;
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                    // If cache is corrupted, fetch from Firestore
                }
            }
        }
        
        // Cache is invalid or doesn't exist, fetch from Firestore
        loadModelsFromFirestore();
    }

    private void loadModelsFromFirestore() {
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
                    
                    // Save to cache
                    saveToCache(firestoreModels);
                    
                    // Display models
                    displayModels(firestoreModels);
                    
                    loadingProgress.setVisibility(View.GONE);
                    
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
                        
                        for (QueryDocumentSnapshot document : queryDocumentSnapshots) {
                            try {
                                FirestoreGGUFModel firestoreModel = document.toObject(FirestoreGGUFModel.class);
                                firestoreModels.add(firestoreModel);
                            } catch (Exception e) {
                                e.printStackTrace();
                            }
                        }
                        
                        // Update display with new models
                        displayModels(firestoreModels);
                        
                        Toast.makeText(this, 
                            "Loaded " + queryDocumentSnapshots.size() + " more models (Total: " + firestoreModels.size() + ")", 
                            Toast.LENGTH_SHORT).show();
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
            String json = gson.toJson(models);
            cache.edit()
                    .putString(KEY_MODELS, json)
                    .putLong(KEY_LAST_UPDATE, System.currentTimeMillis())
                    .apply();
        } catch (Exception e) {
            e.printStackTrace();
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
            updateEmptyState();
        }
    }

    /**
     * Find the Firestore model by repo_id
     */
    private FirestoreGGUFModel findFirestoreModel(String repoId) {
        for (FirestoreGGUFModel model : firestoreModels) {
            if (model.repo_id != null && model.repo_id.equals(repoId)) {
                return model;
            }
        }
        return null;
    }

    /**
     * Convert Firestore files to HFFileInfo format
     */
    private List<HFFileInfo> convertToHFFileInfo(List<GGUFModelFile> files) {
        List<HFFileInfo> fileInfos = new ArrayList<>();
        if (files != null) {
            for (GGUFModelFile file : files) {
                HFFileInfo info = new HFFileInfo();
                info.filename = file.name;
                info.size = file.size_bytes;
                fileInfos.add(info);
            }
        }
        return fileInfos;
    }

    @Override
    public void onModelSelected(HFModel model) {
        // Show files selection dialog for the selected model
        showFileSelection(model);
    }

    private void showFileSelection(HFModel model) {
        loadingProgress.setVisibility(View.VISIBLE);
        
        // First try to get files from Firestore
        FirestoreGGUFModel firestoreModel = findFirestoreModel(model.id);
        
        if (firestoreModel != null && firestoreModel.files != null && !firestoreModel.files.isEmpty()) {
            // Use files from Firestore
            List<HFFileInfo> fileInfos = convertToHFFileInfo(firestoreModel.files);
            
            loadingProgress.setVisibility(View.GONE);
            
            if (fileInfos.size() == 1) {
                // If only one file, select it directly
                returnSelectedModel(model, fileInfos.get(0).filename);
            } else {
                // Show bottom sheet to select file with detailed info
                FileSelectionBottomSheet bottomSheet = FileSelectionBottomSheet.newInstanceWithInfo(
                    fileInfos,
                    fileName -> returnSelectedModel(model, fileName)
                );
                bottomSheet.show(getSupportFragmentManager(), "file_selection");
            }
        } else {
            // Fallback to HuggingFace API if Firestore data is not available
            new Thread(() -> {
                try {
                    List<HFFileInfo> fileInfos = apiClient.getModelFilesWithInfo(model.id);
                    
                    runOnUiThread(() -> {
                        loadingProgress.setVisibility(View.GONE);
                        
                        if (fileInfos.isEmpty()) {
                            Toast.makeText(this, "No GGUF or task files found for this model", Toast.LENGTH_SHORT).show();
                        } else if (fileInfos.size() == 1) {
                            // If only one file, select it directly
                            returnSelectedModel(model, fileInfos.get(0).filename);
                        } else {
                            // Show bottom sheet to select file with detailed info
                            FileSelectionBottomSheet bottomSheet = FileSelectionBottomSheet.newInstanceWithInfo(
                                fileInfos,
                                fileName -> returnSelectedModel(model, fileName)
                            );
                            bottomSheet.show(getSupportFragmentManager(), "file_selection");
                        }
                    });
                } catch (IOException e) {
                    runOnUiThread(() -> {
                        loadingProgress.setVisibility(View.GONE);
                        Toast.makeText(this, "Error loading files: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    });
                }
            }).start();
        }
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

        // Already downloaded
        if (downloader.fileExists(fileName)) {
            DownloadItem completed = new DownloadItem(fileName, repo, "");
            completed.progress = 100;
            completed.status = "Completed";
            adapter.updateDownloadState(repo, completed);
            Toast.makeText(this, "File already downloaded", Toast.LENGTH_SHORT).show();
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

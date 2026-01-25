package `in`.nishantapps.nexusllm.activities

import android.content.Intent
import android.content.SharedPreferences
import android.os.Bundle
import android.os.Environment
import android.os.StatFs
import android.util.Log
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.TextView.OnEditorActionListener
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import `in`.nishantapps.nexusllm.adapters.HFModelAdapter
import `in`.nishantapps.nexusllm.models.FirestoreGGUFModel
import `in`.nishantapps.nexusllm.models.HFFileInfo
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.storage.ModelListCache
import `in`.nishantapps.nexusllm.utils.DownloadRegistry
import `in`.nishantapps.nexusllm.utils.HuggingFaceApiClient
import `in`.nishantapps.nexusllm.utils.HuggingFaceDownloader
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.fragments.FileSelectionBottomSheet
import `in`.nishantapps.nexusllm.models.DownloadItem
import `in`.nishantapps.nexusllm.models.HFModel
import java.io.IOException
import java.util.Locale
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow

abstract class ModelBrowserActivity : AppCompatActivity(), HFModelAdapter.OnModelSelectListener {
    private var searchInput: TextInputEditText? = null
    private var modelsRecycler: RecyclerView? = null
    private var loadingProgress: ProgressBar? = null
    private var emptyState: TextView? = null
    private var storageInfo: TextView? = null
    private var filterChips: ChipGroup? = null

    private var adapter: HFModelAdapter? = null
    private var apiClient: HuggingFaceApiClient? = null
    private var downloader: HuggingFaceDownloader? = null
    private var downloadRegistry: DownloadRegistry? = null
    private var firestore: FirebaseFirestore? = null
    private var firestoreModels: MutableList<FirestoreGGUFModel>? = null
    private var downloadIdsByRepo: MutableMap<String?, Long?>? = null
    private var fileInfoCache: MutableMap<String?, MutableList<HFFileInfo>?>? =
        null // Cache file info from HuggingFace API
    private var cache: SharedPreferences? = null
    private var modelListCache: ModelListCache? = null
    private var gson: Gson? = null
    private var inlineDownloadMode = true

    // Pagination state
    private var lastDocument: DocumentSnapshot? = null
    private var isLoadingMore = false
    private var hasMoreData = true

    // Filter state
    private var currentFilter = "all"

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_model_browser)

        inlineDownloadMode = getIntent().getBooleanExtra("inlineDownload", true)
        initializeViews()
        setupRecyclerView()
        setupSearchListener()

        apiClient = HuggingFaceApiClient()
        downloader = HuggingFaceDownloader(this)
        downloadRegistry = downloader!!.registry
        firestore = FirebaseFirestore.getInstance()
        firestoreModels = ArrayList<FirestoreGGUFModel>()
        downloadIdsByRepo = HashMap<String?, Long?>()
        fileInfoCache = HashMap<String?, MutableList<HFFileInfo>?>()
        cache = getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
        modelListCache = ModelListCache(this)
        gson = Gson()


        // Try loading from cache first, otherwise fetch from Firestore
        loadModels()
    }

    private fun initializeViews() {
        searchInput = findViewById<TextInputEditText>(R.id.search_input)
        modelsRecycler = findViewById<RecyclerView>(R.id.models_recycler)
        loadingProgress = findViewById<ProgressBar>(R.id.loading_progress)
        emptyState = findViewById<TextView>(R.id.empty_state)
        storageInfo = findViewById<TextView>(R.id.storage_info)
        filterChips = findViewById<ChipGroup>(R.id.filter_chips)

        updateStorageInfo()
        setupFilterChips()
    }

    private fun updateStorageInfo() {
        try {
            val stat = StatFs(Environment.getDataDirectory().getPath())
            val bytesAvailable = stat.getBlockSizeLong() * stat.getAvailableBlocksLong()
            val gigabytesAvailable = bytesAvailable / (1024.0 * 1024.0 * 1024.0)
            storageInfo!!.setText(String.format(Locale.getDefault(), "%.1f GB FREE ON DEVICE", gigabytesAvailable))
        } catch (_: Exception) {
            storageInfo!!.setText("Storage info unavailable")
        }
    }

    private fun setupFilterChips() {
        filterChips!!.setOnCheckedStateChangeListener(ChipGroup.OnCheckedStateChangeListener setOnCheckedStateChangeListener@{ group: ChipGroup?, checkedIds: MutableList<Int?>? ->
            if (checkedIds!!.isEmpty()) {
                return@setOnCheckedStateChangeListener
            }
            val checkedId: Int = checkedIds.get(0)!!
            val selectedChip = findViewById<Chip?>(checkedId)
            if (selectedChip != null) {
                val filterText = selectedChip.getText().toString().lowercase(Locale.getDefault())

                if (filterText.contains("all")) {
                    currentFilter = "all"
                    adapter?.filterBySize(null)
                } else if (filterText.contains("recommended")) {
                    currentFilter = "recommended"
                    adapter?.filterByRecommended()
                } else if (filterText.contains("small")) {
                    currentFilter = "small"
                    adapter?.filterBySize("small") // <4GB
                } else if (filterText.contains("medium")) {
                    currentFilter = "medium"
                    adapter?.filterBySize("medium") // 4-8GB
                } else if (filterText.contains("large")) {
                    currentFilter = "large"
                    adapter?.filterBySize("large") // >8GB
                }
            }
        })


        // Set default selection
        val allChip = findViewById<Chip?>(R.id.chip_all)
        if (allChip != null) {
            allChip.setChecked(true)
        }
    }

    private fun setupRecyclerView() {
        adapter = HFModelAdapter(this)
        val layoutManager = LinearLayoutManager(this)
        modelsRecycler!!.setLayoutManager(layoutManager)
        modelsRecycler!!.setAdapter(adapter)


        // Setup infinite scroll
        modelsRecycler!!.addOnScrollListener(object : RecyclerView.OnScrollListener() {
            override fun onScrolled(recyclerView: RecyclerView, dx: Int, dy: Int) {
                super.onScrolled(recyclerView, dx, dy)


                // Only load more if not searching and scrolling down
                if (dy > 0 && searchInput!!.getText().toString().trim { it <= ' ' }.isEmpty()) {
                    val visibleItemCount = layoutManager.getChildCount()
                    val totalItemCount = layoutManager.getItemCount()
                    val firstVisibleItemPosition = layoutManager.findFirstVisibleItemPosition()

                    if (!isLoadingMore && hasMoreData) {
                        if ((visibleItemCount + firstVisibleItemPosition) >= totalItemCount - LOAD_MORE_THRESHOLD) {
                            loadMoreModels()
                        }
                    }
                }
            }
        })
    }

    private fun setupSearchListener() {
        searchInput!!.setOnEditorActionListener(OnEditorActionListener setOnEditorActionListener@{ v: TextView?, actionId: Int, event: KeyEvent? ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH || actionId == EditorInfo.IME_ACTION_DONE ||
                (event != null && event.getAction() == KeyEvent.ACTION_DOWN && event.getKeyCode() == KeyEvent.KEYCODE_ENTER)
            ) {
                val query = searchInput!!.getText().toString().trim { it <= ' ' }
                if (!query.isEmpty()) {
                    searchFirestore(query)
                } else {
                    // Clear search - reload initial models
                    loadModelsFromFirestore()
                }
                return@setOnEditorActionListener true
            }
            false
        })
    }

    private fun loadModels() {
        loadingProgress!!.setVisibility(View.VISIBLE)
        emptyState!!.setVisibility(View.GONE)

        // Check if we have valid cached data
        val lastUpdate = cache!!.getLong(KEY_LAST_UPDATE, 0)
        val currentTime = System.currentTimeMillis()

        Log.d(
            "ModelBrowser",
            "Cache check: lastUpdate=" + lastUpdate + ", currentTime=" + currentTime + ", diff=" + (currentTime - lastUpdate)
        )

        if (currentTime - lastUpdate < CACHE_VALIDITY_MS && lastUpdate > 0) {
            // Load from cache
            val cachedJson = cache!!.getString(KEY_MODELS, null)
            Log.d("ModelBrowser", "Cache found: " + (if (cachedJson != null) "yes" else "no"))

            if (cachedJson != null) {
                try {
                    val listType =
                        object : TypeToken<MutableList<FirestoreGGUFModel?>?>() {}.getType()
                    firestoreModels =
                        gson!!.fromJson<MutableList<FirestoreGGUFModel>?>(cachedJson, listType)

                    if (firestoreModels != null && !firestoreModels!!.isEmpty()) {
                        Log.d(
                            "ModelBrowser",
                            "Loaded " + firestoreModels!!.size + " models from cache"
                        )
                        // Enrich models with file info from HuggingFace API in background
                        enrichModelsWithFileInfo(firestoreModels!!) {
                            displayModels(firestoreModels!!)
                            loadingProgress!!.setVisibility(View.GONE)
                        }
                        return
                    }
                } catch (e: Exception) {
                    Log.e("ModelBrowser", "Cache error: ", e)
                    // If cache is corrupted, fetch from Firestore
                }
            }
        }


        // Cache is invalid or doesn't exist, fetch from Firestore
        Log.d("ModelBrowser", "Fetching from Firestore...")
        loadModelsFromFirestore()
    }

    private fun searchFirestore(searchQuery: String?) {
        loadingProgress!!.setVisibility(View.VISIBLE)
        emptyState!!.setVisibility(View.GONE)


        // Search in Firestore using repo_id field
        firestore!!.collection("gguf_models")
            .orderBy("repo_id")
            .startAt(searchQuery)
            .endAt(searchQuery + "\uf8ff")
            .limit(50)
            .get()
            .addOnSuccessListener { queryDocumentSnapshots: QuerySnapshot? ->
                firestoreModels!!.clear()
                hasMoreData = false // Disable pagination for search results

                for (document in queryDocumentSnapshots!!) {
                    try {
                        val firestoreModel: FirestoreGGUFModel =
                            document.toObject<FirestoreGGUFModel>(FirestoreGGUFModel::class.java)
                        firestoreModels!!.add(firestoreModel)
                    } catch (e: Exception) {
                        e.printStackTrace()
                    }
                }


                // Enrich models with file info from HuggingFace API
                enrichModelsWithFileInfo(firestoreModels!!) {
                    displayModels(firestoreModels!!)
                    loadingProgress!!.setVisibility(View.GONE)
                    if (firestoreModels!!.isEmpty()) {
                        emptyState!!.setText("No models found for: " + searchQuery)
                        emptyState!!.setVisibility(View.VISIBLE)
                    }
                }
            }
            .addOnFailureListener { e: Exception? ->
                emptyState!!.setText("Search failed: " + e!!.message)
                emptyState!!.setVisibility(View.VISIBLE)
                loadingProgress!!.setVisibility(View.GONE)
                Toast.makeText(this, "Search failed", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadModelsFromFirestore() {
        loadingProgress!!.setVisibility(View.VISIBLE)
        emptyState!!.setVisibility(View.GONE)

        firestore!!.collection("gguf_models")
            .orderBy("likes", Query.Direction.DESCENDING)
            .limit(INITIAL_LOAD_LIMIT.toLong())
            .get()
            .addOnSuccessListener { queryDocumentSnapshots: QuerySnapshot? ->
                firestoreModels!!.clear()
                // Store last document for pagination
                if (!queryDocumentSnapshots!!.isEmpty()) {
                    lastDocument = queryDocumentSnapshots.getDocuments()
                        .get(queryDocumentSnapshots.size() - 1)
                    hasMoreData = queryDocumentSnapshots.size() >= INITIAL_LOAD_LIMIT
                } else {
                    hasMoreData = false
                }

                for (document in queryDocumentSnapshots) {
                    try {
                        val firestoreModel: FirestoreGGUFModel =
                            document.toObject<FirestoreGGUFModel>(FirestoreGGUFModel::class.java)
                        firestoreModels!!.add(firestoreModel)
                    } catch (e: Exception) {
                        // Skip models that fail to parse
                        e.printStackTrace()
                    }
                }


                // Enrich models with file info from HuggingFace API in background
                enrichModelsWithFileInfo(firestoreModels!!) {
                    // Save to cache after enrichment
                    saveToCache(firestoreModels!!)


                    // Display models
                    displayModels(firestoreModels!!)
                    loadingProgress!!.setVisibility(View.GONE)
                }


                // Show info about pagination
                Toast.makeText(
                    this,
                    "Loaded " + firestoreModels!!.size + " models. Scroll down to load more.",
                    Toast.LENGTH_SHORT
                ).show()
            }
            .addOnFailureListener { e: Exception? ->
                emptyState!!.setText("Error loading models from Firestore: " + e!!.message)
                emptyState!!.setVisibility(View.VISIBLE)
                loadingProgress!!.setVisibility(View.GONE)
                Toast.makeText(this, "Failed to load models", Toast.LENGTH_SHORT).show()
            }
    }

    private fun loadMoreModels() {
        if (isLoadingMore || !hasMoreData || lastDocument == null) {
            return
        }

        isLoadingMore = true

        firestore!!.collection("gguf_models")
            .orderBy("likes", Query.Direction.DESCENDING)
            .startAfter(lastDocument)
            .limit(INITIAL_LOAD_LIMIT.toLong())
            .get()
            .addOnSuccessListener { queryDocumentSnapshots: QuerySnapshot? ->
                if (!queryDocumentSnapshots!!.isEmpty()) {
                    lastDocument = queryDocumentSnapshots.getDocuments()
                        .get(queryDocumentSnapshots.size() - 1)
                    hasMoreData = queryDocumentSnapshots.size() >= INITIAL_LOAD_LIMIT

                    val newModels: MutableList<FirestoreGGUFModel> = ArrayList<FirestoreGGUFModel>()
                    for (document in queryDocumentSnapshots) {
                        try {
                            val firestoreModel: FirestoreGGUFModel =
                                document.toObject<FirestoreGGUFModel>(FirestoreGGUFModel::class.java)
                            firestoreModels!!.add(firestoreModel)
                            newModels.add(firestoreModel)
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }


                    enrichModelsWithFileInfo(newModels) {
                        // Save updated cache after enrichment
                        saveToCache(firestoreModels)


                        // Update display with new models
                        displayModels(firestoreModels)
                        Toast.makeText(
                            this,
                            "Loaded " + queryDocumentSnapshots.size() + " more models (Total: " + firestoreModels!!.size + ")",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                } else {
                    hasMoreData = false
                    Toast.makeText(this, "All models loaded!", Toast.LENGTH_SHORT).show()
                }
                isLoadingMore = false
            }
            .addOnFailureListener { e: Exception? ->
                isLoadingMore = false
                Toast.makeText(this, "Failed to load more models", Toast.LENGTH_SHORT).show()
            }
    }

    /**
     * Save models to local cache
     */
    private fun saveToCache(models: MutableList<FirestoreGGUFModel>?) {
        if (models == null) return
        try {
            // Save to SharedPreferences
            val json = gson!!.toJson(models)
            cache!!.edit()
                .putString(KEY_MODELS, json)
                .putLong(KEY_LAST_UPDATE, System.currentTimeMillis())
                .apply()
            Log.d(
                "ModelBrowser",
                "Cache saved to SharedPreferences: " + models.size + " models, json size: " + json.length + " bytes"
            )


            // Also save to model_list.json file
            val specs: MutableList<ModelSpec?> = ArrayList<ModelSpec?>()
            for (model in models) {
                val spec = ModelSpec()
                spec.modelId = model.repo_id
                spec.modelName = model.repo_id // Use repo_id as display name
                // Use first file name if available, otherwise use repo_id
                if (model.files != null && !model.files!!.isEmpty()) {
                    spec.fileName = model.files!!.get(0)?.name
                } else {
                    spec.fileName = model.repo_id
                }
                spec.fileSizeBytes = (model.total_size_gb * 1024 * 1024 * 1024).toLong()
                spec.source = "huggingface"
                specs.add(spec)
            }
            modelListCache?.saveToCache(specs)
            Log.d("ModelBrowser", "Models also saved to model_list.json: " + specs.size + " models")
        } catch (e: Exception) {
            Log.e("ModelBrowser", "Cache save error: ", e)
        }
    }

    /**
     * Display models in the UI
     */
    private fun displayModels(models: MutableList<FirestoreGGUFModel>?) {
        if (models == null) {
            emptyState?.setText(R.string.label_no_models_found)
            emptyState!!.setVisibility(View.VISIBLE)
            return
        }
        val ggufModels: MutableList<HFModel?> = ArrayList<HFModel?>()

        for (firestoreModel in models) {
            // Convert to HFModel format
            val hfModel: HFModel? = firestoreModel.toHFModel()
            ggufModels.add(hfModel)
        }


        // Models are already sorted by likes from Firestore query
        if (ggufModels.isEmpty()) {
            emptyState?.setText(R.string.label_no_models_found)
            emptyState!!.setVisibility(View.VISIBLE)
        } else {
            adapter?.setModels(ggufModels)
            // Provide downloaded repos so adapter can sort + render tick
            val downloadedRepos: MutableSet<String?> = HashSet<String?>()
            val all: MutableMap<String?, DownloadRegistry.DownloadRecord?> = downloadRegistry!!.allRecords
            for (e in all.entries) {
                if (e.value != null && e.value!!.repo != null) {
                    downloadedRepos.add(e.value!!.repo)
                }
            }
            adapter?.setDownloadedRepos(downloadedRepos)
            updateEmptyState()
        }
    }

    override fun onModelSelected(model: HFModel?) {
        if (model == null) return
        // Show files selection dialog for the selected model
        showFileSelection(model)
    }

    private fun showFileSelection(model: HFModel) {
        // Check if we have cached file info
        val cachedFiles: MutableList<HFFileInfo>? = fileInfoCache!!.get(model.id)

        if (cachedFiles != null && !cachedFiles.isEmpty()) {
            // Use cached file info
            if (cachedFiles.size == 1) {
                returnSelectedModel(model, cachedFiles[0].filename)
            } else {
                val bottomSheet: FileSelectionBottomSheet =
                    FileSelectionBottomSheet.newInstanceWithInfo(
                        cachedFiles,
                        model.id,
                        FileSelectionBottomSheet.OnFileSelectedCallback { fileName: String? ->
                            returnSelectedModel(
                                model,
                                fileName
                            )
                        }
                    )
                bottomSheet.show(getSupportFragmentManager(), "file_selection")
            }
            return
        }


        // Fallback: fetch from HuggingFace if not cached
        loadingProgress!!.setVisibility(View.VISIBLE)
        Thread {
            try {
                if (model.id == null) return@Thread
                val fileInfos: MutableList<HFFileInfo>? =
                    apiClient?.getModelFilesWithInfo(model.id!!)

                // Cache for future use
                if (fileInfos != null && !fileInfos.isEmpty()) {
                    fileInfoCache!!.put(model.id, fileInfos)
                }

                runOnUiThread {
                    loadingProgress!!.setVisibility(View.GONE)
                    if (fileInfos == null || fileInfos.isEmpty()) {
                        Toast.makeText(
                            this,
                            "No GGUF/task files with size info available",
                            Toast.LENGTH_SHORT
                        ).show()
                    } else if (fileInfos.size == 1) {
                        returnSelectedModel(model, fileInfos[0].filename)
                        } else {
                            val bottomSheet: FileSelectionBottomSheet =
                                FileSelectionBottomSheet.newInstanceWithInfo(
                                    fileInfos,
                                    model.id,
                                    FileSelectionBottomSheet.OnFileSelectedCallback { fileName: String? ->
                                        returnSelectedModel(
                                            model,
                                            fileName
                                        )
                                    }
                                )
                            bottomSheet.show(getSupportFragmentManager(), "file_selection")
                        }
                }
            } catch (e: IOException) {
                runOnUiThread {
                    loadingProgress!!.setVisibility(View.GONE)
                    Toast.makeText(
                        this,
                        "Error loading files from Hugging Face: " + e.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }.start()
    }

    private fun returnSelectedModel(model: HFModel, fileName: String?) {
        if (inlineDownloadMode) {
            startDownload(model, fileName)
        } else {
            val resultIntent = Intent()
            resultIntent.putExtra("repo", model.id)
            resultIntent.putExtra("fileName", fileName)
            setResult(RESULT_OK, resultIntent)
            finish()
        }
    }

    /**
     * Enrich models with file information from HuggingFace API
     * If model_list.json exists, load from it instead of calling API
     */
    private fun enrichModelsWithFileInfo(
        models: MutableList<FirestoreGGUFModel>,
        onComplete: Runnable?
    ) {
        if (models.isEmpty()) {
            if (onComplete != null) {
                onComplete.run()
            }
            return
        }

        Thread {
            // Try to load from cached model_list.json first
            val cachedModelList = modelListCache?.loadFromCache()
            if (cachedModelList != null && !cachedModelList.isEmpty()) {
                Log.d(
                    "ModelBrowser",
                    "Found model_list.json with " + cachedModelList.size + " models, loading from cache"
                )


                // Create a map of cached models by ID for quick lookup
                val cachedMap: MutableMap<String?, ModelSpec?> = HashMap<String?, ModelSpec?>()
                for (spec in cachedModelList) {
                    if (spec != null && spec.modelId != null) {
                        cachedMap.put(spec.modelId, spec)
                    }
                }


                // Update firestoreModels with cached sizes
                for (model in models) {
                    val cached = cachedMap.get(model.repo_id)
                    if (cached != null && cached.fileSizeBytes > 0) {
                        model.total_size_gb = cached.fileSizeBytes / (1024.0 * 1024.0 * 1024.0)
                        Log.d(
                            "ModelBrowser",
                            "Updated " + model.repo_id + " with cached size: " + model.total_size_gb + " GB"
                        )
                    }
                }


                // Display models with cached data
                runOnUiThread {
                    Log.d("ModelBrowser", "Loaded models from cached model_list.json")
                    // Re-convert to HFModel with updated sizes for accurate filtering
                    val ggufModels: MutableList<HFModel?> = ArrayList<HFModel?>()
                    for (firestoreModel in models) {
                        val hfModel: HFModel? = firestoreModel.toHFModel()
                        ggufModels.add(hfModel)
                    }


                    // Set the updated models in adapter
                    adapter?.setModels(ggufModels)


                    // Provide downloaded repos
                    val downloadedRepos: MutableSet<String?> = HashSet<String?>()
                    val all: MutableMap<String?, DownloadRegistry.DownloadRecord?> = downloadRegistry!!.allRecords
                    for (e in all.entries) {
                        val record = e.value
                        if (record != null && record.repo != null) {
                            downloadedRepos.add(record.repo)
                        }
                    }
                    adapter?.setDownloadedRepos(downloadedRepos)
                    if (onComplete != null) {
                        onComplete.run()
                    }
                }
            } else {
                // Cache miss or empty, fetch from API
                Log.d("ModelBrowser", "Cache miss or empty, fetching from HuggingFace API")

                var enrichedCount = 0
                for (model in models) {
                    val repoId = model.repo_id
                    if (repoId.isNullOrEmpty()) {
                        continue
                    }

                    try {
                        // Fetch file info from HuggingFace with blobs=true
                        val fileInfos: MutableList<HFFileInfo> =
                            apiClient!!.getModelFilesWithInfo(repoId)

                        if (!fileInfos.isEmpty()) {
                            // Cache the file info
                            fileInfoCache!!.put(repoId, fileInfos)

                            // Derive total size from files for accurate filtering
                            var totalBytes = 0L
                            for (info in fileInfos) {
                                if (info.size > 0) {
                                    totalBytes += info.size
                                }
                            }
                            if (totalBytes > 0) {
                                model.total_size_gb = totalBytes / (1024.0 * 1024.0 * 1024.0)
                            }

                            enrichedCount++
                        }
                    } catch (e: Exception) {
                        // Log but continue with other models
                        Log.e("ModelBrowser", "Failed to fetch files for " + repoId, e)
                    }
                }

                val finalCount = enrichedCount
                runOnUiThread {
                    Log.d(
                        "ModelBrowser",
                        "Enriched " + finalCount + "/" + models.size + " models with file info"
                    )
                    // Re-convert to HFModel with updated sizes for accurate filtering
                    val ggufModels: MutableList<HFModel?> = ArrayList<HFModel?>()
                    for (firestoreModel in models) {
                        val hfModel: HFModel? = firestoreModel.toHFModel()
                        ggufModels.add(hfModel)
                    }


                    // Set the updated models in adapter
                    adapter?.setModels(ggufModels)


                    // Provide downloaded repos
                    val downloadedRepos: MutableSet<String?> = HashSet<String?>()
                    val all: MutableMap<String?, DownloadRegistry.DownloadRecord?> = downloadRegistry!!.allRecords
                    for (e in all.entries) {
                        val record = e.value
                        if (record != null && record.repo != null) {
                            downloadedRepos.add(record.repo)
                        }
                    }
                    adapter?.setDownloadedRepos(downloadedRepos)
                    if (onComplete != null) {
                        onComplete.run()
                    }
                }
            }
        }.start()
    }

    private fun updateEmptyState() {
        if (adapter?.getItemCount() == 0) {
            emptyState!!.setVisibility(View.VISIBLE)
        } else {
            emptyState!!.setVisibility(View.GONE)
        }
    }

    private fun startDownload(model: HFModel, fileName: String?) {
        val repo: String? = model.id

        if (downloadIdsByRepo!!.containsKey(repo)) {
            Toast.makeText(this, "Download already in progress", Toast.LENGTH_SHORT).show()
            return
        }

        // Check if file already exists or is registered
        if (downloader!!.fileExists(fileName) || downloadRegistry?.isDownloaded(repo, fileName) == true) {
            val record: DownloadRegistry.DownloadRecord? =
                downloadRegistry?.getRecord(repo, fileName)
            val completed = DownloadItem(fileName, repo, "")
            completed.progress = 100
            completed.status = "Completed"
            adapter?.updateDownloadState(repo, completed)

            var sizeInfo = ""
            if (record != null && record.fileSize > 0) {
                sizeInfo = " (" + formatFileSize(record.fileSize) + ")"
            }
            Toast.makeText(this, "File already downloaded" + sizeInfo, Toast.LENGTH_SHORT).show()
            return
        }

        val downloadItem = DownloadItem(fileName, repo, "")
        downloadItem.status = "Downloading... 0%"
        adapter?.updateDownloadState(repo, downloadItem)

        val downloadIdHolder = LongArray(1)
        downloadIdHolder[0] = downloader!!.downloadModel(
            repo,
            fileName,
            object : HuggingFaceDownloader.DownloadProgressListener {
                override fun onProgress(item: DownloadItem?) {
                    if (item != null) {
                        runOnUiThread { adapter?.updateDownloadState(repo, item) }
                    }
                }

                override fun onComplete(item: DownloadItem?, filePath: String?) {
                    if (item != null) {
                        runOnUiThread {
                            item.status = "Completed"
                            item.progress = 100
                            adapter?.updateDownloadState(repo, item)
                            downloadIdsByRepo!!.remove(repo)
                            Toast.makeText(
                                this@ModelBrowserActivity,
                                "Download completed: " + item.fileName,
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }
                }

                override fun onError(item: DownloadItem?, error: String?) {
                    runOnUiThread {
                        Toast.makeText(
                            this@ModelBrowserActivity,
                            "Download failed: " + error,
                            Toast.LENGTH_LONG
                        ).show()
                        adapter?.clearDownloadState(repo)
                        downloadIdsByRepo!!.remove(repo)
                    }
                }
            })

        if (downloadIdHolder[0] == -1L) {
            adapter?.clearDownloadState(repo)
            Toast.makeText(this, "Unable to start download", Toast.LENGTH_SHORT).show()
            return
        }

        downloadIdsByRepo!!.put(repo, downloadIdHolder[0])
        Toast.makeText(this, "Download started for " + fileName, Toast.LENGTH_SHORT).show()
    }

    /**
     * Format file size in bytes to readable format
     */
    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units: Array<String> = arrayOf("B", "KB", "MB", "GB", "TB")
        var digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
        digitGroups = min(digitGroups, units.size - 1)
        return String.format(
            Locale.getDefault(),
            "%.1f %s",
            bytes / 1024.0.pow(digitGroups.toDouble()),
            units[digitGroups]
        )
    }

    override fun onCancelDownload(model: HFModel?) {
        if (model == null) return
        val repo: String? = model.id
        val downloadId = downloadIdsByRepo!!.get(repo)
        if (downloadId != null) {
            downloader!!.cancelDownload(downloadId)
            adapter?.clearDownloadState(repo)
            downloadIdsByRepo!!.remove(repo)
            Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show()
        }
    }


    companion object {
        private const val PREFS_NAME = "GGUFModelsCache"
        private const val KEY_MODELS = "cached_models"
        private const val KEY_LAST_UPDATE = "last_update_time"
        private val CACHE_VALIDITY_MS = (24 * 60 * 60 * 1000 // 24 hours
                ).toLong()
        private const val INITIAL_LOAD_LIMIT = 200 // Load 200 at a time
        private const val LOAD_MORE_THRESHOLD = 20 // Load more when 20 items from bottom
    }
}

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
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.textfield.TextInputEditText
import com.google.gson.Gson
import `in`.nishantapps.nexusllm.adapters.HFModelAdapter
import `in`.nishantapps.nexusllm.models.HFFileInfo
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

class ModelBrowserActivity : AppCompatActivity(), HFModelAdapter.OnModelSelectListener {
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
    private var mModels: MutableList<HFModel> = ArrayList()
    private var nextPageUrl: String? = null
    private var downloadIdsByRepo: MutableMap<String?, Long?>? = null
    private var fileInfoCache: MutableMap<String?, MutableList<HFFileInfo>?>? =
        null // Cache file info from HuggingFace API
    private var cache: SharedPreferences? = null
    private var modelListCache: ModelListCache? = null
    private var gson: Gson? = null
    private var inlineDownloadMode = true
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

        // Fetch directly from API
        Log.d("ModelBrowser", "Fetching from HuggingFace API...")
        fetchModelsFromApi()
    }

    private fun searchFirestore(searchQuery: String?) {
        searchModels(searchQuery)
    }

    private fun searchModels(searchQuery: String?) {
        loadingProgress!!.setVisibility(View.VISIBLE)
        emptyState!!.setVisibility(View.GONE)

        Thread {
            try {
                // Fetch with search query
                val result = apiClient!!.fetchGGUFModels(
                    search = searchQuery,
                    limit = 20
                )

                runOnUiThread {
                    mModels.clear()
                    mModels.addAll(result.models)

                    nextPageUrl = result.nextUrl
                    hasMoreData = result.hasMore

                    displayModels(mModels)
                    loadingProgress!!.setVisibility(View.GONE)

                    if (mModels.isEmpty()) {
                        emptyState!!.setText("No models found for: " + searchQuery)
                        emptyState!!.setVisibility(View.VISIBLE)
                    }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    emptyState!!.setText("Search failed: " + e.message)
                    emptyState!!.setVisibility(View.VISIBLE)
                    loadingProgress!!.setVisibility(View.GONE)
                    Toast.makeText(this@ModelBrowserActivity, "Search failed", Toast.LENGTH_SHORT).show()
                    Log.e("ModelBrowser", "Search error", e)
                }
            }
        }.start()
    }

    private fun loadModelsFromFirestore() {
        fetchModelsFromApi()
    }

    private fun fetchModelsFromApi() {
        loadingProgress!!.setVisibility(View.VISIBLE)
        emptyState!!.setVisibility(View.GONE)

        Thread {
            try {
                // Fetch initial page
                val result = apiClient!!.fetchGGUFModels(
                    limit = 20
                )

                runOnUiThread {
                    mModels.clear()
                    mModels.addAll(result.models)

                    nextPageUrl = result.nextUrl
                    hasMoreData = result.hasMore

                    // Display models
                    displayModels(mModels)
                    loadingProgress!!.setVisibility(View.GONE)

                    // Show info about pagination
                    Toast.makeText(
                        this@ModelBrowserActivity,
                        "Loaded " + mModels.size + " models. Scroll down to load more.",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            } catch (e: Exception) {
                runOnUiThread {
                    emptyState!!.setText("Error loading models: " + e.message)
                    emptyState!!.setVisibility(View.VISIBLE)
                    loadingProgress!!.setVisibility(View.GONE)
                    Log.e("ModelBrowser", "Load error", e)
                }
            }
        }.start()
    }

    private fun loadMoreModels() {
        if (isLoadingMore || !hasMoreData || nextPageUrl == null) {
            return
        }

        isLoadingMore = true

        Thread {
            try {
                // Fetch next page
                val result = apiClient!!.fetchGGUFModels(
                    nextPageUrl = nextPageUrl
                )

                runOnUiThread {
                    mModels.addAll(result.models)

                    nextPageUrl = result.nextUrl
                    hasMoreData = result.hasMore

                    adapter?.setModels(ArrayList(mModels))
                    adapter?.notifyDataSetChanged() // Force update

                    Toast.makeText(
                        this@ModelBrowserActivity,
                        "Loaded " + result.models.size + " more models (Total: " + mModels.size + ")",
                        Toast.LENGTH_SHORT
                    ).show()

                    isLoadingMore = false
                }
            } catch (e: Exception) {
                runOnUiThread {
                    isLoadingMore = false
                    Toast.makeText(this@ModelBrowserActivity, "Failed to load more models", Toast.LENGTH_SHORT).show()
                    Log.e("ModelBrowser", "Load more error", e)
                }
            }
        }.start()
    }

    // Cache methods removed as we are fetching directly from API

    private fun displayModels(models: MutableList<HFModel>?) {
        if (models == null) {
            emptyState?.setText(R.string.label_no_models_found)
            emptyState!!.setVisibility(View.VISIBLE)
            return
        }

        if (models.isEmpty()) {
            emptyState?.setText(R.string.label_no_models_found)
            emptyState!!.setVisibility(View.VISIBLE)
        } else {
            // Models are HFModels now
            adapter?.setModels(ArrayList(models))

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
            return
        }

        // Check if model already has files from API call
        val files = model.files
        if (files != null && files.isNotEmpty()) {
            val bottomSheet: FileSelectionBottomSheet =
                FileSelectionBottomSheet.newInstanceWithInfo(
                    files,
                    model.id,
                    FileSelectionBottomSheet.OnFileSelectedCallback { fileName: String? ->
                        returnSelectedModel(
                            model,
                            fileName
                        )
                    }
                )
            bottomSheet.show(getSupportFragmentManager(), "file_selection")
            // Also cache it
            fileInfoCache!!.put(model.id, files)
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
        downloadItem.status = "Starting..."
        downloadItem.isIndeterminate = true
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
                            sendDownloadCompleteNotification(item, repo!!)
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

    private fun sendDownloadCompleteNotification(item: DownloadItem, repoId: String) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channelId = "model_downloads"
            val channelName = "Model Downloads"
            val importance = android.app.NotificationManager.IMPORTANCE_DEFAULT
            val channel = android.app.NotificationChannel(channelId, channelName, importance)
            val notificationManager = getSystemService(android.app.NotificationManager::class.java)
            notificationManager.createNotificationChannel(channel)
        }

        val intent = Intent(this, DownloadedModelsActivity::class.java)
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        val pendingIntent = android.app.PendingIntent.getActivity(
            this,
            0,
            intent,
            android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, "model_downloads")
            .setSmallIcon(R.drawable.app_icon) // Use local drawable from NexusLLM module
            .setContentTitle("Download Complete")
            .setContentText("Model ${item.fileName} is ready to use.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(this).notify(repoId.hashCode(), builder.build())
        } catch (e: SecurityException) {
            // Permission might be missing on Android 13+
            Log.e("ModelBrowser", "Notification permission missing", e)
        }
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
        private const val LOAD_MORE_THRESHOLD = 20 // Load more when 20 items from bottom
    }
}

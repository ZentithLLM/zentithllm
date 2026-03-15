#!/bin/bash
FILE="NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/ModelBrowserActivity.kt"

# Backup original
cp "$FILE" "${FILE}.bak"

cat << 'INNER_EOF' > "$FILE"
package `in`.nishantapps.nexusllm.activities

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.HFFileInfo
import `in`.nishantapps.nexusllm.models.HFModel
import `in`.nishantapps.nexusllm.utils.DownloadRegistry
import `in`.nishantapps.nexusllm.utils.HuggingFaceApiClient
import `in`.nishantapps.nexusllm.utils.HuggingFaceDownloader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.log10
import kotlin.math.min
import kotlin.math.pow
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

enum class DownloadState { NONE, DOWNLOADING, COMPLETED, ERROR }

class ModelBrowserActivity : ComponentActivity() {
    private var apiClient: HuggingFaceApiClient? = null
    private var downloader: HuggingFaceDownloader? = null
    private var downloadRegistry: DownloadRegistry? = null

    private var currentSearchQuery = ""
    private var currentFilter = "all"
    private var isLoadingMoreModels = false
    private var canLoadMore = true
    private var currentPage = 1

    private val mModels = mutableStateListOf<HFModel>()
    private val storageInfoState = mutableStateOf("")
    private val downloadStates = mutableStateMapOf<String, DownloadState>()
    private val downloadIdsByRepo = mutableMapOf<String, Long>()
    private val isLoadingMain = mutableStateOf(false)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        apiClient = HuggingFaceApiClient()
        downloader = HuggingFaceDownloader(this)
        downloadRegistry = DownloadRegistry(this)

        updateStorageInfo()
        loadInitialModels()

        setContent {
            MaterialTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = Color.Black
                ) {
                    ModelBrowserScreen(
                        models = mModels,
                        storageInfo = storageInfoState.value,
                        isLoading = isLoadingMain.value,
                        onSearch = { query ->
                            currentSearchQuery = query
                            applyFilter(currentFilter)
                        },
                        onFilterChanged = { filter ->
                            applyFilter(filter)
                        },
                        onLoadMore = { loadMoreModels() },
                        onModelSelect = { handleModelSelect(it) },
                        onDownloadCancel = { onCancelDownload(it) },
                        downloadStates = downloadStates
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        downloadStates.forEach { (repo, state) ->
            if (state == DownloadState.DOWNLOADING) {
                downloadIdsByRepo[repo]?.let { downloader?.cancelDownload(it) }
            }
        }
    }

    private fun updateStorageInfo() {
        lifecycleScope.launch(Dispatchers.IO) {
            val totalSpace = StorageUtils.getTotalInternalMemorySize()
            val availableSpace = StorageUtils.getAvailableInternalMemorySize()

            val info = String.format(
                Locale.getDefault(),
                "Storage: %s Free / %s Total",
                formatFileSize(availableSpace),
                formatFileSize(totalSpace)
            )
            withContext(Dispatchers.Main) {
                storageInfoState.value = info
            }
        }
    }

    private fun loadInitialModels() {
        isLoadingMain.value = true
        currentPage = 1
        canLoadMore = true
        mModels.clear()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val models = apiClient?.searchModels("gguf", 50, currentFilter, "gguf")
                withContext(Dispatchers.Main) {
                    if (models != null) {
                        models.filterNotNull().forEach { mModels.add(it) }
                        canLoadMore = models.size >= 50
                    }
                    isLoadingMain.value = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoadingMain.value = false
                    Toast.makeText(this@ModelBrowserActivity, "Failed to load models", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun loadMoreModels() {
        if (isLoadingMoreModels || !canLoadMore) return
        isLoadingMoreModels = true

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                currentPage++
                val searchParam = if (currentSearchQuery.isNotEmpty()) currentSearchQuery else "gguf"
                val moreModels = apiClient?.searchModels(searchParam, 50, currentFilter, "gguf")
                withContext(Dispatchers.Main) {
                    if (moreModels != null && moreModels.isNotEmpty()) {
                        val existingIds = mModels.mapNotNull { it.id }.toSet()
                        val newModels = moreModels.filterNotNull().filter { !existingIds.contains(it.id) }
                        newModels.forEach { mModels.add(it) }
                        canLoadMore = moreModels.size >= 50
                    } else {
                        canLoadMore = false
                    }
                    isLoadingMoreModels = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoadingMoreModels = false
                    currentPage-- // Revert page on failure
                }
            }
        }
    }

    private fun applyFilter(filter: String) {
        currentFilter = filter
        isLoadingMain.value = true
        currentPage = 1
        canLoadMore = true
        mModels.clear()

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val searchParam = if (currentSearchQuery.isNotEmpty()) currentSearchQuery else "gguf"
                val models = apiClient?.searchModels(searchParam, 50, currentFilter, "gguf")
                withContext(Dispatchers.Main) {
                    if (models != null) {
                        models.filterNotNull().forEach { mModels.add(it) }
                        canLoadMore = models.size >= 50
                    }
                    isLoadingMain.value = false
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    isLoadingMain.value = false
                    Toast.makeText(this@ModelBrowserActivity, "Failed to apply filter", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun handleModelSelect(model: HFModel) {
        if (downloadStates[model.id] == DownloadState.DOWNLOADING || downloadStates[model.id] == DownloadState.COMPLETED) {
            return
        }

        lifecycleScope.launch(Dispatchers.IO) {
            try {
                val files = model.id?.let { apiClient?.getModelFilesWithInfo(it) }
                withContext(Dispatchers.Main) {
                    if (files != null && files.isNotEmpty()) {
                        val ggufFiles = files.filter { it.filename?.endsWith(".gguf", ignoreCase = true) == true }
                        if (ggufFiles.isNotEmpty()) {
                            // Find smallest Q4 or smallest file
                            var selectedFile: HFFileInfo? = null
                            for (file in ggufFiles) {
                                if (file.filename?.contains("q4", ignoreCase = true) == true) {
                                    if (selectedFile == null || file.size < selectedFile.size) {
                                        selectedFile = file
                                    }
                                }
                            }
                            if (selectedFile == null) {
                                selectedFile = ggufFiles.minByOrNull { it.size }
                            }

                            if (selectedFile != null) {
                                startDownload(model, selectedFile.filename)
                            } else {
                                Toast.makeText(this@ModelBrowserActivity, "No suitable GGUF file found", Toast.LENGTH_SHORT).show()
                            }
                        } else {
                            Toast.makeText(this@ModelBrowserActivity, "No GGUF files available", Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        Toast.makeText(this@ModelBrowserActivity, "Could not fetch model files", Toast.LENGTH_SHORT).show()
                    }
                }
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    Toast.makeText(this@ModelBrowserActivity, "Error checking files", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun startDownload(model: HFModel, fileName: String?) {
        if (fileName == null || model.id == null) return
        val repo = model.id!!

        downloadStates[repo] = DownloadState.DOWNLOADING

        val downloadIdHolder = LongArray(1) { -1L }

        downloadIdHolder[0] = downloader!!.downloadModel(repo, fileName,
            object : HuggingFaceDownloader.DownloadProgressListener {
                override fun onProgress(item: `in`.nishantapps.nexusllm.models.DownloadItem?) {
                    // Update progress if we had a state for it
                }

                override fun onComplete(item: `in`.nishantapps.nexusllm.models.DownloadItem?, filePath: String?) {
                    if (item != null) {
                        Handler(Looper.getMainLooper()).post {
                            downloadStates[item.repo ?: ""] = DownloadState.COMPLETED
                            downloadIdsByRepo.remove(item.repo ?: "")

                            downloadRegistry?.registerDownload(item.repo ?: "", item.fileName ?: "", "", 0L)

                            Toast.makeText(this@ModelBrowserActivity, "Download complete: $fileName", Toast.LENGTH_SHORT).show()
                            sendDownloadCompleteNotification(item, item.repo ?: "")
                            updateStorageInfo()
                        }
                    }
                }

                override fun onError(item: `in`.nishantapps.nexusllm.models.DownloadItem?, error: String?) {
                    if (item != null) {
                        Handler(Looper.getMainLooper()).post {
                            if (error?.contains("401") == true) {
                                showAuthorizationDialog(repo, fileName)
                            } else {
                                Toast.makeText(this@ModelBrowserActivity, "Download failed: $error", Toast.LENGTH_LONG).show()
                            }
                            downloadStates.remove(item.repo ?: "")
                            downloadIdsByRepo.remove(item.repo ?: "")
                        }
                    }
                }
            })

        if (downloadIdHolder[0] == -1L) {
            downloadStates.remove(repo)
            Toast.makeText(this, "Unable to start download", Toast.LENGTH_SHORT).show()
            return
        }

        downloadIdsByRepo[repo] = downloadIdHolder[0]
        Toast.makeText(this, "Download started for $fileName", Toast.LENGTH_SHORT).show()
    }

    private fun showAuthorizationDialog(repo: String, fileName: String) {
        val state = "${repo}:${fileName}".replace(":", "%3A")
        val oauthUrl = "https://huggingface.co/oauth/authorize?client_id=75081908-27ef-4b1c-a829-7114c34cebde&redirect_uri=zentithllm://oauth-callback&scope=read-repos&state=$state&response_type=code"
        val intent = Intent(Intent.ACTION_VIEW, android.net.Uri.parse(oauthUrl))
        try {
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "Could not open browser", Toast.LENGTH_SHORT).show()
        }
    }

    private fun formatFileSize(bytes: Long): String {
        if (bytes <= 0) return "0 B"
        val units = arrayOf("B", "KB", "MB", "GB", "TB")
        var digitGroups = (log10(bytes.toDouble()) / log10(1024.0)).toInt()
        digitGroups = min(digitGroups, units.size - 1)
        return String.format(
            Locale.getDefault(),
            "%.1f %s",
            bytes / 1024.0.pow(digitGroups.toDouble()),
            units[digitGroups]
        )
    }

    private fun sendDownloadCompleteNotification(item: `in`.nishantapps.nexusllm.models.DownloadItem, repoId: String) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            val channel = android.app.NotificationChannel(
                "model_downloads",
                "Model Downloads",
                android.app.NotificationManager.IMPORTANCE_DEFAULT
            )
            getSystemService(android.app.NotificationManager::class.java)?.createNotificationChannel(channel)
        }

        val intent = Intent(this, DownloadedModelsActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = android.app.PendingIntent.getActivity(
            this, 0, intent, android.app.PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(this, "model_downloads")
            .setSmallIcon(R.drawable.app_icon)
            .setContentTitle("Download Complete")
            .setContentText("Model ${item.fileName} is ready to use.")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setContentIntent(pendingIntent)
            .setAutoCancel(true)

        try {
            NotificationManagerCompat.from(this).notify(repoId.hashCode(), builder.build())
        } catch (e: SecurityException) {
            Log.e("ModelBrowser", "Notification permission missing", e)
        }
    }

    private fun onCancelDownload(model: HFModel) {
        val repo = model.id ?: return
        val downloadId = downloadIdsByRepo[repo]
        if (downloadId != null) {
            downloader?.cancelDownload(downloadId)
            downloadStates.remove(repo)
            downloadIdsByRepo.remove(repo)
            Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show()
        }
    }
}

object StorageUtils {
    fun getTotalInternalMemorySize(): Long {
        val path = android.os.Environment.getDataDirectory()
        val stat = android.os.StatFs(path.path)
        val blockSize = stat.blockSizeLong
        val totalBlocks = stat.blockCountLong
        return totalBlocks * blockSize
    }

    fun getAvailableInternalMemorySize(): Long {
        val path = android.os.Environment.getDataDirectory()
        val stat = android.os.StatFs(path.path)
        val blockSize = stat.blockSizeLong
        val availableBlocks = stat.availableBlocksLong
        return availableBlocks * blockSize
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelBrowserScreen(
    models: List<HFModel>,
    storageInfo: String,
    isLoading: Boolean,
    onSearch: (String) -> Unit,
    onFilterChanged: (String) -> Unit,
    onLoadMore: () -> Unit,
    onModelSelect: (HFModel) -> Unit,
    onDownloadCancel: (HFModel) -> Unit,
    downloadStates: Map<String, DownloadState>
) {
    var searchQuery by remember { mutableStateOf("") }
    var currentFilter by remember { mutableStateOf("all") }
    val listState = rememberLazyListState()

    val shouldLoadMore by remember {
        derivedStateOf {
            val totalItems = listState.layoutInfo.totalItemsCount
            val lastVisibleItemIndex = listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            totalItems > 0 && lastVisibleItemIndex >= totalItems - 5
        }
    }

    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore && !isLoading) {
            onLoadMore()
        }
    }

    Column(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Text(
            text = "Model Library",
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(16.dp).align(Alignment.CenterHorizontally)
        )

        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.Gray),
            shape = RoundedCornerShape(12.dp)
        ) {
            TextField(
                value = searchQuery,
                onValueChange = {
                    searchQuery = it
                    onSearch(it)
                },
                placeholder = { Text("Search models...", color = Color.LightGray) },
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent,
                    disabledContainerColor = Color.Transparent,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent
                ),
                modifier = Modifier.fillMaxWidth()
            )
        }

        Text(
            text = storageInfo,
            color = Color.LightGray,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 16.dp).align(Alignment.CenterHorizontally)
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("all", "recommended", "small", "medium", "large").forEach { filter ->
                FilterChip(
                    selected = currentFilter == filter,
                    onClick = {
                        currentFilter = filter
                        onFilterChanged(filter)
                    },
                    label = { Text(filter.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }) }
                )
            }
        }

        if (models.isEmpty() && !isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No models found", color = Color.Gray, fontSize = 14.sp)
            }
        } else {
            LazyColumn(state = listState, modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
                items(models) { model ->
                    ModelListItem(
                        model = model,
                        downloadState = downloadStates[model.id] ?: DownloadState.NONE,
                        onSelect = { onModelSelect(model) },
                        onCancel = { onDownloadCancel(model) }
                    )
                }
                if (isLoading) {
                    item {
                        Box(modifier = Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ModelListItem(
    model: HFModel,
    downloadState: DownloadState,
    onSelect: () -> Unit,
    onCancel: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onSelect() },
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(containerColor = Color.DarkGray)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(model.id ?: "Unknown", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                Text("${model.downloads ?: 0} downloads", fontSize = 12.sp, color = Color.LightGray)
            }
            if (downloadState == DownloadState.DOWNLOADING) {
                IconButton(onClick = onCancel) {
                    Icon(painterResource(id = android.R.drawable.ic_menu_close_clear_cancel), contentDescription = "Cancel", tint = Color.White)
                }
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color(0xFFBB86FC))
            } else if (downloadState == DownloadState.COMPLETED) {
                 Icon(painterResource(id = android.R.drawable.checkbox_on_background), contentDescription = "Downloaded", tint = Color(0xFFBB86FC))
            } else {
                Icon(painterResource(id = android.R.drawable.ic_menu_add), contentDescription = "Download", tint = Color.White)
            }
        }
    }
}
INNER_EOF

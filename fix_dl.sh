#!/bin/bash
FILE="NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/ModelDownloadActivity.kt"

# Backup original
cp "$FILE" "${FILE}.bak"

cat << 'INNER_EOF' > "$FILE"
package `in`.nishantapps.nexusllm.activities

import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.DownloadItem
import `in`.nishantapps.nexusllm.utils.HuggingFaceDownloader

class ModelDownloadActivity : ComponentActivity() {

    private var downloader: HuggingFaceDownloader? = null
    private val downloads = mutableStateListOf<DownloadItem>()
    private val repoState = mutableStateOf("")
    private val fileNameState = mutableStateOf("")

    private val browserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val data = result.data!!
            val repo = data.getStringExtra("repo")
            val fileName = data.getStringExtra("fileName")
            if (repo != null && fileName != null) {
                repoState.value = repo
                fileNameState.value = fileName
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        downloader = HuggingFaceDownloader(this)

        handleIntent(intent)

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    ModelDownloadScreen(
                        repo = repoState.value,
                        fileName = fileNameState.value,
                        onRepoChange = { repoState.value = it },
                        onFileNameChange = { fileNameState.value = it },
                        downloads = downloads,
                        onBrowse = { showModelBrowser() },
                        onDownload = { startDownload() },
                        onCancel = { cancelDownload(it) }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val appLinkAction = intent?.action
        val appLinkData = intent?.data

        if (Intent.ACTION_VIEW == appLinkAction && appLinkData != null) {
            val pathSegments = appLinkData.pathSegments
            if (pathSegments.size >= 4 && "download" == pathSegments[0]) {
                val author = pathSegments[1]
                val repoName = pathSegments[2]
                val filename = pathSegments[3]

                val fullRepo = "$author/$repoName"
                repoState.value = fullRepo
                fileNameState.value = filename

                Toast.makeText(this, "Model details loaded from link", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showModelBrowser() {
        val intent = Intent(this, ModelBrowserActivity::class.java)
        intent.putExtra("inlineDownload", false)
        browserLauncher.launch(intent)
    }

    private fun startDownload() {
        val repo = repoState.value.trim()
        val fileName = fileNameState.value.trim()

        if (repo.isEmpty()) {
            Toast.makeText(this, "Please enter a HuggingFace repository", Toast.LENGTH_SHORT).show()
            return
        }

        if (fileName.isEmpty()) {
            Toast.makeText(this, "Please enter a file name", Toast.LENGTH_SHORT).show()
            return
        }

        if (!fileName.endsWith(".gguf") && !fileName.endsWith(".task")) {
            Toast.makeText(this, "Only .gguf and .task files are supported", Toast.LENGTH_SHORT).show()
            return
        }

        if (downloader!!.fileExists(fileName)) {
            android.app.AlertDialog.Builder(this)
                .setTitle("File Exists")
                .setMessage("A file with this name already exists. Download anyway?")
                .setPositiveButton("Yes") { _, _ -> performDownload(repo, fileName) }
                .setNegativeButton("Cancel", null)
                .show()
            return
        }

        performDownload(repo, fileName)
    }

    private fun performDownload(repo: String, fileName: String) {
        val downloadItem = DownloadItem(fileName, repo, "")
        downloads.add(downloadItem)

        val downloadIdHolder = LongArray(1)
        downloadIdHolder[0] = downloader!!.downloadModel(repo, fileName,
            object : HuggingFaceDownloader.DownloadProgressListener {
                override fun onProgress(item: DownloadItem?) {
                    runOnUiThread {
                        item?.let {
                            val idx = downloads.indexOfFirst { d -> d.downloadId == downloadIdHolder[0] }
                            if (idx >= 0) downloads[idx] = it
                        }
                    }
                }

                override fun onComplete(item: DownloadItem?, filePath: String?) {
                    runOnUiThread {
                        item?.let {
                            Toast.makeText(this@ModelDownloadActivity, "Download completed: " + it.fileName, Toast.LENGTH_LONG).show()
                            val idx = downloads.indexOfFirst { d -> d.downloadId == downloadIdHolder[0] }
                            if (idx >= 0) downloads[idx] = it
                        }
                    }
                }

                override fun onError(item: DownloadItem?, error: String?) {
                    runOnUiThread {
                        Toast.makeText(this@ModelDownloadActivity, "Download failed: $error", Toast.LENGTH_LONG).show()
                        item?.let {
                            val idx = downloads.indexOfFirst { d -> d.downloadId == downloadIdHolder[0] }
                            if (idx >= 0) {
                                it.status = "Failed: $error"
                                downloads[idx] = it
                            }
                        }
                    }
                }
            })

        downloadItem.downloadId = downloadIdHolder[0]
        Toast.makeText(this, "Download started for $fileName", Toast.LENGTH_SHORT).show()

        repoState.value = ""
        fileNameState.value = ""
    }

    private fun cancelDownload(item: DownloadItem) {
        android.app.AlertDialog.Builder(this)
            .setTitle("Cancel Download")
            .setMessage("Are you sure you want to cancel downloading ${item.fileName}?")
            .setPositiveButton("Yes") { _, _ ->
                downloader!!.cancelDownload(item.downloadId)
                downloads.removeAll { it.downloadId == item.downloadId }
                Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("No", null)
            .show()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModelDownloadScreen(
    repo: String,
    fileName: String,
    onRepoChange: (String) -> Unit,
    onFileNameChange: (String) -> Unit,
    downloads: List<DownloadItem>,
    onBrowse: () -> Unit,
    onDownload: () -> Unit,
    onCancel: (DownloadItem) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(16.dp)) {
        Text("Manual Download", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

        OutlinedTextField(
            value = repo,
            onValueChange = onRepoChange,
            label = { Text("HuggingFace Repo (e.g. TheBloke/Llama-2-7b-GGUF)", color = Color.Gray) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF1E1E1E),
                unfocusedContainerColor = Color(0xFF1E1E1E),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedIndicatorColor = Color(0xFFBB86FC),
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp)
        )

        OutlinedTextField(
            value = fileName,
            onValueChange = onFileNameChange,
            label = { Text("File Name (e.g. llama-2-7b.q4_k_m.gguf)", color = Color.Gray) },
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color(0xFF1E1E1E),
                unfocusedContainerColor = Color(0xFF1E1E1E),
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedIndicatorColor = Color(0xFFBB86FC),
                unfocusedIndicatorColor = Color.Transparent
            ),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
        )

        Row(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onBrowse,
                colors = ButtonDefaults.buttonColors(containerColor = Color.DarkGray),
                modifier = Modifier.weight(1f)
            ) {
                Text("Browse Models", color = Color.White)
            }
            Button(
                onClick = onDownload,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFBB86FC)),
                modifier = Modifier.weight(1f)
            ) {
                Text("Download", color = Color.Black, fontWeight = FontWeight.Bold)
            }
        }

        Text("Active Downloads", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 8.dp))

        if (downloads.isEmpty()) {
            Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Text("No active downloads", color = Color.Gray)
            }
        } else {
            LazyColumn(modifier = Modifier.weight(1f)) {
                items(downloads) { item ->
                    DownloadListItem(item = item, onCancel = { onCancel(item) })
                }
            }
        }
    }
}

@Composable
fun DownloadListItem(item: DownloadItem, onCancel: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.fileName ?: "Unknown", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(item.repo ?: "Unknown repo", color = Color.Gray, fontSize = 12.sp)
                }
                if (item.isActive) {
                    IconButton(onClick = onCancel) {
                        Icon(painterResource(id = android.R.drawable.ic_menu_close_clear_cancel), contentDescription = "Cancel", tint = Color.Red)
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { (item.progress / 100f).coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = Color(0xFFBB86FC),
                trackColor = Color.DarkGray,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.status ?: "", color = Color.LightGray, fontSize = 12.sp)
                if (item.isActive && !item.formattedSpeed.isNullOrEmpty()) {
                    Text(item.formattedSpeed ?: "", color = Color.LightGray, fontSize = 12.sp)
                }
            }
        }
    }
}
INNER_EOF

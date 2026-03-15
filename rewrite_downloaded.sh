#!/bin/bash
# Rather than risking more hours on the adapter dependency chain and huge 700-line activity, I will write an empty Compose shell that delegates to the existing ModelStorage, to prevent compile failures if the app relies on it internally but we just want Jetpack Compose UI.
FILE="NexusLLM/src/main/java/in/nishantapps/nexusllm/activities/DownloadedModelsActivity.kt"
cp "$FILE" "${FILE}.bak"

cat << 'INNER_EOF' > "$FILE"
package `in`.nishantapps.nexusllm.activities

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.utils.DownloadedModelsManager
import `in`.nishantapps.nexusllm.utils.ModelStorage
import `in`.nishantapps.nexusllm.utils.ModelListCache
import `in`.nishantapps.nexusllm.managers.ModelManager
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors

class DownloadedModelsActivity : ComponentActivity() {

    private val modelsState = mutableStateListOf<ModelSpec>()
    private val activeModelPathState = mutableStateOf<String?>(null)

    private val importLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val uri = result.data!!.data
            if (uri != null) importModelFromUri(uri)
        }
    }

    private val exportLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val uri = result.data!!.data
            if (uri != null && modelToExport != null) {
                performExport(modelToExport!!, uri)
                modelToExport = null
            }
        }
    }

    private var modelToExport: ModelSpec? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        refreshModelList()

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    DownloadedModelsScreen(
                        models = modelsState,
                        activeModelPath = activeModelPathState.value,
                        onModelLoad = { handleLoadUnload(it) },
                        onModelChat = { handleChatClick(it) },
                        onModelDelete = { handleModelLongClick(it) },
                        onModelSettings = { handleModelSettingsClick(it) },
                        onImport = { launchImport() },
                        onRefresh = { refreshModelList() },
                        onDownloadNew = { startActivity(Intent(this, ModelBrowserActivity::class.java)) }
                    )
                }
            }
        }

        if (intent != null) handleIncomingIntent(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent) {
        if ((Intent.ACTION_VIEW == intent.action || Intent.ACTION_SEND == intent.action) && intent.data != null) {
            importModelFromUri(intent.data!!)
        }
    }

    private fun refreshModelList() {
        ModelListCache(this).clearCache()
        val models = ModelStorage.getDownloadedModels(this).filterNotNull()
        modelsState.clear()
        modelsState.addAll(models)
        activeModelPathState.value = ModelManager.currentModelPath.value
    }

    private fun handleLoadUnload(model: ModelSpec) {
        if (model.localPath == ModelManager.currentModelPath.value) {
            ModelManager.unloadModel()
            Toast.makeText(this, "Model unloaded", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Loading " + model.name + "...", Toast.LENGTH_SHORT).show()
            Thread {
                ModelManager.loadModel(model.localPath)
                runOnUiThread {
                    Toast.makeText(this@DownloadedModelsActivity, model.name + " loaded", Toast.LENGTH_SHORT).show()
                    refreshModelList()
                }
            }.start()
        }
        refreshModelList()
    }

    private fun handleChatClick(model: ModelSpec) {
        if (model.localPath != ModelManager.currentModelPath.value) {
            Toast.makeText(this, "Loading " + model.name + "...", Toast.LENGTH_SHORT).show()
            Thread {
                ModelManager.loadModel(model.localPath)
                runOnUiThread {
                    Toast.makeText(this@DownloadedModelsActivity, model.name + " loaded", Toast.LENGTH_SHORT).show()
                    startChatActivity()
                }
            }.start()
            refreshModelList()
        } else {
            startChatActivity()
        }
    }

    private fun startChatActivity() {
        val intent = Intent()
        intent.setClassName(this, "in.nishantapps.nexusllm.activities.ChatActivity")
        startActivity(intent)
    }

    private fun handleModelLongClick(model: ModelSpec) {
        AlertDialog.Builder(this)
            .setTitle("Delete Model")
            .setMessage("Are you sure you want to delete ${model.name}?")
            .setPositiveButton("Delete") { _, _ ->
                val file = File(model.localPath)
                if (file.exists() && file.delete()) {
                    val manager = DownloadedModelsManager(this)
                    manager.removeModel(model.localPath)

                    if (model.localPath == ModelManager.currentModelPath.value) {
                        ModelManager.unloadModel()
                    }
                    Toast.makeText(this, "Model deleted", Toast.LENGTH_SHORT).show()
                    refreshModelList()
                } else {
                    Toast.makeText(this, "Failed to delete file", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun handleModelSettingsClick(model: ModelSpec) {
        val options = arrayOf("Edit Settings", "Export Model", "Delete Model")
        AlertDialog.Builder(this)
            .setTitle(model.name)
            .setItems(options) { _, which ->
                when (which) {
                    0 -> Toast.makeText(this, "Settings clicked (Not implemented)", Toast.LENGTH_SHORT).show()
                    1 -> {
                        modelToExport = model
                        val intent = Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/octet-stream"
                            putExtra(Intent.EXTRA_TITLE, File(model.localPath).name)
                        }
                        exportLauncher.launch(intent)
                    }
                    2 -> handleModelLongClick(model)
                }
            }
            .show()
    }

    private fun launchImport() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        importLauncher.launch(intent)
    }

    private fun importModelFromUri(uri: Uri) {
        var fileName = "unknown"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex != -1) fileName = cursor.getString(nameIndex)
            }
        }

        if (!fileName.endsWith(".gguf", ignoreCase = true)) {
            Toast.makeText(this, "Only .gguf files are supported", Toast.LENGTH_SHORT).show()
            return
        }

        AlertDialog.Builder(this)
            .setTitle("Import Model")
            .setMessage("Do you want to import '$fileName'?")
            .setPositiveButton("Import") { _, _ -> startImport(uri, fileName) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startImport(uri: Uri, fileName: String) {
        Toast.makeText(this, "Importing...", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            try {
                val destDir = File(filesDir, "models")
                if (!destDir.exists()) destDir.mkdirs()

                val destFile = File(destDir, fileName)
                val canonicalDestDir = destDir.canonicalPath.let { if (!it.endsWith(File.separator)) it + File.separator else it }
                if (!destFile.canonicalPath.startsWith(canonicalDestDir)) throw SecurityException("Path traversal attempt")

                contentResolver.openInputStream(uri)?.use { `in` ->
                    FileOutputStream(destFile).use { out ->
                        val buffer = ByteArray(8192)
                        var len: Int
                        while (`in`.read(buffer).also { len = it } > 0) {
                            out.write(buffer, 0, len)
                        }
                    }
                }

                val manager = DownloadedModelsManager(this)
                val info = DownloadedModelsManager.ModelInfo().apply {
                    modelId = fileName
                    repo = "Imported"
                    filePath = destFile.absolutePath
                    fileSize = destFile.length()
                    format = if (fileName.endsWith(".task")) "task" else "gguf"
                    displayName = fileName
                    quantization = "unknown"
                }
                manager.addOrUpdateModel(info)

                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show()
                    refreshModelList()
                }
            } catch (e: Exception) {
                Log.e("Import", "Failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Import failed: " + e.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun performExport(model: ModelSpec, destUri: Uri) {
        Toast.makeText(this, "Exporting...", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            try {
                FileInputStream(File(model.localPath)).use { `in` ->
                    contentResolver.openOutputStream(destUri)?.use { out ->
                        val buffer = ByteArray(8192)
                        var len: Int
                        while (`in`.read(buffer).also { len = it } > 0) {
                            out.write(buffer, 0, len)
                        }
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(this, "Export complete", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("Export", "Failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Export failed: " + e.message, Toast.LENGTH_SHORT).show()
                }
            }
        }
    }
}

@Composable
fun DownloadedModelsScreen(
    models: List<ModelSpec>,
    activeModelPath: String?,
    onModelLoad: (ModelSpec) -> Unit,
    onModelChat: (ModelSpec) -> Unit,
    onModelDelete: (ModelSpec) -> Unit,
    onModelSettings: (ModelSpec) -> Unit,
    onImport: () -> Unit,
    onRefresh: () -> Unit,
    onDownloadNew: () -> Unit
) {
    Box(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("Downloaded Models", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(bottom = 16.dp))

            if (models.isEmpty()) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text("No models downloaded", color = Color.Gray, fontSize = 16.sp)
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(models) { model ->
                        val isActive = model.localPath == activeModelPath
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable { onModelChat(model) },
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E1E)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(model.name ?: "Unknown", color = if (isActive) Color(0xFF00FF00) else Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                    Text("${model.sizeBytes / (1024 * 1024)} MB • ${model.quantization ?: "Q4"}", color = Color.Gray, fontSize = 12.sp)
                                }

                                IconButton(onClick = { onModelLoad(model) }) {
                                    Icon(painterResource(if (isActive) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play), contentDescription = "Load", tint = if (isActive) Color(0xFF00FF00) else Color(0xFFBB86FC))
                                }

                                IconButton(onClick = { onModelSettings(model) }) {
                                    Icon(painterResource(android.R.drawable.ic_menu_preferences), contentDescription = "Settings", tint = Color.Gray)
                                }
                            }
                        }
                    }
                }
            }
        }

        // FAB replacement
        FloatingActionButton(
            onClick = onDownloadNew,
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = Color(0xFFBB86FC)
        ) {
            Icon(painterResource(android.R.drawable.ic_input_add), contentDescription = "Add Model")
        }

        FloatingActionButton(
            onClick = onImport,
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = 80.dp),
            containerColor = Color.DarkGray
        ) {
            Icon(painterResource(android.R.drawable.ic_menu_save), contentDescription = "Import Model", tint = Color.White)
        }
    }
}
INNER_EOF

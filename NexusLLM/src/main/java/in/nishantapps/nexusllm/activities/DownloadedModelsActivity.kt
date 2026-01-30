package `in`.nishantapps.nexusllm.activities

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ObjectAnimator
import android.content.Context
import android.content.DialogInterface
import android.content.Intent
import android.graphics.drawable.Drawable
import android.graphics.drawable.RotateDrawable
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.util.Log
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.ActivityResult
import androidx.activity.result.ActivityResultCallback
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.view.OnApplyWindowInsetsListener
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.play.core.splitcompat.SplitCompat
import com.google.android.play.core.splitinstall.SplitInstallManager
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.adapters.DownloadedModelsAdapter
import `in`.nishantapps.nexusllm.models.ModelSpec
import `in`.nishantapps.nexusllm.storage.ModelListCache
import `in`.nishantapps.nexusllm.storage.ModelStorage
import `in`.nishantapps.nexusllm.utils.DownloadedModelsManager
import `in`.nishantapps.nexusllm.utils.SecurityUtils
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors

class DownloadedModelsActivity : AppCompatActivity() {
    private var splitInstallManager: SplitInstallManager? = null

    override fun attachBaseContext(base: Context) {
        super.attachBaseContext(base)
        SplitCompat.installActivity(this)
    }

    private var exportLauncher: ActivityResultLauncher<Intent>? = null
    private var modelToExport: ModelSpec? = null

    // ---- UI ----
    private var fabMain: FloatingActionButton? = null
    private var fabDownload: FloatingActionButton? = null
    private var fabRefresh: FloatingActionButton? = null
    private var fabDownloadLabel: TextView? = null
    private var fabRefreshLabel: TextView? = null
    private var fabOverlay: View? = null
    private var isFabMenuOpen = false
    private var originalFabIcon: Drawable? = null

    private var adapter: DownloadedModelsAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        this.enableEdgeToEdge()
        setContentView(R.layout.activity_downloaded_models)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById<View>(R.id.main)
        ) { v: View?, insets: WindowInsetsCompat? ->
            val systemBars = insets!!.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v!!.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }

        exportLauncher = registerForActivityResult<Intent, ActivityResult>(
            StartActivityForResult()
        ) { result: ActivityResult? ->
            if (result!!.resultCode == RESULT_OK && result.data != null) {
                val uri = result.data!!.getData()
                if (uri != null && modelToExport != null) {
                    performExport(modelToExport!!, uri)
                }
            }
        }

        handleIncomingIntent(getIntent())

        splitInstallManager = SplitInstallManagerFactory.create(this)

        val recyclerView = findViewById<RecyclerView>(R.id.downloaded_models_recycler)
        recyclerView.setLayoutManager(LinearLayoutManager(this))

        val models = ModelStorage.getDownloadedModels(this).filterNotNull().toMutableList()

        adapter = DownloadedModelsAdapter(
            models,
            { model: ModelSpec? ->
                this.handleModelClick(
                    model!!
                )
            },
            { model: ModelSpec? -> this.handleModelLongClick(model!!) })
        recyclerView.setAdapter(adapter)

        initializeFabMenu()
    }

    // ----------------------------------------------------
    // Dynamic Feature handling
    // ----------------------------------------------------
    private fun handleModelClick(model: ModelSpec) {
        val intent = Intent(this@DownloadedModelsActivity, ChatActivity::class.java)
        intent.putExtra(
            "model_name",
            if (model.modelName != null) model.modelName else model.modelId
        )
        intent.putExtra("model_id", model.modelId)
        intent.putExtra("model_local_path", model.localPath)
        startActivity(intent)
    }

    private fun handleModelLongClick(model: ModelSpec) {
        AlertDialog.Builder(this)
            .setTitle("Model Options")
            .setItems(
                arrayOf<String>("Export Model")
            ) { dialog: DialogInterface?, which: Int ->
                if (which == 0) {
                    modelToExport = model
                    val intent = Intent(Intent.ACTION_CREATE_DOCUMENT)
                    intent.addCategory(Intent.CATEGORY_OPENABLE)
                    intent.setType("application/octet-stream")
                    intent.putExtra(Intent.EXTRA_TITLE, File(model.localPath!!).getName())
                    exportLauncher!!.launch(intent)
                }
            }
            .show()
    }

    private fun performExport(model: ModelSpec, destUri: Uri) {
        Toast.makeText(this, "Exporting...", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            try {
                FileInputStream(File(model.localPath!!)).use { `in` ->
                    getContentResolver().openOutputStream(destUri).use { out ->
                        val buffer = ByteArray(8192)
                        var len: Int
                        while ((`in`.read(buffer).also { len = it }) > 0) {
                            out!!.write(buffer, 0, len)
                        }
                        Handler(Looper.getMainLooper()).post {
                            Toast.makeText(
                                this,
                                "Export complete",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    }
                }
            } catch (e: Exception) {
                Log.e("Export", "Failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        this,
                        "Export failed: " + e.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    private fun handleIncomingIntent(intent: Intent) {
        if ((Intent.ACTION_VIEW == intent.getAction() || Intent.ACTION_SEND == intent.getAction()) && intent.getData() != null) {
            importModelFromUri(intent.getData()!!)
        }
    }

    private fun importModelFromUri(uri: Uri) {
        AlertDialog.Builder(this)
            .setTitle("Import Model")
            .setMessage("Do you want to import this file as a model?")
            .setPositiveButton(
                "Import"
            ) { d: DialogInterface?, w: Int -> startImport(uri) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun startImport(uri: Uri) {
        Toast.makeText(this, "Importing...", Toast.LENGTH_SHORT).show()
        Executors.newSingleThreadExecutor().execute {
            try {
                var fileName = "imported_model.gguf"
                getContentResolver().query(uri, null, null, null, null).use { cursor ->
                    if (cursor != null && cursor.moveToFirst()) {
                        val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (nameIndex != -1) fileName = cursor.getString(nameIndex)
                    }
                }
                val destDir = File(getFilesDir(), "models")
                if (!destDir.exists()) destDir.mkdirs()

                val safeFileName = SecurityUtils.sanitizeFilename(fileName)
                val destFile = File(destDir, safeFileName)

                if (!SecurityUtils.validateFileDestination(destFile, destDir)) {
                    throw SecurityException("Invalid file destination")
                }

                getContentResolver().openInputStream(uri).use { `in` ->
                    FileOutputStream(destFile).use { out ->
                        val buffer = ByteArray(8192)
                        var len: Int
                        while ((`in`!!.read(buffer).also { len = it }) > 0) {
                            out.write(buffer, 0, len)
                        }
                    }
                }
                val manager = DownloadedModelsManager(this)
                val info = DownloadedModelsManager.ModelInfo()
                info.modelId = fileName
                info.repo = "Imported"
                info.filePath = destFile.getAbsolutePath()
                info.fileSize = destFile.length()
                info.format = if (fileName.endsWith(".task")) "task" else "gguf"
                info.displayName = fileName
                info.quantization = "unknown"
                manager.addOrUpdateModel(info)

                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show()
                    refreshModelList()
                }
            } catch (e: Exception) {
                Log.e("Import", "Failed", e)
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(
                        this,
                        "Import failed: " + e.message,
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }


    // ----------------------------------------------------
    // FAB UI (unchanged logic, just cleaned)
    // ----------------------------------------------------
    private fun initializeFabMenu() {
        fabMain = findViewById<FloatingActionButton>(R.id.fab_main)
        fabDownload = findViewById<FloatingActionButton>(R.id.fab_download)
        fabRefresh = findViewById<FloatingActionButton>(R.id.fab_refresh)
        fabDownloadLabel = findViewById<TextView>(R.id.fab_download_label)
        fabRefreshLabel = findViewById<TextView>(R.id.fab_refresh_label)
        fabOverlay = findViewById<View>(R.id.fab_overlay)

        originalFabIcon = fabMain!!.getDrawable()

        fabMain!!.setOnClickListener { v: View? -> toggleFabMenu() }
        fabOverlay!!.setOnClickListener { v: View? -> closeFabMenu() }

        fabDownload!!.setOnClickListener { v: View? ->
            closeFabMenu()
            startActivity(Intent(this, ModelBrowserActivity::class.java))
        }

        fabRefresh!!.setOnClickListener { v: View? ->
            refreshModelList()
            closeFabMenu()
        }
    }

    private fun toggleFabMenu() {
        if (isFabMenuOpen) closeFabMenu()
        else openFabMenu()
    }

    private fun openFabMenu() {
        isFabMenuOpen = true
        fabOverlay!!.setVisibility(View.VISIBLE)
        fabDownload!!.setVisibility(View.VISIBLE)
        fabDownloadLabel!!.setVisibility(View.VISIBLE)
        fabRefresh!!.setVisibility(View.VISIBLE)
        fabRefreshLabel!!.setVisibility(View.VISIBLE)

        rotateFabIconForward()
    }

    private fun closeFabMenu() {
        isFabMenuOpen = false
        rotateFabIconBack()
        fabOverlay!!.setVisibility(View.GONE)
    }

    private fun rotateFabIconForward() {
        val rotate = AppCompatResources.getDrawable(this, R.drawable.fab_main_rotate)
        if (rotate == null) return
        fabMain!!.setImageDrawable(rotate)
        ObjectAnimator.ofInt(rotate, "level", 0, 10000).setDuration(200).start()
    }

    private fun rotateFabIconBack() {
        val current = fabMain!!.getDrawable()
        if (current is RotateDrawable) {
            val anim =
                ObjectAnimator.ofInt(current, "level", 10000, 0)
            anim.setDuration(200)
            anim.addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    fabMain!!.setImageDrawable(originalFabIcon)
                }
            })
            anim.start()
        } else {
            fabMain!!.setImageDrawable(originalFabIcon)
        }
    }

    private fun refreshModelList() {
        ModelListCache(this).clearCache()
        val models = ModelStorage.getDownloadedModels(this).filterNotNull().toMutableList()
        adapter = DownloadedModelsAdapter(
            models,
            { model: ModelSpec? ->
                this.handleModelClick(
                    model!!
                )
            },
            { model: ModelSpec? -> this.handleModelLongClick(model!!) })
        val recyclerView = findViewById<RecyclerView>(R.id.downloaded_models_recycler)
        recyclerView.setAdapter(adapter)
    }

    companion object {
        // ---- Dynamic Feature ----
        private const val LLAMA_MODULE = "llama_feature"
        private const val CHAT_ACTIVITY =
            "in.nishantapps.llama_feature.activities.LlamaChatActivity"
    }
}

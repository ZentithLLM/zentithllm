package `in`.nishantapps.nexusllm.activities

import android.app.AlertDialog
import android.content.DialogInterface
import android.content.Intent
import android.os.Bundle
import android.text.TextUtils
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.adapters.DownloadAdapter
import `in`.nishantapps.nexusllm.models.DownloadItem
import `in`.nishantapps.nexusllm.utils.HuggingFaceDownloader

class ModelDownloadActivity : AppCompatActivity(), DownloadAdapter.OnDownloadActionListener {
    private val browserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK && result.data != null) {
            val data = result.data!!
            val repo = data.getStringExtra("repo")
            val fileName = data.getStringExtra("fileName")
            if (repo != null && fileName != null) {
                repoInput!!.setText(repo)
                fileNameInput!!.setText(fileName)
            }
        }
    }

    private var repoInput: TextInputEditText? = null
    private var fileNameInput: TextInputEditText? = null
    private var btnBrowseFiles: MaterialButton? = null
    private var btnDownload: MaterialButton? = null
    private var downloadsRecycler: RecyclerView? = null
    private var emptyStateText: TextView? = null

    private var downloader: HuggingFaceDownloader? = null
    private var adapter: DownloadAdapter? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_model_download)

        initializeViews()
        setupRecyclerView()
        setupListeners()

        downloader = HuggingFaceDownloader(this)
        handleIntent(intent)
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
            // URL format: /download/{author}/{repo}/{filename}
            // pathSegments: ["download", "author", "repo", "filename", ...]
            if (pathSegments.size >= 4 && "download" == pathSegments[0]) {
                val author = pathSegments[1]
                val repoName = pathSegments[2]
                val filename = pathSegments[3]

                // Reconstruct repo string
                val fullRepo = "$author/$repoName"

                repoInput?.setText(fullRepo)
                fileNameInput?.setText(filename)

                // If we have valid data, maybe we want to inform the user
                 Toast.makeText(this, "Model details loaded from link", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun initializeViews() {
        repoInput = findViewById<TextInputEditText>(R.id.model_repo_input)
        fileNameInput = findViewById<TextInputEditText>(R.id.file_name_input)
        btnBrowseFiles = findViewById<MaterialButton>(R.id.btn_browse_files)
        btnDownload = findViewById<MaterialButton>(R.id.btn_download)
        downloadsRecycler = findViewById<RecyclerView>(R.id.downloads_recycler)
        emptyStateText = findViewById<TextView>(R.id.empty_state_text)
    }

    private fun setupRecyclerView() {
        adapter = DownloadAdapter(this)
        downloadsRecycler!!.setLayoutManager(LinearLayoutManager(this))
        downloadsRecycler!!.setAdapter(adapter)

        updateEmptyState()
    }

    private fun setupListeners() {
        btnBrowseFiles!!.setOnClickListener { showModelBrowser() }
        btnDownload!!.setOnClickListener { startDownload() }
    }

    private fun showModelBrowser() {
        val intent = Intent(this, ModelBrowserActivity::class.java)
        intent.putExtra("inlineDownload", false)
        browserLauncher.launch(intent)
    }

    private fun startDownload() {
        val repo = if (repoInput!!.getText() != null) repoInput!!.getText().toString()
            .trim { it <= ' ' } else ""
        val fileName = if (fileNameInput!!.getText() != null) fileNameInput!!.getText().toString()
            .trim { it <= ' ' } else ""

        // Validate inputs
        if (TextUtils.isEmpty(repo)) {
            Toast.makeText(this, "Please enter a HuggingFace repository", Toast.LENGTH_SHORT).show()
            return
        }

        if (TextUtils.isEmpty(fileName)) {
            Toast.makeText(this, "Please enter a file name", Toast.LENGTH_SHORT).show()
            return
        }

        // Validate file extension
        if (!fileName.endsWith(".gguf") && !fileName.endsWith(".task")) {
            Toast.makeText(this, "Only .gguf and .task files are supported", Toast.LENGTH_SHORT)
                .show()
            return
        }

        // Check if file already exists
        if (downloader!!.fileExists(fileName)) {
            AlertDialog.Builder(this)
                .setTitle("File Exists")
                .setMessage("A file with this name already exists. Download anyway?")
                .setPositiveButton(
                    "Yes",
                    { dialog: DialogInterface?, which: Int ->
                        performDownload(
                            repo,
                            fileName
                        )
                    })
                .setNegativeButton("Cancel", null)
                .show()
            return
        }

        performDownload(repo, fileName)
    }

    private fun performDownload(repo: String?, fileName: String?) {
        // Create download item
        val downloadItem = DownloadItem(fileName, repo, "")

        // Add to adapter
        adapter?.addDownload(downloadItem)
        updateEmptyState()

        // Start download - using array to allow modification in inner class
        val downloadIdHolder = LongArray(1)
        downloadIdHolder[0] = downloader!!.downloadModel(
            repo,
            fileName,
            object : HuggingFaceDownloader.DownloadProgressListener {
                override fun onProgress(item: DownloadItem?) {
                    runOnUiThread {
                        if (item != null) {
                            val position = adapter?.findDownloadPosition(downloadIdHolder[0]) ?: -1
                            if (position >= 0) {
                                adapter?.updateDownload(position, item)
                            }
                        }
                    }
                }

                override fun onComplete(item: DownloadItem?, filePath: String?) {
                    runOnUiThread {
                        if (item != null) {
                            Toast.makeText(
                                this@ModelDownloadActivity,
                                "Download completed: " + item.fileName, Toast.LENGTH_LONG
                            ).show()
                            // Update final state
                            val position = adapter?.findDownloadPosition(downloadIdHolder[0]) ?: -1
                            if (position >= 0) {
                                adapter?.updateDownload(position, item)
                            }
                        }
                    }
                }

                override fun onError(item: DownloadItem?, error: String?) {
                    runOnUiThread {
                        Toast.makeText(
                            this@ModelDownloadActivity,
                            "Download failed: " + error, Toast.LENGTH_LONG
                        ).show()
                        if (item != null) {
                            val position = adapter?.findDownloadPosition(downloadIdHolder[0]) ?: -1
                            if (position >= 0) {
                                item.status = "Failed: " + error
                                adapter?.updateDownload(position, item)
                            }
                        }
                    }
                }
            })

        downloadItem.downloadId = downloadIdHolder[0]

        Toast.makeText(this, "Download started for " + fileName, Toast.LENGTH_SHORT).show()


        // Clear inputs
        repoInput!!.setText("")
        fileNameInput!!.setText("")
    }

    override fun onCancelDownload(item: DownloadItem?) {
        if (item == null) return
        AlertDialog.Builder(this)
            .setTitle("Cancel Download")
            .setMessage("Are you sure you want to cancel downloading " + item.fileName + "?")
            .setPositiveButton(
                "Yes",
                { dialog: DialogInterface?, which: Int ->
                    downloader!!.cancelDownload(item.downloadId)
                    val position = adapter?.findDownloadPosition(item.downloadId) ?: -1
                    if (position >= 0) {
                        adapter?.removeDownload(position)
                        updateEmptyState()
                    }
                    Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show()
                })
            .setNegativeButton("No", null)
            .show()
    }

    private fun updateEmptyState() {
        if (adapter?.getItemCount() == 0) {
            emptyStateText!!.setVisibility(View.VISIBLE)
            downloadsRecycler!!.setVisibility(View.GONE)
        } else {
            emptyStateText!!.setVisibility(View.GONE)
            downloadsRecycler!!.setVisibility(View.VISIBLE)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        // Downloads will continue in background via DownloadManager
    }

    companion object {
    }
}

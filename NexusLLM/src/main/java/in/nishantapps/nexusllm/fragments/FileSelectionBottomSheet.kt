package `in`.nishantapps.nexusllm.fragments

import android.Manifest
import android.app.ActivityManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.bottomsheet.BottomSheetDialogFragment
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.adapters.FileSelectionAdapter
import `in`.nishantapps.nexusllm.adapters.FileSelectionAdapter.OnFileSelectedListener
import `in`.nishantapps.nexusllm.models.HFFileInfo
import `in`.nishantapps.nexusllm.services.ModelDownloadService
import `in`.nishantapps.nexusllm.utils.DownloadRegistry
import java.util.Locale

class FileSelectionBottomSheet : BottomSheetDialogFragment(), OnFileSelectedListener {
    private var filesRecycler: RecyclerView? = null
    private var adapter: FileSelectionAdapter? = null
    private var callback: OnFileSelectedCallback? = null
    private var repoId: String? = null
    private var downloadProgressReceiver: BroadcastReceiver? = null
    private var downloadIds: MutableMap<String?, Long?>? = null
    private var pendingDownloadFileName: String? = null

    private val requestPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            pendingDownloadFileName?.let { startDownload(it) }
        } else {
            Toast.makeText(requireContext(), "Notification permission is recommended for downloads", Toast.LENGTH_SHORT).show()
            pendingDownloadFileName?.let { startDownload(it) }
        }
        pendingDownloadFileName = null
    }

    fun interface OnFileSelectedCallback {
        fun onFileSelected(fileName: String?)
    }

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.bottom_sheet_file_selection, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        filesRecycler = view.findViewById<RecyclerView>(R.id.files_recycler)
        filesRecycler!!.setLayoutManager(LinearLayoutManager(requireContext()))

        adapter = FileSelectionAdapter(this)
        filesRecycler!!.setAdapter(adapter)
        downloadIds = HashMap<String?, Long?>()

        // Get files and repo from arguments
        val args = getArguments()
        if (args != null) {
            repoId = args.getString("repoId")
            val files: MutableList<String>? = args.getStringArrayList("files")
            val hasDetailedInfo = args.getBoolean("hasDetailedInfo", false)

            if (files != null) {
                val fileInfos: MutableList<FileSelectionAdapter.FileInfo> =
                    ArrayList<FileSelectionAdapter.FileInfo>()

                if (hasDetailedInfo) {
                    // Use actual data from API
                     val sizes = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
                                args.getSerializable("sizes", ArrayList::class.java) as ArrayList<Long?>?
                            } else {
                                @Suppress("DEPRECATION")
                                args.getSerializable("sizes") as ArrayList<Long?>?
                            }
                    val types = args.getStringArrayList("types")

                    for (i in files.indices) {
                        val filename: String = files.get(i)
                        val type: String? =
                            if (types != null && i < types.size) types.get(i) else "Unknown"
                        var size = "Unknown"

                        if (sizes != null && i < sizes.size) {
                            val sizeBytes: Long = sizes.get(i)!!
                            size = formatBytes(sizeBytes)
                        }

                        fileInfos.add(FileSelectionAdapter.FileInfo(filename, type, size))
                    }
                } else {
                    // Legacy method - estimate sizes
                    for (file in files) {
                        val type = if (file.endsWith(".gguf")) "GGUF Model" else "Task File"
                        val size = estimateFileSize(file)
                        fileInfos.add(FileSelectionAdapter.FileInfo(file, type, size))
                    }
                }


                // Mark recommended files based on device capability
                markRecommendedFiles(fileInfos)

                adapter?.setFiles(fileInfos)

                // Mark already-downloaded files for this repo and highlight
                if (repoId != null) {
                    val registry = DownloadRegistry(requireContext())
                    val downloaded: MutableSet<String?> = HashSet<String?>()
                    val all: MutableMap<String?, DownloadRegistry.DownloadRecord?> = registry.allRecords
                    for (e in all.entries) {
                        val rec: DownloadRegistry.DownloadRecord? = e.value
                        if (rec != null && repoId == rec.repo) {
                            downloaded.add(rec.fileName)
                        }
                    }
                    adapter?.setDownloadedFiles(downloaded)
                }
            }
        }

        // Register broadcast receiver for download progress
        registerDownloadProgressReceiver()
    }

    private fun registerDownloadProgressReceiver() {
        downloadProgressReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent) {
                if (ModelDownloadService.Companion.ACTION_PROGRESS == intent.getAction()) {
                    val fileName = intent.getStringExtra(ModelDownloadService.Companion.EXTRA_FILE)
                    val progress =
                        intent.getIntExtra(ModelDownloadService.Companion.EXTRA_PROGRESS, 0)
                    val status = intent.getStringExtra(ModelDownloadService.Companion.EXTRA_STATUS)

                    // Store download ID if available
                    val downloadId = intent.getLongExtra("downloadId", -1)
                    if (downloadId > 0) {
                        downloadIds!!.put(fileName, downloadId)
                    }

                    adapter?.updateProgress(fileName, progress, status)
                }
            }
        }

        val filter = IntentFilter(ModelDownloadService.Companion.ACTION_PROGRESS)
        ContextCompat.registerReceiver(
            requireContext(),
            downloadProgressReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    /**
     * Mark recommended files based on device RAM and quantization quality
     */
    private fun markRecommendedFiles(fileInfos: MutableList<FileSelectionAdapter.FileInfo>) {
        val deviceRamMB = this.deviceRamMB


        // Determine best quantization based on device RAM
        val recommendedQuants: Array<String>
        if (deviceRamMB >= 8192) {
            // 8GB+ RAM: Q6_K, Q5_K_M, Q8_0
            recommendedQuants = arrayOf("Q6_K", "Q5_K_M", "Q8_0")
        } else if (deviceRamMB >= 6144) {
            // 6-8GB RAM: Q5_K_M, Q4_K_M
            recommendedQuants = arrayOf("Q5_K_M", "Q4_K_M")
        } else if (deviceRamMB >= 4096) {
            // 4-6GB RAM: Q4_K_M, Q5_K_M
            recommendedQuants = arrayOf("Q4_K_M", "Q5_K_M")
        } else {
            // <4GB RAM: Q4_0, Q3_K_M
            recommendedQuants = arrayOf("Q4_0", "Q3_K_M", "Q4_K_M")
        }


        // Mark files that match recommended quantizations
        for (file in fileInfos) {
            for (quant in recommendedQuants) {
                if (file.quantization == quant) {
                    file.isRecommended = true
                    break
                }
            }
        }


        // Sort: recommended first, then by quantization quality
        fileInfos.sortWith(Comparator { f1: FileSelectionAdapter.FileInfo?, f2: FileSelectionAdapter.FileInfo? ->
            if (f1!!.isRecommended != f2!!.isRecommended) {
                return@Comparator if (f1.isRecommended) -1 else 1
            }
            getQuantizationScore(f2.quantization) - getQuantizationScore(f1.quantization)
        })
    }

    private val deviceRamMB: Long
        /**
         * Get device RAM in MB
         */
        get() {
            val activityManager =
                requireContext().getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val memoryInfo = ActivityManager.MemoryInfo()
            activityManager.getMemoryInfo(memoryInfo)
            return memoryInfo.totalMem / (1024 * 1024)
        }

    /**
     * Score quantization quality (higher = better quality)
     */
    private fun getQuantizationScore(quant: String): Int {
        when (quant) {
            "F32" -> return 100
            "F16" -> return 90
            "Q8_0" -> return 80
            "Q6_K" -> return 70
            "Q5_K_M" -> return 60
            "Q4_K_M" -> return 50
            "Q4_0" -> return 40
            "Q3_K_M" -> return 30
            else -> return 0
        }
    }

    override fun onFileSelected(fileName: String?) {
        if (callback != null) {
            callback!!.onFileSelected(fileName)
        }
        dismiss()
    }

    override fun onDownloadRequested(fileName: String?) {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(
                    requireContext(),
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                pendingDownloadFileName = fileName
                requestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                return
            }
        }
        startDownload(fileName)
    }

    private fun startDownload(fileName: String?) {
        if (repoId == null) {
            Toast.makeText(requireContext(), "Download not available", Toast.LENGTH_SHORT).show()
            return
        }

        val downloadIntent = Intent(requireContext(), ModelDownloadService::class.java)
        downloadIntent.setAction(ModelDownloadService.Companion.ACTION_START)
        downloadIntent.putExtra(ModelDownloadService.Companion.EXTRA_REPO, repoId)
        downloadIntent.putExtra(ModelDownloadService.Companion.EXTRA_FILE, fileName)

        ContextCompat.startForegroundService(requireContext(), downloadIntent)
    }

    override fun onCancelRequested(fileName: String?) {
        val cancelIntent = Intent(requireContext(), ModelDownloadService::class.java)
        cancelIntent.setAction(ModelDownloadService.Companion.ACTION_CANCEL)
        cancelIntent.putExtra(ModelDownloadService.Companion.EXTRA_FILE, fileName)
        cancelIntent.putExtra(ModelDownloadService.Companion.EXTRA_REPO, repoId)
        requireContext().startService(cancelIntent)
    }

    private fun formatBytes(bytes: Long): String {
        if (bytes == 0L) return "Unknown"

        var size = bytes.toDouble()
        if (size < 1024) {
            return String.format(Locale.getDefault(), "%.0f B", size)
        }

        size /= 1024.0
        if (size < 1024) {
            return String.format(Locale.getDefault(), "%.1f KB", size)
        }

        size /= 1024.0
        if (size < 1024) {
            return String.format(Locale.getDefault(), "%.1f MB", size)
        }

        size /= 1024.0
        return String.format(Locale.getDefault(), "%.2f GB", size)
    }

    private fun estimateFileSize(fileName: String): String {
        // This is a placeholder - in a real scenario you might want to fetch actual file size
        // from the HuggingFace API
        if (fileName.contains("7B") || fileName.contains("7b")) {
            return "~4.5 GB"
        } else if (fileName.contains("13B") || fileName.contains("13b")) {
            return "~8 GB"
        } else if (fileName.contains("3B") || fileName.contains("3b")) {
            return "~2 GB"
        } else if (fileName.contains("1B") || fileName.contains("1b")) {
            return "~500 MB"
        }
        return "Unknown"
    }

    override fun onDestroyView() {
        super.onDestroyView()
        if (downloadProgressReceiver != null) {
            requireContext().unregisterReceiver(downloadProgressReceiver)
        }
    }

    companion object {

        fun newInstanceWithInfo(
            fileInfos: MutableList<HFFileInfo>,
            repoId: String?,
            callback: OnFileSelectedCallback?
        ): FileSelectionBottomSheet {
            val fragment = FileSelectionBottomSheet()
            fragment.callback = callback

            val args = Bundle()
            val filenames = ArrayList<String?>()
            val sizes = ArrayList<Long?>()
            val types = ArrayList<String?>()

            for (info in fileInfos) {
                filenames.add(info.filename)
                sizes.add(info.size)
                types.add(info.fileType)
            }

            args.putStringArrayList("files", filenames)
            args.putSerializable("sizes", sizes)
            args.putStringArrayList("types", types)
            args.putBoolean("hasDetailedInfo", true)
            args.putString("repoId", repoId)
            fragment.setArguments(args)

            return fragment
        }
    }
}

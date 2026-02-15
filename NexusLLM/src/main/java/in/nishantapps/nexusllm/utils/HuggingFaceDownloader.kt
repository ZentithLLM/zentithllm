package `in`.nishantapps.nexusllm.utils

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import `in`.nishantapps.nexusllm.models.DownloadItem
import java.io.BufferedInputStream
import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicLong

class HuggingFaceDownloader(context: Context) {
    private val context: Context

    /**
     * Get registry instance for checking downloaded models
     */
    val registry: DownloadRegistry
    private val listenerMap: MutableMap<Long?, DownloadProgressListener?>
    private val handler: Handler
    private val taskMap: MutableMap<Long?, DownloadTask?> = HashMap<Long?, DownloadTask?>()

    interface DownloadProgressListener {
        fun onProgress(item: DownloadItem?)
        fun onComplete(item: DownloadItem?, filePath: String?)
        fun onError(item: DownloadItem?, error: String?)
    }

    init {
        this.context = context.getApplicationContext()
        this.registry = DownloadRegistry(context)
        this.listenerMap = HashMap<Long?, DownloadProgressListener?>()
        this.handler = Handler(Looper.getMainLooper())
    }

    /**
     * Download a model file from HuggingFace into internal app storage.
     * @return synthetic download ID
     */
    fun downloadModel(repo: String?, fileName: String?, listener: DownloadProgressListener?): Long {
        val downloadId: Long = NEXT_ID.incrementAndGet()
        if (listener != null) listenerMap.put(downloadId, listener)

        val task = DownloadTask(downloadId, repo ?: "", fileName ?: "")
        task.thread = Thread { performDownload(task) }
        taskMap.put(downloadId, task)
        task.thread!!.start()
        return downloadId
    }

    /**
     * Build HuggingFace download URL
     * Supports both standard repo URLs and direct file URLs
     */
    private fun buildHuggingFaceUrl(repo: String, fileName: String?): String {
        // If repo already contains full URL, use it but validate domain
        if (repo.startsWith("http://") || repo.startsWith("https://")) {
            if (!SecurityUtils.isValidHuggingFaceUrl(repo)) {
                throw SecurityException("Invalid URL domain. Only HuggingFace domains are allowed.")
            }
            return repo
        }


        // Build standard HuggingFace URL
        // Format: https://huggingface.co/{repo}/resolve/main/{fileName}
        return String.format("%s/%s/resolve/main/%s", HUGGINGFACE_BASE_URL, repo, fileName)
    }

    private fun performDownload(task: DownloadTask) {
        val repo = task.repo
        val fileName = task.fileName
        val downloadId = task.id
        val listener = listenerMap.get(downloadId)

        var conn: HttpURLConnection?
        var `in`: InputStream? = null
        var bin: BufferedInputStream? = null
        var bout: BufferedOutputStream? = null
        var tmpFile: File? = null

        try {
            val urlStr = buildHuggingFaceUrl(repo, fileName)
            var url = URL(urlStr)
            conn = url.openConnection() as HttpURLConnection?
            conn!!.setInstanceFollowRedirects(true)
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
            conn.setRequestProperty("Accept-Encoding", "identity")
            conn.setRequestProperty("Connection", "keep-alive")

            // Add Authorization header if token exists
            val prefs = context.getSharedPreferences("GGUFModelsCache", Context.MODE_PRIVATE)
            val token = prefs.getString("hf_access_token", null)
            if (!token.isNullOrEmpty()) {
                conn.setRequestProperty("Authorization", "Bearer $token")
            }

            conn.connect()

            val code = conn.getResponseCode()
            if (code / 100 == 3) {
                // Manual redirect handling for some cases
                val loc = conn.getHeaderField("Location")
                if (loc != null) {
                    // SECURITY: Validate redirect URL
                    if (!SecurityUtils.isValidHuggingFaceUrl(loc)) {
                        throw SecurityException("Redirect to invalid domain blocked")
                    }

                    conn.disconnect()
                    url = URL(loc)
                    conn = url.openConnection() as HttpURLConnection?
                    conn!!.setRequestProperty(
                        "User-Agent",
                        "Mozilla/5.0 (Windows NT 10.0; Win64; x64)"
                    )
                    conn.setRequestProperty("Accept-Encoding", "identity")
                    conn.setRequestProperty("Connection", "keep-alive")
                    conn.connect()
                }
            }

            val total = conn.getContentLengthLong()
            if (conn.getResponseCode() >= 400) {
                throw Exception("HTTP " + conn.getResponseCode())
            }

            val modelsDir = File(context.getFilesDir(), "models")
            if (!modelsDir.exists()) modelsDir.mkdirs()

            // SECURITY: Prevent path traversal vulnerabilities (Sentinel fix)
            // Ensure that the resulting file path is within the models directory
            val finalFile = File(modelsDir, fileName)
            var canonicalModelsDir = modelsDir.getCanonicalPath()
            // Ensure directory path ends with separator for correct prefix check
            if (!canonicalModelsDir.endsWith(File.separator)) {
                canonicalModelsDir += File.separator
            }

            if (!finalFile.getCanonicalPath().startsWith(canonicalModelsDir)) {
                throw SecurityException("Path traversal attempt detected: " + fileName)
            }

            tmpFile = File(modelsDir, fileName + ".part")
            if (!tmpFile.getCanonicalPath().startsWith(canonicalModelsDir)) {
                throw SecurityException("Path traversal attempt detected in temp file: " + fileName)
            }

            if (tmpFile.exists()) tmpFile.delete()

            `in` = conn.getInputStream()
            bin = BufferedInputStream(`in`)
            bout = BufferedOutputStream(FileOutputStream(tmpFile))

            val buffer = ByteArray(8192)
            var downloaded: Long = 0
            var lastNotify = System.currentTimeMillis()

            while (true) {
                if (task.cancelled.get()) {
                    throw InterruptedException("Cancelled")
                }
                val read = bin.read(buffer)
                if (read == -1) break
                bout.write(buffer, 0, read)
                downloaded += read.toLong()

                val now = System.currentTimeMillis()
                if (now - lastNotify >= 200 || downloaded == total) {
                    lastNotify = now
                    val progress = if (total > 0) ((downloaded * 100) / total).toInt() else 0
                    val item = DownloadItem(fileName, repo, "")
                    item.downloadId = downloadId
                    item.totalBytes = total
                    item.downloadedBytes = downloaded
                    item.progress = progress
                    item.status =
                        if (progress > 0) ("Downloading... " + progress + "%") else "Starting..."
                    item.isActive = true
                    item.formattedSpeed = task.calculateSpeed(downloaded)
                    if (listener != null) {
                        val emit: DownloadItem = item
                        handler.post { listener.onProgress(emit) }
                    }
                }
            }

            bout.flush()
            // Rename temp to final
            if (finalFile.exists()) finalFile.delete()
            if (!tmpFile.renameTo(finalFile)) {
                // Fallback to move
                Files.move(
                    tmpFile.toPath(),
                    finalFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING
                )
            }

            // Register
            registry.registerDownload(
                repo,
                fileName,
                finalFile.getAbsolutePath(),
                finalFile.length()
            )


            // Also save to downloaded_models.json
            val modelManager = DownloadedModelsManager(context)
            val format =
                if (fileName.endsWith(".gguf")) "gguf" else (if (fileName.endsWith(".task")) "task" else "unknown")
            val displayName = fileName.replace(".gguf", "").replace(".task", "")

            val modelInfo: DownloadedModelsManager.ModelInfo =
                DownloadedModelsManager.ModelInfo(
                    fileName,
                    repo,
                    finalFile.getAbsolutePath(),
                    finalFile.length(),
                    format,
                    displayName,
                    extractQuantization(fileName)
                )
            modelManager.addOrUpdateModel(modelInfo)

            val done = DownloadItem(fileName, repo, "")
            done.downloadId = downloadId
            done.totalBytes = finalFile.length()
            done.downloadedBytes = done.totalBytes
            done.progress = 100
            done.status = "Completed"
            done.isActive = false
            if (listener != null) {
                handler.post { listener.onComplete(done, finalFile.getAbsolutePath()) }
            }
        } catch (_: InterruptedException) {
            if (tmpFile != null && tmpFile.exists()) tmpFile.delete()
            val item = DownloadItem(task.fileName, task.repo, "")
            item.downloadId = task.id
            item.status = "Cancelled"
            if (listenerMap.get(task.id) != null) {
                handler.post { listenerMap.get(task.id)!!.onError(item, "Cancelled") }
            }
        } catch (e: Exception) {
            if (tmpFile != null && tmpFile.exists()) tmpFile.delete()
            Log.e(TAG, "Download error", e)
            val item = DownloadItem(task.fileName, task.repo, "")
            item.downloadId = task.id
            item.status = "Failed: " + e.message
            if (listenerMap.get(task.id) != null) {
                handler.post { listenerMap.get(task.id)!!.onError(item, item.status) }
            }
        } finally {
            try {
                if (bout != null) bout.close()
            } catch (_: Exception) {
            }
            try {
                if (bin != null) bin.close()
            } catch (_: Exception) {
            }
            try {
                if (`in` != null) `in`.close()
            } catch (_: Exception) {
            }
            if (taskMap.containsKey(task.id)) taskMap.remove(task.id)
        }
    }

    private class DownloadTask(val id: Long, val repo: String, val fileName: String) {
        var thread: Thread? = null
        val cancelled: AtomicBoolean = AtomicBoolean(false)
        var lastDownloaded: Long = 0
        var lastTime: Long = 0

        fun calculateSpeed(currentDownloaded: Long): String {
            val currentTime = System.currentTimeMillis()
            if (lastTime == 0L) {
                lastTime = currentTime
                lastDownloaded = currentDownloaded
                return ""
            }
            val timeDiff = currentTime - lastTime
            if (timeDiff < 1000) return ""
            val bytesDiff = currentDownloaded - lastDownloaded
            val speedBytesPerSec = (bytesDiff * 1000.0) / timeDiff
            lastTime = currentTime
            lastDownloaded = currentDownloaded
            if (speedBytesPerSec < 1024) return String.format(Locale.US, "%.0f B/s", speedBytesPerSec)
            if (speedBytesPerSec < 1024 * 1024) return String.format(
                Locale.US,
                "%.1f KB/s",
                speedBytesPerSec / 1024
            )
            return String.format(Locale.US, "%.2f MB/s", speedBytesPerSec / (1024 * 1024))
        }
    }

    /**
     * Cancel a download
     */
    fun cancelDownload(downloadId: Long) {
        val task = taskMap.get(downloadId)
        if (task != null) {
            task.cancelled.set(true)
            if (task.thread != null) task.thread!!.interrupt()
        }
        listenerMap.remove(downloadId)
        taskMap.remove(downloadId)
    }

    /**
     * Check if a file already exists in app storage (internal or external)
     */
    fun fileExists(fileName: String?): Boolean {
        if (fileName.isNullOrEmpty()) return false
        val modelsDir = File(context.getFilesDir(), "models")
        val file = File(modelsDir, fileName)
        return file.exists() && file.isFile()
    }

    /**
     * Get the file path for a model
     */
    fun getModelFilePath(fileName: String): String? {
        val modelsDir = File(context.getFilesDir(), "models")
        val file = File(modelsDir, fileName)
        if (file.exists()) {
            return file.getAbsolutePath()
        }
        return null
    }

    /**
     * Extract quantization from filename (e.g., "Q4_K_M" from "model.Q4_K_M.gguf")
     */
    private fun extractQuantization(fileName: String): String {
        val quants = arrayOf<String?>(
            "Q2_K", "Q3_K_S", "Q3_K_M", "Q3_K_L", "Q4_0", "Q4_K_S", "Q4_K_M",
            "Q5_0", "Q5_K_S", "Q5_K_M", "Q6_K", "Q8_0", "IQ1_S", "IQ2_XXS",
            "IQ2_XS", "IQ3_XXS", "IQ3_XS", "IQ4_XS"
        )

        val upper = fileName.uppercase(Locale.getDefault())
        for (quant in quants) {
            if (upper.contains(quant!!)) {
                return quant
            }
        }
        return "Q4_K_M" // Default
    }

    companion object {
        private const val TAG = "HFDownloader"
        private const val HUGGINGFACE_BASE_URL = "https://huggingface.co"

        private val NEXT_ID = AtomicLong(1000)
    }
}

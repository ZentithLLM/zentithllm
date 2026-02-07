package `in`.nishantapps.nexusllm.models

class DownloadItem(var fileName: String?, var repo: String?, var downloadUrl: String?) {
    var totalBytes: Long = 0
    var downloadedBytes: Long = 0
    var progress: Int = 0
    var status: String? = "Preparing..."
    var formattedSpeed: String? = ""
    var isActive: Boolean = true
    var isIndeterminate: Boolean = false // Added for UI feedback
    var downloadId: Long

    init {
        this.downloadId = -1
    }

    val formattedSize: String
        get() = formatBytes(downloadedBytes) + " / " + formatBytes(totalBytes)

    private fun formatBytes(bytes: Long): String {
        if (bytes < 1024) return bytes.toString() + " B"
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0)
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0))
        return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

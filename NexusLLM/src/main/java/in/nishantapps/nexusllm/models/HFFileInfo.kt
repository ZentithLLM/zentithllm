package `in`.nishantapps.nexusllm.models

class HFFileInfo {
    var filename: String? = null
    var size: Long = 0 // Size in bytes
    var oid: String? = null // Git LFS object ID
    var lastModified: String? = null // Last modified date

    val formattedSize: String
        get() {
            if (size == 0L) return "Unknown"

            var bytes = size.toDouble()
            if (bytes < 1024) {
                return String.format("%.0f B", bytes)
            }

            bytes /= 1024.0
            if (bytes < 1024) {
                return String.format("%.1f KB", bytes)
            }

            bytes /= 1024.0
            if (bytes < 1024) {
                return String.format("%.1f MB", bytes)
            }

            bytes /= 1024.0
            return String.format("%.2f GB", bytes)
        }

    val fileType: String
        get() {
            if (filename!!.endsWith(".gguf")) {
                return "GGUF Model"
            } else if (filename!!.endsWith(".task")) {
                return "Task File"
            }
            return "Unknown"
        }
}

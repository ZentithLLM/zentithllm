package `in`.nishantapps.nexusllm.models

import java.util.Locale

class HuggingFaceModel {
    var id: String? = null // e.g., "TheBloke/Mistral-7B-Instruct-v0.2-GGUF"
    var modelId: String? = null // same as id
    var author: String? = null // e.g., "TheBloke"
    var name: String? = null // e.g., "Mistral-7B-Instruct-v0.2-GGUF"
    var downloads: Int = 0
    var likes: Int = 0
    var tags: MutableList<String?>? = null
    var lastModified: String? = null
    var gated: Boolean = false
    var siblings: MutableList<FileInfo>? = null // Files in the repo

    class FileInfo {
        var rfilename: String? = null // relative filename
        var size: Long = 0 // size in bytes

        val formattedSize: String
            get() {
                if (size < 1024) return size.toString() + " B"
                if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0)
                if (size < 1024 * 1024 * 1024) return String.format(
                    "%.1f MB",
                    size / (1024.0 * 1024.0)
                )
                return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0))
            }

        val isGguf: Boolean
            get() = rfilename != null && rfilename!!.lowercase(Locale.getDefault())
                .endsWith(".gguf")

        val isTask: Boolean
            get() = rfilename != null && rfilename!!.lowercase(Locale.getDefault())
                .endsWith(".task")
    }

    val fullName: String
        get() = (if (id != null) id else (author + "/" + name))!!

    val ggufFileCount: Int
        get() {
            if (siblings == null) return 0
            var count = 0
            for (file in siblings) {
                if (file.isGguf) count++
            }
            return count
        }

    val taskFileCount: Int
        get() {
            if (siblings == null) return 0
            var count = 0
            for (file in siblings) {
                if (file.isTask) count++
            }
            return count
        }
}

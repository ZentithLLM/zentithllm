package `in`.nishantapps.nexusllm.models

class HFModel {
    var id: String? = null // e.g., "TheBloke/Llama-2-7B-GGUF"
    var author: String? = null // e.g., "TheBloke"
    var description: String? = null // Model description
    var downloads: Long = 0 // Download count
    var likes: Long = 0 // Like count
    var library: String? = null // Library name (e.g., "transformers")
    var lastModified: String? = null // Last modification date
    var createdAt: String? = null // Creation date
    var modelType: String? = null // Model type/task
    var totalFileSize: Long = 0 // Total size of all compatible files (bytes)
    var files: MutableList<HFFileInfo>? = null // List of compatible files

    override fun toString(): String {
        return id!!
    }
}

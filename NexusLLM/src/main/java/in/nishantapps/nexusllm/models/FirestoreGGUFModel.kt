package `in`.nishantapps.nexusllm.models

import com.google.firebase.Timestamp

class FirestoreGGUFModel {
    var repo_id: String? = null
    var likes: Long = 0
    var downloads: Long = 0
    var pipeline_tag: String? = null
    var tags: MutableList<String?>? = null
    var total_size_gb: Double = 0.0
    var ai_review: String? = null
    var files: MutableList<GGUFModelFile?>? = null
    var last_updated: Timestamp? = null

    /**
     * Convert this Firestore model to HFModel format
     */
    fun toHFModel(): HFModel {
        val model = HFModel()
        model.id = this.repo_id


        // Extract author from repo_id (format: "author/model-name")
        if (this.repo_id != null && this.repo_id!!.contains("/")) {
            model.author = this.repo_id!!.substring(0, this.repo_id!!.indexOf("/"))
        }

        model.description = this.ai_review
        model.downloads = this.downloads
        model.likes = this.likes
        model.library = "gguf"


        // Convert Timestamp to String (ISO 8601 format)
        if (this.last_updated != null) {
            model.lastModified = this.last_updated!!.toDate().toString()
            model.createdAt = this.last_updated!!.toDate().toString()
        }

        model.modelType = this.pipeline_tag


        // Use total_size_gb as estimate only
        // Actual file sizes will be fetched from HuggingFace API with blobs=true
        if (this.total_size_gb > 0) {
            model.totalFileSize = (this.total_size_gb * 1024 * 1024 * 1024).toLong()
        }

        return model
    }
}

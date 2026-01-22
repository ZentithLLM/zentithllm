package in.nishantapps.zentithllmai.models;

import com.google.firebase.Timestamp;
import java.util.List;

public class FirestoreGGUFModel {
    public String repo_id;
    public long likes;
    public long downloads;
    public String pipeline_tag;
    public List<String> tags;
    public double total_size_gb;
    public String ai_review;
    public List<GGUFModelFile> files;
    public Timestamp last_updated;

    public FirestoreGGUFModel() {
        // Required empty constructor for Firestore
    }

    /**
     * Convert this Firestore model to HFModel format
     */
    public HFModel toHFModel() {
        HFModel model = new HFModel();
        model.id = this.repo_id;
        
        // Extract author from repo_id (format: "author/model-name")
        if (this.repo_id != null && this.repo_id.contains("/")) {
            model.author = this.repo_id.substring(0, this.repo_id.indexOf("/"));
        }
        
        model.description = this.ai_review;
        model.downloads = this.downloads;
        model.likes = this.likes;
        model.library = "gguf";
        
        // Convert Timestamp to String (ISO 8601 format)
        if (this.last_updated != null) {
            model.lastModified = this.last_updated.toDate().toString();
            model.createdAt = this.last_updated.toDate().toString();
        }
        
        model.modelType = this.pipeline_tag;
        
        // Use total_size_gb as estimate only
        // Actual file sizes will be fetched from HuggingFace API with blobs=true
        if (this.total_size_gb > 0) {
            model.totalFileSize = (long) (this.total_size_gb * 1024 * 1024 * 1024);
        }
        
        return model;
    }
}

package in.nishantapps.zentithllmai.models;

public class HFModel {
    public String id;           // e.g., "TheBloke/Llama-2-7B-GGUF"
    public String author;       // e.g., "TheBloke"
    public String description;  // Model description
    public long downloads;      // Download count
    public long likes;          // Like count
    public String library;      // Library name (e.g., "transformers")
    public String lastModified; // Last modification date
    public String createdAt;    // Creation date
    public String modelType;    // Model type/task
    public long totalFileSize;  // Total size of all compatible files (bytes)

    @Override
    public String toString() {
        return id;
    }
}

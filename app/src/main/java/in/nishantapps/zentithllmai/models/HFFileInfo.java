package in.nishantapps.zentithllmai.models;

public class HFFileInfo {
    public String filename;
    public long size;           // Size in bytes
    public String oid;          // Git LFS object ID
    public String lastModified; // Last modified date
    
    public String getFormattedSize() {
        if (size == 0) return "Unknown";
        
        double bytes = size;
        if (bytes < 1024) {
            return String.format("%.0f B", bytes);
        }
        
        bytes /= 1024;
        if (bytes < 1024) {
            return String.format("%.1f KB", bytes);
        }
        
        bytes /= 1024;
        if (bytes < 1024) {
            return String.format("%.1f MB", bytes);
        }
        
        bytes /= 1024;
        return String.format("%.2f GB", bytes);
    }
    
    public String getFileType() {
        if (filename.endsWith(".gguf")) {
            return "GGUF Model";
        } else if (filename.endsWith(".task")) {
            return "Task File";
        }
        return "Unknown";
    }
}

package in.nishantapps.zentithllmai.models;

import java.util.List;

public class HuggingFaceModel {
    public String id;               // e.g., "TheBloke/Mistral-7B-Instruct-v0.2-GGUF"
    public String modelId;          // same as id
    public String author;           // e.g., "TheBloke"
    public String name;             // e.g., "Mistral-7B-Instruct-v0.2-GGUF"
    public int downloads;
    public int likes;
    public List<String> tags;
    public String lastModified;
    public boolean gated;
    public List<FileInfo> siblings;  // Files in the repo

    public static class FileInfo {
        public String rfilename;     // relative filename
        public long size;            // size in bytes

        public String getFormattedSize() {
            if (size < 1024) return size + " B";
            if (size < 1024 * 1024) return String.format("%.1f KB", size / 1024.0);
            if (size < 1024 * 1024 * 1024) return String.format("%.1f MB", size / (1024.0 * 1024.0));
            return String.format("%.2f GB", size / (1024.0 * 1024.0 * 1024.0));
        }

        public boolean isGguf() {
            return rfilename != null && rfilename.toLowerCase().endsWith(".gguf");
        }

        public boolean isTask() {
            return rfilename != null && rfilename.toLowerCase().endsWith(".task");
        }
    }

    public String getFullName() {
        return id != null ? id : (author + "/" + name);
    }

    public int getGgufFileCount() {
        if (siblings == null) return 0;
        int count = 0;
        for (FileInfo file : siblings) {
            if (file.isGguf()) count++;
        }
        return count;
    }

    public int getTaskFileCount() {
        if (siblings == null) return 0;
        int count = 0;
        for (FileInfo file : siblings) {
            if (file.isTask()) count++;
        }
        return count;
    }
}

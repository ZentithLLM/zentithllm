package in.nishantapps.zentithllmai.models;

public class DownloadItem {
    public String fileName;
    public String repo;
    public String downloadUrl;
    public long totalBytes;
    public long downloadedBytes;
    public int progress;
    public String status;
    public String speed;
    public boolean isActive;
    public long downloadId;

    public DownloadItem(String fileName, String repo, String downloadUrl) {
        this.fileName = fileName;
        this.repo = repo;
        this.downloadUrl = downloadUrl;
        this.totalBytes = 0;
        this.downloadedBytes = 0;
        this.progress = 0;
        this.status = "Preparing...";
        this.speed = "";
        this.isActive = true;
        this.downloadId = -1;
    }

    public String getFormattedSize() {
        return formatBytes(downloadedBytes) + " / " + formatBytes(totalBytes);
    }

    public String getFormattedSpeed() {
        return speed;
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }
}

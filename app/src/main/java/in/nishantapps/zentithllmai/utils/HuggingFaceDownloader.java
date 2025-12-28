package in.nishantapps.zentithllmai.utils;

import android.app.DownloadManager;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

import in.nishantapps.zentithllmai.models.DownloadItem;

public class HuggingFaceDownloader {
    private static final String TAG = "HFDownloader";
    private static final String HUGGINGFACE_BASE_URL = "https://huggingface.co";
    
    private Context context;
    private DownloadManager downloadManager;
    private Map<Long, DownloadProgressListener> listenerMap;
    private Handler handler;

    public interface DownloadProgressListener {
        void onProgress(DownloadItem item);
        void onComplete(DownloadItem item, String filePath);
        void onError(DownloadItem item, String error);
    }

    public HuggingFaceDownloader(Context context) {
        this.context = context.getApplicationContext();
        this.downloadManager = (DownloadManager) context.getSystemService(Context.DOWNLOAD_SERVICE);
        this.listenerMap = new HashMap<>();
        this.handler = new Handler(Looper.getMainLooper());
    }

    /**
     * Download a model file from HuggingFace
     * @param repo Repository name (e.g., "TheBloke/Llama-2-7B-GGUF")
     * @param fileName File name (e.g., "llama-2-7b.Q4_K_M.gguf")
     * @param listener Progress listener
     * @return Download ID from DownloadManager
     */
    public long downloadModel(String repo, String fileName, DownloadProgressListener listener) {
        try {
            // Build HuggingFace download URL
            String downloadUrl = buildHuggingFaceUrl(repo, fileName);
            Log.d(TAG, "Download URL: " + downloadUrl);

            // Create download request
            DownloadManager.Request request = new DownloadManager.Request(Uri.parse(downloadUrl));
            
            // Set destination
            File modelsDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "models");
            if (!modelsDir.exists()) {
                modelsDir.mkdirs();
            }
            
            request.setDestinationInExternalFilesDir(context, 
                Environment.DIRECTORY_DOWNLOADS + "/models", fileName);
            
            // Set request properties
            request.setTitle("Downloading " + fileName);
            request.setDescription("From " + repo);
            request.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE);
            request.setAllowedOverMetered(true);
            request.setAllowedOverRoaming(true);

            // Add headers for HuggingFace
            request.addRequestHeader("User-Agent", "Mozilla/5.0");

            // Enqueue download
            long downloadId = downloadManager.enqueue(request);
            
            // Store listener
            if (listener != null) {
                listenerMap.put(downloadId, listener);
                
                // Start progress tracking
                startProgressTracking(downloadId, repo, fileName);
            }

            return downloadId;
        } catch (Exception e) {
            Log.e(TAG, "Error starting download", e);
            if (listener != null) {
                DownloadItem errorItem = new DownloadItem(fileName, repo, "");
                listener.onError(errorItem, e.getMessage());
            }
            return -1;
        }
    }

    /**
     * Build HuggingFace download URL
     * Supports both standard repo URLs and direct file URLs
     */
    private String buildHuggingFaceUrl(String repo, String fileName) {
        // If repo already contains full URL, use it
        if (repo.startsWith("http://") || repo.startsWith("https://")) {
            return repo;
        }
        
        // Build standard HuggingFace URL
        // Format: https://huggingface.co/{repo}/resolve/main/{fileName}
        return String.format("%s/%s/resolve/main/%s", HUGGINGFACE_BASE_URL, repo, fileName);
    }

    /**
     * Start tracking download progress
     */
    private void startProgressTracking(long downloadId, String repo, String fileName) {
        Runnable progressRunnable = new Runnable() {
            @Override
            public void run() {
                DownloadProgressListener listener = listenerMap.get(downloadId);
                if (listener == null) {
                    return;
                }

                DownloadItem item = queryDownloadProgress(downloadId, repo, fileName);
                
                if (item == null) {
                    return;
                }

                // Notify listener
                listener.onProgress(item);

                // Check if download is complete or failed
                if (item.status.equals("Completed")) {
                    String filePath = getDownloadedFilePath(downloadId);
                    listener.onComplete(item, filePath);
                    listenerMap.remove(downloadId);
                } else if (item.status.startsWith("Failed") || item.status.equals("Cancelled")) {
                    listener.onError(item, item.status);
                    listenerMap.remove(downloadId);
                } else {
                    // Continue tracking
                    handler.postDelayed(this, 500); // Update every 500ms
                }
            }
        };
        
        handler.post(progressRunnable);
    }

    /**
     * Query download progress from DownloadManager
     */
    private DownloadItem queryDownloadProgress(long downloadId, String repo, String fileName) {
        DownloadManager.Query query = new DownloadManager.Query();
        query.setFilterById(downloadId);
        
        Cursor cursor = downloadManager.query(query);
        if (cursor == null || !cursor.moveToFirst()) {
            if (cursor != null) cursor.close();
            return null;
        }

        try {
            DownloadItem item = new DownloadItem(fileName, repo, "");
            item.downloadId = downloadId;

            int statusIndex = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS);
            int totalSizeIndex = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES);
            int downloadedIndex = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR);
            int reasonIndex = cursor.getColumnIndex(DownloadManager.COLUMN_REASON);

            int status = cursor.getInt(statusIndex);
            long totalSize = cursor.getLong(totalSizeIndex);
            long downloaded = cursor.getLong(downloadedIndex);

            item.totalBytes = totalSize;
            item.downloadedBytes = downloaded;

            // Calculate progress
            if (totalSize > 0) {
                item.progress = (int) ((downloaded * 100) / totalSize);
            }

            // Set status text
            switch (status) {
                case DownloadManager.STATUS_RUNNING:
                    item.status = "Downloading... " + item.progress + "%";
                    item.speed = calculateSpeed(downloaded);
                    item.isActive = true;
                    break;
                case DownloadManager.STATUS_SUCCESSFUL:
                    item.status = "Completed";
                    item.progress = 100;
                    item.isActive = false;
                    break;
                case DownloadManager.STATUS_FAILED:
                    int reason = cursor.getInt(reasonIndex);
                    item.status = "Failed: " + getFailureReason(reason);
                    item.isActive = false;
                    break;
                case DownloadManager.STATUS_PAUSED:
                    item.status = "Paused";
                    item.isActive = false;
                    break;
                case DownloadManager.STATUS_PENDING:
                    item.status = "Pending...";
                    item.isActive = true;
                    break;
                default:
                    item.status = "Unknown";
                    break;
            }

            cursor.close();
            return item;
        } catch (Exception e) {
            Log.e(TAG, "Error querying download", e);
            cursor.close();
            return null;
        }
    }

    private long lastDownloaded = 0;
    private long lastTime = 0;

    private String calculateSpeed(long currentDownloaded) {
        long currentTime = System.currentTimeMillis();
        
        if (lastTime == 0) {
            lastTime = currentTime;
            lastDownloaded = currentDownloaded;
            return "";
        }

        long timeDiff = currentTime - lastTime;
        if (timeDiff < 1000) {
            return ""; // Don't update too frequently
        }

        long bytesDiff = currentDownloaded - lastDownloaded;
        double speedBytesPerSec = (bytesDiff * 1000.0) / timeDiff;

        lastTime = currentTime;
        lastDownloaded = currentDownloaded;

        // Format speed
        if (speedBytesPerSec < 1024) {
            return String.format("%.0f B/s", speedBytesPerSec);
        } else if (speedBytesPerSec < 1024 * 1024) {
            return String.format("%.1f KB/s", speedBytesPerSec / 1024);
        } else {
            return String.format("%.2f MB/s", speedBytesPerSec / (1024 * 1024));
        }
    }

    private String getFailureReason(int reason) {
        switch (reason) {
            case DownloadManager.ERROR_CANNOT_RESUME:
                return "Cannot resume";
            case DownloadManager.ERROR_DEVICE_NOT_FOUND:
                return "Device not found";
            case DownloadManager.ERROR_FILE_ALREADY_EXISTS:
                return "File already exists";
            case DownloadManager.ERROR_FILE_ERROR:
                return "File error";
            case DownloadManager.ERROR_HTTP_DATA_ERROR:
                return "HTTP data error";
            case DownloadManager.ERROR_INSUFFICIENT_SPACE:
                return "Insufficient space";
            case DownloadManager.ERROR_TOO_MANY_REDIRECTS:
                return "Too many redirects";
            case DownloadManager.ERROR_UNHANDLED_HTTP_CODE:
                return "Unhandled HTTP code";
            case DownloadManager.ERROR_UNKNOWN:
            default:
                return "Unknown error";
        }
    }

    /**
     * Get the file path of a completed download
     */
    private String getDownloadedFilePath(long downloadId) {
        DownloadManager.Query query = new DownloadManager.Query();
        query.setFilterById(downloadId);
        
        Cursor cursor = downloadManager.query(query);
        if (cursor != null && cursor.moveToFirst()) {
            int uriIndex = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI);
            String uriString = cursor.getString(uriIndex);
            cursor.close();
            
            if (uriString != null) {
                return Uri.parse(uriString).getPath();
            }
        }
        
        return null;
    }

    /**
     * Cancel a download
     */
    public void cancelDownload(long downloadId) {
        downloadManager.remove(downloadId);
        listenerMap.remove(downloadId);
    }

    /**
     * Check if a file already exists
     */
    public boolean fileExists(String fileName) {
        File modelsDir = new File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "models");
        File file = new File(modelsDir, fileName);
        return file.exists();
    }
}

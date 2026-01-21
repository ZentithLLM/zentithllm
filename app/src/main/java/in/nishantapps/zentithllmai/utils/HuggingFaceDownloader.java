package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import in.nishantapps.zentithllmai.models.DownloadItem;

public class HuggingFaceDownloader {
    private static final String TAG = "HFDownloader";
    private static final String HUGGINGFACE_BASE_URL = "https://huggingface.co";
    
    private Context context;
    private DownloadRegistry registry;
    private Map<Long, DownloadProgressListener> listenerMap;
    private Handler handler;
    private final Map<Long, DownloadTask> taskMap = new HashMap<>();
    private static final AtomicLong NEXT_ID = new AtomicLong(1000);

    public interface DownloadProgressListener {
        void onProgress(DownloadItem item);
        void onComplete(DownloadItem item, String filePath);
        void onError(DownloadItem item, String error);
    }

    public HuggingFaceDownloader(Context context) {
        this.context = context.getApplicationContext();
        this.registry = new DownloadRegistry(context);
        this.listenerMap = new HashMap<>();
        this.handler = new Handler(Looper.getMainLooper());
    }

    /**
     * Download a model file from HuggingFace into internal app storage.
     * @return synthetic download ID
     */
    public long downloadModel(String repo, String fileName, DownloadProgressListener listener) {
        long downloadId = NEXT_ID.incrementAndGet();
        if (listener != null) listenerMap.put(downloadId, listener);

        DownloadTask task = new DownloadTask(downloadId, repo, fileName);
        task.thread = new Thread(() -> performDownload(task));
        taskMap.put(downloadId, task);
        task.thread.start();
        return downloadId;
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
    private void performDownload(DownloadTask task) {
        String repo = task.repo;
        String fileName = task.fileName;
        long downloadId = task.id;
        DownloadProgressListener listener = listenerMap.get(downloadId);

        HttpURLConnection conn = null;
        InputStream in = null;
        BufferedInputStream bin = null;
        BufferedOutputStream bout = null;
        File tmpFile = null;

        try {
            String urlStr = buildHuggingFaceUrl(repo, fileName);
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
            conn.setRequestProperty("Accept-Encoding", "identity");
            conn.setRequestProperty("Connection", "keep-alive");
            conn.connect();

            // SECURITY: Handle redirects securely (Sentinel fix)
            // Limit redirects to prevent infinite loops and enforce HTTPS
            int redirectCount = 0;
            while (redirectCount < 5) {
                int code = conn.getResponseCode();
                if (code / 100 != 3) break;

                String loc = conn.getHeaderField("Location");
                if (loc == null) break;

                conn.disconnect();

                // Handle relative URLs
                url = new URL(url, loc);

                // Enforce HTTPS to prevent downgrade attacks
                if (!"https".equalsIgnoreCase(url.getProtocol())) {
                     throw new SecurityException("Insecure redirect to non-HTTPS URL blocked: " + url);
                }

                conn = (HttpURLConnection) url.openConnection();
                // Re-apply headers for the new connection
                conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)");
                conn.setRequestProperty("Accept-Encoding", "identity");
                conn.setRequestProperty("Connection", "keep-alive");
                conn.connect();

                redirectCount++;
            }

            if (conn.getResponseCode() / 100 == 3) {
                 throw new Exception("Too many redirects or missing Location header");
            }

            long total = conn.getContentLengthLong();
            if (conn.getResponseCode() >= 400) {
                throw new Exception("HTTP " + conn.getResponseCode());
            }

            File modelsDir = new File(context.getFilesDir(), "models");
            if (!modelsDir.exists()) modelsDir.mkdirs();

            // SECURITY: Prevent path traversal vulnerabilities (Sentinel fix)
            // Ensure that the resulting file path is within the models directory
            File finalFile = new File(modelsDir, fileName);
            String canonicalModelsDir = modelsDir.getCanonicalPath();
            // Ensure directory path ends with separator for correct prefix check
            if (!canonicalModelsDir.endsWith(File.separator)) {
                canonicalModelsDir += File.separator;
            }

            if (!finalFile.getCanonicalPath().startsWith(canonicalModelsDir)) {
                throw new SecurityException("Path traversal attempt detected: " + fileName);
            }

            tmpFile = new File(modelsDir, fileName + ".part");
            if (!tmpFile.getCanonicalPath().startsWith(canonicalModelsDir)) {
                 throw new SecurityException("Path traversal attempt detected in temp file: " + fileName);
            }

            if (tmpFile.exists()) tmpFile.delete();

            in = conn.getInputStream();
            bin = new BufferedInputStream(in);
            bout = new BufferedOutputStream(new FileOutputStream(tmpFile));

            byte[] buffer = new byte[8192];
            long downloaded = 0;
            long lastNotify = System.currentTimeMillis();

            while (true) {
                if (task.cancelled.get()) {
                    throw new InterruptedException("Cancelled");
                }
                int read = bin.read(buffer);
                if (read == -1) break;
                bout.write(buffer, 0, read);
                downloaded += read;

                long now = System.currentTimeMillis();
                if (now - lastNotify >= 200 || downloaded == total) {
                    lastNotify = now;
                    int progress = total > 0 ? (int) ((downloaded * 100) / total) : 0;
                    DownloadItem item = new DownloadItem(fileName, repo, "");
                    item.downloadId = downloadId;
                    item.totalBytes = total;
                    item.downloadedBytes = downloaded;
                    item.progress = progress;
                    item.status = progress > 0 ? ("Downloading... " + progress + "%") : "Starting...";
                    item.isActive = true;
                    item.speed = task.calculateSpeed(downloaded);
                    if (listener != null) {
                        DownloadItem emit = item;
                        handler.post(() -> listener.onProgress(emit));
                    }
                }
            }

            bout.flush();
            // Rename temp to final
            if (finalFile.exists()) finalFile.delete();
            if (!tmpFile.renameTo(finalFile)) {
                // Fallback to move
                java.nio.file.Files.move(tmpFile.toPath(), finalFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            }

            // Register
            registry.registerDownload(repo, fileName, finalFile.getAbsolutePath(), finalFile.length());
            
            // Also save to downloaded_models.json
            DownloadedModelsManager modelManager = new DownloadedModelsManager(context);
            String format = fileName.endsWith(".gguf") ? "gguf" : (fileName.endsWith(".task") ? "task" : "unknown");
            String displayName = fileName.replace(".gguf", "").replace(".task", "");
            
            DownloadedModelsManager.ModelInfo modelInfo = new DownloadedModelsManager.ModelInfo(
                fileName,
                repo,
                finalFile.getAbsolutePath(),
                finalFile.length(),
                format,
                displayName,
                extractQuantization(fileName)
            );
            modelManager.addOrUpdateModel(modelInfo);

            DownloadItem done = new DownloadItem(fileName, repo, "");
            done.downloadId = downloadId;
            done.totalBytes = finalFile.length();
            done.downloadedBytes = done.totalBytes;
            done.progress = 100;
            done.status = "Completed";
            done.isActive = false;
            if (listener != null) {
                handler.post(() -> listener.onComplete(done, finalFile.getAbsolutePath()));
            }
        } catch (InterruptedException cancelEx) {
            if (tmpFile != null && tmpFile.exists()) tmpFile.delete();
            DownloadItem item = new DownloadItem(task.fileName, task.repo, "");
            item.downloadId = task.id;
            item.status = "Cancelled";
            if (listenerMap.get(task.id) != null) {
                handler.post(() -> listenerMap.get(task.id).onError(item, "Cancelled"));
            }
        } catch (Exception e) {
            if (tmpFile != null && tmpFile.exists()) tmpFile.delete();
            Log.e(TAG, "Download error", e);
            DownloadItem item = new DownloadItem(task.fileName, task.repo, "");
            item.downloadId = task.id;
            item.status = "Failed: " + e.getMessage();
            if (listenerMap.get(task.id) != null) {
                handler.post(() -> listenerMap.get(task.id).onError(item, item.status));
            }
        } finally {
            try { if (bout != null) bout.close(); } catch (Exception ignore) {}
            try { if (bin != null) bin.close(); } catch (Exception ignore) {}
            try { if (in != null) in.close(); } catch (Exception ignore) {}
            if (taskMap.containsKey(task.id)) taskMap.remove(task.id);
        }
    }

    private static class DownloadTask {
        final long id;
        final String repo;
        final String fileName;
        Thread thread;
        final AtomicBoolean cancelled = new AtomicBoolean(false);
        long lastDownloaded = 0;
        long lastTime = 0;

        DownloadTask(long id, String repo, String fileName) {
            this.id = id;
            this.repo = repo;
            this.fileName = fileName;
        }

        String calculateSpeed(long currentDownloaded) {
            long currentTime = System.currentTimeMillis();
            if (lastTime == 0) {
                lastTime = currentTime;
                lastDownloaded = currentDownloaded;
                return "";
            }
            long timeDiff = currentTime - lastTime;
            if (timeDiff < 1000) return "";
            long bytesDiff = currentDownloaded - lastDownloaded;
            double speedBytesPerSec = (bytesDiff * 1000.0) / timeDiff;
            lastTime = currentTime;
            lastDownloaded = currentDownloaded;
            if (speedBytesPerSec < 1024) return String.format("%.0f B/s", speedBytesPerSec);
            if (speedBytesPerSec < 1024 * 1024) return String.format("%.1f KB/s", speedBytesPerSec / 1024);
            return String.format("%.2f MB/s", speedBytesPerSec / (1024 * 1024));
        }
    }

    /**
     * Cancel a download
     */
    public void cancelDownload(long downloadId) {
        DownloadTask task = taskMap.get(downloadId);
        if (task != null) {
            task.cancelled.set(true);
            if (task.thread != null) task.thread.interrupt();
        }
        listenerMap.remove(downloadId);
        taskMap.remove(downloadId);
    }

    /**
     * Check if a file already exists in app storage (internal or external)
     */
    public boolean fileExists(String fileName) {
        File modelsDir = new File(context.getFilesDir(), "models");
        File file = new File(modelsDir, fileName);
        return file.exists() && file.isFile();
    }
    
    /**
     * Get the file path for a model
     */
    public String getModelFilePath(String fileName) {
        File modelsDir = new File(context.getFilesDir(), "models");
        File file = new File(modelsDir, fileName);
        if (file.exists()) {
            return file.getAbsolutePath();
        }
        return null;
    }
    
    /**
     * Get registry instance for checking downloaded models
     */
    public DownloadRegistry getRegistry() {
        return registry;
    }
    
    /**
     * Extract quantization from filename (e.g., "Q4_K_M" from "model.Q4_K_M.gguf")
     */
    private String extractQuantization(String fileName) {
        String[] quants = {"Q2_K", "Q3_K_S", "Q3_K_M", "Q3_K_L", "Q4_0", "Q4_K_S", "Q4_K_M", 
                         "Q5_0", "Q5_K_S", "Q5_K_M", "Q6_K", "Q8_0", "IQ1_S", "IQ2_XXS", 
                         "IQ2_XS", "IQ3_XXS", "IQ3_XS", "IQ4_XS"};
        
        String upper = fileName.toUpperCase();
        for (String quant : quants) {
            if (upper.contains(quant)) {
                return quant;
            }
        }
        return "Q4_K_M"; // Default
    }
}

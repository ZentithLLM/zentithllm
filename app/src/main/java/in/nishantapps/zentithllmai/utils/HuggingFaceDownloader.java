package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import in.nishantapps.zentithllmai.models.DownloadItem;
import okhttp3.Call;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.ResponseBody;

public class HuggingFaceDownloader {
    private static final String TAG = "HFDownloader";
    private static final String HUGGINGFACE_BASE_URL = "https://huggingface.co";
    
    private Context context;
    private DownloadRegistry registry;
    private Map<Long, DownloadProgressListener> listenerMap;
    private Handler handler;
    private final Map<Long, DownloadTask> taskMap = new HashMap<>();
    private static final AtomicLong NEXT_ID = new AtomicLong(1000);
    private final OkHttpClient client;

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

        // Setup OkHttpClient with generous timeouts
        this.client = new OkHttpClient.Builder()
                .connectTimeout(30, TimeUnit.SECONDS)
                .readTimeout(60, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build();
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

        BufferedInputStream bin = null;
        BufferedOutputStream bout = null;
        File tmpFile = null;
        File finalFile = null;

        try {
            // Security Check 1: Sanitize Filename
            if (fileName.contains("..") || fileName.contains("/") || fileName.contains("\\")) {
                throw new SecurityException("Invalid filename: Path traversal attempt detected.");
            }

            // Security Check 2: Allowed Extensions
            if (!fileName.toLowerCase().endsWith(".gguf") && !fileName.toLowerCase().endsWith(".bin")) {
                 throw new SecurityException("Invalid file type: Only .gguf and .bin files are allowed.");
            }

            String urlStr = buildHuggingFaceUrl(repo, fileName);
            Request request = new Request.Builder()
                    .url(urlStr)
                    .header("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64)")
                    .build();

            // Execute request using OkHttp
            Call call = client.newCall(request);
            task.call = call; // Store call to allow cancellation

            Response response = call.execute();
            if (!response.isSuccessful()) {
                 throw new IOException("HTTP " + response.code() + " " + response.message());
            }

            ResponseBody body = response.body();
            if (body == null) throw new IOException("Empty response body");

            long total = body.contentLength();

            File modelsDir = new File(context.getFilesDir(), "models");
            if (!modelsDir.exists()) modelsDir.mkdirs();

            finalFile = new File(modelsDir, fileName);
            tmpFile = new File(modelsDir, fileName + ".part");
            if (tmpFile.exists()) tmpFile.delete();

            InputStream in = body.byteStream();
            bin = new BufferedInputStream(in);
            bout = new BufferedOutputStream(new FileOutputStream(tmpFile));

            // Performance: Increased buffer size to 64KB
            byte[] buffer = new byte[64 * 1024];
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
            bout.close();
            bout = null; // Prevent double close in finally

            // Security Check 3: GGUF Magic Number Check
            if (fileName.toLowerCase().endsWith(".gguf")) {
                if (!isValidGGUF(tmpFile)) {
                    throw new SecurityException("Invalid GGUF file: Magic number mismatch. File might be corrupted or malicious.");
                }
            }

            // Security Check 4: Calculate SHA-256 (and potentially verify if we had a trusted hash)
            String sha256 = calculateSHA256(tmpFile);
            Log.d(TAG, "Downloaded file SHA-256: " + sha256);

            // Rename temp to final
            if (finalFile.exists()) finalFile.delete();
            if (!tmpFile.renameTo(finalFile)) {
                // Fallback to move
                if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                     java.nio.file.Files.move(tmpFile.toPath(), finalFile.toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                } else {
                    // Manual copy for older APIs if rename fails (unlikely on internal storage)
                     throw new IOException("Failed to rename temp file to final destination");
                }
            }

            // Register with SHA-256
            registry.registerDownload(repo, fileName, finalFile.getAbsolutePath(), finalFile.length(), sha256);

            DownloadItem done = new DownloadItem(fileName, repo, "");
            done.downloadId = downloadId;
            done.totalBytes = finalFile.length();
            done.downloadedBytes = done.totalBytes;
            done.progress = 100;
            done.status = "Completed";
            done.isActive = false;
            if (listener != null) {
                final String finalPath = finalFile.getAbsolutePath();
                handler.post(() -> listener.onComplete(done, finalPath));
            }
        } catch (InterruptedException | IOException | SecurityException e) {
             // Cleanup
             if (tmpFile != null && tmpFile.exists()) tmpFile.delete();
             // Note: We don't delete finalFile if it existed before, only if we created it partially?
             // Logic above deletes finalFile before renaming, so if we fail before rename, we are good.

             String errorMessage = e.getMessage();
             if (e instanceof InterruptedException) errorMessage = "Cancelled";

             Log.e(TAG, "Download error: " + errorMessage, e);

             DownloadItem item = new DownloadItem(task.fileName, task.repo, "");
             item.downloadId = task.id;
             item.status = "Failed: " + errorMessage;
             if (listenerMap.get(task.id) != null) {
                 final String msg = errorMessage;
                 handler.post(() -> listenerMap.get(task.id).onError(item, msg));
             }
        } finally {
            try { if (bout != null) bout.close(); } catch (Exception ignore) {}
            try { if (bin != null) bin.close(); } catch (Exception ignore) {}
            if (task.call != null) task.call.cancel(); // Ensure connection is closed
            if (taskMap.containsKey(task.id)) taskMap.remove(task.id);
        }
    }

    private boolean isValidGGUF(File file) {
        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] magic = new byte[4];
            if (fis.read(magic) != 4) return false;
            // GGUF magic is "GGUF"
            return magic[0] == 'G' && magic[1] == 'G' && magic[2] == 'U' && magic[3] == 'F';
        } catch (IOException e) {
            Log.e(TAG, "Error checking GGUF magic", e);
            return false;
        }
    }

    private String calculateSHA256(File file) throws IOException {
        try (FileInputStream fis = new FileInputStream(file);
             BufferedInputStream bis = new BufferedInputStream(fis)) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = bis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
            byte[] hash = digest.digest();
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) hexString.append('0');
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new IOException("Failed to calculate SHA-256", e);
        }
    }

    private static class DownloadTask {
        final long id;
        final String repo;
        final String fileName;
        Thread thread;
        Call call; // To cancel OkHttp call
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
            if (task.call != null) task.call.cancel();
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
}

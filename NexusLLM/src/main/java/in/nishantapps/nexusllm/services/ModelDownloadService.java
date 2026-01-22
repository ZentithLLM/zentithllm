package in.nishantapps.zentithllmai.services;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.IBinder;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.core.app.NotificationManagerCompat;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.DownloadItem;
import in.nishantapps.zentithllmai.utils.HuggingFaceDownloader;

/**
 * Foreground service that downloads a model file and broadcasts progress updates.
 */
public class ModelDownloadService extends Service {

    public static final String ACTION_START = "in.nishantapps.zentithllmai.action.DOWNLOAD_START";
    public static final String ACTION_CANCEL = "in.nishantapps.zentithllmai.action.DOWNLOAD_CANCEL";
    public static final String ACTION_PROGRESS = "in.nishantapps.zentithllmai.action.DOWNLOAD_PROGRESS";
    public static final String EXTRA_REPO = "extra_repo";
    public static final String EXTRA_FILE = "extra_file";
    public static final String EXTRA_PROGRESS = "extra_progress";
    public static final String EXTRA_STATUS = "extra_status";
    public static final String EXTRA_DOWNLOAD_ID = "extra_download_id";

    private static final String CHANNEL_ID = "model_download_channel";

    private HuggingFaceDownloader downloader;
    private String currentRepo;
    private String currentFile;
    private java.util.Map<String, Long> activeDownloads = new java.util.HashMap<>();
    private int currentNotificationId = 42;

    @Override
    public void onCreate() {
        super.onCreate();
        downloader = new HuggingFaceDownloader(this);
        ensureChannel();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        if (ACTION_CANCEL.equals(intent.getAction())) {
            String fileToCancel = intent.getStringExtra(EXTRA_FILE);
            if (fileToCancel != null) {
                Long downloadId = activeDownloads.remove(fileToCancel);
                if (downloadId != null) {
                    downloader.cancelDownload(downloadId);
                }
                // Broadcast cancellation
                Intent progressIntent = new Intent(ACTION_PROGRESS);
                progressIntent.putExtra(EXTRA_FILE, fileToCancel);
                progressIntent.putExtra(EXTRA_REPO, intent.getStringExtra(EXTRA_REPO));
                progressIntent.putExtra(EXTRA_PROGRESS, 0);
                progressIntent.putExtra(EXTRA_STATUS, "Cancelled");
                progressIntent.putExtra(EXTRA_DOWNLOAD_ID, -1L);
                sendBroadcast(progressIntent);
            }
            stopForeground(false);
            stopSelf();
            return START_NOT_STICKY;
        }

        if (!ACTION_START.equals(intent.getAction())) {
            stopSelf();
            return START_NOT_STICKY;
        }

        currentRepo = intent.getStringExtra(EXTRA_REPO);
        currentFile = intent.getStringExtra(EXTRA_FILE);
        currentNotificationId = generateNotificationId(currentRepo, currentFile);

        if (currentRepo == null || currentFile == null) {
            stopSelf();
            return START_NOT_STICKY;
        }

        startForeground(currentNotificationId, buildNotification(0, "Preparing download", true));

        long downloadId = downloader.downloadModel(currentRepo, currentFile, new HuggingFaceDownloader.DownloadProgressListener() {
            @Override
            public void onProgress(DownloadItem item) {
                broadcastProgress(item);
                updateNotification(item.progress, item.status, false);
            }

            @Override
            public void onComplete(DownloadItem item, String filePath) {
                broadcastProgress(item);
                updateNotification(100, "Download complete", false);
                stopForeground(false);
                stopSelf();
            }

            @Override
            public void onError(DownloadItem item, String error) {
                broadcastError(item, error);
                updateNotification(item.progress, "Failed: " + error, false);
                stopForeground(false);
                stopSelf();
            }
        });

        if (downloadId != -1) {
            activeDownloads.put(currentFile, downloadId);
        }

        return START_NOT_STICKY;
    }

    private void broadcastProgress(DownloadItem item) {
        Intent progressIntent = new Intent(ACTION_PROGRESS);
        progressIntent.putExtra(EXTRA_FILE, item.fileName);
        progressIntent.putExtra(EXTRA_REPO, item.repo);
        progressIntent.putExtra(EXTRA_PROGRESS, item.progress);
        progressIntent.putExtra(EXTRA_STATUS, item.status);
        progressIntent.putExtra(EXTRA_DOWNLOAD_ID, item.downloadId);
        progressIntent.putExtra("notification_id", currentNotificationId);
        sendBroadcast(progressIntent);
    }

    private void broadcastError(DownloadItem item, String error) {
        Intent progressIntent = new Intent(ACTION_PROGRESS);
        progressIntent.putExtra(EXTRA_FILE, item.fileName);
        progressIntent.putExtra(EXTRA_REPO, item.repo);
        progressIntent.putExtra(EXTRA_PROGRESS, item.progress);
        progressIntent.putExtra(EXTRA_STATUS, "Failed: " + error);
        sendBroadcast(progressIntent);
    }

    private void ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Model Downloads",
                    NotificationManager.IMPORTANCE_HIGH
            );
            channel.setDescription("Model downloads in progress");
            channel.enableLights(true);
            channel.enableVibration(false);
            channel.setLightColor(Color.BLUE);
            NotificationManager nm = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            if (nm != null) {
                nm.createNotificationChannel(channel);
            }
        }
    }

    private Notification buildNotification(int progress, String status, boolean indeterminate) {
        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_download)
                .setContentTitle(currentFile != null ? currentFile : "Model download")
                .setContentText(status)
                .setOnlyAlertOnce(false)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setProgress(100, progress, indeterminate)
                .setColor(Color.parseColor("#6200EE"))
                .setAutoCancel(false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS);

        return builder.build();
    }

    private void updateNotification(int progress, String status, boolean indeterminate) {
        Notification notification = buildNotification(progress, status, indeterminate);
        NotificationManagerCompat.from(this).notify(currentNotificationId, notification);
    }

    private int generateNotificationId(String repo, String file) {
        String key = (repo != null ? repo : "") + "|" + (file != null ? file : "");
        return 1000 + Math.abs(key.hashCode() % 900000); // keep in a safe int range
    }

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }
}

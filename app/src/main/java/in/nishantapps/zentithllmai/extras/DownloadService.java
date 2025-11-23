package in.nishantapps.zentithllmai.extras;

import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Notification;
import android.app.PendingIntent; // Added import
import android.app.Service;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Build;
import android.os.IBinder;
import android.util.Log;

import androidx.annotation.Nullable;
import androidx.core.app.NotificationCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileWriter;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.TimeUnit;

import in.nishantapps.zentithllmai.activities.NewUIActivity;
import in.nishantapps.zentithllmai.models.Model;

// Glyph imports
import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

public class DownloadService extends Service {

    public static final String CHANNEL_ID = "download_channel";
    public static final int NOTIFICATION_ID = 1;

    public static final String ACTION_PROGRESS = "DOWNLOAD_PROGRESS";
    public static final String EXTRA_PROGRESS = "progress";
    public static final String EXTRA_SPEED = "speed";
    public static final String EXTRA_SIZE_LEFT = "size";
    public static final String ACTION_SPEED = "DOWNLOAD_SPEED";
    public static final String ACTION_SIZE = "DOWNLOAD_SIZE";
    public static final String ACTION_TIME = "DOWNLOAD_TIME_REMAINING";

    private static final String HF_TOKEN = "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";

    private boolean isDownloading = false;
    private long startTime;
    private long totalBytes;
    private long downloadedBytes;
    private long lastUpdateTime;
    private long lastDownloadedBytes;
    private volatile boolean cancelRequested = false;

    // Glyph variables
    private GlyphManager glyphManager;
    private GlyphManager.Callback glyphCallback;
    private boolean glyphInitialized = false;

    @Nullable
    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null) return START_NOT_STICKY;

        AppLogger.getInstance().init(this);
        AppLogger.getInstance().log("DownloadService started");
        createNotificationChannel();
        String fileName = intent.getStringExtra("fileName");
        String fileUrls = intent.getStringExtra("url");
        String modelName = intent.getStringExtra("modelName");
        String modelCompany = intent.getStringExtra("modelCompany");
        String modelSize = intent.getStringExtra("modelSize");
        String modelImage = intent.getStringExtra("modelImage");
        String modelDownloadUrl = intent.getStringExtra("modelDownloadUrl");

        Model model = new Model(modelImage, modelName, modelCompany, modelSize, modelDownloadUrl, true);
        AppLogger.getInstance().log("Model info: "+ model.toString() );

        // Create an Intent for the activity you want to start
        Intent notificationIntent = new Intent(this, NewUIActivity.class); // Assuming NewUIActivity
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        if (!isDownloading) {
            AppLogger.getInstance().log("Starting download for.: " + fileName);
            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle("Downloading " + model.getModelName())
                    .setContentText("Preparing download...")
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setProgress(100, 0, true) // Indeterminate progress
                    .setContentIntent(pendingIntent); // Added PendingIntent
            startForeground(NOTIFICATION_ID, builder.build());
            AppStartupInitializer.getBackgroundExecutor().submit(() -> downloadFile(fileName, fileUrls, model));
        }
        return START_NOT_STICKY;
    }

    @Override
    public void onCreate() {
        super.onCreate();
        // Initialize Glyph
        initGlyph();
        
        // Register broadcast receiver for cancel
        LocalBroadcastManager.getInstance(this).registerReceiver(new android.content.BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                if ("CANCEL_DOWNLOAD".equals(intent.getAction())) {
                    cancelRequested = true;
                }
            }
        }, new android.content.IntentFilter("CANCEL_DOWNLOAD"));
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        
        // Clear download state from SharedPreferences when service is destroyed
        clearDownloadStateOnDestroy();
        
        // Clean up Glyph resources
        if (glyphManager != null) {
            try {
                turnOffGlyph();
                glyphManager.closeSession();
                glyphManager.unInit();
            } catch (Exception e) {
                Log.e("DownloadService", "Error cleaning up Glyph", e);
            }
        }
        
        Log.i("DownloadService", "DownloadService destroyed");
    }
    
    /**
     * Saves download state to SharedPreferences for persistence across app restarts
     */
    private void saveDownloadStateToPrefs(String downloadUrl, String modelName) {
        try {
            android.content.SharedPreferences downloadPrefs = getSharedPreferences("download_prefs", MODE_PRIVATE);
            downloadPrefs.edit()
                    .putString("current_download_url", downloadUrl)
                    .putString("current_model_name", modelName)
                    .putBoolean("is_downloading", true)
                    .putLong("download_start_time", System.currentTimeMillis())
                    .apply();
            Log.i("DownloadService", "Saved download state to prefs: " + modelName);
        } catch (Exception e) {
            Log.e("DownloadService", "Error saving download state to prefs", e);
        }
    }

    /**
     * Clears download state from SharedPreferences when download completes/fails
     */
    private void clearDownloadStateFromPrefs() {
        try {
            android.content.SharedPreferences downloadPrefs = getSharedPreferences("download_prefs", MODE_PRIVATE);
            downloadPrefs.edit()
                    .remove("current_download_url")
                    .remove("current_model_name")
                    .putBoolean("is_downloading", false)
                    .remove("download_start_time")
                    .apply();
            Log.i("DownloadService", "Cleared download state from prefs");
        } catch (Exception e) {
            Log.e("DownloadService", "Error clearing download state from prefs", e);
        }
    }

    /**
     * Clears download state when service is destroyed to prevent stale states
     */
    private void clearDownloadStateOnDestroy() {
        try {
            android.content.SharedPreferences downloadPrefs = getSharedPreferences("download_prefs", MODE_PRIVATE);
            if (downloadPrefs.getBoolean("is_downloading", false)) {
                downloadPrefs.edit()
                        .remove("current_download_url")
                        .remove("current_model_name")
                        .putBoolean("is_downloading", false)
                        .remove("download_start_time")
                        .apply();
                Log.i("DownloadService", "Cleared download state on service destroy");
            }
        } catch (Exception e) {
            Log.e("DownloadService", "Error clearing download state on destroy", e);
        }
    }

    private void initGlyph() {
        try {
            glyphManager = GlyphManager.getInstance(getApplicationContext());
            glyphCallback = new GlyphManager.Callback() {
                @Override
                public void onServiceConnected(ComponentName componentName) {
                    try {
                        // Register based on device type
                        if (Common.is20111()) glyphManager.register(Glyph.DEVICE_20111);
                        else if (Common.is22111()) glyphManager.register(Glyph.DEVICE_22111);
                        else if (Common.is23111()) glyphManager.register(Glyph.DEVICE_23111);
                        else if (Common.is23113()) glyphManager.register(Glyph.DEVICE_23113);
                        else if (Common.is24111()) glyphManager.register(Glyph.DEVICE_24111);
                        
                        glyphManager.openSession();
                        glyphInitialized = true;
                        Log.i("DownloadService", "Glyph initialized successfully");
                    } catch (GlyphException e) {
                        Log.e("DownloadService", "Glyph initialization failed", e);
                    }
                }
                
                @Override
                public void onServiceDisconnected(ComponentName componentName) {
                    try {
                        glyphManager.closeSession();
                        glyphInitialized = false;
                    } catch (GlyphException e) {
                        Log.e("DownloadService", "Glyph session close failed", e);
                    }
                }
            };
            glyphManager.init(glyphCallback);
        } catch (Exception e) {
            Log.e("DownloadService", "Glyph setup failed", e);
        }
    }

    private void showGlyphProgress(int progress) {
        if (!glyphInitialized || glyphManager == null) return;

        try {
            GlyphFrame.Builder builder = glyphManager.getGlyphFrameBuilder();

            // Enable all 5 channels A–E (available on Nothing Phone (2) and newer)
            GlyphFrame frame = builder
                    .buildChannelA()
                    .buildChannelB()
                    .buildChannelC()
                    .buildChannelD()
                    .buildChannelE()
                    .buildPeriod(500)     // Required, but ignored by displayProgress
                    .buildCycles(1)       // Also ignored here
                    .build();

            // Display download progress as a bar across Glyph channels
            glyphManager.displayProgress(frame, progress);  // 0–100
        } catch (Exception e) {
            Log.e("DownloadService", "Failed to update Glyph progress", e);
        }
    }

    private void showGlyphDownloadStart() {
        if (!glyphInitialized || glyphManager == null) {
            return;
        }
        
        try {
            // Show a brief animation to indicate download start
            GlyphFrame.Builder builder = glyphManager.getGlyphFrameBuilder();
            GlyphFrame frame = builder
                    .buildChannelA()
                    .buildChannelB()
                    .buildPeriod(500)
                    .buildCycles(2)
                    .build();
            
            glyphManager.animate(frame);
        } catch (Exception e) {
            Log.e("DownloadService", "Failed to show Glyph download start", e);
        }
    }

    private void showGlyphDownloadComplete() {
        if (!glyphInitialized || glyphManager == null) {
            return;
        }
        
        try {
            // Show completion animation
            GlyphFrame.Builder builder = glyphManager.getGlyphFrameBuilder();
            GlyphFrame frame = builder
                    .buildChannelA()
                    .buildChannelB()
                    .buildChannelC()
                    .buildChannelD()
                    .buildChannelE()
                    .buildPeriod(200)
                    .buildCycles(3)
                    .build();
            
            glyphManager.animate(frame);
            
            // Turn off after animation
            new android.os.Handler().postDelayed(() -> {
                try {
                    glyphManager.turnOff();
                } catch (Exception e) {
                    Log.e("DownloadService", "Failed to turn off Glyph", e);
                }
            }, 1000);
        } catch (Exception e) {
            Log.e("DownloadService", "Failed to show Glyph download complete", e);
        }
    }

    private void turnOffGlyph() {
        if (glyphInitialized && glyphManager != null) {
            try {
                glyphManager.turnOff();
            } catch (Exception e) {
                Log.e("DownloadService", "Failed to turn off Glyph", e);
            }
        }
    }

    private void downloadFile(String fileName, String fileUrl, Model model) {
        isDownloading = true;
        startTime = System.currentTimeMillis();
        lastUpdateTime = startTime;
        lastDownloadedBytes = 0;
        cancelRequested = false;
        
        // Save download state to SharedPreferences for persistence
        saveDownloadStateToPrefs(fileUrl, model.getModelName());
        
        // Show download start animation on Glyph
        showGlyphDownloadStart();
        
        try {
            createNotificationChannel();
            Log.i("DownloadService", "Starting download for: " + fileName);

            // Create an Intent for the activity you want to start
            Intent notificationIntent = new Intent(this, NewUIActivity.class); // Assuming NewUIActivity
            PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

            NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                    .setContentTitle("Downloading " + model.getModelName())
                    .setContentText("Preparing download...")
                    .setSmallIcon(android.R.drawable.stat_sys_download)
                    .setPriority(NotificationCompat.PRIORITY_LOW)
                    .setOngoing(true)
                    .setOnlyAlertOnce(true)
                    .setProgress(100, 0, true) // Indeterminate progress
                    .setContentIntent(pendingIntent); // Added PendingIntent
            startForeground(NOTIFICATION_ID, builder.build());
            AppLogger.getInstance().log("Notification started for download");

            URL url = new URL(fileUrl);
            HttpURLConnection connection = (HttpURLConnection) url.openConnection();
            connection.setRequestProperty("Authorization", "Bearer " + HF_TOKEN);
            connection.connect();
            AppLogger.getInstance().log("Connected to URL: " + fileUrl);
            int responseCode = connection.getResponseCode();

            if (responseCode != HttpURLConnection.HTTP_OK) {
                AppLogger.getInstance().log("HTTP error: " + responseCode);
                Log.e("DownloadService", "HTTP error: " + responseCode);
                turnOffGlyph();
                stopSelf();
                return;
            }

            totalBytes = connection.getContentLengthLong();
            downloadedBytes = 0;
            InputStream input = new BufferedInputStream(connection.getInputStream(), 8192);
            AppLogger.getInstance().log("Total size of file: " + totalBytes + " bytes");
            // Send DOWNLOAD_STARTED broadcast to update UI
            Intent startIntent = new Intent("DOWNLOAD_STARTED");
            startIntent.putExtra("download_url", fileUrl);
            LocalBroadcastManager.getInstance(this).sendBroadcast(startIntent);
            File modelDir = new File(getFilesDir(), "llms/" + urlParser.getRepoName(model.getModelDownloadUrl()).split("\\.")[0].toLowerCase());
            if (!modelDir.exists()) modelDir.mkdirs();
            AppLogger.getInstance().log("Model directory created: " + modelDir.getAbsolutePath());
            File outFile = new File(modelDir, urlParser.getFilename(model.getModelDownloadUrl()));
            AppLogger.getInstance().log("Output file path: " + outFile.getAbsolutePath());
            if (outFile.exists() && outFile.length() == totalBytes) {
                Log.i("DownloadService", "File already exists: " + outFile.getAbsolutePath());
                turnOffGlyph();
                notifyAlreadyExists(fileName, model);
                return;
            }
            FileOutputStream output = new FileOutputStream(outFile);
            AppLogger.getInstance().log("Output file created: " + outFile.getAbsolutePath());
            byte[] data = new byte[4096];
            long total = 0;
            int count;
            long lastSpeedUpdate = startTime;
            long bytesSinceLastUpdate = 0;
            long lastGlyphUpdate = startTime;
            
            while ((count = input.read(data)) != -1) {
                if (cancelRequested) {
                    Log.i("DownloadService", "Download cancelled by user");
                    // Clear download state from SharedPreferences
                    clearDownloadStateFromPrefs();
                    // Send DOWNLOAD_CANCELLED broadcast
                    Intent cancelIntent = new Intent("DOWNLOAD_CANCELLED");
                    cancelIntent.putExtra("download_url", fileUrl);
                    LocalBroadcastManager.getInstance(this).sendBroadcast(cancelIntent);
                    turnOffGlyph();
                    stopSelf();
                    return;
                }
                total += count;
                output.write(data, 0, count);
                downloadedBytes += count;
                bytesSinceLastUpdate += count;
                long elapsedTime = System.currentTimeMillis() - startTime + 1;
                long speed = (total * 1000) / elapsedTime;
                int progress = (int) (totalBytes > 0 ? (total * 100 / totalBytes) : -1);
                
                // Update Glyph progress every 500ms to avoid too frequent updates
                long currentTime = System.currentTimeMillis();
                if (currentTime - lastGlyphUpdate >= 500) {
                    showGlyphProgress(progress);
                    lastGlyphUpdate = currentTime;
                }
                
                Intent progressIntent = new Intent(ACTION_PROGRESS);
                progressIntent.putExtra(EXTRA_SPEED, speed);
                progressIntent.putExtra(EXTRA_PROGRESS, progress);
                progressIntent.putExtra(EXTRA_SIZE_LEFT, totalBytes - total);
                LocalBroadcastManager.getInstance(this).sendBroadcast(progressIntent);
                if (totalBytes > 0) {
                    // Calculate time remaining for this update
                    long timeRemaining = -1;
                    if (elapsedTime > 0) {
                        double currentSpeedBps = (total * 1000.0) / elapsedTime;
                        if (currentSpeedBps > 0) {
                            long remainingBytes = totalBytes - total;
                            // Convert speed from bytes/second to bytes/millisecond for accurate calculation
                            double speedPerMs = currentSpeedBps / 1000.0;
                            timeRemaining = (long) (remainingBytes / speedPerMs); // milliseconds
                        }
                    }
                    builder.setProgress(100, progress, false)
                            .setContentText(String.format("Downloading: %d%% • %s • %s",
                                    progress,
                                    formatSpeed(speed),
                                    formatTimeRemaining(timeRemaining)));
                    // Ensure PendingIntent is set for updated notifications too
                    builder.setContentIntent(pendingIntent);
                    NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
                    manager.notify(NOTIFICATION_ID, builder.build());
                }
                if (currentTime - lastSpeedUpdate >= 1000) {
                    updateProgress(); // This will call updateNotification which also needs the PendingIntent
                    lastSpeedUpdate = currentTime;
                    bytesSinceLastUpdate = 0;
                }
            }
            output.flush();
            output.close();
            input.close();
            
            // Show download complete animation on Glyph
            showGlyphDownloadComplete();
            
            // Clear download state from SharedPreferences
            clearDownloadStateFromPrefs();
            
            // Send DOWNLOAD_COMPLETED broadcast
            Intent completeIntent = new Intent("DOWNLOAD_COMPLETED");
            completeIntent.putExtra("download_url", fileUrl);
            LocalBroadcastManager.getInstance(this).sendBroadcast(completeIntent);
            
            builder.setContentTitle("Download complete")
                    .setContentText(fileName + " downloaded")
                    .setProgress(0, 0, false)
                    .setOngoing(false)
                    .setContentIntent(pendingIntent) // Add PendingIntent to final notification
                    .setSmallIcon(android.R.drawable.stat_sys_download_done);
            Log.i("DownloadService", "Download complete: " + outFile.getAbsolutePath());
            NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
            manager.notify(NOTIFICATION_ID, builder.build());
            saveModelInfo(model);
            stopForeground(false);
            stopSelf();
        } catch (Exception e) {
            Log.e("DownloadService", "Download failed: " + e.getMessage(), e);
            AppLogger.getInstance().log("Download failed: " + e.getMessage());
            // Clear download state from SharedPreferences on error
            clearDownloadStateFromPrefs();
            turnOffGlyph();
            stopSelf();
        }
        isDownloading = false;
    }

    private void notifyAlreadyExists(String fileName, Model model) {
        Log.i("DownloadService", "File already exists.");
        AppLogger.getInstance().log("File already exists: " + fileName);

        Intent notificationIntent = new Intent(this, NewUIActivity.class); // Assuming NewUIActivity
        notificationIntent.putExtra("modelName", model.getModelName().replace(" ", "-"));
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Notification notification = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setContentTitle("Download Skipped")
                .setContentText(fileName + " already exists.")
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setContentIntent(pendingIntent) // Added PendingIntent
                .build();

        NotificationManager manager = (NotificationManager) getSystemService(Context.NOTIFICATION_SERVICE);
        manager.notify(NOTIFICATION_ID, notification);

        saveModelInfo(model);

        Intent intent = new Intent(this, NewUIActivity.class);
        intent.putExtra("modelName", model.getModelName().replace(" ", "-"));
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK); // ✅ FIXED
        startActivity(intent);

        stopForeground(false);
        stopSelf();
    }

    private void saveModelInfo(Model model) {
        try {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("modelName", model.getModelName());
            jsonObject.put("modelCompany", model.getModelCompany());
            jsonObject.put("modelSize", model.getModelSize());
            jsonObject.put("modelImage", model.getModelImage());
            jsonObject.put("modelDownloadUrl", model.getModelDownloadUrl());

            // Derive actual saved file name and directory consistently
            String repoName = urlParser.getRepoName(model.getModelDownloadUrl());
            String dirName = repoName.split("\\.")[0].toLowerCase();
            String onDeviceFileName = urlParser.getFilename(model.getModelDownloadUrl());

            jsonObject.put("modelOnDeviceName", onDeviceFileName);
            jsonObject.put("isDownloaded", true);

            AppLogger.getInstance().log("Saving model info: " + jsonObject.toString(4));

            File dir = new File(this.getFilesDir(), "llms/" + dirName);
            if (!dir.exists()) dir.mkdirs();
            AppLogger.getInstance().log("Model directory ensured: " + dir.getAbsolutePath());

            File jsonFile = new File(dir, "model_info.json");
            FileWriter fileWriter = new FileWriter(jsonFile, false);
            fileWriter.write(jsonObject.toString(4));
            AppLogger.getInstance().log("Writing model info to: " + jsonFile.getAbsolutePath());
            fileWriter.flush();
            fileWriter.close();

            Log.d("SaveModel", "Saved model info to: " + jsonFile.getAbsolutePath());
            AppLogger.getInstance().log("Model info saved successfully: " + model.getModelName());
        } catch (Exception e) {
            Log.e("SaveModel", "Error saving JSON file", e);
            AppLogger.getInstance().log("Error saving model info: " + e.getMessage());
        }
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID,
                    "Download Channel",
                    NotificationManager.IMPORTANCE_LOW
            );
            channel.setDescription("Shows download progress");
            AppLogger.getInstance().log("Creating notification channel: " + CHANNEL_ID);
            NotificationManager manager = getSystemService(NotificationManager.class);
            if (manager != null) {
                manager.createNotificationChannel(channel);
            }
        }
    }

    private void updateProgress() {
        int progress = (int) ((downloadedBytes * 100) / totalBytes);
        long currentTime = System.currentTimeMillis();
        long totalElapsedTime = currentTime - startTime;
        long timeDiff = currentTime - lastUpdateTime;
        long bytesDiff = downloadedBytes - lastDownloadedBytes;
        double currentSpeed = 0;
        if (timeDiff >= 100) { // Ensure timeDiff is not zero
            currentSpeed = (bytesDiff * 1000.0) / timeDiff;
        }
        long timeRemaining = -1;
        if (totalElapsedTime > 0 && downloadedBytes > 0) {
            double overallAverageSpeed = (downloadedBytes * 1000.0) / totalElapsedTime;
            double speedForEstimate = currentSpeed > 0 ? currentSpeed : overallAverageSpeed;
            if (speedForEstimate > 0) {
                long remainingBytes = totalBytes - downloadedBytes;
                double speedPerMs = speedForEstimate / 1000.0;
                timeRemaining = (long) (remainingBytes / speedPerMs);
            }
        }
        
        // Update Glyph progress
        showGlyphProgress(progress);
        
        NotificationCompat.Builder builder = updateNotification(
                String.format("Downloading: %d%%", progress),
                progress,
                formatSpeed(currentSpeed),
                formatTimeRemaining(timeRemaining)
        );
        // Ensure PendingIntent is set for notifications from updateProgress
        Intent notificationIntent = new Intent(this, NewUIActivity.class); // Assuming NewUIaCTIVITY
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        builder.setContentIntent(pendingIntent);

        startForeground(NOTIFICATION_ID, builder.build());
        Intent progressIntent = new Intent(ACTION_PROGRESS);
        progressIntent.putExtra(EXTRA_PROGRESS, progress);
        LocalBroadcastManager.getInstance(this).sendBroadcast(progressIntent);
        Intent speedIntent = new Intent(ACTION_SPEED);
        speedIntent.putExtra(EXTRA_SPEED, formatSpeed(currentSpeed));
        LocalBroadcastManager.getInstance(this).sendBroadcast(speedIntent);
        Intent sizeIntent = new Intent(ACTION_SIZE);
        sizeIntent.putExtra(EXTRA_SIZE_LEFT, formatBytes(downloadedBytes) + " / " + formatBytes(totalBytes));
        LocalBroadcastManager.getInstance(this).sendBroadcast(sizeIntent);
        Intent timeIntent = new Intent(ACTION_TIME);
        timeIntent.putExtra("time_remaining", formatTimeRemaining(timeRemaining));
        LocalBroadcastManager.getInstance(this).sendBroadcast(timeIntent);
        lastUpdateTime = currentTime;
        lastDownloadedBytes = downloadedBytes;
    }

    private String formatSpeed(double bytesPerSecond) {
        if (bytesPerSecond < 1024) return String.format("%.1f B/s", bytesPerSecond);
        if (bytesPerSecond < 1024 * 1024) return String.format("%.1f KB/s", bytesPerSecond / 1024);
        return String.format("%.1f MB/s", bytesPerSecond / (1024 * 1024));
    }

    private String formatBytes(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024));
        return String.format("%.1f GB", bytes / (1024.0 * 1024 * 1024));
    }

    private String formatTimeRemaining(long milliseconds) {
        if (milliseconds < 0) return "--:--";

        long hours = TimeUnit.MILLISECONDS.toHours(milliseconds);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(milliseconds) % 60;
        long seconds = TimeUnit.MILLISECONDS.toSeconds(milliseconds) % 60;

        if (hours > 0) {
            return String.format("%02d:%02d:%02d", hours, minutes, seconds);
        } else {
            return String.format("%02d:%02d", minutes, seconds);
        }
    }

    private NotificationCompat.Builder updateNotification(String message, int progress, String speed, String timeRemaining) {
         // The PendingIntent should be created and set where this method is called,
         // or passed as a parameter if it needs to be dynamic.
         // For simplicity, we'll assume NewUIActivity for now and create it here.
        Intent notificationIntent = new Intent(this, NewUIActivity.class);
        PendingIntent pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        NotificationCompat.Builder builder = new NotificationCompat.Builder(this, CHANNEL_ID)
                .setSmallIcon(android.R.drawable.stat_sys_download)
                .setContentTitle("Downloading Model")
                .setContentText(String.format("%s • %s • %s", message, speed, timeRemaining))
                .setProgress(100, progress, false)
                .setContentIntent(pendingIntent) // Added PendingIntent
                .setPriority(NotificationCompat.PRIORITY_LOW);
        return builder;
    }
}

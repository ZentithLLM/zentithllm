package `in`.nishantapps.nexusllm.services

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.models.DownloadItem
import `in`.nishantapps.nexusllm.utils.HuggingFaceDownloader
import kotlin.math.abs

/**
 * Foreground service that downloads a model file and broadcasts progress updates.
 */
class ModelDownloadService : Service() {
    private var downloader: HuggingFaceDownloader? = null
    private var currentRepo: String? = null
    private var currentFile: String? = null
    private val activeDownloads: MutableMap<String?, Long?> = HashMap<String?, Long?>()
    private var currentNotificationId = 42

    override fun onCreate() {
        super.onCreate()
        downloader = HuggingFaceDownloader(this)
        ensureChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (ACTION_CANCEL == intent.getAction()) {
            val fileToCancel = intent.getStringExtra(EXTRA_FILE)
            if (fileToCancel != null) {
                val downloadId = activeDownloads.remove(fileToCancel)
                if (downloadId != null) {
                    downloader!!.cancelDownload(downloadId)
                }
                // Broadcast cancellation
                val progressIntent = Intent(ACTION_PROGRESS)
                progressIntent.putExtra(EXTRA_FILE, fileToCancel)
                progressIntent.putExtra(EXTRA_REPO, intent.getStringExtra(EXTRA_REPO))
                progressIntent.putExtra(EXTRA_PROGRESS, 0)
                progressIntent.putExtra(EXTRA_STATUS, "Cancelled")
                progressIntent.putExtra(EXTRA_DOWNLOAD_ID, -1L)
                sendBroadcast(progressIntent)
            }
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        if (ACTION_START != intent.getAction()) {
            stopSelf()
            return START_NOT_STICKY
        }

        currentRepo = intent.getStringExtra(EXTRA_REPO)
        currentFile = intent.getStringExtra(EXTRA_FILE)
        currentNotificationId = generateNotificationId(currentRepo, currentFile)

        if (currentRepo == null || currentFile == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        startForeground(currentNotificationId, buildNotification(0, "Preparing download", true))

        val downloadId = downloader!!.downloadModel(
            currentRepo,
            currentFile,
            object : HuggingFaceDownloader.DownloadProgressListener {
                override fun onProgress(item: DownloadItem?) {
                    if (item != null) {
                        broadcastProgress(item)
                        updateNotification(item.progress, item.status, false)
                    }
                }

                override fun onComplete(item: DownloadItem?, filePath: String?) {
                    if (item != null) {
                        broadcastProgress(item)
                    }
                    updateNotification(100, "Download complete", false)
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }

                override fun onError(item: DownloadItem?, error: String?) {
                    if (item != null) {
                        broadcastError(item, error)
                        updateNotification(item.progress, "Failed: " + error, false)
                    } else {
                        updateNotification(0, "Failed: " + error, false)
                    }
                    stopForeground(STOP_FOREGROUND_REMOVE)
                    stopSelf()
                }
            })

        if (downloadId != -1L) {
            activeDownloads.put(currentFile, downloadId)
        }

        return START_NOT_STICKY
    }

    private fun broadcastProgress(item: DownloadItem) {
        val progressIntent = Intent(ACTION_PROGRESS)
        progressIntent.putExtra(EXTRA_FILE, item.fileName)
        progressIntent.putExtra(EXTRA_REPO, item.repo)
        progressIntent.putExtra(EXTRA_PROGRESS, item.progress)
        progressIntent.putExtra(EXTRA_STATUS, item.status)
        progressIntent.putExtra(EXTRA_DOWNLOAD_ID, item.downloadId)
        progressIntent.putExtra("notification_id", currentNotificationId)
        sendBroadcast(progressIntent)
    }

    private fun broadcastError(item: DownloadItem, error: String?) {
        val progressIntent = Intent(ACTION_PROGRESS)
        progressIntent.putExtra(EXTRA_FILE, item.fileName)
        progressIntent.putExtra(EXTRA_REPO, item.repo)
        progressIntent.putExtra(EXTRA_PROGRESS, item.progress)
        progressIntent.putExtra(EXTRA_STATUS, "Failed: " + error)
        sendBroadcast(progressIntent)
    }

    private fun ensureChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Model Downloads",
            NotificationManager.IMPORTANCE_HIGH
        )
        channel.setDescription("Model downloads in progress")
        channel.enableLights(true)
        channel.enableVibration(false)
        channel.setLightColor(Color.BLUE)
        val nm = getSystemService(NOTIFICATION_SERVICE) as NotificationManager?
        if (nm != null) {
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        progress: Int,
        status: String?,
        indeterminate: Boolean
    ): Notification {
        val builder: NotificationCompat.Builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_download)
            .setContentTitle(if (currentFile != null) currentFile else "Model download")
            .setContentText(status)
            .setOnlyAlertOnce(false)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setProgress(100, progress, indeterminate)
            .setColor(Color.parseColor("#6200EE"))
            .setAutoCancel(false)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)

        return builder.build()
    }

    private fun updateNotification(progress: Int, status: String?, indeterminate: Boolean) {
        val notification = buildNotification(progress, status, indeterminate)
        if (androidx.core.app.ActivityCompat.checkSelfPermission(
                this,
                android.Manifest.permission.POST_NOTIFICATIONS
            ) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        NotificationManagerCompat.from(this).notify(currentNotificationId, notification)
    }

    private fun generateNotificationId(repo: String?, file: String?): Int {
        val key = (if (repo != null) repo else "") + "|" + (if (file != null) file else "")
        return 1000 + abs(key.hashCode() % 900000) // keep in a safe int range
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    companion object {
        const val ACTION_START: String = "in.nishantapps.zentithllmai.action.DOWNLOAD_START"
        const val ACTION_CANCEL: String = "in.nishantapps.zentithllmai.action.DOWNLOAD_CANCEL"
        const val ACTION_PROGRESS: String = "in.nishantapps.zentithllmai.action.DOWNLOAD_PROGRESS"
        const val EXTRA_REPO: String = "extra_repo"
        const val EXTRA_FILE: String = "extra_file"
        const val EXTRA_PROGRESS: String = "extra_progress"
        const val EXTRA_STATUS: String = "extra_status"
        const val EXTRA_DOWNLOAD_ID: String = "extra_download_id"

        private const val CHANNEL_ID = "model_download_channel"
    }
}

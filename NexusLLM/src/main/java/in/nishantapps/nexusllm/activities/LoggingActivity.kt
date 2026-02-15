package `in`.nishantapps.nexusllm.activities

import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.utils.HFModelScraper
import java.text.SimpleDateFormat
import java.util.Date

class LoggingActivity : AppCompatActivity() {
    private var logsTextView: TextView? = null
    private var logsScrollView: ScrollView? = null
    private var startScrapeButton: Button? = null
    private var clearLogsButton: Button? = null
    private var uploadFirestoreButton: Button? = null
    private var isScrapingRunning = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        this.enableEdgeToEdge()
        setContentView(R.layout.activity_logging)

        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById<View>(R.id.main),
            { v: View, insets: WindowInsetsCompat ->
                val systemBars = insets.getInsets(
                    WindowInsetsCompat.Type.systemBars()
                )
                v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
                insets
            })

        logsTextView = findViewById<TextView>(R.id.logs_text_view)
        logsScrollView = findViewById<ScrollView>(R.id.logs_scroll_view)
        startScrapeButton = findViewById<Button>(R.id.btn_start_scrape)
        clearLogsButton = findViewById<Button>(R.id.btn_clear_logs)
        uploadFirestoreButton = findViewById<Button>(R.id.btn_upload_firestore)

        startScrapeButton!!.setOnClickListener { startHFModelScraping() }
        clearLogsButton!!.setOnClickListener { clearLogs() }
        uploadFirestoreButton!!.setOnClickListener { uploadToFirestore() }

        addLog("HuggingFace Model Scraper & Firestore Uploader")
        addLog("=============================================")
        addLog("Tap 'Start Scraping' to fetch models from HuggingFace")
        addLog("This will collect data for at least 400 model files")
        addLog("")
    }

    private fun startHFModelScraping() {
        if (isScrapingRunning) {
            Toast.makeText(this, "Scraping already in progress", Toast.LENGTH_SHORT).show()
            return
        }

        isScrapingRunning = true
        startScrapeButton!!.setEnabled(false)
        addLog("\n[START] Initiating HuggingFace model scraping...")

        val scraper = HFModelScraper(this, object : HFModelScraper.ScraperCallback {
            override fun onLog(message: String?) {
                addLog(message)
            }

            override fun onProgress(current: Int, total: Int) {
                addLog("[PROGRESS] Models collected: " + current + "/" + total)
            }

            override fun onComplete(totalModels: Int) {
                addLog("\n[COMPLETE] Scraping finished!")
                addLog("Total models collected: " + totalModels)
                addLog("Models are ready to be uploaded to Firestore")
                isScrapingRunning = false
                startScrapeButton!!.setEnabled(true)
                uploadFirestoreButton!!.setEnabled(true)
            }

            override fun onError(errorMessage: String?) {
                addLog("\n[ERROR] " + errorMessage)
                isScrapingRunning = false
                startScrapeButton!!.setEnabled(true)
            }
        })

        scraper.startScraping()
    }

    private fun uploadToFirestore() {
        addLog("\n[START] Uploading models to Firestore...")
        uploadFirestoreButton!!.setEnabled(false)

        HFModelScraper.uploadCollectedModelsToFirestore(this, object : HFModelScraper.FirestoreCallback {
            override fun onLog(message: String?) {
                addLog(message)
            }

            override fun onProgress(current: Int, total: Int) {
                addLog("[UPLOAD] " + current + "/" + total + " documents uploaded")
            }

            override fun onComplete() {
                addLog("\n[COMPLETE] All models uploaded to Firestore successfully!")
                uploadFirestoreButton!!.setEnabled(true)
            }

            override fun onError(errorMessage: String?) {
                addLog("\n[ERROR] Firestore upload failed: " + errorMessage)
                uploadFirestoreButton!!.setEnabled(true)
            }
        })
    }

    private fun clearLogs() {
        logsTextView!!.setText("")
        addLog("Logs cleared\n")
    }

    private fun addLog(message: String?) {
        runOnUiThread {
            val currentText = logsTextView!!.getText().toString()
            val timestamp = "[" + SimpleDateFormat.getTimeInstance(SimpleDateFormat.MEDIUM)
                .format(Date()) + "] "
            logsTextView!!.setText(currentText + timestamp + message + "\n")


            // Auto-scroll to bottom
            logsScrollView!!.post { logsScrollView!!.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }
}

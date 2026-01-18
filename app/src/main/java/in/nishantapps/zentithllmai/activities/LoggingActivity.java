package in.nishantapps.zentithllmai.activities;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.utils.HFModelScraper;

public class LoggingActivity extends AppCompatActivity {
    
    private TextView logsTextView;
    private ScrollView logsScrollView;
    private Button startScrapeButton;
    private Button clearLogsButton;
    private Button uploadFirestoreButton;
    private boolean isScrapingRunning = false;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_logging);
        
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        logsTextView = findViewById(R.id.logs_text_view);
        logsScrollView = findViewById(R.id.logs_scroll_view);
        startScrapeButton = findViewById(R.id.btn_start_scrape);
        clearLogsButton = findViewById(R.id.btn_clear_logs);
        uploadFirestoreButton = findViewById(R.id.btn_upload_firestore);
        
        startScrapeButton.setOnClickListener(v -> startHFModelScraping());
        clearLogsButton.setOnClickListener(v -> clearLogs());
        uploadFirestoreButton.setOnClickListener(v -> uploadToFirestore());
        
        addLog("HuggingFace Model Scraper & Firestore Uploader");
        addLog("=============================================");
        addLog("Tap 'Start Scraping' to fetch models from HuggingFace");
        addLog("This will collect data for at least 400 model files");
        addLog("");
    }
    
    private void startHFModelScraping() {
        if (isScrapingRunning) {
            Toast.makeText(this, "Scraping already in progress", Toast.LENGTH_SHORT).show();
            return;
        }
        
        isScrapingRunning = true;
        startScrapeButton.setEnabled(false);
        addLog("\n[START] Initiating HuggingFace model scraping...");
        
        HFModelScraper scraper = new HFModelScraper(this, new HFModelScraper.ScraperCallback() {
            @Override
            public void onLog(String message) {
                addLog(message);
            }
            
            @Override
            public void onProgress(int current, int total) {
                addLog("[PROGRESS] Models collected: " + current + "/" + total);
            }
            
            @Override
            public void onComplete(int totalModels) {
                addLog("\n[COMPLETE] Scraping finished!");
                addLog("Total models collected: " + totalModels);
                addLog("Models are ready to be uploaded to Firestore");
                isScrapingRunning = false;
                startScrapeButton.setEnabled(true);
                uploadFirestoreButton.setEnabled(true);
            }
            
            @Override
            public void onError(String errorMessage) {
                addLog("\n[ERROR] " + errorMessage);
                isScrapingRunning = false;
                startScrapeButton.setEnabled(true);
            }
        });
        
        scraper.startScraping();
    }
    
    private void uploadToFirestore() {
        addLog("\n[START] Uploading models to Firestore...");
        uploadFirestoreButton.setEnabled(false);
        
        HFModelScraper.uploadCollectedModelsToFirestore(this, new HFModelScraper.FirestoreCallback() {
            @Override
            public void onLog(String message) {
                addLog(message);
            }
            
            @Override
            public void onProgress(int current, int total) {
                addLog("[UPLOAD] " + current + "/" + total + " documents uploaded");
            }
            
            @Override
            public void onComplete() {
                addLog("\n[COMPLETE] All models uploaded to Firestore successfully!");
                uploadFirestoreButton.setEnabled(true);
            }
            
            @Override
            public void onError(String errorMessage) {
                addLog("\n[ERROR] Firestore upload failed: " + errorMessage);
                uploadFirestoreButton.setEnabled(true);
            }
        });
    }
    
    private void clearLogs() {
        logsTextView.setText("");
        addLog("Logs cleared\n");
    }
    
    private void addLog(String message) {
        runOnUiThread(() -> {
            String currentText = logsTextView.getText().toString();
            String timestamp = "[" + java.text.SimpleDateFormat.getTimeInstance(java.text.SimpleDateFormat.MEDIUM).format(new java.util.Date()) + "] ";
            logsTextView.setText(currentText + timestamp + message + "\n");
            
            // Auto-scroll to bottom
            logsScrollView.post(() -> logsScrollView.fullScroll(ScrollView.FOCUS_DOWN));
        });
    }
}

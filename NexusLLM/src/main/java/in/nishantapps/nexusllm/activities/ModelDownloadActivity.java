package in.nishantapps.zentithllmai.activities;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.DownloadAdapter;
import in.nishantapps.zentithllmai.models.DownloadItem;
import in.nishantapps.zentithllmai.utils.HuggingFaceDownloader;

public class ModelDownloadActivity extends AppCompatActivity implements DownloadAdapter.OnDownloadActionListener {

    private static final int REQUEST_CODE_BROWSE = 100;

    private TextInputEditText repoInput, fileNameInput;
    private MaterialButton btnBrowseFiles, btnDownload;
    private RecyclerView downloadsRecycler;
    private TextView emptyStateText;
    
    private HuggingFaceDownloader downloader;
    private DownloadAdapter adapter;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_model_download);

        initializeViews();
        setupRecyclerView();
        setupListeners();
        
        downloader = new HuggingFaceDownloader(this);
    }

    private void initializeViews() {
        repoInput = findViewById(R.id.model_repo_input);
        fileNameInput = findViewById(R.id.file_name_input);
        btnBrowseFiles = findViewById(R.id.btn_browse_files);
        btnDownload = findViewById(R.id.btn_download);
        downloadsRecycler = findViewById(R.id.downloads_recycler);
        emptyStateText = findViewById(R.id.empty_state_text);
    }

    private void setupRecyclerView() {
        adapter = new DownloadAdapter(this);
        downloadsRecycler.setLayoutManager(new LinearLayoutManager(this));
        downloadsRecycler.setAdapter(adapter);
        
        updateEmptyState();
    }

    private void setupListeners() {
        btnBrowseFiles.setOnClickListener(v -> showModelBrowser());
        btnDownload.setOnClickListener(v -> startDownload());
    }

    private void showModelBrowser() {
        Intent intent = new Intent(this, ModelBrowserActivity.class);
        intent.putExtra("inlineDownload", false);
        startActivityForResult(intent, REQUEST_CODE_BROWSE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == REQUEST_CODE_BROWSE && resultCode == RESULT_OK && data != null) {
            String repo = data.getStringExtra("repo");
            String fileName = data.getStringExtra("fileName");
            if (repo != null && fileName != null) {
                repoInput.setText(repo);
                fileNameInput.setText(fileName);
            }
        }
    }

    private void startDownload() {
        String repo = repoInput.getText() != null ? repoInput.getText().toString().trim() : "";
        String fileName = fileNameInput.getText() != null ? fileNameInput.getText().toString().trim() : "";

        // Validate inputs
        if (TextUtils.isEmpty(repo)) {
            Toast.makeText(this, "Please enter a HuggingFace repository", Toast.LENGTH_SHORT).show();
            return;
        }

        if (TextUtils.isEmpty(fileName)) {
            Toast.makeText(this, "Please enter a file name", Toast.LENGTH_SHORT).show();
            return;
        }

        // Validate file extension
        if (!fileName.endsWith(".gguf") && !fileName.endsWith(".task")) {
            Toast.makeText(this, "Only .gguf and .task files are supported", Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if file already exists
        if (downloader.fileExists(fileName)) {
            new AlertDialog.Builder(this)
                .setTitle("File Exists")
                .setMessage("A file with this name already exists. Download anyway?")
                .setPositiveButton("Yes", (dialog, which) -> performDownload(repo, fileName))
                .setNegativeButton("Cancel", null)
                .show();
            return;
        }

        performDownload(repo, fileName);
    }

    private void performDownload(String repo, String fileName) {
        // Create download item
        DownloadItem downloadItem = new DownloadItem(fileName, repo, "");

        // Add to adapter
        adapter.addDownload(downloadItem);
        updateEmptyState();

        // Start download - using array to allow modification in inner class
        final long[] downloadIdHolder = new long[1];
        downloadIdHolder[0] = downloader.downloadModel(repo, fileName, new HuggingFaceDownloader.DownloadProgressListener() {
            @Override
            public void onProgress(DownloadItem item) {
                runOnUiThread(() -> {
                    int position = adapter.findDownloadPosition(downloadIdHolder[0]);
                    if (position >= 0) {
                        adapter.updateDownload(position, item);
                    }
                });
            }

            @Override
            public void onComplete(DownloadItem item, String filePath) {
                runOnUiThread(() -> {
                    Toast.makeText(ModelDownloadActivity.this, 
                        "Download completed: " + item.fileName, Toast.LENGTH_LONG).show();
                    
                    // Update final state
                    int position = adapter.findDownloadPosition(downloadIdHolder[0]);
                    if (position >= 0) {
                        adapter.updateDownload(position, item);
                    }

                    // Could refresh the downloaded models list here
                    // Or save to ModelStorage
                });
            }

            @Override
            public void onError(DownloadItem item, String error) {
                runOnUiThread(() -> {
                    Toast.makeText(ModelDownloadActivity.this, 
                        "Download failed: " + error, Toast.LENGTH_LONG).show();
                    
                    int position = adapter.findDownloadPosition(downloadIdHolder[0]);
                    if (position >= 0) {
                        item.status = "Failed: " + error;
                        adapter.updateDownload(position, item);
                    }
                });
            }
        });

        downloadItem.downloadId = downloadIdHolder[0];

        Toast.makeText(this, "Download started for " + fileName, Toast.LENGTH_SHORT).show();
        
        // Clear inputs
        repoInput.setText("");
        fileNameInput.setText("");
    }

    @Override
    public void onCancelDownload(DownloadItem item) {
        new AlertDialog.Builder(this)
            .setTitle("Cancel Download")
            .setMessage("Are you sure you want to cancel downloading " + item.fileName + "?")
            .setPositiveButton("Yes", (dialog, which) -> {
                downloader.cancelDownload(item.downloadId);
                int position = adapter.findDownloadPosition(item.downloadId);
                if (position >= 0) {
                    adapter.removeDownload(position);
                    updateEmptyState();
                }
                Toast.makeText(this, "Download cancelled", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("No", null)
            .show();
    }

    private void updateEmptyState() {
        if (adapter.getItemCount() == 0) {
            emptyStateText.setVisibility(View.VISIBLE);
            downloadsRecycler.setVisibility(View.GONE);
        } else {
            emptyStateText.setVisibility(View.GONE);
            downloadsRecycler.setVisibility(View.VISIBLE);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Downloads will continue in background via DownloadManager
    }
}

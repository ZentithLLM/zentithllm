package in.nishantapps.zentithllmai;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.play.core.splitinstall.SplitInstallManager;
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory;
import com.google.android.play.core.splitinstall.SplitInstallRequest;
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener;
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus;

public class MainActivity extends AppCompatActivity {

    private SplitInstallManager splitInstallManager;
    private static final String NEXUS_LLM_MODULE = "NexusLLM";
    private int mySessionId = 0;
    private android.widget.ProgressBar progressBar;
    private android.widget.TextView progressText;

    private final SplitInstallStateUpdatedListener listener = state -> {
        if (mySessionId == 0 || state.sessionId() == mySessionId) {
            switch (state.status()) {
                case SplitInstallSessionStatus.DOWNLOADING:
                    // Display loading progress
                    long totalBytes = state.totalBytesToDownload();
                    long progress = state.bytesDownloaded();

                    Log.i("MainActivity", "Downloading: " + progress + "/" + totalBytes);
                    // Update progress bar here
                    if (totalBytes > 0) {
                        int p = (int) ((progress * 100) / totalBytes);
                        if (progressBar != null) {
                            progressBar.setIndeterminate(false);
                            progressBar.setProgress(p);
                        }
                        if (progressText != null) {
                            String progressMb = String.format("%.2f MB", progress / (1024.0 * 1024.0));
                            String totalMb = String.format("%.2f MB", totalBytes / (1024.0 * 1024.0));
                            progressText.setText(progressMb + " / " + totalMb);
                        }
                    }
                    break;
                case SplitInstallSessionStatus.INSTALLED:
                    launchChatActivity();
                    break;
                case SplitInstallSessionStatus.FAILED:
                    Toast.makeText(this, "Installation Failed: " + state.errorCode(), Toast.LENGTH_SHORT).show();
                    break;
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        splitInstallManager = SplitInstallManagerFactory.create(this);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        progressBar = findViewById(R.id.progressBar);
        progressText = findViewById(R.id.textView3);

        loadNexusLLMModule();
    }

    @Override
    protected void onResume() {
        super.onResume();
        splitInstallManager.registerListener(listener);
    }

    @Override
    protected void onPause() {
        splitInstallManager.unregisterListener(listener);
        super.onPause();
    }

    private void loadNexusLLMModule() {
        if (splitInstallManager.getInstalledModules().contains(NEXUS_LLM_MODULE)) {
            launchChatActivity();
            return;
        }

        SplitInstallRequest request = SplitInstallRequest.newBuilder()
                .addModule(NEXUS_LLM_MODULE)
                .build();

        splitInstallManager.startInstall(request)
                .addOnSuccessListener(sessionId -> mySessionId = sessionId)
                .addOnFailureListener(exception -> {
                   Toast.makeText(this, "Error: " + exception.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void launchChatActivity() {
        Intent intent = new Intent();
        intent.setClassName(getPackageName(), "in.nishantapps.nexusllm.activities.ChatActivity");
        startActivity(intent);
        finishAffinity();
    }
}
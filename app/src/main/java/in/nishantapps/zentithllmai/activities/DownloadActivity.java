package in.nishantapps.zentithllmai.activities;

import android.Manifest;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.progressindicator.LinearProgressIndicator;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.extras.DownloadService;

// Glyph SDK imports
import com.google.firebase.analytics.FirebaseAnalytics;
import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

public class DownloadActivity extends AppCompatActivity {

    LinearProgressIndicator downloadProgress;
    TextView speedText, sizeLeftText, timeRemainingText;

    private GlyphManager glyphManager;
    private GlyphManager.Callback glyphCallback;
    private boolean glyphInitialized = false;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction() != null) {
                switch (intent.getAction()) {
                    case DownloadService.ACTION_PROGRESS:
                        int progress = intent.getIntExtra(DownloadService.EXTRA_PROGRESS, 0);
                        downloadProgress.setProgressCompat(progress, true);
                        showGlyphProgress(progress); // Show Glyph progress
                        break;
                    case DownloadService.ACTION_SPEED:
                        String speed = intent.getStringExtra(DownloadService.EXTRA_SPEED);
                        if (speed != null) speedText.setText(speed);
                        break;
                    case DownloadService.ACTION_SIZE:
                        String size = intent.getStringExtra(DownloadService.EXTRA_SIZE_LEFT);
                        if (size != null) sizeLeftText.setText(size);
                        break;
                    case DownloadService.ACTION_TIME:
                        String timeRemaining = intent.getStringExtra("time_remaining");
                        if (timeRemaining != null) timeRemainingText.setText("Time remaining: " + timeRemaining);
                        break;
                    case "DOWNLOAD_COMPLETE":
                        finish();
                        break;
                }
            }
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_download);
        AppLogger.getInstance().init(this);
        AppLogger.getInstance().log("DownloadActivity created");

        downloadProgress = findViewById(R.id.downloadProgress);
        speedText = findViewById(R.id.speedText);
        sizeLeftText = findViewById(R.id.sizeLeftText);
        timeRemainingText = findViewById(R.id.timeRemainingText);

        FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            AppLogger.getInstance().log("Requesting notification permission for Android 13+");
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
        }

        // Initialize Glyph
        initGlyph();

        // Get data from intent
        String fileName = getIntent().getStringExtra("fileName");
        String url = getIntent().getStringExtra("url");
        String modelName = getIntent().getStringExtra("modelName");
        String modelCompany = getIntent().getStringExtra("modelCompany");
        String modelSize = getIntent().getStringExtra("modelSize");
        String modelImage = getIntent().getStringExtra("modelImage");
        String modelDownloadUrl = getIntent().getStringExtra("modelDownloadUrl");

        // Start download service
        Intent intent = new Intent(this, DownloadService.class);
        intent.putExtra("url", url);
        intent.putExtra("fileName", fileName);
        intent.putExtra("modelName", modelName);
        intent.putExtra("modelCompany", modelCompany);
        intent.putExtra("modelSize", modelSize);
        intent.putExtra("modelImage", modelImage);
        intent.putExtra("modelDownloadUrl", modelDownloadUrl);
        startService(intent);

        // Register broadcasts
        IntentFilter filter = new IntentFilter();
        filter.addAction(DownloadService.ACTION_PROGRESS);
        filter.addAction(DownloadService.ACTION_SPEED);
        filter.addAction(DownloadService.ACTION_SIZE);
        filter.addAction(DownloadService.ACTION_TIME);
        filter.addAction("DOWNLOAD_COMPLETE");
        LocalBroadcastManager.getInstance(this).registerReceiver(receiver, filter);

        // Optional: Trigger manual Glyph animation after 3 seconds for testing
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            if (glyphInitialized) {
                try {
                    GlyphFrame testFrame = glyphManager.getGlyphFrameBuilder()
                            .buildChannelA()
                            .buildChannelB()
                            .buildChannelC()
                            .buildPeriod(500)
                            .buildCycles(2)
                            .build();
                    glyphManager.animate(testFrame);
                    Log.d("GlyphDebug", "Test animation triggered");
                } catch (Exception e) {
                    Log.e("GlyphDebug", "Test animation failed", e);
                }
            } else {
                Log.e("GlyphDebug", "Glyph not initialized for test");
            }
        }, 3000);
    }

    private void initGlyph() {
        Log.i("GlyphDebug", "Initializing Glyph SDK...");
        try {
            glyphManager = GlyphManager.getInstance(getApplicationContext());
            glyphCallback = new GlyphManager.Callback() {
                @Override
                public void onServiceConnected(ComponentName name) {
                    try {
                        glyphManager.register(Glyph.DEVICE_23113); // For Nothing Phone (2a)
                        glyphManager.openSession();
                        glyphInitialized = true;
                        Log.d("GlyphDebug", "Glyph session opened on Phone 2a ✅");
                    } catch (GlyphException e) {
                        Log.e("GlyphDebug", "Failed to init Glyph session", e);
                    }
                }

                @Override
                public void onServiceDisconnected(ComponentName name) {
                    try {
                        glyphManager.closeSession();
                        glyphInitialized = false;
                    } catch (GlyphException e) {
                        Log.e("GlyphDebug", "Glyph disconnect failed", e);
                    }
                }
            };
            glyphManager.init(glyphCallback);
        } catch (Exception e) {
            Log.e("GlyphDebug", "Glyph init failed", e);
        }
    }

    private void showGlyphProgress(int progress) {
        if (!glyphInitialized || glyphManager == null) return;
        try {
            GlyphFrame frame = glyphManager.getGlyphFrameBuilder()
                    .buildChannelA()
                    .buildChannelB()
                    .buildChannelC()
                    .buildChannelD()
                    .buildChannelE()
                    .buildPeriod(100)
                    .buildCycles(1)
                    .build();
            glyphManager.displayProgress(frame, progress);
            Log.d("GlyphDebug", "Showing progress: " + progress);
        } catch (Exception e) {
            Log.e("GlyphDebug", "Failed to show Glyph progress", e);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        LocalBroadcastManager.getInstance(this).unregisterReceiver(receiver);

        if (glyphManager != null) {
            try {
                glyphManager.turnOff();
                glyphManager.closeSession();
                glyphManager.unInit();
            } catch (Exception e) {
                Log.e("GlyphDebug", "Glyph cleanup failed", e);
            }
        }
    }

    public void backButtonClicked(View view) {
        Intent intent = new Intent(this, ModelSelectionActivity.class);
        startActivity(intent);
    }
}

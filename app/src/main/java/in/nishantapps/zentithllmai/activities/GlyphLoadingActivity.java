package in.nishantapps.zentithllmai.activities;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphManager;

import in.nishantapps.zentithllmai.R;

public class GlyphLoadingActivity extends AppCompatActivity {
    private static final String TAG = "GlyphLoadingActivity";
    
    private GlyphManager mGM = null;
    private GlyphManager.Callback mCallback = null;
    private Handler animationHandler;
    private Runnable loadingSequence;
    private boolean isProcessing = false;
    private boolean isModelReady = false;
    
    private TextView statusText;
    private MediaPipeProcessor mediaPipeProcessor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_glyph_loading);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        statusText = findViewById(R.id.statusText);
        updateStatus("Initializing Glyph Interface...");
        
        // Initialize Glyph SDK
        initGlyph();
        
        // Initialize MediaPipe processor
        initMediaPipe();
        
        // Start processing in background
        startBackgroundProcessing();
    }

    @Override
    public void onDestroy() {
        stopGlyphAnimation();
        try {
            if (mGM != null) {
                mGM.closeSession();
                mGM.unInit();
            }
        } catch (GlyphException e) {
            Log.e(TAG, e.getMessage());
        }
        
        if (mediaPipeProcessor != null) {
            mediaPipeProcessor.cleanup();
        }
        
        super.onDestroy();
    }
    
    private void initGlyph() {
        mCallback = new GlyphManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName componentName) {
                Log.d(TAG, "Glyph service connected");
                try {
                    // Register for the appropriate device
                    if (Common.is20111()) {
                        mGM.register(Glyph.DEVICE_20111);
                        Log.d(TAG, "Registered for Nothing Phone (1)");
                    }
                    if (Common.is22111()) {
                        mGM.register(Glyph.DEVICE_22111);
                        Log.d(TAG, "Registered for Nothing Phone (2)");
                    }
                    if (Common.is23111()) {
                        mGM.register(Glyph.DEVICE_23111);
                        Log.d(TAG, "Registered for Nothing Phone (2a)");
                    }
                    if (Common.is23113()) {
                        mGM.register(Glyph.DEVICE_23113);
                        Log.d(TAG, "Registered for Nothing Phone (2a) Plus");
                    }
                    if (Common.is24111()) {
                        mGM.register(Glyph.DEVICE_24111);
                        Log.d(TAG, "Registered for Nothing Phone (3a) and Phone (3a) Pro");
                    }
                    
                    // Open session for Glyph control
                    mGM.openSession();
                    Log.d(TAG, "Glyph session opened");
                    
                    // Start the loading animation
                    startContinuousGlyphLoading();
                    updateStatus("Loading MediaPipe Model...");
                    
                } catch (GlyphException e) {
                    Log.e(TAG, "Error during Glyph initialization: " + e.getMessage());
                }
            }
            
            @Override
            public void onServiceDisconnected(ComponentName componentName) {
                Log.d(TAG, "Glyph service disconnected");
                stopGlyphAnimation();
            }
        };
        
        mGM = GlyphManager.getInstance(getApplicationContext());
        mGM.init(mCallback);
    }
    
    private void initMediaPipe() {
        mediaPipeProcessor = new MediaPipeProcessor(this, new MediaPipeProcessor.ModelCallback() {
            @Override
            public void onModelReady() {
                runOnUiThread(() -> {
                    isModelReady = true;
                    updateStatus("Model Ready - Processing...");
                    Log.d(TAG, "MediaPipe model is ready");
                });
            }
            
            @Override
            public void onProcessingComplete(String response) {
                runOnUiThread(() -> {
                    isProcessing = false;
                    updateStatus("Processing Complete!");
                    Log.d(TAG, "MediaPipe processing complete: " + response);
                    
                    // Stop the loading animation and proceed
                    stopGlyphAnimation();
                    proceedToMainApp();
                });
            }
            
            @Override
            public void onError(String error) {
                runOnUiThread(() -> {
                    updateStatus("Error: " + error);
                    Log.e(TAG, "MediaPipe error: " + error);
                    
                    // Stop animation and proceed anyway after a delay
                    Handler errorHandler = new Handler();
                    errorHandler.postDelayed(() -> {
                        stopGlyphAnimation();
                        proceedToMainApp();
                    }, 2000);
                });
            }
        });
    }
    
    private void startBackgroundProcessing() {
        isProcessing = true;
        updateStatus("Initializing AI Model...");
        
        // Start MediaPipe processing in background thread
        new Thread(() -> {
            try {
                mediaPipeProcessor.initializeModel();
                mediaPipeProcessor.processInput("Initialize ZentithLLM");
            } catch (Exception e) {
                Log.e(TAG, "Background processing error: " + e.getMessage());
                runOnUiThread(() -> {
                    updateStatus("Processing Error");
                    Handler errorHandler = new Handler();
                    errorHandler.postDelayed(() -> {
                        stopGlyphAnimation();
                        proceedToMainApp();
                    }, 2000);
                });
            }
        }).start();
    }
    
    private void startContinuousGlyphLoading() {
        if (mGM == null) return;
        
        animationHandler = new Handler();
        
        loadingSequence = new Runnable() {
            @Override
            public void run() {
                if (!isProcessing && isModelReady) {
                    // Processing complete, stop animation
                    stopGlyphAnimation();
                    proceedToMainApp();
                    return;
                }
                
                try {
                    // Step 1: Light up C1-C24 channels (bottom strip) - quick toggle
                    com.nothing.ketchum.GlyphFrame.Builder builder1 = mGM.getGlyphFrameBuilder();
                    if (builder1 != null) {
                        com.nothing.ketchum.GlyphFrame frameC = builder1
                                .buildChannelC()
                                .build();
                        mGM.toggle(frameC);
                    }
                    
                    // Step 2: After 200ms, turn off C and light up B channel
                    animationHandler.postDelayed(() -> {
                        if (!isProcessing && isModelReady) return;
                        try {
                            mGM.turnOff();
                            com.nothing.ketchum.GlyphFrame.Builder builder2 = mGM.getGlyphFrameBuilder();
                            if (builder2 != null) {
                                com.nothing.ketchum.GlyphFrame frameB = builder2
                                        .buildChannelB()
                                        .build();
                                mGM.toggle(frameB);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error in B channel: " + e.getMessage());
                        }
                    }, 200);
                    
                    // Step 3: After 400ms, turn off B and light up A channel
                    animationHandler.postDelayed(() -> {
                        if (!isProcessing && isModelReady) return;
                        try {
                            mGM.turnOff();
                            com.nothing.ketchum.GlyphFrame.Builder builder3 = mGM.getGlyphFrameBuilder();
                            if (builder3 != null) {
                                com.nothing.ketchum.GlyphFrame frameA = builder3
                                        .buildChannelA()
                                        .build();
                                mGM.toggle(frameA);
                            }
                        } catch (Exception e) {
                            Log.e(TAG, "Error in A channel: " + e.getMessage());
                        }
                    }, 400);
                    
                    // Step 4: After 600ms, turn off all and restart cycle
                    animationHandler.postDelayed(() -> {
                        if (!isProcessing && isModelReady) return;
                        try {
                            mGM.turnOff();
                            // Restart the loading sequence immediately
                            animationHandler.postDelayed(this, 100);
                        } catch (Exception e) {
                            Log.e(TAG, "Error in loading cycle: " + e.getMessage());
                        }
                    }, 600);
                    
                } catch (Exception e) {
                    Log.e(TAG, "Error in loading sequence: " + e.getMessage());
                }
            }
        };
        
        // Start the initial loading sequence
        loadingSequence.run();
    }
    
    private void stopGlyphAnimation() {
        if (animationHandler != null && loadingSequence != null) {
            animationHandler.removeCallbacks(loadingSequence);
        }
        try {
            if (mGM != null) {
                mGM.turnOff();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error stopping glyph animation: " + e.getMessage());
        }
        Log.d(TAG, "Glyph animation stopped");
    }
    
    private void updateStatus(String status) {
        if (statusText != null) {
            statusText.setText(status);
        }
        Log.d(TAG, "Status: " + status);
    }
    
    private void proceedToMainApp() {
        updateStatus("Launching ZentithLLM...");
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            Intent intent = new Intent(GlyphLoadingActivity.this, NewUIActivity.class);
            startActivity(intent);
            finish();
        }, 1000);
    }
    
    // MediaPipe Processor Class
    private static class MediaPipeProcessor {
        private final GlyphLoadingActivity activity;
        private final ModelCallback callback;
        
        interface ModelCallback {
            void onModelReady();
            void onProcessingComplete(String response);
            void onError(String error);
        }
        
        public MediaPipeProcessor(GlyphLoadingActivity activity, ModelCallback callback) {
            this.activity = activity;
            this.callback = callback;
        }
        
        public void initializeModel() {
            // Simulate model initialization time
            try {
                Thread.sleep(2000); // 2 seconds initialization
                callback.onModelReady();
            } catch (InterruptedException e) {
                callback.onError("Model initialization interrupted");
            }
        }
        
        public void processInput(String input) {
            // Simulate processing time
            try {
                Thread.sleep(3000); // 3 seconds processing
                callback.onProcessingComplete("Model initialized successfully");
            } catch (InterruptedException e) {
                callback.onError("Processing interrupted");
            }
        }
        
        public void cleanup() {
            // Cleanup resources
            Log.d(TAG, "MediaPipe processor cleaned up");
        }
    }
}
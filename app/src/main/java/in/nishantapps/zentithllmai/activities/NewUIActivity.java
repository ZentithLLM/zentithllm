package in.nishantapps.zentithllmai.activities;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.support.annotation.NonNull;
import android.text.Editable;
import android.text.TextWatcher;
import android.text.method.ScrollingMovementMethod;
import android.util.Log;
import android.util.TypedValue;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.*;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

import com.google.mediapipe.tasks.genai.llminference.GraphOptions;
import com.google.mediapipe.tasks.genai.llminference.LlmInference;
import com.google.mediapipe.tasks.genai.llminference.LlmInference.LlmInferenceOptions;
import com.google.mediapipe.tasks.genai.llminference.LlmInferenceSession;
import com.google.mediapipe.tasks.genai.llminference.ProgressListener;

import java.io.*;
import java.util.*;
import android.provider.Settings;

import org.json.JSONObject;

import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.atomic.AtomicBoolean;

import android.content.SharedPreferences;
import android.content.Context;

import android.speech.tts.TextToSpeech;


import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.MessageAdapter;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.extras.AppStartupInitializer;
import in.nishantapps.zentithllmai.extras.DownloadService;
import in.nishantapps.zentithllmai.extras.TTSBottomSheet;
import in.nishantapps.zentithllmai.extras.urlParser;
import in.nishantapps.zentithllmai.models.Message;

import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

public class NewUIActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {
    private TextInputEditText prompt;
    private RecyclerView recyclerView;
    private LlmInference llmInference;
    private CardView modelStatus, promptBox;
    private GlyphManager glyphManager;
    private GlyphManager.Callback callback = null;
    private final List<Message> messages = new ArrayList<>();
    private MessageAdapter adapter;
    private TextView modelName, logo_name, logo_desc, modelNameStats,progressPercentage, confirmText;
    private LinearProgressIndicator downloadProgress;
    private LinearLayout statusBox, confirmBox;
    private ImageButton modelSlectButton;
    ImageView bgImg, settings;

    private float originalCardRadius;
    private int originalCardMarginLeft;
    private int originalCardMarginTop;
    private int originalCardMarginRight;
    private int originalCardMarginBottom;

    private boolean isModelReady = false;

    private AtomicBoolean isGenerating = new AtomicBoolean(false);
    private AtomicBoolean stopRequested = new AtomicBoolean(false);
    private boolean userScrolledUp = false;
    private LlmInferenceSession currentSession = null;

    private static final int UPDATE_REQUEST_CODE = 1230;
    private AppUpdateManager appUpdateManager;

    // Help system variables
    private boolean helpConnected = false;
    private String helpSessionCode = null;
    private String deviceId = null;
    private DatabaseReference helpSessionRef = null;
    private ValueEventListener helpChatListener = null;

    // Add a field to store session options
    private LlmInferenceSession.LlmInferenceSessionOptions sessionOptions;

    private TextToSpeech tts;
    private ObjectAnimator pulseAnimator;

    private TTSBottomSheet ttsBottomSheet;

    private float ttsSpeed = 1.0f;
    private Handler ttsHandler = new Handler();
    private int ttsElapsed = 0;
    private Runnable ttsProgressRunnable;

    private Boolean isFirst = true;
    private String modelNameM, modelFileNameM;
    private boolean isDownloadReceiverRegistered = false;

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction() != null) {
                switch (intent.getAction()) {
                    case DownloadService.ACTION_PROGRESS:
                        int progress = intent.getIntExtra(DownloadService.EXTRA_PROGRESS, 0);
                        if(progress >= 0) {
                            downloadProgress.setIndeterminate(false);
                            downloadProgress.setProgressCompat(progress, true);
                            downloadProgress.setProgressCompat(progress, true);
                            progressPercentage.setText(progress + "%");
                        }
                        if(progress==100){
                            downloadProgress.setProgressCompat(100, true);
                            downloadProgress.setVisibility(View.GONE);
                            statusBox.setVisibility(View.GONE);
                            confirmBox.setVisibility(View.VISIBLE);
                            confirmText.setText(modelNameM+" is downloaded. Click the arrow to start using this model");
                            modelSlectButton.setOnClickListener(v -> {
                                confirmBox.setVisibility(View.GONE);
                                if (modelNameM == null || modelNameM.isEmpty()) {
                                    Toast.makeText(NewUIActivity.this, "No model name provided", Toast.LENGTH_SHORT).show();
                                    return;
                                }
                                // Load the selected model using proper file system methods
                                File modelFile = getModelFile(modelNameM, modelFileNameM);
                                if (modelFile != null && validateModelFile(modelFile)) {
                                    modelName.setText(modelNameM);
                                    loadModel(modelFile);
                                    confirmBox.setVisibility(View.GONE);
                                } else {
                                    String errorMsg = "Model file not found or invalid: " + (modelFile != null ? modelFile.getAbsolutePath() : "null");
                                    Toast.makeText(NewUIActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                                    AppLogger.getInstance().log(errorMsg);
                                    confirmBox.setVisibility(View.GONE);
                                }
                            });
                        }
//                        showGlyphProgress(progress); // Show Glyph progress
                        break;
                    case DownloadService.ACTION_SPEED:
                        String speed = intent.getStringExtra(DownloadService.EXTRA_SPEED);
//                        if (speed != null) speedText.setText(speed);
                        break;
                    case DownloadService.ACTION_SIZE:
                        String size = intent.getStringExtra(DownloadService.EXTRA_SIZE_LEFT);
//                        if (size != null) sizeLeftText.setText(size);
                        break;
                    case DownloadService.ACTION_TIME:
                        String timeRemaining = intent.getStringExtra("time_remaining");
//                        if (timeRemaining != null) timeRemainingText.setText("Time remaining: " + timeRemaining);
                        break;
                    case "DOWNLOAD_COMPLETE":
                        finish();
                        downloadProgress.setProgressCompat(100, true);
                        downloadProgress.setVisibility(View.GONE);
                        statusBox.setVisibility(View.GONE);
                        confirmBox.setVisibility(View.VISIBLE);
                        break;
                }
            }
        }
    };
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activiy_chat_new);

        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayShowTitleEnabled(false);
        initGlyph();
        //TODO: check if the phone is of nothing brand for gylph to work
        glyphManager = GlyphManager.getInstance(this);
        glyphManager.init(callback);
        bgImg = findViewById(R.id.bg_image);
        logo_name=findViewById(R.id.logo_text);
        logo_desc=findViewById(R.id.logo_desc);
        TypedValue typedValue = new TypedValue();
        promptBox= findViewById(R.id.promptBox);
        settings = findViewById(R.id.settings);


        downloadProgress = findViewById(R.id.downloadProgress);
        modelNameStats = findViewById(R.id.modelNameStats);
        progressPercentage = findViewById(R.id.progressPercentage);

        statusBox = findViewById(R.id.statusBox);
        confirmBox = findViewById(R.id.confirmBox);
        confirmText = findViewById(R.id.confirmText);
        modelSlectButton = findViewById(R.id.modelSlectButton);
        AppLogger.getInstance().log("Loaded NewUI Chat Activity");

        // Check for active downloads when activity starts
        // checkForActiveDownloads(); // Method removed, functionality handled elsewhere

        showWhatsNewDialog();

        MaterialAlertDialogBuilder dialogBuilder = new MaterialAlertDialogBuilder(this);
        //alert user that local models are not so accurate may give incorrect results. Check it.
        //make a elaborate

        dialogBuilder.setTitle("Local Models Warning");
        dialogBuilder.setMessage("Local models may not be as accurate as cloud-based models and may not work properly. " +
                "Please use them with caution and verify results independently.");
        dialogBuilder.setPositiveButton("OK", (dialog, which) ->{
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("local_model_warning_shown", true);
            editor.apply();
            dialog.dismiss();
        });


        //Ask user if they want to send telementary data to improve the app
        MaterialAlertDialogBuilder telemetryDialogBuilder = new MaterialAlertDialogBuilder(this);
        telemetryDialogBuilder.setTitle("Telemetry Data");
        telemetryDialogBuilder.setMessage("Do you want to send telemetry data to help improve the app? " +
                "This data is anonymous and helps us understand usage patterns.");
        telemetryDialogBuilder.setPositiveButton("Yes", (dialog, which) -> {
            // Add in local storage that telemetry is enabled
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("telemetry_enabled", true);
            editor.apply();
            MaterialAlertDialogBuilder thankYouDialog = new MaterialAlertDialogBuilder(NewUIActivity.this);
            thankYouDialog.setTitle("Thank You!");
            thankYouDialog.setMessage("Thank you for agreeing to send telemetry data. " + "This helps us improve the app and provide better features. No personal data is collected.");
            thankYouDialog.setPositiveButton("OK", (thankYouDialog1, which1) -> thankYouDialog1.dismiss());
            thankYouDialog.show();

                            }
        );
        telemetryDialogBuilder.setNegativeButton("No", (dialog, which) -> {
            // Add in local storage that telemetry is disabled
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putBoolean("telemetry_enabled", false);
            editor.apply();
            MaterialAlertDialogBuilder thankYouDialog = new MaterialAlertDialogBuilder(NewUIActivity.this);
            thankYouDialog.setTitle("Thank You!");
            thankYouDialog.setMessage("Thank you for using the app. " + "We respect your privacy and will not collect any telemetry data.");
            thankYouDialog.setPositiveButton("OK", (thankYouDialog1, which1) -> thankYouDialog1.dismiss());
            thankYouDialog.show();
        });

        //check if telemetry related is there in shared preferences
        SharedPreferences prefss = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean telemetryEnabled = prefss.getBoolean("telemetry_enabled", false);
        if (!telemetryEnabled) {
            telemetryDialogBuilder.show();
        }

       //check if user knows about local model warning
        boolean localModelWarningShown = prefss.getBoolean("local_model_warning_shown", false);
        if (!localModelWarningShown) {
            dialogBuilder.show();
            // Set flag to true after showing the dialog
            SharedPreferences.Editor editor = prefss.edit();
            editor.putBoolean("local_model_warning_shown", true);
            editor.apply();
        }

        settings.setOnClickListener(v -> {
            Intent intent = new Intent(NewUIActivity.this, SettingsActivity.class);
            startActivity(intent);
                }
        );



        AppLogger.getInstance().init(NewUIActivity.this);
        // 📦 Initialize Play Core update manager
        appUpdateManager = AppUpdateManagerFactory.create(this);
        AppLogger.getInstance().log("Checking for app updates...");
        appUpdateManager.getAppUpdateInfo().addOnSuccessListener(appUpdateInfo -> {
            if (appUpdateInfo.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                    appUpdateInfo.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)) {
                try {
                    AppLogger.getInstance().log("Update available, starting update flow...");
                    appUpdateManager.startUpdateFlowForResult(
                            appUpdateInfo,
                            AppUpdateType.FLEXIBLE,
                            this,
                            UPDATE_REQUEST_CODE
                    );
                } catch (Exception e) {
                    AppLogger.getInstance().log("Update flow failed: " + e.getMessage());
                    Toast.makeText(this, "Update error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });

        originalCardMarginLeft = 0;
        originalCardMarginTop = 0;
        originalCardMarginRight = 0;
        originalCardMarginBottom = 0;


        // Check for already downloaded model first
        if (getIntent() != null && getIntent().getStringExtra("loaded_model_path") != null) {
            // Model is already downloaded, load it directly
            String modelPath = getIntent().getStringExtra("loaded_model_path");
            String modelName = getIntent().getStringExtra("loaded_model_name");
            
            // Hide download UI and show chat interface
            CardView downloadStatsBox = findViewById(R.id.downloadStatsBox);
            downloadStatsBox.setVisibility(View.GONE);
            
            // Initialize the model directly
            loadDownloadedModel(modelPath, modelName);
            
            // Setup window insets after model loading
            setupWindowInsets();
            
        } else if (getIntent() != null && getIntent().getStringExtra("model_url") != null && getIntent().getStringExtra("model_fileName") != null && getIntent().getStringExtra("model_modelName") != null && getIntent().getStringExtra("model_modelImage") !=null && getIntent().getStringExtra("model_modelCompany") !=null && getIntent().getStringExtra("model_modelSize") !=null && getIntent().getStringExtra("model_modelDownloadUrl") !=null) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                    ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                            != PackageManager.PERMISSION_GRANTED) {
                AppLogger.getInstance().log("Requesting notification permission for Android 13+");
                ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.POST_NOTIFICATIONS}, 101);
            }
            String modelName = getIntent().getStringExtra("model_modelName");
            String modelFileName = getIntent().getStringExtra("model_fileName");
            String modelImage = getIntent().getStringExtra("model_modelImage");
            String modelCompany = getIntent().getStringExtra("model_modelCompany");
            String modelSize = getIntent().getStringExtra("model_modelSize");
            String modelDownloadUrl = getIntent().getStringExtra("model_modelDownloadUrl");
            Intent intent = new Intent(this, DownloadService.class);
            intent.putExtra("url", modelDownloadUrl);
            intent.putExtra("fileName", modelFileName);
            intent.putExtra("modelName", modelName);
            intent.putExtra("modelCompany", modelCompany);
            intent.putExtra("modelSize", modelSize);
            intent.putExtra("modelImage", modelImage);
            intent.putExtra("modelDownloadUrl", modelDownloadUrl);
            modelNameM = modelName;
            modelFileNameM = modelFileName;
            CardView downloadStatsBox = findViewById(R.id.downloadStatsBox);
            downloadStatsBox.setVisibility(View.VISIBLE);
            startService(intent);
            IntentFilter filter = new IntentFilter();
            filter.addAction(DownloadService.ACTION_PROGRESS);
            filter.addAction(DownloadService.ACTION_SPEED);
            filter.addAction(DownloadService.ACTION_SIZE);
            filter.addAction(DownloadService.ACTION_TIME);
            filter.addAction("DOWNLOAD_COMPLETE");
            LocalBroadcastManager.getInstance(this).registerReceiver(receiver, filter);
            modelNameStats.setText("Downloading "+modelName);


        } else {
            // No specific model parameters, setup normal UI
            setupWindowInsets();
        }
    }

    private void loadDownloadedModel(String modelPath, String modelNamen) {
        // Hide download UI elements
        CardView downloadStatsBox = findViewById(R.id.downloadStatsBox);
        downloadStatsBox.setVisibility(View.GONE);
        
        // Set model name for display
        
        // Initialize the chat interface with the downloaded model
        AppLogger.getInstance().log("Loading downloaded model: " + modelNamen + " from path: " + modelPath);
        Log.d("ModelLoading", "Loading model from path: " + modelPath);
        
        // Enable chat interface
        if (promptBox != null) {
            promptBox.setEnabled(true);
        }
        
        // Use the same file system structure as DownloadService
        File modelDir = new File(getFilesDir(), "llms/"+urlParser.getRepoName(modelPath).split("\\.")[0].toLowerCase()) ;
        File modelFile = new File(modelDir, urlParser.getFilename(modelPath));
        if (modelFile != null && modelFile.exists()) {
            Log.i("ModelFilePath", "Model file path: " + modelFile.getAbsolutePath());
            try{
                loadModel(modelFile);
                if(urlParser.getRepoName(modelPath) != null && !urlParser.getRepoName(modelPath).isEmpty()){
                    // Use the already initialized modelName TextView instead of findViewById
                    if (modelName != null) {
                        modelName.setText(urlParser.getRepoName(modelPath));
                    } else {
                        // Fallback: find the TextView if modelName is not initialized yet
                        TextView txt = findViewById(R.id.modelName_new);
                        if (txt != null) {
                            txt.setText(urlParser.getRepoName(modelPath));
                        }
                    }
                }else{
                    if (modelName != null) {
                        modelName.setText("Failed");
                    }
                }            }catch (Exception e){
                String errorMsg = "Failed to load model: " + e.getMessage();
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                Log.d("ModelLoading", errorMsg);
                AppLogger.getInstance().log(errorMsg);
            }
        } else {
            AppLogger.getInstance().log("Model file not found: " + (modelFile != null ? modelFile.getAbsolutePath() : "null"));
            Toast.makeText(this, "Model file not found", Toast.LENGTH_LONG).show();
        }
    }

    private void setupWindowInsets() {
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            Insets imeInsets = insets.getInsets(WindowInsetsCompat.Type.ime());

            int bottomInset = Math.max(imeInsets.bottom, systemBars.bottom);

            v.setPadding(systemBars.left, 0, systemBars.right, bottomInset);

            if (imeInsets.bottom > 0 && adapter != null && adapter.getItemCount() > 0) {
                recyclerView.post(() -> recyclerView.scrollToPosition(adapter.getItemCount() - 1));
            }

            return insets;
        });

        prompt = findViewById(R.id.userPrompt);
        ImageView ask = findViewById(R.id.ask);

        CardView modelSelectionCard = findViewById(R.id.modelSelectionCard_new);
        modelStatus = findViewById(R.id.modelStatus_new);
        modelName = findViewById(R.id.modelName_new);
        ImageView backgroundImageView = findViewById(R.id.bg_image);
        recyclerView = findViewById(R.id.recyclerView);

        prompt.setMovementMethod(new ScrollingMovementMethod());

        prompt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { updateHintBoxesVisibility(); }
        });

        recyclerView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            AppLogger.getInstance().log("RecyclerView layout changed: left=" + left + ", top=" + top + ", right=" + right + ", bottom=" + bottom);
            if (bottom < oldBottom) {
                AppLogger.getInstance().log("RecyclerView scrolled to bottom, adjusting prompt focus");
                recyclerView.postDelayed(() -> recyclerView.scrollToPosition(adapter.getItemCount() - 1), 100);
            }
        });

        runOnUiThread(() -> modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light)));
        // Only set "Select a model" if no model is currently loaded
        runOnUiThread(() -> {
            if (modelName.getText().toString().isEmpty() || modelName.getText().toString().equals("Select a model")) {
                modelName.setText("Select a model");
            }
        });
        if(getIntent().getStringExtra("action") !=null){
            if(getIntent().getStringExtra("action") == "downloaded_model_popup"){
//                showModelSelectionBottomSheet();
                Intent modelIntent = new Intent(NewUIActivity.this, NewUIActivity.class);
                startActivity(modelIntent);
            }
        }
        if (getIntent() != null && getIntent().getStringExtra("model_modelName") != null && getIntent().getStringExtra("model_fileName")!=null) {
            String modelNames = getIntent().getStringExtra("model_modelName");
            if (modelNames == null || modelNames.isEmpty()) {
                Toast.makeText(this, "No model name provided", Toast.LENGTH_SHORT).show();
                return;
            }
            String modelFileName = getIntent().getStringExtra("model_fileName");
            File modelFile = getModelFile(modelNames, modelFileName);
            
            if (modelFile != null && modelFile.exists()) {
                modelName.setText(modelNames);
                loadModel(modelFile);
            } else {
                String errorMsg = "Model file not found: " + (modelFile != null ? modelFile.getAbsolutePath() : "null");
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                Log.d("ModelLoading", errorMsg);
                AppLogger.getInstance().log(errorMsg);
            }
        }

        File cacheDir = getCacheDir();

        adapter = new MessageAdapter(NewUIActivity.this, messages);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        ask.setEnabled(true);
        
        // Setup UI listeners after adapter is initialized
        setupUIListeners();
        
        // Check and show What's New if needed
        checkAndShowWhatsNew();
        
        // Add scroll listener to detect user scrolling
        recyclerView.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                super.onScrolled(recyclerView, dx, dy);
                
                // Check if user is at the bottom
                LinearLayoutManager layoutManager = (LinearLayoutManager) recyclerView.getLayoutManager();
                if (layoutManager != null) {
                    int lastVisiblePosition = layoutManager.findLastCompletelyVisibleItemPosition();
                    int totalItemCount = layoutManager.getItemCount();
                    
                    // If user scrolled up from bottom during generation, mark as user scrolled
                    if (isGenerating.get() && lastVisiblePosition < totalItemCount - 1) {
                        userScrolledUp = true;
                    }
                    // If user scrolled back to bottom, reset the flag
                    else if (lastVisiblePosition == totalItemCount - 1) {
                        userScrolledUp = false;
                    }
                }
            }
        });

        FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        
        // Only auto-load models if user specifically requested it or if there's a default model preference
        // Otherwise, keep "Select a model" text to let user choose manually

        // Set up regenerate listener
        adapter.setOnRegenerateListener(position -> {
            if (isGenerating.get()) {
                // Stop the current generation
                AppLogger.getInstance().log("Stopping current generation for regenerate...");
                stopCurrentGeneration();
                return;
            }
            if (position > 0 && position < messages.size()) {
                Message userMessage = messages.get(position - 1);
                if (userMessage.isUser()) {
                    // Remove the current AI response
                    messages.remove(position);
                    adapter.notifyItemRemoved(position);

                    // Create new AI message
                    Message aiMessage = new Message("", false);
                    messages.add(aiMessage);
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);

                    // Change ask button to stop icon for regeneration
                    ImageView askButton = findViewById(R.id.ask);
                    runOnUiThread(() -> {
                        askButton.setImageResource(R.drawable.baseline_stop_circle_24);
                        AppLogger.getInstance().log("Ask button icon changed to stop for regenerate");
                    });
                    
                    // Regenerate response using session-based approach
                    long startTime = System.currentTimeMillis();
                    final long[] firstTokenReceivedTimestamp = {0};
                    
                    AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                        isGenerating.set(true);
                        stopRequested.set(false);
                        try (LlmInferenceSession session = LlmInferenceSession.createFromOptions(llmInference, sessionOptions)) {
                            currentSession = session;
                            session.addQueryChunk(userMessage.getText());
                            session.generateResponseAsync(new ProgressListener<String>() {
                        final StringBuilder streamBuilder = new StringBuilder();
                        @Override
                        public void run(String partialResult, boolean done) {
                            // Check if stop was requested
                            if (stopRequested.get()) {
                                return;
                            }
                            
                            AppLogger.getInstance().log("Received partial result: " + partialResult);
                            streamBuilder.append(partialResult);
                            if (firstTokenReceivedTimestamp[0] == 0 && !partialResult.isEmpty()) {
                                firstTokenReceivedTimestamp[0] = System.currentTimeMillis();
                            }

                            long responseTimeMs = System.currentTimeMillis() - startTime;
                            double firstTokenTimeSec = (firstTokenReceivedTimestamp[0] != 0) ? (firstTokenReceivedTimestamp[0] - startTime) / 1000.0 : 0.0;

                            double totalTokens = streamBuilder.toString().split("\\s+").length;
                            double prefillSpeed = (firstTokenReceivedTimestamp[0] != 0) ? 1.0 / firstTokenTimeSec : 0.0;
                            double decodeSpeed = (totalTokens > 1) ? (totalTokens - 1) / ((responseTimeMs / 1000.0) - firstTokenTimeSec) : 0.0;
                            double latency = firstTokenTimeSec;

                            runOnUiThread(() -> {
                                int aiIndex = messages.indexOf(aiMessage);
                                if (aiIndex != -1) {
                                    adapter.updateAIMessage(aiIndex, streamBuilder.toString(), responseTimeMs, firstTokenTimeSec, prefillSpeed, decodeSpeed, latency, done);
                                    // Auto scroll to bottom only if user hasn't scrolled up
                                    if (!userScrolledUp) {
                                        recyclerView.smoothScrollToPosition(messages.size() - 1);
                                    }
                                }
                            });
                            if (done || stopRequested.get()) {
                                isGenerating.set(false);
                                userScrolledUp = false; // Reset scroll flag when generation completes
                                // Reset ask button to send icon
                                ImageView askButton = findViewById(R.id.ask);
                                runOnUiThread(() -> {
                                    askButton.setImageResource(android.R.drawable.ic_menu_send);
                                    AppLogger.getInstance().log("Ask button icon reset to send for regenerate");
                                });
                                Log.i("ModelResponse", "regenerate response: " + streamBuilder.toString());
                            }
                        }
                    });
                } catch (Exception e) {
                    AppLogger.getInstance().log("Error during regeneration: " + e.getMessage());
                    isGenerating.set(false);
                    runOnUiThread(() -> {
                        askButton.setImageResource(android.R.drawable.ic_menu_send);
                    });
                }
            });
                }
            }
        });

        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override public void onChanged() { updateHintBoxesVisibility(); }
            @Override public void onItemRangeChanged(int positionStart, int itemCount) { updateHintBoxesVisibility(); }
            @Override public void onItemRangeInserted(int positionStart, int itemCount) { updateHintBoxesVisibility(); }
            @Override public void onItemRangeRemoved(int positionStart, int itemCount) { updateHintBoxesVisibility(); }
        });

        modelSelectionCard.setOnClickListener(v -> {
//            showModelSelectionBottomSheet();
            Intent modelIntent = new Intent(NewUIActivity.this, NewDownloadActivity.class);
            startActivity(modelIntent);
        });

        // Get Android ID for device identification
        deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);

        ask.setOnClickListener(v -> {
            AppLogger.getInstance().log("Ask button clicked - isGenerating: " + isGenerating.get());
            if (isGenerating.get()) {
                // Stop the current generation
                AppLogger.getInstance().log("Stopping current generation...");
                stopCurrentGeneration();
                return;
            }


            AppLogger.getInstance().log("Ask button clicked, processing input");
            String input = prompt.getText().toString().trim();
            prompt.setText("");
            if (input.isEmpty()) return;

            // --- HELP SYSTEM ---
            if (input.equalsIgnoreCase("help")) {
                showHelpCodeDialog();
                return;
            }

            if (input.equalsIgnoreCase("debug:log")){
                Intent intent = new Intent(NewUIActivity.this, LogsActivity.class);
                startActivity(intent);
                return;
            }

            // If help is connected, send user message to help desk
            if (helpConnected && helpSessionCode != null && deviceId != null) {
                DatabaseReference userMsgRef = FirebaseDatabase.getInstance().getReference()
                        .child("sessions").child(helpSessionCode)
                        .child("devices").child(deviceId)
                        .child("user_messages").push();
                Map<String, Object> msg = new HashMap<>();
                msg.put("from", "user");
                msg.put("text", input);
                userMsgRef.setValue(msg);
            }

            if (!isModelReady && prompt.toString().toLowerCase() != "gradient" || llmInference == null && prompt.toString().toLowerCase() != "gradient") {
                AppLogger.getInstance().log("Model not ready, cannot process input: " + input);
                Toast.makeText(this, "Model not ready yet or you have not chosen a model.", Toast.LENGTH_SHORT).show();
                return;
            }

            if (input.equalsIgnoreCase("gradient")) {
                runGradientEffect();
                return;
            }

            if (isFirst){
                bgImg.setVisibility(View.GONE);
                logo_name.setVisibility(View.GONE);
                logo_desc.setVisibility(View.GONE);
                ConstraintLayout constraintLayout = findViewById(R.id.constraint);
                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(constraintLayout);
                constraintSet.clear(promptBox.getId(), ConstraintSet.TOP);
                constraintSet.applyTo(constraintLayout);
                //remove elevation from card
                promptBox.setCardElevation(0);
                isFirst = false;

            }

            messages.add(new Message(input, true));
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);

            Message aiMessage = new Message("", false);
            messages.add(aiMessage);
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);

            long startTime = System.currentTimeMillis();
            final long[] firstTokenReceivedTimestamp = {0};

            // Change ask button to stop icon
            runOnUiThread(() -> {
                ask.setImageResource(R.drawable.baseline_stop_circle_24);
                AppLogger.getInstance().log("Ask button icon changed to stop");
            });
            
            // Use LlmInferenceSession with sessionOptions for chat
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                isGenerating.set(true);
                stopRequested.set(false);
                try (LlmInferenceSession session = LlmInferenceSession.createFromOptions(llmInference, sessionOptions)) {
                    currentSession = session;
                    session.addQueryChunk(input);
                    session.generateResponseAsync(new ProgressListener<String>() {
                        final StringBuilder streamBuilder = new StringBuilder();
                        @Override
                        public void run(String partialResult, boolean done) {
                            // Check if stop was requested
                            if (stopRequested.get()) {
                                return;
                            }
                            
                            AppLogger.getInstance().log("Received partial result: " + partialResult);
                            streamBuilder.append(partialResult);
                            Log.i("ModelResponse", "Stream builder: " + streamBuilder.toString());

                            if (firstTokenReceivedTimestamp[0] == 0 && !partialResult.isEmpty()) {
                                firstTokenReceivedTimestamp[0] = System.currentTimeMillis();
                            }

                            long responseTimeMs = System.currentTimeMillis() - startTime;
                            double firstTokenTimeSec = (firstTokenReceivedTimestamp[0] != 0) ? (firstTokenReceivedTimestamp[0] - startTime) / 1000.0 : 0.0;

                            double totalTokens = streamBuilder.toString().split("\\s+").length;
                            double prefillSpeed = (firstTokenReceivedTimestamp[0] != 0) ? 1.0 / firstTokenTimeSec : 0.0;
                            double decodeSpeed = (totalTokens > 1) ? (totalTokens - 1) / ((responseTimeMs / 1000.0) - firstTokenTimeSec) : 0.0;
                            double latency = firstTokenTimeSec;

                            runOnUiThread(() -> {
                                int aiIndex = messages.indexOf(aiMessage);
                                if (aiIndex != -1) {
                                    adapter.updateAIMessage(aiIndex, streamBuilder.toString(), responseTimeMs, firstTokenTimeSec, prefillSpeed, decodeSpeed, latency, done);
                                    // Auto scroll to bottom only if user hasn't scrolled up
                                    if (!userScrolledUp) {
                                        recyclerView.smoothScrollToPosition(messages.size() - 1);
                                    }
                                }
                            });
                            if (done || stopRequested.get()) {
                                isGenerating.set(false);
                                userScrolledUp = false; // Reset scroll flag when generation completes
                                currentSession = null;
                                // Reset ask button to send icon
                                runOnUiThread(() -> ask.setImageResource(android.R.drawable.ic_menu_send));
                            }
                        }
                    });
                } catch (Exception e) {
                    isGenerating.set(false);
                    e.printStackTrace();
                }
            });
        });
    }

    /**
     * Stops the current response generation
     */
    private void stopCurrentGeneration() {
        AppLogger.getInstance().log("stopCurrentGeneration called");
        stopRequested.set(true);
        isGenerating.set(false);
        
        // Close current session if it exists
        if (currentSession != null) {
            try {
                AppLogger.getInstance().log("Closing current LLM session");
                currentSession.close();
                currentSession = null;
            } catch (Exception e) {
                Log.e("NewUIActivity", "Error closing LLM session", e);
                AppLogger.getInstance().log("Error closing LLM session: " + e.getMessage());
            }
        }
        
        // Reset ask button to send icon
        ImageView askButton = findViewById(R.id.ask);
        runOnUiThread(() -> {
            askButton.setImageResource(android.R.drawable.ic_menu_send);
            AppLogger.getInstance().log("Ask button icon reset to send");
        });
        
        // Show feedback to user
        Toast.makeText(this, "Response generation stopped", Toast.LENGTH_SHORT).show();
        
        AppLogger.getInstance().log("Response generation stopped by user");
    }

    private void setupUIListeners() {
        // Add click listeners for new chat and model adjust buttons
        ImageView newChatButton = findViewById(R.id.newChat);
        ImageView modelAdjustButton = findViewById(R.id.modelAdjust);
        
        Log.d("NewUIActivity", "newChatButton: " + (newChatButton != null ? "found" : "null"));
        Log.d("NewUIActivity", "modelAdjustButton: " + (modelAdjustButton != null ? "found" : "null"));

        newChatButton.setOnClickListener(v -> {
            //show material dialog for confirmation
            MaterialAlertDialogBuilder dialogBuilders = new MaterialAlertDialogBuilder(this);
            dialogBuilders.setTitle("New Chat");
            dialogBuilders.setMessage("Are you sure you want to start a new chat?");
            dialogBuilders.setPositiveButton("Yes", (dialog, which) -> {
                clearChat(null);
                prompt.setText("");
                logo_name.setVisibility(View.VISIBLE);
                logo_desc.setVisibility(View.VISIBLE);
                bgImg.setVisibility(View.VISIBLE);
                ConstraintLayout constraintLayout = findViewById(R.id.constraint);
                ConstraintSet constraintSet = new ConstraintSet();
                constraintSet.clone(constraintLayout);
                //set top constraint
                constraintSet.connect(promptBox.getId(), ConstraintSet.TOP, R.id.constraint, ConstraintSet.TOP, 0);
                constraintSet.applyTo(constraintLayout);
                promptBox.setCardElevation(20);
                isFirst = true;
            });

            dialogBuilders.setNegativeButton("No", (dialog, which) -> dialog.dismiss());
            dialogBuilders.show();


        });
        
        if (modelAdjustButton != null) {
            modelAdjustButton.setOnClickListener(v -> {
                Log.d("NewUIActivity", "Model adjust button clicked");
                showModelConfigDialog();
            });
        } else {
            Log.e("NewUIActivity", "modelAdjustButton is null - cannot set click listener");
        }

        updateHintBoxesVisibility();

        tts = new TextToSpeech(this, this);
        adapter.setOnReadAloudListener(text -> showTTSBottomSheet(text));
    }

    private void updateHintBoxesVisibility() {

    }

    private void loadModel(File modelFile) {
        runOnUiThread(() -> {
            if(modelStatus !=null) {
                modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_orange_light));

                startPulseAnimation(bgImg);
            }
        });

        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            try {
                AppLogger.getInstance().log("Loading model from file: " + modelFile.getAbsolutePath());
                LlmInferenceOptions options = LlmInferenceOptions.builder()
                        .setModelPath(modelFile.getAbsolutePath())
                        .setMaxTopK(64)
                        .build();

                LlmInference tempLlm = LlmInference.createFromOptions(NewUIActivity.this, options);

                // Try to load config for this model using proper file system structure
                File modelDir = modelFile.getParentFile();
                String modelFileName = modelFile.getName();
                JSONObject config = loadModelConfig(modelDir, modelFileName);
                
                // Also try to load model info if available
                JSONObject modelInfo = loadModelInfo(modelDir);
                if (modelInfo != null) {
                    AppLogger.getInstance().log("Loaded model info: " + modelInfo.toString());
                }
                
                if (config == null) {
                    AppLogger.getInstance().log("No config found for " + modelFileName + ". Creating default config.");
                    config = new JSONObject();
                    try {
                        config.put("topK", 40);
                        config.put("topP", 0.95f);
                        config.put("temperature", 0.99f);
                        config.put("maxTokens", 4096);
                        config.put("useGpu", false);
                        config.put("randomSeed", 0);
                        saveModelConfig(modelDir, modelFileName, config);
                    } catch (Exception jsonEx) {
                        jsonEx.printStackTrace();
                    }
                }

                // Prefill sessionOptions for chat
                int topK = config.optInt("topK", 40);
                float topP = (float) config.optDouble("topP", 0.95f);
                float temperature = (float) config.optDouble("temperature", 0.99f);
                int randomSeed = config.optInt("randomSeed", 0);
                this.sessionOptions = LlmInferenceSession.LlmInferenceSessionOptions.builder()
                        .setTopK(topK)
                        .setTopP(topP)
                        .setTemperature(temperature)
                        .setRandomSeed(randomSeed)
                        .setGraphOptions(GraphOptions.builder().setEnableVisionModality(false).build())
                        .build();

                runOnUiThread(() -> {
                    llmInference = tempLlm;
                    isModelReady = true;
                    AppLogger.getInstance().log("Model loaded successfully: " + modelFile.getName());
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                    stopPulseAnimation(bgImg);
                });

            } catch (Exception e) {
                AppLogger.getInstance().log("Error loading model: " + e.getMessage());
                e.printStackTrace();
                runOnUiThread(() -> {
                    isModelReady = false;
                    llmInference = null;
                    Toast.makeText(NewUIActivity.this, "Failed to load model.", Toast.LENGTH_LONG).show();
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                });
            }
        });
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        
        // Unregister download receiver if it was registered
        if (isDownloadReceiverRegistered) {
            try {
                LocalBroadcastManager.getInstance(this).unregisterReceiver(receiver);
                isDownloadReceiverRegistered = false;
            } catch (Exception e) {
                AppLogger.getInstance().log("Error unregistering download receiver: " + e.getMessage());
            }
        }
        
        super.onDestroy();
    }


    private void initGlyph() {
        glyphManager = GlyphManager.getInstance(getApplicationContext());
        callback = new GlyphManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName name) {
                glyphManager.register(Glyph.DEVICE_22111); // Phone(2) example :contentReference[oaicite:1]{index=1}
                try {
                    glyphManager.openSession();
                } catch (Exception e) {
                    Log.e("Glyph", "openSession failed", e);
                }
            }
            @Override
            public void onServiceDisconnected(ComponentName name) {
                try {
                    glyphManager.closeSession();
                } catch (GlyphException e) {
                    throw new RuntimeException(e);
                }
            }
        };
        glyphManager.init(callback);
    }
    private void runGradientEffect() {
        // Create a smooth "breathing" effect across channels A→E
        GlyphFrame.Builder builder = glyphManager.getGlyphFrameBuilder();
        GlyphFrame frame = builder
                .buildChannelA()
                .buildChannelB()
                .buildChannelC()
                .buildChannelD()
                .buildChannelE()
                .buildPeriod(1000)
                .buildInterval(100)
                .buildCycles(5)
                .build();

        glyphManager.animate(frame);  // breathe effect
    }

    // ===== FILE SYSTEM METHODS (Same as DownloadService) =====
    
    /**
     * Resolves model file path using the same structure as DownloadService
     * @param modelPath Original model path/URL
     * @param modelName Model name
     * @return File object for the model file
     */
    private File resolveModelFilePath(String modelPath, String modelName) {
        try {
            if (modelName == null || modelName.isEmpty()) {
                AppLogger.getInstance().log("Model name is null or empty");
                return null;
            }
            
            // Use the same directory structure as DownloadService
            String modelDirName = modelName.toLowerCase().replace(" ", "-").split("\\.")[0];
            File modelDir = new File(getFilesDir(), "llms/" + modelDirName);
            
            if (!modelDir.exists()) {
                AppLogger.getInstance().log("Model directory does not exist: " + modelDir.getAbsolutePath());
                return null;
            }
            
            // Look for .task files in the directory
            File[] modelFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
            if (modelFiles != null && modelFiles.length > 0) {
                return modelFiles[0]; // Return the first .tflite file found
            }
            
            AppLogger.getInstance().log("No .task files found in directory: " + modelDir.getAbsolutePath());
            return null;
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error resolving model file path: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Gets model file using the same structure as DownloadService
     * @param modelName Model name (can include file identifier in parentheses)
     * @param modelFileName Model file name
     * @return File object for the model file
     */
    private File getModelFile(String modelName, String modelFileName) {
        try {
            if (modelName == null || modelName.isEmpty() || modelFileName == null || modelFileName.isEmpty()) {
                AppLogger.getInstance().log("Model name or file name is null or empty");
                return null;
            }
            
            // Extract base model name (remove file identifier in parentheses if present)
            String baseModelName = modelName;
            if (modelName.contains(" (") && modelName.endsWith(")")) {
                baseModelName = modelName.substring(0, modelName.indexOf(" ("));
            }
            
            // Use the same directory structure as DownloadService
            String modelDirName = baseModelName.toLowerCase().replace(" ", "-").split("\\.")[0];
            File modelDir = new File(getFilesDir(), "llms/" + modelDirName);
            
            if (!modelDir.exists()) {
                AppLogger.getInstance().log("Model directory does not exist: " + modelDir.getAbsolutePath());
                return null;
            }
            
            File modelFile = new File(modelDir, modelFileName);
            AppLogger.getInstance().log("Resolved model file path: " + modelFile.getAbsolutePath());
            return modelFile;
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting model file: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Gets the first available model file using proper file system structure
     * @return First available model file or null if none found
     */
    private File getFirstAvailableModel() {
        try {
            File llmsDir = new File(getFilesDir(), "llms");
            if (!llmsDir.exists() || !llmsDir.isDirectory()) {
                AppLogger.getInstance().log("LLMs directory does not exist: " + llmsDir.getAbsolutePath());
                return null;
            }
            
            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs == null || modelDirs.length == 0) {
                AppLogger.getInstance().log("No model directories found in: " + llmsDir.getAbsolutePath());
                return null;
            }
            
            // Look through each model directory for .task files
            for (File modelDir : modelDirs) {
                File[] modelFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                if (modelFiles != null && modelFiles.length > 0) {
                    AppLogger.getInstance().log("Found model file: " + modelFiles[0].getAbsolutePath());
                    // Still return first available for backward compatibility
                    return modelFiles[0];
                }
            }
            
            AppLogger.getInstance().log("No .task files found in any model directory");
            return null;
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting first available model: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Gets model name from file path
     * @param modelFile Model file
     * @return Model name or file name if unable to determine
     */
    private String getModelNameFromFile(File modelFile) {
        try {
            if (modelFile == null) {
                return "Unknown Model";
            }
            
            // Try to get model name from model_info.json
            File modelDir = modelFile.getParentFile();
            if (modelDir != null) {
                File modelInfoFile = new File(modelDir, "model_info.json");
                if (modelInfoFile.exists()) {
                    String content = new String(java.nio.file.Files.readAllBytes(modelInfoFile.toPath()));
                    JSONObject modelInfo = new JSONObject(content);
                    String modelName = modelInfo.optString("modelName", null);
                    if (modelName != null && !modelName.isEmpty()) {
                        return modelName;
                    }
                }
                
                // Fallback to directory name
                return modelDir.getName().replace("-", " ");
            }
            
            // Final fallback to file name
            return modelFile.getName().replace(".task", "");
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting model name from file: " + e.getMessage());
            return modelFile != null ? modelFile.getName() : "Unknown Model";
        }
    }
    
    /**
     * Validates model file existence and structure
     * @param modelFile Model file to validate
     * @return true if valid, false otherwise
     */
    private boolean validateModelFile(File modelFile) {
        try {
            if (modelFile == null) {
                AppLogger.getInstance().log("Model file is null");
                return false;
            }
            
            if (!modelFile.exists()) {
                AppLogger.getInstance().log("Model file does not exist: " + modelFile.getAbsolutePath());
                return false;
            }
            
            if (!modelFile.isFile()) {
                AppLogger.getInstance().log("Model path is not a file: " + modelFile.getAbsolutePath());
                return false;
            }
            
            if (!modelFile.getName().endsWith(".task")) {
                AppLogger.getInstance().log("Model file is not a .task file: " + modelFile.getAbsolutePath());
                return false;
            }
            
            if (modelFile.length() == 0) {
                AppLogger.getInstance().log("Model file is empty: " + modelFile.getAbsolutePath());
                return false;
            }
            
            AppLogger.getInstance().log("Model file validation passed: " + modelFile.getAbsolutePath());
            return true;
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error validating model file: " + e.getMessage());
            return false;
        }
    }
    
    /**
     * Loads model info from model_info.json (same as DownloadService saves)
     * @param modelDir Model directory
     * @return JSONObject with model info or null if not found
     */
    private JSONObject loadModelInfo(File modelDir) {
        try {
            if (modelDir == null || !modelDir.exists() || !modelDir.isDirectory()) {
                return null;
            }
            
            File modelInfoFile = new File(modelDir, "model_info.json");
            if (!modelInfoFile.exists()) {
                AppLogger.getInstance().log("model_info.json not found in: " + modelDir.getAbsolutePath());
                return null;
            }
            
            String content = new String(java.nio.file.Files.readAllBytes(modelInfoFile.toPath()));
            JSONObject modelInfo = new JSONObject(content);
            AppLogger.getInstance().log("Loaded model info from: " + modelInfoFile.getAbsolutePath());
            return modelInfo;
        } catch (Exception e) {
            AppLogger.getInstance().log("Error loading model info: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Shows the download UI and registers broadcast receiver for active downloads
     */
    private void showActiveDownloadUI() {
        try {
            // Show download stats box
            CardView downloadStatsBox = findViewById(R.id.downloadStatsBox);
            if (downloadStatsBox != null) {
                downloadStatsBox.setVisibility(View.VISIBLE);
            }
            
            // Get current downloading model info from SharedPreferences
            SharedPreferences prefs = getSharedPreferences("download_prefs", Context.MODE_PRIVATE);
            String currentDownloadingUrl = prefs.getString("currentDownloadingUrl", null);
            String currentModelName = prefs.getString("currentModelName", "Unknown Model");
            
            if (currentDownloadingUrl != null) {
                modelNameM = currentModelName;
                modelNameStats.setText("Downloading " + currentModelName);
                
                // Register broadcast receiver if not already registered
                if (!isDownloadReceiverRegistered) {
                    IntentFilter filter = new IntentFilter();
                    filter.addAction(DownloadService.ACTION_PROGRESS);
                    filter.addAction(DownloadService.ACTION_SPEED);
                    filter.addAction(DownloadService.ACTION_SIZE);
                    filter.addAction(DownloadService.ACTION_TIME);
                    filter.addAction("DOWNLOAD_COMPLETE");
                    LocalBroadcastManager.getInstance(this).registerReceiver(receiver, filter);
                    isDownloadReceiverRegistered = true;
                    AppLogger.getInstance().log("Download receiver registered for active download");
                }
                
                // Show indeterminate progress initially
                downloadProgress.setIndeterminate(true);
                progressPercentage.setText("Connecting...");
                
                Toast.makeText(this, "Resuming download display for " + currentModelName, Toast.LENGTH_SHORT).show();
            } else {
                AppLogger.getInstance().log("No current downloading URL found in preferences");
            }
        } catch (Exception e) {
            AppLogger.getInstance().log("Error showing active download UI: " + e.getMessage());
        }
    }
    
    /**
     * Gets all available models with their metadata
     * @return List of model info JSONObjects
     */
    private java.util.List<JSONObject> getAllAvailableModels() {
        java.util.List<JSONObject> models = new java.util.ArrayList<>();
        try {
            File llmsDir = new File(getFilesDir(), "llms");
            if (!llmsDir.exists() || !llmsDir.isDirectory()) {
                return models;
            }
            
            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs == null) {
                return models;
            }
            
            for (File modelDir : modelDirs) {
                JSONObject modelInfo = loadModelInfo(modelDir);
                if (modelInfo != null) {
                    models.add(modelInfo);
                } else {
                    // Create basic info for each .task file in the directory
                    File[] modelFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                    if (modelFiles != null && modelFiles.length > 0) {
                        // Add each model file as a separate entry
                        for (File modelFile : modelFiles) {
                            try {
                                JSONObject basicInfo = new JSONObject();
                                // Create unique model name by combining directory name and file name
                                String baseModelName = modelDir.getName().replace("-", " ");
                                String fileName = modelFile.getName().replace(".task", "");
                                String uniqueModelName = baseModelName + " (" + fileName + ")";
                                
                                basicInfo.put("modelName", uniqueModelName);
                                basicInfo.put("modelOnDeviceName", modelFile.getName());
                                basicInfo.put("modelFileName", modelFile.getName());
                                basicInfo.put("modelDir", modelDir.getName());
                                basicInfo.put("isDownloaded", true);
                                models.add(basicInfo);
                                AppLogger.getInstance().log("Added model: " + uniqueModelName + " from " + modelFile.getAbsolutePath());
                            } catch (Exception e) {
                                AppLogger.getInstance().log("Error creating basic model info for " + modelFile.getName() + ": " + e.getMessage());
                            }
                        }
                    }
                }
            }
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting all available models: " + e.getMessage());
        }
        return models;
    }

    /**
     * Gets the user prompt that corresponds to the given AI response
     * @param aiResponse The AI response text to find the corresponding prompt for
     * @return The user prompt that generated the response, or empty string if not found
     */
    public String getLastUserPromptForResponse(String aiResponse) {
        for (int i = 0; i < messages.size(); i++) {
            Message msg = messages.get(i);
            if (!msg.isUser() && msg.getText().equals(aiResponse)) {
                // Find the previous user message
                for (int j = i - 1; j >= 0; j--) {
                    Message prev = messages.get(j);
                    if (prev.isUser()) {
                        return prev.getText();
                    }
                }
            }
        }
        return null;
    }

    @Override
    public void onInit(int status) {
        if (status == TextToSpeech.SUCCESS) {
            // TTS initialization successful
            AppLogger.getInstance().log("TTS initialized successfully");
        } else {
            // TTS initialization failed
            AppLogger.getInstance().log("TTS initialization failed");
        }
    }
    private void showWhatsNewDialog() {
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View dialogView = inflater.inflate(R.layout.whats_new, null);
        com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this);
        builder.setView(dialogView);
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        //read raw resource: whats_new.txt
        String whatsNew = "";

        dialogView.findViewById(R.id.okButton).setOnClickListener(v -> dialog.dismiss());

    }
    private void showHelpCodeDialog() {
        runOnUiThread(() -> {
            final EditText codeInput = new EditText(this);
            codeInput.setHint("Enter 6-digit code");
            codeInput.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            new android.app.AlertDialog.Builder(this)
                    .setTitle("Connect to Help Desk")
                    .setMessage("Enter the 6-digit code provided by the help desk agent.")
                    .setView(codeInput)
                    .setPositiveButton("Connect", (dialog, which) -> {
                        String code = codeInput.getText().toString().trim();
                        if (code.length() == 6) {
                            connectToHelpSession(code);
                        } else {
                            Toast.makeText(this, "Invalid code", Toast.LENGTH_SHORT).show();
                        }
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });
    }
    public void clearChat(View view) {

        runOnUiThread(() -> {
            messages.clear();
            adapter.notifyDataSetChanged();
            recyclerView.scrollToPosition(0);
            if (prompt != null) {
                prompt.setText("");
            }
            AppLogger.getInstance().log("Chat cleared");
        });
    }
    private void connectToHelpSession(String code) {
        helpSessionCode = code;
        helpSessionRef = FirebaseDatabase.getInstance().getReference()
                .child("sessions").child(code).child("devices").child(deviceId);
        // Set connected:true
        helpSessionRef.child("connected").setValue(true);
        helpConnected = true;
        Toast.makeText(this, "Connected to help desk!", Toast.LENGTH_SHORT).show();
        // Listen for help desk chat messages
        if (helpChatListener != null) helpSessionRef.child("chat").removeEventListener(helpChatListener);
        helpChatListener = new ValueEventListener() {
            @Override
            public void onDataChange(DataSnapshot snapshot) {
                if (snapshot.exists()) {
                    Object value = snapshot.getValue();
                    if (value instanceof Map) {
                        Map chatMsg = (Map) value;
                        String from = chatMsg.get("from") != null ? chatMsg.get("from").toString() : "helpdesk";
                        String text = chatMsg.get("text") != null ? chatMsg.get("text").toString() : "";
                        if (!text.isEmpty()) {
                            // Show help desk message in chat
                            runOnUiThread(() -> {
                                messages.add(new Message("[Help Desk] " + text, false));
                                adapter.notifyItemInserted(messages.size() - 1);
                                recyclerView.scrollToPosition(messages.size() - 1);
                            });
                        }
                    }
                }
            }
            @Override
            public void onCancelled(DatabaseError error) {
                // Optionally handle error
            }
        };
        helpSessionRef.child("chat").addValueEventListener(helpChatListener);
    }

    private void showModelConfigDialog() {
        Log.d("NewUIActivity", "showModelConfigDialog() called");
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View dialogView = inflater.inflate(R.layout.model_config_dialog, null);
        Log.d("NewUIActivity", "Dialog view inflated successfully");

        final com.google.android.material.slider.Slider topKSlider = dialogView.findViewById(R.id.topKSlider);
        final com.google.android.material.textfield.TextInputEditText topKValue = dialogView.findViewById(R.id.topKValue);
        final com.google.android.material.slider.Slider topPSlider = dialogView.findViewById(R.id.topPSlider);
        final com.google.android.material.textfield.TextInputEditText topPValue = dialogView.findViewById(R.id.topPValue);
        final com.google.android.material.slider.Slider temperatureSlider = dialogView.findViewById(R.id.temperatureSlider);
        final com.google.android.material.textfield.TextInputEditText temperatureValue = dialogView.findViewById(R.id.temperatureValue);
        final com.google.android.material.slider.Slider maxTokensSlider = dialogView.findViewById(R.id.maxTokensSlider);
        final com.google.android.material.textfield.TextInputEditText maxTokensValue = dialogView.findViewById(R.id.maxTokensValue);
        final com.google.android.material.button.MaterialButtonToggleGroup acceleratorToggle = dialogView.findViewById(R.id.acceleratorToggle);
        final com.google.android.material.button.MaterialButton cpuButton = dialogView.findViewById(R.id.cpuButton);
        final com.google.android.material.button.MaterialButton gpuButton = dialogView.findViewById(R.id.gpuButton);
        final com.google.android.material.textfield.TextInputEditText randomSeedInput = dialogView.findViewById(R.id.randomSeedInput);

        // Set initial values (could be from current config)
        int initialTopK = 40;
        float initialTopP = 0.95f;
        float initialTemperature = 0.99f;
        final int initialMaxTokens;
        boolean useGpu = false;
        int initialRandomSeed = 0;
        // Try to load config for this model
        final String saveModelFileName;
        final File saveModelDir;
        if (getIntent() != null && getIntent().getStringExtra("modelFileName") != null && getIntent().getStringExtra("modelName") != null) {
            saveModelFileName = getIntent().getStringExtra("modelFileName");
            String modelNames = getIntent().getStringExtra("modelName");
            saveModelDir = new File(getFilesDir(), "llms/" + modelNames.toLowerCase().split("\\.")[0]);
            JSONObject config = loadModelConfig(saveModelDir, saveModelFileName);
            if (config != null) {
                initialTopK = config.optInt("topK", initialTopK);
                initialTopP = (float) config.optDouble("topP", initialTopP);
                initialTemperature = (float) config.optDouble("temperature", initialTemperature);
                initialMaxTokens = config.optInt("maxTokens", 4096);
                useGpu = config.optBoolean("useGpu", useGpu);
                initialRandomSeed = config.optInt("randomSeed", initialRandomSeed);
            } else {
                initialMaxTokens = 4096;
            }
        } else {
            saveModelFileName = null;
            saveModelDir = null;
            initialMaxTokens = 4096;
        }
        topKSlider.setValue(initialTopK);
        topKValue.setText(String.valueOf(initialTopK));
        topPSlider.setValue(initialTopP);
        topPValue.setText(String.valueOf(initialTopP));
        temperatureSlider.setValue(initialTemperature);
        temperatureValue.setText(String.valueOf(initialTemperature));
        maxTokensSlider.setValue(initialMaxTokens);
        maxTokensValue.setText(String.valueOf(initialMaxTokens));
        acceleratorToggle.check(useGpu ? R.id.gpuButton : R.id.cpuButton);
        randomSeedInput.setText(String.valueOf(initialRandomSeed));

        // Sync slider <-> text
        topKSlider.addOnChangeListener((slider, value, fromUser) -> topKValue.setText(String.valueOf((int) value)));
        topKValue.setOnEditorActionListener((v, actionId, event) -> {
            try { topKSlider.setValue(Float.parseFloat(topKValue.getText().toString())); } catch (Exception ignored) {}
            return false;
        });
        topPSlider.addOnChangeListener((slider, value, fromUser) -> topPValue.setText(String.format("%.2f", value)));
        topPValue.setOnEditorActionListener((v, actionId, event) -> {
            try { topPSlider.setValue(Float.parseFloat(topPValue.getText().toString())); } catch (Exception ignored) {}
            return false;
        });
        temperatureSlider.addOnChangeListener((slider, value, fromUser) -> temperatureValue.setText(String.format("%.2f", value)));
        temperatureValue.setOnEditorActionListener((v, actionId, event) -> {
            try { temperatureSlider.setValue(Float.parseFloat(temperatureValue.getText().toString())); } catch (Exception ignored) {}
            return false;
        });
        maxTokensSlider.addOnChangeListener((slider, value, fromUser) -> maxTokensValue.setText(String.valueOf((int) value)));
        maxTokensValue.setOnEditorActionListener((v, actionId, event) -> {
            try { maxTokensSlider.setValue(Float.parseFloat(maxTokensValue.getText().toString())); } catch (Exception ignored) {}
            return false;
        });

        com.google.android.material.dialog.MaterialAlertDialogBuilder builder = new com.google.android.material.dialog.MaterialAlertDialogBuilder(this);
        builder.setView(dialogView);
        androidx.appcompat.app.AlertDialog dialog = builder.create();
        Log.d("NewUIActivity", "Dialog created, about to show");
        dialogView.findViewById(R.id.cancelButton).setOnClickListener(v -> dialog.dismiss());
        dialogView.findViewById(R.id.okButton).setOnClickListener(v -> {
            int topK = (int) topKSlider.getValue();
            float topP = topPSlider.getValue();
            float temperature = temperatureSlider.getValue();
            boolean gpu = acceleratorToggle.getCheckedButtonId() == R.id.gpuButton;
            int maxTokens = (int) maxTokensSlider.getValue();
            int randomSeed = 0;
            try {
                String seedStr = randomSeedInput.getText() != null ? randomSeedInput.getText().toString().trim() : "";
                if (!seedStr.isEmpty()) randomSeed = Integer.parseInt(seedStr);
            } catch (Exception ignored) {}
            // Update LlmInferenceOptions and reload model
            if (llmInference != null) {
                String modelPath = null;
                if (saveModelFileName != null && saveModelDir != null) {
                    File modelFile = new File(saveModelDir, saveModelFileName);
                    modelPath = modelFile.getAbsolutePath();
                }
                if (modelPath != null) {
                    LlmInference.LlmInferenceOptions.Builder optionsBuilder = LlmInference.LlmInferenceOptions.builder()
                            .setModelPath(modelPath)
                            .setMaxTokens(maxTokens);
                    // Set accelerator if supported (pseudo-code, adjust as needed)
                    // optionsBuilder.setUseGpu(gpu);
                    LlmInferenceSession.LlmInferenceSessionOptions sessionOptions =
                            LlmInferenceSession.LlmInferenceSessionOptions.builder()
                                    .setTopK(topK)
                                    .setTemperature(temperature)
                                    .setTopP(topP)
                                    .setRandomSeed(randomSeed)
                                    .setGraphOptions(GraphOptions.builder().setEnableVisionModality(false).build())
                                    .build();
                    llmInference.close();
                    llmInference = LlmInference.createFromOptions(this, optionsBuilder.build());
                    isModelReady = true;
                    // Save session options for use in chat
                    this.sessionOptions = sessionOptions;
                    Toast.makeText(this, "Model config updated", Toast.LENGTH_SHORT).show();
                    // Save config to file
                    try {
                        JSONObject config = new JSONObject();
                        config.put("topK", topK);
                        config.put("topP", topP);
                        config.put("temperature", temperature);
                        config.put("maxTokens", maxTokens);
                        config.put("useGpu", gpu);
                        config.put("randomSeed", randomSeed);
                        saveModelConfig(saveModelDir, saveModelFileName, config);
                    } catch (Exception e) { e.printStackTrace(); }
                }
            }
            dialog.dismiss();
        });
        Log.d("NewUIActivity", "About to call dialog.show()");
        dialog.show();
        Log.d("NewUIActivity", "dialog.show() called successfully");
    }

    private void checkAndShowWhatsNew() {
        try {
            // Get current app version
            String currentVersion = getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
            
            // Get last seen version from SharedPreferences
            SharedPreferences prefs = getSharedPreferences("whats_new_prefs", MODE_PRIVATE);
            String lastSeenVersion = prefs.getString("last_seen_version", "");
            
            // Show What's New if version is different
            if (!currentVersion.equals(lastSeenVersion)) {
                showWhatsNewDialog(currentVersion);
            }
        } catch (Exception e) {
            Log.e("NewUIActivity", "Error checking app version", e);
        }
    }

    private void showWhatsNewDialog(String currentVersion) {
        LayoutInflater inflater = LayoutInflater.from(this);
        View dialogView = inflater.inflate(R.layout.whats_new, null);
        
        TextView whatsNewText = dialogView.findViewById(R.id.whats_new);
        Button okButton = dialogView.findViewById(R.id.okButton);
        
        // Set What's New content based on version
        String whatsNewContent = getWhatsNewContent(currentVersion);
        whatsNewText.setText(whatsNewContent);
        
        MaterialAlertDialogBuilder builder = new MaterialAlertDialogBuilder(this);
        builder.setView(dialogView);
        builder.setCancelable(false); // Prevent dismissing without clicking button
        
        AlertDialog dialog = builder.create();
        
        okButton.setOnClickListener(v -> {
            // Mark this version as seen
            SharedPreferences prefs = getSharedPreferences("whats_new_prefs", MODE_PRIVATE);
            SharedPreferences.Editor editor = prefs.edit();
            editor.putString("last_seen_version", currentVersion);
            editor.apply();
            
            dialog.dismiss();
        });
        
        dialog.show();
    }

    private String getWhatsNewContent(String version) {
        try {
            // Read content from raw/whats_new.txt file
            InputStream inputStream = getResources().openRawResource(R.raw.whats_new);
            BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream));
            StringBuilder content = new StringBuilder();
            String line;
            
            while ((line = reader.readLine()) != null) {
                content.append(line).append("\n");
            }
            
            reader.close();
            inputStream.close();
            
            return content.toString().trim();
            
        } catch (Exception e) {
            Log.e("NewUIActivity", "Error reading whats_new.txt", e);
            // Fallback content if file reading fails
            return "🔄 App Updated!\n\n" +
                   "• Bug fixes and performance improvements\n" +
                   "• Enhanced user experience\n" +
                   "• Updated AI model support\n" +
                   "• Stability improvements\n\n" +
                   "Version: " + version;
        }
    }
    public void showTTSBottomSheet(String text) {
        if (ttsBottomSheet != null && ttsBottomSheet.isVisible()) return;
        ttsSpeed = 1.0f;
        ttsElapsed = 0;
        if (tts != null) {
            tts.setSpeechRate(ttsSpeed);
            tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_id");
        }
        ttsBottomSheet = TTSBottomSheet.newInstance(text);
        ttsBottomSheet.setOnSpeedChangeListener(speed -> {
            ttsSpeed = speed;
            if (tts != null) tts.setSpeechRate(ttsSpeed);
        });
        ttsBottomSheet.setOnDismissListener(() -> {
            if (tts != null) tts.stop();
            if (ttsHandler != null && ttsProgressRunnable != null) ttsHandler.removeCallbacks(ttsProgressRunnable);
        });
        ttsBottomSheet.show(getSupportFragmentManager(), "tts_bottom_sheet");
        // Progress bar update logic
        ttsProgressRunnable = new Runnable() {
            @Override
            public void run() {
                ttsElapsed++;
                if (ttsBottomSheet != null) ttsBottomSheet.setProgress(ttsElapsed);
                if (ttsElapsed < 30) {
                    ttsHandler.postDelayed(this, 1000);
                }
            }
        };
        ttsHandler.postDelayed(ttsProgressRunnable, 1000);
    }
    private void startPulseAnimation(ImageView imageView) {
        // Remove any existing tint

    }

    private void stopPulseAnimation(ImageView imageView) {

    }
    private void saveModelConfig(File modelDir, String modelFileName, JSONObject config) {
        try {
            File configFile = new File(modelDir, "model_configs.json");
            JSONObject allConfigs = new JSONObject();
            if (configFile.exists()) {
                String content = new String(java.nio.file.Files.readAllBytes(configFile.toPath()));
                allConfigs = new JSONObject(content);
            }
            allConfigs.put(modelFileName, config);
            try (FileWriter writer = new FileWriter(configFile)) {
                writer.write(allConfigs.toString(2));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    // Helper: Load model config from model_configs.json
    private JSONObject loadModelConfig(File modelDir, String modelFileName) {
        try {
            File configFile = new File(modelDir, "model_configs.json");
            if (configFile.exists()) {
                String content = new String(java.nio.file.Files.readAllBytes(configFile.toPath()));
                JSONObject allConfigs = new JSONObject(content);
                if (allConfigs.has(modelFileName)) {
                    return allConfigs.getJSONObject(modelFileName);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

}
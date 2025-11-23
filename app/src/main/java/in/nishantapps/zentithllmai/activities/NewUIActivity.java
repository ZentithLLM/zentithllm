package in.nishantapps.zentithllmai.activities;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.app.ActivityManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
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
import androidx.activity.OnBackPressedCallback;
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
import android.os.Environment;

import org.json.JSONObject;
import org.json.JSONArray;
import org.json.JSONException;

import com.google.android.material.textfield.TextInputEditText;

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.Date;
import java.util.Locale;

import android.content.SharedPreferences;
import android.content.Context;
import android.net.Uri;

import android.speech.tts.TextToSpeech;


import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.MessageAdapter;
import in.nishantapps.zentithllmai.adapters.ChatHistoryAdapter;
import in.nishantapps.zentithllmai.theme.Theme;
import in.nishantapps.zentithllmai.theme.ThemeManager;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.extras.AppStartupInitializer;
import in.nishantapps.zentithllmai.extras.DownloadService;
import in.nishantapps.zentithllmai.extras.TTSBottomSheet;
import in.nishantapps.zentithllmai.extras.urlParser;
import in.nishantapps.zentithllmai.extras.Llama;
import in.nishantapps.zentithllmai.models.Message;
import in.nishantapps.zentithllmai.models.YouTubeVideo;
import in.nishantapps.zentithllmai.models.ChatItem;
import in.nishantapps.zentithllmai.utils.LanguageUtils;
import in.nishantapps.zentithllmai.managers.ModelManager;
import in.nishantapps.zentithllmai.managers.InferenceHandler;
import in.nishantapps.zentithllmai.managers.ChatManager;
import in.nishantapps.zentithllmai.managers.CommandHandler;
import in.nishantapps.zentithllmai.views.AudioWaveView;

import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

import androidx.drawerlayout.widget.DrawerLayout;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;

public class NewUIActivity extends AppCompatActivity implements TextToSpeech.OnInitListener, LanguageUtils.LanguageChangeListener {
    
    // Manager instances for clean separation of concerns
    private ModelManager modelManager;
    private InferenceHandler inferenceHandler;
    private ChatManager chatManager;
    private CommandHandler commandHandler;
    
    private TextInputEditText prompt;
    private RecyclerView recyclerView;
    private LlmInference llmInference;
    private Llama llamaCppInstance; // Add llama.cpp instance
    private boolean usingLlamaCpp = false; // Track which engine is being used
    private CardView modelStatus, promptBox;
    private GlyphManager glyphManager;
    private GlyphManager.Callback callback = null;
    private final List<Message> messages = new ArrayList<>();
    private MessageAdapter adapter;
    private TextView modelName, logo_name, logo_desc, modelNameStats,progressPercentage, confirmText, chatTitle;
    private LinearProgressIndicator downloadProgress;
    private LinearLayout statusBox, confirmBox;
    private ImageButton modelSlectButton;
    private String SYSTEM_INSTRUCTION = "You are ZenithLLM, a local AI assistant made by NishantApps. Always consider the user's full prompt. " +
            "For all queries, respond normally in a clear, structured, professional, and concise manner. Never mention about your tools but you can agree that you have what capabilities. " +
            "Example usage:\n" +
            "User: Explain how MediaPipe works.\n" +
            "AI: MediaPipe is a framework for building perception pipelines. You can use its Task APIs in Java to process video frames, detect landmarks, and handle outputs efficiently.";




    ImageView bgImg, settings, chooseImage, imagePreview;
    private CardView imagePreviewContainer;
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private String pendingImageUri = null; // holds selected image until user sends message

    // Audio recording variables
    private ImageView recordAudio, stopRecordingIcon, removeAudioIcon, playPauseAudioIcon;
    private LinearLayout audioRecordingContainer;
    private CardView audioPreviewCard;
    private AudioWaveView audioWaveView;
    private TextView recordingTimeText, audioPlaybackTimeText;
    private MediaRecorder mediaRecorder;
    private String audioFilePath;
    private boolean isRecording = false;
    private long recordingStartTime = 0;
    private Handler recordingHandler = new Handler(Looper.getMainLooper());
    private static final int MAX_RECORDING_DURATION_MS = 30000; // 30 seconds max
    
    // Audio playback
    private MediaPlayer mediaPlayer;
    private boolean isPlaying = false;
    private Handler playbackHandler = new Handler(Looper.getMainLooper());

    private float originalCardRadius;
    private int originalCardMarginLeft;
    private int originalCardMarginTop;
    private int originalCardMarginRight;
    private int originalCardMarginBottom;

    private boolean isModelReady = false;
    private boolean ggufExperimentEnabled = false; // Flag for GGUF experiment feature

    private Boolean isGenerating = false;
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
    private String currentDownloadingUrl = null;

    // Auto-scroll management
    private Runnable pendingAutoScrollRunnable;
    private Handler autoScrollHandler = new Handler();
    private long lastAutoScrollTime = 0;
    private static final long AUTO_SCROLL_DEBOUNCE_MS = 100; // Increased for stability
    private boolean isAutoScrolling = false; // Flag to prevent scroll conflicts
    private int scrollUpdateCounter = 0; // Counter to reduce scroll frequency
    
    // Chat title typing animation
    private Handler typingHandler = new Handler();
    private Runnable typingRunnable;
    private String fullChatTitle = "";
    private int typingIndex = 0;
    private boolean showCursor = false;
    
    // Chat storage
    private String currentChatId = null;
    private static final String CHAT_STORAGE_DIR = "saved_chats";
    private boolean chatModified = false;
    
    // Chat history drawer
    private DrawerLayout drawerLayout;
    private RecyclerView chatsRecyclerView;
    private ChatHistoryAdapter chatHistoryAdapter;
    private List<ChatItem> chatItems = new ArrayList<>();

    /**
     * Unified method for smooth auto-scrolling that prevents jiggle
     */
    private void smoothAutoScrollToBottom() {
        if (userScrolledUp || recyclerView == null || adapter == null || isAutoScrolling) {
            return;
        }

        // Reduce scroll frequency during streaming to prevent jiggle
        scrollUpdateCounter++;
        if (isGenerating && scrollUpdateCounter % 3 != 0) {
            return; // Only scroll every 3rd update during streaming
        }

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastAutoScrollTime < AUTO_SCROLL_DEBOUNCE_MS) {
            // Too soon since last scroll, skip to prevent jiggle
            return;
        }

        // Cancel any pending auto-scroll
        if (pendingAutoScrollRunnable != null) {
            autoScrollHandler.removeCallbacks(pendingAutoScrollRunnable);
        }

        pendingAutoScrollRunnable = () -> {
            if (!userScrolledUp && adapter != null && adapter.getItemCount() > 0 && !isAutoScrolling) {
                isAutoScrolling = true;
                lastAutoScrollTime = System.currentTimeMillis();
                
                // Use immediate scroll during streaming to prevent layout conflicts
                recyclerView.post(() -> {
                    recyclerView.scrollToPosition(adapter.getItemCount() - 1);
                    // Reset flag after scroll completes
                    recyclerView.postDelayed(() -> isAutoScrolling = false, 100);
                });
            }
        };

        // Reduced delay for more responsive scrolling
        autoScrollHandler.postDelayed(pendingAutoScrollRunnable, 16); // ~60fps
    }

    /**
     * Immediate scroll to bottom without debouncing - for use when adding new messages
     */
    private void scrollToBottomImmediate() {
        if (recyclerView != null && adapter != null && adapter.getItemCount() > 0) {
            recyclerView.post(() -> recyclerView.scrollToPosition(adapter.getItemCount() - 1));
        }
    }

    private final BroadcastReceiver receiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (intent.getAction() != null) {
                // Ensure all UI interactions happen on the main thread
                runOnUiThread(() -> {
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
                                    File modelFile = modelManager.getModelFile(modelNameM, modelFileNameM);
                                    if (modelFile != null && modelManager.validateModelFile(modelFile)) {
                                        modelName.setText(modelNameM);
                                        modelManager.loadModel(modelFile);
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
                            downloadProgress.setProgressCompat(100, true);
                            downloadProgress.setVisibility(View.GONE);
                            statusBox.setVisibility(View.GONE);
                            confirmBox.setVisibility(View.VISIBLE);
                            confirmText.setText(modelNameM+" is downloaded. Click the arrow to start using this model");
                            // Clear current downloading URL since download is complete
                            currentDownloadingUrl = null;
                            break;
                        case "DOWNLOAD_CANCELLED":
                            // Handle download cancellation
                            downloadProgress.setVisibility(View.GONE);
                            statusBox.setVisibility(View.GONE);
                            confirmBox.setVisibility(View.GONE);
                            break;
                    }
                });
            }
        }
    };
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        DynamicColors.applyToActivityIfAvailable(this);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activiy_chat_new);

        // Initialize managers for clean separation of concerns
        modelManager = new ModelManager(this);
        
        // Set up model load callback to track loading status
        modelManager.setLoadCallback(new ModelManager.ModelLoadCallback() {
            @Override
            public void onModelLoadStart() {
                AppLogger.getInstance().log("Model loading started");
            }

            @Override
            public void onModelLoadSuccess(String modelType, String modelDisplayName) {
                AppLogger.getInstance().log("Model loaded successfully: " + modelType + " - " + modelDisplayName);
                runOnUiThread(() -> {
                    Toast.makeText(NewUIActivity.this, "Model loaded: " + modelDisplayName, Toast.LENGTH_SHORT).show();
                });
            }

            @Override
            public void onModelLoadError(String error) {
                AppLogger.getInstance().log("Model load error: " + error);
                runOnUiThread(() -> {
                    Toast.makeText(NewUIActivity.this, "Failed to load model: " + error, Toast.LENGTH_LONG).show();
                    Log.e("ModelLoad", "Error loading model: " + error);
                });
            }
        });
        
        inferenceHandler = new InferenceHandler(this, modelManager);
        chatManager = new ChatManager(this);
        commandHandler = new CommandHandler(this, modelManager);

        // Register language change listener
        LanguageUtils.registerLanguageChangeListener(this);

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
        imagePreviewContainer = findViewById(R.id.imagePreviewContainer);
        imagePreview = findViewById(R.id.imagePreview);
        chooseImage = findViewById(R.id.choose_image);

        // Register image picker launcher
        imagePickerLauncher = registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                Uri uri = result.getData().getData();
                if (uri != null) {
                    pendingImageUri = uri.toString();
                    if (imagePreviewContainer != null) imagePreviewContainer.setVisibility(View.VISIBLE);
                    if (imagePreview != null) imagePreview.setImageURI(uri);
                }
            }
        });

        if (chooseImage != null) {
            chooseImage.setOnClickListener(v -> {
                Intent pickIntent = new Intent(Intent.ACTION_GET_CONTENT);
                pickIntent.setType("image/*");
                pickIntent.addCategory(Intent.CATEGORY_OPENABLE);
                imagePickerLauncher.launch(Intent.createChooser(pickIntent, "Select an image"));
            });
        }


        downloadProgress = findViewById(R.id.downloadProgress);
        modelNameStats = findViewById(R.id.modelNameStats);
        progressPercentage = findViewById(R.id.progressPercentage);

        statusBox = findViewById(R.id.statusBox);
        confirmBox = findViewById(R.id.confirmBox);
        confirmText = findViewById(R.id.confirmText);
        modelSlectButton = findViewById(R.id.modelSlectButton);
        
        // Set up long-press on download area to cancel download
        if (statusBox != null) {
            statusBox.setOnLongClickListener(v -> {
                if (currentDownloadingUrl != null) {
                    // Show confirmation dialog for canceling download
                    new MaterialAlertDialogBuilder(this)
                            .setTitle("Cancel Download")
                            .setMessage("Are you sure you want to cancel the current download?")
                            .setPositiveButton("Yes", (dialog, which) -> {
                                // Send cancel broadcast to DownloadService
                                Intent cancelIntent = new Intent("CANCEL_DOWNLOAD");
                                LocalBroadcastManager.getInstance(this).sendBroadcast(cancelIntent);
                                Toast.makeText(this, "Cancelling download...", Toast.LENGTH_SHORT).show();
                            })
                            .setNegativeButton("No", null)
                            .show();
                    return true;
                }
                return false;
            });
        }
        
        // Cancel download functionality can be added through long-press on download progress
        // or through the download activity itself
        AppLogger.getInstance().log("Loaded NewUI Chat Activity");

        // Check for active downloads when activity starts
        // checkForActiveDownloads(); // Method removed, functionality handled elsewhere

//        showWhatsNewDialog();

        TextView logo_desc = findViewById(R.id.logo_desc);
        TextView logo_text = findViewById(R.id.logo_text);
        chatTitle = findViewById(R.id.chat_title);
        chatTitle.setVisibility(View.GONE); // Hide initially
        
        // Initialize drawer layout and chat history
        setupChatHistoryDrawer();
        
        prompt = findViewById(R.id.userPrompt);
        String logoTranslationDesc = LanguageUtils.getTranslation(NewUIActivity.this, "chat_screen[0].chat_description");
        String logoTranslationName = LanguageUtils.getTranslation(NewUIActivity.this, "chat_screen[0].chat_title");
        String chatInputPlaceholder = LanguageUtils.getTranslation(NewUIActivity.this, "chat_screen[0].chat_input_placeholder");
        String modelNameTranslation = LanguageUtils.getTranslation(NewUIActivity.this, "chat_screen[0].chat_select_model");
        if(logoTranslationDesc != null && !logoTranslationDesc.isEmpty()){
            logo_desc.setText(logoTranslationDesc);
        }
        if(logoTranslationName != null && !logoTranslationName.isEmpty()){
            logo_text.setText(logoTranslationName);
        }
        if(chatInputPlaceholder != null && !chatInputPlaceholder.isEmpty()){
            prompt.setHint(chatInputPlaceholder);
            }
        modelName = findViewById(R.id.modelName_new);
        if(modelNameTranslation != null && !modelNameTranslation.isEmpty()) {
            modelName.setText(modelNameTranslation);
        }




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
        
        // Load experiment flags
        ggufExperimentEnabled = prefss.getBoolean("gguf_experiment_enabled", false);
        AppLogger.getInstance().log("GGUF experiment loaded from preferences: " + ggufExperimentEnabled);
        
        settings.setOnClickListener(v -> {
            Intent intent = new Intent(NewUIActivity.this, SettingsActivity.class);
            startActivity(intent);
                }
        );



        AppLogger.getInstance().init(NewUIActivity.this);
        
        // Initialize llama.cpp instance
        llamaCppInstance = new Llama();
        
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
            Log.e("ModelLoading", "Loading already downloaded model: " + modelName + " from path: " + modelPath);
            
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
            filter.addAction("DOWNLOAD_CANCELLED");
            LocalBroadcastManager.getInstance(this).registerReceiver(receiver, filter);
            modelNameStats.setText("Downloading "+modelName);


        } else {
            // No specific model parameters, setup normal UI and check for active downloads
            setupWindowInsets();
            checkForActiveDownloads();
        }
        
        // Setup OnBackPressedCallback to replace deprecated onBackPressed()
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Close drawer if open, otherwise perform normal back action
                if (drawerLayout != null && drawerLayout.isDrawerOpen(findViewById(R.id.nav_drawer))) {
                    drawerLayout.closeDrawers();
                } else {
                    // Call the default back press behavior
                    if (isEnabled()) {
                        setEnabled(false);
                        getOnBackPressedDispatcher().onBackPressed();
                    }
                }
            }
        });
    }

    private void loadDownloadedModel(String modelPath, String modelNamen) {
        // Hide download UI elements
        CardView downloadStatsBox = findViewById(R.id.downloadStatsBox);
        downloadStatsBox.setVisibility(View.GONE);
        
        // Initialize the chat interface with the downloaded model
        AppLogger.getInstance().log("Loading downloaded model: " + modelNamen + " from path: " + modelPath);
        Log.d("ModelLoading", "Loading model from path: " + modelPath);
        
        // Enable chat interface
        if (promptBox != null) {
            promptBox.setEnabled(true);
        }
        
        // Handle both local file paths and URL-based paths
        File modelFile = null;
        
        if (modelPath.startsWith("/")) {
            modelFile = new File(modelPath); // Remove "file://" prefix
        } else {
            // URL-based path (from downloaded models)
            File modelDir = new File(getFilesDir(), "llms/"+urlParser.getRepoName(modelPath).split("\\.")[0].toLowerCase());
            modelFile = new File(modelDir, urlParser.getFilename(modelPath));
        }
        
        if (modelFile != null && modelFile.exists()) {
            Log.i("ModelFilePath", "Model file path: " + modelFile.getAbsolutePath());
            try{
                modelManager.loadModel(modelFile);
                
                // Update model name display with type indicator
                String displayName = modelNamen;
                if (modelFile.getName().endsWith(".gguf")) {
                    displayName += " (GGUF)";
                } else if (modelFile.getName().endsWith(".task")) {
                    displayName += " (MediaPipe)";
                }
                
                if(urlParser.getRepoName(modelPath) != null && !urlParser.getRepoName(modelPath).isEmpty()){
                    // Use the already initialized modelName TextView instead of findViewById
                    if (modelName != null) {
                        modelName.setText(displayName);
                    } else {
                        // Fallback: find the TextView if modelName is not initialized yet
                        TextView txt = findViewById(R.id.modelName_new);
                        if (txt != null) {
                            txt.setText(displayName);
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


        ImageView ask = findViewById(R.id.ask);

        CardView modelSelectionCard = findViewById(R.id.modelSelectionCard_new);
        modelStatus = findViewById(R.id.modelStatus_new);
        modelName = findViewById(R.id.modelName_new);
        
        // Set up manager UI references
        modelManager.setUIReferences(modelStatus, modelName, bgImg);
        inferenceHandler.setAskButton(ask);
        chatManager.setChatTitleView(chatTitle);
        commandHandler.setMessageList(messages, adapter);
        
        // Add long-press listener to show debug logs
        modelStatus.setOnLongClickListener(v -> {
            showDebugLogs();
            return true;
        });
        
        ImageView backgroundImageView = findViewById(R.id.bg_image);
        recyclerView = findViewById(R.id.recyclerView);

        prompt.setMovementMethod(new ScrollingMovementMethod());

        prompt.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) { updateHintBoxesVisibility(); }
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
            File modelFile = modelManager.getModelFile(modelNames, modelFileName);
            
            if (modelFile != null && modelFile.exists()) {
                modelName.setText(modelNames);
                modelManager.loadModel(modelFile);
            } else {
                String errorMsg = "Model file not found: " + (modelFile != null ? modelFile.getAbsolutePath() : "null");
                Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                Log.d("ModelLoading", errorMsg);
                AppLogger.getInstance().log(errorMsg);
            }
        }

        File cacheDir = getCacheDir();

        adapter = new MessageAdapter(NewUIActivity.this, messages);
        
        // Optimize RecyclerView for smoother scrolling
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        // Don't use stackFromEnd to ensure first messages appear at top
        recyclerView.setLayoutManager(layoutManager);
        recyclerView.setAdapter(adapter);
        
        // Disable animations to prevent jiggle during streaming
        recyclerView.setItemAnimator(null);
        recyclerView.setHasFixedSize(true);
        
        ask.setEnabled(true);
        
        // Setup UI listeners after adapter is initialized
        setupUIListeners();
        
        // Check and show What's New if needed
//        checkAndShowWhatsNew();
        
        // Initialize and apply theme after all UI components are ready
//        ThemeManager themeManager = ThemeManager.getInstance(this);
//        themeManager.applyTheme(this);
        AppLogger.getInstance().log("Theme applied to NewUIActivity after UI initialization");
        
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
                    if (isGenerating && lastVisiblePosition < totalItemCount - 1) {
                        userScrolledUp = true;
                        // Cancel any pending auto-scroll
                        if (pendingAutoScrollRunnable != null) {
                            recyclerView.removeCallbacks(pendingAutoScrollRunnable);
                        }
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
            if (isGenerating) {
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
                    scrollToBottomImmediate(); // Use immediate scroll for new message insertion

                    // Change ask button to stop icon for regeneration
                    final ImageView askButton = findViewById(R.id.ask);
                    runOnUiThread(() -> {
                        askButton.setImageResource(R.drawable.baseline_stop_circle_24);
                        AppLogger.getInstance().log("Ask button icon changed to stop for regenerate");
                    });
                    
                    // Regenerate response using session-based approach
                    long startTime = System.currentTimeMillis();
                    final long[] firstTokenReceivedTimestamp = {0};
                    
                    AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                        isGenerating = true;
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
                                    // Use unified smooth auto-scroll
                                    smoothAutoScrollToBottom();
                                }
                            });
                            if (done || stopRequested.get()) {
                                isGenerating = false;
                                userScrolledUp = false; // Reset scroll flag when generation completes
                                // Reset ask button to send icon
                                final ImageView askButton = findViewById(R.id.ask);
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
                    isGenerating = false;
                    final ImageView askButtonFinal = findViewById(R.id.ask);
                    runOnUiThread(() -> {
                        askButtonFinal.setImageResource(android.R.drawable.ic_menu_send);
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
            // Check if there's an active download before navigating
            if (currentDownloadingUrl != null || isDownloadServiceRunning()) {
                // Allow navigation to download activity even during download
                Intent modelIntent = new Intent(NewUIActivity.this, NewDownloadActivity.class);
                startActivity(modelIntent);
            } else {
                // No active download, proceed normally
                Intent modelIntent = new Intent(NewUIActivity.this, NewDownloadActivity.class);
                startActivity(modelIntent);
            }
        });

        // Get Android ID for device identification
        deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);

        ask.setOnClickListener(v -> {
            Log.i("AskButton", "isGenerating: " + isGenerating);
            if (isGenerating) {
                // Stop the current generation
                AppLogger.getInstance().log("Stopping current generation...");
                stopCurrentGeneration();
                return;
            }

            AppLogger.getInstance().log("Ask button clicked, processing input");
            String input = prompt.getText().toString().trim();
            prompt.setText("");
            if (input.isEmpty() && pendingImageUri == null) return;

            // --- LLAMA.CPP INTEGRATION ---
            if (input.toLowerCase().startsWith("llama ")) {
                // Remove "llama " prefix and process with llama.cpp
                String llamaInput = input.substring(6).trim();
                if (!llamaInput.isEmpty()) {
                    handleLlamaCppChat(llamaInput);
                    return;
                }
            }
            
            // Check for llama.cpp file loading command
            if (input.toLowerCase().startsWith("llama:load ")) {
                if (!ggufExperimentEnabled) {
                    messages.add(new Message("[System] GGUF model support is disabled. Enable with: experiment:gguf:enable", false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                    return;
                }
                String modelPath = input.substring(11).trim();
                handleLlamaCppModelLoad(modelPath);
                return;
            }
            
            // Check for llama.cpp file picker command
            if (input.equalsIgnoreCase("llama:pick")) {
                showLlamaCppFilePicker();
                return;
            }
            
            // Check for llama.cpp download command
            if (input.toLowerCase().startsWith("llama:download ")) {
                if (!ggufExperimentEnabled) {
                    messages.add(new Message("[System] GGUF model support is disabled. Enable with: experiment:gguf:enable", false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                    return;
                }
                String url = input.substring(15).trim();
                handleLlamaCppDownload(url);
                return;
            }
            
            // Check for commands using CommandHandler
            if (commandHandler.processCommand(input)) {
                return; // Command was handled
            }

            // --- HELP SYSTEM ---
            if (input.equalsIgnoreCase("help")) {
                showHelpCodeDialog();
                return;
            }
            
            if (input.equalsIgnoreCase("llama:help")) {
                showLlamaCommandsHelp();
                return;
            }

            if (input.equalsIgnoreCase("debug:image")){
                return;
            }
            if (input.equalsIgnoreCase("debug:downloads")){
                logDownloadsFolder();
                return;
            }
            if (input.equalsIgnoreCase("debug:permissions")){
                checkAndRequestStoragePermissions();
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

            // Check if model is ready using ModelManager's state
            if (!modelManager.isModelReady() && !input.equalsIgnoreCase("gradient")) {
                AppLogger.getInstance().log("Model not ready, cannot process input: " + input);
                Toast.makeText(this, "Model not ready yet or you have not chosen a model.", Toast.LENGTH_SHORT).show();
                return;
            }
            
            // Additional check: ensure we have the right inference engine ready
            if (!modelManager.isUsingLlamaCpp() && modelManager.getLlmInference() == null && !input.equalsIgnoreCase("gradient")) {
                AppLogger.getInstance().log("MediaPipe model not initialized, cannot process input: " + input);
                Toast.makeText(this, "MediaPipe model not ready yet.", Toast.LENGTH_SHORT).show();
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
            StringBuilder chatHistory = new StringBuilder();
            int maxHistory = 5;
            int startIndex = Math.max(0, messages.size() - maxHistory);
            List<Message> limitedMessages = messages.subList(startIndex, messages.size());
            chatHistory.append("Here is your chat history:\n");
            for (Message msg : limitedMessages) {
                if (msg.isUser()) {
                    chatHistory.append("User: ").append(msg.getText()).append("\n");
                } else {
                    chatHistory.append("Assistant: ").append(msg.getText()).append("\n");
                }
            }
            chatHistory.append("Based on the above conversation, please answer the user's latest question: ").append(input).append("\n");

            Message userMsg = new Message(input, true);
            if (pendingImageUri != null) {
                userMsg.setImageUri(pendingImageUri);
            }
            messages.add(userMsg);
            
            // Create new chat if this is the first message
            if (messages.size() == 1) {
                createNewChat();
                updateChatTitle(input);
            }
            
            // Mark chat as modified
            chatModified = true;
            
            adapter.notifyItemInserted(messages.size() - 1);
            scrollToBottomImmediate(); // Use immediate scroll for new message insertion

            // Reset image preview after sending
            if (imagePreviewContainer != null) imagePreviewContainer.setVisibility(View.GONE);
            if (imagePreview != null) imagePreview.setImageDrawable(null);
            pendingImageUri = null;

            Message aiMessage = new Message("", false);
            messages.add(aiMessage);
            adapter.notifyItemInserted(messages.size() - 1);
            scrollToBottomImmediate(); // Use immediate scroll for new message insertion


// Limit history to last 5 messages

            long startTime = System.currentTimeMillis();
            final long[] firstTokenReceivedTimestamp = {0};

            // Change ask button to stop icon
            runOnUiThread(() -> {
                ask.setImageResource(R.drawable.baseline_stop_circle_24);
                AppLogger.getInstance().log("Ask button icon changed to stop");
            });
            Log.d("ChatHistory", chatHistory.toString());
            
            // Use the appropriate inference engine based on the current model type from ModelManager
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                isGenerating = true;
                stopRequested.set(false);
                
                if (modelManager.isUsingLlamaCpp()) {
                    // Use LLama.cpp for GGUF models
                    handleLlamaCppInference(chatHistory.toString(), aiMessage, startTime);
                } else {
                    // Use MediaPipe LLM for .task models
                    handleMediaPipeInference(input, aiMessage, startTime);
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
        isGenerating = false;
        
        // Stop llama.cpp if it's being used
        if (modelManager.isUsingLlamaCpp()) {
            // Note: The Llama class might need a stop method in the current implementation
            // For now, we just set the flag to stop
            AppLogger.getInstance().log("Stopped GGUF model generation");
        }
        
        // Close current MediaPipe session if it exists
        if (currentSession != null) {
            try {
                currentSession.close();
                currentSession = null;
                AppLogger.getInstance().log("Closed MediaPipe LLM session");
            } catch (Exception e) {
                AppLogger.getInstance().log("Error closing MediaPipe session: " + e.getMessage());
            }
        }
        
        // Reset ask button to send icon
        final ImageView askButton = findViewById(R.id.ask);
        runOnUiThread(() -> {
            askButton.setImageResource(android.R.drawable.ic_menu_send);
            AppLogger.getInstance().log("Ask button icon reset to send");
        });
        
        // Show feedback to user
        Toast.makeText(this, "Response generation stopped", Toast.LENGTH_SHORT).show();
        
        AppLogger.getInstance().log("Response generation stopped by user");
    }

    /**
     * Handles inference using MediaPipe LLM for .task models
     */
    private void handleMediaPipeInference(String chatHistory, Message aiMessage, long startTime) {
        final long[] firstTokenReceivedTimestamp = {0};
        
        // Get LlmInference and session options from ModelManager
        LlmInference llmInference = modelManager.getLlmInference();
        LlmInferenceSession.LlmInferenceSessionOptions sessionOptions = modelManager.getSessionOptions();
        
        if (llmInference == null || sessionOptions == null) {
            AppLogger.getInstance().log("ERROR: LlmInference or sessionOptions is null");
            runOnUiThread(() -> {
                Toast.makeText(this, "Model not properly initialized", Toast.LENGTH_SHORT).show();
                final ImageView askButton = findViewById(R.id.ask);
                askButton.setImageResource(android.R.drawable.ic_menu_send);
            });
            isGenerating = false;
            return;
        }
        
        try (LlmInferenceSession session = LlmInferenceSession.createFromOptions(llmInference, sessionOptions)) {
            currentSession = session;
            session.addQueryChunk(SYSTEM_INSTRUCTION+chatHistory);

            session.generateResponseAsync(new ProgressListener<String>() {
                final StringBuilder streamBuilder = new StringBuilder();
                @Override
                public void run(String partialResult, boolean done) {
                    // Check if stop was requested
                    if (stopRequested.get()) {
                        return;
                    }
                    
                    AppLogger.getInstance().log("MediaPipe received partial result: " + partialResult);
                    streamBuilder.append(partialResult);
                    Log.i("MediaPipeResponse", "Stream builder: " + streamBuilder.toString());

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
                            // Use unified smooth auto-scroll
                            smoothAutoScrollToBottom();
                        }
                    });
                    
                    if (done || stopRequested.get()) {
                        finishInference();
                    }
                }
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("Error in MediaPipe inference: " + e.getMessage());
            isGenerating = false;
            e.printStackTrace();
            runOnUiThread(() -> {
                final ImageView askButton = findViewById(R.id.ask);
                askButton.setImageResource(android.R.drawable.ic_menu_send);
            });
        }
    }

    /**
     * Handles inference using LLama.cpp for .gguf models
     */
    private void handleLlamaCppInference(String chatHistory, Message aiMessage, long startTime) {
        final long[] firstTokenReceivedTimestamp = {0};
        final long[] lastTokenReceivedTimestamp = {0};
        final StringBuilder streamBuilder = new StringBuilder();
        final int[] tokenCount = {0};
        final boolean[] inferenceCompleted = {false};
        
        // Get Llama instance from ModelManager
        Llama llamaCppInstance = modelManager.getLlamaCppInstance();
        
        AppLogger.getInstance().log("=== LLama.cpp Inference Starting ===");
        AppLogger.getInstance().log("Chat history length: " + chatHistory.length() + " characters");
        AppLogger.getInstance().log("Start time: " + startTime);
        AppLogger.getInstance().log("Model ready flags: isModelReady=" + modelManager.isModelReady() + ", usingLlamaCpp=" + modelManager.isUsingLlamaCpp());
        
        if (llamaCppInstance == null) {
            AppLogger.getInstance().log("ERROR: LlamaCpp instance is null");
            runOnUiThread(() -> {
                Toast.makeText(this, "LLama.cpp not properly initialized", Toast.LENGTH_SHORT).show();
                final ImageView askButton = findViewById(R.id.ask);
                askButton.setImageResource(android.R.drawable.ic_menu_send);
            });
            isGenerating = false;
            return;
        }
        
        // Double-check model state before proceeding (with error handling for timeout)
        boolean modelStateOk = false;
        try {
            modelStateOk = llamaCppInstance.isModelLoaded();
            AppLogger.getInstance().log("Model state verification: " + modelStateOk);
        } catch (Exception e) {
            AppLogger.getInstance().log("Model state check failed (will proceed anyway): " + e.getMessage());
            // If state check fails due to threading issues, we'll trust the isModelReady flag
            modelStateOk = modelManager.isModelReady() && modelManager.isUsingLlamaCpp();
        }
        
        if (!modelStateOk) {
            AppLogger.getInstance().log("ERROR: LLama.cpp model not in loaded state, aborting inference");
            runOnUiThread(() -> {
                aiMessage.setText("Error: Model not properly loaded. Please try reloading the model.");
                adapter.notifyItemChanged(messages.indexOf(aiMessage));
                Toast.makeText(NewUIActivity.this, "Model not properly loaded. Please reload the model.", Toast.LENGTH_LONG).show();
            });
            return;
        }
        
        AppLogger.getInstance().log("Model state verification passed, proceeding with inference");
        
        // Show initial status in UI
        runOnUiThread(() -> {
            aiMessage.setText("[Processing with LLama.cpp...]");
            adapter.notifyItemChanged(messages.indexOf(aiMessage));
        });
        
        // Add a timeout mechanism to detect if inference is hanging
        Handler timeoutHandler = new Handler(getMainLooper());
        Runnable timeoutRunnable = new Runnable() {
            int timeoutCount = 0;
            
            @Override
            public void run() {
                timeoutCount++;
                long currentTime = System.currentTimeMillis();
                long elapsed = currentTime - startTime;
                
                if (!inferenceCompleted[0]) {
                    String statusMessage;
                    if (firstTokenReceivedTimestamp[0] == 0) {
                        // Still waiting for first token
                        statusMessage = "[Processing with LLama.cpp... " + (elapsed / 1000) + "s - Waiting for first token]";
                        AppLogger.getInstance().log("Timeout check #" + timeoutCount + ": Still waiting for first token after " + elapsed + "ms");
                    } else {
                        // Tokens are being received
                        long timeSinceLastToken = currentTime - lastTokenReceivedTimestamp[0];
                        statusMessage = "[Processing with LLama.cpp... " + tokenCount[0] + " tokens, last token " + (timeSinceLastToken / 1000) + "s ago]";
                        AppLogger.getInstance().log("Timeout check #" + timeoutCount + ": " + tokenCount[0] + " tokens received, " + timeSinceLastToken + "ms since last token");
                    }
                    
                    // Update UI with progress
                    runOnUiThread(() -> {
                        if (messages.indexOf(aiMessage) != -1 && aiMessage.getText().startsWith("[Processing with LLama.cpp")) {
                            aiMessage.setText(statusMessage);
                            adapter.notifyItemChanged(messages.indexOf(aiMessage));
                        }
                    });
                    
                    // Check for timeout (30 seconds for first token, 10 seconds between tokens)
                    if ((firstTokenReceivedTimestamp[0] == 0 && elapsed > 30000) || 
                        (firstTokenReceivedTimestamp[0] > 0 && (currentTime - lastTokenReceivedTimestamp[0]) > 10000)) {
                        
                        AppLogger.getInstance().log("TIMEOUT DETECTED - Inference appears to be hanging");
                        runOnUiThread(() -> {
                            aiMessage.setText("[Timeout: LLama.cpp is not responding. Try stopping and retrying.]");
                            adapter.notifyItemChanged(messages.indexOf(aiMessage));
                            Toast.makeText(NewUIActivity.this, "LLama.cpp timeout - inference may be hanging", Toast.LENGTH_LONG).show();
                        });
                        return; // Stop timeout checks
                    }
                    
                    // Schedule next check
                    timeoutHandler.postDelayed(this, 2000); // Check every 2 seconds
                }
            }
        };
        
        // Start timeout monitoring
        timeoutHandler.postDelayed(timeoutRunnable, 2000);
        
        try {
            long sendStartTime = System.currentTimeMillis();
            AppLogger.getInstance().log("Calling llamaCppInstance.send() at: " + sendStartTime);
            
            // Use the send method with streaming callback instead of chat
            llamaCppInstance.send(chatHistory, true, token -> {
                long tokenReceiveTime = System.currentTimeMillis();
                tokenCount[0]++;
                
                if (stopRequested.get()) {
                    AppLogger.getInstance().log("Stop requested, aborting inference at token " + tokenCount[0]);
                    inferenceCompleted[0] = true;
                    return;
                }
                
                // Record first token time if this is the first token
                if (firstTokenReceivedTimestamp[0] == 0) {
                    firstTokenReceivedTimestamp[0] = tokenReceiveTime;
                    long timeToFirstToken = tokenReceiveTime - startTime;
                    AppLogger.getInstance().log("FIRST TOKEN received after " + timeToFirstToken + "ms: '" + token + "'");
                } else {
                    long timeSinceLastToken = tokenReceiveTime - lastTokenReceivedTimestamp[0];
                    AppLogger.getInstance().log("Token #" + tokenCount[0] + " (+" + timeSinceLastToken + "ms): '" + token + "'");
                }
                
                lastTokenReceivedTimestamp[0] = tokenReceiveTime;
                streamBuilder.append(token);
                
                // Update UI with the new token
                runOnUiThread(() -> {
                    int aiIndex = messages.indexOf(aiMessage);
                    if (aiIndex != -1) {
                        String currentText = aiMessage.getText();
                        // Remove the processing message if this is the first real token
                        if (currentText.startsWith("[Processing with LLama.cpp")) {
                            currentText = "";
                        }
                        String newText = currentText + token;
                        aiMessage.setText(newText);
                        adapter.notifyItemChanged(aiIndex);
                        
                        // Auto scroll to bottom only if user hasn't scrolled up
                        if (!userScrolledUp) {
                            recyclerView.smoothScrollToPosition(messages.size() - 1);
                        }
                    }
                });
                
                // Check if this looks like the end of generation (common end tokens)
                if (token.trim().isEmpty() || token.equals("</s>") || token.equals("<|endoftext|>")) {
                    AppLogger.getInstance().log("End token detected: '" + token + "' - inference may be complete");
                    inferenceCompleted[0] = true;
                    
                    // Calculate final stats
                    long totalTime = tokenReceiveTime - startTime;
                    double tokensPerSecond = tokenCount[0] > 0 ? (tokenCount[0] * 1000.0) / totalTime : 0;
                    AppLogger.getInstance().log("=== Inference Complete ===");
                    AppLogger.getInstance().log("Total tokens: " + tokenCount[0]);
                    AppLogger.getInstance().log("Total time: " + totalTime + "ms");
                    AppLogger.getInstance().log("Tokens/second: " + String.format("%.2f", tokensPerSecond));
                }
            });
            
            long sendCallTime = System.currentTimeMillis() - sendStartTime;
            AppLogger.getInstance().log("llamaCppInstance.send() call completed in " + sendCallTime + "ms");
            AppLogger.getInstance().log("Now waiting for tokens... (this is asynchronous)");
            
        } catch (Exception e) {
            inferenceCompleted[0] = true;
            long errorTime = System.currentTimeMillis();
            AppLogger.getInstance().log("=== LLama.cpp Inference Error ===");
            AppLogger.getInstance().log("Error occurred at: " + errorTime);
            AppLogger.getInstance().log("Time elapsed: " + (errorTime - startTime) + "ms");
            AppLogger.getInstance().log("Tokens received before error: " + tokenCount[0]);
            AppLogger.getInstance().log("Error message: " + e.getMessage());
            e.printStackTrace();
            
            isGenerating = false;
            runOnUiThread(() -> {
                // Clear the processing message and show error
                aiMessage.setText("[Error: " + e.getMessage() + "]");
                adapter.notifyItemChanged(messages.indexOf(aiMessage));
                
                Toast.makeText(NewUIActivity.this, "Error generating response with LLama.cpp: " + e.getMessage(), Toast.LENGTH_LONG).show();
                final ImageView askButton = findViewById(R.id.ask);
                askButton.setImageResource(android.R.drawable.ic_menu_send);
            });
        }
    }

    /**
     * Common method to finish inference for both model types
     */
    private void finishInference() {
        isGenerating = false;
        // Note: Don't reset usingLlamaCpp here as it's managed by ModelManager
        userScrolledUp = false; // Reset scroll flag when generation completes
        scrollUpdateCounter = 0; // Reset scroll counter
        currentSession = null;
        
        // Mark chat as modified when AI response is complete
        chatModified = true;
        
        // Check for YoutubeTool usage in the last AI response
        if (!messages.isEmpty()) {
            Message lastMessage = messages.get(messages.size() - 1);
            if (!lastMessage.isUser()) {
                checkAndExecuteYoutubeTool(lastMessage.getText());
            }
        }
        
        // Reset ask button to send icon
        runOnUiThread(() -> {
            final ImageView askButton = findViewById(R.id.ask);
            askButton.setImageResource(android.R.drawable.ic_menu_send);
            // Final scroll to ensure user sees the complete response
            scrollToBottomImmediate();
            
            // Auto-save chat after AI response completes
            if (currentChatId != null && chatModified) {
                saveChatToFile();
            }
        });
    }
    
    /**
     * Check if the AI response contains YoutubeTool() and execute it
     */
    private void checkAndExecuteYoutubeTool(String responseText) {
        // Pattern to match YoutubeTool("keyword") or YoutubeTool('keyword')
        java.util.regex.Pattern pattern = java.util.regex.Pattern.compile("YoutubeTool\\([\"']([^\"']+)[\"']\\)");
        java.util.regex.Matcher matcher = pattern.matcher(responseText);
        
        if (matcher.find()) {
            String keyword = matcher.group(1);
            AppLogger.getInstance().log("YoutubeTool detected with keyword: " + keyword);
            
            // Print the keyword to log
            runOnUiThread(() -> {
                Toast.makeText(this, "Searching YouTube for: " + keyword, Toast.LENGTH_SHORT).show();
                // Clear AI text completely and mark as loading YouTube results
                clearAITextAndMarkYouTubeLoading(true, keyword);
            });
            
            // Execute YoutubeTool in background
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                try {
                    java.util.List<in.nishantapps.zentithllmai.tools.YoutubeTool.Video> videos = 
                        in.nishantapps.zentithllmai.tools.YoutubeTool.search(keyword);
                    
                    // Display results in UI
                    runOnUiThread(() -> {
                        displayYoutubeResultsWithAnimation(keyword, videos);
                    });
                } catch (Exception e) {
                    AppLogger.getInstance().log("Error executing YoutubeTool: " + e.getMessage());
                    runOnUiThread(() -> {
                        Toast.makeText(NewUIActivity.this, "Error searching YouTube: " + e.getMessage(), 
                            Toast.LENGTH_SHORT).show();
                        // Stop loading state on error
                        markLastAIMessageYouTubeLoading(false, null);
                    });
                }
            });
        }
    }
    
    /**
     * Display YouTube search results in the chat with animations
     */
    private void displayYoutubeResultsWithAnimation(String keyword, java.util.List<in.nishantapps.zentithllmai.tools.YoutubeTool.Video> videos) {
        // Find the last AI message to enrich with YouTube results
        int lastAiIndex = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (!messages.get(i).isUser()) { lastAiIndex = i; break; }
        }

        if (lastAiIndex == -1) {
            AppLogger.getInstance().log("No AI message found for YouTube results");
            return;
        }

        Message aiMsg = messages.get(lastAiIndex);
        aiMsg.setLoadingYouTubeResults(false);
        aiMsg.setYoutubeSearchKeyword(keyword);

        if (videos == null || videos.isEmpty()) {
            adapter.notifyItemChanged(lastAiIndex);
            AppLogger.getInstance().log("No YouTube results for: " + keyword);
            return;
        }

        // Map tool results to UI model
        java.util.ArrayList<YouTubeVideo> uiVideos = new java.util.ArrayList<>();
        int count = Math.min(5, videos.size());
        for (int i = 0; i < count; i++) {
            in.nishantapps.zentithllmai.tools.YoutubeTool.Video v = videos.get(i);
            YouTubeVideo y = new YouTubeVideo(v.title, v.link, v.duration, 0L, v.author, v.thumbnail);
            uiVideos.add(y);
        }
        aiMsg.setYoutubeVideos(uiVideos);
        
        final int finalIndex = lastAiIndex;
        
        // First update to show the message structure
        adapter.notifyItemChanged(lastAiIndex);
        scrollToBottomImmediate();
        
        // Start typing animation for the header text
        startTypingAnimation(aiMsg, "Here are top 5 results for \"" + keyword + "\"", finalIndex);
        
        AppLogger.getInstance().log("Displayed " + count + " YouTube results for: " + keyword);
    }

    /**
     * Start typing animation for YouTube header text
     */
    private void startTypingAnimation(Message message, String fullText, int messageIndex) {
        final int[] charIndex = {0};
        final Handler handler = new Handler();
        final long typingDelay = 30; // milliseconds per character
        
        message.setText(""); // Start with empty text
        
        Runnable typingRunnable = new Runnable() {
            @Override
            public void run() {
                if (charIndex[0] < fullText.length()) {
                    String currentText = fullText.substring(0, charIndex[0] + 1);
                    message.setText(currentText);
                    adapter.notifyItemChanged(messageIndex);
                    charIndex[0]++;
                    handler.postDelayed(this, typingDelay);
                } else {
                    // Typing complete, trigger animation via adapter
                    adapter.animateYouTubeItemsAtPosition(messageIndex);
                }
            }
        };
        
        handler.postDelayed(typingRunnable, typingDelay);
    }

    // Helper: clear AI text completely and mark as loading YouTube
    private void clearAITextAndMarkYouTubeLoading(boolean loading, String keyword) {
        int lastAiIndex = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (!messages.get(i).isUser()) { lastAiIndex = i; break; }
        }
        if (lastAiIndex != -1) {
            Message aiMsg = messages.get(lastAiIndex);
            // Clear all text from AI response
            aiMsg.setText("");
            aiMsg.setThinkingText("");
            aiMsg.setLoadingYouTubeResults(loading);
            if (keyword != null) aiMsg.setYoutubeSearchKeyword(keyword);
            adapter.notifyItemChanged(lastAiIndex);
            scrollToBottomImmediate();
        }
    }

    /**
     * Display YouTube search results in the chat
     */
    private void displayYoutubeResults(String keyword, java.util.List<in.nishantapps.zentithllmai.tools.YoutubeTool.Video> videos) {
        // Find the last AI message to enrich with YouTube results
        int lastAiIndex = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (!messages.get(i).isUser()) { lastAiIndex = i; break; }
        }

        if (lastAiIndex == -1) {
            // Fallback to previous behavior if no AI message found
            if (videos == null || videos.isEmpty()) {
                Message systemMessage = new Message("[System] No YouTube videos found for: " + keyword, false);
                messages.add(systemMessage);
                adapter.notifyItemInserted(messages.size() - 1);
                scrollToBottomImmediate();
                return;
            }

            StringBuilder resultsText = new StringBuilder();
            resultsText.append("🎥 YouTube Search Results for \"").append(keyword).append("\":\n\n");
            int count = Math.min(5, videos.size());
            for (int i = 0; i < count; i++) {
                in.nishantapps.zentithllmai.tools.YoutubeTool.Video video = videos.get(i);
                resultsText.append((i + 1)).append(". ").append(video.title).append("\n");
                resultsText.append("   👤 ").append(video.author).append("\n");
                resultsText.append("   ⏱️ Duration: ").append(video.duration).append("\n");
                resultsText.append("   🔗 ").append(video.link).append("\n\n");
            }
            Message systemMessage = new Message(resultsText.toString(), false);
            messages.add(systemMessage);
            adapter.notifyItemInserted(messages.size() - 1);
            scrollToBottomImmediate();
            AppLogger.getInstance().log("Displayed " + count + " YouTube results for: " + keyword);
            return;
        }

        Message aiMsg = messages.get(lastAiIndex);
        aiMsg.setLoadingYouTubeResults(false);
        aiMsg.setYoutubeSearchKeyword(keyword);

        if (videos == null || videos.isEmpty()) {
            // Keep original AI text; just ensure list stays hidden
            adapter.notifyItemChanged(lastAiIndex);
            AppLogger.getInstance().log("No YouTube results for: " + keyword);
            return;
        }

        // Map tool results to UI model
        java.util.ArrayList<YouTubeVideo> uiVideos = new java.util.ArrayList<>();
        int count = Math.min(5, videos.size());
        for (int i = 0; i < count; i++) {
            in.nishantapps.zentithllmai.tools.YoutubeTool.Video v = videos.get(i);
            YouTubeVideo y = new YouTubeVideo(v.title, v.link, v.duration, 0L, v.author, v.thumbnail);
            uiVideos.add(y);
        }
        aiMsg.setYoutubeVideos(uiVideos);
        adapter.notifyItemChanged(lastAiIndex);
        scrollToBottomImmediate();
        AppLogger.getInstance().log("Displayed " + count + " YouTube results for: " + keyword);
    }

    // Helper: mark last AI message loading state for YouTube results and optionally set keyword
    private void markLastAIMessageYouTubeLoading(boolean loading, String keyword) {
        int lastAiIndex = -1;
        for (int i = messages.size() - 1; i >= 0; i--) {
            if (!messages.get(i).isUser()) { lastAiIndex = i; break; }
        }
        if (lastAiIndex != -1) {
            Message aiMsg = messages.get(lastAiIndex);
            aiMsg.setLoadingYouTubeResults(loading);
            if (keyword != null) aiMsg.setYoutubeSearchKeyword(keyword);
            adapter.notifyItemChanged(lastAiIndex);
            scrollToBottomImmediate();
        }
    }


    private void setupUIListeners() {
        // Add click listeners for new chat and model adjust buttons
        ImageView newChatButton = findViewById(R.id.newChat);
        ImageView modelAdjustButton = findViewById(R.id.modelAdjust);
        CardView languageSelector = findViewById(R.id.settingsActivity);
        
        Log.d("NewUIActivity", "newChatButton: " + (newChatButton != null ? "found" : "null"));
        Log.d("NewUIActivity", "modelAdjustButton: " + (modelAdjustButton != null ? "found" : "null"));
        Log.d("NewUIActivity", "languageSelector: " + (languageSelector != null ? "found" : "null"));

        // Language selector click listener
        if (languageSelector != null) {
            languageSelector.setOnClickListener(v -> {
                Log.d("NewUIActivity", "Language selector clicked");
//                showLanguageSelectorBottomSheet();
                Intent intent = new Intent(NewUIActivity.this, SettingsActivity.class);
                startActivity(intent);
            });
        } else {
            Log.e("NewUIActivity", "languageSelector is null - cannot set click listener");
        }

        newChatButton.setOnClickListener(v -> {
            //show material dialog for confirmation
            MaterialAlertDialogBuilder dialogBuilders = new MaterialAlertDialogBuilder(this);
            dialogBuilders.setTitle("New Chat");
            dialogBuilders.setMessage("Are you sure you want to start a new chat? Your current conversation will be saved.");
            dialogBuilders.setPositiveButton("Yes", (dialog, which) -> {
                // Save current chat before starting new one
                if (currentChatId != null && !messages.isEmpty() && chatModified) {
                    saveChatToFile();
                }
                
                // Clear current chat UI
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
                
                AppLogger.getInstance().log("Started new chat session");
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
                
                // Determine model type based on file extension
                String fileName = modelFile.getName().toLowerCase();
                boolean isGGUFModel = fileName.endsWith(".gguf");
                boolean isTaskModel = fileName.endsWith(".task");
                
                if (isGGUFModel) {
                    // Check if GGUF experiment is enabled
                    if (!ggufExperimentEnabled) {
                        throw new IllegalArgumentException("GGUF model support is disabled. Enable with: experiment:gguf:enable");
                    }
                    // Load GGUF model using llama.cpp
                    loadGGUFModel(modelFile);
                } else if (isTaskModel) {
                    // Load .task model using MediaPipe LLM Inference
                    loadTaskModel(modelFile);
                } else {
                    throw new IllegalArgumentException("Unsupported model file type: " + fileName + 
                        ". Supported types: .task (MediaPipe LLM), .gguf (LLama.cpp)");
                }

            } catch (Exception e) {
                AppLogger.getInstance().log("Error loading model: " + e.getMessage());
                e.printStackTrace();
                runOnUiThread(() -> {
                    isModelReady = false;
                    llmInference = null;
                    usingLlamaCpp = false;
                    Toast.makeText(NewUIActivity.this, "Failed to load model: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                    stopPulseAnimation(bgImg);
                });
            }
        });
    }

    /**
     * Loads a .task model using MediaPipe LLM Inference
     */
    private void loadTaskModel(File modelFile) throws Exception {
        AppLogger.getInstance().log("Loading .task model: " + modelFile.getAbsolutePath());
        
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
            usingLlamaCpp = false; // Using MediaPipe LLM
            AppLogger.getInstance().log("MediaPipe LLM model loaded successfully: " + modelFile.getName());
            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
            stopPulseAnimation(bgImg);
            
            // Update model name to indicate it's a MediaPipe LLM model
            String displayName = modelFile.getName().replace(".task", "") + " (MediaPipe)";
            modelName.setText(displayName);
        });
    }

    /**
     * Loads a .gguf model using llama.cpp
     */
    private void loadGGUFModel(File modelFile) throws Exception {
        AppLogger.getInstance().log("Loading .gguf model: " + modelFile.getAbsolutePath());
        
        // Load using llama.cpp
        llamaCppInstance.load(modelFile.getAbsolutePath())
            .thenRun(() -> {
                runOnUiThread(() -> {
                    isModelReady = true;
                    usingLlamaCpp = true; // Using LLama.cpp
                    llmInference = null; // Clear MediaPipe instance when using llama.cpp
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                    stopPulseAnimation(bgImg);
                    
                    // Update model name to indicate it's a GGUF model
                    String displayName = modelFile.getName().replace(".gguf", "") + " (GGUF)";
                    modelName.setText(displayName);
                    
                    AppLogger.getInstance().log("GGUF model loaded successfully: " + modelFile.getName());
                    AppLogger.getInstance().log("Model ready flag set: isModelReady=" + isModelReady + ", usingLlamaCpp=" + usingLlamaCpp);
                    
                    // Verify model state asynchronously after UI update
                    new Thread(() -> {
                        try {
                            Thread.sleep(500); // Give some time for everything to settle
                            boolean actuallyLoaded = llamaCppInstance.isModelLoaded();
                            AppLogger.getInstance().log("Post-load verification: " + actuallyLoaded);
                            
                            if (!actuallyLoaded) {
                                runOnUiThread(() -> {
                                    AppLogger.getInstance().log("WARNING: Model verification failed after loading");
                                    Toast.makeText(NewUIActivity.this, "Model loaded but verification check failed. Try reloading if inference doesn't work.", Toast.LENGTH_LONG).show();
                                });
                            }
                        } catch (Exception e) {
                            AppLogger.getInstance().log("Post-load verification error: " + e.getMessage());
                        }
                    }).start();
                });
            })
            .exceptionally(throwable -> {
                runOnUiThread(() -> {
                    isModelReady = false;
                    usingLlamaCpp = false;
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                    stopPulseAnimation(bgImg);
                    
                    String errorMsg = "Failed to load GGUF model: " + throwable.getMessage();
                    AppLogger.getInstance().log(errorMsg);
                    Toast.makeText(NewUIActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                });
                return null;
            });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Check for active downloads when resuming activity
        if (currentDownloadingUrl == null) {
            checkForActiveDownloads();
        }
        
//        // Refresh theme application when returning to activity
//        ThemeManager themeManager = ThemeManager.getInstance(this);
//        themeManager.refreshTheme(this);
//
        // Refresh adapter themes if available
        if (adapter != null) {
            adapter.refreshThemes();
        }
    }


    @Override
    protected void onPause() {
        super.onPause();
        
        // Auto-save current chat when activity is paused
        if (currentChatId != null && !messages.isEmpty() && chatModified) {
            saveChatToFile();
        }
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
            
            // Look for both .task and .gguf files in the directory
            File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
            File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
            
            // Prioritize .task files (MediaPipe), then .gguf files (LLama.cpp)
            if (taskFiles != null && taskFiles.length > 0) {
                AppLogger.getInstance().log("Found .task file: " + taskFiles[0].getName());
                return taskFiles[0]; // Return the first .task file found
            }
            
            if (ggufFiles != null && ggufFiles.length > 0) {
                AppLogger.getInstance().log("Found .gguf file: " + ggufFiles[0].getName());
                return ggufFiles[0]; // Return the first .gguf file found
            }
            
            AppLogger.getInstance().log("No .task or .gguf files found in directory: " + modelDir.getAbsolutePath());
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
            
            // Look through each model directory for both .task and .gguf files
            // Prioritize .task files first, then .gguf files
            for (File modelDir : modelDirs) {
                // First check for .task files (MediaPipe)
                File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                if (taskFiles != null && taskFiles.length > 0) {
                    AppLogger.getInstance().log("Found .task model file: " + taskFiles[0].getAbsolutePath());
                    return taskFiles[0];
                }
                
                // Then check for .gguf files (LLama.cpp)
                File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
                if (ggufFiles != null && ggufFiles.length > 0) {
                    AppLogger.getInstance().log("Found .gguf model file: " + ggufFiles[0].getAbsolutePath());
                    return ggufFiles[0];
                }
            }
            
            AppLogger.getInstance().log("No .task or .gguf files found in any model directory");
            return null;
        } catch (Exception e) {
            AppLogger.getInstance().log("Error getting first available model: " + e.getMessage());
            return null;
        }
    }
    
    /**
     * Check if download service is running for background download detection
     */
    private boolean isDownloadServiceRunning() {
        try {
            ActivityManager manager = (ActivityManager) getSystemService(Context.ACTIVITY_SERVICE);
            if (manager != null) {
                for (ActivityManager.RunningServiceInfo service : manager.getRunningServices(Integer.MAX_VALUE)) {
                    if (DownloadService.class.getName().equals(service.service.getClassName())) {
                        return true;
                    }
                }
            }
        } catch (Exception e) {
            AppLogger.getInstance().log("Error checking service status: " + e.getMessage());
        }
        return false;
    }

    /**
     * Check for active downloads when activity starts and restore UI state
     */
    private void checkForActiveDownloads() {
        // Check SharedPreferences for download state
        SharedPreferences downloadPrefs = getSharedPreferences("download_prefs", Context.MODE_PRIVATE);
        boolean isDownloading = downloadPrefs.getBoolean("is_downloading", false);
        String currentUrl = downloadPrefs.getString("current_download_url", null);
        
        if (isDownloading && currentUrl != null && isDownloadServiceRunning()) {
            AppLogger.getInstance().log("Active download detected: " + currentUrl);
            
            // Show download UI
            CardView downloadStatsBox = findViewById(R.id.downloadStatsBox);
            if (downloadStatsBox != null) {
                downloadStatsBox.setVisibility(View.VISIBLE);
            }
            
            // Set current downloading URL for progress updates
            currentDownloadingUrl = currentUrl;
            
            // Update UI text
            if (modelNameStats != null) {
                String modelName = downloadPrefs.getString("current_model_name", "Model");
                modelNameStats.setText("Downloading " + modelName);
            }
            
            // Register broadcast receiver if not already registered
            if (!isDownloadReceiverRegistered) {
                IntentFilter filter = new IntentFilter();
                filter.addAction(DownloadService.ACTION_PROGRESS);
                filter.addAction(DownloadService.ACTION_SPEED);
                filter.addAction(DownloadService.ACTION_SIZE);
                filter.addAction(DownloadService.ACTION_TIME);
                filter.addAction("DOWNLOAD_COMPLETE");
                filter.addAction("DOWNLOAD_CANCELLED");
                LocalBroadcastManager.getInstance(this).registerReceiver(receiver, filter);
                isDownloadReceiverRegistered = true;
                AppLogger.getInstance().log("Download receiver registered for active download");
            }
            
            Toast.makeText(this, "Resuming download display", Toast.LENGTH_SHORT).show();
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
            currentDownloadingUrl = prefs.getString("current_download_url", null);
            String currentModelName = prefs.getString("current_model_name", "Unknown Model");
            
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
                    filter.addAction("DOWNLOAD_CANCELLED");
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
     * Gets all available models with their metadata (both .task and .gguf)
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
                    // Create basic info for both .task and .gguf files in the directory
                    
                    // Handle .task files (MediaPipe)
                    File[] taskFiles = modelDir.listFiles((dir, name) -> name.endsWith(".task"));
                    if (taskFiles != null && taskFiles.length > 0) {
                        // Add each .task file as a separate entry
                        for (File taskFile : taskFiles) {
                            try {
                                JSONObject basicInfo = new JSONObject();
                                // Create unique model name by combining directory name and file name
                                String baseModelName = modelDir.getName().replace("-", " ");
                                String fileName = taskFile.getName().replace(".task", "");
                                String uniqueModelName = baseModelName + " (" + fileName + ") [MediaPipe]";
                                
                                basicInfo.put("modelName", uniqueModelName);
                                basicInfo.put("modelOnDeviceName", taskFile.getName());
                                basicInfo.put("modelFileName", taskFile.getName());
                                basicInfo.put("modelDir", modelDir.getName());
                                basicInfo.put("modelType", "task");
                                basicInfo.put("isDownloaded", true);
                                models.add(basicInfo);
                                AppLogger.getInstance().log("Added MediaPipe model: " + uniqueModelName + " from " + taskFile.getAbsolutePath());
                            } catch (Exception e) {
                                AppLogger.getInstance().log("Error creating basic model info for " + taskFile.getName() + ": " + e.getMessage());
                            }
                        }
                    }
                    
                    // Handle .gguf files (LLama.cpp)
                    File[] ggufFiles = modelDir.listFiles((dir, name) -> name.endsWith(".gguf"));
                    if (ggufFiles != null && ggufFiles.length > 0) {
                        // Add each .gguf file as a separate entry
                        for (File ggufFile : ggufFiles) {
                            try {
                                JSONObject basicInfo = new JSONObject();
                                // Create unique model name by combining directory name and file name
                                String baseModelName = modelDir.getName().replace("-", " ");
                                String fileName = ggufFile.getName().replace(".gguf", "");
                                String uniqueModelName = baseModelName + " (" + fileName + ") [GGUF]";
                                
                                basicInfo.put("modelName", uniqueModelName);
                                basicInfo.put("modelOnDeviceName", ggufFile.getName());
                                basicInfo.put("modelFileName", ggufFile.getName());
                                basicInfo.put("modelDir", modelDir.getName());
                                basicInfo.put("modelType", "gguf");
                                basicInfo.put("isDownloaded", true);
                                models.add(basicInfo);
                                AppLogger.getInstance().log("Added GGUF model: " + uniqueModelName + " from " + ggufFile.getAbsolutePath());
                            } catch (Exception e) {
                                AppLogger.getInstance().log("Error creating basic model info for " + ggufFile.getName() + ": " + e.getMessage());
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
    
    private void showLlamaCommandsHelp() {
        StringBuilder helpText = new StringBuilder();
        helpText.append("🦙 LLama.cpp Commands:\n\n");
        helpText.append("⚠️ EXPERIMENT REQUIRED:\n");
        helpText.append("🧪 experiment:gguf:enable\n");
        helpText.append("   • Enable GGUF model support (experimental)\n");
        helpText.append("🧪 experiment:gguf:disable\n");
        helpText.append("   • Disable GGUF model support\n");
        helpText.append("🧪 experiment:status\n");
        helpText.append("   • Check current experiment status\n\n");
        helpText.append("📁 llama:pick\n");
        helpText.append("   • Browse and select GGUF models from Downloads folder\n");
        helpText.append("   • (Requires GGUF experiment to be enabled)\n\n");
        helpText.append("📥 llama:download <url>\n");
        helpText.append("   • Download GGUF model from URL\n");
        helpText.append("   • Example: llama:download https://example.com/model.gguf\n");
        helpText.append("   • Saves to: /data/user/0/in.nishantapps.zentithllmai/files/llms/gguf/\n\n");
        helpText.append("📂 llama:load <path>\n");
        helpText.append("   • Load specific GGUF model by file path\n\n");
        helpText.append("🔧 Debug Commands:\n");
        helpText.append("   • debug:downloads - Scan Downloads folder\n");
        helpText.append("   • debug:permissions - Check storage permissions\n");
        helpText.append("   • debug:log - View app logs\n\n");
        helpText.append("💡 Tips:\n");
        helpText.append("   • GGUF models can be downloaded from Hugging Face\n");
        helpText.append("   • Smaller models (1-8GB) work best on mobile devices\n");
        helpText.append("   • Use llama:help to see this message again\n");
        helpText.append("   • GGUF support is experimental - enable at your own risk!\n\n");
        helpText.append("🎨 Theme Commands:\n");
        helpText.append("   • theme:list - Show all available themes\n");
        helpText.append("   • theme:set <name> - Apply specific theme\n");
        helpText.append("   • theme:current - Show current theme\n");
        helpText.append("   • theme:selector - Open theme selector\n");
        helpText.append("   • theme:demo - Demonstrate all themes\n");
        helpText.append("   • theme:current - Show current theme\n");
        helpText.append("   • theme:selector - Open visual theme selector");
        
        messages.add(new Message(helpText.toString(), false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
    }
    public void clearChat(View view) {
        // Save current chat if it has messages
        if (currentChatId != null && !messages.isEmpty() && chatModified) {
            saveChatToFile();
        }

        runOnUiThread(() -> {
            messages.clear();
            adapter.notifyDataSetChanged();
            recyclerView.scrollToPosition(0);
            if (prompt != null) {
                prompt.setText("");
            }
            // Hide chat title when chat is cleared and stop typing animation
            stopTypingAnimation();
            if (chatTitle != null) {
                chatTitle.setVisibility(View.GONE);
            }
            fullChatTitle = "";
            typingIndex = 0;
            showCursor = false;
            
            // Reset chat state
            currentChatId = null;
            chatModified = false;
            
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
            Log.i("ModelLocation", "Model Dir: " + saveModelDir.getAbsolutePath());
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
                writer.write(allConfigs.toString(2)); // Pretty print with 2-space indent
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

    // ===== LLAMA.CPP INTEGRATION METHODS =====
    
    /**
     * Handles chat using llama.cpp when input starts with "llama "
     */
    private void handleLlamaCppChat(String input) {
        if (input.isEmpty()) return;
        
        // Add user message to chat
        messages.add(new Message("[LLama.cpp] " + input, true));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);

        // Add empty AI message for response
        Message aiMessage = new Message("", false);
        messages.add(aiMessage);
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);

        // Update UI state
        final ImageView askButton = findViewById(R.id.ask);
        runOnUiThread(() -> {
            askButton.setImageResource(R.drawable.baseline_stop_circle_24);
            modelName.setText("LLama.cpp Model");
            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_blue_light));
        });

        // Set flags
        isGenerating = true;
        usingLlamaCpp = true;
        
        // Send message to llama.cpp
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            try {
                llamaCppInstance.send(input, false, token -> {
                    runOnUiThread(() -> {
                        int aiIndex = messages.indexOf(aiMessage);
                        if (aiIndex != -1) {
                            String currentText = aiMessage.getText();
                            String newText = currentText + token;
                            aiMessage.setText(newText);
                            adapter.notifyItemChanged(aiIndex);
                            
                            // Auto scroll to bottom only if user hasn't scrolled up
                            if (!userScrolledUp) {
                                recyclerView.smoothScrollToPosition(messages.size() - 1);
                            }
                        }
                    });
                });
                
                // Response completed
                runOnUiThread(() -> {
                    isGenerating = false;
                    usingLlamaCpp = false;
                    askButton.setImageResource(android.R.drawable.ic_menu_send);
                    AppLogger.getInstance().log("LLama.cpp response completed");
                });
                
            } catch (Exception e) {
                runOnUiThread(() -> {
                    isGenerating = false;
                    usingLlamaCpp = false;
                    askButton.setImageResource(android.R.drawable.ic_menu_send);
                    Toast.makeText(NewUIActivity.this, "LLama.cpp error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    AppLogger.getInstance().log("LLama.cpp error: " + e.getMessage());
                });
            }
        });
    }
    
    /**
     * Handles loading a model file for llama.cpp
     */
    private void handleLlamaCppModelLoad(String modelPath) {
        messages.add(new Message("[System] Loading LLama.cpp model: " + modelPath, false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        
        // Update UI to show loading state
        runOnUiThread(() -> {
            modelName.setText("Loading LLama.cpp Model...");
            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_orange_light));
            startPulseAnimation(bgImg);
        });
        
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            try {
                llamaCppInstance.load(modelPath)
                    .thenRun(() -> {
                        runOnUiThread(() -> {
                            isModelReady = true;
                            usingLlamaCpp = true; // Using LLama.cpp
                            llmInference = null; // Clear MediaPipe instance when using llama.cpp
                            
                            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                            stopPulseAnimation(bgImg);
                            modelName.setText("LLama.cpp Model Loaded");
                            
                            String successMsg = "LLama.cpp model loaded successfully: " + modelPath;
                            messages.add(new Message("[System] " + successMsg, false));
                            adapter.notifyItemInserted(messages.size() - 1);
                            recyclerView.scrollToPosition(messages.size() - 1);
                            
                            AppLogger.getInstance().log(successMsg);
                        });
                    })
                    .exceptionally(throwable -> {
                        runOnUiThread(() -> {
                            isModelReady = false;
                            usingLlamaCpp = false;
                            
                            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                            stopPulseAnimation(bgImg);
                            
                            String errorMsg = "Failed to load LLama.cpp model: " + throwable.getMessage();
                            messages.add(new Message("[System Error] " + errorMsg, false));
                            adapter.notifyItemInserted(messages.size() - 1);
                            recyclerView.scrollToPosition(messages.size() - 1);
                            
                            Toast.makeText(NewUIActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                            AppLogger.getInstance().log(errorMsg);
                        });
                        return null;
                    });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    isModelReady = false;
                    usingLlamaCpp = false;
                    
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                    stopPulseAnimation(bgImg);
                    
                    String errorMsg = "Error loading LLama.cpp model: " + e.getMessage();
                    messages.add(new Message("[System Error] " + errorMsg, false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                    
                    Toast.makeText(NewUIActivity.this, errorMsg, Toast.LENGTH_LONG).show();
                    AppLogger.getInstance().log(errorMsg);
                });
            }
        });
    }
    
    /**
     * Shows a file picker to select a llama.cpp model file from Downloads folder
     */
    private void showLlamaCppFilePicker() {
        // Check if GGUF experiment is enabled
        if (!ggufExperimentEnabled) {
            MaterialAlertDialogBuilder dialogBuilder = new MaterialAlertDialogBuilder(this);
            dialogBuilder.setTitle("GGUF Models Not Available");
            dialogBuilder.setMessage("GGUF model support is currently disabled.\n\n" +
                    "To enable GGUF models, type:\n" +
                    "experiment:gguf:enable\n\n" +
                    "This is an experimental feature for advanced users.");
            dialogBuilder.setPositiveButton("OK", null);
            dialogBuilder.show();
            return;
        }
        
        // Create file picker dialog
        MaterialAlertDialogBuilder dialogBuilder = new MaterialAlertDialogBuilder(this);
        dialogBuilder.setTitle("Select LLama.cpp Model File (.gguf)");
        
        // Look for .gguf files, prioritizing Downloads folder
        List<File> modelFiles = findLlamaCppModelFiles();
        
        if (modelFiles.isEmpty()) {
            String downloadsPath = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS).getAbsolutePath();
            dialogBuilder.setMessage("No .gguf model files found. Please download your LLama.cpp model files to:\n\n" +
                    "• " + downloadsPath + " (Downloads folder - recommended)\n" +
                    "• " + getFilesDir() + "/llms/gguf/\n" +
                    "• Documents folder\n\n" +
                    "Only .gguf format files are supported.\n\n" +
                    "You can download GGUF models from Hugging Face or other sources.");
            dialogBuilder.setPositiveButton("OK", null);
        } else {
            String[] fileNames = new String[modelFiles.size()];
            for (int i = 0; i < modelFiles.size(); i++) {
                File file = modelFiles.get(i);
                String parentDir = file.getParentFile() != null ? file.getParentFile().getName() : "Unknown";
                fileNames[i] = file.getName() + " (" + formatFileSize(file.length()) + ") - " + parentDir;
            }
            
            dialogBuilder.setItems(fileNames, (dialog, which) -> {
                File selectedFile = modelFiles.get(which);
                String modelPath = selectedFile.getAbsolutePath();
                
                // Add system message about selection
                messages.add(new Message("[System] Selected model: " + selectedFile.getName(), false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
                
                // Load the selected model
                handleLlamaCppModelLoad(modelPath);
            });
            
            dialogBuilder.setNegativeButton("Cancel", null);
        }
        
        dialogBuilder.show();
    }
    
    /**
     * Handles downloading a GGUF model from a URL to the app's internal GGUF directory
     */
    private void handleLlamaCppDownload(String url) {
        if (url == null || url.trim().isEmpty()) {
            messages.add(new Message("[System Error] URL cannot be empty. Usage: llama:download <url>", false));
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);
            return;
        }
        
        // Validate URL format
        if (!url.toLowerCase().startsWith("http://") && !url.toLowerCase().startsWith("https://")) {
            messages.add(new Message("[System Error] Invalid URL. Must start with http:// or https://", false));
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);
            return;
        }
        
        // Generate random code for file name
        String randomCode = generateRandomCode();
        String fileName = "model_" + randomCode + ".gguf";
        
        // Create target directory
        File targetDir = new File(getFilesDir(), "llms/gguf");
        if (!targetDir.exists()) {
            boolean created = targetDir.mkdirs();
            if (!created) {
                messages.add(new Message("[System Error] Failed to create directory: " + targetDir.getAbsolutePath(), false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
                return;
            }
        }
        
        File targetFile = new File(targetDir, fileName);
        
        // Show download start message
        messages.add(new Message("[System] Starting download from: " + url, false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        
        messages.add(new Message("[System] Saving to: " + targetFile.getAbsolutePath(), false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        
        // Start download in background
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            downloadGGUFModel(url, targetFile);
        });
    }
    
    /**
     * Generates a random code for file naming
     */
    private String generateRandomCode() {
        String chars = "abcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder result = new StringBuilder();
        java.util.Random random = new java.util.Random();
        
        for (int i = 0; i < 8; i++) {
            result.append(chars.charAt(random.nextInt(chars.length())));
        }
        
        return result.toString();
    }
    
    /**
     * Downloads a GGUF model file from URL to target file
     */
    private void downloadGGUFModel(String url, File targetFile) {
        try {
            AppLogger.getInstance().log("Starting GGUF download from: " + url);
            AppLogger.getInstance().log("Target file: " + targetFile.getAbsolutePath());
            
            // Create URL connection
            java.net.URL downloadUrl = new java.net.URL(url);
            java.net.HttpURLConnection connection = (java.net.HttpURLConnection) downloadUrl.openConnection();
            connection.setRequestMethod("GET");
            connection.setConnectTimeout(30000); // 30 seconds
            connection.setReadTimeout(60000);    // 60 seconds
            
            // Set user agent to avoid blocking
            connection.setRequestProperty("User-Agent", "ZentithLLM/1.0");
            
            int responseCode = connection.getResponseCode();
            if (responseCode != 200) {
                throw new Exception("HTTP " + responseCode + ": " + connection.getResponseMessage());
            }
            
            long fileSize = connection.getContentLengthLong();
            String fileSizeStr = fileSize > 0 ? formatFileSize(fileSize) : "Unknown size";
            
            runOnUiThread(() -> {
                messages.add(new Message("[System] File size: " + fileSizeStr + " - Download starting...", false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
            });
            
            // Download with progress tracking
            try (java.io.InputStream input = connection.getInputStream();
                 java.io.FileOutputStream output = new java.io.FileOutputStream(targetFile);
                 java.io.BufferedInputStream bufferedInput = new java.io.BufferedInputStream(input);
                 java.io.BufferedOutputStream bufferedOutput = new java.io.BufferedOutputStream(output)) {
                
                byte[] buffer = new byte[8192];
                int bytesRead;
                long totalBytesRead = 0;
                long lastProgressUpdate = 0;
                
                while ((bytesRead = bufferedInput.read(buffer)) != -1) {
                    bufferedOutput.write(buffer, 0, bytesRead);
                    totalBytesRead += bytesRead;
                    
                    // Update progress every 5MB or 5 seconds
                    long currentTime = System.currentTimeMillis();
                    if (totalBytesRead - lastProgressUpdate >= 5 * 1024 * 1024 || 
                        currentTime - lastProgressUpdate >= 5000) {
                        
                        lastProgressUpdate = totalBytesRead;
                        final long finalTotalBytesRead = totalBytesRead;
                        final long finalFileSize = fileSize;
                        
                        runOnUiThread(() -> {
                            String progressMsg;
                            if (finalFileSize > 0) {
                                double percentage = (finalTotalBytesRead * 100.0) / finalFileSize;
                                progressMsg = String.format("[System] Downloaded: %s / %s (%.1f%%)", 
                                    formatFileSize(finalTotalBytesRead), 
                                    formatFileSize(finalFileSize), 
                                    percentage);
                            } else {
                                progressMsg = String.format("[System] Downloaded: %s", 
                                    formatFileSize(finalTotalBytesRead));
                            }
                            
                            messages.add(new Message(progressMsg, false));
                            adapter.notifyItemInserted(messages.size() - 1);
                            recyclerView.scrollToPosition(messages.size() - 1);
                        });
                    }
                }
                
                bufferedOutput.flush();
            }
            
            connection.disconnect();
            
            // Verify file was created and has content
            if (targetFile.exists() && targetFile.length() > 0) {
                AppLogger.getInstance().log("Download completed successfully: " + targetFile.getAbsolutePath());
                AppLogger.getInstance().log("Final file size: " + formatFileSize(targetFile.length()));
                
                runOnUiThread(() -> {
                    messages.add(new Message("[System] ✅ Download completed successfully!", false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                    
                    messages.add(new Message("[System] File saved as: " + targetFile.getAbsolutePath(), false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                    
                    messages.add(new Message("[System] Use 'llama:pick' to select this model or 'llama:load " + 
                        targetFile.getAbsolutePath() + "' to load it directly.", false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                });
            } else {
                throw new Exception("Download failed - file not created or empty");
            }
            
        } catch (Exception e) {
            String errorMsg = "Download failed: " + e.getMessage();
            AppLogger.getInstance().log(errorMsg);
            
            // Clean up partial file
            if (targetFile.exists()) {
                boolean deleted = targetFile.delete();
                AppLogger.getInstance().log("Partial file cleanup: " + (deleted ? "success" : "failed"));
            }
            
            runOnUiThread(() -> {
                messages.add(new Message("[System Error] " + errorMsg, false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
                
                messages.add(new Message("[System] Download failed. Please check the URL and try again.", false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
            });
        }
    }
    
    /**
     * Finds available llama.cpp model files, prioritizing Downloads folder and only .gguf files
     */
    private List<File> findLlamaCppModelFiles() {
        List<File> modelFiles = new ArrayList<>();
        
        // Check if GGUF experiment is enabled
        if (!ggufExperimentEnabled) {
            AppLogger.getInstance().log("GGUF experiment disabled - no .gguf files will be shown");
            return modelFiles; // Return empty list if experiment is disabled
        }
        
        AppLogger.getInstance().log("GGUF experiment enabled - searching for .gguf files");
        
        // Common directories to search, prioritizing Downloads folder
        List<File> searchDirs = new ArrayList<>();
        
        // Primary directories: Multiple Downloads folder approaches for better compatibility
        if (Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
            // Standard Downloads directory
            File standardDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
            searchDirs.add(standardDownloads);
            
            // Alternative Downloads paths for different devices
            File externalStorage = Environment.getExternalStorageDirectory();
            if (externalStorage != null) {
                searchDirs.add(new File(externalStorage, "Download")); // Some devices use "Download"
                searchDirs.add(new File(externalStorage, "Downloads")); // Redundant but safe
            }
            
            AppLogger.getInstance().log("Primary search directories added (Downloads variants)");
        }
        
        // App-specific external directory
        File appExternalDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
        if (appExternalDir != null) {
            searchDirs.add(appExternalDir);
        }
        
        // Secondary directories for completeness
        File primaryGgufDir = new File(getFilesDir(), "llms/gguf");
        searchDirs.add(primaryGgufDir);
        
        File legacyLlamaDir = new File(getFilesDir(), "llama_models");
        searchDirs.add(legacyLlamaDir);
        
        // Additional external storage directories
        if (Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
            searchDirs.add(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOCUMENTS));
        }
        
        // App-specific models directory
        File appModelsDir = new File(getExternalFilesDir(null), "models");
        searchDirs.add(appModelsDir);
        
        // Search each directory for .gguf files only
        for (int i = 0; i < searchDirs.size(); i++) {
            File dir = searchDirs.get(i);
            if (dir != null && dir.exists() && dir.isDirectory() && dir.canRead()) {
                AppLogger.getInstance().log("Searching directory " + (i + 1) + ": " + dir.getAbsolutePath());
                
                // Special logging for Downloads directories
                boolean isDownloadsDir = dir.getAbsolutePath().toLowerCase().contains("download");
                if (isDownloadsDir) {
                    AppLogger.getInstance().log("=== LOGGING ALL FILES IN DOWNLOADS FOLDER ===");
                    File[] allFiles = dir.listFiles();
                    if (allFiles != null && allFiles.length > 0) {
                        AppLogger.getInstance().log("Total files in Downloads: " + allFiles.length);
                        for (File file : allFiles) {
                            try {
                                if (file.isFile()) {
                                    String fileInfo = "File: " + file.getName() + 
                                        " (Size: " + formatFileSize(file.length()) + 
                                        ", Extension: " + getFileExtension(file.getName()) + 
                                        ", Readable: " + file.canRead() + ")";
                                    AppLogger.getInstance().log(fileInfo);
                                } else if (file.isDirectory()) {
                                    AppLogger.getInstance().log("Directory: " + file.getName() + "/ (Readable: " + file.canRead() + ")");
                                }
                            } catch (Exception e) {
                                AppLogger.getInstance().log("Error reading: " + file.getName() + " - " + e.getMessage());
                            }
                        }
                    } else {
                        AppLogger.getInstance().log("Downloads folder is empty or cannot be read");
                    }
                    AppLogger.getInstance().log("=== END DOWNLOADS FOLDER LISTING ===");
                }
                
                // Look for .gguf files
                try {
                    File[] files = dir.listFiles((parentDir, name) ->
                        name.toLowerCase().endsWith(".gguf"));
                        
                    if (files != null) {
                        for (File file : files) {
                            if (file.isFile() && file.length() > 0 && file.canRead()) {
                                modelFiles.add(file);
                                AppLogger.getInstance().log("Found GGUF model: " + file.getAbsolutePath() + 
                                    " (" + formatFileSize(file.length()) + ")");
                            } else {
                                AppLogger.getInstance().log("GGUF file found but not accessible: " + file.getAbsolutePath());
                            }
                        }
                    }
                } catch (Exception e) {
                    AppLogger.getInstance().log("Error scanning directory for GGUF files: " + dir.getAbsolutePath() + " - " + e.getMessage());
                }
            } else {
                String reason = "does not exist";
                if (dir != null) {
                    if (!dir.exists()) reason = "does not exist";
                    else if (!dir.isDirectory()) reason = "is not a directory";
                    else if (!dir.canRead()) reason = "cannot be read (permission issue)";
                }
                AppLogger.getInstance().log("Directory not accessible: " + 
                    (dir != null ? dir.getAbsolutePath() : "null") + " (" + reason + ")");
            }
        }
        
        AppLogger.getInstance().log("Total GGUF models found: " + modelFiles.size());
        return modelFiles;
    }
    
    /**
     * Formats file size for display
     */
    private String formatFileSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        if (bytes < 1024 * 1024 * 1024) return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
        return String.format("%.1f GB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    /**
     * Gets the file extension from a filename
     */
    private String getFileExtension(String filename) {
        if (filename == null || filename.isEmpty()) {
            return "none";
        }
        int lastDotIndex = filename.lastIndexOf('.');
        if (lastDotIndex == -1 || lastDotIndex == filename.length() - 1) {
            return "none";
        }
        return filename.substring(lastDotIndex + 1).toLowerCase();
    }

    /**
     * Checks and requests storage permissions if needed
     */
    private void checkAndRequestStoragePermissions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            String readPermission = android.Manifest.permission.READ_EXTERNAL_STORAGE;
            boolean hasReadPermission = checkSelfPermission(readPermission) == PackageManager.PERMISSION_GRANTED;
            
            AppLogger.getInstance().log("=== PERMISSION STATUS ===");
            AppLogger.getInstance().log("Android version: " + Build.VERSION.SDK_INT);
            AppLogger.getInstance().log("READ_EXTERNAL_STORAGE: " + (hasReadPermission ? "GRANTED" : "DENIED"));
            
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                // Android 13+ uses different permissions
                AppLogger.getInstance().log("Android 13+ detected - scoped storage in effect");
                AppLogger.getInstance().log("Note: On Android 13+, apps have limited access to external storage");
            }
            
            messages.add(new Message("[Debug] Permission check: READ_EXTERNAL_STORAGE is " + 
                (hasReadPermission ? "GRANTED" : "DENIED"), false));
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);
            
            if (!hasReadPermission) {
                AppLogger.getInstance().log("Requesting READ_EXTERNAL_STORAGE permission...");
                messages.add(new Message("[Debug] Requesting storage permission...", false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
                
                ActivityCompat.requestPermissions(this, 
                    new String[]{android.Manifest.permission.READ_EXTERNAL_STORAGE}, 
                    102); // Different request code from notifications
            } else {
                messages.add(new Message("[Debug] Storage permission already granted. Try 'debug:downloads' again.", false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
            }
        } else {
            AppLogger.getInstance().log("Pre-Android 6.0 - no runtime permissions needed");
            messages.add(new Message("[Debug] Pre-Android 6.0 - no runtime permissions needed", false));
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);
        }
    }

    /**
     * Logs all files in the Downloads folder for debugging purposes
     */
    private void logDownloadsFolder() {
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            try {
                AppLogger.getInstance().log("=== MANUAL DOWNLOADS FOLDER SCAN ===");
                
                // Check Android version for scoped storage
                AppLogger.getInstance().log("Android SDK: " + Build.VERSION.SDK_INT);
                AppLogger.getInstance().log("Storage state: " + Environment.getExternalStorageState());
                
                // Try multiple methods to access Downloads folder
                List<File> downloadsPaths = new ArrayList<>();
                
                // Method 1: Standard Downloads directory
                if (Environment.getExternalStorageState().equals(Environment.MEDIA_MOUNTED)) {
                    File standardDownloads = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                    downloadsPaths.add(standardDownloads);
                }
                
                // Method 2: Alternative Downloads paths
                File externalStorage = Environment.getExternalStorageDirectory();
                if (externalStorage != null) {
                    downloadsPaths.add(new File(externalStorage, "Download")); // Some devices use "Download" instead of "Downloads"
                    downloadsPaths.add(new File(externalStorage, "Downloads"));
                }
                
                // Method 3: App-specific external directory
                File appExternalDir = getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS);
                if (appExternalDir != null) {
                    downloadsPaths.add(appExternalDir);
                }
                
                boolean foundFiles = false;
                
                for (int i = 0; i < downloadsPaths.size(); i++) {
                    File downloadsDir = downloadsPaths.get(i);
                    AppLogger.getInstance().log("--- Trying path " + (i + 1) + " ---");
                    AppLogger.getInstance().log("Path: " + (downloadsDir != null ? downloadsDir.getAbsolutePath() : "null"));
                    
                    if (downloadsDir == null) {
                        AppLogger.getInstance().log("Path is null, skipping");
                        continue;
                    }
                    
                    AppLogger.getInstance().log("Exists: " + downloadsDir.exists());
                    AppLogger.getInstance().log("Is directory: " + downloadsDir.isDirectory());
                    AppLogger.getInstance().log("Can read: " + downloadsDir.canRead());
                    AppLogger.getInstance().log("Can write: " + downloadsDir.canWrite());
                    
                    if (downloadsDir.exists() && downloadsDir.isDirectory() && downloadsDir.canRead()) {
                        File[] allFiles = downloadsDir.listFiles();
                        AppLogger.getInstance().log("Files array: " + (allFiles != null ? "not null, length=" + allFiles.length : "null"));
                        
                        if (allFiles != null && allFiles.length > 0) {
                            foundFiles = true;
                            AppLogger.getInstance().log("✅ SUCCESS! Found " + allFiles.length + " items in: " + downloadsDir.getAbsolutePath());
                            
                            // Sort files by name for easier reading
                            java.util.Arrays.sort(allFiles, (f1, f2) -> f1.getName().compareToIgnoreCase(f2.getName()));
                            
                            int fileCount = 0;
                            int dirCount = 0;
                            int ggufCount = 0;
                            
                            for (File file : allFiles) {
                                try {
                                    if (file.isFile()) {
                                        fileCount++;
                                        String extension = getFileExtension(file.getName());
                                        String fileInfo = "FILE: " + file.getName() + 
                                            " | Size: " + formatFileSize(file.length()) + 
                                            " | Ext: ." + extension +
                                            " | Readable: " + file.canRead();
                                        AppLogger.getInstance().log(fileInfo);
                                        
                                        if ("gguf".equals(extension)) {
                                            ggufCount++;
                                            AppLogger.getInstance().log("  ↳ ⭐ GGUF MODEL FOUND! ⭐");
                                        }
                                    } else if (file.isDirectory()) {
                                        dirCount++;
                                        AppLogger.getInstance().log("DIR:  " + file.getName() + "/ | Readable: " + file.canRead());
                                    } else {
                                        AppLogger.getInstance().log("UNKNOWN: " + file.getName() + " (neither file nor directory)");
                                    }
                                } catch (Exception e) {
                                    AppLogger.getInstance().log("Error processing: " + file.getName() + " - " + e.getMessage());
                                }
                            }
                            
                            AppLogger.getInstance().log("=== PATH " + (i + 1) + " SUMMARY ===");
                            AppLogger.getInstance().log("Files: " + fileCount + " | Directories: " + dirCount + " | GGUF Models: " + ggufCount);
                            
                        } else {
                            AppLogger.getInstance().log("❌ Directory exists but is empty or unreadable");
                        }
                    } else {
                        AppLogger.getInstance().log("❌ Directory doesn't exist, isn't a directory, or can't be read");
                    }
                    AppLogger.getInstance().log(""); // Empty line for separation
                }
                
                // Check permissions
                AppLogger.getInstance().log("=== PERMISSION CHECK ===");
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    String readPermission = android.Manifest.permission.READ_EXTERNAL_STORAGE;
                    boolean hasReadPermission = checkSelfPermission(readPermission) == PackageManager.PERMISSION_GRANTED;
                    AppLogger.getInstance().log("READ_EXTERNAL_STORAGE permission: " + (hasReadPermission ? "GRANTED" : "DENIED"));
                    
                    if (!hasReadPermission) {
                        AppLogger.getInstance().log("⚠️ Missing storage permission! This explains why files can't be read.");
                        runOnUiThread(() -> {
                            messages.add(new Message("[Debug] Missing storage permission. Go to Settings > Apps > ZentithLLM > Permissions > Storage and enable it.", false));
                            adapter.notifyItemInserted(messages.size() - 1);
                            recyclerView.scrollToPosition(messages.size() - 1);
                        });
                    }
                } else {
                    AppLogger.getInstance().log("Pre-Android 6.0, no runtime permissions needed");
                }
                
                AppLogger.getInstance().log("=== END MANUAL DOWNLOADS SCAN ===");
                
                // Show a message in the chat
                boolean finalFoundFiles = foundFiles;
                runOnUiThread(() -> {
                    String message;
                    if (!finalFoundFiles) {
                        message = "[Debug] No files found in any Downloads location. Check logs for details. You may need to grant storage permission.";
                    } else {
                        message = "[Debug] Downloads folder scan completed. Found files in at least one location. Check logs for details.";
                    }
                    messages.add(new Message(message, false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                });
                
            } catch (Exception e) {
                AppLogger.getInstance().log("Error scanning downloads folder: " + e.getMessage());
                e.printStackTrace();
                runOnUiThread(() -> {
                    messages.add(new Message("[Debug] Error scanning downloads folder: " + e.getMessage(), false));
                    adapter.notifyItemInserted(messages.size() - 1);
                    recyclerView.scrollToPosition(messages.size() - 1);
                });
            }
        });
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        
        if (requestCode == 102) { // Storage permission request
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                AppLogger.getInstance().log("Storage permission granted by user");
                messages.add(new Message("[Debug] Storage permission granted! You can now try 'debug:downloads' or 'llama:pick'.", false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
            } else {
                AppLogger.getInstance().log("Storage permission denied by user");
                messages.add(new Message("[Debug] Storage permission denied. Files in Downloads folder cannot be accessed. You can manually grant permission in Settings > Apps > ZentithLLM > Permissions.", false));
                adapter.notifyItemInserted(messages.size() - 1);
                recyclerView.scrollToPosition(messages.size() - 1);
            }
        }
    }

    // Add language change listener methods
    @Override
    public void onLanguageChanged(String newLanguageCode) {
        runOnUiThread(() -> {
            updateUITexts();
        });
    }

    private void updateUITexts() {
        // Update all UI texts with new translations
        TextView logo_desc = findViewById(R.id.logo_desc);
        TextView logo_text = findViewById(R.id.logo_text);

        String logoTranslationDesc = LanguageUtils.getTranslation(this, "chat_screen[0].chat_description");
        String logoTranslationName = LanguageUtils.getTranslation(this, "chat_screen[0].chat_title");
        String chatInputPlaceholder = LanguageUtils.getTranslation(this, "chat_screen[0].chat_input_placeholder");
        String modelNameTranslation = LanguageUtils.getTranslation(this, "chat_screen[0].chat_select_model");

        if(logoTranslationDesc != null && !logoTranslationDesc.isEmpty()){
            logo_desc.setText(logoTranslationDesc);
        }
        if(logoTranslationName != null && !logoTranslationName.isEmpty()){
            logo_text.setText(logoTranslationName);
        }
        if(chatInputPlaceholder != null && !chatInputPlaceholder.isEmpty()){
            prompt.setHint(chatInputPlaceholder);
        }
        if(modelNameTranslation != null && !modelNameTranslation.isEmpty()) {
            modelName.setText(modelNameTranslation);
        }

        // Update other UI elements that need translation
        updateDialogTexts();
        updateButtonTexts();
        updateStatusTexts();
    }

    private void updateDialogTexts() {
        // This method can be called to update any open dialogs
        // For now, we'll just log that language changed
        AppLogger.getInstance().log("Language changed - dialogs will use new language on next display");
    }

    private void updateButtonTexts() {
        // Update any button texts that are set programmatically
        // Add translations for buttons if needed
    }

    private void updateStatusTexts() {
        // Update status texts, progress messages, etc.
        if (confirmText != null) {
            String confirmTextTranslation = LanguageUtils.getTranslation(this, "chat_screen[0].model_downloaded_message");
            if (confirmTextTranslation != null && !confirmTextTranslation.isEmpty()) {
                // This will be used when a model is downloaded
                // confirmText.setText(confirmTextTranslation);
            }
        }
    }

    /**
     * Updates chat title with first message (truncated to 17 characters) with typing animation
     */
    private void updateChatTitle(String firstMessage) {
        if (chatTitle != null && firstMessage != null && !firstMessage.trim().isEmpty()) {
            // Cancel any existing typing animation
            if (typingRunnable != null) {
                typingHandler.removeCallbacks(typingRunnable);
            }
            
            // Prepare the title text
            String title = firstMessage.trim();
            if (title.length() > 17) {
                title = title.substring(0, 17) + "...";
            }
            
            fullChatTitle = title;
            typingIndex = 0;
            
            // Show the chat title container
            chatTitle.setVisibility(View.VISIBLE);
            chatTitle.setText(""); // Start with empty text
            
            // Start typing animation
            startTypingAnimation();
        }
    }
    
    /**
     * Starts the typing animation for chat title
     */
    private void startTypingAnimation() {
        typingRunnable = new Runnable() {
            @Override
            public void run() {
                if (typingIndex <= fullChatTitle.length() && chatTitle != null) {
                    // Update text with current characters
                    String currentText = fullChatTitle.substring(0, typingIndex);
                    
                    // Add blinking cursor during typing
                    if (typingIndex < fullChatTitle.length()) {
                        showCursor = !showCursor;
                        currentText += (showCursor ? "|" : "");
                    }
                    
                    chatTitle.setText(currentText);
                    
                    if (typingIndex < fullChatTitle.length()) {
                        // Still typing - continue animation
                        if (showCursor) {
                            // Just blinked cursor, advance to next character
                            typingIndex++;
                            showCursor = false;
                            // Vary typing speed slightly for more natural feel
                            int delay = 100 + (int)(Math.random() * 50); // 100-150ms per character
                            typingHandler.postDelayed(this, delay);
                        } else {
                            // Show cursor for a bit
                            int blinkDelay = 150;
                            typingHandler.postDelayed(this, blinkDelay);
                        }
                    } else {
                        // Typing finished, show final text without cursor
                        chatTitle.setText(fullChatTitle);
                    }
                }
            }
        };
        
        // Start with a small initial delay
        typingHandler.postDelayed(typingRunnable, 300);
    }
    
    /**
     * Stops the typing animation and shows full title
     */
    private void stopTypingAnimation() {
        if (typingRunnable != null) {
            typingHandler.removeCallbacks(typingRunnable);
            typingRunnable = null;
        }
        
        if (chatTitle != null && !fullChatTitle.isEmpty()) {
            chatTitle.setText(fullChatTitle);
        }
    }
    
    /**
     * Creates a new chat session with unique ID
     */
    private void createNewChat() {
        // Save current chat if it exists and has messages
        if (currentChatId != null && !messages.isEmpty() && chatModified) {
            saveChatToFile();
        }
        
        // Generate new chat ID
        currentChatId = "chat_" + System.currentTimeMillis();
        chatModified = false;
        
        AppLogger.getInstance().log("Created new chat: " + currentChatId);
    }
    
    /**
     * Saves current chat to a JSON file
     */
    private void saveChatToFile() {
        if (currentChatId == null || messages.isEmpty()) {
            return;
        }
        
        try {
            // Create chat storage directory
            File chatDir = new File(getFilesDir(), CHAT_STORAGE_DIR);
            if (!chatDir.exists()) {
                chatDir.mkdirs();
            }
            
            // Create JSON object for chat
            JSONObject chatData = new JSONObject();
            chatData.put("chatId", currentChatId);
            chatData.put("timestamp", System.currentTimeMillis());
            chatData.put("title", fullChatTitle.isEmpty() ? "New Chat" : fullChatTitle);
            
            // Convert messages to JSON array
            JSONArray messagesArray = new JSONArray();
            for (Message message : messages) {
                JSONObject messageObj = new JSONObject();
                messageObj.put("text", message.getText());
                messageObj.put("isUser", message.isUser());
                messageObj.put("timestamp", System.currentTimeMillis()); // You might want to add timestamp to Message class
                if (message.getImageUri() != null) {
                    messageObj.put("imageUri", message.getImageUri());
                }
                
                // Add AI response metadata if available
                if (!message.isUser()) {
                    messageObj.put("responseTime", message.getResponseTime());
                    messageObj.put("firstTokenTime", message.getFirstTokenTime());
                    messageObj.put("prefillSpeed", message.getPrefillSpeed());
                    messageObj.put("decodeSpeed", message.getDecodeSpeed());
                    messageObj.put("latency", message.getLatency());
                }
                
                messagesArray.put(messageObj);
            }
            chatData.put("messages", messagesArray);
            
            // Save to file
            File chatFile = new File(chatDir, currentChatId + ".json");
            FileWriter writer = new FileWriter(chatFile);
            writer.write(chatData.toString(2)); // Pretty print with 2-space indent
            writer.close();
            
            chatModified = false;
            AppLogger.getInstance().log("Chat saved: " + chatFile.getAbsolutePath());
            
            // Refresh chat history in drawer
            loadChatHistory();
            
        } catch (JSONException | IOException e) {
            AppLogger.getInstance().log("Error saving chat: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Loads a chat from file by chat ID
     */
    private void loadChatFromFile(String chatId) {
        try {
            File chatDir = new File(getFilesDir(), CHAT_STORAGE_DIR);
            File chatFile = new File(chatDir, chatId + ".json");
            
            if (!chatFile.exists()) {
                AppLogger.getInstance().log("Chat file not found: " + chatId);
                return;
            }
            
            // Read file content
            StringBuilder content = new StringBuilder();
            BufferedReader reader = new BufferedReader(new FileReader(chatFile));
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line);
            }
            reader.close();
            
            // Parse JSON
            JSONObject chatData = new JSONObject(content.toString());
            String title = chatData.optString("title", "");
            JSONArray messagesArray = chatData.getJSONArray("messages");
            
            // Clear current messages
            messages.clear();
            
            // Load messages
            for (int i = 0; i < messagesArray.length(); i++) {
                JSONObject messageObj = messagesArray.getJSONObject(i);
                String text = messageObj.getString("text");
                boolean isUser = messageObj.getBoolean("isUser");
                
                Message message = new Message(text, isUser);
                String img = messageObj.optString("imageUri", null);
                if (img != null && !img.isEmpty()) {
                    message.setImageUri(img);
                }
                
                // Load AI response metadata if available
                if (!isUser) {
                    message.setResponseTime(messageObj.optLong("responseTime", 0));
                    message.setFirstTokenTime(messageObj.optDouble("firstTokenTime", 0));
                    message.setPrefillSpeed(messageObj.optDouble("prefillSpeed", 0));
                    message.setDecodeSpeed(messageObj.optDouble("decodeSpeed", 0));
                    message.setLatency(messageObj.optDouble("latency", 0));
                    message.setDone(true); // Loaded messages are complete
                }
                
                messages.add(message);
            }
            
            // Update UI
            runOnUiThread(() -> {
                adapter.notifyDataSetChanged();
                if (!messages.isEmpty()) {
                    scrollToBottomImmediate();
                }
                
                // Set chat title if available
                if (!title.isEmpty()) {
                    fullChatTitle = title;
                    if (chatTitle != null) {
                        chatTitle.setText(title);
                        chatTitle.setVisibility(View.VISIBLE);
                    }
                }
            });
            
            currentChatId = chatId;
            chatModified = false;
            
            AppLogger.getInstance().log("Chat loaded: " + chatId + " with " + messages.size() + " messages");
            
        } catch (JSONException | IOException e) {
            AppLogger.getInstance().log("Error loading chat: " + e.getMessage());
            e.printStackTrace();
        }
    }
    
    /**
     * Gets list of all saved chats
     */
    private List<String> getSavedChats() {
        List<String> chatIds = new ArrayList<>();
        
        File chatDir = new File(getFilesDir(), CHAT_STORAGE_DIR);
        if (chatDir.exists() && chatDir.isDirectory()) {
            File[] chatFiles = chatDir.listFiles((dir, name) -> name.endsWith(".json"));
            if (chatFiles != null) {
                for (File file : chatFiles) {
                    String chatId = file.getName().replace(".json", "");
                    chatIds.add(chatId);
                }
            }
        }
        
        // Sort by creation time (newest first)
        chatIds.sort((a, b) -> {
            long timeA = Long.parseLong(a.substring(5)); // Remove "chat_" prefix
            long timeB = Long.parseLong(b.substring(5));
            return Long.compare(timeB, timeA);
        });
        
        return chatIds;
    }
    
    /**
     * Deletes a saved chat file
     */
    private void deleteChatFile(String chatId) {
        try {
            File chatDir = new File(getFilesDir(), CHAT_STORAGE_DIR);
            File chatFile = new File(chatDir, chatId + ".json");
            
            if (chatFile.exists()) {
                boolean deleted = chatFile.delete();
                if (deleted) {
                    AppLogger.getInstance().log("Chat deleted: " + chatId);
                } else {
                    AppLogger.getInstance().log("Failed to delete chat: " + chatId);
                }
            }
        } catch (Exception e) {
            AppLogger.getInstance().log("Error deleting chat: " + e.getMessage());
        }
    }
    
    /**
     * Sets up the chat history drawer
     */
    private void setupChatHistoryDrawer() {
        drawerLayout = findViewById(R.id.drawer_layout);
        chatsRecyclerView = findViewById(R.id.chats_recycler_view);
        
        // Setup RecyclerView
        chatsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatHistoryAdapter = new ChatHistoryAdapter(this, chatItems);
        chatsRecyclerView.setAdapter(chatHistoryAdapter);
        
        // Set up adapter listeners
        chatHistoryAdapter.setOnChatClickListener(chatItem -> {
            // Load selected chat
            loadChatFromFile(chatItem.getChatId());
            drawerLayout.closeDrawers();
        });
        
        chatHistoryAdapter.setOnChatDeleteListener(chatItem -> {
            // Show delete confirmation
            new MaterialAlertDialogBuilder(this)
                .setTitle("Delete Chat")
                .setMessage("Are you sure you want to delete this chat?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    deleteChatFile(chatItem.getChatId());
                    // Remove from current chat if it's the active one
                    if (chatItem.getChatId().equals(currentChatId)) {
                        clearChat(null);
                    }
                    // Refresh chat list
                    loadChatHistory();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });
        
        // Setup chats menu button click listener
        CardView chatsMenu = findViewById(R.id.chats_menu);
        chatsMenu.setOnClickListener(v -> {
            loadChatHistory();
            drawerLayout.openDrawer(findViewById(R.id.nav_drawer));
        });
        
        // Setup drawer action buttons
        findViewById(R.id.new_chat_drawer_btn).setOnClickListener(v -> {
            drawerLayout.closeDrawers();
            // Trigger new chat like the existing button
            findViewById(R.id.newChat).performClick();
        });
        
        findViewById(R.id.clear_all_chats_btn).setOnClickListener(v -> {
            new MaterialAlertDialogBuilder(this)
                .setTitle("Clear All Chats")
                .setMessage("Are you sure you want to delete all saved chats? This action cannot be undone.")
                .setPositiveButton("Delete All", (dialog, which) -> {
                    clearAllChats();
                    drawerLayout.closeDrawers();
                })
                .setNegativeButton("Cancel", null)
                .show();
        });
        
        // Load initial chat history
        loadChatHistory();
    }
    
    /**
     * Loads chat history and updates the drawer
     */
    private void loadChatHistory() {
        chatItems.clear();
        
        try {
            List<String> savedChats = getSavedChats();
            
            for (String chatId : savedChats) {
                File chatDir = new File(getFilesDir(), CHAT_STORAGE_DIR);
                File chatFile = new File(chatDir, chatId + ".json");
                
                if (chatFile.exists()) {
                    // Read basic chat info
                    StringBuilder content = new StringBuilder();
                    BufferedReader reader = new BufferedReader(new FileReader(chatFile));
                    String line;
                    while ((line = reader.readLine()) != null) {
                        content.append(line);
                    }
                    reader.close();
                    
                    JSONObject chatData = new JSONObject(content.toString());
                    String title = chatData.optString("title", "New Chat");
                    long timestamp = chatData.optLong("timestamp", 0);
                    JSONArray messagesArray = chatData.optJSONArray("messages");
                    
                    String preview = "";
                    int messageCount = 0;
                    
                    if (messagesArray != null && messagesArray.length() > 0) {
                        messageCount = messagesArray.length();
                        // Get first user message as preview
                        for (int i = 0; i < messagesArray.length(); i++) {
                            JSONObject msgObj = messagesArray.getJSONObject(i);
                            if (msgObj.optBoolean("isUser", false)) {
                                preview = msgObj.optString("text", "");
                                break;
                            }
                        }
                    }
                    
                    ChatItem chatItem = new ChatItem(chatId, title, preview, timestamp, messageCount);
                    chatItems.add(chatItem);
                }
            }
            
            // Update adapter
            runOnUiThread(() -> chatHistoryAdapter.updateChatItems(chatItems));
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error loading chat history: " + e.getMessage());
        }
    }
    
    /**
     * Clears all saved chats
     */
    private void clearAllChats() {
        try {
            File chatDir = new File(getFilesDir(), CHAT_STORAGE_DIR);
            if (chatDir.exists() && chatDir.isDirectory()) {
                File[] chatFiles = chatDir.listFiles((dir, name) -> name.endsWith(".json"));
                if (chatFiles != null) {
                    for (File file : chatFiles) {
                        file.delete();
                    }
                }
            }
            
            // Clear current chat if any
            if (currentChatId != null) {
                clearChat(null);
            }
            
            // Refresh chat history
            loadChatHistory();
            
            AppLogger.getInstance().log("All chats cleared");
            
        } catch (Exception e) {
            AppLogger.getInstance().log("Error clearing all chats: " + e.getMessage());
        }
    }
    
    /**
     * Shows debug logs in a dialog for troubleshooting
     */
    private void showDebugLogs() {
        try {
            String logs = AppLogger.getInstance().getAllLogs();
            
            if (logs == null || logs.trim().isEmpty()) {
                logs = "No logs available";
            }
            
            // Create a scrollable text view for the logs
            TextView logTextView = new TextView(this);
            logTextView.setText(logs);
            logTextView.setTextSize(10);
            logTextView.setTypeface(android.graphics.Typeface.MONOSPACE);
            logTextView.setPadding(16, 16, 16, 16);
            logTextView.setHorizontallyScrolling(true);
            logTextView.setMovementMethod(new android.text.method.ScrollingMovementMethod());
            
            // Create scroll view
            android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
            scrollView.addView(logTextView);
            scrollView.setLayoutParams(new android.view.ViewGroup.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT, 
                android.view.ViewGroup.LayoutParams.MATCH_PARENT));
            
            // Show in dialog
            String finalLogs = logs;
            new com.google.android.material.dialog.MaterialAlertDialogBuilder(this)
                .setTitle("Debug Logs (Long-press model status)")
                .setView(scrollView)
                .setPositiveButton("Copy to Clipboard", (dialog, which) -> {
                    android.content.ClipboardManager clipboard = (android.content.ClipboardManager) getSystemService(android.content.Context.CLIPBOARD_SERVICE);
                    android.content.ClipData clip = android.content.ClipData.newPlainText("Debug Logs", finalLogs);
                    clipboard.setPrimaryClip(clip);
                    Toast.makeText(this, "Logs copied to clipboard", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Clear Logs", (dialog, which) -> {
                    AppLogger.getInstance().clearLogs();
                    Toast.makeText(this, "Logs cleared", Toast.LENGTH_SHORT).show();
                })
                .setNeutralButton("Close", null)
                .show();
                
        } catch (Exception e) {
            Toast.makeText(this, "Error showing logs: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
    
    /**
     * Show available themes via chat command
     */
    private void showAvailableThemes() {
        ThemeManager themeManager = ThemeManager.getInstance(this);
        StringBuilder themeList = new StringBuilder();
        themeList.append("🎨 Available Themes:\n\n");
        
        themeList.append("🆓 Free Themes:\n");
        themeList.append("• light - Clean and bright interface\n");
        themeList.append("• dark - Easy on the eyes\n");
        themeList.append("• ocean_blue - Calming blue depths\n\n");
        
        themeList.append("💎 Premium Themes:\n");
        themeList.append("• galaxy - Cosmic purple with particle effects\n");
        themeList.append("• matrix - Digital rain in green code\n");
        themeList.append("• moonlight - Serene night sky ambiance\n");
        themeList.append("• cyberpunk - Neon-lit future aesthetic\n");
        themeList.append("• aurora - Northern lights inspiration\n");
        themeList.append("• glassmorphism - Translucent modern design\n\n");
        
        themeList.append("👑 Elite Themes:\n");
        themeList.append("• dreamscape - Ethereal purple dreamworld\n");
        themeList.append("• zen_universe - Peaceful cosmic meditation\n");
        themeList.append("• fire_ice - Contrasting elemental forces\n");
        themeList.append("• holographic - Shifting hologram effects\n\n");
        
        themeList.append("💡 Commands:\n");
        themeList.append("• theme:set <name> - Apply theme\n");
        themeList.append("• theme:current - Show current theme\n");
        themeList.append("• theme:selector - Open theme selector\n");
        themeList.append("• theme:demo - Demonstrate all themes\n");
        themeList.append("• theme:current - Show current theme\n");
        themeList.append("• theme:selector - Open visual theme selector");

        messages.add(new Message(themeList.toString(), false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
    }
    
    /**
     * Apply theme by name via chat command
     */
    private void applyThemeByName(String themeName) {
        // Theme temporarily disabled
        messages.add(new Message("[System] Theme functionality is temporarily disabled.", false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        return;
        
        /*
        ThemeManager themeManager = ThemeManager.getInstance(this);
        
        // Convert common names to theme keys
        String themeKey = themeName.toLowerCase().replace(" ", "_");
        
        if (themeManager.getTheme(themeKey) != null) {
            Theme theme = themeManager.getTheme(themeKey);
            
            if (themeManager.hasAccessToTheme(theme)) {
                themeManager.applyThemeWithAnimation(this, themeKey);
                messages.add(new Message("[System] Applied " + theme.getName() + " theme with animation! ✨", false));
                
                // Refresh adapter to apply theme to message items
                if (adapter != null) {
                    adapter.refreshThemes();
                }
            } else {
                messages.add(new Message("[System] " + theme.getName() + " theme requires premium access. Use 'theme:selector' to upgrade.", false));
            }
        } else {
            messages.add(new Message("[System] Theme '" + themeName + "' not found. Use 'theme:list' to see available themes.", false));
        }
        
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        */
    }
    
    /**
     * Show current theme via chat command
     */
    private void showCurrentTheme() {
        // Theme temporarily disabled
        messages.add(new Message("[System] Theme functionality is temporarily disabled.", false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        return;
        
        /*
        ThemeManager themeManager = ThemeManager.getInstance(this);
        Theme currentTheme = themeManager.getCurrentTheme();
        
        if (currentTheme != null) {
            String message = "🎨 Current Theme: " + currentTheme.getName() + 
                           " (" + currentTheme.getTierDisplayName() + ")";
            messages.add(new Message("[System] " + message, false));
        } else {
            messages.add(new Message("[System] No theme currently applied.", false));
        }
        
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        */
    }
    
    /**
     * Open theme selector via chat command
     */
    private void openThemeSelector() {
        // Theme temporarily disabled
        messages.add(new Message("[System] Theme functionality is temporarily disabled.", false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        return;
        
        /*
        Intent intent = new Intent(this, in.nishantapps.zentithllmai.theme.ThemeSelectorActivity.class);
        startActivity(intent);
        
        messages.add(new Message("[System] Opening theme selector... ✨", false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        */
    }
    
    /**
     * Start theme demonstration cycling through different themes
     */
    private void startThemeDemo() {
        // Theme temporarily disabled
        messages.add(new Message("[System] Theme functionality is temporarily disabled.", false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        return;
        
        /*
        ThemeManager themeManager = ThemeManager.getInstance(this);
        
        // Get all available themes
        String[] themeKeys = {"dark", "light", "galaxy", "matrix", "cyberpunk", "ocean", "forest", "sunset"};
        
        messages.add(new Message("[System] 🎨 Starting theme demo! Cycling through themes...", false));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);
        
        // Create a handler to cycle through themes with delays
        android.os.Handler handler = new android.os.Handler();
        
        for (int i = 0; i < themeKeys.length; i++) {
            final String themeKey = themeKeys[i];
            final int index = i;
            
            handler.postDelayed(() -> {
                if (themeManager.getTheme(themeKey) != null) {
                    themeManager.applyThemeWithAnimation(this, themeKey);
                    
                    String themeName = themeManager.getTheme(themeKey).getName();
                    messages.add(new Message("[System] 🔄 Applied " + themeName + " theme (" + (index + 1) + "/" + themeKeys.length + ")", false));
                    
                    if (adapter != null) {
                        adapter.refreshThemes();
                        adapter.notifyItemInserted(messages.size() - 1);
                        recyclerView.scrollToPosition(messages.size() - 1);
                    }
                }
            }, i * 3000); // 3 seconds between each theme change
        }
        
        // Final message after all themes have been shown
        handler.postDelayed(() -> {
            messages.add(new Message("[System] ✨ Theme demo complete! Use 'theme:set <name>' to select your favorite theme.", false));
            adapter.notifyItemInserted(messages.size() - 1);
            recyclerView.scrollToPosition(messages.size() - 1);
        }, themeKeys.length * 3000 + 1000);
        */
    }
    
    // ==================== Audio Recording Methods ====================
    
    private void startAudioRecording() {
        if (checkAudioPermission()) {
            if (!isRecording) {
                try {
                    // Create audio file
                    File audioDir = new File(getCacheDir(), "audio");
                    if (!audioDir.exists()) {
                        audioDir.mkdirs();
                    }
                    audioFilePath = new File(audioDir, "recording_" + System.currentTimeMillis() + ".3gp").getAbsolutePath();

                    // Initialize MediaRecorder
                    mediaRecorder = new MediaRecorder();
                    mediaRecorder.setAudioSource(MediaRecorder.AudioSource.MIC);
                    mediaRecorder.setOutputFormat(MediaRecorder.OutputFormat.THREE_GPP);
                    mediaRecorder.setAudioEncoder(MediaRecorder.AudioEncoder.AMR_NB);
                    mediaRecorder.setOutputFile(audioFilePath);

                    mediaRecorder.prepare();
                    mediaRecorder.start();

                    isRecording = true;
                    recordingStartTime = System.currentTimeMillis();

                    // Show recording UI with animation
                    if (audioRecordingContainer != null) {
                        audioRecordingContainer.setVisibility(View.VISIBLE);
                        audioRecordingContainer.setAlpha(0f);
                        audioRecordingContainer.animate()
                                .alpha(1f)
                                .setDuration(200)
                                .start();
                    }

                    // Start wave animation
                    if (audioWaveView != null) {
                        audioWaveView.startRecording();
                    }

                    // Start timer update
                    updateRecordingTime();

                    Toast.makeText(this, "Recording started", Toast.LENGTH_SHORT).show();

                } catch (IOException e) {
                    e.printStackTrace();
                    Toast.makeText(this, "Failed to start recording", Toast.LENGTH_SHORT).show();
                }
            }
        } else {
            requestAudioPermission();
        }
    }

    private void stopAudioRecording() {
        if (isRecording && mediaRecorder != null) {
            try {
                mediaRecorder.stop();
                mediaRecorder.release();
                mediaRecorder = null;
                isRecording = false;

                // Stop wave animation
                if (audioWaveView != null) {
                    audioWaveView.stopRecording();
                }

                // Stop timer
                recordingHandler.removeCallbacksAndMessages(null);

                // Hide recording UI with animation
                if (audioRecordingContainer != null) {
                    audioRecordingContainer.animate()
                            .alpha(0f)
                            .setDuration(200)
                            .withEndAction(() -> {
                                audioRecordingContainer.setVisibility(View.GONE);
                                if (recordingTimeText != null) {
                                    recordingTimeText.setText("0:00");
                                }
                            })
                            .start();
                }

                // Show the audio attachment preview
                displayAudioAttachment();

                Toast.makeText(this, "Recording saved", Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to stop recording", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void updateRecordingTime() {
        recordingHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isRecording) {
                    long elapsedTime = System.currentTimeMillis() - recordingStartTime;
                    
                    // Check if maximum recording duration reached
                    if (elapsedTime >= MAX_RECORDING_DURATION_MS) {
                        stopAudioRecording();
                        Toast.makeText(NewUIActivity.this, "Maximum recording duration reached (30 seconds)", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    
                    int seconds = (int) (elapsedTime / 1000);
                    int minutes = seconds / 60;
                    seconds = seconds % 60;

                    if (recordingTimeText != null) {
                        recordingTimeText.setText(String.format(Locale.getDefault(), "%d:%02d", minutes, seconds));
                    }

                    // Update waveform based on actual audio input amplitude
                    if (mediaRecorder != null && audioWaveView != null) {
                        try {
                            // Get the maximum amplitude from the MediaRecorder
                            int maxAmplitude = mediaRecorder.getMaxAmplitude();
                            
                            // Normalize to 0.0 - 1.0 range using logarithmic scale
                            float normalizedAmplitude = 0f;
                            if (maxAmplitude > 0) {
                                normalizedAmplitude = (float) (Math.log10(maxAmplitude) / Math.log10(32767));
                            }
                            
                            // Update the waveform view
                            audioWaveView.setAmplitude(normalizedAmplitude);
                        } catch (IllegalStateException e) {
                            e.printStackTrace();
                        }
                    }

                    recordingHandler.postDelayed(this, 100);
                }
            }
        }, 100);
    }

    private void displayAudioAttachment() {
        if (audioPreviewCard != null) {
            audioPreviewCard.setVisibility(View.VISIBLE);
            audioPreviewCard.setAlpha(0f);
            audioPreviewCard.animate()
                    .alpha(1f)
                    .setDuration(200)
                    .start();
        }
        
        // Reset playback state
        if (audioPlaybackTimeText != null) {
            audioPlaybackTimeText.setText("0:00");
        }
        if (playPauseAudioIcon != null) {
            playPauseAudioIcon.setImageResource(android.R.drawable.ic_media_play);
        }
    }

    private void toggleAudioPlayback() {
        if (isPlaying) {
            pauseAudioPlayback();
        } else {
            startAudioPlayback();
        }
    }

    private void startAudioPlayback() {
        try {
            if (mediaPlayer == null) {
                mediaPlayer = new MediaPlayer();
                mediaPlayer.setDataSource(audioFilePath);
                mediaPlayer.prepare();
                mediaPlayer.setOnCompletionListener(mp -> {
                    isPlaying = false;
                    if (playPauseAudioIcon != null) {
                        playPauseAudioIcon.setImageResource(android.R.drawable.ic_media_play);
                    }
                    playbackHandler.removeCallbacksAndMessages(null);
                    if (audioPlaybackTimeText != null) {
                        audioPlaybackTimeText.setText("0:00");
                    }
                });
            }

            mediaPlayer.start();
            isPlaying = true;
            if (playPauseAudioIcon != null) {
                playPauseAudioIcon.setImageResource(android.R.drawable.ic_media_pause);
            }
            
            updatePlaybackTime();

        } catch (IOException e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to play audio", Toast.LENGTH_SHORT).show();
        }
    }

    private void pauseAudioPlayback() {
        if (mediaPlayer != null && isPlaying) {
            mediaPlayer.pause();
            isPlaying = false;
            if (playPauseAudioIcon != null) {
                playPauseAudioIcon.setImageResource(android.R.drawable.ic_media_play);
            }
            playbackHandler.removeCallbacksAndMessages(null);
        }
    }

    private void updatePlaybackTime() {
        playbackHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (isPlaying && mediaPlayer != null) {
                    int currentPosition = mediaPlayer.getCurrentPosition();
                    int seconds = (currentPosition / 1000) % 60;
                    int minutes = (currentPosition / 1000) / 60;

                    if (audioPlaybackTimeText != null) {
                        audioPlaybackTimeText.setText(String.format(Locale.getDefault(), "%d:%02d", minutes, seconds));
                    }

                    playbackHandler.postDelayed(this, 100);
                }
            }
        }, 100);
    }

    private void removeAudioAttachment() {
        // Stop and release media player
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        isPlaying = false;

        // Delete the audio file
        if (audioFilePath != null) {
            File audioFile = new File(audioFilePath);
            if (audioFile.exists()) {
                audioFile.delete();
            }
            audioFilePath = null;
        }

        // Hide audio preview with animation
        if (audioPreviewCard != null) {
            audioPreviewCard.animate()
                    .alpha(0f)
                    .setDuration(200)
                    .withEndAction(() -> {
                        audioPreviewCard.setVisibility(View.GONE);
                    })
                    .start();
        }
    }

    private boolean checkAudioPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAudioPermission() {
        ActivityCompat.requestPermissions(this,
                new String[]{Manifest.permission.RECORD_AUDIO},
                102); // Request code for audio permission
    }

    @Override
    public boolean onCreateOptionsMenu(android.view.Menu menu) {
        menu.add(0, 1, 0, "Export Chat History")
                .setIcon(android.R.drawable.ic_menu_save)
                .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(0, 2, 0, "New Chat")
                .setIcon(android.R.drawable.ic_menu_add)
                .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_NEVER);
        menu.add(0, 3, 0, "Clear Chat")
                .setIcon(android.R.drawable.ic_menu_delete)
                .setShowAsAction(android.view.MenuItem.SHOW_AS_ACTION_NEVER);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        switch (item.getItemId()) {
            case 1: // Export Chat History
                exportChatHistory();
                return true;
            case 2: // New Chat
                startNewChat();
                return true;
            case 3: // Clear Chat
                showClearChatDialog();
                return true;
            default:
                return super.onOptionsItemSelected(item);
        }
    }

    /**
     * Starts a new chat session
     */
    private void startNewChat() {
        if (!messages.isEmpty() && chatModified) {
            // Ask user to save current chat before starting new one
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Start New Chat")
                    .setMessage("Do you want to save the current chat before starting a new one?")
                    .setPositiveButton("Save & New", (dialog, which) -> {
                        saveChatToFile();
                        clearAndStartNewChat();
                    })
                    .setNegativeButton("Discard & New", (dialog, which) -> {
                        clearAndStartNewChat();
                    })
                    .setNeutralButton("Cancel", null)
                    .show();
        } else {
            clearAndStartNewChat();
        }
    }

    /**
     * Clears current chat and starts fresh
     */
    private void clearAndStartNewChat() {
        messages.clear();
        adapter.notifyDataSetChanged();
        fullChatTitle = "";
        if (chatTitle != null) {
            chatTitle.setText("");
            chatTitle.setVisibility(View.GONE);
        }
        createNewChat();
        chatModified = false;
        Toast.makeText(this, "New chat started", Toast.LENGTH_SHORT).show();
    }

    /**
     * Shows dialog to confirm clearing chat
     */
    private void showClearChatDialog() {
        if (messages.isEmpty()) {
            Toast.makeText(this, "No messages to clear", Toast.LENGTH_SHORT).show();
            return;
        }

        new MaterialAlertDialogBuilder(this)
                .setTitle("Clear Chat")
                .setMessage("Are you sure you want to clear all messages? This action cannot be undone.")
                .setPositiveButton("Clear", (dialog, which) -> {
                    messages.clear();
                    adapter.notifyDataSetChanged();
                    fullChatTitle = "";
                    if (chatTitle != null) {
                        chatTitle.setText("");
                        chatTitle.setVisibility(View.GONE);
                    }
                    chatModified = false;
                    Toast.makeText(this, "Chat cleared", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    /**
     * Exports chat history in "User:" and "AI:" format to a text file
     */
    private void exportChatHistory() {
        if (messages.isEmpty()) {
            Toast.makeText(this, "No messages to export", Toast.LENGTH_SHORT).show();
            return;
        }

        try {
            // Create exports directory
            File exportsDir = new File(getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS), "chat_exports");
            if (!exportsDir.exists()) {
                exportsDir.mkdirs();
            }

            // Generate filename with timestamp
            String timestamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
            String chatTitleForFile = fullChatTitle.isEmpty() ? "chat" : fullChatTitle.replaceAll("[^a-zA-Z0-9]", "_");
            String fileName = chatTitleForFile + "_" + timestamp + ".txt";
            File exportFile = new File(exportsDir, fileName);

            // Build the export content
            StringBuilder exportContent = new StringBuilder();

            // Add header
            exportContent.append("Chat History Export\n");
            exportContent.append("===================\n");
            if (!fullChatTitle.isEmpty()) {
                exportContent.append("Title: ").append(fullChatTitle).append("\n");
            }
            exportContent.append("Exported: ").append(new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date())).append("\n");
            exportContent.append("===================\n\n");

            // Add messages in "User:" and "AI:" format
            for (Message message : messages) {
                if (message.getText().isEmpty()) {
                    continue; // Skip empty messages
                }

                if (message.isUser()) {
                    exportContent.append("User: ");
                } else {
                    exportContent.append("AI: ");
                }

                exportContent.append(message.getText());

                // Add image indicator if present
                if (message.getImageUri() != null && !message.getImageUri().isEmpty()) {
                    exportContent.append(" [Image attached]");
                }

                exportContent.append("\n\n");
            }

            // Write to file
            FileWriter writer = new FileWriter(exportFile);
            writer.write(exportContent.toString());
            writer.close();

            // Show success message with file path
            String successMessage = "Chat exported to:\n" + exportFile.getAbsolutePath();
            new MaterialAlertDialogBuilder(this)
                    .setTitle("Export Successful")
                    .setMessage(successMessage)
                    .setPositiveButton("OK", null)
                    .setNeutralButton("Share", (dialog, which) -> {
                        shareExportedFile(exportFile);
                    })
                    .show();

            AppLogger.getInstance().log("Chat history exported to: " + exportFile.getAbsolutePath());

        } catch (IOException e) {
            Toast.makeText(this, "Failed to export chat: " + e.getMessage(), Toast.LENGTH_LONG).show();
            AppLogger.getInstance().log("Error exporting chat: " + e.getMessage());
            e.printStackTrace();
        }
    }

    /**
     * Shares the exported chat file using Android's share intent
     */
    private void shareExportedFile(File file) {
        try {
            Uri fileUri = androidx.core.content.FileProvider.getUriForFile(
                    this,
                    getApplicationContext().getPackageName() + ".provider",
                    file
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_STREAM, fileUri);
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, "Chat History Export");
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            startActivity(Intent.createChooser(shareIntent, "Share chat history"));
        } catch (Exception e) {
            Toast.makeText(this, "Failed to share file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            AppLogger.getInstance().log("Error sharing exported file: " + e.getMessage());
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Release audio resources
        if (mediaRecorder != null) {
            mediaRecorder.release();
            mediaRecorder = null;
        }
        
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        
        recordingHandler.removeCallbacksAndMessages(null);
        playbackHandler.removeCallbacksAndMessages(null);
    }
}


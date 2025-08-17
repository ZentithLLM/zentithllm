package in.nishantapps.zentithllmai.activities;

import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.text.Editable;
import android.text.method.ScrollingMovementMethod;
import android.text.TextWatcher;
import android.util.Log;
import android.util.TypedValue;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.os.Handler;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.constraintlayout.widget.ConstraintLayout;
import androidx.constraintlayout.widget.ConstraintSet;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.DynamicColors;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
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
import com.google.android.material.button.MaterialButton;

import java.util.concurrent.atomic.AtomicBoolean;

import android.content.SharedPreferences;
import android.content.Context;

import android.speech.tts.TextToSpeech;


import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.MessageAdapter;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.extras.AppStartupInitializer;
import in.nishantapps.zentithllmai.extras.TTSBottomSheet;
import in.nishantapps.zentithllmai.models.Message;
import in.nishantapps.zentithllmai.activities.ModelSelectionBottomSheet;
import in.nishantapps.zentithllmai.models.Model;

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
    private TextView modelName, logo_name, logo_desc;
    private LinearLayout hintsLayout;

    ImageView bgImg;

    private float originalCardRadius;
    private int originalCardMarginLeft;
    private int originalCardMarginTop;
    private int originalCardMarginRight;
    private int originalCardMarginBottom;

    private boolean isModelReady = false;

    private AtomicBoolean isGenerating = new AtomicBoolean(false);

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

        AppLogger.getInstance().log("Loaded NewUI Chat Activity");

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



        hintsLayout = findViewById(R.id.hintBoxesSection);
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
        runOnUiThread(() -> modelName.setText("Select a model"));
        if(getIntent().getStringExtra("action") !=null){
            if(getIntent().getStringExtra("action") == "downloaded_model_popup"){
                showModelSelectionBottomSheet();
            }
        }
        if (getIntent() != null && getIntent().getStringExtra("modelName") != null && getIntent().getStringExtra("modelFileName")!=null) {
            AppLogger.getInstance().log("Received model name from intent: " + getIntent().getStringExtra("modelName"));
            String modelNames = getIntent().getStringExtra("modelName");
            if (modelNames == null || modelNames.isEmpty()) {
                Toast.makeText(this, "No model name provided", Toast.LENGTH_SHORT).show();
                Log.i("ModelSearch", "No model name provided in intent");
                AppLogger.getInstance().log("No model name provided in intent");
                return;
            }
            Log.i("ModelSearch", "Searching for model: " + modelNames);
            AppLogger.getInstance().log("Searching for model: " + modelNames);
            File modelDir = new File(getFilesDir(), "llms/" + modelNames.toLowerCase().split("\\.")[0]);
            File modelFile = new File(modelDir, getIntent().getStringExtra("modelFileName"));
            if (!modelDir.exists()) {
                Log.i("ModelSearch", "Model directory does not exist: " + modelDir.getAbsolutePath());
                AppLogger.getInstance().log("Model directory does not exist: " + modelDir.getAbsolutePath());
                Toast.makeText(this, "Model directory not found: " + modelDir.getAbsolutePath(), Toast.LENGTH_LONG).show();
                return;
            }
            modelName.setText(modelNames);
            if (modelFile.exists()) {
                Log.i("ModelSearch", "Model file found: " + modelFile.getAbsolutePath());
                loadModel(modelFile);
            } else {
                AppLogger.getInstance().log("Model file not found: " + modelFile.getAbsolutePath());
                Toast.makeText(this, "Model file not found: " + modelFile.getAbsolutePath(), Toast.LENGTH_LONG).show();
                Log.i("ModelSearch", "Model file not found: " + modelFile.getAbsolutePath());
            }
        }

        File cacheDir = getCacheDir();

        adapter = new MessageAdapter(NewUIActivity.this, messages);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
        ask.setEnabled(true);

        // Load default model if set
        SharedPreferences prefs = getSharedPreferences("default_model", Context.MODE_PRIVATE);
        String defaultModelName = prefs.getString("modelName", null);
        String defaultModelFileName = prefs.getString("modelFileName", null);
        if (defaultModelName != null && defaultModelFileName != null) {
            AppLogger.getInstance().log("Loading default model: " + defaultModelName);
            File modelDir = new File(getFilesDir(), "llms/" + defaultModelName.toLowerCase().replace(" ", "-").split("\\.")[0]);
            File modelFile = new File(modelDir, defaultModelFileName);
            if (modelFile.exists()) {
                modelName.setText(defaultModelName);
                loadModel(modelFile);
                return; // Exit after loading default model
            } else {
                AppLogger.getInstance().log("Default model file not found: " + modelFile.getAbsolutePath());
                // Proceed to auto-load first available model
            }
        }
        FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        // Auto-load the first available model
        File llmsDir = new File(getFilesDir(), "llms");
        if (llmsDir.exists() && llmsDir.isDirectory()) {
            File[] modelDirs = llmsDir.listFiles(File::isDirectory);
            if (modelDirs != null && modelDirs.length > 0) {
                // Get the first model directory
                File firstModelDir = modelDirs[0];
                File[] modelFiles = firstModelDir.listFiles((dir, name) -> name.endsWith(".tflite"));
                if (modelFiles != null && modelFiles.length > 0) {
                    // Get the first model file
                    File modelFile = modelFiles[0];
                    String modelName = firstModelDir.getName();
                    AppLogger.getInstance().log("Auto-loading model: " + modelName);
                    this.modelName.setText(modelName);
                    loadModel(modelFile);
                }
            }
        }

        // Set up regenerate listener
        adapter.setOnRegenerateListener(position -> {
            if (isGenerating.get()) {
                Toast.makeText(this, "Please wait for the current response to complete", Toast.LENGTH_SHORT).show();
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

                    // Regenerate response
                    long startTime = System.currentTimeMillis();
                    final long[] firstTokenReceivedTimestamp = {0};
                    final String[] response = {""};
                    isGenerating.set(true);
                    llmInference.generateResponseAsync(userMessage.getText(), new ProgressListener<String>() {
                        final StringBuilder streamBuilder = new StringBuilder();
                        @Override
                        public void run(String partialResult, boolean done) {
                            AppLogger.getInstance().log("Received partial result: " + partialResult);
                            streamBuilder.append(partialResult);
                            response[0] += partialResult;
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
                                }
                            });
                            if (done) {
                                isGenerating.set(false);
                                Log.i("ModelResponse", "response: " + response[0]);
                            }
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
            showModelSelectionBottomSheet();
        });

        if (hintsLayout != null) {
            for (int i = 0; i < hintsLayout.getChildCount(); i++) {
                View rowView = hintsLayout.getChildAt(i);
                if (rowView instanceof HorizontalScrollView) {
                    LinearLayout horizontalLayout = (LinearLayout) ((HorizontalScrollView) rowView).getChildAt(0);
                    for (int j = 0; j < horizontalLayout.getChildCount(); j++) {
                        View cardView = horizontalLayout.getChildAt(j);
                        if (cardView instanceof CardView) {
                            AppLogger.getInstance().log("Setting click listener for hint card: " + j);
                            TextView hintTextView = (TextView) ((ViewGroup) cardView).getChildAt(0);
                            hintTextView.setOnClickListener(v -> prompt.setText(hintTextView.getText()));
                        }
                    }
                }
            }
        }

        // Get Android ID for device identification
        deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);

        ask.setOnClickListener(v -> {
            if (isGenerating.get()) {
                Toast.makeText(this, "Please wait for the current response to complete", Toast.LENGTH_SHORT).show();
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

            // Use LlmInferenceSession with sessionOptions for chat
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                isGenerating.set(true);
                try (LlmInferenceSession session = LlmInferenceSession.createFromOptions(llmInference, sessionOptions)) {
                    session.addQueryChunk(input);
                    session.generateResponseAsync(new ProgressListener<String>() {
                        final StringBuilder streamBuilder = new StringBuilder();
                        @Override
                        public void run(String partialResult, boolean done) {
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
                                }
                            });
                            if (done) {
                                isGenerating.set(false);
                            }
                        }
                    });
                } catch (Exception e) {
                    isGenerating.set(false);
                    e.printStackTrace();
                }
            });
        });

        // Add click listeners for new chat and model adjust buttons
        ImageView newChatButton = findViewById(R.id.newChat);
        ImageView modelAdjustButton = findViewById(R.id.modelAdjust);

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
        modelAdjustButton.setOnClickListener(v -> showModelConfigDialog());

        updateHintBoxesVisibility();

        tts = new TextToSpeech(this, this);
        adapter.setOnReadAloudListener(text -> showTTSBottomSheet(text));
    }

    private void updateHintBoxesVisibility() {
        boolean hasTextInPrompt = prompt.getText() != null && prompt.getText().length() > 0;
        boolean hasItemsInRecyclerView = adapter != null && adapter.getItemCount() > 0;
        if (hintsLayout != null) {
            hintsLayout.setVisibility((hasTextInPrompt || hasItemsInRecyclerView) ? View.GONE : View.VISIBLE);
        }
    }

    private void loadModel(File modelFile) {
        runOnUiThread(() -> {
            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_orange_light));
            startPulseAnimation(bgImg);
        });

        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            try {
                AppLogger.getInstance().log("Loading model from file: " + modelFile.getAbsolutePath());
                LlmInferenceOptions options = LlmInferenceOptions.builder()
                        .setModelPath(modelFile.getAbsolutePath())
                        .setMaxTopK(64)
                        .build();

                LlmInference tempLlm = LlmInference.createFromOptions(NewUIActivity.this, options);

                // Try to load config for this model
                File modelDir = modelFile.getParentFile();
                String modelFileName = modelFile.getName();
                JSONObject config = loadModelConfig(modelDir, modelFileName);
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

    // ✅ Resumes any interrupted updates
    @Override
    protected void onResume() {
        super.onResume();
        if (appUpdateManager != null) {
            appUpdateManager.getAppUpdateInfo().addOnSuccessListener(appUpdateInfo -> {
                if (appUpdateInfo.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS) {
                    try {
                        AppLogger.getInstance().log("Resuming update flow...");
                        appUpdateManager.startUpdateFlowForResult(
                                appUpdateInfo,
                                AppUpdateType.FLEXIBLE,
                                this,
                                UPDATE_REQUEST_CODE
                        );
                    } catch (Exception e) {
                        AppLogger.getInstance().log("Resume update failed: " + e.getMessage());
                        Toast.makeText(this, "Resume update failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                    }
                }
            });
        }
    }

    // ✅ Handles update cancel/failure
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == UPDATE_REQUEST_CODE && resultCode != RESULT_OK) {
            AppLogger.getInstance().log("Update canceled or failed with result code: " + resultCode);
            Toast.makeText(this, "Update canceled or failed", Toast.LENGTH_SHORT).show();
        }
    }

    // --- HELP SYSTEM METHODS ---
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

    private void startPulseAnimation(ImageView imageView) {
        // Remove any existing tint

    }

    private void stopPulseAnimation(ImageView imageView) {

    }

    // Returns the user prompt corresponding to a given AI response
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

    private void showModelConfigDialog() {
        android.view.LayoutInflater inflater = android.view.LayoutInflater.from(this);
        android.view.View dialogView = inflater.inflate(R.layout.model_config_dialog, null);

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
        dialog.show();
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


    // Helper: Save model config to model_configs.json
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

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.chat_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        int itemId = item.getItemId();
        if (itemId == R.id.action_new_chat) {
            clearChat(null);
            return true;
        } else if (itemId == R.id.action_model_config) {
            showModelConfigDialog();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    public void onInit(int status) {
        // Optionally handle TTS init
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

    private void showModelSelectionBottomSheet() {
        String currentModel = modelName.getText().toString();
        ModelSelectionBottomSheet bottomSheet = ModelSelectionBottomSheet.newInstance(currentModel);
        bottomSheet.setOnModelSelectedListener(new ModelSelectionBottomSheet.OnModelSelectedListener() {
            @Override
            public void onModelSelected(Model model) {
                // Handle model selection
                if (model != null && model.getModelName() != null) {
                    modelName.setText(model.getModelName());
                    
                    // Load the selected model
                    File modelDir = new File(getFilesDir(), "llms/" + model.getModelName().toLowerCase().replace(" ", "-").split("\\.")[0]);
                    File[] files = modelDir.listFiles();
                    if (files != null && files.length > 0) {
                        File modelFile = files[0]; // Use the first file in the directory
                        loadModel(modelFile);
                    }
                }
            }
        });
        bottomSheet.show(getSupportFragmentManager(), "model_selection_bottom_sheet");
    }

    @Override
    protected void onDestroy() {
        if (tts != null) {
            tts.stop();
            tts.shutdown();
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

        glyphManager.animate(frame);  // breathe effect :contentReference[oaicite:2]{index=2}
    }
}
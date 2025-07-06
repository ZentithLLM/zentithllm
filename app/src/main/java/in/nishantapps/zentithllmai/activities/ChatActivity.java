package in.nishantapps.zentithllmai.activities;

import static android.content.ContentValues.TAG;

import android.content.ComponentName;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.method.ScrollingMovementMethod;
import android.text.TextWatcher;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import android.os.Handler;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.tracing.Trace;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.color.DynamicColors;
import com.google.android.play.core.appupdate.AppUpdateManager;
import com.google.android.play.core.appupdate.AppUpdateManagerFactory;
import com.google.android.play.core.install.model.AppUpdateType;
import com.google.android.play.core.install.model.UpdateAvailability;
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
import in.nishantapps.zentithllmai.extras.ModelManager;
import in.nishantapps.zentithllmai.extras.TTSBottomSheet;
import in.nishantapps.zentithllmai.models.Message;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

public class ChatActivity extends AppCompatActivity implements TextToSpeech.OnInitListener {
    // Essential UI components - loaded immediately
    private TextInputEditText prompt;
    private RecyclerView recyclerView;
    private MaterialButton askButton;
    private CardView modelStatus;
    private TextView modelName;
    private LinearLayout hintsLayout;
    private MaterialToolbar toolbar;
    
    // Model and chat components - lazy loaded
    private LlmInference llmInference;
    private LlmInferenceSession.LlmInferenceSessionOptions sessionOptions;
    private ModelManager modelManager;
    private MessageAdapter adapter;
    
    // Optional features - lazy loaded
    private GlyphManager glyphManager;
    private AppUpdateManager appUpdateManager;
    private TextToSpeech tts;
    private TTSBottomSheet ttsBottomSheet;
    
    // State management
    private final List<Message> messages = new ArrayList<>();
    private boolean isModelReady = false;
    private AtomicBoolean isGenerating = new AtomicBoolean(false);
    
    // Lazy initialization flags
    private boolean isRecyclerViewSetup = false;
    private boolean isModelManagerInitialized = false;
    private boolean areOptionalFeaturesInitialized = false;
    private boolean isHelpSystemInitialized = false;
    
    // UI state variables
    private float originalCardRadius;
    private int originalCardMarginLeft;
    private int originalCardMarginTop;
    private int originalCardMarginRight;
    private int originalCardMarginBottom;

    private static final int UPDATE_REQUEST_CODE = 1230;

    // Help system variables - lazy loaded
    private boolean helpConnected = false;
    private String helpSessionCode = null;
    private String deviceId = null;
    private DatabaseReference helpSessionRef = null;
    private ValueEventListener helpChatListener = null;

    // TTS variables - lazy loaded
    private float ttsSpeed = 1.0f;
    private Handler ttsHandler = new Handler();
    private int ttsElapsed = 0;
    private Runnable ttsProgressRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Trace.beginSection("ChatActivity.onCreate");
        
        super.onCreate(savedInstanceState);
        
        try {
            // Apply dynamic colors first (fast operation)
            DynamicColors.applyToActivityIfAvailable(this);
            EdgeToEdge.enable(this);
            
            // Set content view
            setContentView(R.layout.activity_chat);
            
            // Initialize only essential UI components immediately
            initializeEssentialUI();
            
            // Setup basic functionality that users expect immediately
            setupBasicInteractions();
            
            // Defer heavy initialization to after the activity is visible
            getWindow().getDecorView().post(this::initializeBackgroundComponents);
            
        } finally {
            Trace.endSection();
        }
    }
    
    private void initializeEssentialUI() {
        Trace.beginSection("initializeEssentialUI");
        
        try {
            // Find and setup essential views
            toolbar = findViewById(R.id.toolbar);
            setSupportActionBar(toolbar);
            getSupportActionBar().setDisplayShowTitleEnabled(false);
            
            prompt = findViewById(R.id.userPrompt);
            askButton = findViewById(R.id.ask);
            modelStatus = findViewById(R.id.modelStatus);
            modelName = findViewById(R.id.modelName);
            recyclerView = findViewById(R.id.recyclerView);
            hintsLayout = findViewById(R.id.hintBoxesSection);
            
            // Set initial UI state
            modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
            modelName.setText("Loading...");
            askButton.setEnabled(false);
            
            // Setup window insets immediately (needed for proper display)
            setupWindowInsets();
            
        } finally {
            Trace.endSection();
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
    }
    
    private void setupBasicInteractions() {
        Trace.beginSection("setupBasicInteractions");
        
        try {
            // Setup prompt text watcher (minimal overhead)
            prompt.setMovementMethod(new ScrollingMovementMethod());
            prompt.addTextChangedListener(new TextWatcher() {
                @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
                @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
                @Override public void afterTextChanged(Editable s) { 
                    // Defer this to avoid blocking text input
                    if (isRecyclerViewSetup) {
                        updateHintBoxesVisibility(); 
                    }
                }
            });
            
            // Setup model selection card click (immediate response expected)
            CardView modelSelectionCard = findViewById(R.id.modelSelectionCard);
            modelSelectionCard.setOnClickListener(v -> {
                Intent intent = new Intent(ChatActivity.this, ModelSelectionActivity.class);
                startActivity(intent);
            });
            modelSelectionCard.setOnLongClickListener(v -> {
                Intent intent = new Intent(ChatActivity.this, LogsActivity.class);
                startActivity(intent);
                return true;
            });
            
            // Setup ask button with placeholder functionality
            askButton.setOnClickListener(v -> {
                if (!isModelReady) {
                    Toast.makeText(this, "Model is still loading, please wait...", Toast.LENGTH_SHORT).show();
                    return;
                }
                handleAskButtonClick();
            });
            
        } finally {
            Trace.endSection();
        }
    }
    
    private void initializeBackgroundComponents() {
        Trace.beginSection("initializeBackgroundComponents");
        
        try {
            // Initialize components in priority order on background threads
            initializeModelManager();
            initializeRecyclerView();
            loadModelFromIntent();
            initializeOptionalFeatures();
            
        } finally {
            Trace.endSection();
        }
    }
    
    private void initializeModelManager() {
        if (isModelManagerInitialized) return;
        
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            Trace.beginSection("initializeModelManager");
            
            try {
                modelManager = ModelManager.getInstance(ChatActivity.this);
                modelManager.initialize();
                isModelManagerInitialized = true;
                
                AppLogger.getInstance().log("ModelManager initialized");
            } finally {
                Trace.endSection();
            }
        });
    }
    
    private void initializeRecyclerView() {
        if (isRecyclerViewSetup) return;
        
        runOnUiThread(() -> {
            Trace.beginSection("initializeRecyclerView");
            
            try {
                adapter = new MessageAdapter(ChatActivity.this, messages);
                recyclerView.setLayoutManager(new LinearLayoutManager(this));
                recyclerView.setAdapter(adapter);
                
                // Setup RecyclerView optimizations
                recyclerView.setHasFixedSize(true);
                recyclerView.setItemViewCacheSize(20);
                recyclerView.setDrawingCacheEnabled(true);
                recyclerView.setDrawingCacheQuality(View.DRAWING_CACHE_QUALITY_HIGH);
                
                setupRecyclerViewCallbacks();
                isRecyclerViewSetup = true;
                
                // Enable ask button now that core components are ready
                askButton.setEnabled(true);
                
            } finally {
                Trace.endSection();
            }
        });
    }
    
    private void setupRecyclerViewCallbacks() {
        // Setup layout change listener
        recyclerView.addOnLayoutChangeListener((v, left, top, right, bottom, oldLeft, oldTop, oldRight, oldBottom) -> {
            if (bottom < oldBottom) {
                recyclerView.postDelayed(() -> {
                    if (adapter.getItemCount() > 0) {
                        recyclerView.scrollToPosition(adapter.getItemCount() - 1);
                    }
                }, 100);
            }
        });
        
        // Setup regenerate listener
        adapter.setOnRegenerateListener(this::handleRegenerateMessage);
        
        // Setup adapter data observer
        adapter.registerAdapterDataObserver(new RecyclerView.AdapterDataObserver() {
            @Override public void onChanged() { updateHintBoxesVisibility(); }
            @Override public void onItemRangeChanged(int positionStart, int itemCount) { updateHintBoxesVisibility(); }
            @Override public void onItemRangeInserted(int positionStart, int itemCount) { updateHintBoxesVisibility(); }
            @Override public void onItemRangeRemoved(int positionStart, int itemCount) { updateHintBoxesVisibility(); }
        });
    }
    
    private void loadModelFromIntent() {
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            Trace.beginSection("loadModelFromIntent");
            
            try {
                // Check if model was passed via intent
                String intentModelName = getIntent().getStringExtra("modelName");
                String intentModelFileName = getIntent().getStringExtra("modelFileName");
                
                if (intentModelName != null && intentModelFileName != null) {
                    loadSpecificModel(intentModelName, intentModelFileName);
                } else {
                    // Load default or first available model
                    loadDefaultModel();
                }
            } finally {
                Trace.endSection();
            }
        });
    }
    
    private void loadSpecificModel(String modelName, String modelFileName) {
        runOnUiThread(() -> this.modelName.setText(modelName));
        
        modelManager.loadModelAsync(modelName, modelFileName, new ModelManager.ModelLoadCallback() {
            @Override
            public void onModelLoaded(LlmInference model, LlmInferenceSession.LlmInferenceSessionOptions options) {
                runOnUiThread(() -> {
                    llmInference = model;
                    sessionOptions = options;
                    isModelReady = true;
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                    AppLogger.getInstance().log("Model loaded successfully: " + modelName);
                });
            }
            
            @Override
            public void onModelLoadFailed(Exception error) {
                runOnUiThread(() -> {
                    modelName.setText("Model Load Failed");
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                    Toast.makeText(ChatActivity.this, "Failed to load model: " + error.getMessage(), Toast.LENGTH_LONG).show();
                    AppLogger.getInstance().log("Model load failed: " + error.getMessage());
                });
            }
        });
    }
    
    private void loadDefaultModel() {
        modelManager.loadDefaultModelAsync(new ModelManager.ModelLoadCallback() {
            @Override
            public void onModelLoaded(LlmInference model, LlmInferenceSession.LlmInferenceSessionOptions options) {
                runOnUiThread(() -> {
                    llmInference = model;
                    sessionOptions = options;
                    isModelReady = true;
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_green_light));
                    modelName.setText("Model Ready");
                    AppLogger.getInstance().log("Default model loaded successfully");
                });
            }
            
            @Override
            public void onModelLoadFailed(Exception error) {
                runOnUiThread(() -> {
                    modelName.setText("No Model Available");
                    modelStatus.setCardBackgroundColor(getResources().getColor(android.R.color.holo_red_light));
                    AppLogger.getInstance().log("No model available: " + error.getMessage());
                });
            }
        });
    }
    
    private void initializeOptionalFeatures() {
        if (areOptionalFeaturesInitialized) return;
        
        // Initialize optional features on low-priority background thread
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            Trace.beginSection("initializeOptionalFeatures");
            
            try {
                // Initialize app update manager
                initializeAppUpdateManager();
                
                // Initialize Glyph (Nothing phone features)
                initializeGlyph();
                
                // Initialize TTS
                initializeTTS();
                
                // Initialize hint boxes
                initializeHintBoxes();
                
                // Initialize help system
                initializeHelpSystem();
                
                areOptionalFeaturesInitialized = true;
                
            } finally {
                Trace.endSection();
            }
        });
    }
    
    private void initializeAppUpdateManager() {
        try {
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
                    }
                }
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("App update manager initialization failed: " + e.getMessage());
        }
    }
    
    private void initializeGlyph() {
        try {
            runOnUiThread(() -> {
                initGlyph();
                glyphManager = GlyphManager.getInstance(this);
                glyphManager.init(callback);
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("Glyph initialization failed: " + e.getMessage());
        }
    }
    
    private void initializeTTS() {
        try {
            runOnUiThread(() -> {
                tts = new TextToSpeech(this, this);
                if (adapter != null) {
                    adapter.setOnReadAloudListener(text -> showTTSBottomSheet(text));
                }
            });
        } catch (Exception e) {
            AppLogger.getInstance().log("TTS initialization failed: " + e.getMessage());
        }
    }
    
    private void initializeHintBoxes() {
        runOnUiThread(() -> {
            if (hintsLayout != null) {
                setupHintBoxClickListeners();
                updateHintBoxesVisibility();
            }
        });
    }
    
    private void setupHintBoxClickListeners() {
        for (int i = 0; i < hintsLayout.getChildCount(); i++) {
            View rowView = hintsLayout.getChildAt(i);
            if (rowView instanceof HorizontalScrollView) {
                LinearLayout horizontalLayout = (LinearLayout) ((HorizontalScrollView) rowView).getChildAt(0);
                for (int j = 0; j < horizontalLayout.getChildCount(); j++) {
                    View cardView = horizontalLayout.getChildAt(j);
                    if (cardView instanceof CardView) {
                        TextView hintTextView = (TextView) ((ViewGroup) cardView).getChildAt(0);
                        hintTextView.setOnClickListener(v -> prompt.setText(hintTextView.getText()));
                    }
                }
            }
        }
    }
    
    private void initializeHelpSystem() {
        if (isHelpSystemInitialized) return;
        
        try {
            deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
            isHelpSystemInitialized = true;
        } catch (Exception e) {
            AppLogger.getInstance().log("Help system initialization failed: " + e.getMessage());
        }
    }
    
    private void handleAskButtonClick() {
        if (isGenerating.get()) {
            Toast.makeText(this, "Please wait for the current response to complete", Toast.LENGTH_SHORT).show();
            return;
        }

        String input = prompt.getText().toString().trim();
        prompt.setText("");
        if (input.isEmpty()) return;

        // Handle special commands
        if (input.equalsIgnoreCase("help")) {
            showHelpCodeDialog();
            return;
        }
        
        if (input.equalsIgnoreCase("gradient")) {
            runGradientEffect();
            return;
        }

        // Handle help system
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

        if (!isModelReady || llmInference == null) {
            Toast.makeText(this, "Model not ready yet", Toast.LENGTH_SHORT).show();
            return;
        }

        // Process the chat message
        processChatMessage(input);
    }
    
    private void processChatMessage(String input) {
        // Add user message
        messages.add(new Message(input, true));
        adapter.notifyItemInserted(messages.size() - 1);
        recyclerView.scrollToPosition(messages.size() - 1);

        // Add AI message placeholder
        Message aiMessage = new Message("", false);
        messages.add(aiMessage);
        int aiIndex = messages.size() - 1;
        adapter.notifyItemInserted(aiIndex);
        recyclerView.scrollToPosition(aiIndex);

        // Generate response
        generateAIResponse(input, aiIndex);
    }
    
    private void generateAIResponse(String input, int aiIndex) {
        long startTime = System.currentTimeMillis();
        final long[] firstTokenReceivedTimestamp = {0};

        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            isGenerating.set(true);
            try (LlmInferenceSession session = LlmInferenceSession.createFromOptions(llmInference, sessionOptions)) {
                session.addQueryChunk(input);
                session.generateResponseAsync(new ProgressListener<String>() {
                    final StringBuilder streamBuilder = new StringBuilder();
                    @Override
                    public void run(String partialResult, boolean done) {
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

                        runOnUiThread(() -> adapter.updateAIMessage(aiIndex, streamBuilder.toString(), responseTimeMs, firstTokenTimeSec, prefillSpeed, decodeSpeed, latency, done));
                        if (done) {
                            isGenerating.set(false);
                        }
                    }
                });
            } catch (Exception e) {
                isGenerating.set(false);
                e.printStackTrace();
                runOnUiThread(() -> Toast.makeText(ChatActivity.this, "Error generating response: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        });
    }

    private void updateHintBoxesVisibility() {
        if (hintsLayout == null) return;
        
        boolean hasTextInPrompt = prompt.getText() != null && prompt.getText().length() > 0;
        boolean hasItemsInRecyclerView = adapter != null && adapter.getItemCount() > 0;
        hintsLayout.setVisibility((hasTextInPrompt || hasItemsInRecyclerView) ? View.GONE : View.VISIBLE);
    }

    private void handleRegenerateMessage(int position) {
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
                int aiIndex = messages.size() - 1;
                adapter.notifyItemInserted(aiIndex);
                recyclerView.scrollToPosition(aiIndex);

                // Regenerate response
                generateAIResponse(userMessage.getText(), aiIndex);
            }
        }
    }

    // --- HELP SYSTEM METHODS ---
    private void showHelpCodeDialog() {
        if (!isHelpSystemInitialized) {
            initializeHelpSystem();
        }
        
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
        // Defer model config dialog to background initialization
        if (!areOptionalFeaturesInitialized) {
            Toast.makeText(this, "Model configuration will be available shortly...", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Model configuration dialog implementation would go here
        // This is a complex dialog that can be lazy-loaded
        AppStartupInitializer.getBackgroundExecutor().submit(() -> {
            runOnUiThread(() -> {
                Toast.makeText(this, "Model configuration dialog - implementation deferred for startup optimization", Toast.LENGTH_SHORT).show();
            });
        });
    }

    public void clearChat(View view) {
        runOnUiThread(() -> {
            messages.clear();
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            if (recyclerView != null) {
                recyclerView.scrollToPosition(0);
            }
            if (prompt != null) {
                prompt.setText("");
            }
            updateHintBoxesVisibility();
            AppLogger.getInstance().log("Chat cleared");
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Only check for updates if app update manager is initialized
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
                    }
                }
            });
        }
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == UPDATE_REQUEST_CODE && resultCode != RESULT_OK) {
            AppLogger.getInstance().log("Update canceled or failed with result code: " + resultCode);
            Toast.makeText(this, "Update canceled or failed", Toast.LENGTH_SHORT).show();
        }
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
        if (status == TextToSpeech.SUCCESS && adapter != null) {
            adapter.setOnReadAloudListener(text -> showTTSBottomSheet(text));
        }
    }

    public void showTTSBottomSheet(String text) {
        if (tts == null) {
            Toast.makeText(this, "Text-to-speech not ready yet", Toast.LENGTH_SHORT).show();
            return;
        }
        
        if (ttsBottomSheet != null && ttsBottomSheet.isVisible()) return;
        ttsSpeed = 1.0f;
        ttsElapsed = 0;
        
        tts.setSpeechRate(ttsSpeed);
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, null, "tts_id");
        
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Cleanup TTS
        if (tts != null) {
            tts.stop();
            tts.shutdown();
        }
        
        // Cleanup help system
        if (helpChatListener != null && helpSessionRef != null) {
            helpSessionRef.child("chat").removeEventListener(helpChatListener);
        }
        
        // Cleanup model manager
        if (modelManager != null) {
            modelManager.cleanup();
        }
        
        // Cleanup glyph manager
        if (glyphManager != null) {
            try {
                glyphManager.close();
            } catch (Exception e) {
                AppLogger.getInstance().log("Error closing glyph manager: " + e.getMessage());
            }
        }
        
        // Remove handlers
        if (ttsHandler != null && ttsProgressRunnable != null) {
            ttsHandler.removeCallbacks(ttsProgressRunnable);
        }
    }

    private GlyphManager.Callback callback = new GlyphManager.Callback() {
        @Override
        public void onServiceConnected(ComponentName name) {
            if (glyphManager.isGlyphAvailable()) {
                AppLogger.getInstance().log("Glyph service connected");
            }
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            AppLogger.getInstance().log("Glyph service disconnected");
        }
    };

    private void initGlyph() {
        // This method is called from initializeGlyph() 
        // Implementation is kept for compatibility
    }

    private void runGradientEffect() {
        if (glyphManager == null || !glyphManager.isGlyphAvailable()) {
            Toast.makeText(this, "Glyph not available", Toast.LENGTH_SHORT).show();
            return;
        }
        
        try {
            GlyphFrame.Builder builder = glyphManager.getGlyphFrameBuilder();
            GlyphFrame frame = builder.buildChannelA()
                    .buildChannelB()
                    .buildChannelC1()
                    .build();
            glyphManager.animate(frame);
        } catch (GlyphException e) {
            AppLogger.getInstance().log("Glyph animation error: " + e.getMessage());
        }
    }
}

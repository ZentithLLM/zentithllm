package in.nishantapps.zentithllmai.activities;

import android.graphics.Color;
import android.os.AsyncTask;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.ForegroundColorSpan;
import android.util.Log;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.LlamaCpp;
import in.nishantapps.zentithllmai.extras.TestHelper;

public class Test_Activity extends AppCompatActivity {
    private static final String TAG = "Test_Activity";
    private LlamaCpp llama = new LlamaCpp();
    private long modelHandle = 0;
    
    // UI Components
    private TextView statusTextView;
    private Button loadModelButton;
    private Button clearChatButton;
    private ScrollView chatScrollView;
    private LinearLayout chatMessagesContainer;
    private EditText messageEditText;
    private ImageButton sendButton;
    
    // Threading
    private ExecutorService executorService;
    private Handler mainHandler;
    
    // Chat state
    private boolean isModelLoaded = false;
    private boolean isProcessing = false;
    private SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_test);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeComponents();
        initializeLibrary();
        setupEventListeners();
    }

    private void initializeComponents() {
        // Initialize UI components
        statusTextView = findViewById(R.id.statusTextView);
        loadModelButton = findViewById(R.id.loadModelButton);
        clearChatButton = findViewById(R.id.clearChatButton);
        chatScrollView = findViewById(R.id.chatScrollView);
        chatMessagesContainer = findViewById(R.id.chatMessagesContainer);
        messageEditText = findViewById(R.id.messageEditText);
        sendButton = findViewById(R.id.sendButton);
        
        // Initialize threading
        executorService = Executors.newSingleThreadExecutor();
        mainHandler = new Handler(Looper.getMainLooper());
        
        // Set initial states
        statusTextView.setText("Initializing...");
        messageEditText.setEnabled(false);
        sendButton.setEnabled(false);
        
        // Clear the welcome message initially
        chatMessagesContainer.removeAllViews();
        addSystemMessage("🚀 Welcome to ZentithLLM with REAL AI!\nLoad a GGUF model file to start chatting with actual llama.cpp inference...");
    }

    private void initializeLibrary() {
        executorService.execute(() -> {
            try {
                Log.d(TAG, "Checking if LlamaCpp library is loaded...");
                if (!LlamaCpp.isLibraryLoaded()) {
                    mainHandler.post(() -> {
                        statusTextView.setText("❌ Library not loaded");
                        addSystemMessage("ERROR: LlamaCpp library is not loaded!");
                    });
                    return;
                }
                
                mainHandler.post(() -> {
                    statusTextView.setText("✅ Library loaded - Ready to load model");
                    addSystemMessage("✓ LlamaCpp library loaded successfully!\nYou can now load a model.");
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error initializing library", e);
                mainHandler.post(() -> {
                    statusTextView.setText("❌ Library error");
                    addSystemMessage("ERROR: " + e.getMessage());
                });
            }
        });
    }

    private void setupEventListeners() {
        loadModelButton.setOnClickListener(v -> loadModel());
        clearChatButton.setOnClickListener(v -> clearChat());
        sendButton.setOnClickListener(v -> sendMessage());
        
        // Handle Enter key in message input
        messageEditText.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND || 
                (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                sendMessage();
                return true;
            }
            return false;
        });
    }

    private void loadModel() {
        if (isProcessing) {
            Toast.makeText(this, "Please wait, processing...", Toast.LENGTH_SHORT).show();
            return;
        }
        
        isProcessing = true;
        loadModelButton.setEnabled(false);
        statusTextView.setText("🔄 Loading model...");
        
        executorService.execute(() -> {
            try {
                // First try to find model file using TestHelper
                String modelPath = TestHelper.findModelFile("llama.gguf");
                
                if (modelPath == null) {
                    // Fallback to default location
                    File modelFile = new File(
                            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                            "llama.gguf"
                    );
                    if (modelFile.exists()) {
                        modelPath = modelFile.getAbsolutePath();
                    }
                }
                
                if (modelPath == null) {
                    mainHandler.post(() -> {
                        statusTextView.setText("❌ Model file not found");
                        addSystemMessage("ERROR: Model file 'llama.gguf' not found in Downloads or other common locations.");
                        loadModelButton.setEnabled(true);
                        isProcessing = false;
                    });
                    return;
                }
                
                long fileSize = TestHelper.getModelFileSize(modelPath);
                Log.d(TAG, "Loading model from: " + modelPath + " (Size: " + fileSize + " MB)");
                
                // Load the model
                modelHandle = llama.init(modelPath);
                
                if (modelHandle != 0) {
                    isModelLoaded = true;
                    mainHandler.post(() -> {
                        statusTextView.setText("✅ Model loaded - Ready to chat!");
                        addSystemMessage("✓ Model loaded successfully!\nModel size: " + fileSize + " MB\nYou can now start chatting.");
                        messageEditText.setEnabled(true);
                        sendButton.setEnabled(true);
                        messageEditText.requestFocus();
                        loadModelButton.setText("Reload Model");
                        loadModelButton.setEnabled(true);
                        isProcessing = false;
                    });
                } else {
                    mainHandler.post(() -> {
                        statusTextView.setText("❌ Failed to load model");
                        addSystemMessage("ERROR: Failed to load model. Check if the file is a valid GGUF model.");
                        loadModelButton.setEnabled(true);
                        isProcessing = false;
                    });
                }
                
            } catch (Exception e) {
                Log.e(TAG, "Error loading model", e);
                mainHandler.post(() -> {
                    statusTextView.setText("❌ Model loading failed");
                    addSystemMessage("ERROR loading model: " + e.getMessage());
                    loadModelButton.setEnabled(true);
                    isProcessing = false;
                });
            }
        });
    }

    private void sendMessage() {
        if (!isModelLoaded || isProcessing) {
            Toast.makeText(this, "Model not ready or processing...", Toast.LENGTH_SHORT).show();
            return;
        }
        
        String message = messageEditText.getText().toString().trim();
        if (message.isEmpty()) {
            Toast.makeText(this, "Please enter a message", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Add user message to chat
        addUserMessage(message);
        messageEditText.setText("");
        
        // Disable input while processing
        isProcessing = true;
        sendButton.setEnabled(false);
        messageEditText.setEnabled(false);
        statusTextView.setText("🤖 AI is thinking...");
        
        // Add typing indicator
        TextView typingIndicator = addSystemMessage("AI is typing...");
        
        executorService.execute(() -> {
            try {
                // Run inference
                TestHelper.PerformanceTimer timer = new TestHelper.PerformanceTimer("Inference");
                String response = llama.infer(modelHandle, message);
                long duration = timer.stop();
                
                mainHandler.post(() -> {
                    // Remove typing indicator
                    chatMessagesContainer.removeView(typingIndicator);
                    
                    // Add AI response
                    if (TestHelper.isValidResponse(response)) {
                        addAIMessage(response);
                        statusTextView.setText("✅ Response generated (" + duration + "ms)");
                    } else {
                        addSystemMessage("❌ Invalid response received from AI");
                        statusTextView.setText("❌ Invalid response");
                    }
                    
                    // Re-enable input
                    sendButton.setEnabled(true);
                    messageEditText.setEnabled(true);
                    messageEditText.requestFocus();
                    isProcessing = false;
                });
                
            } catch (Exception e) {
                Log.e(TAG, "Error during inference", e);
                mainHandler.post(() -> {
                    // Remove typing indicator
                    chatMessagesContainer.removeView(typingIndicator);
                    
                    addSystemMessage("❌ Error: " + e.getMessage());
                    statusTextView.setText("❌ Inference failed");
                    
                    // Re-enable input
                    sendButton.setEnabled(true);
                    messageEditText.setEnabled(true);
                    isProcessing = false;
                });
            }
        });
    }

    private void clearChat() {
        chatMessagesContainer.removeAllViews();
        addSystemMessage("Chat cleared. Ready for new conversation!");
        statusTextView.setText(isModelLoaded ? "✅ Ready to chat!" : "❌ Load model first");
    }

    private TextView addUserMessage(String message) {
        return addMessage("You", message, Color.parseColor("#2196F3"), Gravity.END);
    }

    private TextView addAIMessage(String message) {
        return addMessage("AI", message, Color.parseColor("#4CAF50"), Gravity.START);
    }

    private TextView addSystemMessage(String message) {
        return addMessage("System", message, Color.parseColor("#FF9800"), Gravity.CENTER);
    }

    private TextView addMessage(String sender, String message, int senderColor, int gravity) {
        LinearLayout messageLayout = new LinearLayout(this);
        messageLayout.setOrientation(LinearLayout.VERTICAL);
        messageLayout.setPadding(16, 8, 16, 8);
        
        // Create sender and time text
        String timeStamp = timeFormat.format(new Date());
        String senderText = sender + " • " + timeStamp;
        
        TextView senderView = new TextView(this);
        SpannableString spannableSender = new SpannableString(senderText);
        spannableSender.setSpan(new ForegroundColorSpan(senderColor), 0, sender.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        senderView.setText(spannableSender);
        senderView.setTextSize(12);
        senderView.setGravity(gravity);
        
        // Create message text
        TextView messageView = new TextView(this);
        messageView.setText(message);
        messageView.setTextSize(16);
        messageView.setPadding(0, 4, 0, 0);
        messageView.setGravity(gravity);
        messageView.setTextIsSelectable(true);
        
        messageLayout.addView(senderView);
        messageLayout.addView(messageView);
        
        chatMessagesContainer.addView(messageLayout);
        
        // Auto-scroll to bottom
        chatScrollView.post(() -> chatScrollView.fullScroll(ScrollView.FOCUS_DOWN));
        
        return messageView;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Cleanup resources
        if (executorService != null && !executorService.isShutdown()) {
            executorService.shutdown();
        }
        
        if (modelHandle != 0) {
            try {
                llama.free(modelHandle);
                Log.d(TAG, "Model resources freed");
            } catch (Exception e) {
                Log.e(TAG, "Error freeing model resources", e);
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Save chat state if needed
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Restore chat state if needed
    }
}
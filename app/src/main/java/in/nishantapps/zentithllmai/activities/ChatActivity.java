package in.nishantapps.zentithllmai.activities;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.MediaPlayer;
import android.media.MediaRecorder;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.MediaStore;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
<<<<<<< HEAD
<<<<<<< HEAD
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
=======
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
=======
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
>>>>>>> a281e750a969bc8369674b285befb7903c64951b

import com.google.android.material.navigation.NavigationView;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.ChatHistoryAdapter;
import in.nishantapps.zentithllmai.adapters.ChatAdapter;
import in.nishantapps.zentithllmai.core.EngineManager;
import in.nishantapps.zentithllmai.engine.LLMCallback;
import in.nishantapps.zentithllmai.extra.views.AudioWaveView;
import in.nishantapps.zentithllmai.managers.ChatManager;
import in.nishantapps.zentithllmai.models.ChatMessage;
import in.nishantapps.zentithllmai.models.ChatItem;
import in.nishantapps.zentithllmai.models.ModelSpec;

public class ChatActivity extends AppCompatActivity {

<<<<<<< HEAD
<<<<<<< HEAD
    // Text input and card views
    private TextInputEditText userPrompt;
    private CardView messageSendCardView;
    private CardView modelChooseCardView;
    private CardView fileAttachmentCardView;
=======
    // Navigation Drawer
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
=======
    // Navigation Drawer
    private DrawerLayout drawerLayout;
    private NavigationView navigationView;
>>>>>>> a281e750a969bc8369674b285befb7903c64951b

    // Attachment expansion views
    private ImageView attachmentsIcon;
    private View divider;
    private ImageView chooseAttachmentImage;
    private ImageView recordAttachmentAudio;
    private boolean isAttachmentsExpanded = false;

    // Preview container and cards
    private LinearLayout attachmentsPreviewContainer;
    private CardView imagePreviewCard;
    private CardView audioPreviewCard;
    private ImageView selectedImagePreview;
    private ImageView removeImageIcon;

    // Audio playback views
    private ImageView playPauseAudioIcon;
    private TextView audioPlaybackTimeText;
    private ImageView removeAudioIcon;

    // Audio recording views
    private LinearLayout audioRecordingContainer;
    private AudioWaveView audioWaveView;
    private TextView recordingTimeText;
    private ImageView stopRecordingIcon;

    // Selected image URI
    private Uri selectedImageUri;

    // Audio recording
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

    // Activity result launchers
    private ActivityResultLauncher<Intent> imagePickerLauncher;
    private ActivityResultLauncher<String> requestPermissionLauncher;

    // Navigation drawer
    private DrawerLayout drawerLayout;
    private RecyclerView chatsRecyclerView;
    private ChatHistoryAdapter chatHistoryAdapter;
    private List<ChatItem> chatItems = new ArrayList<>();
    private ChatManager chatManager;
    private String currentChatId;
    private ImageView menuIcon;
    private EngineManager engineManager;
    private TextView chatOutput;

    // Chat messages RecyclerView
    private RecyclerView chatRecycleView;
    private ChatAdapter chatAdapter;

    // Views to hide on first message
    private ImageView imageView16;
    private TextView textView18;
    private TextView textView21;
    private CardView cardView4;
    private boolean isFirstMessageSent = false;

    // AI response tracking
    private StringBuilder aiResponseBuilder = new StringBuilder();
    private int currentAiMessageIndex = -1;
    
    // Haptic feedback
    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_chat);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        initializeActivityResultLaunchers();
        initViews();
        setupClickListeners();
<<<<<<< HEAD
<<<<<<< HEAD
        setupTextWatcher();
        setupChatHistoryDrawer();
        initChatList();

        // Just an example of AI response

        engineManager = new EngineManager();

// Fake model for now
        ModelSpec model = new ModelSpec();
        model.displayName = "Fake Model";

        engineManager.start(model);

        messageSendCardView.setOnClickListener(v -> {
            String prompt = userPrompt.getText() != null ? userPrompt.getText().toString().trim() : "";
            if (!prompt.isEmpty()) {
                // Add message with timestamp
                chatRecycleView.setVisibility(View.VISIBLE);
                ChatMessage msg = new ChatMessage(ChatMessage.Role.USER, prompt, System.currentTimeMillis());
                chatAdapter.addMessage(msg);
                chatRecycleView.smoothScrollToPosition(chatAdapter.getItemCount() - 1);
                userPrompt.setText("");
                updateCardViewBottomGap();

                // Hide views and reposition on first message
                if (!isFirstMessageSent) {
                    hideFirstMessageViews();
                    isFirstMessageSent = true;
                }
            }

            engineManager.generate(prompt, new LLMCallback() {
                @Override
                public void onToken(String token) {
                    Log.d("LLM", token);
                    
                    // Add token to response builder
                    aiResponseBuilder.append(token);
                    
                    // Trigger haptic feedback based on the token/word letters
                    if (token.trim().length() > 0) {
                        performWordHaptic(token.trim());
                    }
                    
                    // Add initial AI message if not already added
                    if (currentAiMessageIndex == -1) {
                        ChatMessage aiMsg = new ChatMessage(ChatMessage.Role.ASSISTANT, "", System.currentTimeMillis());
                        chatAdapter.addMessage(aiMsg);
                        currentAiMessageIndex = chatAdapter.getItemCount() - 1;
                    }
                    
                    // Update the AI message with accumulated response
                    runOnUiThread(() -> {
                        ChatMessage currentMsg = chatAdapter.getMessage(currentAiMessageIndex);
                        if (currentMsg != null) {
                            currentMsg.setText(aiResponseBuilder.toString());
                            chatAdapter.updateMessage(currentAiMessageIndex, currentMsg);
                            chatRecycleView.smoothScrollToPosition(currentAiMessageIndex);
                        }
                    });
                }

                @Override
                public void onComplete() {
                    Log.i("LLM", "Generation complete");
                    
                    // Mark the message as complete
                    aiResponseBuilder.setLength(0);
                    currentAiMessageIndex = -1;
                }

                @Override
                public void onError(Throwable t) {
                    Log.e("LLM", "Error: ", t);
                    
                    // Add error message to chat
                    runOnUiThread(() -> {
                        ChatMessage errorMsg = new ChatMessage(ChatMessage.Role.ASSISTANT, 
                                "Error: " + t.getMessage(), System.currentTimeMillis());
                        chatAdapter.addMessage(errorMsg);
                        chatRecycleView.smoothScrollToPosition(chatAdapter.getItemCount() - 1);
                        aiResponseBuilder.setLength(0);
                        currentAiMessageIndex = -1;
                    });
                }
            });
=======
=======
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
        setupNavigationDrawer();
        setupBackPressedHandler();
    }

    private void setupBackPressedHandler() {
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout != null && drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
<<<<<<< HEAD
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
=======
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
        });
    }

    private void initializeActivityResultLaunchers() {
        // Image picker launcher
        imagePickerLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        selectedImageUri = result.getData().getData();
                        displaySelectedImage();
                    }
                }
        );

        // Permission request launcher
        requestPermissionLauncher = registerForActivityResult(
                new ActivityResultContracts.RequestPermission(),
                isGranted -> {
                    if (isGranted) {
                        Toast.makeText(this, "Permission granted", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
                    }
                }
        );
    }

    private void initViews() {
        // Initialize ChatManager
        chatManager = new ChatManager(this);
        
        // Initialize vibrator for haptic feedback
        vibrator = (Vibrator) getSystemService(VIBRATOR_SERVICE);

        // Navigation drawer
        drawerLayout = findViewById(R.id.drawer_layout);
        chatsRecyclerView = findViewById(R.id.chats_recycler_view);
        menuIcon = findViewById(R.id.imageView14);

        // Text input and card views
        userPrompt = findViewById(R.id.userPrompt);
        messageSendCardView = findViewById(R.id.messageSendCardView);
        modelChooseCardView = findViewById(R.id.modelChooseCardView);
        fileAttachmentCardView = findViewById(R.id.fileAttachmentCardView);

        // Attachment views
        attachmentsIcon = findViewById(R.id.attachments_icon);
        divider = findViewById(R.id.divider);
        chooseAttachmentImage = findViewById(R.id.choose_attachment_image);
        recordAttachmentAudio = findViewById(R.id.record_attachment_audio);

<<<<<<< HEAD
=======
        // Menu icon
        menuIcon = findViewById(R.id.imageView14);

        // Navigation Drawer
        drawerLayout = findViewById(R.id.drawer_layout);
        navigationView = findViewById(R.id.nav_view);

<<<<<<< HEAD
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
=======
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
        // Preview container and cards
        attachmentsPreviewContainer = findViewById(R.id.attachmentsPreviewContainer);
        imagePreviewCard = findViewById(R.id.imagePreviewCard);
        selectedImagePreview = findViewById(R.id.imageView12);
        removeImageIcon = findViewById(R.id.imageView15);

        // Audio preview views
        audioPreviewCard = findViewById(R.id.audioPreviewCard);
        playPauseAudioIcon = findViewById(R.id.playPauseAudioIcon);
        audioPlaybackTimeText = findViewById(R.id.audioPlaybackTimeText);
        removeAudioIcon = findViewById(R.id.removeAudioIcon);

        // Audio recording views
        audioRecordingContainer = findViewById(R.id.audioRecordingContainer);
        audioWaveView = findViewById(R.id.audioWaveView);
        recordingTimeText = findViewById(R.id.recordingTimeText);
        stopRecordingIcon = findViewById(R.id.stopRecordingIcon);

        // Chat messages RecyclerView
        chatRecycleView = findViewById(R.id.chatRecycleView);

        // Views to hide on first message
        imageView16 = findViewById(R.id.imageView16);
        textView18 = findViewById(R.id.textView18);
        textView21 = findViewById(R.id.textView21);
        cardView4 = findViewById(R.id.cardView4);
    }

    private void setupClickListeners() {
        menuIcon.setOnClickListener(v -> openMenu());
        modelChooseCardView.setOnClickListener(v -> {
            Intent intent = new Intent(this, DownloadedModelsActivity.class);
            startActivity(intent);
        });
        attachmentsIcon.setOnClickListener(v -> toggleAttachments());
        chooseAttachmentImage.setOnClickListener(v -> openImagePicker());
        recordAttachmentAudio.setOnClickListener(v -> startAudioRecording());
        stopRecordingIcon.setOnClickListener(v -> stopAudioRecording());
        removeImageIcon.setOnClickListener(v -> removeSelectedImage());
        playPauseAudioIcon.setOnClickListener(v -> toggleAudioPlayback());
        removeAudioIcon.setOnClickListener(v -> removeAudioAttachment());
    }

    private void setupTextWatcher() {
        userPrompt.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                updateCardViewVisibility();
                
                // Check for debug command
                String text = s.toString().trim();
                if (text.equalsIgnoreCase("debug:log") || text.equalsIgnoreCase("debug:logs")) {
                    userPrompt.setText("");
                    in.nishantapps.zentithllmai.utils.DebugUtils.openDebugLogs(ChatActivity.this);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void updateCardViewVisibility() {
        String text = userPrompt.getText() != null ? userPrompt.getText().toString().trim() : "";

        if (text.isEmpty()) {
            // No text: hide messageSendCardView, show modelChooseCardView
            messageSendCardView.setVisibility(View.GONE);
            modelChooseCardView.setVisibility(View.VISIBLE);
        } else {
            // Text exists: show messageSendCardView, hide modelChooseCardView
            messageSendCardView.setVisibility(View.VISIBLE);
            modelChooseCardView.setVisibility(View.GONE);
        }
    }

    // ==================== Attachment Expansion ====================

    private void toggleAttachments() {
        if (isAttachmentsExpanded) {
            collapseAttachments();
        } else {
            expandAttachments();
        }
        isAttachmentsExpanded = !isAttachmentsExpanded;
    }

    private void expandAttachments() {
        // Make views visible
        divider.setVisibility(View.VISIBLE);
        chooseAttachmentImage.setVisibility(View.VISIBLE);
        recordAttachmentAudio.setVisibility(View.VISIBLE);

        // Set initial state for animation
        divider.setAlpha(0f);
        chooseAttachmentImage.setAlpha(0f);
        recordAttachmentAudio.setAlpha(0f);

        divider.setScaleX(0f);
        chooseAttachmentImage.setScaleX(0f);
        recordAttachmentAudio.setScaleX(0f);

        // Animate icon rotation
        attachmentsIcon.animate()
                .rotation(45f)
                .setDuration(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate divider
        divider.animate()
                .alpha(1f)
                .scaleX(1f)
                .setDuration(200)
                .setStartDelay(100)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate image icon
        chooseAttachmentImage.animate()
                .alpha(1f)
                .scaleX(1f)
                .setDuration(200)
                .setStartDelay(150)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate audio icon
        recordAttachmentAudio.animate()
                .alpha(1f)
                .scaleX(1f)
                .setDuration(200)
                .setStartDelay(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void collapseAttachments() {
        // Animate icon rotation back
        attachmentsIcon.animate()
                .rotation(0f)
                .setDuration(300)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate audio icon out
        recordAttachmentAudio.animate()
                .alpha(0f)
                .scaleX(0f)
                .setDuration(150)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate image icon out
        chooseAttachmentImage.animate()
                .alpha(0f)
                .scaleX(0f)
                .setDuration(150)
                .setStartDelay(50)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Animate divider out
        divider.animate()
                .alpha(0f)
                .scaleX(0f)
                .setDuration(150)
                .setStartDelay(100)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    // Hide views after animation
                    divider.setVisibility(View.GONE);
                    chooseAttachmentImage.setVisibility(View.GONE);
                    recordAttachmentAudio.setVisibility(View.GONE);
                })
                .start();
    }

    // ==================== Image Picker ====================

    private void openImagePicker() {
        if (checkStoragePermission()) {
            Intent intent = new Intent(Intent.ACTION_PICK);
            intent.setDataAndType(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, "image/*");
            imagePickerLauncher.launch(intent);
            collapseAttachments(); // Collapse attachments after selection
        } else {
            requestStoragePermission();
        }
    }

    private boolean checkStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_MEDIA_IMAGES)
                    == PackageManager.PERMISSION_GRANTED;
        } else {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.READ_EXTERNAL_STORAGE)
                    == PackageManager.PERMISSION_GRANTED;
        }
    }

    private void requestStoragePermission() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.TIRAMISU) {
            requestPermissionLauncher.launch(Manifest.permission.READ_MEDIA_IMAGES);
        } else {
            requestPermissionLauncher.launch(Manifest.permission.READ_EXTERNAL_STORAGE);
        }
    }

    private void displaySelectedImage() {
        if (selectedImageUri != null && attachmentsPreviewContainer != null) {
            selectedImagePreview.setImageURI(selectedImageUri);
            imagePreviewCard.setVisibility(View.VISIBLE);
            attachmentsPreviewContainer.setVisibility(View.VISIBLE);

            // Animate the preview appearing
            imagePreviewCard.setAlpha(0f);
            imagePreviewCard.setScaleX(0.8f);
            imagePreviewCard.setScaleY(0.8f);
            imagePreviewCard.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .start();
        }
    }

    private void removeSelectedImage() {
        if (imagePreviewCard != null) {
            imagePreviewCard.animate()
                    .alpha(0f)
                    .scaleX(0.8f)
                    .scaleY(0.8f)
                    .setDuration(200)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .withEndAction(() -> {
                        imagePreviewCard.setVisibility(View.GONE);
                        selectedImageUri = null;
                        selectedImagePreview.setImageDrawable(null);

                        // Hide container if no attachments are visible
                        if (audioPreviewCard.getVisibility() == View.GONE) {
                            attachmentsPreviewContainer.setVisibility(View.GONE);
                        }
                    })
                    .start();
        }
    }

    // ==================== Audio Recording ====================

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
                    showRecordingUI();

                    // Start wave animation
                    audioWaveView.startRecording();

                    // Start timer update
                    updateRecordingTime();

                    // Collapse attachments
                    collapseAttachments();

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
                audioWaveView.stopRecording();

                // Stop timer
                recordingHandler.removeCallbacksAndMessages(null);

                // Hide recording UI with animation
                hideRecordingUI();

                // Show the audio attachment preview
                displayAudioAttachment();

                Toast.makeText(this, "Recording saved", Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                e.printStackTrace();
                Toast.makeText(this, "Failed to stop recording", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showRecordingUI() {
        audioRecordingContainer.setVisibility(View.VISIBLE);
        audioRecordingContainer.setAlpha(0f);
        audioRecordingContainer.setScaleY(0.8f);

        audioRecordingContainer.animate()
                .alpha(1f)
                .scaleY(1f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();
    }

    private void hideRecordingUI() {
        audioRecordingContainer.animate()
                .alpha(0f)
                .scaleY(0.8f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    audioRecordingContainer.setVisibility(View.GONE);
                    recordingTimeText.setText("0:00");
                })
                .start();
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
                        Toast.makeText(ChatActivity.this, "Maximum recording duration reached (30 seconds)", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    int seconds = (int) (elapsedTime / 1000);
                    int minutes = seconds / 60;
                    seconds = seconds % 60;

                    recordingTimeText.setText(String.format(Locale.getDefault(), "%d:%02d", minutes, seconds));

                    // Update waveform based on actual audio input amplitude
                    if (mediaRecorder != null) {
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

    private boolean checkAudioPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestAudioPermission() {
        requestPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO);
    }

<<<<<<< HEAD
    // ==================== Audio Attachment Display and Playback ====================
=======
    // Menu Handler
    private void openMenu() {
        if (drawerLayout != null) {
            drawerLayout.openDrawer(GravityCompat.START);
        }
<<<<<<< HEAD
=======
    }

    private void setupNavigationDrawer() {
        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == R.id.nav_new_chat) {
                    // Start new chat (reload activity for now)
                    Intent intent = new Intent(this, ChatActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                } else if (id == R.id.nav_settings) {
                    startActivity(new Intent(this, SettingsActivity.class));
                } else if (id == R.id.nav_logs) {
                    startActivity(new Intent(this, LogsActivity.class));
                } else if (id == R.id.nav_theme) {
                    startActivity(new Intent(this, ThemeActivity.class));
                } else if (id == R.id.nav_language) {
                    startActivity(new Intent(this, LanguageSelectionActivity.class));
                } else if (id == R.id.nav_fonts) {
                    startActivity(new Intent(this, FontSelectionActivity.class));
                }

                if (drawerLayout != null) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                }
                return true;
            });
        }
>>>>>>> a281e750a969bc8369674b285befb7903c64951b
    }

    private void setupNavigationDrawer() {
        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(item -> {
                int id = item.getItemId();

                if (id == R.id.nav_new_chat) {
                    // Start new chat (reload activity for now)
                    Intent intent = new Intent(this, ChatActivity.class);
                    intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                } else if (id == R.id.nav_settings) {
                    startActivity(new Intent(this, SettingsActivity.class));
                } else if (id == R.id.nav_logs) {
                    startActivity(new Intent(this, LogsActivity.class));
                } else if (id == R.id.nav_theme) {
                    startActivity(new Intent(this, ThemeActivity.class));
                } else if (id == R.id.nav_language) {
                    startActivity(new Intent(this, LanguageSelectionActivity.class));
                } else if (id == R.id.nav_fonts) {
                    startActivity(new Intent(this, FontSelectionActivity.class));
                }

                if (drawerLayout != null) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                }
                return true;
            });
        }
    }
>>>>>>> a281e750a969bc8369674b285befb7903c64951b

    private void displayAudioAttachment() {
        if (audioFilePath != null && attachmentsPreviewContainer != null) {
            audioPreviewCard.setVisibility(View.VISIBLE);
            attachmentsPreviewContainer.setVisibility(View.VISIBLE);

            // Initialize the audio duration
            initializeAudioDuration();

            // Animate the preview appearing
            audioPreviewCard.setAlpha(0f);
            audioPreviewCard.setScaleX(0.8f);
            audioPreviewCard.setScaleY(0.8f);
            audioPreviewCard.animate()
                    .alpha(1f)
                    .scaleX(1f)
                    .scaleY(1f)
                    .setDuration(200)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .start();
        }
    }

    private void initializeAudioDuration() {
        if (audioFilePath != null) {
            try {
                MediaPlayer tempPlayer = new MediaPlayer();
                tempPlayer.setDataSource(audioFilePath);
                tempPlayer.prepare();
                int duration = tempPlayer.getDuration();
                tempPlayer.release();

                int totalSeconds = duration / 1000;
                int minutes = totalSeconds / 60;
                int seconds = totalSeconds % 60;
                audioPlaybackTimeText.setText(String.format(Locale.getDefault(), "0:00 / %d:%02d", minutes, seconds));
            } catch (Exception e) {
                e.printStackTrace();
                audioPlaybackTimeText.setText("0:00 / 0:00");
            }
        }
    }

    private void toggleAudioPlayback() {
        if (audioFilePath == null) {
            return;
        }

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
                    playPauseAudioIcon.setImageResource(R.drawable.baseline_play_arrow_24);
                    playbackHandler.removeCallbacksAndMessages(null);
                    updatePlaybackTime();
                });
            }

            mediaPlayer.start();
            isPlaying = true;
            playPauseAudioIcon.setImageResource(R.drawable.baseline_pause_24);
            updatePlaybackTime();

        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(this, "Failed to play audio", Toast.LENGTH_SHORT).show();
        }
    }

    private void pauseAudioPlayback() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            isPlaying = false;
            playPauseAudioIcon.setImageResource(R.drawable.baseline_play_arrow_24);
            playbackHandler.removeCallbacksAndMessages(null);
        }
    }

    private void updatePlaybackTime() {
        playbackHandler.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (mediaPlayer != null && isPlaying) {
                    int currentPosition = mediaPlayer.getCurrentPosition();
                    int duration = mediaPlayer.getDuration();

                    int currentSeconds = currentPosition / 1000;
                    int currentMinutes = currentSeconds / 60;
                    currentSeconds = currentSeconds % 60;

                    int totalSeconds = duration / 1000;
                    int totalMinutes = totalSeconds / 60;
                    totalSeconds = totalSeconds % 60;

                    audioPlaybackTimeText.setText(String.format(Locale.getDefault(),
                            "%d:%02d / %d:%02d", currentMinutes, currentSeconds, totalMinutes, totalSeconds));

                    playbackHandler.postDelayed(this, 100);
                }
            }
        }, 100);
    }

    private void removeAudioAttachment() {
        // Stop playback if playing
        if (mediaPlayer != null) {
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.stop();
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
        isPlaying = false;
        playbackHandler.removeCallbacksAndMessages(null);

        // Animate removal
        audioPreviewCard.animate()
                .alpha(0f)
                .scaleX(0.8f)
                .scaleY(0.8f)
                .setDuration(200)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .withEndAction(() -> {
                    audioPreviewCard.setVisibility(View.GONE);

                    // Delete the audio file
                    if (audioFilePath != null) {
                        File audioFile = new File(audioFilePath);
                        if (audioFile.exists()) {
                            audioFile.delete();
                        }
                        audioFilePath = null;
                    }

                    // Reset UI
                    playPauseAudioIcon.setImageResource(R.drawable.baseline_play_arrow_24);
                    audioPlaybackTimeText.setText("0:00 / 0:00");

                    // Hide container if no attachments are visible
                    if (imagePreviewCard.getVisibility() == View.GONE) {
                        attachmentsPreviewContainer.setVisibility(View.GONE);
                    }
                })
                .start();
    }

    // ==================== Navigation Drawer ====================

    /**
     * Opens the navigation drawer
     */
    private void openMenu() {
        if (drawerLayout != null) {
            loadChatHistory();
            drawerLayout.openDrawer(findViewById(R.id.nav_drawer));
        }
    }

    /**
     * Sets up the chat history drawer
     */
    private void setupChatHistoryDrawer() {
        // Setup RecyclerView
        chatsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        chatHistoryAdapter = new ChatHistoryAdapter(this, chatItems);
        chatsRecyclerView.setAdapter(chatHistoryAdapter);

        // Set up adapter listeners
        chatHistoryAdapter.setOnChatClickListener(chatItem -> {
            // Load selected chat
            loadChatFromFile(chatItem.getChatId());
            // Close drawer
            if (drawerLayout != null) {
                drawerLayout.closeDrawers();
            }
        });

        chatHistoryAdapter.setOnChatDeleteListener(chatItem -> {
            // Show delete confirmation
            new AlertDialog.Builder(this)
                    .setTitle("Delete Chat")
                    .setMessage("Are you sure you want to delete this chat?")
                    .setPositiveButton("Delete", (dialog, which) -> {
                        deleteChatFile(chatItem.getChatId());
                        // Refresh chat list
                        loadChatHistory();
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        });

        // Setup drawer action buttons
        Button newChatBtn = findViewById(R.id.new_chat_drawer_btn);
        Button clearAllChatsBtn = findViewById(R.id.clear_all_chats_btn);

        if (newChatBtn != null) {
            newChatBtn.setOnClickListener(v -> {
                // Close drawer
                if (drawerLayout != null) {
                    drawerLayout.closeDrawers();
                }
                handleNewChat();
            });
        }

        if (clearAllChatsBtn != null) {
            clearAllChatsBtn.setOnClickListener(v -> {
                new AlertDialog.Builder(this)
                        .setTitle("Clear All Chats")
                        .setMessage("Are you sure you want to delete all saved chats? This action cannot be undone.")
                        .setPositiveButton("Delete All", (dialog, which) -> {
                            clearAllChats();
                            // Close drawer
                            if (drawerLayout != null) {
                                drawerLayout.closeDrawers();
                            }
                        })
                        .setNegativeButton("Cancel", null)
                        .show();
            });
        }

        // Load initial chat history
        loadChatHistory();
    }

    /**
     * Loads chat history from ChatManager and updates the drawer
     */
    private void loadChatHistory() {
        chatItems.clear();
        chatItems.addAll(chatManager.loadChatHistory());
        if (chatHistoryAdapter != null) {
            chatHistoryAdapter.notifyDataSetChanged();
        }
    }

    /**
     * Loads a specific chat from file
     */
    private void loadChatFromFile(String chatId) {
        // TODO: Implement chat loading functionality
        currentChatId = chatId;
        Toast.makeText(this, "Loading chat: " + chatId, Toast.LENGTH_SHORT).show();
    }

    /**
     * Deletes a specific chat file
     */
    private void deleteChatFile(String chatId) {
        chatManager.deleteChatFile(chatId);
        Toast.makeText(this, "Chat deleted", Toast.LENGTH_SHORT).show();
        loadChatHistory();
    }

    /**
     * Clears all saved chats
     */
    private void clearAllChats() {
        chatManager.clearAllChats();
        currentChatId = null;
        handleNewChat();
        Toast.makeText(this, "All chats cleared", Toast.LENGTH_SHORT).show();
    }

    /**
     * Handles creating a new chat
     */
    private void handleNewChat() {
        // Clear the input field and any attachments
        if (userPrompt != null) {
            userPrompt.setText("");
        }
        removeSelectedImage();
        removeAudioAttachment();
        currentChatId = null;
        Toast.makeText(this, "New chat started", Toast.LENGTH_SHORT).show();
    }

    private void initChatList() {
        chatRecycleView.setLayoutManager(new LinearLayoutManager(this));
        chatAdapter = new ChatAdapter(this);
        chatRecycleView.setAdapter(chatAdapter);
    }

    private void updateCardViewBottomGap() {
        CardView inputCard = findViewById(R.id.cardView4);
        if (inputCard != null) {
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) inputCard.getLayoutParams();
            lp.bottomMargin = (int) getResources().getDimension(R.dimen.input_bottom_gap);
            inputCard.setLayoutParams(lp);
        }
    }

    /**
     * Hides welcome screen views and repositions input card to bottom on first message
     */
    private void hideFirstMessageViews() {
        // Hide the views with animation
        if (imageView16 != null) {
            imageView16.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> imageView16.setVisibility(View.GONE))
                    .start();
        }

        if (textView18 != null) {
            textView18.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> textView18.setVisibility(View.GONE))
                    .start();
        }

        if (textView21 != null) {
            textView21.animate()
                    .alpha(0f)
                    .setDuration(300)
                    .withEndAction(() -> textView21.setVisibility(View.GONE))
                    .start();
        }

        // Reposition cardView4 to bottom by removing top constraint and setting it to parent bottom
        if (cardView4 != null) {
            // Animate removal of margins
            ViewGroup.LayoutParams params = cardView4.getLayoutParams();
            if (params instanceof androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) {
                androidx.constraintlayout.widget.ConstraintLayout.LayoutParams clp =
                        (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) params;
                
                // Animate margin reduction to 0
                final int initialMargin = clp.bottomMargin;
                final int initialLeftRightMargin = clp.leftMargin;
                android.animation.ValueAnimator marginAnimator = android.animation.ValueAnimator.ofInt(initialMargin, 0);
                marginAnimator.setDuration(300);
                marginAnimator.addUpdateListener(animation -> {
                    int animatedValue = (int) animation.getAnimatedValue();
                    clp.bottomMargin = animatedValue;
                    clp.topMargin = 0;
                    clp.leftMargin = (int) (initialLeftRightMargin * (animatedValue / (float) initialMargin));
                    clp.rightMargin = (int) (initialLeftRightMargin * (animatedValue / (float) initialMargin));
                    cardView4.setLayoutParams(clp);
                });
                
                // Animate corner radius to only top corners
                android.animation.ValueAnimator radiusAnimator = android.animation.ValueAnimator.ofFloat(cardView4.getRadius(), 0f);
                radiusAnimator.setDuration(300);
                radiusAnimator.addUpdateListener(animation -> {
                    float animatedRadius = (float) animation.getAnimatedValue();
                    cardView4.setRadius(animatedRadius);
                });
                radiusAnimator.addListener(new android.animation.AnimatorListenerAdapter() {
                    @Override
                    public void onAnimationEnd(android.animation.Animator animation) {
                        // Set only top corners rounded (10dp = original corner radius)
                        cardView4.setRadius(0);
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP) {
                            float topRadius = 10 * getResources().getDisplayMetrics().density; // 10dp in pixels
                            cardView4.setOutlineProvider(new android.view.ViewOutlineProvider() {
                                @Override
                                public void getOutline(android.view.View view, android.graphics.Outline outline) {
                                    outline.setRoundRect(0, 0, view.getWidth(), view.getHeight() + (int) topRadius, topRadius);
                                }
                            });
                            cardView4.setClipToOutline(true);
                        }
                    }
                });
                
                // Remove top constraint
                clp.topToTop = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.UNSET;
                clp.bottomToBottom = androidx.constraintlayout.widget.ConstraintLayout.LayoutParams.PARENT_ID;
                
                // Start animations
                marginAnimator.start();
                radiusAnimator.start();
            }
        }
    }

    // ==================== Lifecycle Methods ====================

    /**
     * Performs haptic feedback with unique patterns based on the letters in the word
     */
    private void performWordHaptic(String word) {
        if (vibrator == null || !vibrator.hasVibrator() || word.isEmpty()) {
            return;
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            // Generate vibration pattern based on word letters
            // Convert word to lowercase for consistency
            String lowerWord = word.toLowerCase();
            
            // Calculate base characteristics from all letters
            int totalValue = 0;
            for (char c : lowerWord.toCharArray()) {
                if (Character.isLetter(c)) {
                    totalValue += (c - 'a' + 1); // a=1, b=2, ... z=26
                }
            }
            
            // Calculate duration (3-8ms - softer and shorter)
            int duration = 3 + (totalValue % 6);
            
            // Calculate amplitude (20-60 - much softer)
            int amplitude = 20 + ((totalValue * 2) % 41);
            
            // For words longer than 3 characters, create a pattern based on each letter
            if (lowerWord.length() > 3) {
                // Create waveform pattern
                int patternLength = Math.min(lowerWord.length(), 6); // Max 6 pulses
                long[] timings = new long[patternLength * 2];
                int[] amplitudes = new int[patternLength * 2];
                
                for (int i = 0; i < patternLength; i++) {
                    char c = lowerWord.charAt(i);
                    int charValue = Character.isLetter(c) ? (c - 'a' + 1) : 13;
                    
                    // Pause duration based on character
                    timings[i * 2] = (i == 0) ? 0 : (1 + (charValue % 3));
                    // Vibration duration based on character (2-6ms - very soft)
                    timings[i * 2 + 1] = 2 + (charValue % 5);
                    
                    // Pause amplitude (always 0)
                    amplitudes[i * 2] = 0;
                    // Vibration amplitude based on character (20-60 - soft)
                    amplitudes[i * 2 + 1] = 20 + ((charValue * 2) % 41);
                }
                
                VibrationEffect effect = VibrationEffect.createWaveform(timings, amplitudes, -1);
                vibrator.vibrate(effect);
            } else {
                // For short words, single pulse with calculated characteristics
                VibrationEffect effect = VibrationEffect.createOneShot(duration, amplitude);
                vibrator.vibrate(effect);
            }
        } else {
            // Fallback for older devices
            String lowerWord = word.toLowerCase();
            int totalValue = 0;
            for (char c : lowerWord.toCharArray()) {
                if (Character.isLetter(c)) {
                    totalValue += (c - 'a' + 1);
                }
            }
            
            // Duration between 3-8ms (softer)
            long duration = 3 + (totalValue % 6);
            vibrator.vibrate(duration);
        }
    }

    // ==================== Lifecycle Methods ====================

    @Override
    protected void onPause() {
        super.onPause();
        // Stop recording if active when app goes to background
        if (isRecording) {
            stopAudioRecording();
        }
        // Stop playback if active
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            pauseAudioPlayback();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        // Cleanup recording resources
        if (mediaRecorder != null) {
            try {
                if (isRecording) {
                    mediaRecorder.stop();
                }
                mediaRecorder.release();
            } catch (Exception e) {
                e.printStackTrace();
            }
            mediaRecorder = null;
        }
        recordingHandler.removeCallbacksAndMessages(null);

        // Cleanup playback resources
        if (mediaPlayer != null) {
            try {
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.stop();
                }
                mediaPlayer.release();
            } catch (Exception e) {
                e.printStackTrace();
            }
            mediaPlayer = null;
        }
        playbackHandler.removeCallbacksAndMessages(null);
    }
}

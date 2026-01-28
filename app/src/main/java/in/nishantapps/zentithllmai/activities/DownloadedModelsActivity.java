package in.nishantapps.zentithllmai.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RotateDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.play.core.splitinstall.SplitInstallManager;
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory;
import com.google.android.play.core.splitinstall.SplitInstallRequest;
import com.google.android.play.core.splitinstall.SplitInstallSessionState;
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener;
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Executors;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.DownloadedModelsAdapter;
import in.nishantapps.zentithllmai.models.ModelSpec;
import in.nishantapps.zentithllmai.storage.ModelListCache;
import in.nishantapps.zentithllmai.storage.ModelStorage;
import in.nishantapps.zentithllmai.utils.DownloadedModelsManager;
import in.nishantapps.zentithllmai.utils.SecurityUtils;

public class DownloadedModelsActivity extends AppCompatActivity {

    // ---- Dynamic Feature ----
    private static final String LLAMA_MODULE = "llama_feature";
    private static final String CHAT_ACTIVITY =
            "in.nishantapps.llama_feature.activities.LlamaChatActivity";

    private SplitInstallManager splitInstallManager;
    private SplitInstallStateUpdatedListener splitListener;
    private int splitSessionId = 0;
    private boolean installInProgress = false;

    private ActivityResultLauncher<Intent> exportLauncher;
    private ModelSpec modelToExport;

    // ---- UI ----
    private FloatingActionButton fabMain, fabDownload, fabRefresh;
    private TextView fabDownloadLabel, fabRefreshLabel;
    private View fabOverlay;
    private boolean isFabMenuOpen = false;
    private Drawable originalFabIcon;

    private DownloadedModelsAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_downloaded_models);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        exportLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                        Uri uri = result.getData().getData();
                        if (uri != null && modelToExport != null) {
                            performExport(modelToExport, uri);
                        }
                    }
                }
        );

        handleIncomingIntent(getIntent());

        splitInstallManager = SplitInstallManagerFactory.create(this);

        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<ModelSpec> models = ModelStorage.getDownloadedModels(this);

        adapter = new DownloadedModelsAdapter(models, this::handleModelClick, this::handleModelLongClick);
        recyclerView.setAdapter(adapter);

        initializeFabMenu();
    }

    // ----------------------------------------------------
    // Dynamic Feature handling
    // ----------------------------------------------------

    private void handleModelClick(ModelSpec model) {
        if (splitInstallManager.getInstalledModules().contains(LLAMA_MODULE)) {
            openChat(model);
        } else {
            new AlertDialog.Builder(this)
                    .setTitle("Install Feature")
                    .setMessage("LLM feature module is not installed. Install now?")
                    .setPositiveButton("Install", (d, w) -> {
                        SplitInstallRequest request = SplitInstallRequest.newBuilder().addModule(LLAMA_MODULE).build();
                        splitInstallManager.startInstall(request)
                                .addOnSuccessListener(id -> Toast.makeText(this, "Installing...", Toast.LENGTH_SHORT).show())
                                .addOnFailureListener(e -> Toast.makeText(this, "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
                    })
                    .setNegativeButton("Cancel", null)
                    .show();
        }
    }

    private void handleModelLongClick(ModelSpec model) {
        new AlertDialog.Builder(this)
                .setTitle("Model Options")
                .setItems(new String[]{"Export Model"}, (dialog, which) -> {
                    if (which == 0) {
                        modelToExport = model;
                        Intent intent = new Intent(Intent.ACTION_CREATE_DOCUMENT);
                        intent.addCategory(Intent.CATEGORY_OPENABLE);
                        intent.setType("application/octet-stream");
                        intent.putExtra(Intent.EXTRA_TITLE, new File(model.localPath).getName());
                        exportLauncher.launch(intent);
                    }
                })
                .show();
    }

    private void performExport(ModelSpec model, Uri destUri) {
        Toast.makeText(this, "Exporting...", Toast.LENGTH_SHORT).show();
        Executors.newSingleThreadExecutor().execute(() -> {
            try (InputStream in = new FileInputStream(new File(model.localPath));
                 OutputStream out = getContentResolver().openOutputStream(destUri)) {
                byte[] buffer = new byte[8192];
                int len;
                while ((len = in.read(buffer)) > 0) {
                    out.write(buffer, 0, len);
                }
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(this, "Export complete", Toast.LENGTH_SHORT).show());
            } catch (Exception e) {
                Log.e("Export", "Failed", e);
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(this, "Export failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void handleIncomingIntent(Intent intent) {
        if ((Intent.ACTION_VIEW.equals(intent.getAction()) || Intent.ACTION_SEND.equals(intent.getAction())) && intent.getData() != null) {
            importModelFromUri(intent.getData());
        }
    }

    private void importModelFromUri(Uri uri) {
        new AlertDialog.Builder(this)
                .setTitle("Import Model")
                .setMessage("Do you want to import this file as a model?")
                .setPositiveButton("Import", (d, w) -> startImport(uri))
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void startImport(Uri uri) {
        Toast.makeText(this, "Importing...", Toast.LENGTH_SHORT).show();
        Executors.newSingleThreadExecutor().execute(() -> {
            try {
                String fileName = "imported_model.gguf";
                try (Cursor cursor = getContentResolver().query(uri, null, null, null, null)) {
                    if (cursor != null && cursor.moveToFirst()) {
                        int nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                        if (nameIndex != -1) fileName = cursor.getString(nameIndex);
                    }
                }

                // SECURITY: Sanitize filename to prevent path traversal
                fileName = SecurityUtils.sanitizeFilename(fileName);

                File destDir = new File(getFilesDir(), "models");
                if (!destDir.exists()) destDir.mkdirs();
                File destFile = new File(destDir, fileName);

                // SECURITY: Validate destination is within models directory
                try {
                    SecurityUtils.validateFileDestination(destDir, destFile);
                } catch (java.io.IOException e) {
                    throw new SecurityException("Failed to validate file path: " + e.getMessage());
                }

                try (InputStream in = getContentResolver().openInputStream(uri);
                     OutputStream out = new FileOutputStream(destFile)) {
                    byte[] buffer = new byte[8192];
                    int len;
                    while ((len = in.read(buffer)) > 0) {
                        out.write(buffer, 0, len);
                    }
                }

                DownloadedModelsManager manager = new DownloadedModelsManager(this);
                DownloadedModelsManager.ModelInfo info = new DownloadedModelsManager.ModelInfo();
                info.modelId = fileName;
                info.repo = "Imported";
                info.filePath = destFile.getAbsolutePath();
                info.fileSize = destFile.length();
                info.format = fileName.endsWith(".task") ? "task" : "gguf";
                info.displayName = fileName;
                info.quantization = "unknown";
                manager.addOrUpdateModel(info);

                new Handler(Looper.getMainLooper()).post(() -> {
                    Toast.makeText(this, "Import successful", Toast.LENGTH_SHORT).show();
                    refreshModelList();
                });

            } catch (Exception e) {
                Log.e("Import", "Failed", e);
                new Handler(Looper.getMainLooper()).post(() -> Toast.makeText(this, "Import failed: " + e.getMessage(), Toast.LENGTH_SHORT).show());
            }
        });
    }

    private void openChat(ModelSpec model) {
        Intent intent = new Intent();
        intent.setClassName(getPackageName(), CHAT_ACTIVITY);
        intent.putExtra("model_id", model.modelId);
        intent.putExtra("model_name",
                model.displayName != null ? model.displayName : model.modelId);
        intent.putExtra("model_local_path", model.localPath);
        startActivity(intent);
    }

    // ----------------------------------------------------
    // FAB UI (unchanged logic, just cleaned)
    // ----------------------------------------------------

    private void initializeFabMenu() {
        fabMain = findViewById(R.id.fab_main);
        fabDownload = findViewById(R.id.fab_download);
        fabRefresh = findViewById(R.id.fab_refresh);
        fabDownloadLabel = findViewById(R.id.fab_download_label);
        fabRefreshLabel = findViewById(R.id.fab_refresh_label);
        fabOverlay = findViewById(R.id.fab_overlay);

        originalFabIcon = fabMain.getDrawable();

        fabMain.setOnClickListener(v -> toggleFabMenu());
        fabOverlay.setOnClickListener(v -> closeFabMenu());

        fabDownload.setOnClickListener(v -> {
            closeFabMenu();
            startActivity(new Intent(this, ModelBrowserActivity.class));
        });

        fabRefresh.setOnClickListener(v -> {
            refreshModelList();
            closeFabMenu();
        });
    }

    private void toggleFabMenu() {
        if (isFabMenuOpen) closeFabMenu();
        else openFabMenu();
    }

    private void openFabMenu() {
        isFabMenuOpen = true;
        fabOverlay.setVisibility(View.VISIBLE);
        fabDownload.setVisibility(View.VISIBLE);
        fabDownloadLabel.setVisibility(View.VISIBLE);
        fabRefresh.setVisibility(View.VISIBLE);
        fabRefreshLabel.setVisibility(View.VISIBLE);

        rotateFabIconForward();
    }

    private void closeFabMenu() {
        isFabMenuOpen = false;
        rotateFabIconBack();
        fabOverlay.setVisibility(View.GONE);
    }

    private void rotateFabIconForward() {
        Drawable rotate = AppCompatResources.getDrawable(this, R.drawable.fab_main_rotate);
        if (rotate == null) return;
        fabMain.setImageDrawable(rotate);
        ObjectAnimator.ofInt(rotate, "level", 0, 10000).setDuration(200).start();
    }

    private void rotateFabIconBack() {
        Drawable current = fabMain.getDrawable();
        if (current instanceof RotateDrawable) {
            ObjectAnimator anim =
                    ObjectAnimator.ofInt(current, "level", 10000, 0);
            anim.setDuration(200);
            anim.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    fabMain.setImageDrawable(originalFabIcon);
                }
            });
            anim.start();
        } else {
            fabMain.setImageDrawable(originalFabIcon);
        }
    }

    private void refreshModelList() {
        new ModelListCache(this).clearCache();
        List<ModelSpec> models = ModelStorage.getDownloadedModels(this);
        adapter = new DownloadedModelsAdapter(models, this::handleModelClick, this::handleModelLongClick);
        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setAdapter(adapter);
    }
}

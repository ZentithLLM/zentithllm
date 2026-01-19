package in.nishantapps.zentithllmai.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.RotateDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.content.res.AppCompatResources;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.play.core.splitinstall.SplitInstallManager;
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory;
import com.google.android.play.core.splitinstall.SplitInstallRequest;
import com.google.android.play.core.splitinstall.SplitInstallSessionState;
import com.google.android.play.core.splitinstall.SplitInstallStateUpdatedListener;
import com.google.android.play.core.splitinstall.model.SplitInstallSessionStatus;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.DownloadedModelsAdapter;
import in.nishantapps.zentithllmai.models.ModelSpec;
import in.nishantapps.zentithllmai.storage.ModelListCache;
import in.nishantapps.zentithllmai.storage.ModelStorage;

public class DownloadedModelsActivity extends AppCompatActivity {

    // ---- Dynamic Feature ----
    private static final String LLAMA_MODULE = "llama_feature";
    private static final String CHAT_ACTIVITY =
            "in.nishantapps.llama_feature.activities.LlamaChatActivity";

    private SplitInstallManager splitInstallManager;
    private SplitInstallStateUpdatedListener splitListener;
    private int splitSessionId = 0;
    private boolean installInProgress = false;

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

        splitInstallManager = SplitInstallManagerFactory.create(this);

        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<ModelSpec> models = ModelStorage.getDownloadedModels(this);

        adapter = new DownloadedModelsAdapter(models, this::handleModelClick);
        recyclerView.setAdapter(adapter);

        initializeFabMenu();
    }

    // ----------------------------------------------------
    // Dynamic Feature handling
    // ----------------------------------------------------

    private void handleModelClick(ModelSpec model) {

        if (splitInstallManager.getInstalledModules().contains(LLAMA_MODULE)) {
            openChat(model);
            return;
        }

        if (installInProgress) {
            Toast.makeText(this,
                    "Downloading chat feature…",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        installInProgress = true;

        Toast.makeText(this,
                "Downloading chat feature…",
                Toast.LENGTH_SHORT).show();

        SplitInstallRequest request =
                SplitInstallRequest.newBuilder()
                        .addModule(LLAMA_MODULE)
                        .build();

        splitListener = state -> onSplitStateUpdate(state, model);

        splitInstallManager.registerListener(splitListener);

        splitInstallManager.startInstall(request)
                .addOnSuccessListener(id -> splitSessionId = id)
                .addOnFailureListener(e -> {
                    cleanupSplitListener();
                    Toast.makeText(this,
                            "Install failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }

    private void onSplitStateUpdate(
            @NonNull SplitInstallSessionState state,
            ModelSpec model
    ) {
        if (state.sessionId() != splitSessionId) return;
        if (!state.moduleNames().contains(LLAMA_MODULE)) return;
        Log.i("DFM", "State update: " + state.status());
        switch (state.status()) {

            case SplitInstallSessionStatus.DOWNLOADING:
                Log.d("DFM", "Downloading "
                        + state.bytesDownloaded() + "/"
                        + state.totalBytesToDownload());
                break;

            case SplitInstallSessionStatus.INSTALLED:
                Toast.makeText(this,
                        "Feature installed",
                        Toast.LENGTH_SHORT).show();
                cleanupSplitListener();
                // Add a small delay to ensure the module is fully loaded into ClassLoader
                new Handler(Looper.getMainLooper()).postDelayed(
                        () -> openChat(model),
                        500
                );
                break;

            case SplitInstallSessionStatus.FAILED:
                cleanupSplitListener();
                Toast.makeText(this,
                        "Feature install failed: " + state.errorCode(),
                        Toast.LENGTH_LONG).show();
                break;
        }
    }

    private void cleanupSplitListener() {
        if (splitListener != null) {
            splitInstallManager.unregisterListener(splitListener);
            splitListener = null;
        }
        installInProgress = false;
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
        Toast.makeText(this, "Models refreshed", Toast.LENGTH_SHORT).show();
    }
}

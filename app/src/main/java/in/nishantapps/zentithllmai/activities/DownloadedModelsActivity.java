package in.nishantapps.zentithllmai.activities;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.Animation;
import android.view.animation.AnimationUtils;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.floatingactionbutton.FloatingActionButton;

import android.graphics.drawable.Drawable;
import android.graphics.drawable.RotateDrawable;
import androidx.appcompat.content.res.AppCompatResources;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.DownloadedModelsAdapter;
import in.nishantapps.zentithllmai.models.ModelSpec;
import in.nishantapps.zentithllmai.storage.ModelStorage;

public class DownloadedModelsActivity extends AppCompatActivity {

    private FloatingActionButton fabMain, fabDownload, fabRefresh;
    private TextView fabDownloadLabel, fabRefreshLabel;
    private View fabOverlay;
    private boolean isFabMenuOpen = false;
    private DownloadedModelsAdapter adapter;
    private Drawable originalFabIcon;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_downloaded_models);

        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        // Load models from the file system
        List<ModelSpec> models = ModelStorage.getAvailableModels(this);
        adapter = new DownloadedModelsAdapter(models, model -> {
            String name = model.displayName != null ? model.displayName : model.modelId;
            Toast.makeText(this, "Selected " + name, Toast.LENGTH_SHORT).show();
        });
        recyclerView.setAdapter(adapter);
        
        // Calculate file sizes in the background and update UI as they complete
        in.nishantapps.zentithllmai.utils.ModelFileSizeCalculator.calculateFileSizesAsync(models,
                (modelSpec, fileSizeBytes) -> {
                    // Notify adapter that this model's data has changed
                    int position = models.indexOf(modelSpec);
                    if (position >= 0) {
                        adapter.notifyItemChanged(position);
                    }
                });

        initializeFabMenu();
    }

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
            // Navigate to model download screen
            Intent intent = new Intent(this, ModelDownloadActivity.class);
            startActivity(intent);
        });

        fabRefresh.setOnClickListener(v -> {
            refreshModelList();
            closeFabMenu();
        });
    }

    private void toggleFabMenu() {
        if (isFabMenuOpen) {
            closeFabMenu();
        } else {
            openFabMenu();
        }
    }

    private void openFabMenu() {
        isFabMenuOpen = true;
        fabOverlay.setVisibility(View.VISIBLE);
        fabDownload.setVisibility(View.VISIBLE);
        fabDownloadLabel.setVisibility(View.VISIBLE);
        fabRefresh.setVisibility(View.VISIBLE);
        fabRefreshLabel.setVisibility(View.VISIBLE);

        rotateFabIconForward();
        fabDownload.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_1)).alpha(1f).setDuration(200).start();
        fabDownloadLabel.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_1)).alpha(1f).setDuration(200).start();
        fabRefresh.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_2)).alpha(1f).setDuration(200).start();
        fabRefreshLabel.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_2)).alpha(1f).setDuration(200).start();
    }

    private void closeFabMenu() {
        isFabMenuOpen = false;
        rotateFabIconBack();

        fabDownload.animate().translationY(0f).alpha(0f).setDuration(200).withEndAction(() -> 
            fabDownload.setVisibility(View.GONE)
        ).start();
        fabDownloadLabel.animate().translationY(0f).alpha(0f).setDuration(200).withEndAction(() -> 
            fabDownloadLabel.setVisibility(View.GONE)
        ).start();
        fabRefresh.animate().translationY(0f).alpha(0f).setDuration(200).withEndAction(() -> 
            fabRefresh.setVisibility(View.GONE)
        ).start();
        fabRefreshLabel.animate().translationY(0f).alpha(0f).setDuration(200).withEndAction(() -> 
            fabRefreshLabel.setVisibility(View.GONE)
        ).start();

        fabOverlay.setVisibility(View.GONE);
    }

    private void rotateFabIconForward() {
        Drawable rotateDrawable = AppCompatResources.getDrawable(this, R.drawable.fab_main_rotate);
        if (rotateDrawable == null) return;
        fabMain.setImageDrawable(rotateDrawable);
        ObjectAnimator animator = ObjectAnimator.ofInt(rotateDrawable, "level", 0, 10000);
        animator.setDuration(200);
        animator.start();
    }

    private void rotateFabIconBack() {
        Drawable current = fabMain.getDrawable();
        if (current instanceof RotateDrawable) {
            ObjectAnimator animator = ObjectAnimator.ofInt(current, "level", 10000, 0);
            animator.setDuration(200);
            animator.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    if (originalFabIcon != null) {
                        fabMain.setImageDrawable(originalFabIcon);
                    }
                }
            });
            animator.start();
        } else {
            if (originalFabIcon != null) {
                fabMain.setImageDrawable(originalFabIcon);
            }
        }
    }

    private void refreshModelList() {
        List<ModelSpec> models = ModelStorage.getAvailableModels(this);
        adapter = new DownloadedModelsAdapter(models, model -> {
            String name = model.displayName != null ? model.displayName : model.modelId;
            Toast.makeText(this, "Selected " + name, Toast.LENGTH_SHORT).show();
        });
        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setAdapter(adapter);
        
        // Calculate file sizes in the background
        in.nishantapps.zentithllmai.utils.ModelFileSizeCalculator.calculateFileSizesAsync(models,
                (modelSpec, fileSizeBytes) -> {
                    int position = models.indexOf(modelSpec);
                    if (position >= 0) {
                        adapter.notifyItemChanged(position);
                    }
                });
        
        Toast.makeText(this, "Models refreshed", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onBackPressed() {
        if (isFabMenuOpen) {
            closeFabMenu();
        } else {
            super.onBackPressed();
        }
    }
}

package in.nishantapps.zentithllmai.activities;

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

import com.google.android.material.floatingactionbutton.FloatingActionButton;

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

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_downloaded_models);

        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<ModelSpec> models = ModelStorage.getAvailableModels();
        adapter = new DownloadedModelsAdapter(models, model -> {
            String name = model.displayName != null ? model.displayName : model.modelId;
            Toast.makeText(this, "Selected " + name, Toast.LENGTH_SHORT).show();
        });
        recyclerView.setAdapter(adapter);

        initializeFabMenu();
    }

    private void initializeFabMenu() {
        fabMain = findViewById(R.id.fab_main);
        fabDownload = findViewById(R.id.fab_download);
        fabRefresh = findViewById(R.id.fab_refresh);
        fabDownloadLabel = findViewById(R.id.fab_download_label);
        fabRefreshLabel = findViewById(R.id.fab_refresh_label);
        fabOverlay = findViewById(R.id.fab_overlay);

        fabMain.setOnClickListener(v -> toggleFabMenu());
        fabOverlay.setOnClickListener(v -> closeFabMenu());

        fabDownload.setOnClickListener(v -> {
            Toast.makeText(this, "Download Model", Toast.LENGTH_SHORT).show();
            closeFabMenu();
            // TODO: Navigate to model download screen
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

        fabMain.animate().rotation(45f).setDuration(200).start();
        fabDownload.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_1)).alpha(1f).setDuration(200).start();
        fabDownloadLabel.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_1)).alpha(1f).setDuration(200).start();
        fabRefresh.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_2)).alpha(1f).setDuration(200).start();
        fabRefreshLabel.animate().translationY(-getResources().getDimension(R.dimen.fab_margin_2)).alpha(1f).setDuration(200).start();
    }

    private void closeFabMenu() {
        isFabMenuOpen = false;
        fabMain.animate().rotation(0f).setDuration(200).start();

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

    private void refreshModelList() {
        List<ModelSpec> models = ModelStorage.getAvailableModels();
        adapter = new DownloadedModelsAdapter(models, model -> {
            String name = model.displayName != null ? model.displayName : model.modelId;
            Toast.makeText(this, "Selected " + name, Toast.LENGTH_SHORT).show();
        });
        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setAdapter(adapter);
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

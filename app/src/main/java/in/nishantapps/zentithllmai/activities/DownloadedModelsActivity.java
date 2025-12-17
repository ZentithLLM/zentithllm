package in.nishantapps.zentithllmai.activities;

import android.os.Bundle;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.DownloadedModelsAdapter;
import in.nishantapps.zentithllmai.models.ModelSpec;
import in.nishantapps.zentithllmai.storage.ModelStorage;

public class DownloadedModelsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_downloaded_models);

        RecyclerView recyclerView = findViewById(R.id.downloaded_models_recycler);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));

        List<ModelSpec> models = ModelStorage.getAvailableModels();
        DownloadedModelsAdapter adapter = new DownloadedModelsAdapter(models, model -> {
            String name = model.displayName != null ? model.displayName : model.modelId;
            Toast.makeText(this, "Selected " + name, Toast.LENGTH_SHORT).show();
        });
        recyclerView.setAdapter(adapter);
    }
}

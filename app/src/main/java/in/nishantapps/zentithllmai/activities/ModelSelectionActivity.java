package in.nishantapps.zentithllmai.activities;

import android.content.BroadcastReceiver;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.localbroadcastmanager.content.LocalBroadcastManager;

import com.google.android.material.loadingindicator.LoadingIndicator;
import com.google.firebase.analytics.FirebaseAnalytics;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.gson.Gson;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.ModelAdapter;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.models.Model;

public class ModelSelectionActivity extends AppCompatActivity {

    RecyclerView recyclerView;
    List<Model> modelList;
    ModelAdapter adapter;
    FirebaseFirestore firestore;

    LoadingIndicator loadingIndicator;

    ProgressBar loadModels;
    TextView errorText;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_model_selection);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        loadModels = findViewById(R.id.loadingModels);
        recyclerView = findViewById(R.id.modelList);
        modelList = new ArrayList<>();
        adapter = new ModelAdapter(this, modelList);
        loadingIndicator = findViewById(R.id.loadingModelsProgression);
        errorText = findViewById(R.id.errorText);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        firestore = FirebaseFirestore.getInstance();
        loadModelsFromFirestore();
        AppLogger.getInstance().log("Loading models from Firestore");
        FirebaseAnalytics mFirebaseAnalytics = FirebaseAnalytics.getInstance(this);
        try {
            loadFromStorage();
            Log.i("ModelSelectionActivity", "Models loaded from storage successfully.");
        } catch (Exception e) {
            AppLogger.getInstance().log("Error loading models from storage: " + e.getMessage());
            Log.e("ModelSelectionActivity", "Error loading models from storage: " + e.getMessage());
            Toast.makeText(ModelSelectionActivity.this, "Error loading models from storage: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }

        IntentFilter filter = new IntentFilter();
        filter.addAction("DOWNLOAD_PROGRESS");
        filter.addAction("DOWNLOAD_COMPLETE");
        LocalBroadcastManager.getInstance(this).registerReceiver(downloadReceiver, filter);
    }

    private void loadModelsFromFirestore() {
        firestore.collection("models")
                .get()
                .addOnSuccessListener(queryDocumentSnapshots -> {
                    for (DocumentSnapshot doc : queryDocumentSnapshots) {
                        try {
                            Model model = doc.toObject(Model.class);
                            if (model != null && model.getModelName() != null && model.getModelDownloadUrl() != null) {
                                if (!containsModel(modelList, model)) {
                                    modelList.add(model);
                                    Log.i("ModelSelectionActivity", "Loaded model from Firestore: " + model.getModelName());
                                } else {
                                    Log.i("ModelSelectionActivity", "Skipped duplicate Firestore model: " + model.getModelName());
                                }
                            } else {
                                Log.e("ModelSelectionActivity", "Invalid or null model from Firestore doc: " + doc.getId());
                            }
                        } catch (Exception ex) {
                            Log.e("ModelSelectionActivity", "Exception while parsing Firestore doc: " + doc.getId() + ", error: " + ex.getMessage());
                        }
                    }
                    try {
                        adapter.notifyDataSetChanged();
                    } catch (Exception e) {
                        Log.e("ModelSelectionActivity", "Error notifying adapter: " + e.getMessage());
                        AppLogger.getInstance().log("Error notifying adapter: " + e.getMessage());
                    }
                    loadingIndicator.setVisibility(View.GONE);
                    loadFromStorage();
                })
                .addOnFailureListener(e -> {
                    errorText.setVisibility(View.VISIBLE);
                    errorText.setText("Error loading models: " + e.getMessage());
                    Log.e("ModelSelectionActivity", "Error loading models from Firestore: " + e.getMessage());
                });
    }

    private void loadFromStorage() {
        loadingIndicator.setVisibility(View.VISIBLE);
        new Thread(() -> {
            List<Model> storageModels = new ArrayList<>();
            File internalFilesDir = getFilesDir();
            File llmsDir = new File(internalFilesDir, "llms");
            if (llmsDir.exists() && llmsDir.isDirectory()) {
                File[] modelDirs = llmsDir.listFiles();
                if (modelDirs != null) {
                    for (File modelDir : modelDirs) {
                        if (modelDir.isDirectory()) {
                            String modelName = modelDir.getName();
                            File[] files = modelDir.listFiles();
                            if (files != null && files.length > 0) {
                                File modelInfoFile = new File(modelDir, "model_info.json");
                                if (modelInfoFile.exists()) {
                                    try {
                                        AppLogger.getInstance().log("Reading model_info.json for model: " + modelName);
                                        String jsonContent = new String(java.nio.file.Files.readAllBytes(modelInfoFile.toPath()));
                                        Log.i("ModelSelectionActivity", "Reading model_info.json: " + jsonContent);
                                        if (jsonContent.trim().isEmpty()) continue;
                                        Gson gson = new Gson();
                                        Model model = gson.fromJson(jsonContent, Model.class);
                                        if(model.getModelName() != "unknown" || model.getModelName() != null) {
                                            storageModels.add(model);
                                        }else{
                                            return;
                                        }

                                        AppLogger.getInstance().log("Loaded model from storage: " + model.getModelName());
                                    } catch (Exception e) {
                                        AppLogger.getInstance().log("Error reading model_info.json: " + e.getMessage());
                                        Log.e("ModelSelectionActivity", "Error reading model_info.json: " + e.getMessage());
                                        Model model = new Model(modelName, "Unknown Company", "Unknown Size", "Unknown Image URL", files[0].getAbsolutePath(), true);
                                        storageModels.add(model);
                                    }
                                } else {
                                    Model model = new Model(modelName, "Unknown Company", "Unknown Size", "Unknown Image URL", files[0].getAbsolutePath(), true);
                                    storageModels.add(model);
                                }
                            }
                        }
                    }
                }
            }

            runOnUiThread(() -> {
                for (Model model : storageModels) {
                    if (!containsModel(modelList, model)) {
                        modelList.add(model);
                        Log.i("ModelSelectionActivity", "Added model from storage: " + model.getModelName());
                    } else {
                        Log.i("ModelSelectionActivity", "Skipped duplicate storage model: " + model.getModelName());
                    }
                }
                loadingIndicator.setVisibility(View.GONE);
                adapter.notifyDataSetChanged();
            });
        }).start();
    }

    private boolean containsModel(List<Model> list, Model model) {
        for (Model m : list) {
            if (m.getModelName() != null && m.getModelName().equalsIgnoreCase(model.getModelName())) {
                return true;
            }
        }
        return false;
    }

    private final BroadcastReceiver downloadReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(android.content.Context context, Intent intent) {
            if ("DOWNLOAD_PROGRESS".equals(intent.getAction())) {
                int progress = intent.getIntExtra("progress", 0);
                for (Model m : modelList) {
                    if (m.getIsDownloading() != null && m.getIsDownloading()) {
                        m.setDownloadProgress(progress);
                        adapter.notifyDataSetChanged();
                        break;
                    }
                }
            } else if ("DOWNLOAD_COMPLETE".equals(intent.getAction())) {
                for (Model m : modelList) {
                    m.setIsDownloading(false);
                    m.setDownloadProgress(0);
                }
                adapter.notifyDataSetChanged();
            }
        }
    };
}

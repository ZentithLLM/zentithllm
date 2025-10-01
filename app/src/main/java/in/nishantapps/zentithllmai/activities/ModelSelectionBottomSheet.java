package in.nishantapps.zentithllmai.activities;

import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import android.content.DialogInterface;

import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.textfield.TextInputEditText;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.ModelSelectionAdapter;
import in.nishantapps.zentithllmai.models.Model;

public class ModelSelectionBottomSheet extends BottomSheetDialogFragment {

    private Context context;
    private List<Model> allModels;
    private List<Model> filteredModels;
    private ModelSelectionAdapter adapter;
    private OnModelSelectedListener listener;
    private String currentModelName;
    private boolean isDismissed = false;

    private RecyclerView modelsRecyclerView;
    private TextInputEditText searchEditText;
    private LinearLayout emptyStateLayout;
    private LinearLayout loadingLayout;

    public interface OnModelSelectedListener {
        void onModelSelected(Model model);
    }

    public static ModelSelectionBottomSheet newInstance(String currentModelName) {
        try {
            ModelSelectionBottomSheet fragment = new ModelSelectionBottomSheet();
            Bundle args = new Bundle();
            args.putString("currentModelName", currentModelName);
            fragment.setArguments(args);
            return fragment;
        } catch (Exception e) {
            // Handle any instance creation errors silently
            e.printStackTrace();
            return new ModelSelectionBottomSheet();
        }
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        try {
            if (getArguments() != null) {
                currentModelName = getArguments().getString("currentModelName");
            }
            
            // Set Material Design 3 styling
//            setStyle(BottomSheetDialogFragment.STYLE_NORMAL, R.style.ThemeOverlay_Material3_BottomSheetDialog);
        } catch (Exception e) {
            // Handle any onCreate errors silently
            e.printStackTrace();
        }
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        
        try {
            // Add Material Design 3 elevation and corner radius
            if (getDialog() != null && getDialog().getWindow() != null) {
                try {
                    getDialog().getWindow().setElevation(24f);
                } catch (Exception e) {
                    // Handle any window elevation errors silently
                    e.printStackTrace();
                }
            }
            
            // Set up smooth animations
            if (view != null) {
                view.setAlpha(0f);
                view.animate().alpha(1f).setDuration(200).start();
            }
        } catch (Exception e) {
            // Handle any view creation errors silently
            e.printStackTrace();
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        try {
            View view = inflater.inflate(R.layout.bottom_sheet_model_selection, container, false);
            initViews(view);
            setupRecyclerView();
            loadModels();
            setupSearch();
            return view;
        } catch (Exception e) {
            // Handle any view creation errors silently
            e.printStackTrace();
            return null;
        }
    }

    private void initViews(View view) {
        if (view == null) return;
        
        try {
            modelsRecyclerView = view.findViewById(R.id.modelsRecyclerView);
<<<<<<< HEAD
            searchEditText = view.findViewById(R.id.searchLang);
=======
            searchEditText = view.findViewById(R.id.search);
>>>>>>> origin/master
            emptyStateLayout = view.findViewById(R.id.emptyStateLayout);
            loadingLayout = view.findViewById(R.id.loadingLayout);

            // Close button
            View closeButton = view.findViewById(R.id.closeButton);
            Button downloadModels = view.findViewById(R.id.downloadModelButton);
            if (closeButton != null) {
                closeButton.setOnClickListener(v -> {
                    try {
                        dismiss();
                    } catch (Exception e) {
                        // Handle any dismiss errors silently
                        e.printStackTrace();
                    }
                });
            }
            if (downloadModels != null) {
                downloadModels.setOnClickListener(v -> {
                    try {
                        Intent intent = new Intent(getContext(), NewDownloadActivity.class);
                        startActivity(intent);
                        dismiss();
                    } catch (Exception e) {
                        // Handle any dismiss errors silently
                        e.printStackTrace();
                    }
                });
            }

        } catch (Exception e) {
            // Handle any view initialization errors silently
            e.printStackTrace();
        }
    }

    private void setupRecyclerView() {
        if (modelsRecyclerView == null) return;
        
        try {
            allModels = new ArrayList<>();
            filteredModels = new ArrayList<>();
            
            adapter = new ModelSelectionAdapter(getContext(), filteredModels, new ModelSelectionAdapter.OnModelClickListener() {
                @Override
                public void onModelClick(Model model) {
                    if (!isActive()) return;
                    
                    if (listener != null && model != null && model.getModelName() != null) {
                        // Validate that the model file exists before allowing selection
                        try {
                            if (getContext() == null) return;
                            
                            File modelDir = new File(getContext().getFilesDir(), "llms/" + model.getModelName().toLowerCase().replace(" ", "-").split("\\.")[0]);
                            Log.d("ModelSelection", "Checking model directory: " + modelDir.getAbsolutePath());
                            if (modelDir.exists() && modelDir.isDirectory()) {
                                File[] files = modelDir.listFiles();
                                if (files != null && files.length > 0) {
                                    listener.onModelSelected(model);
                                    dismiss();
                                } else {
                                    showErrorToast("Model files not found");
                                }
                            } else {
                                showErrorToast("Model directory not found");
                            }
                        } catch (Exception e) {
                            showErrorToast("Error validating model");
                            e.printStackTrace();
                        }
                    }
                }
            });

            modelsRecyclerView.setLayoutManager(new LinearLayoutManager(getContext()));
            modelsRecyclerView.setAdapter(adapter);
        } catch (Exception e) {
            // Handle any recycler view setup errors silently
            e.printStackTrace();
        }
    }

    private void setupSearch() {
        if (searchEditText == null) return;
        
        try {
            searchEditText.addTextChangedListener(new TextWatcher() {
                @Override
                public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

                @Override
                public void onTextChanged(CharSequence s, int start, int before, int count) {}

                @Override
                public void afterTextChanged(Editable s) {
                    if (!isActive()) return;
                    
                    try {
                        String query = s.toString().trim();
                        // Limit search query length to prevent performance issues
                        if (query.length() <= 100) {
                            filterModels(query);
                        } else {
                            // Truncate the query if it's too long
                            searchEditText.setText(query.substring(0, 100));
                            searchEditText.setSelection(100);
                        }
                    } catch (Exception e) {
                        // Handle any search errors silently
                        e.printStackTrace();
                    }
                }
            });
        } catch (Exception e) {
            // Handle any search setup errors silently
            e.printStackTrace();
        }
    }

    private void filterModels(String query) {
        if (!isActive()) return;
        
        try {
            if (query.isEmpty()) {
                filteredModels.clear();
                filteredModels.addAll(allModels);
            } else {
                filteredModels.clear();
                filteredModels.addAll(allModels.stream()
                        .filter(model -> {
                            if (model == null) return false;
                            
                            String modelName = model.getModelName();
                            String modelCompany = model.getModelCompany();
                            String modelSize = model.getModelSize();
                            
                            String searchQuery = query.toLowerCase();
                            
                            return (modelName != null && modelName.toLowerCase().contains(searchQuery)) ||
                                   (modelCompany != null && modelCompany.toLowerCase().contains(searchQuery)) ||
                                   (modelSize != null && modelSize.toLowerCase().contains(searchQuery));
                        })
                        .collect(Collectors.toList()));
            }
            
            if (adapter != null) {
                adapter.notifyDataSetChanged();
            }
            updateEmptyState();
            
            // Provide haptic feedback if search returns no results
            if (!query.isEmpty() && filteredModels.isEmpty() && !allModels.isEmpty()) {
                try {
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                        android.os.VibrationEffect effect = android.os.VibrationEffect.createOneShot(50, android.os.VibrationEffect.DEFAULT_AMPLITUDE);
                        android.os.Vibrator vibrator = (android.os.Vibrator) getContext().getSystemService(android.content.Context.VIBRATOR_SERVICE);
                        if (vibrator != null && vibrator.hasVibrator()) {
                            vibrator.vibrate(effect);
                        }
                    }
                } catch (Exception e) {
                    // Handle any vibration errors silently
                    e.printStackTrace();
                }
            }
        } catch (Exception e) {
            // Handle any filter errors silently
            e.printStackTrace();
        }
    }

    private void updateEmptyState() {
        if (!isActive()) return;
        
        try {
            if (filteredModels.isEmpty()) {
                if (allModels.isEmpty()) {
                    // No models at all
                    if (emptyStateLayout != null) {
                        emptyStateLayout.setVisibility(View.VISIBLE);
                    }
                    if (modelsRecyclerView != null) {
                        modelsRecyclerView.setVisibility(View.GONE);
                    }
                } else {
                    // Models exist but search returned no results
                    if (emptyStateLayout != null) {
                        emptyStateLayout.setVisibility(View.VISIBLE);
                    }
                    if (modelsRecyclerView != null) {
                        modelsRecyclerView.setVisibility(View.GONE);
                    }
                    
                    // Update empty state text for search results
                    if (emptyStateLayout != null) {
                        TextView emptyText = emptyStateLayout.findViewById(R.id.emptyStateText);
                        if (emptyText != null) {
                            emptyText.setText("No models match your search");
                        }
                    }
                }
            } else {
                if (emptyStateLayout != null) {
                    emptyStateLayout.setVisibility(View.GONE);
                }
                if (modelsRecyclerView != null) {
                    modelsRecyclerView.setVisibility(View.VISIBLE);
                }
            }
        } catch (Exception e) {
            // Handle any empty state update errors silently
            e.printStackTrace();
        }
    }

    private void loadModels() {
        if (!isActive()) return;
        
        try {
            if (loadingLayout != null) {
                loadingLayout.setVisibility(View.VISIBLE);
            }
            if (modelsRecyclerView != null) {
                modelsRecyclerView.setVisibility(View.GONE);
            }
            if (emptyStateLayout != null) {
                emptyStateLayout.setVisibility(View.GONE);
            }

            // Load models from storage in background
            new Thread(() -> {
                List<Model> storageModels = new ArrayList<>();
                try {
                    if (getContext() == null) return;
                    
                    File internalFilesDir = getContext().getFilesDir();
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
                                                String jsonContent = new String(java.nio.file.Files.readAllBytes(modelInfoFile.toPath()));
                                                if (!jsonContent.trim().isEmpty()) {
                                                    com.google.gson.Gson gson = new com.google.gson.Gson();
                                                    Model model = gson.fromJson(jsonContent, Model.class);
                                                    Log.i("ModelSelection", "Loaded model: " + model.getModelName());
                                                    storageModels.add(model);
                                                }
                                            } catch (Exception e) {
                                                // Create a basic model if JSON parsing fails
                                                Model model = new Model(modelName, e.getMessage(), "Unknown Size", "Unknown Image URL", files[0].getAbsolutePath(), true);
                                                storageModels.add(model);
                                            }
                                        } else {
                                            // Create a basic model if no info file exists
                                            Model model = new Model(modelName, "Unknown Company", "Unknown Size", "Unknown Image URL", files[0].getAbsolutePath(), true);
                                            storageModels.add(model);
                                        }
                                    }
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    // Handle any unexpected errors
                    e.printStackTrace();
                }

                // Update UI on main thread
                if (getActivity() != null) {
                    getActivity().runOnUiThread(() -> {
                        if (!isActive()) return;
                        
                        try {
                            allModels.clear();
                            allModels.addAll(storageModels);
                            filteredModels.clear();
                            filteredModels.addAll(allModels);
                            
                            if (adapter != null) {
                                adapter.setSelectedModel(currentModelName);
                                adapter.notifyDataSetChanged();
                            }
                            
                            if (loadingLayout != null) {
                                loadingLayout.setVisibility(View.GONE);
                            }
                            updateEmptyState();
                        } catch (Exception e) {
                            // Handle any UI update errors silently
                            e.printStackTrace();
                        }
                    });
                }
            }).start();
        } catch (Exception e) {
            // Handle any load models errors silently
            e.printStackTrace();
        }
    }

    public void setOnModelSelectedListener(OnModelSelectedListener listener) {
        try {
            this.listener = listener;
        } catch (Exception e) {
            // Handle any listener setting errors silently
            e.printStackTrace();
        }
    }
    
    private void showErrorToast(String message) {
        if (getContext() != null && isActive()) {
            try {
                android.widget.Toast.makeText(getContext(), message, android.widget.Toast.LENGTH_SHORT).show();
            } catch (Exception e) {
                // Handle any toast errors silently
                e.printStackTrace();
            }
        }
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        isDismissed = true;
        
        try {
            // Clean up resources
            if (adapter != null) {
                adapter = null;
            }
            if (allModels != null) {
                allModels.clear();
            }
            if (filteredModels != null) {
                filteredModels.clear();
            }
        } catch (Exception e) {
            // Handle any cleanup errors silently
            e.printStackTrace();
        }
    }

    @Override
    public void onDismiss(@NonNull DialogInterface dialog) {
        super.onDismiss(dialog);
        isDismissed = true;
        
        try {
            // Clean up resources immediately on dismiss
            if (adapter != null) {
                adapter = null;
            }
            if (allModels != null) {
                allModels.clear();
            }
            if (filteredModels != null) {
                filteredModels.clear();
            }
        } catch (Exception e) {
            // Handle any cleanup errors silently
            e.printStackTrace();
        }
    }
    
    private boolean isActive() {
        try {
            return !isDismissed && getActivity() != null && !getActivity().isFinishing() && !getActivity().isDestroyed();
        } catch (Exception e) {
            // Handle any activity state check errors silently
            e.printStackTrace();
            return false;
        }
    }
} 
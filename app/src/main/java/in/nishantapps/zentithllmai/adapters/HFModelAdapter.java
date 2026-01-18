package in.nishantapps.zentithllmai.adapters;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.HFModel;
import in.nishantapps.zentithllmai.models.DownloadItem;

public class HFModelAdapter extends RecyclerView.Adapter<HFModelAdapter.ModelViewHolder> {

    private List<HFModel> models;
    private List<HFModel> filteredModels;
    private Map<String, DownloadItem> downloadStates;
    private java.util.Set<String> downloadedRepos = new java.util.HashSet<>();
    private OnModelSelectListener listener;

    public interface OnModelSelectListener {
        void onModelSelected(HFModel model);
        default void onCancelDownload(HFModel model) {}
    }

    public HFModelAdapter(OnModelSelectListener listener) {
        this.models = new ArrayList<>();
        this.filteredModels = new ArrayList<>();
        this.downloadStates = new HashMap<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public ModelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_hf_model, parent, false);
        return new ModelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ModelViewHolder holder, int position) {
        HFModel model = filteredModels.get(position);
        holder.bind(model, listener);
    }

    @Override
    public int getItemCount() {
        return filteredModels.size();
    }

    public void setModels(List<HFModel> newModels) {
        this.models = new ArrayList<>(newModels);
        this.filteredModels = new ArrayList<>(newModels);
        sortModels();
        notifyDataSetChanged();
    }

    public void setDownloadedRepos(java.util.Set<String> repos) {
        this.downloadedRepos = (repos != null) ? new java.util.HashSet<>(repos) : new java.util.HashSet<>();
        sortModels();
        notifyDataSetChanged();
    }
    
    private void sortModels() {
        // Sort so downloaded models first, then downloading, then others
        filteredModels.sort((m1, m2) -> {
            boolean m1Downloaded = downloadedRepos.contains(m1.id);
            boolean m2Downloaded = downloadedRepos.contains(m2.id);
            if (m1Downloaded && !m2Downloaded) return -1;
            if (!m1Downloaded && m2Downloaded) return 1;

            boolean m1Downloading = downloadStates.containsKey(m1.id) && downloadStates.get(m1.id).progress < 100;
            boolean m2Downloading = downloadStates.containsKey(m2.id) && downloadStates.get(m2.id).progress < 100;
            
            if (m1Downloading && !m2Downloading) return -1;
            if (!m1Downloading && m2Downloading) return 1;
            return 0;
        });
    }

    public void updateDownloadState(String repoId, DownloadItem item) {
        downloadStates.put(repoId, item);
        sortModels();
        notifyDataSetChanged();
    }

    public void clearDownloadState(String repoId) {
        downloadStates.remove(repoId);
        sortModels();
        notifyDataSetChanged();
    }

    public void filter(String query) {
        filteredModels.clear();
        
        if (query.isEmpty()) {
            filteredModels.addAll(models);
        } else {
            String lowerQuery = query.toLowerCase();
            for (HFModel model : models) {
                if (model.id.toLowerCase().contains(lowerQuery) || 
                    (model.description != null && model.description.toLowerCase().contains(lowerQuery))) {
                    filteredModels.add(model);
                }
            }
        }
        
        sortModels();
        notifyDataSetChanged();
    }

    private int findPositionByRepo(String repoId) {
        for (int i = 0; i < filteredModels.size(); i++) {
            HFModel model = filteredModels.get(i);
            if (model.id != null && model.id.equals(repoId)) {
                return i;
            }
        }
        return -1;
    }
    
    public void filterBySize(String sizeCategory) {
        filteredModels.clear();
        
        if (sizeCategory == null || sizeCategory.equals("all")) {
            filteredModels.addAll(models);
        } else {
            for (HFModel model : models) {
                long sizeInGB = model.totalFileSize / (1024L * 1024L * 1024L);
                
                boolean matches = false;
                switch (sizeCategory.toLowerCase()) {
                    case "small":
                        matches = sizeInGB < 4;
                        break;
                    case "medium":
                        matches = sizeInGB >= 4 && sizeInGB <= 8;
                        break;
                    case "large":
                        matches = sizeInGB > 8;
                        break;
                }
                
                if (matches) {
                    filteredModels.add(model);
                }
            }
        }
        
        sortModels();
        notifyDataSetChanged();
    }
    
    public void filterByRecommended() {
        filteredModels.clear();
        
        for (HFModel model : models) {
            if (model.likes > 100) {
                filteredModels.add(model);
            }
        }
        
        sortModels();
        notifyDataSetChanged();
    }

    public void removeModel(HFModel model) {
        models.remove(model);
        filteredModels.remove(model);
        notifyDataSetChanged();
    }

    public void notifyModelUpdated(HFModel model) {
        int index = filteredModels.indexOf(model);
        if (index >= 0) {
            notifyItemChanged(index);
        }
    }

    class ModelViewHolder extends RecyclerView.ViewHolder {
        TextView modelName, modelDescription, modelSize, modelRam, modelQuant;
        TextView progressText;
        ImageView modelIcon;
        ImageButton pauseButton;
        ProgressBar downloadProgress;
        MaterialButton downloadButton;
        CardView badgeRecommended;
        CardView badgeInstalled;
        View progressLayout;

        public ModelViewHolder(@NonNull View itemView) {
            super(itemView);
            modelName = itemView.findViewById(R.id.model_name);
            modelDescription = itemView.findViewById(R.id.model_description);
            modelSize = itemView.findViewById(R.id.model_size);
            modelRam = itemView.findViewById(R.id.model_ram);
            modelQuant = itemView.findViewById(R.id.model_quant);
            modelIcon = itemView.findViewById(R.id.model_icon);
            progressLayout = itemView.findViewById(R.id.progress_layout);
            downloadProgress = itemView.findViewById(R.id.download_progress);
            progressText = itemView.findViewById(R.id.progress_text);
            pauseButton = itemView.findViewById(R.id.pause_button);
            downloadButton = itemView.findViewById(R.id.download_button);
            badgeRecommended = itemView.findViewById(R.id.badge_recommended);
            badgeInstalled = itemView.findViewById(R.id.badge_installed);
        }

        public void bind(HFModel model, OnModelSelectListener listener) {
            // Extract clean model name (remove author prefix)
            String displayName = model.id;
            if (displayName.contains("/")) {
                displayName = displayName.substring(displayName.lastIndexOf("/") + 1);
            }
            modelName.setText(displayName);
            
            // Set description
            if (model.description != null && !model.description.isEmpty()) {
                modelDescription.setText(model.description);
                modelDescription.setVisibility(View.VISIBLE);
            } else {
                modelDescription.setText("A GGUF quantized language model optimized for efficient inference.");
                modelDescription.setVisibility(View.VISIBLE);
            }
            
            // File size
            if (model.totalFileSize > 0) {
                modelSize.setText(formatFileSize(model.totalFileSize));
            } else {
                modelSize.setText("N/A");
            }
            
            // Estimate RAM (typically 1.2-1.5x file size)
            if (model.totalFileSize > 0) {
                long estimatedRamBytes = (long)(model.totalFileSize * 1.3);
                modelRam.setText(formatFileSize(estimatedRamBytes) + " RAM");
            } else {
                modelRam.setText("N/A");
            }
            
            // Quantization - extract from filename or use default
            String quantization = extractQuantization(model.id);
            modelQuant.setText(quantization);
            
            // Show recommended badge for high-rated models
            if (model.likes > 100) {
                badgeRecommended.setVisibility(View.VISIBLE);
            } else {
                badgeRecommended.setVisibility(View.GONE);
            }

            // Handle download/progress state
            DownloadItem state = downloadStates.get(model.id);
            boolean isAlreadyDownloaded = downloadedRepos.contains(model.id);
            if (isAlreadyDownloaded) {
                progressLayout.setVisibility(View.GONE);
                 // Hide download button when already installed
            } else if (state != null) {
                if (state.progress >= 100 || "Completed".equals(state.status)) {
                    badgeInstalled.setVisibility(View.VISIBLE);
                    progressLayout.setVisibility(View.GONE);
                    downloadButton.setVisibility(View.GONE);  // Hide download button when completed
                } else {
                    badgeInstalled.setVisibility(View.GONE);
                    downloadButton.setVisibility(View.GONE);
                    progressLayout.setVisibility(View.VISIBLE);
                    downloadProgress.setProgress(state.progress);
                    String text = state.status != null ? state.status : "Downloading...";
                    if (state.speed != null && !state.speed.isEmpty()) {
                        text += " • " + state.speed;
                    }
                    progressText.setText(text);

                    pauseButton.setOnClickListener(v -> {
                        if (listener != null) {
                            listener.onCancelDownload(model);
                        }
                    });
                }
            } else {
                badgeInstalled.setVisibility(View.GONE);
                progressLayout.setVisibility(View.GONE);
                downloadButton.setVisibility(View.VISIBLE);
                downloadButton.setEnabled(true);
                downloadButton.setClickable(true);
                downloadButton.setIconResource(0);
                pauseButton.setOnClickListener(null);
                downloadProgress.setProgress(0);
                progressText.setText("");
            }
            
            // Download button click
            downloadButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onModelSelected(model);
                }
            });
            
            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onModelSelected(model);
                }
            });
        }

        private String extractQuantization(String modelId) {
            // Common quantization patterns
            String[] quants = {"Q2_K", "Q3_K_S", "Q3_K_M", "Q3_K_L", "Q4_0", "Q4_K_S", "Q4_K_M", 
                             "Q5_0", "Q5_K_S", "Q5_K_M", "Q6_K", "Q8_0", "IQ1_S", "IQ2_XXS", 
                             "IQ2_XS", "IQ3_XXS", "IQ3_XS", "IQ4_XS"};
            
            String upperModelId = modelId.toUpperCase();
            for (String quant : quants) {
                if (upperModelId.contains(quant)) {
                    return quant;
                }
            }
            return "Q4_K_M"; // Default
        }

        private String formatFileSize(long bytes) {
            if (bytes <= 0) return "0 B";
            final String[] units = new String[]{"B", "KB", "MB", "GB", "TB", "PB"};
            int digitGroups = (int) (Math.log10(bytes) / Math.log10(1024));
            digitGroups = Math.min(digitGroups, units.length - 1);
            return String.format("%.1f %s", bytes / Math.pow(1024, digitGroups), units[digitGroups]);
        }
    }
}

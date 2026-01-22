package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.os.Handler;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import in.nishantapps.zentithllmai.R;

public class FileSelectionAdapter extends RecyclerView.Adapter<FileSelectionAdapter.FileViewHolder> {

    public static class FileInfo {
        public String name;
        public String type;
        public String size;
        public boolean isRecommended;
        public String quantization;
        public int progress;
        public boolean isDownloading;
        public String status;

        public FileInfo(String name, String type, String size) {
            this.name = name;
            this.type = type;
            this.size = size;
            this.isRecommended = false;
            this.quantization = extractQuantization(name);
            this.progress = 0;
            this.isDownloading = false;
            this.status = "";
        }
        
        private static String extractQuantization(String filename) {
            // Extract quantization from filename (e.g., Q4_K_M, Q5_K_M, F16, etc.)
            if (filename.contains("Q4_K_M")) return "Q4_K_M";
            if (filename.contains("Q5_K_M")) return "Q5_K_M";
            if (filename.contains("Q6_K")) return "Q6_K";
            if (filename.contains("Q8_0")) return "Q8_0";
            if (filename.contains("Q4_0")) return "Q4_0";
            if (filename.contains("Q3_K_M")) return "Q3_K_M";
            if (filename.contains("F16") || filename.contains("BF16")) return "F16";
            if (filename.contains("F32")) return "F32";
            return "Unknown";
        }
    }

    private List<FileInfo> files;
    private OnFileSelectedListener listener;
    private Map<String, FileViewHolder> holderMap;
    private Map<String, Runnable> hideButtonRunnables;
    private java.util.Set<String> downloadedFiles = new java.util.HashSet<>();

    public interface OnFileSelectedListener {
        void onFileSelected(String fileName);
        void onDownloadRequested(String fileName);
        void onCancelRequested(String fileName);
    }

    public FileSelectionAdapter(OnFileSelectedListener listener) {
        this.files = new ArrayList<>();
        this.listener = listener;
        this.holderMap = new HashMap<>();
        this.hideButtonRunnables = new HashMap<>();
    }

    @NonNull
    @Override
    public FileViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_file_selection, parent, false);
        return new FileViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FileViewHolder holder, int position) {
        FileInfo file = files.get(position);
        // Provide downloaded set reference to holder
        holder.setDownloadedFiles(downloadedFiles);
        holder.bind(file, listener);
        // Store holder reference for direct updates
        holderMap.put(file.name, holder);
    }

    @Override
    public int getItemCount() {
        return files.size();
    }

    public void setFiles(List<FileInfo> newFiles) {
        this.files = new ArrayList<>(newFiles);
        notifyDataSetChanged();
    }

    public void setDownloadedFiles(java.util.Set<String> files) {
        this.downloadedFiles = (files != null) ? new java.util.HashSet<>(files) : new java.util.HashSet<>();
        notifyDataSetChanged();
    }

    public void updateProgress(String fileName, int progress, String status) {
        for (FileInfo info : files) {
            if (info.name.equals(fileName)) {
                info.progress = progress;
                info.isDownloading = progress > 0 && progress < 100;
                info.status = status;
                
                // Update UI directly on the holder without rebinding
                FileViewHolder holder = holderMap.get(fileName);
                if (holder != null) {
                    holder.updateProgressUI(info);
                }
                break;
            }
        }
    }

    static class FileViewHolder extends RecyclerView.ViewHolder {
        TextView fileName, fileSize, fileType, recommendedBadge;
        TextView progressText;
        CircularProgressIndicator progressIndicator;
        ImageView downloadImage;
        MaterialCardView cardView;
        private Handler handler = new Handler(Looper.getMainLooper());
        private boolean showingCancelButton = false;
        private java.util.Set<String> downloadedFiles;

        void setDownloadedFiles(java.util.Set<String> downloadedFiles) {
            this.downloadedFiles = downloadedFiles;
        }

        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            fileName = itemView.findViewById(R.id.file_name_text);
            fileSize = itemView.findViewById(R.id.file_size_text);
            fileType = itemView.findViewById(R.id.file_type_text);
            recommendedBadge = itemView.findViewById(R.id.recommended_badge);
            progressIndicator = itemView.findViewById(R.id.circularProgressIndicator);
            progressText = itemView.findViewById(R.id.textView3);
            downloadImage = itemView.findViewById(R.id.download_button_image);
        }

        public void bind(FileInfo file, OnFileSelectedListener listener) {
            fileName.setText(file.name);
            fileSize.setText(file.size);
            
            // Show quantization in file type if available
            String typeText = file.type;
            if (!file.quantization.equals("Unknown")) {
                typeText += " • " + file.quantization;
            }
            fileType.setText(typeText);
            
            // Show/hide recommended badge
            if (file.isRecommended) {
                recommendedBadge.setVisibility(View.VISIBLE);
                cardView.setCardBackgroundColor(itemView.getContext().getColor(android.R.color.holo_green_light));
                itemView.setAlpha(1.0f);
            } else {
                recommendedBadge.setVisibility(View.GONE);
                cardView.setCardBackgroundColor(itemView.getContext().getColor(R.color.bg_new));
                itemView.setAlpha(0.7f);
            }

            // Initial UI setup
            updateProgressUI(file);

            // If file is already downloaded, highlight and lock button as tick
            boolean isDownloaded = downloadedFiles != null && downloadedFiles.contains(file.name);
            if (isDownloaded) {
                cardView.setStrokeWidth(3);
                cardView.setStrokeColor(itemView.getContext().getColor(R.color.text_color));
                downloadImage.setVisibility(View.VISIBLE);
                downloadImage.setImageResource(R.drawable.ic_check);
                downloadImage.setColorFilter(itemView.getContext().getColor(R.color.text_color), android.graphics.PorterDuff.Mode.SRC_IN);
                downloadImage.setEnabled(false);
                downloadImage.setClickable(false);
                progressIndicator.setVisibility(View.INVISIBLE);
                progressText.setVisibility(View.INVISIBLE);
            } else {
                cardView.setStrokeWidth(0);
                downloadImage.setColorFilter(null);
                downloadImage.setEnabled(true);
                downloadImage.setClickable(true);
            }

            // Download image click to start download (disabled if already downloaded)
            downloadImage.setOnClickListener(v -> {
                boolean isDownloadedNow = downloadedFiles != null && downloadedFiles.contains(file.name);
                if (!isDownloadedNow && !file.isDownloading && listener != null) {
                    listener.onDownloadRequested(file.name);
                }
            });

            // Text view click to show cancel button
            progressText.setOnClickListener(v -> {
                if (file.isDownloading && !showingCancelButton) {
                    showCancelButton(file, listener);
                }
            });

            itemView.setOnClickListener(v -> {
                if (!file.isDownloading && listener != null) {
                    listener.onFileSelected(file.name);
                }
            });
        }

        public void updateProgressUI(FileInfo file) {
            // Only update progress, don't rebind everything
            if (file.isDownloading && !showingCancelButton) {
                // Keep text visible during download
                fileName.setVisibility(View.VISIBLE);
                fileSize.setVisibility(View.VISIBLE);
                fileType.setVisibility(View.VISIBLE);
                
                progressIndicator.setVisibility(View.VISIBLE);
                // Show indeterminate until we get actual progress
                if (file.progress <= 0) {
                    progressIndicator.setIndeterminate(true);
                    progressText.setVisibility(View.VISIBLE);
                    progressText.setText("Starting...");
                } else {
                    progressIndicator.setIndeterminate(false);
                    progressIndicator.setProgress(file.progress);
                    progressText.setVisibility(View.VISIBLE);
                    progressText.setText(file.progress + "%");
                }
                
                // Hide download image until user requests cancel
                downloadImage.setVisibility(View.GONE);
            } else if (!file.isDownloading) {
                // Show all text content when not downloading
                fileName.setVisibility(View.VISIBLE);
                fileSize.setVisibility(View.VISIBLE);
                fileType.setVisibility(View.VISIBLE);
                
                progressIndicator.setVisibility(View.INVISIBLE);
                progressIndicator.setIndeterminate(false);
                progressIndicator.setProgress(0);
                progressText.setVisibility(View.INVISIBLE);
                
                // Show download button (unless already marked downloaded externally)
                boolean isDownloaded = downloadedFiles != null && downloadedFiles.contains(file.name);
                downloadImage.setVisibility(View.VISIBLE);
                if (isDownloaded) {
                    downloadImage.setImageResource(android.R.drawable.checkbox_on_background);
                    downloadImage.setColorFilter(itemView.getContext().getColor(R.color.text_color), android.graphics.PorterDuff.Mode.SRC_IN);
                    downloadImage.setEnabled(false);
                    downloadImage.setClickable(false);
                } else {
                    downloadImage.setImageResource(R.drawable.ic_download);
                    downloadImage.setColorFilter(null);
                    downloadImage.setEnabled(true);
                    downloadImage.setClickable(true);
                }
            }
        }

        private void showCancelButton(FileInfo file, OnFileSelectedListener listener) {
            showingCancelButton = true;
            
            // Hide progress text and show cancel button
            progressText.setVisibility(View.GONE);
            downloadImage.setVisibility(View.VISIBLE);
            downloadImage.setImageResource(android.R.drawable.ic_menu_close_clear_cancel);

            downloadImage.setOnClickListener(v -> {
                // Show confirmation dialog
                new AlertDialog.Builder(itemView.getContext())
                        .setTitle("Cancel Download?")
                        .setMessage("Are you sure you want to cancel downloading " + file.name + "?")
                        .setPositiveButton("Cancel Download", (dialog, which) -> {
                            if (listener != null) {
                                listener.onCancelRequested(file.name);
                            }
                        })
                        .setNegativeButton("Keep Downloading", null)
                        .show();
            });

            // Auto-hide cancel button after 5 seconds
            handler.removeCallbacksAndMessages(null);
            handler.postDelayed(() -> {
                if (showingCancelButton) {
                    showingCancelButton = false;
                    progressText.setVisibility(View.VISIBLE);
                    downloadImage.setVisibility(View.GONE);
                }
            }, 5000);
        }
    }
}

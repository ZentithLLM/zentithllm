package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.card.MaterialCardView;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;

public class FileSelectionAdapter extends RecyclerView.Adapter<FileSelectionAdapter.FileViewHolder> {

    public static class FileInfo {
        public String name;
        public String type;
        public String size;
        public boolean isRecommended;
        public String quantization;

        public FileInfo(String name, String type, String size) {
            this.name = name;
            this.type = type;
            this.size = size;
            this.isRecommended = false;
            this.quantization = extractQuantization(name);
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

    public interface OnFileSelectedListener {
        void onFileSelected(String fileName);
    }

    public FileSelectionAdapter(OnFileSelectedListener listener) {
        this.files = new ArrayList<>();
        this.listener = listener;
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
        holder.bind(file, listener);
    }

    @Override
    public int getItemCount() {
        return files.size();
    }

    public void setFiles(List<FileInfo> newFiles) {
        this.files = new ArrayList<>(newFiles);
        notifyDataSetChanged();
    }

    static class FileViewHolder extends RecyclerView.ViewHolder {
        TextView fileName, fileSize, fileType, recommendedBadge;
        MaterialCardView cardView;

        public FileViewHolder(@NonNull View itemView) {
            super(itemView);
            cardView = (MaterialCardView) itemView;
            fileName = itemView.findViewById(R.id.file_name_text);
            fileSize = itemView.findViewById(R.id.file_size_text);
            fileType = itemView.findViewById(R.id.file_type_text);
            recommendedBadge = itemView.findViewById(R.id.recommended_badge);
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
                cardView.setCardBackgroundColor(itemView.getContext().getColor(android.R.color.white));
                itemView.setAlpha(0.7f);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onFileSelected(file.name);
                }
            });
        }
    }
}

package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.HuggingFaceModel;

public class ModelBrowserAdapter extends RecyclerView.Adapter<ModelBrowserAdapter.ModelViewHolder> {

    private List<HuggingFaceModel> models;
    private OnModelClickListener listener;

    public interface OnModelClickListener {
        void onModelClick(HuggingFaceModel model);
    }

    public ModelBrowserAdapter(OnModelClickListener listener) {
        this.models = new ArrayList<>();
        this.listener = listener;
    }

    @NonNull
    @Override
    public ModelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_model_browser, parent, false);
        return new ModelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ModelViewHolder holder, int position) {
        HuggingFaceModel model = models.get(position);
        holder.bind(model, listener);
    }

    @Override
    public int getItemCount() {
        return models.size();
    }

    public void setModels(List<HuggingFaceModel> models) {
        this.models = models != null ? models : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void clearModels() {
        this.models.clear();
        notifyDataSetChanged();
    }

    static class ModelViewHolder extends RecyclerView.ViewHolder {
        TextView modelName, downloads, likes, fileCount, tags;

        public ModelViewHolder(@NonNull View itemView) {
            super(itemView);
            modelName = itemView.findViewById(R.id.model_name);
            downloads = itemView.findViewById(R.id.model_downloads);
            likes = itemView.findViewById(R.id.model_likes);
            fileCount = itemView.findViewById(R.id.file_count);
            tags = itemView.findViewById(R.id.model_tags);
        }

        public void bind(HuggingFaceModel model, OnModelClickListener listener) {
            modelName.setText(model.getFullName());
            
            // Format downloads
            downloads.setText(formatNumber(model.downloads));
            
            // Format likes
            likes.setText(String.valueOf(model.likes));
            
            // File count
            int ggufCount = model.getGgufFileCount();
            int taskCount = model.getTaskFileCount();
            StringBuilder fileText = new StringBuilder();
            if (ggufCount > 0) {
                fileText.append(ggufCount).append(" .gguf");
            }
            if (taskCount > 0) {
                if (fileText.length() > 0) fileText.append(", ");
                fileText.append(taskCount).append(" .task");
            }
            if (fileText.length() == 0) {
                fileText.append("No files");
            }
            fileCount.setText(fileText.toString());
            
            // Tags
            if (model.tags != null && !model.tags.isEmpty()) {
                StringBuilder tagText = new StringBuilder();
                int maxTags = Math.min(model.tags.size(), 5);
                for (int i = 0; i < maxTags; i++) {
                    if (i > 0) tagText.append(" • ");
                    tagText.append(model.tags.get(i));
                }
                tags.setText(tagText.toString());
                tags.setVisibility(View.VISIBLE);
            } else {
                tags.setVisibility(View.GONE);
            }

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onModelClick(model);
                }
            });
        }

        private String formatNumber(int number) {
            if (number < 1000) return String.valueOf(number);
            if (number < 1000000) return String.format("%.1fK", number / 1000.0);
            return String.format("%.1fM", number / 1000000.0);
        }
    }
}

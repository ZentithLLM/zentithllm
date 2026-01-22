package in.nishantapps.zentithllmai.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.ModelSpec;

public class DownloadedModelsAdapter extends RecyclerView.Adapter<DownloadedModelsAdapter.ModelViewHolder> {

    public interface OnModelClickListener {
        void onModelClick(ModelSpec model);
    }

    public interface OnModelLongClickListener {
        void onModelLongClick(ModelSpec model);
    }

    private final List<ModelSpec> models;
    private final OnModelClickListener listener;
    private final OnModelLongClickListener longListener;

    public DownloadedModelsAdapter(List<ModelSpec> models, OnModelClickListener listener, OnModelLongClickListener longListener) {
        this.models = models;
        this.listener = listener;
        this.longListener = longListener;
    }

    @NonNull
    @Override
    public ModelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_downloaded_model, parent, false);
        return new ModelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ModelViewHolder holder, int position) {
        ModelSpec model = models.get(position);
        holder.title.setText(model.displayName != null ? model.displayName : model.modelId);
        
        String subtitle = buildMeta(model);
        if (!subtitle.isEmpty()) {
            holder.subtitle.setText(subtitle);
            holder.subtitle.setVisibility(View.VISIBLE);
        } else {
            holder.subtitle.setVisibility(View.GONE);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onModelClick(model);
            }
        });

        holder.itemView.setOnLongClickListener(v -> {
            if (longListener != null) {
                longListener.onModelLongClick(model);
                return true;
            }
            return false;
        });
    }

    private String buildMeta(ModelSpec model) {
        // Show only file size; omit path and RAM to keep UI clean
        if (model.fileSizeBytes > 0) {
            return humanSize(model.fileSizeBytes);
        }
        return "";
    }

    private String humanSize(long bytes) {
        double kb = bytes / 1024.0;
        double mb = kb / 1024.0;
        double gb = mb / 1024.0;
        if (gb >= 1) return String.format("%.2f GB", gb);
        if (mb >= 1) return String.format("%.1f MB", mb);
        if (kb >= 1) return String.format("%.0f KB", kb);
        return bytes + " B";
    }

    private String parentSafe(String value) {
        return value == null ? "" : value;
    }

    @Override
    public int getItemCount() {
        return models.size();
    }

    static class ModelViewHolder extends RecyclerView.ViewHolder {
        final TextView title;
        final TextView subtitle;
        ModelViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.model_title);
            subtitle = itemView.findViewById(R.id.model_subtitle);
            if (subtitle == null) {
                // Fallback if subtitle view doesn't exist in layout
                // Create a dummy view to avoid null pointer exceptions
            }
        }
    }
}

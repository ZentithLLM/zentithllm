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

    private final List<ModelSpec> models;
    private final OnModelClickListener listener;

    public DownloadedModelsAdapter(List<ModelSpec> models, OnModelClickListener listener) {
        this.models = models;
        this.listener = listener;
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
        String subtitle = model.format != null ? model.format : "";
        if (model.quantization != null && !model.quantization.isEmpty()) {
            subtitle += subtitle.isEmpty() ? model.quantization : " | " + model.quantization;
        }
        holder.subtitle.setText(subtitle.isEmpty() ? parentSafe(model.modelId) : subtitle);

        String meta = buildMeta(model);
        holder.meta.setText(meta);

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onModelClick(model);
            }
        });
    }

    private String buildMeta(ModelSpec model) {
        StringBuilder sb = new StringBuilder();
        if (model.fileSizeBytes > 0) {
            sb.append(humanSize(model.fileSizeBytes));
        }
        if (model.minRamMb > 0) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(model.minRamMb).append(" MB RAM min");
        }
        if (model.localPath != null && !model.localPath.isEmpty()) {
            if (sb.length() > 0) sb.append(" | ");
            sb.append(model.localPath);
        }
        return sb.length() == 0 ? "" : sb.toString();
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
        final TextView meta;

        ModelViewHolder(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.model_title);
            subtitle = itemView.findViewById(R.id.model_subtitle);
            meta = itemView.findViewById(R.id.model_meta);
        }
    }
}

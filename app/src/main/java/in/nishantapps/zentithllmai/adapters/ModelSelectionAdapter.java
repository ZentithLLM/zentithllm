package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.cardview.widget.CardView;
import androidx.recyclerview.widget.RecyclerView;

import com.squareup.picasso.Picasso;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.Model;

public class ModelSelectionAdapter extends RecyclerView.Adapter<ModelSelectionAdapter.ModelViewHolder> {

    private List<Model> modelList;
    private Context context;
    private OnModelClickListener listener;
    private String selectedModelName;

    public interface OnModelClickListener {
        void onModelClick(Model model);
    }

    public ModelSelectionAdapter(Context context, List<Model> modelList, OnModelClickListener listener) {
        this.context = context;
        this.modelList = modelList;
        this.listener = listener;
    }

    public void setSelectedModel(String modelName) {
        this.selectedModelName = modelName;
        notifyDataSetChanged();
    }

    public void updateModels(List<Model> models) {
        this.modelList = models;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ModelViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_model_selection, parent, false);
        return new ModelViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ModelViewHolder holder, int position) {
        Model model = modelList.get(position);
        holder.bind(model);
    }

    @Override
    public int getItemCount() {
        return modelList != null ? modelList.size() : 0;
    }

    public Model getModelAt(int position) {
        if (modelList != null && position >= 0 && position < modelList.size()) {
            return modelList.get(position);
        }
        return null;
    }

    public void removeItem(int position) {
        if (modelList != null && position >= 0 && position < modelList.size()) {
            modelList.remove(position);
            notifyItemRemoved(position);
            // Optional: To update positions of remaining items
            // notifyItemRangeChanged(position, modelList.size());
        }
    }

    class ModelViewHolder extends RecyclerView.ViewHolder {
        private ImageView modelIcon;
        private CardView statusIndicator;
        private TextView modelName;
        private TextView modelCompany;
        private TextView modelSize;
        private ImageView selectionIndicator;

        public ModelViewHolder(@NonNull View itemView) {
            super(itemView);
            modelIcon = itemView.findViewById(R.id.modelIcon);
            statusIndicator = itemView.findViewById(R.id.statusIndicator);
            modelName = itemView.findViewById(R.id.modelName);
            modelCompany = itemView.findViewById(R.id.modelCompany);
            modelSize = itemView.findViewById(R.id.modelSize);
            selectionIndicator = itemView.findViewById(R.id.selectionIndicator);

            itemView.setOnClickListener(v -> {
                int position = getAdapterPosition();
                if (position != RecyclerView.NO_POSITION && listener != null) {
                    listener.onModelClick(modelList.get(position));
                }
            });
        }

        public void bind(Model model) {
            if (model != null && model.getModelName() != null && model.getModelCompany() != null && model.getModelSize() != null && model.getModelImage() != null) {
                modelName.setText(model.getModelName() != null ? model.getModelName() : "Unknown Model");
                modelCompany.setText(model.getModelCompany() != null ? model.getModelCompany() : "Unknown Company");
                modelSize.setText(model.getModelSize() != null ? model.getModelSize() : "Unknown Size");
                modelIcon.setImageResource(R.drawable.baseline_model_training_24);
                if (model.getModelImage() != null && !model.getModelImage().trim().isEmpty()) { // Added null check for model.getModelImage()
                    Picasso.get().load(model.getModelImage()) // Changed from model.getModelName() to model.getModelImage()
                            .placeholder(R.drawable.baseline_model_training_24)
                            .error(R.drawable.baseline_report_problem_24)
                            .into(modelIcon);
                } else {
                    modelIcon.setImageResource(R.drawable.baseline_model_training_24);
                }

                // Set status indicator color based on download status
                if (model.getIsDownloaded() != null && model.getIsDownloaded()) {
                    statusIndicator.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_green_dark));
                    // Add subtle animation for downloaded models
                    statusIndicator.setAlpha(0.8f);
                    statusIndicator.animate().alpha(1f).setDuration(300).start();
                } else {
                    statusIndicator.setCardBackgroundColor(context.getResources().getColor(android.R.color.holo_red_dark));
                    statusIndicator.setAlpha(0.6f);
                }

                // Show selection indicator if this is the currently selected model
                if (selectedModelName != null && selectedModelName.equals(model.getModelName())) {
                    selectionIndicator.setVisibility(View.VISIBLE);
                    selectionIndicator.setAlpha(0f);
                    selectionIndicator.animate().alpha(1f).setDuration(200).start();
                } else {
                    selectionIndicator.setVisibility(View.GONE);
                }
            }
        }
    }
}
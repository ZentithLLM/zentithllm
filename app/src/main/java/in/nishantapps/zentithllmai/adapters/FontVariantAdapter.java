package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.FontVariant;

public class FontVariantAdapter extends RecyclerView.Adapter<FontVariantAdapter.VariantViewHolder> {
    private final Context context;
    private final List<FontVariant> variants;
    private final OnVariantClickListener listener;

    public interface OnVariantClickListener {
        void onVariantClick(FontVariant variant);
    }

    public FontVariantAdapter(Context context, List<FontVariant> variants, OnVariantClickListener listener) {
        this.context = context;
        this.variants = variants;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VariantViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_styles, parent, false);
        return new VariantViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VariantViewHolder holder, int position) {
        FontVariant variant = variants.get(position);
        holder.bind(variant);
    }

    @Override
    public int getItemCount() {
        return variants.size();
    }

    class VariantViewHolder extends RecyclerView.ViewHolder {
        private final TextView fontStyle;
        private final Button applyButton;

        public VariantViewHolder(@NonNull View itemView) {
            super(itemView);
            fontStyle = itemView.findViewById(R.id.font_style);
            applyButton = itemView.findViewById(R.id.purchase_apply_button);
        }

        public void bind(FontVariant variant) {
            fontStyle.setText(variant.getDisplayName());
            applyButton.setText("Apply");
            
            applyButton.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onVariantClick(variant);
                }
            });

            itemView.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onVariantClick(variant);
                }
            });
        }
    }
}

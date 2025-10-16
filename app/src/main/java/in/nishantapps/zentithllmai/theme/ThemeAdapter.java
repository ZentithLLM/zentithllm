package in.nishantapps.zentithllmai.theme;

import android.content.Context;
import android.graphics.Color;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.card.MaterialCardView;
import in.nishantapps.zentithllmai.R;
import java.util.List;

/**
 * Adapter for displaying themes in RecyclerView
 */
public class ThemeAdapter extends RecyclerView.Adapter<ThemeAdapter.ThemeViewHolder> {
    
    private final Context context;
    private final List<Theme> themes;
    private final ThemeManager themeManager;
    private final OnThemeSelectedListener listener;
    private String currentThemeKey;
    
    public interface OnThemeSelectedListener {
        void onThemeSelected(String themeKey, Theme theme);
        void onUpgradeRequired(Theme theme);
    }
    
    public ThemeAdapter(Context context, List<Theme> themes, OnThemeSelectedListener listener) {
        this.context = context;
        this.themes = themes;
        this.listener = listener;
        this.themeManager = ThemeManager.getInstance(context);
        
        // Get current theme key for highlighting
        Theme currentTheme = themeManager.getCurrentTheme();
        if (currentTheme != null) {
            // Find the key for current theme
            for (String key : themeManager.getAllThemes().keySet()) {
                Theme theme = themeManager.getAllThemes().get(key);
                if (theme != null && theme.getName().equals(currentTheme.getName())) {
                    currentThemeKey = key;
                    break;
                }
            }
        }
    }
    
    @NonNull
    @Override
    public ThemeViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_theme, parent, false);
        return new ThemeViewHolder(view);
    }
    
    @Override
    public void onBindViewHolder(@NonNull ThemeViewHolder holder, int position) {
        Theme theme = themes.get(position);
        String themeKey = getThemeKey(theme);
        
        // Set theme name
        holder.textThemeName.setText(theme.getName());
        
        // Set tier badge
        holder.textTierBadge.setText(theme.getTierDisplayName().toUpperCase());
        setTierBadgeColor(holder.textTierBadge, theme);
        
        // Set description based on theme
        holder.textThemeDescription.setText(getThemeDescription(theme));
        
        // Check if this is the current theme
        boolean isCurrentTheme = themeKey != null && themeKey.equals(currentThemeKey);
        holder.textCurrentTheme.setVisibility(isCurrentTheme ? View.VISIBLE : View.GONE);
        
        // Set apply button state
        if (isCurrentTheme) {
            holder.buttonApplyTheme.setText("Current");
            holder.buttonApplyTheme.setEnabled(false);
        } else {
            boolean hasAccess = themeManager.hasAccessToTheme(theme);
            holder.buttonApplyTheme.setText(hasAccess ? "Apply" : "Upgrade");
            holder.buttonApplyTheme.setEnabled(true);
        }
        
        // Create and add theme preview
        ThemePreviewView previewView = new ThemePreviewView(context);
        previewView.applyTheme(theme);
        
        holder.previewContainer.removeAllViews();
        holder.previewContainer.addView(previewView);
        
        // Set click listener
        holder.buttonApplyTheme.setOnClickListener(v -> {
            if (themeManager.hasAccessToTheme(theme)) {
                if (listener != null) {
                    listener.onThemeSelected(themeKey, theme);
                }
                
                // Update current theme tracking
                currentThemeKey = themeKey;
                notifyDataSetChanged();
                
            } else {
                if (listener != null) {
                    listener.onUpgradeRequired(theme);
                }
            }
        });
        
        // Highlight current theme card
        if (isCurrentTheme) {
            holder.themeCard.setStrokeWidth(3);
            holder.themeCard.setStrokeColor(themeManager.getColorFromTheme("primary"));
        } else {
            holder.themeCard.setStrokeWidth(0);
        }
    }
    
    @Override
    public int getItemCount() {
        return themes.size();
    }
    
    private String getThemeKey(Theme theme) {
        // Find the key for this theme
        for (String key : themeManager.getAllThemes().keySet()) {
            Theme t = themeManager.getAllThemes().get(key);
            if (t != null && t.getName().equals(theme.getName())) {
                return key;
            }
        }
        return null;
    }
    
    private void setTierBadgeColor(TextView badge, Theme theme) {
        try {
            int color;
            switch (theme.getTier()) {
                case "free":
                    color = Color.parseColor("#4CAF50"); // Green
                    break;
                case "premium":
                    color = Color.parseColor("#FF9800"); // Orange
                    break;
                case "elite":
                    color = Color.parseColor("#9C27B0"); // Purple
                    break;
                default:
                    color = Color.parseColor("#757575"); // Grey
                    break;
            }
            badge.getBackground().setTint(color);
        } catch (Exception e) {
            // Fallback color
            badge.getBackground().setTint(Color.parseColor("#757575"));
        }
    }
    
    private String getThemeDescription(Theme theme) {
        switch (theme.getName()) {
            case "Light":
                return "Clean and bright interface";
            case "Dark":
                return "Easy on the eyes";
            case "Ocean Blue":
                return "Calming blue depths";
            case "Galaxy":
                return "Cosmic purple with particle effects";
            case "Matrix":
                return "Digital rain in green code";
            case "Moonlight":
                return "Serene night sky ambiance";
            case "Cyberpunk":
                return "Neon-lit future aesthetic";
            case "Aurora":
                return "Northern lights inspiration";
            case "Glassmorphism":
                return "Translucent modern design";
            case "Dreamscape":
                return "Ethereal purple dreamworld";
            case "Zen Universe":
                return "Peaceful cosmic meditation";
            case "Fire & Ice":
                return "Contrasting elemental forces";
            case "Holographic":
                return "Shifting hologram effects";
            default:
                return "Beautiful theme design";
        }
    }
    
    static class ThemeViewHolder extends RecyclerView.ViewHolder {
        MaterialCardView themeCard;
        FrameLayout previewContainer;
        TextView textThemeName;
        TextView textTierBadge;
        TextView textThemeDescription;
        TextView textCurrentTheme;
        Button buttonApplyTheme;
        
        public ThemeViewHolder(@NonNull View itemView) {
            super(itemView);
            themeCard = itemView.findViewById(R.id.themeCard);
            previewContainer = itemView.findViewById(R.id.previewContainer);
            textThemeName = itemView.findViewById(R.id.textThemeName);
            textTierBadge = itemView.findViewById(R.id.textTierBadge);
            textThemeDescription = itemView.findViewById(R.id.textThemeDescription);
            textCurrentTheme = itemView.findViewById(R.id.textCurrentTheme);
            buttonApplyTheme = itemView.findViewById(R.id.buttonApplyTheme);
        }
    }
}
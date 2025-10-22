package in.nishantapps.zentithllmai.theme;

import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.cardview.widget.CardView;
import in.nishantapps.zentithllmai.R;

/**
 * Custom view to preview theme colors and style
 */

public class ThemePreviewView extends LinearLayout {
    
    private CardView previewCard;
    private View backgroundPreview;
    private View primaryColorPreview;
    private View secondaryColorPreview;
    private View accentColorPreview;
    private TextView sampleText;
    private TextView secondaryText;
    
    public ThemePreviewView(Context context) {
        super(context);
        init(context);
    }
    
    public ThemePreviewView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(context);
    }
    
    public ThemePreviewView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(context);
    }
    
    private void init(Context context) {
        setOrientation(VERTICAL);
        
        // Create preview layout programmatically since we might not have XML resources yet
        createPreviewLayout(context);
    }
    
    private void createPreviewLayout(Context context) {
        // Main preview card
        previewCard = new CardView(context);
        previewCard.setRadius(16f);
        previewCard.setCardElevation(8f);
        previewCard.setUseCompatPadding(true);
        
        // Inner container
        LinearLayout innerContainer = new LinearLayout(context);
        innerContainer.setOrientation(VERTICAL);
        innerContainer.setPadding(24, 24, 24, 24);
        
        // Background preview
        backgroundPreview = new View(context);
        LinearLayout.LayoutParams bgParams = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 120);
        bgParams.setMargins(0, 0, 0, 16);
        backgroundPreview.setLayoutParams(bgParams);
        innerContainer.addView(backgroundPreview);
        
        // Color palette container
        LinearLayout colorPalette = new LinearLayout(context);
        colorPalette.setOrientation(HORIZONTAL);
        colorPalette.setWeightSum(3);
        
        // Primary color
        primaryColorPreview = new View(context);
        LinearLayout.LayoutParams colorParams = new LinearLayout.LayoutParams(0, 60, 1);
        colorParams.setMargins(0, 0, 8, 0);
        primaryColorPreview.setLayoutParams(colorParams);
        colorPalette.addView(primaryColorPreview);
        
        // Secondary color
        secondaryColorPreview = new View(context);
        colorParams = new LinearLayout.LayoutParams(0, 60, 1);
        colorParams.setMargins(4, 0, 4, 0);
        secondaryColorPreview.setLayoutParams(colorParams);
        colorPalette.addView(secondaryColorPreview);
        
        // Accent color
        accentColorPreview = new View(context);
        colorParams = new LinearLayout.LayoutParams(0, 60, 1);
        colorParams.setMargins(8, 0, 0, 0);
        accentColorPreview.setLayoutParams(colorParams);
        colorPalette.addView(accentColorPreview);
        
        innerContainer.addView(colorPalette);
        
        // Sample text
        sampleText = new TextView(context);
        sampleText.setText("Sample Text");
        sampleText.setTextSize(16);
        sampleText.setPadding(0, 16, 0, 8);
        innerContainer.addView(sampleText);
        
        // Secondary text
        secondaryText = new TextView(context);
        secondaryText.setText("Secondary text example");
        secondaryText.setTextSize(14);
        innerContainer.addView(secondaryText);
        
        previewCard.addView(innerContainer);
        addView(previewCard);
    }
    
    /**
     * Apply theme to the preview
     */
    public void applyTheme(Theme theme) {
        if (theme == null) return;
        
        try {
            // Apply card background
            previewCard.setCardBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
            previewCard.setRadius(theme.isRoundedCorners() ? 16f : 0f);
            
            // Apply background gradient
            GradientDrawable backgroundGradient = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                    Color.parseColor(theme.getGradientStart()),
                    Color.parseColor(theme.getGradientEnd())
                }
            );
            backgroundGradient.setCornerRadius(theme.isRoundedCorners() ? 12f : 0f);
            backgroundPreview.setBackground(backgroundGradient);
            
            // Apply color previews
            primaryColorPreview.setBackgroundColor(Color.parseColor(theme.getPrimaryColor()));
            secondaryColorPreview.setBackgroundColor(Color.parseColor(theme.getSecondaryColor()));
            accentColorPreview.setBackgroundColor(Color.parseColor(theme.getAccentColor()));
            
            // Apply text colors
            sampleText.setTextColor(Color.parseColor(theme.getTextColor()));
            secondaryText.setTextColor(Color.parseColor(theme.getTextColorSecondary()));
            
            // Apply corner radius to color previews
            float cornerRadius = theme.isRoundedCorners() ? 8f : 0f;
            applyCornerRadius(primaryColorPreview, cornerRadius);
            applyCornerRadius(secondaryColorPreview, cornerRadius);
            applyCornerRadius(accentColorPreview, cornerRadius);
            
        } catch (Exception e) {
            // Log error but don't crash
            e.printStackTrace();
        }
    }
    
    private void applyCornerRadius(View view, float radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.RECTANGLE);
        drawable.setCornerRadius(radius);
        
        if (view.getBackground() != null && view.getBackground() instanceof GradientDrawable) {
            // Preserve existing color
            try {
                drawable.setColor(((GradientDrawable) view.getBackground()).getColor().getDefaultColor());
            } catch (Exception e) {
                // Fallback: extract color from background
                view.setBackgroundColor(Color.TRANSPARENT);
            }
        }
        
        view.setBackground(drawable);
    }
}
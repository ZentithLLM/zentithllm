package in.nishantapps.zentithllmai.theme;

/**
 * Represents a theme configuration with all visual properties
 */
public class Theme {
    private String name;
    private String tier;
    private String primaryColor;
    private String secondaryColor;
    private String backgroundColor;
    private String surfaceColor;
    private String accentColor;
    private String textColor;
    private String textColorSecondary;
    private String gradientStart;
    private String gradientEnd;
    private String fontFamily;
    private boolean roundedCorners;
    private String animationType;
    private boolean glassEffect;
    private int blurRadius;
    private float opacity;
    private boolean holographicShift;

    // Constructors
    public Theme() {}

    public Theme(String name, String tier, String primaryColor, String secondaryColor,
                 String backgroundColor, String surfaceColor, String accentColor,
                 String textColor, String textColorSecondary, String gradientStart,
                 String gradientEnd, String fontFamily, boolean roundedCorners,
                 String animationType) {
        this.name = name;
        this.tier = tier;
        this.primaryColor = primaryColor;
        this.secondaryColor = secondaryColor;
        this.backgroundColor = backgroundColor;
        this.surfaceColor = surfaceColor;
        this.accentColor = accentColor;
        this.textColor = textColor;
        this.textColorSecondary = textColorSecondary;
        this.gradientStart = gradientStart;
        this.gradientEnd = gradientEnd;
        this.fontFamily = fontFamily;
        this.roundedCorners = roundedCorners;
        this.animationType = animationType != null ? animationType : "none";
        this.glassEffect = false;
        this.blurRadius = 0;
        this.opacity = 1.0f;
        this.holographicShift = false;
    }

    // Getters and Setters
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getTier() { return tier; }
    public void setTier(String tier) { this.tier = tier; }

    public String getPrimaryColor() { return primaryColor; }
    public void setPrimaryColor(String primaryColor) { this.primaryColor = primaryColor; }

    public String getSecondaryColor() { return secondaryColor; }
    public void setSecondaryColor(String secondaryColor) { this.secondaryColor = secondaryColor; }

    public String getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(String backgroundColor) { this.backgroundColor = backgroundColor; }

    public String getSurfaceColor() { return surfaceColor; }
    public void setSurfaceColor(String surfaceColor) { this.surfaceColor = surfaceColor; }

    public String getAccentColor() { return accentColor; }
    public void setAccentColor(String accentColor) { this.accentColor = accentColor; }

    public String getTextColor() { return textColor; }
    public void setTextColor(String textColor) { this.textColor = textColor; }

    public String getTextColorSecondary() { return textColorSecondary; }
    public void setTextColorSecondary(String textColorSecondary) { this.textColorSecondary = textColorSecondary; }

    /**
     * Return the effective gradient start color.
     * If explicit gradientStart is provided return it.
     * For premium/elite themes, if gradientStart isn't provided, default to primaryColor so
     * premium backgrounds are rendered as gradients by ThemeManager which checks these values.
     */
    public String getGradientStart() {
        if (gradientStart != null && !gradientStart.trim().isEmpty()) return gradientStart;
        // If tier implies premium look and primaryColor set, use that as gradient start
        if (isPremium() || isElite()) {
            if (primaryColor != null && !primaryColor.trim().isEmpty()) return primaryColor;
            // fallback to background
            if (backgroundColor != null && !backgroundColor.trim().isEmpty()) return backgroundColor;
        }
        // Default fallback
        return backgroundColor != null ? backgroundColor : "#FFFFFF";
    }

    public void setGradientStart(String gradientStart) { this.gradientStart = gradientStart; }

    /**
     * Return the effective gradient end color.
     * If explicit gradientEnd is provided return it.
     * For premium/elite themes, if gradientEnd isn't provided, default to secondaryColor so
     * premium backgrounds are rendered as gradients by ThemeManager which checks these values.
     */
    public String getGradientEnd() {
        if (gradientEnd != null && !gradientEnd.trim().isEmpty()) return gradientEnd;
        if (isPremium() || isElite()) {
            if (secondaryColor != null && !secondaryColor.trim().isEmpty()) return secondaryColor;
            if (backgroundColor != null && !backgroundColor.trim().isEmpty()) return backgroundColor;
        }
        return backgroundColor != null ? backgroundColor : "#F0F0F0";
    }
    public void setGradientEnd(String gradientEnd) { this.gradientEnd = gradientEnd; }

    public String getFontFamily() { return fontFamily; }
    public void setFontFamily(String fontFamily) { this.fontFamily = fontFamily; }

    public boolean isRoundedCorners() { return roundedCorners; }
    public void setRoundedCorners(boolean roundedCorners) { this.roundedCorners = roundedCorners; }

    public String getAnimationType() { return animationType; }
    public void setAnimationType(String animationType) { this.animationType = animationType; }

    public boolean isGlassEffect() { return glassEffect; }
    public void setGlassEffect(boolean glassEffect) { this.glassEffect = glassEffect; }

    public int getBlurRadius() { return blurRadius; }
    public void setBlurRadius(int blurRadius) { this.blurRadius = blurRadius; }

    public float getOpacity() { return opacity; }
    public void setOpacity(float opacity) { this.opacity = opacity; }

    public boolean isHolographicShift() { return holographicShift; }
    public void setHolographicShift(boolean holographicShift) { this.holographicShift = holographicShift; }

    /**
     * Check if this is a free theme
     */
    public boolean isFree() {
        return "free".equals(tier);
    }

    /**
     * Check if this is a premium theme
     */
    public boolean isPremium() {
        return "premium".equals(tier);
    }

    /**
     * Check if this is an elite theme
     */
    public boolean isElite() {
        return "elite".equals(tier);
    }

    /**
     * Get theme tier display name
     */
    public String getTierDisplayName() {
        switch (tier) {
            case "free": return "Free";
            case "premium": return "Premium";
            case "elite": return "Elite";
            default: return "Unknown";
        }
    }

    @Override
    public String toString() {
        return "Theme{" +
                "name='" + name + '\'' +
                ", tier='" + tier + '\'' +
                ", primaryColor='" + primaryColor + '\'' +
                ", animationType='" + animationType + '\'' +
                '}';
    }
}
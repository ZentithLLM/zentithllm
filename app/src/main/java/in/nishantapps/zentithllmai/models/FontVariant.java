package in.nishantapps.zentithllmai.models;

public class FontVariant {
    private String variantName;
    private String fontUrl;

    public FontVariant(String variantName, String fontUrl) {
        this.variantName = variantName;
        this.fontUrl = fontUrl;
    }

    public String getVariantName() {
        return variantName;
    }

    public void setVariantName(String variantName) {
        this.variantName = variantName;
    }

    public String getFontUrl() {
        return fontUrl;
    }

    public void setFontUrl(String fontUrl) {
        this.fontUrl = fontUrl;
    }

    public String getDisplayName() {
        // Convert variant names to readable format
        switch (variantName) {
            case "regular":
                return "Regular";
            case "italic":
                return "Italic";
            case "100":
                return "Thin";
            case "100italic":
                return "Thin Italic";
            case "200":
                return "Extra Light";
            case "200italic":
                return "Extra Light Italic";
            case "300":
                return "Light";
            case "300italic":
                return "Light Italic";
            case "500":
                return "Medium";
            case "500italic":
                return "Medium Italic";
            case "600":
                return "Semi Bold";
            case "600italic":
                return "Semi Bold Italic";
            case "700":
                return "Bold";
            case "700italic":
                return "Bold Italic";
            case "800":
                return "Extra Bold";
            case "800italic":
                return "Extra Bold Italic";
            case "900":
                return "Black";
            case "900italic":
                return "Black Italic";
            default:
                return variantName;
        }
    }
}

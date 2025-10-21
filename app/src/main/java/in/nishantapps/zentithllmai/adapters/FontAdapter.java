package in.nishantapps.zentithllmai.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.WebView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.models.FontVariant;
import in.nishantapps.zentithllmai.models.GoogleFont;

public class FontAdapter extends RecyclerView.Adapter<FontAdapter.FontViewHolder> {
    private final Context context;
    private final List<GoogleFont> fonts;
    private final OnFontVariantClickListener listener;

    public interface OnFontVariantClickListener {
        void onFontVariantClick(GoogleFont font, FontVariant variant);
    }

    public FontAdapter(Context context, List<GoogleFont> fonts, OnFontVariantClickListener listener) {
        this.context = context;
        this.fonts = fonts;
        this.listener = listener;
    }

    @NonNull
    @Override
    public FontViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.font_item, parent, false);
        return new FontViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull FontViewHolder holder, int position) {
        GoogleFont font = fonts.get(position);
        holder.bind(font);
    }

    @Override
    public int getItemCount() {
        return fonts.size();
    }

    class FontViewHolder extends RecyclerView.ViewHolder {
        private final WebView preview;
        private final TextView fontFamilyName;
        private final RecyclerView fontStyles;

        public FontViewHolder(@NonNull View itemView) {
            super(itemView);
            preview = itemView.findViewById(R.id.preview);
            fontFamilyName = itemView.findViewById(R.id.font_family_name);
            fontStyles = itemView.findViewById(R.id.font_styles);
        }

        public void bind(GoogleFont font) {
            fontFamilyName.setText(font.getFamily());

            // Setup WebView for font preview
            preview.getSettings().setJavaScriptEnabled(true);
            String regularFontUrl = getRegularFontUrl(font);
            if (regularFontUrl != null) {
                String htmlContent = generateFontPreviewHtml(font.getFamily(), regularFontUrl);
                preview.loadDataWithBaseURL(null, htmlContent, "text/html", "UTF-8", null);
            }

            // Setup variants RecyclerView
            List<FontVariant> variants = getFontVariants(font);
            FontVariantAdapter variantAdapter = new FontVariantAdapter(context, variants, variant -> {
                if (listener != null) {
                    listener.onFontVariantClick(font, variant);
                }
            });

            fontStyles.setLayoutManager(new LinearLayoutManager(context));
            fontStyles.setAdapter(variantAdapter);
        }

        private String getRegularFontUrl(GoogleFont font) {
            if (font.getFiles() != null && font.getFiles().containsKey("regular")) {
                return font.getFiles().get("regular");
            } else if (font.getFiles() != null && !font.getFiles().isEmpty()) {
                // Return first available font file
                return font.getFiles().values().iterator().next();
            }
            return null;
        }

        private List<FontVariant> getFontVariants(GoogleFont font) {
            List<FontVariant> variants = new ArrayList<>();
            if (font.getFiles() != null) {
                for (Map.Entry<String, String> entry : font.getFiles().entrySet()) {
                    variants.add(new FontVariant(entry.getKey(), entry.getValue()));
                }
            }
            return variants;
        }

        private String generateFontPreviewHtml(String fontFamily, String fontUrl) {
            return "<!DOCTYPE html>" +
                    "<html>" +
                    "<head>" +
                    "<style>" +
                    "@font-face {" +
                    "  font-family: 'CustomFont';" +
                    "  src: url('" + fontUrl + "');" +
                    "}" +
                    "body {" +
                    "  margin: 0;" +
                    "  padding: 20px;" +
                    "  display: flex;" +
                    "  align-items: center;" +
                    "  justify-content: center;" +
                    "  height: 100%;" +
                    "  background-color: #1a1a1a;" +
                    "}" +
                    ".preview-text {" +
                    "  font-family: 'CustomFont', sans-serif;" +
                    "  font-size: 24px;" +
                    "  color: #ffffff;" +
                    "  text-align: center;" +
                    "}" +
                    "</style>" +
                    "</head>" +
                    "<body>" +
                    "<div class='preview-text'>" + fontFamily + "<br/>The quick brown fox jumps over the lazy dog</div>" +
                    "</body>" +
                    "</html>";
        }
    }

    public void updateFonts(List<GoogleFont> newFonts) {
        this.fonts.clear();
        this.fonts.addAll(newFonts);
        notifyDataSetChanged();
    }
}

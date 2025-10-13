package in.nishantapps.zentithllmai.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.HorizontalScrollView;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

import in.nishantapps.zentithllmai.R;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonVisitor;
import io.noties.markwon.SpannableBuilder;

public class EnhancedMarkdownPlugin extends AbstractMarkwonPlugin {

    private final Context context;

    public static EnhancedMarkdownPlugin create(Context context) {
        return new EnhancedMarkdownPlugin(context);
    }

    private EnhancedMarkdownPlugin(Context context) {
        this.context = context;
    }

    @Override
    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
        builder.on(org.commonmark.node.FencedCodeBlock.class, (visitor, fencedCodeBlock) -> {
            // Custom handling for fenced code blocks
            final String code = fencedCodeBlock.getLiteral();
            final String language = fencedCodeBlock.getInfo();

            if (code != null && !code.trim().isEmpty()) {
                // Create enhanced code block display
                SpannableBuilder spannableBuilder = visitor.builder();

                // Add some spacing before the code block
                spannableBuilder.append("\n");

                // Add a copy indicator with the language
                int headerStart = spannableBuilder.length();
                String header = "📋 " + (language != null && !language.isEmpty() ? language.toUpperCase() : "CODE");
                spannableBuilder.append(header);
                spannableBuilder.append("\n");

                // Apply background to header
                spannableBuilder.setSpan(new CodeBlockBackgroundSpan(context, true),
                    headerStart, spannableBuilder.length(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                // Apply syntax highlighting to the code content
                int codeStart = spannableBuilder.length();
                SpannableStringBuilder codeSpannable = new SpannableStringBuilder(code);
                applySyntaxHighlighting(codeSpannable, language);
                spannableBuilder.append(codeSpannable);
                int codeEnd = spannableBuilder.length();

                // Apply background to code content
                spannableBuilder.setSpan(new CodeBlockBackgroundSpan(context, false),
                    codeStart, codeEnd, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                // Add copy functionality as a clickable span
                spannableBuilder.setSpan(new CopyCodeSpan(context, code), headerStart, headerStart + 1, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);

                spannableBuilder.append("\n");
            }
        });
    }

    private void applySyntaxHighlighting(SpannableStringBuilder spannable, String language) {
        // Apply dark theme colors for better visibility
        if ("java".equalsIgnoreCase(language) || "kotlin".equalsIgnoreCase(language)) {
            // Keywords
            highlightPattern(spannable, "\\b(public|private|protected|class|interface|fun|val|var|if|else|while|for|return|import|package|null|true|false)\\b",
                Color.parseColor("#c678dd"));
            // Strings
            highlightPattern(spannable, "\"([^\"\\\\]|\\\\.)*\"", Color.parseColor("#98c379"));
            // Comments
            highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        } else if ("python".equalsIgnoreCase(language)) {
            // Keywords
            highlightPattern(spannable, "\\b(def|class|if|else|elif|while|for|in|return|import|from|as|None|True|False)\\b",
                Color.parseColor("#c678dd"));
            // Strings
            highlightPattern(spannable, "[\"']([^\"'\\\\]|\\\\.)*[\"']", Color.parseColor("#98c379"));
            // Comments
            highlightPattern(spannable, "#.*", Color.parseColor("#5c6370"));
        } else if ("javascript".equalsIgnoreCase(language) || "typescript".equalsIgnoreCase(language)) {
            // Keywords
            highlightPattern(spannable, "\\b(function|var|let|const|if|else|while|for|return|class|extends|import|export|null|true|false|undefined)\\b",
                Color.parseColor("#c678dd"));
            // Strings
            highlightPattern(spannable, "[\"'`]([^\"'`\\\\]|\\\\.)*[\"'`]", Color.parseColor("#98c379"));
            // Comments
            highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        }

        // Numbers (universal)
        highlightPattern(spannable, "\\b\\d+(\\.\\d+)?\\b", Color.parseColor("#d19a66"));
    }

    private void highlightPattern(SpannableStringBuilder spannable, String pattern, int color) {
        Pattern p = Pattern.compile(pattern, Pattern.MULTILINE);
        Matcher matcher = p.matcher(spannable.toString());

        while (matcher.find()) {
            spannable.setSpan(new ForegroundColorSpan(color),
                matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    public static class CopyCodeSpan extends android.text.style.ClickableSpan {
        private final Context context;
        private final String code;

        public CopyCodeSpan(Context context, String code) {
            this.context = context;
            this.code = code;
        }

        @Override
        public void onClick(@NonNull View widget) {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboardManager != null) {
                ClipData clipData = ClipData.newPlainText("Code", code);
                clipboardManager.setPrimaryClip(clipData);
                Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
            }
        }

        @Override
        public void updateDrawState(@NonNull android.text.TextPaint ds) {
            ds.setColor(Color.parseColor("#60a5fa"));
            ds.setUnderlineText(false);
        }
    }

    // Custom span to create rounded background for code blocks
    public static class CodeBlockBackgroundSpan extends android.text.style.ReplacementSpan {
        private final android.graphics.Paint backgroundPaint;
        private final android.graphics.Paint textPaint;
        private final float cornerRadius;
        private final int padding;
        private final boolean isHeader;
        private final int backgroundColor;

        public CodeBlockBackgroundSpan(Context context, boolean isHeader) {
            this.isHeader = isHeader;
            this.cornerRadius = 12f * context.getResources().getDisplayMetrics().density;
            this.padding = (int) (16f * context.getResources().getDisplayMetrics().density);

            // Initialize backgroundColor using a helper method to avoid compiler warnings
            this.backgroundColor = resolveBackgroundColor(context);

            backgroundPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            backgroundPaint.setColor(this.backgroundColor);

            textPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.parseColor("#e2e8f0"));
            textPaint.setTextSize(14 * context.getResources().getDisplayMetrics().density);
            if (!isHeader) {
                textPaint.setTypeface(android.graphics.Typeface.MONOSPACE);
            }
        }

        private static int resolveBackgroundColor(Context context) {
            try {
                return ContextCompat.getColor(context, R.color.bg_new);
            } catch (Exception e) {
                // Fallback color if resource resolution fails
                return Color.parseColor("#1e293b");
            }
        }

        @Override
        public int getSize(@NonNull android.graphics.Paint paint, CharSequence text, int start, int end,
                          android.graphics.Paint.FontMetricsInt fm) {
            android.graphics.Rect bounds = new android.graphics.Rect();
            textPaint.getTextBounds(text.toString(), start, end, bounds);

            if (fm != null) {
                fm.ascent = bounds.top - padding;
                fm.descent = bounds.bottom + padding;
                fm.top = fm.ascent;
                fm.bottom = fm.descent;
            }

            return bounds.width() + (padding * 2);
        }

        @Override
        public void draw(@NonNull android.graphics.Canvas canvas, CharSequence text, int start, int end,
                        float x, int top, int y, int bottom, @NonNull android.graphics.Paint paint) {

            android.graphics.Rect bounds = new android.graphics.Rect();
            textPaint.getTextBounds(text.toString(), start, end, bounds);

            // Create rounded rectangle background
            android.graphics.RectF rect = new android.graphics.RectF(
                x - padding/2,
                top,
                x + bounds.width() + padding,
                bottom
            );

            // Draw rounded background
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint);

            // Add border for better definition
            android.graphics.Paint borderPaint = new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);
            borderPaint.setColor(Color.parseColor("#334155"));
            borderPaint.setStyle(android.graphics.Paint.Style.STROKE);
            borderPaint.setStrokeWidth(1f);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint);

            // Draw the text
            canvas.drawText(text, start, end, x + padding/2, y, textPaint);
        }
    }

    // Helper method to create custom code block view (for future use)
    public static LinearLayout createCodeBlockView(Context context, String code, String language) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);

        // Create rounded background
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#1e293b"));
        background.setCornerRadius(12f * context.getResources().getDisplayMetrics().density);
        container.setBackground(background);

        int padding = (int) (12 * context.getResources().getDisplayMetrics().density);
        container.setPadding(padding, padding, padding, padding);

        // Header with language and copy button
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        // Language label
        if (language != null && !language.isEmpty()) {
            TextView languageLabel = new TextView(context);
            languageLabel.setText(language.toUpperCase());
            languageLabel.setTextColor(Color.parseColor("#94a3b8"));
            languageLabel.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            languageLabel.setPadding(0, 0, 16, 8);
            header.addView(languageLabel);
        }

        // Spacer
        View spacer = new View(context);
        LinearLayout.LayoutParams spacerParams = new LinearLayout.LayoutParams(0, 0);
        spacerParams.weight = 1;
        spacer.setLayoutParams(spacerParams);
        header.addView(spacer);

        // Copy button
        ImageButton copyButton = new ImageButton(context);
        copyButton.setImageResource(R.drawable.baseline_copy_all_24);
        copyButton.setBackground(null);
        copyButton.setColorFilter(Color.parseColor("#94a3b8"));
        copyButton.setOnClickListener(v -> {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboardManager != null) {
                ClipData clipData = ClipData.newPlainText("Code", code);
                clipboardManager.setPrimaryClip(clipData);
                Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
            }
        });

        header.addView(copyButton);
        container.addView(header);

        // Code content in a horizontal scroll view
        HorizontalScrollView scrollView = new HorizontalScrollView(context);

        TextView codeText = new TextView(context);
        codeText.setText(code);
        codeText.setTextColor(Color.parseColor("#e2e8f0"));
        codeText.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        codeText.setTypeface(android.graphics.Typeface.MONOSPACE);
        codeText.setPadding(0, 8, 0, 0);

        scrollView.addView(codeText);
        container.addView(scrollView);

        return container;
    }
}

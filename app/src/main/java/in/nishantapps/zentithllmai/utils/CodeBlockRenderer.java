package in.nishantapps.zentithllmai.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.style.BackgroundColorSpan;
import android.text.style.ForegroundColorSpan;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;

import org.commonmark.node.FencedCodeBlock;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import in.nishantapps.zentithllmai.R;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonVisitor;
import io.noties.markwon.SpannableBuilder;
import io.noties.markwon.core.CorePlugin;
import io.noties.markwon.syntax.Prism4jTheme;
import io.noties.markwon.syntax.SyntaxHighlightPlugin;

public class CodeBlockRenderer extends AbstractMarkwonPlugin {

    private final Context context;
    private final Map<String, Integer> languageColors;

    public CodeBlockRenderer(Context context) {
        this.context = context;
        this.languageColors = initLanguageColors();
    }

    private Map<String, Integer> initLanguageColors() {
        Map<String, Integer> colors = new HashMap<>();
        colors.put("java", Color.parseColor("#f89820"));
        colors.put("kotlin", Color.parseColor("#7f52ff"));
        colors.put("python", Color.parseColor("#3776ab"));
        colors.put("javascript", Color.parseColor("#f7df1e"));
        colors.put("typescript", Color.parseColor("#3178c6"));
        colors.put("html", Color.parseColor("#e34f26"));
        colors.put("css", Color.parseColor("#1572b6"));
        colors.put("xml", Color.parseColor("#0060ac"));
        colors.put("json", Color.parseColor("#292929"));
        colors.put("sql", Color.parseColor("#336791"));
        colors.put("bash", Color.parseColor("#4eaa25"));
        colors.put("shell", Color.parseColor("#4eaa25"));
        colors.put("c", Color.parseColor("#a8b9cc"));
        colors.put("cpp", Color.parseColor("#00599c"));
        colors.put("csharp", Color.parseColor("#239120"));
        colors.put("php", Color.parseColor("#777bb4"));
        colors.put("ruby", Color.parseColor("#cc342d"));
        colors.put("go", Color.parseColor("#00add8"));
        colors.put("rust", Color.parseColor("#dea584"));
        colors.put("swift", Color.parseColor("#fa7343"));
        return colors;
    }

    @Override
    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
        builder.on(FencedCodeBlock.class, (visitor, fencedCodeBlock) -> {
            // Get the code content and language
            String code = fencedCodeBlock.getLiteral();
            String language = fencedCodeBlock.getInfo();

            if (code == null) code = "";
            if (language == null) language = "";

            // Create a container for the code block
            LinearLayout codeContainer = createCodeBlockContainer(code, language);

            // Add the container to the text view (this is a simplified approach)
            // In practice, you'd need to handle this differently with Markwon's rendering system
            SpannableBuilder spannableBuilder = visitor.builder();

            // Apply syntax highlighting
            Spannable highlightedCode = applySyntaxHighlighting(code, language);

            spannableBuilder.append("\n\n"); // Add some spacing
            spannableBuilder.append(highlightedCode);
            spannableBuilder.append("\n\n");
        });
    }

    private LinearLayout createCodeBlockContainer(String code, String language) {
        LinearLayout container = new LinearLayout(context);
        container.setOrientation(LinearLayout.VERTICAL);

        // Create rounded background
        GradientDrawable background = new GradientDrawable();
        background.setColor(Color.parseColor("#2d3748")); // Dark background
        background.setCornerRadius(12f); // Rounded corners
        container.setBackground(background);
        container.setPadding(16, 16, 16, 16);

        // Header with language and copy button
        LinearLayout header = new LinearLayout(context);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        // Language label
        if (!language.isEmpty()) {
            TextView languageLabel = new TextView(context);
            languageLabel.setText(language.toUpperCase());
            languageLabel.setTextColor(getLanguageColor(language));
            languageLabel.setTextSize(12f);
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
        copyButton.setColorFilter(Color.parseColor("#a0aec0"));
        copyButton.setOnClickListener(v -> copyToClipboard(code));

        LinearLayout.LayoutParams buttonParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
        );
        copyButton.setLayoutParams(buttonParams);
        header.addView(copyButton);

        container.addView(header);

        // Code content
        TextView codeText = new TextView(context);
        codeText.setText(code);
        codeText.setTextColor(Color.parseColor("#e2e8f0"));
        codeText.setTextSize(14f);
        codeText.setTypeface(android.graphics.Typeface.MONOSPACE);
        codeText.setPadding(0, 8, 0, 0);
        container.addView(codeText);

        return container;
    }

    private Spannable applySyntaxHighlighting(String code, String language) {
        SpannableString spannable = new SpannableString(code);

        // Apply different colors based on language
        if ("java".equalsIgnoreCase(language) || "kotlin".equalsIgnoreCase(language)) {
            applyJavaKotlinHighlighting(spannable);
        } else if ("python".equalsIgnoreCase(language)) {
            applyPythonHighlighting(spannable);
        } else if ("javascript".equalsIgnoreCase(language) || "typescript".equalsIgnoreCase(language)) {
            applyJavaScriptHighlighting(spannable);
        } else {
            // Generic highlighting for other languages
            applyGenericHighlighting(spannable);
        }

        // Apply background color for the entire code block
        spannable.setSpan(new BackgroundColorSpan(Color.parseColor("#1a202c")), 0, spannable.length(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);

        return spannable;
    }

    private void applyJavaKotlinHighlighting(SpannableString spannable) {
        String text = spannable.toString();

        // Keywords
        String[] keywords = {"public", "private", "protected", "class", "interface", "fun", "val", "var",
                           "if", "else", "while", "for", "return", "import", "package", "null", "true", "false"};

        for (String keyword : keywords) {
            highlightPattern(spannable, "\\b" + keyword + "\\b", Color.parseColor("#c678dd"));
        }

        // Strings
        highlightPattern(spannable, "\"([^\"\\\\]|\\\\.)*\"", Color.parseColor("#98c379"));

        // Comments
        highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        highlightPattern(spannable, "/\\*[\\s\\S]*?\\*/", Color.parseColor("#5c6370"));

        // Numbers
        highlightPattern(spannable, "\\b\\d+(\\.\\d+)?\\b", Color.parseColor("#d19a66"));
    }

    private void applyPythonHighlighting(SpannableString spannable) {
        String text = spannable.toString();

        // Keywords
        String[] keywords = {"def", "class", "if", "else", "elif", "while", "for", "in", "return",
                           "import", "from", "as", "None", "True", "False", "and", "or", "not"};

        for (String keyword : keywords) {
            highlightPattern(spannable, "\\b" + keyword + "\\b", Color.parseColor("#c678dd"));
        }

        // Strings
        highlightPattern(spannable, "\"([^\"\\\\]|\\\\.)*\"", Color.parseColor("#98c379"));
        highlightPattern(spannable, "'([^'\\\\]|\\\\.)*'", Color.parseColor("#98c379"));

        // Comments
        highlightPattern(spannable, "#.*", Color.parseColor("#5c6370"));

        // Numbers
        highlightPattern(spannable, "\\b\\d+(\\.\\d+)?\\b", Color.parseColor("#d19a66"));
    }

    private void applyJavaScriptHighlighting(SpannableString spannable) {
        String text = spannable.toString();

        // Keywords
        String[] keywords = {"function", "var", "let", "const", "if", "else", "while", "for", "return",
                           "class", "extends", "import", "export", "null", "true", "false", "undefined"};

        for (String keyword : keywords) {
            highlightPattern(spannable, "\\b" + keyword + "\\b", Color.parseColor("#c678dd"));
        }

        // Strings
        highlightPattern(spannable, "\"([^\"\\\\]|\\\\.)*\"", Color.parseColor("#98c379"));
        highlightPattern(spannable, "'([^'\\\\]|\\\\.)*'", Color.parseColor("#98c379"));
        highlightPattern(spannable, "`([^`\\\\]|\\\\.)*`", Color.parseColor("#98c379"));

        // Comments
        highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        highlightPattern(spannable, "/\\*[\\s\\S]*?\\*/", Color.parseColor("#5c6370"));

        // Numbers
        highlightPattern(spannable, "\\b\\d+(\\.\\d+)?\\b", Color.parseColor("#d19a66"));
    }

    private void applyGenericHighlighting(SpannableString spannable) {
        // Strings (double quotes)
        highlightPattern(spannable, "\"([^\"\\\\]|\\\\.)*\"", Color.parseColor("#98c379"));

        // Strings (single quotes)
        highlightPattern(spannable, "'([^'\\\\]|\\\\.)*'", Color.parseColor("#98c379"));

        // Numbers
        highlightPattern(spannable, "\\b\\d+(\\.\\d+)?\\b", Color.parseColor("#d19a66"));

        // Comments (various styles)
        highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        highlightPattern(spannable, "#.*", Color.parseColor("#5c6370"));
        highlightPattern(spannable, "/\\*[\\s\\S]*?\\*/", Color.parseColor("#5c6370"));
    }

    private void highlightPattern(SpannableString spannable, String pattern, int color) {
        Pattern p = Pattern.compile(pattern, Pattern.MULTILINE);
        Matcher matcher = p.matcher(spannable.toString());

        while (matcher.find()) {
            spannable.setSpan(new ForegroundColorSpan(color), matcher.start(), matcher.end(), Spannable.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }

    private int getLanguageColor(String language) {
        return languageColors.getOrDefault(language.toLowerCase(), Color.parseColor("#a0aec0"));
    }

    private void copyToClipboard(String code) {
        ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        ClipData clipData = ClipData.newPlainText("Code", code);
        clipboardManager.setPrimaryClip(clipData);

        Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
    }
}

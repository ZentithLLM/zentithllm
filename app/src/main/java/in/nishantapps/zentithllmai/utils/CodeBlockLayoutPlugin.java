package in.nishantapps.zentithllmai.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.text.SpannableStringBuilder;
import android.text.Spanned;
import android.text.style.ForegroundColorSpan;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.commonmark.node.FencedCodeBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import in.nishantapps.zentithllmai.R;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonVisitor;
import io.noties.markwon.SpannableBuilder;

public class CodeBlockLayoutPlugin extends AbstractMarkwonPlugin {

    private final Context context;
    private final List<CodeBlockInfo> codeBlocks = new ArrayList<>();

    public static CodeBlockLayoutPlugin create(Context context) {
        return new CodeBlockLayoutPlugin(context);
    }

    private CodeBlockLayoutPlugin(Context context) {
        this.context = context;
    }

    @Override
    public void configureVisitor(@NonNull MarkwonVisitor.Builder builder) {
        builder.on(FencedCodeBlock.class, (visitor, fencedCodeBlock) -> {
            final String code = fencedCodeBlock.getLiteral();
            final String language = fencedCodeBlock.getInfo();

            if (code != null && !code.trim().isEmpty()) {
                SpannableBuilder spannableBuilder = visitor.builder();

                // Store code block info for later use
                int codeBlockId = codeBlocks.size();
                codeBlocks.add(new CodeBlockInfo(code, language));

                // Add a placeholder that can be replaced with the actual view
                spannableBuilder.append("\n");
                spannableBuilder.append("🔹 CODE_BLOCK_" + codeBlockId + " 🔹");
                spannableBuilder.append("\n");
            }
        });
    }

    // Method to create code block view using the XML layout
    public View createCodeBlockView(int codeBlockId) {
        if (codeBlockId >= codeBlocks.size()) {
            return null;
        }

        CodeBlockInfo info = codeBlocks.get(codeBlockId);
        LayoutInflater inflater = LayoutInflater.from(context);
        View codeBlockView = inflater.inflate(R.layout.code_block, null);

        TextView languageLabel = codeBlockView.findViewById(R.id.languageLabel);
        TextView codeContent = codeBlockView.findViewById(R.id.codeContent);
        ImageButton copyButton = codeBlockView.findViewById(R.id.copyButton);

        // Set language label
        if (info.language != null && !info.language.isEmpty()) {
            languageLabel.setText(info.language.toUpperCase());
        } else {
            languageLabel.setText("CODE");
        }

        // Apply syntax highlighting and set code content
        SpannableStringBuilder highlightedCode = new SpannableStringBuilder(info.code);
        applySyntaxHighlighting(highlightedCode, info.language);
        codeContent.setText(highlightedCode);

        // Set copy button functionality
        copyButton.setOnClickListener(v -> {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboardManager != null) {
                ClipData clipData = ClipData.newPlainText("Code", info.code);
                clipboardManager.setPrimaryClip(clipData);
                Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
            }
        });

        return codeBlockView;
    }

    // Method to get all code block placeholders from text and replace them with views
    public void replaceCodeBlockPlaceholders(TextView textView, LinearLayout container) {
        String text = textView.getText().toString();
        Pattern pattern = Pattern.compile("🔹 CODE_BLOCK_(\\d+) 🔹");
        Matcher matcher = pattern.matcher(text);

        // Clear existing code block views
        container.removeAllViews();

        // Re-add the text view
        container.addView(textView);

        while (matcher.find()) {
            int codeBlockId = Integer.parseInt(matcher.group(1));
            View codeBlockView = createCodeBlockView(codeBlockId);
            if (codeBlockView != null) {
                container.addView(codeBlockView);
            }
        }

        // Clean up the text by removing placeholders
        String cleanedText = text.replaceAll("🔹 CODE_BLOCK_\\d+ 🔹", "");
        textView.setText(cleanedText);
    }

    // Get code blocks count
    public int getCodeBlocksCount() {
        return codeBlocks.size();
    }

    // Get code block info
    public CodeBlockInfo getCodeBlockInfo(int index) {
        if (index >= 0 && index < codeBlocks.size()) {
            return codeBlocks.get(index);
        }
        return null;
    }

    // Clear stored code blocks (call when recycling views)
    public void clearCodeBlocks() {
        codeBlocks.clear();
    }

    // Data class to store code block information
    public static class CodeBlockInfo {
        public final String code;
        public final String language;

        public CodeBlockInfo(String code, String language) {
            this.code = code;
            this.language = language;
        }
    }

    private static void applySyntaxHighlighting(SpannableStringBuilder spannable, String language) {
        if ("java".equalsIgnoreCase(language) || "kotlin".equalsIgnoreCase(language)) {
            highlightPattern(spannable, "\\b(public|private|protected|class|interface|fun|val|var|if|else|while|for|return|import|package|null|true|false)\\b", Color.parseColor("#c678dd"));
            highlightPattern(spannable, "\"([^\"\\\\]|\\\\.)*\"", Color.parseColor("#98c379"));
            highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        } else if ("python".equalsIgnoreCase(language)) {
            highlightPattern(spannable, "\\b(def|class|if|else|elif|while|for|in|return|import|from|as|None|True|False)\\b", Color.parseColor("#c678dd"));
            highlightPattern(spannable, "[\"']([^\"'\\\\]|\\\\.)*[\"']", Color.parseColor("#98c379"));
            highlightPattern(spannable, "#.*", Color.parseColor("#5c6370"));
        } else if ("javascript".equalsIgnoreCase(language) || "typescript".equalsIgnoreCase(language)) {
            highlightPattern(spannable, "\\b(function|var|let|const|if|else|while|for|return|class|extends|import|export|null|true|false|undefined)\\b", Color.parseColor("#c678dd"));
            highlightPattern(spannable, "[\"'`]([^\"'`\\\\]|\\\\.)*[\"'`]", Color.parseColor("#98c379"));
            highlightPattern(spannable, "//.*", Color.parseColor("#5c6370"));
        }
        highlightPattern(spannable, "\\b\\d+(\\.\\d+)?\\b", Color.parseColor("#d19a66"));
    }

    private static void highlightPattern(SpannableStringBuilder spannable, String pattern, int color) {
        Pattern p = Pattern.compile(pattern, Pattern.MULTILINE);
        Matcher matcher = p.matcher(spannable.toString());
        while (matcher.find()) {
            spannable.setSpan(new ForegroundColorSpan(color), matcher.start(), matcher.end(), Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        }
    }
}

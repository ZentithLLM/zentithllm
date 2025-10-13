package in.nishantapps.zentithllmai.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.text.TextPaint;
import android.text.style.ClickableSpan;
import android.text.style.LineBackgroundSpan;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;

import org.commonmark.node.FencedCodeBlock;

import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.RenderProps;
import io.noties.markwon.SpanFactory;

public class CodeBlockEnhancerPlugin extends AbstractMarkwonPlugin {

    private final Context context;

    public static CodeBlockEnhancerPlugin create(Context context) {
        return new CodeBlockEnhancerPlugin(context);
    }

    private CodeBlockEnhancerPlugin(Context context) {
        this.context = context;
    }

    @Override
    public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
        builder.setFactory(FencedCodeBlock.class, (configuration, renderProps) -> {
            // Try to get the literal and info from renderProps or use empty strings as fallback
            final String literal = renderProps.toString(); // This is a simplified approach
            final String info = ""; // Language info - simplified for now

            return new Object[]{
                new RoundedCodeBlockSpan(context),
                new CodeCopySpan(context, literal, info)
            };
        });
    }

    private void copyToClipboard(String code) {
        ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboardManager != null) {
            ClipData clipData = ClipData.newPlainText("Code", code);
            clipboardManager.setPrimaryClip(clipData);
            Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
        }
    }

    // Rounded background for code blocks
    public static class RoundedCodeBlockSpan implements LineBackgroundSpan {

        private final Paint backgroundPaint;
        private final float cornerRadius;
        private final int padding;

        public RoundedCodeBlockSpan(Context context) {
            this.cornerRadius = 12f * context.getResources().getDisplayMetrics().density;
            this.padding = (int) (8f * context.getResources().getDisplayMetrics().density);

            backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            backgroundPaint.setColor(Color.parseColor("#1e293b")); // Dark background
        }

        @Override
        public void drawBackground(@NonNull Canvas canvas, @NonNull Paint paint,
                                   int left, int right, int top, int baseline, int bottom,
                                   @NonNull CharSequence text, int start, int end, int lineNumber) {

            RectF rect = new RectF(left - padding, top - padding, right + padding, bottom + padding);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint);
        }
    }

    // Copy button functionality
    public static class CodeCopySpan extends ClickableSpan {

        private final Context context;
        private final String codeContent;

        public CodeCopySpan(Context context, String codeContent, String language) {
            this.context = context;
            this.codeContent = codeContent != null ? codeContent : "";
        }

        @Override
        public void onClick(@NonNull View widget) {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboardManager != null) {
                ClipData clipData = ClipData.newPlainText("Code", codeContent);
                clipboardManager.setPrimaryClip(clipData);
                Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
            }
        }

        @Override
        public void updateDrawState(@NonNull TextPaint ds) {
            // Make the copy indicator subtle
            ds.setColor(Color.parseColor("#64748b"));
            ds.setUnderlineText(false);
        }
    }
}

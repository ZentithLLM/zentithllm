package in.nishantapps.zentithllmai.utils;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.text.Layout;
import android.text.Spannable;
import android.text.Spanned;
import android.text.style.ClickableSpan;
import android.text.style.LineBackgroundSpan;
import android.text.style.ReplacementSpan;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import org.commonmark.node.FencedCodeBlock;
import org.commonmark.node.Node;

import java.util.HashMap;
import java.util.Map;

import in.nishantapps.zentithllmai.R;
import io.noties.markwon.AbstractMarkwonPlugin;
import io.noties.markwon.MarkwonConfiguration;
import io.noties.markwon.MarkwonSpansFactory;
import io.noties.markwon.RenderProps;
import io.noties.markwon.SpanFactory;
import io.noties.markwon.core.spans.CodeSpan;
import io.noties.markwon.syntax.Prism4jTheme;
import io.noties.markwon.syntax.SyntaxHighlightPlugin;

public class EnhancedCodeBlockPlugin extends AbstractMarkwonPlugin {

    private final Context context;
    private final Map<String, Integer> languageColors;

    public static EnhancedCodeBlockPlugin create(Context context) {
        return new EnhancedCodeBlockPlugin(context);
    }

    private EnhancedCodeBlockPlugin(Context context) {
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
        return colors;
    }

    @Override
    public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
        builder.setFactory(FencedCodeBlock.class, new SpanFactory() {
            @Nullable
            @Override
            public Object getSpans(@NonNull MarkwonConfiguration configuration, @NonNull RenderProps renderProps) {
                return new Object[] {
                    new EnhancedCodeBlockSpan(context, renderProps)
                };
            }
        });
    }

    public static class EnhancedCodeBlockSpan extends ReplacementSpan implements LineBackgroundSpan {

        private final Context context;
        private final RenderProps renderProps;
        private final Paint backgroundPaint;
        private final Paint borderPaint;
        private final Paint textPaint;
        private final float cornerRadius;
        private final int padding;

        public EnhancedCodeBlockSpan(Context context, RenderProps renderProps) {
            this.context = context;
            this.renderProps = renderProps;
            this.cornerRadius = 12f;
            this.padding = 16;

            // Background paint for code block
            backgroundPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            backgroundPaint.setColor(Color.parseColor("#1e293b")); // Dark blue-gray

            // Border paint
            borderPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            borderPaint.setColor(Color.parseColor("#334155"));
            borderPaint.setStyle(Paint.Style.STROKE);
            borderPaint.setStrokeWidth(2f);

            // Text paint
            textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
            textPaint.setColor(Color.parseColor("#e2e8f0"));
            textPaint.setTextSize(14 * context.getResources().getDisplayMetrics().density);
            textPaint.setTypeface(android.graphics.Typeface.MONOSPACE);
        }

        @Override
        public int getSize(@NonNull Paint paint, CharSequence text, int start, int end, @Nullable Paint.FontMetricsInt fm) {
            if (fm != null) {
                fm.ascent = (int) textPaint.getFontMetricsInt().ascent - padding;
                fm.descent = (int) textPaint.getFontMetricsInt().descent + padding;
                fm.top = fm.ascent;
                fm.bottom = fm.descent;
            }
            return (int) textPaint.measureText(text, start, end) + (padding * 2);
        }

        @Override
        public void draw(@NonNull Canvas canvas, CharSequence text, int start, int end, float x, int top, int y, int bottom, @NonNull Paint paint) {
            // Draw rounded background
            RectF rect = new RectF(x, top, x + getSize(paint, text, start, end, null), bottom);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, borderPaint);

            // Draw text
            canvas.drawText(text, start, end, x + padding, y, textPaint);
        }

        @Override
        public void drawBackground(@NonNull Canvas canvas, @NonNull Paint paint, int left, int right, int top, int baseline, int bottom, @NonNull CharSequence text, int start, int end, int lineNumber) {
            // Draw line background for multi-line code blocks
            RectF rect = new RectF(left, top, right, bottom);
            canvas.drawRoundRect(rect, cornerRadius, cornerRadius, backgroundPaint);
        }
    }

    public static class CopyButtonSpan extends ClickableSpan {

        private final Context context;
        private final String codeContent;

        public CopyButtonSpan(Context context, String codeContent) {
            this.context = context;
            this.codeContent = codeContent;
        }

        @Override
        public void onClick(@NonNull View widget) {
            ClipboardManager clipboardManager = (ClipboardManager) context.getSystemService(Context.CLIPBOARD_SERVICE);
            ClipData clipData = ClipData.newPlainText("Code", codeContent);
            if (clipboardManager != null) {
                clipboardManager.setPrimaryClip(clipData);
                Toast.makeText(context, "Code copied to clipboard!", Toast.LENGTH_SHORT).show();
            }
        }
    }
}

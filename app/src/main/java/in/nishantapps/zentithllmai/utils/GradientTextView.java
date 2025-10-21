package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.content.res.TypedArray;
import android.graphics.LinearGradient;
import android.graphics.Shader;
import android.text.TextPaint;
import android.util.AttributeSet;

import androidx.appcompat.widget.AppCompatTextView;

import in.nishantapps.zentithllmai.R;

public class GradientTextView extends AppCompatTextView {

    private int startColor;
    private int endColor;
    private int angle = 0; // default: left to right

    public GradientTextView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init(attrs);
    }

    public GradientTextView(Context context, AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init(attrs);
    }

    private void init(AttributeSet attrs) {
        TypedArray a = getContext().obtainStyledAttributes(attrs, R.styleable.GradientTextView);
        startColor = a.getColor(R.styleable.GradientTextView_startColor, 0xFFFF6B6B);
        endColor = a.getColor(R.styleable.GradientTextView_endColor, 0xFFFFD93D);
        angle = a.getInt(R.styleable.GradientTextView_angle, 0);
        a.recycle();
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        super.onLayout(changed, left, top, right, bottom);
        if (changed) {
            applyGradient();
        }
    }

    private void applyGradient() {
        TextPaint paint = getPaint();
        float width = getWidth();
        float height = getTextSize();

        float x0 = 0, y0 = 0, x1 = width, y1 = 0;
        if (angle == 90) { x1 = 0; y1 = height; }
        else if (angle == 180) { x0 = width; x1 = 0; }
        else if (angle == 270) { y0 = height; y1 = 0; }

        Shader shader = new LinearGradient(
                x0, y0, x1, y1,
                new int[]{startColor, endColor},
                null,
                Shader.TileMode.CLAMP
        );
        paint.setShader(shader);
        invalidate();
    }
}

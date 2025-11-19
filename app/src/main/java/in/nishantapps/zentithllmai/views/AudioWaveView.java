package in.nishantapps.zentithllmai.views;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.View;
import android.view.animation.LinearInterpolator;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import java.util.Random;

import in.nishantapps.zentithllmai.R;

public class AudioWaveView extends View {

    private Paint paint;
    private float[] waveHeights;
    private float[] targetHeights;
    private int numberOfBars = 50; // Increased for smoother look
    private Random random;
    private ValueAnimator animator;
    private boolean isRecording = false;
    private float currentAmplitude = 0f; // Current audio amplitude (0.0 to 1.0)
    private float minBarHeight = 0.1f; // Minimum bar height (10% of max)

    public AudioWaveView(Context context) {
        super(context);
        init();
    }

    public AudioWaveView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    public AudioWaveView(Context context, @Nullable AttributeSet attrs, int defStyleAttr) {
        super(context, attrs, defStyleAttr);
        init();
    }

    private void init() {
        paint = new Paint();
        paint.setColor(ContextCompat.getColor(getContext(), R.color.text_color));
        paint.setStrokeWidth(6f); // Slightly thinner bars
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setAntiAlias(true);

        waveHeights = new float[numberOfBars];
        targetHeights = new float[numberOfBars];
        random = new Random();

        // Initialize with varied random heights for more organic look
        for (int i = 0; i < numberOfBars; i++) {
            waveHeights[i] = minBarHeight + random.nextFloat() * 0.2f;
            targetHeights[i] = waveHeights[i];
        }
    }

    @Override
    protected void onDraw(@NonNull Canvas canvas) {
        super.onDraw(canvas);

        float width = getWidth();
        float height = getHeight();
        float barWidth = width / numberOfBars;
        float centerY = height / 2;
        float spacing = barWidth * 0.4f; // Add spacing between bars

        for (int i = 0; i < numberOfBars; i++) {
            float x = i * barWidth + barWidth / 2;
            
            // Calculate bar height with minimum height
            float normalizedHeight = Math.max(minBarHeight, waveHeights[i]);
            float barHeight = normalizedHeight * (height / 2) * 0.9f;

            // Draw vertical bar centered
            canvas.drawLine(x, centerY - barHeight, x, centerY + barHeight, paint);
        }
    }

    public void startRecording() {
        isRecording = true;
        if (animator != null && animator.isRunning()) {
            animator.cancel();
        }

        animator = ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(100);
        animator.setRepeatCount(ValueAnimator.INFINITE);
        animator.setInterpolator(new LinearInterpolator());
        animator.addUpdateListener(animation -> {
            if (isRecording) {
                updateWaveHeights();
                invalidate();
            }
        });
        animator.start();
    }

    public void stopRecording() {
        isRecording = false;
        if (animator != null) {
            animator.cancel();
        }

        // Animate all bars to minimum height
        ValueAnimator stopAnimator = ValueAnimator.ofFloat(1f, 0f);
        stopAnimator.setDuration(300);
        stopAnimator.addUpdateListener(animation -> {
            float factor = (float) animation.getAnimatedValue();
            for (int i = 0; i < numberOfBars; i++) {
                waveHeights[i] = minBarHeight + (waveHeights[i] - minBarHeight) * factor;
                targetHeights[i] = minBarHeight;
            }
            invalidate();
        });
        stopAnimator.start();
    }

    private void updateWaveHeights() {
        // Every few frames, generate new target heights for some bars
        for (int i = 0; i < numberOfBars; i++) {
            // Randomly update target heights to create varied pattern
            if (random.nextFloat() < 0.15f) { // 15% chance each frame
                // Create more varied heights like in the image
                float baseHeight = random.nextFloat();
                
                // Apply amplitude scaling
                float amplitudeScale = 0.2f + (currentAmplitude * 0.8f);
                
                // Some bars are taller, some shorter for natural variation
                float variation = random.nextFloat() * random.nextFloat(); // Squared for more short bars
                
                targetHeights[i] = minBarHeight + (baseHeight * variation * amplitudeScale);
            }
            
            // Smoothly interpolate towards target height
            float interpolationSpeed = 0.2f + (random.nextFloat() * 0.1f); // Varied speed
            waveHeights[i] += (targetHeights[i] - waveHeights[i]) * interpolationSpeed;
            
            // Ensure minimum height
            waveHeights[i] = Math.max(minBarHeight, waveHeights[i]);
        }
    }

    /**
     * Set the current audio amplitude to adjust waveform height
     * @param amplitude Value from 0.0 (silent) to 1.0 (maximum)
     */
    public void setAmplitude(float amplitude) {
        // Clamp amplitude between 0 and 1
        this.currentAmplitude = Math.max(0f, Math.min(1f, amplitude));
    }

    public void setColor(int color) {
        paint.setColor(color);
        invalidate();
    }


    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
        }
    }
}


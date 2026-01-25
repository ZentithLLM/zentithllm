package `in`.nishantapps.nexusllm.extra.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import androidx.core.content.ContextCompat
import `in`.nishantapps.nexusllm.R
import java.util.Random
import kotlin.math.max
import kotlin.math.min

class AudioWaveView : View {
    private var paint: Paint? = null
    private val numberOfBars = 50 // Increased for smoother look
    private var waveHeights = FloatArray(numberOfBars)
    private var targetHeights = FloatArray(numberOfBars)
    private var random: Random? = null
    private var animator: ValueAnimator? = null
    private var isRecording = false
    private var currentAmplitude = 0f // Current audio amplitude (0.0 to 1.0)
    private val minBarHeight = 0.1f // Minimum bar height (10% of max)

    constructor(context: Context?) : super(context) {
        init()
    }

    constructor(context: Context?, attrs: AttributeSet?) : super(context, attrs) {
        init()
    }

    constructor(context: Context?, attrs: AttributeSet?, defStyleAttr: Int) : super(
        context,
        attrs,
        defStyleAttr
    ) {
        init()
    }

    private fun init() {
        paint = Paint()
        paint!!.setColor(ContextCompat.getColor(getContext(), R.color.text_color))
        paint!!.setStrokeWidth(6f) // Slightly thinner bars
        paint!!.setStrokeCap(Paint.Cap.ROUND)
        paint!!.setAntiAlias(true)

        random = Random()

        // Initialize with varied random heights for more organic look
        for (i in 0..<numberOfBars) {
            waveHeights[i] = minBarHeight + random!!.nextFloat() * 0.2f
            targetHeights[i] = waveHeights[i]
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val width = getWidth().toFloat()
        val height = getHeight().toFloat()
        val barWidth = width / numberOfBars
        val centerY = height / 2

        for (i in 0..<numberOfBars) {
            val x = i * barWidth + barWidth / 2

            // Calculate bar height with minimum height
            val normalizedHeight = max(minBarHeight, waveHeights[i])
            val barHeight = normalizedHeight * (height / 2) * 0.9f

            // Draw vertical bar centered
            canvas.drawLine(x, centerY - barHeight, x, centerY + barHeight, paint!!)
        }
    }

    fun startRecording() {
        isRecording = true
        if (animator != null && animator!!.isRunning()) {
            animator!!.cancel()
        }

        animator = ValueAnimator.ofFloat(0f, 1f)
        animator!!.setDuration(100)
        animator!!.setRepeatCount(ValueAnimator.INFINITE)
        animator!!.setInterpolator(LinearInterpolator())
        animator!!.addUpdateListener { animation: ValueAnimator? ->
            if (isRecording) {
                updateWaveHeights()
                invalidate()
            }
        }
        animator!!.start()
    }

    fun stopRecording() {
        isRecording = false
        if (animator != null) {
            animator!!.cancel()
        }

        // Animate all bars to minimum height
        val stopAnimator = ValueAnimator.ofFloat(1f, 0f)
        stopAnimator.setDuration(300)
        stopAnimator.addUpdateListener { animation: ValueAnimator? ->
            val factor = animation!!.getAnimatedValue() as Float
            for (i in 0..<numberOfBars) {
                waveHeights[i] = minBarHeight + (waveHeights[i] - minBarHeight) * factor
                targetHeights[i] = minBarHeight
            }
            invalidate()
        }
        stopAnimator.start()
    }

    private fun updateWaveHeights() {
        // Every few frames, generate new target heights for some bars
        for (i in 0..<numberOfBars) {
            // Randomly update target heights to create varied pattern
            if (random!!.nextFloat() < 0.15f) { // 15% chance each frame
                // Create more varied heights like in the image
                val baseHeight = random!!.nextFloat()

                // Apply amplitude scaling
                val amplitudeScale = 0.2f + (currentAmplitude * 0.8f)

                // Some bars are taller, some shorter for natural variation
                val variation =
                    random!!.nextFloat() * random!!.nextFloat() // Squared for more short bars

                targetHeights[i] = minBarHeight + (baseHeight * variation * amplitudeScale)
            }

            // Smoothly interpolate towards target height
            val interpolationSpeed = 0.2f + (random!!.nextFloat() * 0.1f) // Varied speed
            waveHeights[i] += (targetHeights[i] - waveHeights[i]) * interpolationSpeed

            // Ensure minimum height
            waveHeights[i] = max(minBarHeight, waveHeights[i])
        }
    }

    /**
     * Set the current audio amplitude to adjust waveform height
     * @param amplitude Value from 0.0 (silent) to 1.0 (maximum)
     */
    fun setAmplitude(amplitude: Float) {
        // Clamp amplitude between 0 and 1
        this.currentAmplitude = max(0f, min(1f, amplitude))
    }

    fun setColor(color: Int) {
        paint!!.setColor(color)
        invalidate()
    }


    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        if (animator != null) {
            animator!!.cancel()
        }
    }
}

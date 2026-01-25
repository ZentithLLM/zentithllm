package `in`.nishantapps.nexusllm.activities

import android.content.Intent
import android.os.Bundle
import android.view.View
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.viewpager2.widget.ViewPager2
import `in`.nishantapps.nexusllm.R
import `in`.nishantapps.nexusllm.adapters.OnboardingAdapter
import `in`.nishantapps.nexusllm.models.OnboardingItem
import kotlin.math.abs
import kotlin.math.max

class OnBoardingActivity : AppCompatActivity(), OnboardingAdapter.OnboardingListener {
    private var viewPager: ViewPager2? = null
    private var adapter: OnboardingAdapter? = null
    private var onboardingItems: MutableList<OnboardingItem> = ArrayList()
    private var debugTapCount = 0
    private var lastDebugTapTime: Long = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)


        // Check if onboarding has already been completed
        if (this.isOnboardingCompleted) {
            navigateToMain()
            return
        }

        this.enableEdgeToEdge()
        setContentView(R.layout.activity_on_boarding)
        ViewCompat.setOnApplyWindowInsetsListener(
            findViewById(R.id.main)
        ) { v: View, insets: WindowInsetsCompat ->
            val systemBars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars()
            )
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }


        // Add debug menu trigger - tap logo 7 times
        val logoView = findViewById<View>(R.id.viewPager)
        logoView.setOnClickListener { handleDebugTap() }

        viewPager = findViewById(R.id.viewPager)
        setupOnboardingItems()
        setupViewPager()
    }

    private fun handleDebugTap() {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastDebugTapTime > 500) {
            debugTapCount = 0
        }
        lastDebugTapTime = currentTime
        debugTapCount++

        if (debugTapCount == 7) {
            openDebugLogsActivity()
            debugTapCount = 0
        }
    }

    private fun openDebugLogsActivity() {
        val intent = Intent(this, LoggingActivity::class.java)
        startActivity(intent)
    }

    private fun setupOnboardingItems() {
        onboardingItems.add(
            OnboardingItem(
                R.drawable.onboarding_illustration_1,
                "Powerful AI at Your Fingertips",
                "Experience advanced AI language models running directly on your device with unmatched privacy and speed."
            )
        )
        onboardingItems.add(
            OnboardingItem(
                R.drawable.onboarding_illustration_2,
                "Private & Secure",
                "Your conversations stay on your device. No cloud processing, no data collection, complete privacy guaranteed."
            )
        )
        onboardingItems.add(
            OnboardingItem(
                R.drawable.onboarding_illustration_3,
                "Offline & Fast",
                "Works without internet connection. Lightning-fast responses powered by optimized on-device inference."
            )
        )
    }

    private fun setupViewPager() {
        adapter = OnboardingAdapter(onboardingItems, this)
        viewPager!!.setAdapter(adapter)

        // Add page transformer for smooth animations
        viewPager!!.setPageTransformer(ZoomOutPageTransformer())
    }

    override fun onNext(position: Int) {
        if (position < onboardingItems.size - 1) {
            viewPager!!.setCurrentItem(position + 1, true)
        }
    }

    override fun onSkip() {
        completeOnboarding()
    }

    override fun onFinish() {
        completeOnboarding()
    }

    private fun completeOnboarding() {
        val prefs = getSharedPreferences("app_prefs", MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_completed", true).apply()
        navigateToMain()
    }

    private val isOnboardingCompleted: Boolean
        get() {
            val prefs =
                getSharedPreferences("app_prefs", MODE_PRIVATE)
            return prefs.getBoolean("onboarding_completed", false)
        }

    private fun navigateToMain() {
        val intent = Intent(this, ChatActivity::class.java)
        startActivity(intent)
        finish()
    }

    // Custom page transformer for smooth animations
    private class ZoomOutPageTransformer : ViewPager2.PageTransformer {
        override fun transformPage(view: View, position: Float) {
            val pageWidth = view.getWidth()
            val pageHeight = view.getHeight()

            if (position < -1) { // [-Infinity,-1)
                view.setAlpha(0f)
            } else if (position <= 1) { // [-1,1]
                val scaleFactor = max(MIN_SCALE, 1 - abs(position))
                val vertMargin = pageHeight * (1 - scaleFactor) / 2
                val horzMargin = pageWidth * (1 - scaleFactor) / 2

                if (position < 0) {
                    view.setTranslationX(horzMargin - vertMargin / 2)
                } else {
                    view.setTranslationX(-horzMargin + vertMargin / 2)
                }

                view.setScaleX(scaleFactor)
                view.setScaleY(scaleFactor)
                view.setAlpha(MIN_ALPHA + (scaleFactor - MIN_SCALE) / (1 - MIN_SCALE) * (1 - MIN_ALPHA))
            } else { // (1,+Infinity]
                view.setAlpha(0f)
            }
        }

        companion object {
            private const val MIN_SCALE = 0.85f
            private const val MIN_ALPHA = 0.5f
        }
    }
}
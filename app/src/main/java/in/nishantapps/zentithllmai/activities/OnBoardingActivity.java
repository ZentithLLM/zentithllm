package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;

import in.nishantapps.zentithllmai.BuildConfig;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.OnboardingAdapter;
import in.nishantapps.zentithllmai.models.OnboardingItem;

public class OnBoardingActivity extends AppCompatActivity implements OnboardingAdapter.OnboardingListener {

    private ViewPager2 viewPager;
    private OnboardingAdapter adapter;
    private List<OnboardingItem> onboardingItems;
    private int debugTapCount = 0;
    private long lastDebugTapTime = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // Check if onboarding has already been completed
        if (isOnboardingCompleted()) {
            navigateToMain();
            return;
        }
        
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_on_boarding);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        // Add debug menu trigger - tap logo 7 times
        android.view.View logoView = findViewById(R.id.viewPager);
        logoView.setOnClickListener(v -> handleDebugTap());
        
        viewPager = findViewById(R.id.viewPager);
        setupOnboardingItems();
        setupViewPager();
    }
    
    private void handleDebugTap() {
        // SECURITY: Only allow debug tap in debug builds
        if (!BuildConfig.DEBUG) return;

        long currentTime = System.currentTimeMillis();
        if (currentTime - lastDebugTapTime > 500) {
            debugTapCount = 0;
        }
        lastDebugTapTime = currentTime;
        debugTapCount++;
        
        if (debugTapCount == 7) {
            openDebugLogsActivity();
            debugTapCount = 0;
        }
    }
    
    private void openDebugLogsActivity() {
        if (!BuildConfig.DEBUG) return;
        Intent intent = new Intent(this, LoggingActivity.class);
        startActivity(intent);
    }

    private void setupOnboardingItems() {
        onboardingItems = new ArrayList<>();
        onboardingItems.add(new OnboardingItem(
                R.drawable.onboarding_illustration_1,
                "Powerful AI at Your Fingertips",
                "Experience advanced AI language models running directly on your device with unmatched privacy and speed."
        ));
        onboardingItems.add(new OnboardingItem(
                R.drawable.onboarding_illustration_2,
                "Private & Secure",
                "Your conversations stay on your device. No cloud processing, no data collection, complete privacy guaranteed."
        ));
        onboardingItems.add(new OnboardingItem(
                R.drawable.onboarding_illustration_3,
                "Offline & Fast",
                "Works without internet connection. Lightning-fast responses powered by optimized on-device inference."
        ));
    }

    private void setupViewPager() {
        adapter = new OnboardingAdapter(onboardingItems, this);
        viewPager.setAdapter(adapter);

        // Add page transformer for smooth animations
        viewPager.setPageTransformer(new ZoomOutPageTransformer());
    }

    @Override
    public void onNext(int position) {
        if (position < onboardingItems.size() - 1) {
            viewPager.setCurrentItem(position + 1, true);
        }
    }

    @Override
    public void onSkip() {
        completeOnboarding();
    }

    @Override
    public void onFinish() {
        completeOnboarding();
    }

    private void completeOnboarding() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_completed", true).apply();
        navigateToMain();
    }

    private boolean isOnboardingCompleted() {
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        return prefs.getBoolean("onboarding_completed", false);
    }

    private void navigateToMain() {
        Intent intent = new Intent(this, ChatActivity.class);
        startActivity(intent);
        finish();
    }

    // Custom page transformer for smooth animations
    private static class ZoomOutPageTransformer implements ViewPager2.PageTransformer {
        private static final float MIN_SCALE = 0.85f;
        private static final float MIN_ALPHA = 0.5f;

        @Override
        public void transformPage(android.view.View view, float position) {
            int pageWidth = view.getWidth();
            int pageHeight = view.getHeight();

            if (position < -1) { // [-Infinity,-1)
                view.setAlpha(0f);
            } else if (position <= 1) { // [-1,1]
                float scaleFactor = Math.max(MIN_SCALE, 1 - Math.abs(position));
                float vertMargin = pageHeight * (1 - scaleFactor) / 2;
                float horzMargin = pageWidth * (1 - scaleFactor) / 2;

                if (position < 0) {
                    view.setTranslationX(horzMargin - vertMargin / 2);
                } else {
                    view.setTranslationX(-horzMargin + vertMargin / 2);
                }

                view.setScaleX(scaleFactor);
                view.setScaleY(scaleFactor);
                view.setAlpha(MIN_ALPHA + (scaleFactor - MIN_SCALE) / (1 - MIN_SCALE) * (1 - MIN_ALPHA));
            } else { // (1,+Infinity]
                view.setAlpha(0f);
            }
        }
    }
}
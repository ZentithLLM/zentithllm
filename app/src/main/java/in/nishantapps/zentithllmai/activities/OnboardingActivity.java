package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.tracing.Trace;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.MainActivity;
import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.OnboardingAdapter;
import in.nishantapps.zentithllmai.extras.AppStartupInitializer;
import in.nishantapps.zentithllmai.extras.OnboardingItem;

public class OnboardingActivity extends AppCompatActivity {
    private ViewPager2 viewPager;
    private Button nextButton;
    private Button skipButton;
    private TabLayout tabLayout;
    private OnboardingAdapter adapter;
    private List<OnboardingItem> onboardingItems;
    
    // Lazy initialization flags
    private boolean isViewPagerSetup = false;
    private boolean areButtonsSetup = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        Trace.beginSection("OnboardingActivity.onCreate");
        
        super.onCreate(savedInstanceState);
        
        try {
            // Quick check for onboarding completion - do this first
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            boolean onboardingCompleted = prefs.getBoolean("onboarding_completed", false);
            if (onboardingCompleted) {
                startMainActivityAndFinish();
                return;
            }
            
            setContentView(R.layout.activity_onboarding);
            
            // Initialize views immediately needed
            initializeEssentialViews();
            
            // Defer heavy initialization to after layout
            getWindow().getDecorView().post(this::initializeOnboardingContent);
            
        } finally {
            Trace.endSection();
        }
    }
    
    private void initializeEssentialViews() {
        Trace.beginSection("initializeEssentialViews");
        
        try {
            viewPager = findViewById(R.id.viewPager);
            nextButton = findViewById(R.id.nextButton);
            skipButton = findViewById(R.id.skipButton);
            tabLayout = findViewById(R.id.tabLayout);
        } finally {
            Trace.endSection();
        }
    }
    
    private void initializeOnboardingContent() {
        Trace.beginSection("initializeOnboardingContent");
        
        try {
            // Setup onboarding items on background thread
            AppStartupInitializer.getBackgroundExecutor().submit(() -> {
                setupOnboardingItems();
                
                // Switch back to UI thread for view setup
                runOnUiThread(() -> {
                    setupViewPager();
                    setupButtons();
                });
            });
        } finally {
            Trace.endSection();
        }
    }

    private void setupOnboardingItems() {
        onboardingItems = new ArrayList<>();
        onboardingItems.add(new OnboardingItem(
                R.mipmap.ic_launcher_foreground,
                "Welcome to ZentithLLM",
                "Your personal AI assistant powered by advanced language models"
        ));
        onboardingItems.add(new OnboardingItem(
                R.drawable.img,
                "Choose Your Model",
                "Select from various AI models to find the one that best suits your needs"
        ));
        onboardingItems.add(new OnboardingItem(
                R.drawable.chat_naturally,
                "Chat Naturally",
                "Have natural conversations with your AI assistant"
        ));
        onboardingItems.add(new OnboardingItem(
                R.drawable.img_1,
                "Track Performance",
                "Monitor response times and model performance metrics"
        ));
    }

    private void setupViewPager() {
        if (isViewPagerSetup || onboardingItems == null) {
            return;
        }
        
        Trace.beginSection("setupViewPager");
        
        try {
            adapter = new OnboardingAdapter(onboardingItems);
            viewPager.setAdapter(adapter);

            new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
                // Empty implementation as we're using custom tab indicators
            }).attach();

            viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
                @Override
                public void onPageSelected(int position) {
                    super.onPageSelected(position);
                    updateButtonsForPosition(position);
                }
            });
            
            isViewPagerSetup = true;
        } finally {
            Trace.endSection();
        }
    }
    
    private void updateButtonsForPosition(int position) {
        if (position == onboardingItems.size() - 1) {
            nextButton.setText("Get Started");
            skipButton.setVisibility(View.GONE);
        } else {
            nextButton.setText("Next");
            skipButton.setVisibility(View.VISIBLE);
        }
    }

    private void setupButtons() {
        if (areButtonsSetup) {
            return;
        }
        
        Trace.beginSection("setupButtons");
        
        try {
            nextButton.setOnClickListener(v -> {
                if (viewPager.getCurrentItem() + 1 < adapter.getItemCount()) {
                    viewPager.setCurrentItem(viewPager.getCurrentItem() + 1);
                } else {
                    completeOnboarding();
                }
            });

            skipButton.setOnClickListener(v -> completeOnboarding());
            
            areButtonsSetup = true;
        } finally {
            Trace.endSection();
        }
    }

    private void completeOnboarding() {
        Trace.beginSection("completeOnboarding");
        
        try {
            // Save that onboarding has been completed
            SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
            prefs.edit().putBoolean("onboarding_completed", true).apply();

            // Start main activity
            startMainActivityAndFinish();
        } finally {
            Trace.endSection();
        }
    }

    private void startMainActivityAndFinish() {
        Intent intent = new Intent(OnboardingActivity.this, MainActivity.class);
        // Add flags to prevent unnecessary activity stack buildup
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
        
        // Add smooth transition
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
    }
    
    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Clean up view pager callback
        if (viewPager != null) {
            viewPager.clearOnPageChangeCallbacks();
        }
    }
}
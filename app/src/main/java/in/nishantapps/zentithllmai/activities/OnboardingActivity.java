package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.appcompat.app.AppCompatActivity;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

import java.util.ArrayList;
import java.util.List;

import in.nishantapps.zentithllmai.MainActivity;
import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.adapters.OnboardingAdapter;
import in.nishantapps.zentithllmai.extras.OnboardingItem;

public class OnboardingActivity extends AppCompatActivity {
    private ViewPager2 viewPager;
    private Button nextButton;
    private Button skipButton;
    private TabLayout tabLayout;
    private OnboardingAdapter adapter;
    private List<OnboardingItem> onboardingItems;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_onboarding);

        // Check if onboarding has been completed
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean onboardingCompleted = prefs.getBoolean("onboarding_completed", false);
        if (onboardingCompleted) {
            startMainActivity();
            return;
        }

        viewPager = findViewById(R.id.viewPager);
        nextButton = findViewById(R.id.nextButton);
        skipButton = findViewById(R.id.skipButton);
        tabLayout = findViewById(R.id.tabLayout);

        setupOnboardingItems();
        setupViewPager();
        setupButtons();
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
        adapter = new OnboardingAdapter(onboardingItems);
        viewPager.setAdapter(adapter);

        new TabLayoutMediator(tabLayout, viewPager, (tab, position) -> {
            // Empty implementation as we're using custom tab indicators
        }).attach();

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                if (position == onboardingItems.size() - 1) {
                    nextButton.setText("Get Started");
                    skipButton.setVisibility(View.GONE);
                } else {
                    nextButton.setText("Next");
                    skipButton.setVisibility(View.VISIBLE);
                }
            }
        });
    }

    private void setupButtons() {
        nextButton.setOnClickListener(v -> {
            if (viewPager.getCurrentItem() + 1 < adapter.getItemCount()) {
                viewPager.setCurrentItem(viewPager.getCurrentItem() + 1);
            } else {
                completeOnboarding();
            }
        });

        skipButton.setOnClickListener(v -> completeOnboarding());
    }

    private void completeOnboarding() {
        // Save that onboarding has been completed
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        prefs.edit().putBoolean("onboarding_completed", true).apply();

        // Start main activity
        startMainActivity();
    }

    private void startMainActivity() {
        Intent intent = new Intent(OnboardingActivity.this, MainActivity.class);
        startActivity(intent);
        finish();
    }
}
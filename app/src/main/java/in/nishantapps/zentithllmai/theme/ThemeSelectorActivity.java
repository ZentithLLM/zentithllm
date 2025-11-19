package in.nishantapps.zentithllmai.theme;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import in.nishantapps.zentithllmai.R;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Activity for selecting and applying themes
 */
public class ThemeSelectorActivity extends AppCompatActivity implements ThemeAdapter.OnThemeSelectedListener {
    
    private ThemeManager themeManager;
    private RecyclerView recyclerViewFreeThemes;
    private RecyclerView recyclerViewPremiumThemes;
    private RecyclerView recyclerViewEliteThemes;
    private MaterialCardView upgradeCard;
    private MaterialButton buttonUpgrade;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_theme_selector);
        
        // Initialize ThemeManager
        themeManager = ThemeManager.getInstance(this);
        
        // Apply current theme to this activity - TEMPORARILY DISABLED
        // themeManager.applyTheme(this);
        
        initViews();
        setupToolbar();
        setupRecyclerViews();
        setupUpgradeCard();

        // Apply theme to all UI components - TEMPORARILY DISABLED
        // applyThemeToUI();
    }
    
    private void initViews() {
        recyclerViewFreeThemes = findViewById(R.id.recyclerViewFreeThemes);
        recyclerViewPremiumThemes = findViewById(R.id.recyclerViewPremiumThemes);
        recyclerViewEliteThemes = findViewById(R.id.recyclerViewEliteThemes);
        upgradeCard = findViewById(R.id.upgradeCard);
        buttonUpgrade = findViewById(R.id.buttonUpgrade);
    }
    
    private void setupToolbar() {
        LinearLayout toolbar = findViewById(R.id.toolbar);
//        setSupportActionBar(toolbar);
//
//        toolbar.setNavigationOnClickListener(v -> finish());

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Theme Selector");
        }

        // Apply theme to toolbar
        if (themeManager.getCurrentTheme() != null) {
            toolbar.setBackgroundColor(themeManager.getColorFromTheme("primary"));
//            toolbar.setTitleTextColor(themeManager.getColorFromTheme("text"));
        }
    }
    
    /**
     * Calculate the number of columns based on screen width
     */
    private int calculateSpanCount() {
        // Get screen width in dp
        float screenWidthDp = getResources().getDisplayMetrics().widthPixels / getResources().getDisplayMetrics().density;

        // Each theme card should be at least 150dp wide
        int columnWidth = 180; // dp
        int spanCount = (int) (screenWidthDp / columnWidth);

        // Ensure at least 1 column and maximum 4 columns
        return Math.max(1, Math.min(spanCount, 4));
    }

    private void setupRecyclerViews() {
        // Get all themes and categorize them
        Map<String, Theme> allThemes = themeManager.getAllThemes();
        
        List<Theme> freeThemes = new ArrayList<>();
        List<Theme> premiumThemes = new ArrayList<>();
        List<Theme> eliteThemes = new ArrayList<>();
        
        for (Theme theme : allThemes.values()) {
            switch (theme.getTier()) {
                case "free":
                    freeThemes.add(theme);
                    break;
                case "premium":
                    premiumThemes.add(theme);
                    break;
                case "elite":
                    eliteThemes.add(theme);
                    break;
            }
        }
        
        // Calculate span count for grid layout
        int spanCount = calculateSpanCount();

        // Setup Free Themes RecyclerView with GridLayoutManager
        GridLayoutManager freeLayoutManager = new GridLayoutManager(this, spanCount);
        recyclerViewFreeThemes.setLayoutManager(freeLayoutManager);
        recyclerViewFreeThemes.setAdapter(new ThemeAdapter(this, freeThemes, this));
        
        // Setup Premium Themes RecyclerView with GridLayoutManager
        GridLayoutManager premiumLayoutManager = new GridLayoutManager(this, spanCount);
        recyclerViewPremiumThemes.setLayoutManager(premiumLayoutManager);
        recyclerViewPremiumThemes.setAdapter(new ThemeAdapter(this, premiumThemes, this));
        
        // Setup Elite Themes RecyclerView with GridLayoutManager
        GridLayoutManager eliteLayoutManager = new GridLayoutManager(this, spanCount);
        recyclerViewEliteThemes.setLayoutManager(eliteLayoutManager);
        recyclerViewEliteThemes.setAdapter(new ThemeAdapter(this, eliteThemes, this));
    }
    
    private void setupUpgradeCard() {
        // Show/hide upgrade card based on premium status
        boolean isPremium = themeManager.getUserPremiumStatus();
        upgradeCard.setVisibility(isPremium ? View.GONE : View.VISIBLE);
        
        buttonUpgrade.setOnClickListener(v -> {
            showUpgradeDialog();
        });
    }
    
    @Override
    public void onThemeSelected(String themeKey, Theme theme) {
        // Apply the selected theme - TEMPORARILY DISABLED
        // themeManager.applyTheme(this, themeKey);
        
        // Show confirmation
        Toast.makeText(this, "Theme functionality temporarily disabled", Toast.LENGTH_SHORT).show();
        
        // Finish activity and return to previous screen with new theme
        setResult(RESULT_OK);
        finish();
    }
    
    @Override
    public void onUpgradeRequired(Theme theme) {
        showUpgradeDialog(theme);
    }
    
    private void showUpgradeDialog() {
        showUpgradeDialog(null);
    }
    
    private void showUpgradeDialog(Theme theme) {
        String title = theme != null ? 
            "Upgrade Required for " + theme.getName() :
            "Upgrade to Premium";
            
        String message = theme != null ?
            "The " + theme.getName() + " theme requires a premium subscription. Upgrade now to access all premium and elite themes!" :
            "Unlock premium themes including Galaxy, Matrix, Cyberpunk and many more!";
        
        new MaterialAlertDialogBuilder(this)
            .setTitle(title)
            .setMessage(message)
            .setPositiveButton("Upgrade Now", (dialog, which) -> {
                // For demo purposes, just enable premium
                // In a real app, this would launch the billing flow
                enablePremiumForDemo();
            })
            .setNegativeButton("Maybe Later", null)
            .setNeutralButton("Demo Premium", (dialog, which) -> {
                // Enable premium for demo/testing
                enablePremiumForDemo();
            })
            .show();
    }
    
    /**
     * Enable premium status for demo purposes
     * In a real app, this would be handled by the billing system
     */
    private void enablePremiumForDemo() {
        themeManager.setUserPremiumStatus(true);
        
        Toast.makeText(this, "Premium enabled for demo!", Toast.LENGTH_SHORT).show();
        
        // Refresh the UI
        setupUpgradeCard();
        setupRecyclerViews();
    }
    
    /**
     * Apply current theme to all UI elements in the activity
     */
    private void applyThemeToUI() {
        Theme currentTheme = themeManager.getCurrentTheme();
        if (currentTheme == null) return;

        try {
            // Apply background color to root view
            View rootView = findViewById(android.R.id.content);
            if (rootView != null) {
                rootView.setBackgroundColor(themeManager.getColorFromTheme("background"));
            }

            // Apply theme to section title TextViews
            TextView freeSectionTitle = findViewById(R.id.freeSectionTitle);
            if (freeSectionTitle != null) {
                freeSectionTitle.setTextColor(themeManager.getColorFromTheme("text"));
            }

            TextView premiumSectionTitle = findViewById(R.id.premiumSectionTitle);
            if (premiumSectionTitle != null) {
                premiumSectionTitle.setTextColor(themeManager.getColorFromTheme("text"));
            }

            TextView eliteSectionTitle = findViewById(R.id.eliteSectionTitle);
            if (eliteSectionTitle != null) {
                eliteSectionTitle.setTextColor(themeManager.getColorFromTheme("text"));
            }

            // Apply theme to upgrade card
            if (upgradeCard != null) {
                upgradeCard.setCardBackgroundColor(themeManager.getColorFromTheme("surface"));
                upgradeCard.setRadius(currentTheme.isRoundedCorners() ? 16f : 4f);
                upgradeCard.setStrokeColor(themeManager.getColorFromTheme("primary"));
            }

        } catch (Exception e) {
            android.util.Log.e("ThemeSelectorActivity", "Error applying theme to UI", e);
        }
    }

    /**
     * Recursively apply theme to all child views
     */
    private void applyThemeToViewGroup(android.view.ViewGroup viewGroup) {
        for (int i = 0; i < viewGroup.getChildCount(); i++) {
            View child = viewGroup.getChildAt(i);

            if (child instanceof android.widget.TextView) {
                android.widget.TextView textView = (android.widget.TextView) child;
                // Apply text color for section headers and other text views
                if (textView.getId() != R.id.buttonUpgrade &&
                    textView.getTextSize() > 14 * getResources().getDisplayMetrics().scaledDensity) {
                    textView.setTextColor(themeManager.getColorFromTheme("text"));
                }
            } else if (child instanceof android.view.ViewGroup) {
                applyThemeToViewGroup((android.view.ViewGroup) child);
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Reapply theme in case it was changed elsewhere - TEMPORARILY DISABLED
        // themeManager.applyTheme(this);
    }
}
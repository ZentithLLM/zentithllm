package in.nishantapps.zentithllmai.theme;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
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
        
        // Apply current theme to this activity
        themeManager.applyTheme(this);
        
        initViews();
        setupToolbar();
        setupRecyclerViews();
        setupUpgradeCard();
    }
    
    private void initViews() {
        recyclerViewFreeThemes = findViewById(R.id.recyclerViewFreeThemes);
        recyclerViewPremiumThemes = findViewById(R.id.recyclerViewPremiumThemes);
        recyclerViewEliteThemes = findViewById(R.id.recyclerViewEliteThemes);
        upgradeCard = findViewById(R.id.upgradeCard);
        buttonUpgrade = findViewById(R.id.buttonUpgrade);
    }
    
    private void setupToolbar() {
        MaterialToolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        
        toolbar.setNavigationOnClickListener(v -> {
            finish();
        });
        
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Theme Selector");
        }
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
        
        // Setup Free Themes RecyclerView
        recyclerViewFreeThemes.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewFreeThemes.setAdapter(new ThemeAdapter(this, freeThemes, this));
        
        // Setup Premium Themes RecyclerView
        recyclerViewPremiumThemes.setLayoutManager(new LinearLayoutManager(this));
        recyclerViewPremiumThemes.setAdapter(new ThemeAdapter(this, premiumThemes, this));
        
        // Setup Elite Themes RecyclerView
        recyclerViewEliteThemes.setLayoutManager(new LinearLayoutManager(this));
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
        // Apply the selected theme
        themeManager.applyTheme(this, themeKey);
        
        // Show confirmation
        Toast.makeText(this, "Applied " + theme.getName() + " theme", Toast.LENGTH_SHORT).show();
        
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
    
    @Override
    protected void onResume() {
        super.onResume();
        // Reapply theme in case it was changed elsewhere
        themeManager.applyTheme(this);
    }
}
package in.nishantapps.zentithllmai.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.LanguageSelectorBottomSheet;
import in.nishantapps.zentithllmai.theme.ThemeManager;
import in.nishantapps.zentithllmai.theme.ThemeSelectorActivity;
import in.nishantapps.zentithllmai.theme.Theme;

public class SettingsActivity extends AppCompatActivity {

    private static final int THEME_SELECTOR_REQUEST_CODE = 1001;
    private ThemeManager themeManager;
    private TextView textCurrentTheme;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_settings);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        
        // Initialize theme manager
        themeManager = ThemeManager.getInstance(this);
        
        // Apply current theme - TEMPORARILY DISABLED
        // themeManager.applyTheme(this);
        
        // Setup UI
        setupViews();
    }
    
    private void setupViews() {
        // Language settings
        findViewById(R.id.languageSettings).setOnClickListener(v -> showLanguageSelectorBottomSheet());
        
        // Theme settings
        textCurrentTheme = findViewById(R.id.textCurrentTheme);
        updateCurrentThemeText();
        
        CardView themeSettings = findViewById(R.id.themeSettings);
        themeSettings.setOnClickListener(v -> {
            Intent intent = new Intent(this, ThemeSelectorActivity.class);
            startActivityForResult(intent, THEME_SELECTOR_REQUEST_CODE);
        });
        
        // Back button
        findViewById(R.id.imageView5).setOnClickListener(v -> finish());
    }
    
    private void updateCurrentThemeText() {
        Theme currentTheme = themeManager.getCurrentTheme();
        if (currentTheme != null) {
            textCurrentTheme.setText(currentTheme.getName() + " Theme");
        } else {
            textCurrentTheme.setText("Default Theme");
        }
    }
    
    private void showLanguageSelectorBottomSheet() {
        Log.d("SettingsActivity", "showLanguageSelectorBottomSheet() called");
        LanguageSelectorBottomSheet bottomSheet = LanguageSelectorBottomSheet.newInstance();

        // Set language selection listener
        bottomSheet.setOnLanguageSelectedListener(language -> {
            Log.d("SettingsActivity", "Language selected: " + language.getLanguageName() + " (" + language.getLanguageCode() + ")");

            // You can add any additional logic here when a language is selected
            // For example, update UI to show the selected language
            Toast.makeText(this, "Language changed to: " + language.getLanguageName(), Toast.LENGTH_SHORT).show();
        });

        // Show the bottom sheet
        bottomSheet.show(getSupportFragmentManager(), "LanguageSelectorBottomSheet");
    }
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == THEME_SELECTOR_REQUEST_CODE && resultCode == RESULT_OK) {
            // Theme was changed, update the UI - TEMPORARILY DISABLED
            // themeManager.applyTheme(this);
            updateCurrentThemeText();
            Toast.makeText(this, "Theme applied!", Toast.LENGTH_SHORT).show();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Reapply theme in case it was changed elsewhere - TEMPORARILY DISABLED
        // themeManager.applyTheme(this);
        updateCurrentThemeText();
    }
}
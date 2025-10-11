package in.nishantapps.zentithllmai.activities;

import android.os.Bundle;
import android.util.Log;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.LanguageSelectorBottomSheet;

public class SettingsActivity extends AppCompatActivity {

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
        findViewById(R.id.languageSettings).setOnClickListener(v -> showLanguageSelectorBottomSheet());
    }
    private void showLanguageSelectorBottomSheet() {
        Log.d("NewUIActivity", "showLanguageSelectorBottomSheet() called");
        LanguageSelectorBottomSheet bottomSheet = LanguageSelectorBottomSheet.newInstance();

        // Set language selection listener
        bottomSheet.setOnLanguageSelectedListener(language -> {
            Log.d("NewUIActivity", "Language selected: " + language.getLanguageName() + " (" + language.getLanguageCode() + ")");

            // You can add any additional logic here when a language is selected
            // For example, update UI to show the selected language
            Toast.makeText(this, "Language changed to: " + language.getLanguageName(), Toast.LENGTH_SHORT).show();
        });

        // Show the bottom sheet
        bottomSheet.show(getSupportFragmentManager(), "LanguageSelectorBottomSheet");
    }

}
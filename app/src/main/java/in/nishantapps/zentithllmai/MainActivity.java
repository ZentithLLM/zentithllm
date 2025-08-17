package in.nishantapps.zentithllmai;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.os.Handler;
import android.widget.*;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.firebase.remoteconfig.FirebaseRemoteConfig;
import com.google.firebase.remoteconfig.FirebaseRemoteConfigSettings;

import in.nishantapps.zentithllmai.activities.ChatActivity;
import in.nishantapps.zentithllmai.activities.NewUIActivity;
import in.nishantapps.zentithllmai.extras.TermsBottomSheetDialog;

public class MainActivity extends AppCompatActivity {


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        FirebaseRemoteConfig mFirebaseRemoteConfig = FirebaseRemoteConfig.getInstance();

        FirebaseRemoteConfigSettings configSettings = new FirebaseRemoteConfigSettings.Builder()
                .setMinimumFetchIntervalInSeconds(0) // change for dev
                .build();
        mFirebaseRemoteConfig.setConfigSettingsAsync(configSettings);
        mFirebaseRemoteConfig.setDefaultsAsync(R.xml.remote_config_defaults);

// Fetch and apply
        mFirebaseRemoteConfig.fetchAndActivate()
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        String activeIcon = mFirebaseRemoteConfig.getString("active_icon");
                        applyIcon(activeIcon);  // our function
                    }
                });

        // Check if terms have been accepted
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        boolean termsAccepted = prefs.getBoolean("terms_accepted", false);

        if (!termsAccepted) {
            // Show terms and conditions
            TermsBottomSheetDialog termsDialog = TermsBottomSheetDialog.newInstance();
            termsDialog.show(getSupportFragmentManager(), "terms_dialog");
        } else {
            // Proceed to ChatActivity
            proceedToChatActivity();
        }
    }

    public void applyIcon(String iconKey) {
        String packageName = getPackageName();
        PackageManager pm = getPackageManager();

        String enableAlias = null, disableAlias = null;

        if (iconKey.equals("indian_independence")) {
            enableAlias = packageName + ".icon_indian_independence";
            disableAlias = packageName + ".icon_default";
        } else {
            enableAlias = packageName + ".icon_default";
            disableAlias = packageName + ".icon_indian_independence";
        }

        // Disable old
        pm.setComponentEnabledSetting(
                new ComponentName(this, disableAlias),
                PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
                PackageManager.DONT_KILL_APP
        );

        // Enable new
        pm.setComponentEnabledSetting(
                new ComponentName(this, enableAlias),
                PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                PackageManager.DONT_KILL_APP
        );

        // Restart launcher to reflect change
    }


    private void proceedToChatActivity() {
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            Intent intent = new Intent(MainActivity.this, NewUIActivity.class);
            startActivity(intent);
            finish();
        }, 5000);
    }
}

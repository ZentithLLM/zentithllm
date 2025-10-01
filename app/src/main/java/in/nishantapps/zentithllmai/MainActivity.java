package in.nishantapps.zentithllmai;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
<<<<<<< HEAD
import android.widget.TextView;
=======
>>>>>>> origin/master

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

<<<<<<< HEAD
import in.nishantapps.zentithllmai.activities.LanguageSelectionActivity;
import in.nishantapps.zentithllmai.activities.NewUIActivity;
import in.nishantapps.zentithllmai.extras.TermsBottomSheetDialog;
import in.nishantapps.zentithllmai.utils.LanguageUtils;

public class MainActivity extends AppCompatActivity {
    TextView tagline;
=======
import in.nishantapps.zentithllmai.activities.NewUIActivity;
import in.nishantapps.zentithllmai.extras.TermsBottomSheetDialog;

public class MainActivity extends AppCompatActivity {


>>>>>>> origin/master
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
<<<<<<< HEAD

        tagline = findViewById(R.id.tagline);

        String taglineOnBoard = LanguageUtils.getTranslation(MainActivity.this, "splash_screen[0].splash_screen_tagline");

        if(taglineOnBoard != null && !taglineOnBoard.isEmpty()){
            tagline.setText(taglineOnBoard);
        }
=======
>>>>>>> origin/master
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



    private void proceedToChatActivity() {
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            Intent intent = new Intent(MainActivity.this, NewUIActivity.class);
            startActivity(intent);
            finish();
        }, 5000);
    }
}

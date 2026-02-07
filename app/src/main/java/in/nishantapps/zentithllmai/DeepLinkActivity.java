package in.nishantapps.zentithllmai;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.widget.Toast;

public class DeepLinkActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        handleIntent(getIntent());
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        handleIntent(intent);
    }

    private void handleIntent(Intent intent) {
        if (Intent.ACTION_VIEW.equals(intent.getAction()) && intent.getData() != null) {
            // Forward this to ModelDownloadActivity in the dynamic feature module
            Intent destinationIntent = new Intent();
            destinationIntent.setClassName(this, "in.nishantapps.nexusllm.activities.ModelDownloadActivity");
            destinationIntent.setAction(Intent.ACTION_VIEW);
            destinationIntent.setData(intent.getData());
            // Clear top to ensure fresh start or use singleTask behavior if defined in manifest
            destinationIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);

            try {
                startActivity(destinationIntent);
            } catch (Exception e) {
                // If module is not installed or activity not found
                Toast.makeText(this, "NexusLLM module not installed or unavailable.", Toast.LENGTH_LONG).show();
            }
        }
        // This activity should not stay in back stack or show UI
        finish();
    }
}


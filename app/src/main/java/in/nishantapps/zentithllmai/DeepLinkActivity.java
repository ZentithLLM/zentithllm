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
            android.net.Uri data = intent.getData();
            if ("oauth-callback".equals(data.getHost())) {
                String code = data.getQueryParameter("code");
                String state = data.getQueryParameter("state");

                if (code != null) {
                    Toast.makeText(this, "Authentication successful", Toast.LENGTH_SHORT).show();
                    try {
                        // Forward to ModelBrowserActivity for resume
                        Intent authIntent = new Intent();
                        authIntent.setClassName(this, "in.nishantapps.nexusllm.activities.ModelBrowserActivity");
                        authIntent.setAction(Intent.ACTION_VIEW);
                        authIntent.putExtra("oauth_code", code);
                        authIntent.putExtra("oauth_state", state);
                        authIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                        startActivity(authIntent);
                    } catch (Exception e) {
                        Toast.makeText(this, "Could not open model browser", Toast.LENGTH_SHORT).show();
                    }
                } else {
                    Toast.makeText(this, "Authentication failed", Toast.LENGTH_SHORT).show();
                }
            } else {
                // Forward this to ModelDownloadActivity for generic downloads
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
        }
        // This activity should not stay in back stack or show UI
        finish();
    }
}


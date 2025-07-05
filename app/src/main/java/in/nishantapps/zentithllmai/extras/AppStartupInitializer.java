package in.nishantapps.zentithllmai.extras;

import android.content.Context;
import androidx.startup.Initializer;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class AppStartupInitializer implements Initializer<AppStartupInitializer> {

    private static final ExecutorService backgroundExecutor = Executors.newCachedThreadPool();

    @Override
    public AppStartupInitializer create(Context context) {
        // Initialize background tasks
        backgroundExecutor.submit(() -> {
            // Pre-warm Firebase
            try {
                com.google.firebase.FirebaseApp.initializeApp(context);
            } catch (Exception e) {
                AppLogger.getInstance().log("Firebase initialization warning: " + e.getMessage());
            }

            // Pre-check models directory
            try {
                java.io.File llmsDir = new java.io.File(context.getFilesDir(), "llms");
                if (!llmsDir.exists()) {
                    llmsDir.mkdirs();
                }
            } catch (Exception e) {
                AppLogger.getInstance().log("Models directory creation warning: " + e.getMessage());
            }
        });

        return this;
    }

    @Override
    public List<Class<? extends Initializer<?>>> dependencies() {
        return Collections.emptyList();
    }

    public static ExecutorService getBackgroundExecutor() {
        return backgroundExecutor;
    }
}
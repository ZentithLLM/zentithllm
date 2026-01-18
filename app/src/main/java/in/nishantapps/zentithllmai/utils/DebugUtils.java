package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.content.Intent;

import in.nishantapps.zentithllmai.activities.LoggingActivity;
import in.nishantapps.zentithllmai.BuildConfig;

/**
 * Debug utility to manage debug features and access
 */
public class DebugUtils {
    
    private static final String DEBUG_PREF = "debug_settings";
    private static final String DEBUG_ENABLED_KEY = "debug_enabled";
    
    /**
     * Open debug logs activity
     */
    public static void openDebugLogs(Context context) {
        // SECURITY: Only allow debug logs in debug builds
        if (!BuildConfig.DEBUG) {
            return;
        }

        Intent intent = new Intent(context, LoggingActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        context.startActivity(intent);
    }
    
    /**
     * Check if debug mode is enabled
     */
    public static boolean isDebugEnabled(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(DEBUG_PREF, Context.MODE_PRIVATE);
        return prefs.getBoolean(DEBUG_ENABLED_KEY, false);
    }
    
    /**
     * Enable debug mode
     */
    public static void enableDebug(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(DEBUG_PREF, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(DEBUG_ENABLED_KEY, true).apply();
    }
    
    /**
     * Disable debug mode
     */
    public static void disableDebug(Context context) {
        android.content.SharedPreferences prefs = context.getSharedPreferences(DEBUG_PREF, Context.MODE_PRIVATE);
        prefs.edit().putBoolean(DEBUG_ENABLED_KEY, false).apply();
    }
}

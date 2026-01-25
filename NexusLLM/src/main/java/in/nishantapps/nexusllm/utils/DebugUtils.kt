package `in`.nishantapps.nexusllm.utils

import android.content.Context
import android.content.Intent
import `in`.nishantapps.nexusllm.activities.LoggingActivity

/**
 * Debug utility to manage debug features and access
 */
object DebugUtils {
    private const val DEBUG_PREF = "debug_settings"
    private const val DEBUG_ENABLED_KEY = "debug_enabled"

    /**
     * Open debug logs activity
     */
    fun openDebugLogs(context: Context) {
        val intent: Intent = Intent(context, LoggingActivity::class.java)
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /**
     * Check if debug mode is enabled
     */
    fun isDebugEnabled(context: Context): Boolean {
        val prefs = context.getSharedPreferences(DEBUG_PREF, Context.MODE_PRIVATE)
        return prefs.getBoolean(DEBUG_ENABLED_KEY, false)
    }

    /**
     * Enable debug mode
     */
    fun enableDebug(context: Context) {
        val prefs = context.getSharedPreferences(DEBUG_PREF, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(DEBUG_ENABLED_KEY, true).apply()
    }

    /**
     * Disable debug mode
     */
    fun disableDebug(context: Context) {
        val prefs = context.getSharedPreferences(DEBUG_PREF, Context.MODE_PRIVATE)
        prefs.edit().putBoolean(DEBUG_ENABLED_KEY, false).apply()
    }
}

package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class LanguageUtils {
    
    private static final String PREFS_NAME = "LanguagePrefs";
    private static final String SELECTED_LANGUAGE_KEY = "selected_language";
    private static final String DEFAULT_LANGUAGE = "en_US";

    // Simple in-memory cache to avoid repeatedly reading the translation file
    private static String cachedLanguageCode = null;
    private static String cachedLanguageJson = null;

    // Listener support for live language change updates
    public interface LanguageChangeListener {
        void onLanguageChanged(String newLanguageCode);
    }

    private static final List<WeakReference<LanguageChangeListener>> languageChangeListeners = new ArrayList<>();

    public static void registerLanguageChangeListener(LanguageChangeListener listener) {
        if (listener == null) return;
        synchronized (LanguageUtils.class) {
            // Avoid duplicates
            for (WeakReference<LanguageChangeListener> ref : languageChangeListeners) {
                LanguageChangeListener l = ref.get();
                if (l == listener) return;
            }
            languageChangeListeners.add(new WeakReference<>(listener));
        }
    }

    public static void unregisterLanguageChangeListener(LanguageChangeListener listener) {
        if (listener == null) return;
        synchronized (LanguageUtils.class) {
            for (int i = languageChangeListeners.size() - 1; i >= 0; i--) {
                LanguageChangeListener l = languageChangeListeners.get(i).get();
                if (l == null || l == listener) {
                    languageChangeListeners.remove(i);
                }
            }
        }
    }

    private static void notifyLanguageChanged(String newLanguageCode) {
        synchronized (LanguageUtils.class) {
            for (int i = languageChangeListeners.size() - 1; i >= 0; i--) {
                LanguageChangeListener l = languageChangeListeners.get(i).get();
                if (l == null) {
                    languageChangeListeners.remove(i);
                } else {
                    try {
                        l.onLanguageChanged(newLanguageCode);
                    } catch (Exception ignored) {}
                }
            }
        }
    }

    /**
     * Get the currently selected language code
     */
    public static String getSelectedLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getString(SELECTED_LANGUAGE_KEY, DEFAULT_LANGUAGE);
    }

    /**
     * Set the selected language code
     */
    public static void setSelectedLanguage(Context context, String languageCode) {
        if (languageCode == null || languageCode.isEmpty()) return;
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String previous = prefs.getString(SELECTED_LANGUAGE_KEY, DEFAULT_LANGUAGE);
        if (previous != null && previous.equalsIgnoreCase(languageCode)) {
            // No change; skip
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(SELECTED_LANGUAGE_KEY, languageCode);
        editor.apply();

        // Invalidate cache
        synchronized (LanguageUtils.class) {
            cachedLanguageCode = null;
            cachedLanguageJson = null;
        }
        // Notify listeners for immediate UI refresh
        notifyLanguageChanged(languageCode);
    }

    /**
     * Get the complete JSON content of the current language translation file
     */
    public static String getCurrentLanguageJson(Context context) {
        String selectedLanguage = getSelectedLanguage(context);
        synchronized (LanguageUtils.class) {
            if (selectedLanguage.equalsIgnoreCase(cachedLanguageCode) && cachedLanguageJson != null) {
                return cachedLanguageJson;
            }
        }

        String locale = selectedLanguage.toLowerCase();
        File translationFile = new File(context.getFilesDir(), "translations/" + locale + "/translation.json");
        if (!translationFile.exists()) {
            return null;
        }
        try (FileInputStream fis = new FileInputStream(translationFile)) {
            byte[] data = new byte[(int) translationFile.length()];
            if (fis.read(data) > 0) {
                String json = new String(data, StandardCharsets.UTF_8);
                synchronized (LanguageUtils.class) {
                    cachedLanguageCode = selectedLanguage;
                    cachedLanguageJson = json;
                }
                return json;
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return null;
    }

    /**
     * Universal translation method - works with any JSON structure
     * Supports dot notation for nested access: "onboarding.0.title"
     * Supports array access: "splash_screen[0].splash_screen_tagline"
     */
    public static String getTranslation(Context context, String keyPath) {
        return getTranslation(context, keyPath, keyPath);
    }

    /**
     * Universal translation method with custom default value
     */
    public static String getTranslation(Context context, String keyPath, String defaultValue) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) {
            return defaultValue;
        }
        
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            Object result = getValueByPath(jsonObject, keyPath);
            return result != null ? result.toString() : defaultValue;
        } catch (Exception e) {
            e.printStackTrace();
            return defaultValue;
        }
    }

    /**
     * Get value from JSON using flexible path notation
     * Supports:
     * - Simple keys: "title"
     * - Dot notation: "user.profile.name"
     * - Array notation: "items[0]" or "items.0"
     * - Mixed: "onboarding[0].title" or "onboarding.0.title"
     */
    private static Object getValueByPath(Object jsonData, String path) {
        if (jsonData == null || path == null || path.isEmpty()) {
            return null;
        }

        // Handle array notation [0] -> .0
        path = path.replaceAll("\\[(\\d+)\\]", ".$1");
        
        String[] parts = path.split("\\.");
        Object current = jsonData;
        
        for (String part : parts) {
            if (current == null) {
                return null;
            }
            
            try {
                if (current instanceof JSONObject) {
                    JSONObject obj = (JSONObject) current;
                    current = obj.opt(part);
                } else if (current instanceof JSONArray) {
                    JSONArray arr = (JSONArray) current;
                    int index = Integer.parseInt(part);
                    current = arr.opt(index);
                } else {
                    return null;
                }
            } catch (NumberFormatException e) {
                // If part is not a number but current is array, search by key
                if (current instanceof JSONArray) {
                    JSONArray arr = (JSONArray) current;
                    for (int i = 0; i < arr.length(); i++) {
                        Object item = arr.opt(i);
                        if (item instanceof JSONObject) {
                            JSONObject obj = (JSONObject) item;
                            if (obj.has(part)) {
                                current = obj.opt(part);
                                break;
                            }
                        }
                    }
                } else {
                    return null;
                }
            } catch (Exception e) {
                return null;
            }
        }
        
        return current;
    }

    /**
     * Search for a key anywhere in the JSON structure (fallback method)
     */
    public static String searchTranslation(Context context, String key) {
        return searchTranslation(context, key, key);
    }

    /**
     * Search for a key anywhere in the JSON structure with default value
     */
    public static String searchTranslation(Context context, String key, String defaultValue) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) {
            return defaultValue;
        }
        
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            Object result = searchInJsonRecursively(jsonObject, key);
            return result != null ? result.toString() : defaultValue;
        } catch (Exception e) {
            e.printStackTrace();
            return defaultValue;
        }
    }

    /**
     * Recursively search for a key in any JSON structure
     */
    private static Object searchInJsonRecursively(Object jsonData, String key) {
        if (jsonData == null) {
            return null;
        }
        
        try {
            if (jsonData instanceof JSONObject) {
                JSONObject obj = (JSONObject) jsonData;
                
                // Direct key match
                if (obj.has(key)) {
                    return obj.get(key);
                }
                
                // Search in nested objects
                Iterator<String> keys = obj.keys();
                while (keys.hasNext()) {
                    String currentKey = keys.next();
                    Object value = obj.get(currentKey);
                    Object result = searchInJsonRecursively(value, key);
                    if (result != null) {
                        return result;
                    }
                }
            } else if (jsonData instanceof JSONArray) {
                JSONArray arr = (JSONArray) jsonData;
                for (int i = 0; i < arr.length(); i++) {
                    Object result = searchInJsonRecursively(arr.get(i), key);
                    if (result != null) {
                        return result;
                    }
                }
            }
        } catch (Exception e) {
            // Continue searching
        }
        
        return null;
    }

    /**
     * Get all keys from JSON (useful for debugging or dynamic UI generation)
     */
    public static List<String> getAllKeys(Context context) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) {
            return new ArrayList<>();
        }
        
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            List<String> keys = new ArrayList<>();
            collectAllKeys(jsonObject, "", keys);
            return keys;
        } catch (Exception e) {
            e.printStackTrace();
            return new ArrayList<>();
        }
    }

    /**
     * Recursively collect all keys with their full paths
     */
    private static void collectAllKeys(Object jsonData, String prefix, List<String> keys) {
        try {
            if (jsonData instanceof JSONObject) {
                JSONObject obj = (JSONObject) jsonData;
                Iterator<String> keyIterator = obj.keys();
                while (keyIterator.hasNext()) {
                    String key = keyIterator.next();
                    String fullPath = prefix.isEmpty() ? key : prefix + "." + key;
                    Object value = obj.get(key);
                    
                    if (value instanceof JSONObject || value instanceof JSONArray) {
                        collectAllKeys(value, fullPath, keys);
                    } else {
                        keys.add(fullPath);
                    }
                }
            } else if (jsonData instanceof JSONArray) {
                JSONArray arr = (JSONArray) jsonData;
                for (int i = 0; i < arr.length(); i++) {
                    String indexPath = prefix + "[" + i + "]";
                    collectAllKeys(arr.get(i), indexPath, keys);
                }
            }
        } catch (Exception e) {
            // Continue collecting
        }
    }

    /**
     * Check if a specific path exists in the JSON
     */
    public static boolean hasTranslation(Context context, String keyPath) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) {
            return false;
        }
        
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            return getValueByPath(jsonObject, keyPath) != null;
        } catch (Exception e) {
            return false;
        }
    }

    // ========== LEGACY SUPPORT METHODS (for backward compatibility) ==========
    
    /**
     * Get translation from a specific section (LEGACY - still supported)
     * @deprecated Use getTranslation(context, "section[0].key") instead
     */
    @Deprecated
    public static String getSectionTranslation(Context context, String section, String key) {
        return getTranslation(context, section + "[0]." + key, key);
    }

    /**
     * Get translation from a specific section with default value (LEGACY)
     * @deprecated Use getTranslation(context, "section[0].key", defaultValue) instead
     */
    @Deprecated
    public static String getSectionTranslation(Context context, String section, String key, String defaultValue) {
        return getTranslation(context, section + "[0]." + key, defaultValue);
    }

    /**
     * Get onboarding translation by index and field (LEGACY)
     * @deprecated Use getTranslation(context, "onboarding[0].onboarding_0.title") instead
     */
    @Deprecated
    public static String getOnboardingTranslation(Context context, int index, String field) {
        return getTranslation(context, "onboarding[0].onboarding_" + index + "." + field, field);
    }

    /**
     * Get nested translation using dot notation (LEGACY)
     * @deprecated Use getTranslation(context, keyPath) instead
     */
    @Deprecated
    public static String getNestedTranslation(Context context, String keyPath) {
        return getTranslation(context, keyPath, keyPath);
    }

    // ========== CONVENIENCE METHODS FOR COMMON PATTERNS ==========

    /**
     * Quick access methods for common sections (works with any JSON structure)
     */
    public static class Quick {
        
        public static String splash(Context context, String key) {
            return LanguageUtils.getTranslation(context, "splash_screen[0]." + key, key);
        }
        
        public static String onboarding(Context context, int page, String field) {
            return LanguageUtils.getTranslation(context, "onboarding[0].onboarding_" + page + "." + field, field);
        }
        
        public static String chat(Context context, String key) {
            return LanguageUtils.getTranslation(context, "chat_screen[0]." + key, key);
        }
        
        public static String terms(Context context, String key) {
            return LanguageUtils.getTranslation(context, "terms_and_privacy[0]." + key, key);
        }
        
        public static String settings(Context context, String key) {
            return LanguageUtils.getTranslation(context, "settings[0]." + key, key);
        }
    }

    /**
     * Check if a language translation file exists
     */
    public static boolean isLanguageDownloaded(Context context, String languageCode) {
        String locale = languageCode.toLowerCase();
        File translationFile = new File(context.getFilesDir(), "translations/" + locale + "/translation.json");
        return translationFile.exists();
    }

    /**
     * Get the current language name (readable format)
     */
    public static String getCurrentLanguageName(Context context) {
        String languageCode = getSelectedLanguage(context);
        // You can expand this with a proper language code to name mapping
        switch (languageCode.toLowerCase()) {
            case "en_us": return "English";
            case "es_es": return "Spanish";
            case "fr_fr": return "French";
            case "de_de": return "German";
            case "hi_in": return "Hindi";
            case "zh_cn": return "Chinese (Simplified)";
            case "ja_jp": return "Japanese";
            case "ko_kr": return "Korean";
            case "ar_sa": return "Arabic";
            case "ru_ru": return "Russian";
            default: return languageCode;
        }
    }
}
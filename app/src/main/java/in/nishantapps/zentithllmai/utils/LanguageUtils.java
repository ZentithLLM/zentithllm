package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantReadWriteLock;

/**
 * Refactored "Pro" version of LanguageUtils
 * - Buffered file I/O (safe for large files)
 * - Stronger cache locking using ReentrantReadWriteLock
 * - Consistent locale normalization (underscores, lowercase)
 * - Centralized language name map
 * - Periodic WeakReference cleanup
 * - Debug logging for missing keys (only in debug builds)
 * Backwards-compatible API kept intact.
 */
public class LanguageUtils {

    private static final String TAG = "LanguageUtils";
    private static final String PREFS_NAME = "LanguagePrefs";
    private static final String SELECTED_LANGUAGE_KEY = "selected_language";
    private static final String DEFAULT_LANGUAGE = "en_us";

    // In-memory cache
    private static String cachedLanguageCode = null;
    private static String cachedLanguageJson = null;

    // Lock to protect cache reads/writes (read-heavy)
    private static final ReentrantReadWriteLock cacheLock = new ReentrantReadWriteLock(true);

    // Listener support for live language change updates
    public interface LanguageChangeListener {
        void onLanguageChanged(String newLanguageCode);
    }

    private static final List<WeakReference<LanguageChangeListener>> languageChangeListeners = new ArrayList<>();

    // Centralized language name map
    private static final Map<String, String> LANGUAGE_NAMES = new HashMap<>();
    static {
        LANGUAGE_NAMES.put("en_us", "English");
        LANGUAGE_NAMES.put("es_es", "Spanish");
        LANGUAGE_NAMES.put("fr_fr", "French");
        LANGUAGE_NAMES.put("de_de", "German");
        LANGUAGE_NAMES.put("hi_in", "Hindi");
        LANGUAGE_NAMES.put("zh_cn", "Chinese (Simplified)");
        LANGUAGE_NAMES.put("ja_jp", "Japanese");
        LANGUAGE_NAMES.put("ko_kr", "Korean");
        LANGUAGE_NAMES.put("ar_sa", "Arabic");
        LANGUAGE_NAMES.put("ru_ru", "Russian");
    }

    public static void registerLanguageChangeListener(LanguageChangeListener listener) {
        if (listener == null) return;
        synchronized (LanguageUtils.class) {
            // Avoid duplicates
            for (WeakReference<LanguageChangeListener> ref : languageChangeListeners) {
                LanguageChangeListener l = ref.get();
                if (l == listener) return;
            }
            languageChangeListeners.add(new WeakReference<>(listener));
            // occasional cleanup to remove dead refs
            if (languageChangeListeners.size() > 50) {
                cleanDeadListeners();
            }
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

    private static void cleanDeadListeners() {
        synchronized (LanguageUtils.class) {
            for (int i = languageChangeListeners.size() - 1; i >= 0; i--) {
                if (languageChangeListeners.get(i).get() == null) {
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
            // keep list compact
            if (languageChangeListeners.size() > 100) cleanDeadListeners();
        }
    }

    /**
     * Normalize language codes to a stable format: lower case, underscores (e.g. en_us)
     */
    private static String normalizeLanguageCode(String code) {
        if (code == null) return DEFAULT_LANGUAGE;
        return code.trim().replace('-', '_').toLowerCase();
    }

    public static String getSelectedLanguage(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return normalizeLanguageCode(prefs.getString(SELECTED_LANGUAGE_KEY, DEFAULT_LANGUAGE));
    }

    public static void setSelectedLanguage(Context context, String languageCode) {
        if (languageCode == null || languageCode.isEmpty()) return;
        languageCode = normalizeLanguageCode(languageCode);
        SharedPreferences prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String previous = normalizeLanguageCode(prefs.getString(SELECTED_LANGUAGE_KEY, DEFAULT_LANGUAGE));
        if (previous.equals(languageCode)) {
            // No change
            return;
        }
        SharedPreferences.Editor editor = prefs.edit();
        editor.putString(SELECTED_LANGUAGE_KEY, languageCode);
        editor.apply();

        // Invalidate cache under write lock
        cacheLock.writeLock().lock();
        try {
            cachedLanguageCode = null;
            cachedLanguageJson = null;
        } finally {
            cacheLock.writeLock().unlock();
        }

        notifyLanguageChanged(languageCode);
    }

    public static String getCurrentLanguageJson(Context context) {
        String selectedLanguage = getSelectedLanguage(context);

        // Fast read under read lock
        cacheLock.readLock().lock();
        try {
            if (selectedLanguage.equalsIgnoreCase(cachedLanguageCode) && cachedLanguageJson != null) {
                return cachedLanguageJson;
            }
        } finally {
            cacheLock.readLock().unlock();
        }

        // Need to load from disk - do under write lock
        cacheLock.writeLock().lock();
        try {
            // another thread may have already loaded
            if (selectedLanguage.equalsIgnoreCase(cachedLanguageCode) && cachedLanguageJson != null) {
                return cachedLanguageJson;
            }

            // already normalized e.g. en_us
            File translationFile = new File(context.getFilesDir(), "translations/" + selectedLanguage + "/translation.json");
            if (!translationFile.exists()) {
                return null;
            }

            try (FileInputStream fis = new FileInputStream(translationFile);
                 ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
                byte[] chunk = new byte[4096];
                int bytesRead;
                while ((bytesRead = fis.read(chunk)) != -1) {
                    buffer.write(chunk, 0, bytesRead);
                }
                String json = buffer.toString(StandardCharsets.UTF_8.name());
                cachedLanguageCode = selectedLanguage;
                cachedLanguageJson = json;
                return json;
            } catch (IOException e) {
                Log.e(TAG, "Failed to read translation file: " + e.getMessage(), e);
                return null;
            }
        } finally {
            cacheLock.writeLock().unlock();
        }
    }

    public static String getTranslation(Context context, String keyPath) {
        return getTranslation(context, keyPath, keyPath);
    }

    public static String getTranslation(Context context, String keyPath, String defaultValue) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) {
            if (isDebug(context)) Log.w(TAG, "No translation JSON loaded for: " + getSelectedLanguage(context));
            return null;
        }

        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            Object result = getValueByPath(jsonObject, keyPath);
            if (result == null && isDebug(context)) {
                Log.w(TAG, "Missing translation for path: " + keyPath);
            }
            return result != null ? result.toString() : defaultValue;
        } catch (Exception e) {
            Log.e(TAG, "Error parsing translation JSON: " + e.getMessage(), e);
            return defaultValue;
        }
    }

    private static Object getValueByPath(Object jsonData, String path) {
        if (jsonData == null || path == null || path.isEmpty()) {
            return null;
        }
        path = path.replaceAll("\\[(\\d+)\\]", ".$1");
        String[] parts = path.split("\\.");
        Object current = jsonData;

        for (String part : parts) {
            if (current == null) return null;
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
                // If part is not a number but current is array, search for key inside array items
                if (current instanceof JSONArray) {
                    JSONArray arr = (JSONArray) current;
                    Object found = null;
                    for (int i = 0; i < arr.length(); i++) {
                        Object item = arr.opt(i);
                        if (item instanceof JSONObject) {
                            JSONObject obj = (JSONObject) item;
                            if (obj.has(part)) {
                                found = obj.opt(part);
                                break;
                            }
                        }
                    }
                    current = found;
                } else {
                    return null;
                }
            } catch (Exception e) {
                return null;
            }
        }
        return current;
    }

    public static String searchTranslation(Context context, String key) {
        return searchTranslation(context, key, key);
    }

    public static String searchTranslation(Context context, String key, String defaultValue) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) return defaultValue;
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            Object result = searchInJsonRecursively(jsonObject, key);
            return result != null ? result.toString() : defaultValue;
        } catch (Exception e) {
            Log.e(TAG, "Error during searchTranslation: " + e.getMessage(), e);
            return defaultValue;
        }
    }

    private static Object searchInJsonRecursively(Object jsonData, String key) {
        if (jsonData == null) return null;
        try {
            if (jsonData instanceof JSONObject) {
                JSONObject obj = (JSONObject) jsonData;
                if (obj.has(key)) return obj.get(key);
                Iterator<String> keys = obj.keys();
                while (keys.hasNext()) {
                    String currentKey = keys.next();
                    Object value = obj.get(currentKey);
                    Object result = searchInJsonRecursively(value, key);
                    if (result != null) return result;
                }
            } else if (jsonData instanceof JSONArray) {
                JSONArray arr = (JSONArray) jsonData;
                for (int i = 0; i < arr.length(); i++) {
                    Object result = searchInJsonRecursively(arr.get(i), key);
                    if (result != null) return result;
                }
            }
        } catch (Exception ignored) {}
        return null;
    }

    public static List<String> getAllKeys(Context context) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) return new ArrayList<>();
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            List<String> keys = new ArrayList<>();
            collectAllKeys(jsonObject, "", keys);
            return keys;
        } catch (Exception e) {
            Log.e(TAG, "getAllKeys failed: " + e.getMessage(), e);
            return new ArrayList<>();
        }
    }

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
        } catch (Exception ignored) {}
    }

    public static boolean hasTranslation(Context context, String keyPath) {
        String jsonString = getCurrentLanguageJson(context);
        if (jsonString == null) return false;
        try {
            JSONObject jsonObject = new JSONObject(jsonString);
            return getValueByPath(jsonObject, keyPath) != null;
        } catch (Exception e) {
            return false;
        }
    }

    // ========== LEGACY SUPPORT METHODS (kept for compatibility) ==========

    @Deprecated
    public static String getSectionTranslation(Context context, String section, String key) {
        return getTranslation(context, section + "[0]." + key, key);
    }

    @Deprecated
    public static String getSectionTranslation(Context context, String section, String key, String defaultValue) {
        return getTranslation(context, section + "[0]." + key, defaultValue);
    }

    @Deprecated
    public static String getOnboardingTranslation(Context context, int index, String field) {
        return getTranslation(context, "onboarding[0].onboarding_" + index + "." + field, field);
    }

    @Deprecated
    public static String getNestedTranslation(Context context, String keyPath) {
        return getTranslation(context, keyPath, keyPath);
    }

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

    public static boolean isLanguageDownloaded(Context context, String languageCode) {
        String locale = normalizeLanguageCode(languageCode);
        File translationFile = new File(context.getFilesDir(), "translations/" + locale + "/translation.json");
        return translationFile.exists();
    }

    public static String getCurrentLanguageName(Context context) {
        String languageCode = getSelectedLanguage(context);
        return LANGUAGE_NAMES.getOrDefault(languageCode, languageCode);
    }

    private static boolean isDebug(Context context) {
        try {
            // Attempt to use BuildConfig if available, otherwise fallback to false
            return in.nishantapps.zentithllmai.BuildConfig.DEBUG;
        } catch (Throwable t) {
            return false;
        }
    }
}

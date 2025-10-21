package in.nishantapps.zentithllmai.theme;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.GradientDrawable;
import android.util.Log;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import androidx.transition.TransitionManager;
import com.google.android.material.card.MaterialCardView;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * ThemeManager handles loading, storing, and applying themes across the app
 */
public class ThemeManager {
    private static final String TAG = "ThemeManager";
    private static final String PREFS_NAME = "app_prefs";
    private static final String KEY_SELECTED_THEME = "selected_theme";
    private static final String DEFAULT_THEME = "dark";
    
    private static ThemeManager instance;
    private Map<String, Theme> themes;
    private Theme currentTheme;
    private Context appContext;
    
    private ThemeManager(Context context) {
        this.appContext = context.getApplicationContext();
        loadThemesFromAssets();
    }
    
    /**
     * Get singleton instance of ThemeManager
     */
    public static synchronized ThemeManager getInstance(Context context) {
        if (instance == null) {
            instance = new ThemeManager(context);
        }
        return instance;
    }
    
    /**
     * Load themes from assets/themes.json
     */
    private void loadThemesFromAssets() {
        themes = new HashMap<>();
        try {
            InputStream is = appContext.getAssets().open("themes.json");
            int size = is.available();
            byte[] buffer = new byte[size];
            is.read(buffer);
            is.close();
            
            String json = new String(buffer, "UTF-8");
            JSONObject root = new JSONObject(json);
            JSONObject themesJson = root.getJSONObject("themes");
            
            Iterator<String> keys = themesJson.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject themeJson = themesJson.getJSONObject(key);
                Theme theme = parseThemeFromJson(key, themeJson);
                themes.put(key, theme);
            }
            
            Log.d(TAG, "Loaded " + themes.size() + " themes from assets");
            
        } catch (IOException | JSONException e) {
            Log.e(TAG, "Error loading themes from assets", e);
            // Create fallback themes
            createFallbackThemes();
        }
    }
    
    /**
     * Parse a single theme from JSON
     */
    private Theme parseThemeFromJson(String key, JSONObject json) throws JSONException {
        Theme theme = new Theme();
        theme.setName(json.optString("name", key));
        theme.setTier(json.optString("tier", "free"));
        theme.setPrimaryColor(json.optString("primaryColor", "#6200EE"));
        theme.setSecondaryColor(json.optString("secondaryColor", "#03DAC6"));
        theme.setBackgroundColor(json.optString("backgroundColor", "#FFFFFF"));
        theme.setSurfaceColor(json.optString("surfaceColor", "#F5F5F5"));
        theme.setAccentColor(json.optString("accentColor", "#FF6B35"));
        theme.setTextColor(json.optString("textColor", "#000000"));
        theme.setTextColorSecondary(json.optString("textColorSecondary", "#666666"));
        theme.setGradientStart(json.optString("gradientStart", "#FFFFFF"));
        theme.setGradientEnd(json.optString("gradientEnd", "#F0F0F0"));
        theme.setFontFamily(json.optString("fontFamily", "default"));
        theme.setRoundedCorners(json.optBoolean("roundedCorners", true));
        theme.setAnimationType(json.optString("animationType", "none"));
        theme.setGlassEffect(json.optBoolean("glassEffect", false));
        theme.setBlurRadius(json.optInt("blurRadius", 0));
        theme.setOpacity((float) json.optDouble("opacity", 1.0));
        theme.setHolographicShift(json.optBoolean("holographicShift", false));
        
        return theme;
    }
    
    /**
     * Create fallback themes if assets fail to load
     */
    private void createFallbackThemes() {
        Theme lightTheme = new Theme("Light", "free", "#6200EE", "#03DAC6", 
            "#FFFFFF", "#F5F5F5", "#FF6B35", "#000000", "#666666",
            "#FFFFFF", "#F0F0F0", "default", true, "none");
        
        Theme darkTheme = new Theme("Dark", "free", "#BB86FC", "#03DAC6",
            "#121212", "#1E1E1E", "#CF6679", "#FFFFFF", "#B3B3B3",
            "#121212", "#1E1E1E", "default", true, "none");
        
        themes.put("light", lightTheme);
        themes.put("dark", darkTheme);
        
        Log.d(TAG, "Created fallback themes");
    }
    
    /**
     * Get all available themes
     */
    public Map<String, Theme> getAllThemes() {
        return new HashMap<>(themes);
    }
    
    /**
     * Get theme by key
     */
    public Theme getTheme(String themeKey) {
        return themes.get(themeKey);
    }
    
    /**
     * Get currently selected theme
     */
    public Theme getCurrentTheme() {
        if (currentTheme == null) {
            loadSelectedTheme();
        }
        return currentTheme;
    }
    
    /**
     * Load the user's selected theme from SharedPreferences
     */
    public void loadSelectedTheme() {
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String selectedThemeKey = prefs.getString(KEY_SELECTED_THEME, DEFAULT_THEME);
        
        currentTheme = themes.get(selectedThemeKey);
        if (currentTheme == null) {
            Log.w(TAG, "Selected theme '" + selectedThemeKey + "' not found, using default");
            currentTheme = themes.get(DEFAULT_THEME);
            if (currentTheme == null && !themes.isEmpty()) {
                currentTheme = themes.values().iterator().next();
            }
        }
        
        Log.d(TAG, "Loaded theme: " + (currentTheme != null ? currentTheme.getName() : "null"));
    }
    
    /**
     * Set and save the selected theme
     */
    public void setSelectedTheme(String themeKey) {
        Theme theme = themes.get(themeKey);
        if (theme != null) {
            currentTheme = theme;
            
            // Save to SharedPreferences
            SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().putString(KEY_SELECTED_THEME, themeKey).apply();
            
            Log.d(TAG, "Selected theme: " + theme.getName());
        } else {
            Log.e(TAG, "Theme not found: " + themeKey);
        }
    }
    
    /**
     * Apply theme to an Activity
     */
    public void applyTheme(AppCompatActivity activity) {
        if (currentTheme == null) {
            loadSelectedTheme();
        }
        
        if (currentTheme == null) {
            Log.e(TAG, "No theme available to apply");
            return;
        }
        
        applyThemeToActivity(activity, currentTheme);
    }
    
    /**
     * Apply a specific theme to an Activity with transition animation
     */
    public void applyTheme(AppCompatActivity activity, String themeKey) {
        Theme theme = themes.get(themeKey);
        if (theme != null) {
            // Add transition animation
            ViewGroup rootView = activity.findViewById(android.R.id.content);
            if (rootView != null) {
                TransitionManager.beginDelayedTransition(rootView);
            }
            
            applyThemeToActivity(activity, theme);
            setSelectedTheme(themeKey);
        }
    }
    
    /**
     * Apply theme colors and styles to an Activity
     */
    private void applyThemeToActivity(AppCompatActivity activity, Theme theme) {
        try {
            // Apply background
            View rootView = activity.findViewById(android.R.id.content);
            if (rootView != null) {
                rootView.setBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
                
                // Apply gradient background if different from solid color
                if (!theme.getGradientStart().equals(theme.getBackgroundColor()) || 
                    !theme.getGradientEnd().equals(theme.getBackgroundColor())) {
                    applyGradientBackground(rootView, theme);
                }
            }
            
            // Apply to ActionBar/Toolbar if present
            if (activity.getSupportActionBar() != null) {
                activity.getSupportActionBar().setBackgroundDrawable(
                    new GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
                        new int[]{Color.parseColor(theme.getPrimaryColor()), 
                                 Color.parseColor(theme.getSecondaryColor())})
                );
            }
            
            // Apply theme to specific UI components in NewUIActivity
            if (activity.getClass().getSimpleName().equals("NewUIActivity")) {
                applyThemeToNewUIActivity(activity, theme);
            }
            
            Log.d(TAG, "Applied theme: " + theme.getName() + " to activity: " + activity.getClass().getSimpleName());
            
        } catch (Exception e) {
            Log.e(TAG, "Error applying theme to activity", e);
        }
    }
    
    /**
     * Apply theme to specific UI components in NewUIActivity
     */
    private void applyThemeToNewUIActivity(AppCompatActivity activity, Theme theme) {
        try {
            // === ROOT CONTAINERS ===
            
            // Main coordinator layout
            View mainCoordinator = activity.findViewById(activity.getResources().getIdentifier("main", "id", activity.getPackageName()));
            if (mainCoordinator != null) {
                mainCoordinator.setBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
            }
            
            // Constraint layout
            View constraintLayout = activity.findViewById(activity.getResources().getIdentifier("constraint", "id", activity.getPackageName()));
            if (constraintLayout != null) {
                constraintLayout.setBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
            }
            
            // Navigation drawer
            View navDrawer = activity.findViewById(activity.getResources().getIdentifier("nav_drawer", "id", activity.getPackageName()));
            if (navDrawer != null) {
                navDrawer.setBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
            }
            
            // === CARDVIEWS ===
            
            // Main prompt box
            View promptBox = activity.findViewById(activity.getResources().getIdentifier("promptBox", "id", activity.getPackageName()));
            if (promptBox != null && promptBox instanceof CardView) {
                ((CardView) promptBox).setCardBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
                ((CardView) promptBox).setRadius(theme.isRoundedCorners() ? 16f : 4f);
            }
            
            // Settings activity card
            View settingsCard = activity.findViewById(activity.getResources().getIdentifier("settingsActivity", "id", activity.getPackageName()));
            if (settingsCard != null && settingsCard instanceof CardView) {
                ((CardView) settingsCard).setCardBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
                ((CardView) settingsCard).setRadius(theme.isRoundedCorners() ? 16f : 4f);
            }
            
            // Chats menu card
            View chatsMenuCard = activity.findViewById(activity.getResources().getIdentifier("chats_menu", "id", activity.getPackageName()));
            if (chatsMenuCard != null && chatsMenuCard instanceof CardView) {
                ((CardView) chatsMenuCard).setCardBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
                ((CardView) chatsMenuCard).setRadius(theme.isRoundedCorners() ? 16f : 4f);
            }
            
            // Model selection card
            View modelSelectionCard = activity.findViewById(activity.getResources().getIdentifier("modelSelectionCard", "id", activity.getPackageName()));
            if (modelSelectionCard != null && modelSelectionCard instanceof CardView) {
                ((CardView) modelSelectionCard).setCardBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
                ((CardView) modelSelectionCard).setRadius(theme.isRoundedCorners() ? 16f : 4f);
            }
            
            // Model selection card new
            View modelSelectionCardNew = activity.findViewById(activity.getResources().getIdentifier("modelSelectionCard_new", "id", activity.getPackageName()));
            if (modelSelectionCardNew != null && modelSelectionCardNew instanceof CardView) {
                ((CardView) modelSelectionCardNew).setCardBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
                ((CardView) modelSelectionCardNew).setRadius(theme.isRoundedCorners() ? 16f : 4f);
            }
            
            // Model status indicators
            View modelStatus = activity.findViewById(activity.getResources().getIdentifier("modelStatus", "id", activity.getPackageName()));
            if (modelStatus != null && modelStatus instanceof CardView) {
                ((CardView) modelStatus).setCardBackgroundColor(Color.parseColor(theme.getAccentColor()));
                ((CardView) modelStatus).setRadius(theme.isRoundedCorners() ? 20f : 4f);
            }

            
            // Download stats box
            View downloadStatsBox = activity.findViewById(activity.getResources().getIdentifier("downloadStatsBox", "id", activity.getPackageName()));
            if (downloadStatsBox != null && downloadStatsBox instanceof CardView) {
                ((CardView) downloadStatsBox).setCardBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
                ((CardView) downloadStatsBox).setRadius(theme.isRoundedCorners() ? 16f : 4f);
            }
            
            // Status box (linear layout inside card)
            View statusBox = activity.findViewById(activity.getResources().getIdentifier("statusBox", "id", activity.getPackageName()));
            if (statusBox != null) {
                statusBox.setBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
            }
            
            // Confirm box
            View confirmBox = activity.findViewById(activity.getResources().getIdentifier("confirmBox", "id", activity.getPackageName()));
            if (confirmBox != null) {
                confirmBox.setBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
            }
            
            // === TEXTVIEWS ===
            
            // Chat title
            View chatTitle = activity.findViewById(activity.getResources().getIdentifier("chat_title", "id", activity.getPackageName()));
            if (chatTitle != null && chatTitle instanceof TextView) {
                ((TextView) chatTitle).setTextColor(Color.parseColor(theme.getTextColor()));
            }
            
            // Logo text
            View logoText = activity.findViewById(activity.getResources().getIdentifier("logo_text", "id", activity.getPackageName()));
            if (logoText != null && logoText instanceof TextView) {
                ((TextView) logoText).setTextColor(Color.parseColor(theme.getPrimaryColor()));
            }
            
            // Logo description
            View logoDesc = activity.findViewById(activity.getResources().getIdentifier("logo_desc", "id", activity.getPackageName()));
            if (logoDesc != null && logoDesc instanceof TextView) {
                ((TextView) logoDesc).setTextColor(Color.parseColor(theme.getTextColorSecondary()));
            }
            
            // Model names
            View modelName = activity.findViewById(activity.getResources().getIdentifier("modelName", "id", activity.getPackageName()));
            if (modelName != null && modelName instanceof TextView) {
                ((TextView) modelName).setTextColor(Color.parseColor(theme.getTextColor()));
            }
            
            View modelNameNew = activity.findViewById(activity.getResources().getIdentifier("modelName_new", "id", activity.getPackageName()));
            if (modelNameNew != null && modelNameNew instanceof TextView) {
                ((TextView) modelNameNew).setTextColor(Color.parseColor(theme.getTextColor()));
            }
            
            // Download/stats related text
            View modelNameStats = activity.findViewById(activity.getResources().getIdentifier("modelNameStats", "id", activity.getPackageName()));
            if (modelNameStats != null && modelNameStats instanceof TextView) {
                ((TextView) modelNameStats).setTextColor(Color.parseColor(theme.getTextColorSecondary()));
            }
            
            View progressPercentage = activity.findViewById(activity.getResources().getIdentifier("progressPercentage", "id", activity.getPackageName()));
            if (progressPercentage != null && progressPercentage instanceof TextView) {
                ((TextView) progressPercentage).setTextColor(Color.parseColor(theme.getAccentColor()));
            }
            
            View confirmText = activity.findViewById(activity.getResources().getIdentifier("confirmText", "id", activity.getPackageName()));
            if (confirmText != null && confirmText instanceof TextView) {
                ((TextView) confirmText).setTextColor(Color.parseColor(theme.getTextColor()));
            }
            
            // Navigation drawer texts
            View drawerTitle = activity.findViewById(activity.getResources().getIdentifier("drawer_title", "id", activity.getPackageName()));
            if (drawerTitle != null && drawerTitle instanceof TextView) {
                ((TextView) drawerTitle).setTextColor(Color.parseColor(theme.getTextColor()));
            }
            
            // === EDIT TEXT ===
            
            View userPrompt = activity.findViewById(activity.getResources().getIdentifier("userPrompt", "id", activity.getPackageName()));
            if (userPrompt != null && userPrompt instanceof EditText) {
                EditText editText = (EditText) userPrompt;
                editText.setTextColor(Color.parseColor(theme.getTextColor()));
                editText.setHintTextColor(Color.parseColor(theme.getTextColorSecondary()));

                // Create a background drawable with theme colors
                GradientDrawable bg = new GradientDrawable();
                bg.setColor(Color.parseColor(theme.getSurfaceColor()));
                bg.setStroke(2, Color.parseColor(theme.getSurfaceColor()));
                bg.setCornerRadius(theme.isRoundedCorners() ? 12f : 4f);
                editText.setBackground(bg);
            }
            
            // === RECYCLERVIEWS ===

            // Chat messages RecyclerView - always transparent
            View chatRecyclerView = activity.findViewById(activity.getResources().getIdentifier("chatRecyclerView", "id", activity.getPackageName()));
            if (chatRecyclerView != null) {
                chatRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            // Models RecyclerView - always transparent
            View modelsRecyclerView = activity.findViewById(activity.getResources().getIdentifier("modelsRecyclerView", "id", activity.getPackageName()));
            if (modelsRecyclerView != null) {
                modelsRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            // Files RecyclerView - always transparent
            View filesRecyclerView = activity.findViewById(activity.getResources().getIdentifier("filesRecyclerView", "id", activity.getPackageName()));
            if (filesRecyclerView != null) {
                filesRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            // Languages RecyclerView - always transparent
            View languagesRecyclerView = activity.findViewById(activity.getResources().getIdentifier("languagesRecyclerView", "id", activity.getPackageName()));
            if (languagesRecyclerView != null) {
                languagesRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            // Chats RecyclerView (drawer) - always transparent
            View chatsRecyclerView = activity.findViewById(activity.getResources().getIdentifier("chatsRecyclerView", "id", activity.getPackageName()));
            if (chatsRecyclerView != null) {
                chatsRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            // Theme RecyclerViews - always transparent
            View freeThemesRecyclerView = activity.findViewById(activity.getResources().getIdentifier("recyclerViewFreeThemes", "id", activity.getPackageName()));
            if (freeThemesRecyclerView != null) {
                freeThemesRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            View premiumThemesRecyclerView = activity.findViewById(activity.getResources().getIdentifier("recyclerViewPremiumThemes", "id", activity.getPackageName()));
            if (premiumThemesRecyclerView != null) {
                premiumThemesRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            View eliteThemesRecyclerView = activity.findViewById(activity.getResources().getIdentifier("recyclerViewEliteThemes", "id", activity.getPackageName()));
            if (eliteThemesRecyclerView != null) {
                eliteThemesRecyclerView.setBackgroundColor(Color.TRANSPARENT);
            }

            
            // === IMAGEVIEWS ===
            
            // Apply tint to icons for theme consistency
            View hamburgerIcon = activity.findViewById(activity.getResources().getIdentifier("hamburger", "id", activity.getPackageName()));
            if (hamburgerIcon != null && hamburgerIcon instanceof ImageView) {
                ((ImageView) hamburgerIcon).setColorFilter(Color.parseColor(theme.getTextColor()), PorterDuff.Mode.SRC_IN);
            }
            
            View hamburgerMenuIcon = activity.findViewById(activity.getResources().getIdentifier("hamburger_menu", "id", activity.getPackageName()));
            if (hamburgerMenuIcon != null && hamburgerMenuIcon instanceof ImageView) {
                ((ImageView) hamburgerMenuIcon).setColorFilter(Color.parseColor(theme.getTextColor()), PorterDuff.Mode.SRC_IN);
            }
            
            View settingsIcon = activity.findViewById(activity.getResources().getIdentifier("settings", "id", activity.getPackageName()));
            if (settingsIcon != null && settingsIcon instanceof ImageView) {
                ((ImageView) settingsIcon).setColorFilter(Color.parseColor(theme.getTextColor()), PorterDuff.Mode.SRC_IN);
            }
            
            View modelAdjustIcon = activity.findViewById(activity.getResources().getIdentifier("modelAdjust", "id", activity.getPackageName()));
            if (modelAdjustIcon != null && modelAdjustIcon instanceof ImageView) {
                ((ImageView) modelAdjustIcon).setColorFilter(Color.parseColor(theme.getTextColor()), PorterDuff.Mode.SRC_IN);
            }
            
            View newChatIcon = activity.findViewById(activity.getResources().getIdentifier("newChat", "id", activity.getPackageName()));
            if (newChatIcon != null && newChatIcon instanceof ImageView) {
                ((ImageView) newChatIcon).setColorFilter(Color.parseColor(theme.getTextColor()), PorterDuff.Mode.SRC_IN);
            }
            
            View askIcon = activity.findViewById(activity.getResources().getIdentifier("ask", "id", activity.getPackageName()));
            if (askIcon != null && askIcon instanceof ImageView) {
                ((ImageView) askIcon).setColorFilter(Color.parseColor(theme.getAccentColor()), PorterDuff.Mode.SRC_IN);
            }

            
            // === BUTTONS ===
            
            View modelSelectButton = activity.findViewById(activity.getResources().getIdentifier("modelSlectButton", "id", activity.getPackageName()));
            if (modelSelectButton != null && modelSelectButton instanceof ImageButton) {
                // Theme the button background
                GradientDrawable buttonBg = new GradientDrawable();
                buttonBg.setColor(Color.parseColor(theme.getAccentColor()));
                buttonBg.setCornerRadius(theme.isRoundedCorners() ? 12f : 4f);
                modelSelectButton.setBackground(buttonBg);
                
                // Theme the button icon
                ((ImageButton) modelSelectButton).setColorFilter(Color.parseColor(theme.getTextColor()), PorterDuff.Mode.SRC_IN);
            }
            
            // Drawer action buttons
            View newChatDrawerBtn = activity.findViewById(activity.getResources().getIdentifier("new_chat_drawer_btn", "id", activity.getPackageName()));
            if (newChatDrawerBtn != null && newChatDrawerBtn instanceof Button) {
                Button button = (Button) newChatDrawerBtn;
                button.setTextColor(Color.parseColor(theme.getTextColor()));
                
                // Create button background
                GradientDrawable btnBg = new GradientDrawable();
                btnBg.setStroke(2, Color.parseColor(theme.getAccentColor()));
                btnBg.setCornerRadius(theme.isRoundedCorners() ? 12f : 4f);
                btnBg.setColor(Color.parseColor(theme.getSurfaceColor()));
                button.setBackground(btnBg);
            }
            
            View clearAllChatsBtn = activity.findViewById(activity.getResources().getIdentifier("clear_all_chats_btn", "id", activity.getPackageName()));
            if (clearAllChatsBtn != null && clearAllChatsBtn instanceof Button) {
                Button button = (Button) clearAllChatsBtn;
                // Keep red color for clear all but adjust for theme
                button.setTextColor(Color.parseColor("#FF6B6B")); // Soft red that works in all themes
                
                // Create button background
                GradientDrawable btnBg = new GradientDrawable();
                btnBg.setStroke(2, Color.parseColor("#FF6B6B"));
                btnBg.setCornerRadius(theme.isRoundedCorners() ? 12f : 4f);
                btnBg.setColor(Color.parseColor(theme.getSurfaceColor()));
                button.setBackground(btnBg);
            }
            
            // === TOOLBAR ===
            
            View toolbar = activity.findViewById(activity.getResources().getIdentifier("toolbar", "id", activity.getPackageName()));
            if (toolbar != null) {
                GradientDrawable toolbarBg = new GradientDrawable(
                    GradientDrawable.Orientation.LEFT_RIGHT,
                    new int[]{Color.parseColor(theme.getPrimaryColor()), 
                             Color.parseColor(theme.getSecondaryColor())}
                );
                toolbar.setBackground(toolbarBg);
            }
            
            // App bar layout
            View appBarLayout = activity.findViewById(activity.getResources().getIdentifier("app_bar_layout", "id", activity.getPackageName()));
            if (appBarLayout != null) {
                appBarLayout.setBackgroundColor(Color.parseColor(theme.getPrimaryColor()));
            }
            
            // === PROGRESS INDICATOR ===
            
            View downloadProgress = activity.findViewById(activity.getResources().getIdentifier("downloadProgress", "id", activity.getPackageName()));
            if (downloadProgress != null) {
                // Set progress indicator colors to match theme
                try {
                    downloadProgress.getClass().getMethod("setIndicatorColor", int.class)
                        .invoke(downloadProgress, Color.parseColor(theme.getAccentColor()));
                } catch (Exception e) {
                    // Fallback for older versions
                    if (downloadProgress instanceof View) {
                        downloadProgress.setBackgroundColor(Color.parseColor(theme.getAccentColor()));
                    }
                }
            }
            
            // === DRAWER LAYOUT ===
            
            View drawerLayout = activity.findViewById(activity.getResources().getIdentifier("drawer_layout", "id", activity.getPackageName()));
            if (drawerLayout != null) {
                drawerLayout.setBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
            }
            
            // Drawer actions container
            View drawerActions = activity.findViewById(activity.getResources().getIdentifier("drawer_actions", "id", activity.getPackageName()));
            if (drawerActions != null) {
                drawerActions.setBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
            }
            
            Log.d(TAG, "Applied comprehensive theme styling to ALL NewUIActivity components");
            
        } catch (Exception e) {
            Log.e(TAG, "Error applying comprehensive theme to NewUIActivity components", e);
        }
    }
    
    /**
     * Apply gradient background to a view
     */
    private void applyGradientBackground(View view, Theme theme) {
        try {
            GradientDrawable gradient = new GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{
                    Color.parseColor(theme.getGradientStart()),
                    Color.parseColor(theme.getGradientEnd())
                }
            );
            view.setBackground(gradient);
        } catch (Exception e) {
            Log.e(TAG, "Error applying gradient background", e);
            view.setBackgroundColor(Color.parseColor(theme.getBackgroundColor()));
        }
    }
    
    /**
     * Apply theme to a specific view
     */
    public void applyThemeToView(View view, Theme theme) {
        if (theme == null) theme = getCurrentTheme();
        if (theme == null) return;
        
        try {
            // Apply background color based on view type
            if (view instanceof CardView || view instanceof MaterialCardView) {
                view.setBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
                
                // Apply corner radius
                if (view instanceof CardView) {
                    CardView cardView = (CardView) view;
                    cardView.setRadius(theme.isRoundedCorners() ? 16f : 0f);
                }
            } else {
                view.setBackgroundColor(Color.parseColor(theme.getSurfaceColor()));
            }
            
            // Apply text color if it's a TextView
            if (view instanceof TextView) {
                TextView textView = (TextView) view;
                textView.setTextColor(Color.parseColor(theme.getTextColor()));
            }
            
        } catch (Exception e) {
            Log.e(TAG, "Error applying theme to view", e);
        }
    }
    
    /**
     * Get color as integer from theme
     */
    public int getColorFromTheme(String colorKey) {
        Theme theme = getCurrentTheme();
        if (theme == null) return Color.BLACK;
        
        try {
            switch (colorKey) {
                case "primary": return Color.parseColor(theme.getPrimaryColor());
                case "secondary": return Color.parseColor(theme.getSecondaryColor());
                case "background": return Color.parseColor(theme.getBackgroundColor());
                case "surface": return Color.parseColor(theme.getSurfaceColor());
                case "accent": return Color.parseColor(theme.getAccentColor());
                case "text": return Color.parseColor(theme.getTextColor());
                case "textSecondary": return Color.parseColor(theme.getTextColorSecondary());
                default: return Color.BLACK;
            }
        } catch (Exception e) {
            Log.e(TAG, "Error parsing color: " + colorKey, e);
            return Color.BLACK;
        }
    }
    
    /**
     * Check if user has access to premium themes
     */
    public boolean hasAccessToTheme(Theme theme) {
        if (theme.isFree()) {
            return true;
        }
        
        // TODO: Integrate with actual premium status check
        // For now, return true for all themes
        return getUserPremiumStatus();
    }
    
    /**
     * Get user premium status (placeholder implementation)
     */
    boolean getUserPremiumStatus() {
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        return prefs.getBoolean("user_is_premium", false); // Default to false
    }
    
    /**
     * Set user premium status (for testing/demo purposes)
     */
    public void setUserPremiumStatus(boolean isPremium) {
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putBoolean("user_is_premium", isPremium).apply();
    }
    
    /**
     * Refresh theme application to current activity
     * Useful when theme is changed during runtime
     */
    public void refreshTheme(AppCompatActivity activity) {
        Theme currentTheme = getCurrentTheme();
        if (currentTheme != null) {
            // Add transition animation for smooth theme change
            ViewGroup rootView = activity.findViewById(android.R.id.content);
            if (rootView != null) {
                TransitionManager.beginDelayedTransition(rootView);
            }
            
            applyThemeToActivity(activity, currentTheme);
            Log.d(TAG, "Theme refreshed for activity: " + activity.getClass().getSimpleName());
        }
    }
    
    /**
     * Apply theme with smooth animation
     */
    public void applyThemeWithAnimation(AppCompatActivity activity, String themeKey) {
        Theme theme = themes.get(themeKey);
        if (theme != null && hasAccessToTheme(theme)) {
            // Add transition animation
            ViewGroup rootView = activity.findViewById(android.R.id.content);
            if (rootView != null) {
                TransitionManager.beginDelayedTransition(rootView);
            }
            
            applyThemeToActivity(activity, theme);
            setSelectedTheme(themeKey);
            Log.d(TAG, "Applied theme with animation: " + theme.getName());
        } else {
            Log.w(TAG, "Theme not available or access denied: " + themeKey);
        }
    }
    
    /**
     * Apply animated background transition
     */
    public void applyAnimatedBackground(AppCompatActivity activity, Theme fromTheme, Theme toTheme) {
        try {
            View rootView = activity.findViewById(android.R.id.content);
            if (rootView != null && fromTheme != null && toTheme != null) {
                
                // Create color transition animation
                int fromColor = Color.parseColor(fromTheme.getBackgroundColor());
                int toColor = Color.parseColor(toTheme.getBackgroundColor());
                
                android.animation.ValueAnimator colorAnimation = android.animation.ValueAnimator.ofObject(
                    new android.animation.ArgbEvaluator(), fromColor, toColor);
                colorAnimation.setDuration(500); // 500ms transition
                
                colorAnimation.addUpdateListener(animator -> {
                    rootView.setBackgroundColor((int) animator.getAnimatedValue());
                });
                
                colorAnimation.start();
            }
        } catch (Exception e) {
            Log.e(TAG, "Error applying animated background", e);
        }
    }
    
    /**
     * Apply holographic shift effect (for premium themes)
     */
    public void applyHolographicEffect(View view, Theme theme) {
        if (theme.isHolographicShift()) {
            try {
                // Create a subtle holographic shimmer effect
                android.animation.ObjectAnimator shimmer = android.animation.ObjectAnimator.ofFloat(
                    view, "alpha", 0.8f, 1.0f, 0.8f);
                shimmer.setDuration(2000);
                shimmer.setRepeatCount(android.animation.ObjectAnimator.INFINITE);
                shimmer.setRepeatMode(android.animation.ObjectAnimator.REVERSE);
                shimmer.start();
                
                Log.d(TAG, "Applied holographic effect");
            } catch (Exception e) {
                Log.e(TAG, "Error applying holographic effect", e);
            }
        }
    }
}


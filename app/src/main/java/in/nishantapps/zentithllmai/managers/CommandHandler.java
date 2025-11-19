package in.nishantapps.zentithllmai.managers;

import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;

import androidx.appcompat.app.AppCompatActivity;

import java.util.List;

import in.nishantapps.zentithllmai.adapters.MessageAdapter;
import in.nishantapps.zentithllmai.extras.AppLogger;
import in.nishantapps.zentithllmai.models.Message;
import in.nishantapps.zentithllmai.theme.Theme;
import in.nishantapps.zentithllmai.theme.ThemeManager;

/**
 * Handles special chat commands (theme, debug, help, experiments)
 */
public class CommandHandler {
    private final AppCompatActivity context;
    private final ModelManager modelManager;
    private List<Message> messages;
    private MessageAdapter adapter;
    
    public CommandHandler(AppCompatActivity context, ModelManager modelManager) {
        this.context = context;
        this.modelManager = modelManager;
    }
    
    public void setMessageList(List<Message> messages, MessageAdapter adapter) {
        this.messages = messages;
        this.adapter = adapter;
    }
    
    /**
     * Processes a command and returns true if it was handled
     */
    public boolean processCommand(String input) {
        // Experiment commands
        if (input.equalsIgnoreCase("experiment:gguf:enable")) {
            modelManager.setGgufExperimentEnabled(true);
            addSystemMessage("[System] GGUF experiment enabled! You can now see and use .gguf model files with 'llama:pick'.");
            return true;
        }
        
        if (input.equalsIgnoreCase("experiment:gguf:disable")) {
            modelManager.setGgufExperimentEnabled(false);
            addSystemMessage("[System] GGUF experiment disabled. GGUF models are now hidden.");
            return true;
        }
        
        if (input.equalsIgnoreCase("experiment:status")) {
            String status = modelManager.isGgufExperimentEnabled() ? "enabled" : "disabled";
            addSystemMessage("[System] GGUF experiment is currently " + status + ".");
            return true;
        }
        
        // Theme commands
        if (input.equalsIgnoreCase("theme:list")) {
            showAvailableThemes();
            return true;
        }
        
        if (input.toLowerCase().startsWith("theme:set ")) {
            String themeName = input.substring(10).trim();
            applyThemeByName(themeName);
            return true;
        }
        
        if (input.equalsIgnoreCase("theme:current")) {
            showCurrentTheme();
            return true;
        }
        
        if (input.equalsIgnoreCase("theme:selector")) {
            openThemeSelector();
            return true;
        }
        
        if (input.equalsIgnoreCase("theme:demo")) {
            startThemeDemo();
            return true;
        }
        
        // Help commands
        if (input.equalsIgnoreCase("llama:help")) {
            showLlamaCommandsHelp();
            return true;
        }
        
        // Debug commands
        if (input.equalsIgnoreCase("debug:log")) {
            Intent intent = new Intent(context, in.nishantapps.zentithllmai.activities.LogsActivity.class);
            context.startActivity(intent);
            return true;
        }
        
        return false; // Command not handled
    }
    
    private void addSystemMessage(String message) {
        if (messages != null && adapter != null) {
            messages.add(new Message(message, false));
            adapter.notifyItemInserted(messages.size() - 1);
        }
    }
    
    /**
     * Show available themes via chat command
     */
    private void showAvailableThemes() {
        StringBuilder themeList = new StringBuilder();
        themeList.append("🎨 Available Themes:\n\n");
        
        themeList.append("🆓 Free Themes:\n");
        themeList.append("• light - Clean and bright interface\n");
        themeList.append("• dark - Easy on the eyes\n");
        themeList.append("• ocean_blue - Calming blue depths\n\n");
        
        themeList.append("💎 Premium Themes:\n");
        themeList.append("• galaxy - Cosmic purple with particle effects\n");
        themeList.append("• matrix - Digital rain in green code\n");
        themeList.append("• moonlight - Serene night sky ambiance\n");
        themeList.append("• cyberpunk - Neon-lit future aesthetic\n");
        themeList.append("• aurora - Northern lights inspiration\n");
        themeList.append("• glassmorphism - Translucent modern design\n\n");
        
        themeList.append("👑 Elite Themes:\n");
        themeList.append("• dreamscape - Ethereal purple dreamworld\n");
        themeList.append("• zen_universe - Peaceful cosmic meditation\n");
        themeList.append("• fire_ice - Contrasting elemental forces\n");
        themeList.append("• holographic - Shifting hologram effects\n\n");
        
        themeList.append("💡 Commands:\n");
        themeList.append("• theme:set <name> - Apply theme\n");
        themeList.append("• theme:current - Show current theme\n");
        themeList.append("• theme:selector - Open theme selector");
        
        addSystemMessage(themeList.toString());
    }
    
    /**
     * Apply theme by name via chat command
     */
    private void applyThemeByName(String themeName) {
        // Theme temporarily disabled
        addSystemMessage("[System] Theme functionality is temporarily disabled.");
        return;
        
        /*
        ThemeManager themeManager = ThemeManager.getInstance(context);
        
        // Convert common names to theme keys
        String themeKey = themeName.toLowerCase().replace(" ", "_");
        
        if (themeManager.getTheme(themeKey) != null) {
            Theme theme = themeManager.getTheme(themeKey);
            
            if (themeManager.hasAccessToTheme(theme)) {
                themeManager.applyThemeWithAnimation(context, themeKey);
                addSystemMessage("[System] Applied " + theme.getName() + " theme with animation! ✨");
                
                // Refresh adapter to apply theme to message items
                if (adapter != null) {
                    adapter.refreshThemes();
                }
            } else {
                addSystemMessage("[System] " + theme.getName() + " theme requires premium access. Use 'theme:selector' to upgrade.");
            }
        } else {
            addSystemMessage("[System] Theme '" + themeName + "' not found. Use 'theme:list' to see available themes.");
        }
        */
    }
    
    /**
     * Show current theme via chat command
     */
    private void showCurrentTheme() {
        // Theme temporarily disabled
        addSystemMessage("[System] Theme functionality is temporarily disabled.");
        return;
        
        /*
        ThemeManager themeManager = ThemeManager.getInstance(context);
        Theme currentTheme = themeManager.getCurrentTheme();
        
        if (currentTheme != null) {
            String message = "🎨 Current Theme: " + currentTheme.getName() + 
                           " (" + currentTheme.getTierDisplayName() + ")";
            addSystemMessage("[System] " + message);
        } else {
            addSystemMessage("[System] No theme currently applied.");
        }
        */
    }
    
    /**
     * Open theme selector via chat command
     */
    private void openThemeSelector() {
        // Theme temporarily disabled
        addSystemMessage("[System] Theme functionality is temporarily disabled.");
        return;
        
        /*
        Intent intent = new Intent(context, in.nishantapps.zentithllmai.theme.ThemeSelectorActivity.class);
        context.startActivity(intent);
        
        addSystemMessage("[System] Opening theme selector... ✨");
        */
    }
    
    /**
     * Start theme demonstration cycling through different themes
     */
    private void startThemeDemo() {
        // Theme temporarily disabled
        addSystemMessage("[System] Theme functionality is temporarily disabled.");
        return;
        
        /*
        ThemeManager themeManager = ThemeManager.getInstance(context);
        
        // Get all available themes
        String[] themeKeys = {"dark", "light", "galaxy", "matrix", "cyberpunk", "ocean", "forest", "sunset"};
        
        addSystemMessage("[System] 🎨 Starting theme demo! Cycling through themes...");
        
        // Create a handler to cycle through themes with delays
        Handler handler = new Handler(Looper.getMainLooper());
        
        for (int i = 0; i < themeKeys.length; i++) {
            final String themeKey = themeKeys[i];
            final int index = i;
            
            handler.postDelayed(() -> {
                if (themeManager.getTheme(themeKey) != null) {
                    themeManager.applyThemeWithAnimation(context, themeKey);
                    
                    String themeName = themeManager.getTheme(themeKey).getName();
                    addSystemMessage("[System] 🔄 Applied " + themeName + " theme (" + (index + 1) + "/" + themeKeys.length + ")");
                    
                    if (adapter != null) {
                        adapter.refreshThemes();
                    }
                }
            }, i * 3000); // 3 seconds between each theme change
        }
        
        // Final message after all themes have been shown
        handler.postDelayed(() -> {
            addSystemMessage("[System] ✨ Theme demo complete! Use 'theme:set <name>' to select your favorite theme.");
        }, themeKeys.length * 3000 + 1000);
        */
    }
    
    /**
     * Shows llama.cpp commands help
     */
    private void showLlamaCommandsHelp() {
        StringBuilder helpText = new StringBuilder();
        helpText.append("🦙 LLama.cpp Commands:\n\n");
        helpText.append("⚠️ EXPERIMENT REQUIRED:\n");
        helpText.append("🧪 experiment:gguf:enable\n");
        helpText.append("   • Enable GGUF model support (experimental)\n");
        helpText.append("🧪 experiment:gguf:disable\n");
        helpText.append("   • Disable GGUF model support\n");
        helpText.append("🧪 experiment:status\n");
        helpText.append("   • Check current experiment status\n\n");
        helpText.append("📁 llama:pick\n");
        helpText.append("   • Browse and select GGUF models from Downloads folder\n");
        helpText.append("   • (Requires GGUF experiment to be enabled)\n\n");
        helpText.append("📥 llama:download <url>\n");
        helpText.append("   • Download GGUF model from URL\n");
        helpText.append("   • Example: llama:download https://example.com/model.gguf\n");
        helpText.append("   • Saves to internal storage\n\n");
        helpText.append("📂 llama:load <path>\n");
        helpText.append("   • Load specific GGUF model by file path\n\n");
        helpText.append("🔧 Debug Commands:\n");
        helpText.append("   • debug:downloads - Scan Downloads folder\n");
        helpText.append("   • debug:permissions - Check storage permissions\n");
        helpText.append("   • debug:log - View app logs\n\n");
        helpText.append("💡 Tips:\n");
        helpText.append("   • GGUF models can be downloaded from Hugging Face\n");
        helpText.append("   • Smaller models (1-8GB) work best on mobile devices\n");
        helpText.append("   • Use llama:help to see this message again\n");
        helpText.append("   • GGUF support is experimental - enable at your own risk!\n\n");
        helpText.append("🎨 Theme Commands:\n");
        helpText.append("   • theme:list - Show all available themes\n");
        helpText.append("   • theme:set <name> - Apply specific theme\n");
        helpText.append("   • theme:current - Show current theme\n");
        helpText.append("   • theme:selector - Open theme selector\n");
        helpText.append("   • theme:demo - Demonstrate all themes");
        
        addSystemMessage(helpText.toString());
    }
}

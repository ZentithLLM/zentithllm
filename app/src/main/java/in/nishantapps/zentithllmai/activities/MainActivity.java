package in.nishantapps.zentithllmai.activities;

import android.content.ComponentName;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.util.Log;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

import in.nishantapps.zentithllmai.R;
import in.nishantapps.zentithllmai.extras.TermsBottomSheetDialog;
import in.nishantapps.zentithllmai.utils.LanguageUtils;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity_Glyph";
    TextView tagline;
    
    // Experimental Glyph Feature
    private GlyphManager mGM = null;
    private GlyphManager.Callback mCallback = null;
    private boolean isGlyphInitialized = false;
    private boolean isGlyphExperimentEnabled = false;
    private final LanguageUtils.LanguageChangeListener languageChangeListener = newLang -> runOnUiThread(this::refreshTranslations);
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Log.d(TAG, "═══════════════════════════════════════");
        Log.d(TAG, "🚀 MainActivity onCreate - Starting Glyph Integration");
        Log.d(TAG, "═══════════════════════════════════════");
        
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        tagline = findViewById(R.id.tagline);

    // Initial population of translations
    refreshTranslations();
    // Listen for language changes to update UI instantly
    LanguageUtils.registerLanguageChangeListener(languageChangeListener);
        
        // Check if experimental Glyph feature is enabled
        SharedPreferences prefs = getSharedPreferences("app_prefs", MODE_PRIVATE);
        isGlyphExperimentEnabled = prefs.getBoolean("experimental_glyph_enabled", false);
        Log.d(TAG, "🧪 Experimental Glyph Feature Status: " + (isGlyphExperimentEnabled ? "ENABLED" : "DISABLED"));
        
        // Initialize Glyph SDK only if experiment is enabled
        if (isGlyphExperimentEnabled) {
            Log.d(TAG, "� Experimental Glyph enabled - Initializing SDK following gylph.md pattern...");
            initExperimentalGlyph();
        } else {
            Log.d(TAG, "⏭️ Experimental Glyph disabled - Skipping initialization");
        }
        
        // Check if terms have been accepted
        boolean termsAccepted = prefs.getBoolean("terms_accepted", false);
        Log.d(TAG, "✓ Terms accepted status: " + termsAccepted);

        if (!termsAccepted) {
            Log.d(TAG, "📋 Showing terms dialog");
            // Show terms and conditions
            TermsBottomSheetDialog termsDialog = TermsBottomSheetDialog.newInstance();
            termsDialog.setOnTermsAcceptedListener(() -> {
                Log.d(TAG, "✅ Terms accepted - proceeding to chat activity");
                proceedToChatActivity();
            });
            termsDialog.show(getSupportFragmentManager(), "terms_dialog");
        } else {
            Log.d(TAG, "🎯 Terms already accepted - proceeding to chat activity");
            // Proceed to ChatActivity
            proceedToChatActivity();
        }
    }

    private void initExperimentalGlyph() {
        Log.d(TAG, "🧪 [EXPERIMENTAL] Initializing Glyph SDK...");
        
        try {
            // Device compatibility check for experimental feature
            boolean isNothingDevice = Common.is20111() || Common.is22111() || 
                                    Common.is23111() || Common.is23113() || Common.is24111();
            
            if (!isNothingDevice) {
                Log.w(TAG, "⚠️ [EXPERIMENTAL] Not a Nothing device - Glyph experiment may not work");
                return;
            }
            
            Log.d(TAG, "✅ [EXPERIMENTAL] Nothing device detected - proceeding with Glyph init");
            init();
            mGM = GlyphManager.getInstance(getApplicationContext());
            mGM.init(mCallback);
            
        } catch (Exception e) {
            Log.e(TAG, "❌ [EXPERIMENTAL] Error initializing Glyph: " + e.getMessage());
        }
    }

    private void init() {
        Log.d(TAG, "🔧 [EXPERIMENTAL] Creating Glyph callback following gylph.md Example 1...");
        mCallback = new GlyphManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName componentName) {
                Log.d(TAG, "✅ [EXPERIMENTAL] Glyph Service Connected: " + componentName.getClassName());
                
                // Register for appropriate device following gylph.md pattern
                Log.d(TAG, "📱 [EXPERIMENTAL] Checking device models and registering...");
                try {
                    if (Common.is20111()) {
                        Log.d(TAG, "📝 [EXPERIMENTAL] Registering for Nothing Phone (1)");
                        mGM.register(Glyph.DEVICE_20111);
                    }
                    if (Common.is22111()) {
                        Log.d(TAG, "📝 [EXPERIMENTAL] Registering for Nothing Phone (2)");
                        mGM.register(Glyph.DEVICE_22111);
                    }
                    if (Common.is23111()) {
                        Log.d(TAG, "📝 [EXPERIMENTAL] Registering for Nothing Phone (2a)");
                        mGM.register(Glyph.DEVICE_23111);
                    }
                    if (Common.is23113()) {
                        Log.d(TAG, "📝 [EXPERIMENTAL] Registering for Nothing Phone (2a Plus)");
                        mGM.register(Glyph.DEVICE_23113);
                    }
                    if (Common.is24111()) {
                        Log.d(TAG, "📝 [EXPERIMENTAL] Registering for Nothing Phone (3a) and Phone (3a) Pro");
                        mGM.register(Glyph.DEVICE_24111);
                    }
                    
                    Log.d(TAG, "🔓 [EXPERIMENTAL] Opening Glyph session...");
                    mGM.openSession();
                    isGlyphInitialized = true;
                    Log.d(TAG, "🎉 [EXPERIMENTAL] Glyph SDK successfully initialized!");
                    
                    // Test experimental Glyph functionality
                    testExperimentalGlyphFunctionality();
                    
                } catch (GlyphException e) {
                    Log.e(TAG, "❌ [EXPERIMENTAL] Error opening Glyph session: " + e.getMessage());
                    isGlyphInitialized = false;
                }
            }
            
            @Override
            public void onServiceDisconnected(ComponentName componentName) {
                Log.w(TAG, "⚠️ [EXPERIMENTAL] Glyph Service Disconnected: " + componentName.getClassName());
                try {
                    if (mGM != null) {
                        mGM.closeSession();
                    }
                } catch (GlyphException e) {
                    Log.e(TAG, "❌ [EXPERIMENTAL] Error closing session on disconnect: " + e.getMessage());
                }
                isGlyphInitialized = false;
            }
        };
    }
    
    private void testExperimentalGlyphFunctionality() {
        Log.d(TAG, "🧪 [EXPERIMENTAL] Testing Glyph functionality using gylph.md patterns...");
        
        if (!isGlyphExperimentEnabled || !isGlyphInitialized || mGM == null) {
            Log.w(TAG, "⚠️ [EXPERIMENTAL] Cannot test - Glyph experiment disabled or not initialized");
            return;
        }

        Log.d(TAG, "💡 [EXPERIMENTAL] Testing channel A using getGlyphFrameBuilder()...");
        GlyphFrame.Builder builder = mGM.getGlyphFrameBuilder();
        GlyphFrame frame = builder.buildChannelA().build();
        mGM.toggle(frame);
        Log.d(TAG, "✅ [EXPERIMENTAL] Channel A toggle successful");

        new Handler().postDelayed(() -> {
            Log.d(TAG, "💡 [EXPERIMENTAL] Testing channel B with animation...");
            GlyphFrame.Builder builder2 = mGM.getGlyphFrameBuilder();
            GlyphFrame frame2 = builder2.buildChannelB().buildInterval(10)
                    .buildCycles(2).buildPeriod(1000).build();
            mGM.animate(frame2);
            Log.d(TAG, "✅ [EXPERIMENTAL] Channel B animation successful");

            new Handler().postDelayed(() -> {
                Log.d(TAG, "💡 [EXPERIMENTAL] Testing channel C with animation...");
                GlyphFrame.Builder builder3 = mGM.getGlyphFrameBuilder();
                GlyphFrame frame3 = builder3.buildChannelC().build();
                mGM.animate(frame3);
                Log.d(TAG, "✅ [EXPERIMENTAL] Channel C animation successful");

                new Handler().postDelayed(() -> {
                    Log.d(TAG, "💡 [EXPERIMENTAL] Turning off all glyphs...");
                    mGM.turnOff();
                    Log.d(TAG, "✅ [EXPERIMENTAL] All glyphs turned off - Test completed!");
                }, 2000);

            }, 3000);

        }, 1000);

    }

    private void proceedToChatActivity() {
        Log.d(TAG, "🎯 Proceeding to chat activity with 5 second delay...");
        
        if (isGlyphExperimentEnabled && isGlyphInitialized) {
            Log.d(TAG, "💫 [EXPERIMENTAL] Starting farewell Glyph animation before transition...");
            startExperimentalFarewellGlyphAnimation();
        } else {
            Log.d(TAG, "⏭️ Glyph experiment disabled - skipping farewell animation");
        }
        
        Handler handler = new Handler();
        handler.postDelayed(() -> {
            Log.d(TAG, "🚀 Navigating to NewUIActivity");
            Intent intent = new Intent(MainActivity.this, FontSelectionActivity.class);
            startActivity(intent);
            finish();
        }, 5000);
    }
    
    private void startExperimentalFarewellGlyphAnimation() {
        Log.d(TAG, "👋 [EXPERIMENTAL] Starting farewell Glyph animation using gylph.md methods...");
        
        if (!isGlyphExperimentEnabled || !isGlyphInitialized || mGM == null) {
            Log.w(TAG, "⚠️ [EXPERIMENTAL] Cannot show farewell animation - experiment disabled or not initialized");
            return;
        }

        Log.d(TAG, "   ✨ [EXPERIMENTAL] Farewell sequence: A → B → C → OFF");

        // A channel using proper GlyphFrame.Builder
        Log.d(TAG, "   🔸 [EXPERIMENTAL] Farewell: A channel");
        GlyphFrame.Builder builder1 = mGM.getGlyphFrameBuilder();
        GlyphFrame frame1 = builder1.buildChannelA().build();
        mGM.toggle(frame1);

        new Handler().postDelayed(() -> {
            Log.d(TAG, "   🔸 [EXPERIMENTAL] Farewell: B channel");
            GlyphFrame.Builder builder2 = mGM.getGlyphFrameBuilder();
            GlyphFrame frame2 = builder2.buildChannelB().build();
            mGM.toggle(frame2);

            new Handler().postDelayed(() -> {
                Log.d(TAG, "   🔸 [EXPERIMENTAL] Farewell: C channels");
                GlyphFrame.Builder builder3 = mGM.getGlyphFrameBuilder();
                GlyphFrame frame3 = builder3.buildChannelC().build();
                mGM.toggle(frame3);

                new Handler().postDelayed(() -> {
                    Log.d(TAG, "   ⭕ [EXPERIMENTAL] Farewell: All OFF");
                    mGM.turnOff();
                    Log.d(TAG, "✅ [EXPERIMENTAL] Farewell animation completed!");
                }, 800);

            }, 800);

        }, 800);

    }
    
    @Override
    protected void onDestroy() {
        Log.d(TAG, "🧹 MainActivity onDestroy - Cleaning up Glyph resources...");
        LanguageUtils.unregisterLanguageChangeListener(languageChangeListener);
        
        if (isGlyphExperimentEnabled && mGM != null) {
            try {
                Log.d(TAG, "   🔒 [EXPERIMENTAL] Closing Glyph session...");
                mGM.closeSession();
            } catch (GlyphException e) {
                Log.e(TAG, "❌ [EXPERIMENTAL] Error closing Glyph session: " + e.getMessage());
            }
            
            Log.d(TAG, "   🔌 [EXPERIMENTAL] Uninitializing GlyphManager...");
            mGM.unInit();
            Log.d(TAG, "✅ [EXPERIMENTAL] Glyph cleanup completed");
        } else {
            Log.d(TAG, "⏭️ Glyph experiment disabled - no cleanup needed");
        }
        
        Log.d(TAG, "═══════════════════════════════════════");
        Log.d(TAG, "👋 MainActivity destroyed - Glyph logging ended");
        Log.d(TAG, "═══════════════════════════════════════");
        
        super.onDestroy();
    }

    private void refreshTranslations() {
        String taglineOnBoard = LanguageUtils.getTranslation(MainActivity.this, "splash_screen[0].splash_screen_tagline");
        if (taglineOnBoard != null && !taglineOnBoard.isEmpty()) {
            tagline.setText(taglineOnBoard);
            Log.d(TAG, "📝 Tagline refreshed: " + taglineOnBoard);
        } else {
            Log.w(TAG, "⚠️ Tagline translation missing for current language");
        }
    }
}


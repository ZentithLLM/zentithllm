package in.nishantapps.nothinggylph;

import android.content.ComponentName;
import android.content.Context;
import android.util.Log;

import com.nothing.ketchum.Common;
import com.nothing.ketchum.Glyph;
import com.nothing.ketchum.GlyphException;
import com.nothing.ketchum.GlyphFrame;
import com.nothing.ketchum.GlyphManager;

/**
 * Handles Glyph animations for supported Nothing devices.
 * Works only if the Nothing Glyph SDK (ketchum.jar) is included.
 */
public class NothingGylph {

    private static final String TAG = "NothingGylph";
    private final Context context;
    private GlyphManager glyphManager;

    public NothingGylph(Context context) {
        this.context = context.getApplicationContext();
    }

    /**
     * Initialize the GlyphManager and start animation once service connects.
     */
    public void initAndAnimate() {
        glyphManager = GlyphManager.getInstance(context);

        glyphManager.init(new GlyphManager.Callback() {
            @Override
            public void onServiceConnected(ComponentName name) {
                Log.d(TAG, "Glyph service connected");

                // Register based on device model
                try {
                    if (Common.is23111()) { // Nothing Phone (2a)
                        glyphManager.register(Glyph.DEVICE_23111);
                    } else if (Common.is22111()) { // Nothing Phone (2)
                        glyphManager.register(Glyph.DEVICE_22111);
                    } else if (Common.is22111()) { // Nothing Phone (1)
                        glyphManager.register(Glyph.DEVICE_22111);
                    } else {
                        Log.w(TAG, "Unsupported Nothing device, skipping glyph registration");
                        return;
                    }

                    glyphManager.openSession();
                    playGlowAnimation();

                } catch (GlyphException e) {
                    Log.e(TAG, "Failed to initialize glyph session: " + e.getMessage(), e);
                }
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
                Log.d(TAG, "Glyph service disconnected");
                closeSession();
            }
        });
    }

    /**
     * Example animation that briefly glows all segments.
     */
    private void playGlowAnimation() {
        try {
            GlyphFrame.Builder builder = glyphManager.getGlyphFrameBuilder();

            GlyphFrame frame = builder
                    .buildChannelA()
                    .buildChannelB()
                    .buildChannelC()
                    .buildPeriod(2000)   // duration per glow cycle
                    .buildCycles(1)      // one full glow cycle
                    .buildInterval(300)  // small pause between cycles
                    .build();

            glyphManager.animate(frame);
            Log.d(TAG, "Glyph animation started");

            // Turn off after 2.5s
            new Thread(() -> {
                try {
                    Thread.sleep(2500);
                    glyphManager.turnOff();
                    closeSession();
                    glyphManager.unInit();
                    Log.d(TAG, "Glyph animation finished and session closed");
                } catch (Exception e) {
                    Log.e(TAG, "Error while stopping animation", e);
                }
            }).start();

        } catch (Exception e) {
            Log.e(TAG, "Animation failed: " + e.getMessage(), e);
        }
    }

    /**
     * Closes the Glyph session safely.
     */
    private void closeSession() {
        try {
            if (glyphManager != null) {
                glyphManager.closeSession();
                glyphManager.unInit();
            }
        } catch (GlyphException e) {
            Log.e(TAG, "Failed to close glyph session: " + e.getMessage(), e);
        }
    }
}

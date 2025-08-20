package in.nishantapps.zentithllmai.extras;

import android.util.Log;

public class LlamaCpp {
    private static final String TAG = "LlamaCpp";
    private static boolean libraryLoaded = false;
    
    static {
        try {
            Log.d(TAG, "Attempting to load native library 'llama'...");
            System.loadLibrary("llama"); // Loads libllama.so (pre-built)
            libraryLoaded = true;
            Log.d(TAG, "Native library 'llama' loaded successfully");
        } catch (UnsatisfiedLinkError e) {
            Log.e(TAG, "Failed to load native library 'llama': " + e.getMessage());
            e.printStackTrace();
            throw e;
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error loading native library: " + e.getMessage());
            e.printStackTrace();
            throw new RuntimeException("Failed to load native library", e);
        }
    }

    // Check if library is loaded
    public static boolean isLibraryLoaded() {
        return libraryLoaded;
    }

    // Native functions
    public native long init(String modelPath);       // Load model
    public native String infer(long modelHandle, String prompt); // Run inference
    public native void free(long modelHandle);       // Free resources
}

# ==============================================================
# --- Core Android components ---
# ==============================================================
-keep class * extends android.app.Activity
-keep class * extends android.app.Service
-keep class * extends android.content.BroadcastReceiver
-keep class * extends android.content.ContentProvider
-keep class * extends androidx.fragment.app.Fragment

# ==============================================================
# --- Firebase / Play Services ---
# ==============================================================
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**

# ==============================================================
# --- Gson ---
# ==============================================================
-keep class com.google.gson.** { *; }
-keep class * {
    @com.google.gson.annotations.SerializedName <fields>;
}

# ==============================================================
# --- Retrofit / OkHttp ---
# ==============================================================
-keepattributes Signature
-keepattributes *Annotation*
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-dontwarn okio.**

# ==============================================================
# --- Room / SQLite ---
# ==============================================================
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# ==============================================================
# --- Protobuf warnings ---
# ==============================================================
-dontwarn com.google.protobuf.Internal$ProtoMethodMayReturnNull
-dontwarn com.google.protobuf.Internal$ProtoNonnullApi
-dontwarn com.google.protobuf.ProtoField
-dontwarn com.google.protobuf.ProtoPresenceBits
-dontwarn com.google.protobuf.ProtoPresenceCheckedField

# ==============================================================
# --- Firestore models ---
# ==============================================================
-keepclassmembers class in.nishantapps.zentithllmai.models.** {
    public <init>();
    public *;
}

# ==============================================================
# --- MediaPipe GenAI / LLM Inference ---
# ==============================================================
# Keep everything in LLM inference core
-keep class com.google.mediapipe.tasks.genai.llminference.** { *; }
-keep class com.google.mediapipe.tasks.core.** { *; }
-keep class com.google.mediapipe.framework.image.** { *; }
# Keep interfaces (prevents methods from being stripped)
-keep interface com.google.mediapipe.tasks.genai.llminference.** { *; }

-dontwarn com.google.mediapipe.framework.image.BitmapExtractor
-dontwarn com.google.mediapipe.framework.image.ByteBufferExtractor
-dontwarn com.google.mediapipe.framework.image.MPImage
-dontwarn com.google.mediapipe.framework.image.MPImageProperties
-dontwarn com.google.mediapipe.framework.image.MediaImageExtractor

# ==============================================================
# --- Your app's LLM callback ---
# ==============================================================
# Replace `your.package` with the actual package of your callback class
-keep class in.nishantapps.zentithllmai.** {
    public void onAsyncResponse(byte[]);
}

# If using lambdas, keep anonymous inner classes
-keepclassmembers class * {
    void onAsyncResponse(byte[]);
}

# ==============================================================
# --- General keep attributes ---
# ==============================================================
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations

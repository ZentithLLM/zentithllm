# =============================================================================
#  CORE OBFUSCATION & OPTIMIZATION
#  (Sources: 8, 16, 69)
# =============================================================================
# Enable aggressive optimizations
-optimizationpasses 10
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*,!code/allocation/variable
-allowaccessmodification
-mergeinterfacesaggressively
-overloadaggressively

# FLATTEN PACKAGE HIERARCHY
# This moves all classes into the root package or a single package '', making reverse engineering difficult.
-repackageclasses ''
-flattenpackagehierarchy ''

# RESOURCE OBFUSCATION
-adaptclassstrings
-adaptresourcefilenames
-adaptresourcefilecontents

# STANDARD ATTRIBUTES
# specific attributes required for crash reporting and annotation processing
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,*Annotation*,EnclosingMethod
-renamesourcefileattribute SourceFile

# IGNORE WARNINGS (Use carefully, but standard for complex builds)
-ignorewarnings

# =============================================================================
#  SECURITY: REMOVE LOGS & DEBUG INFO
#  (Sources: 52, 69)
# =============================================================================
# Completely remove all logging calls from the compiled bytecode
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
    public static *** wtf(...);
    public static *** println(...);
}

# =============================================================================
#  ANDROID CORE COMPONENTS
#  (Sources: 1, 20, 68)
# =============================================================================
# Keep entry points defined in Manifest, but allow optimizations inside them
-keep public class * extends android.app.Activity {
    protected void onCreate(android.os.Bundle);
    protected void onStart();
    protected void onResume();
    protected void onPause();
    protected void onStop();
    protected void onDestroy();
    public void *(android.view.View);
}

-keep public class * extends android.app.Service {
    public void onCreate();
    public int onStartCommand(android.content.Intent, int, int);
    public android.os.IBinder onBind(android.content.Intent);
    public void onDestroy();
}

-keep public class * extends android.app.Application {
    public void onCreate();
    protected void attachBaseContext(android.content.Context);
}

-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

# Fragments (AndroidX & Support)
-keep public class * extends androidx.fragment.app.Fragment {
    public void onViewCreated(android.view.View, android.os.Bundle);
    public void onActivityCreated(android.os.Bundle);
    public void onResume();
    public void onPause();
    public void onDestroy();
}

# Custom Views (Keep constructors for layout inflation)
-keepclasseswithmembers class * {
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Parcelable & Serializable (Keep essential parts for IPC/Storage)
-keepclassmembers class * implements android.os.Parcelable {
    static ** CREATOR;
}
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}

# R classes (Resource IDs) - Optimized to keep fields but allow class obfuscation if possible
-keepclassmembers class **.R$* {
    public static <fields>;
}

# =============================================================================
#  APP SPECIFIC: ZENTITH LLM
#  (Sources: 12, 13, 14, 42, 46)
# =============================================================================
# 1. MODELS: Allow class renaming (obfuscation) but keep fields for JSON serialization.
#    This is more secure than "-keep class ...models.**"
-keepclassmembers,allowobfuscation class in.nishantapps.zentithllmai.models.** {
    <fields>;
    <init>();
}

# 2. JNI / NATIVE CALLS: If you use C++ code, methods must match
-keepclasseswithmembernames class * {
    native <methods>;
}

# 3. CALLBACKS: Keep specific callback methods required by your logic
-keepclassmembers class in.nishantapps.zentithllmai.** {
    void onAsyncResponse(byte[]);
}

# 4. AGGRESSIVE OBFUSCATION FOR REST OF APP
#    Force renaming of everything else in your package not explicitly kept above.
-keepclassmembernames class !in.nishantapps.zentithllmai.R$*,
    !in.nishantapps.zentithllmai.BuildConfig,
    !in.nishantapps.zentithllmai.managers.**,
    !in.nishantapps.zentithllmai.services.**,
    !in.nishantapps.zentithllmai.receivers.**,
    !in.nishantapps.zentithllmai.activities.**,
    !in.nishantapps.zentithllmai.fragments.**,
    !in.nishantapps.zentithllmai.adapters.**,
    !in.nishantapps.zentithllmai.utils.**,
    !in.nishantapps.zentithllmai.views.**,
    !in.nishantapps.zentithllmai.widgets.** {
    <fields>;
    <methods>;
}

# =============================================================================
#  THIRD PARTY LIBRARIES
#  (Sources: 34, 36, 39, 41, 43, 75)
# =============================================================================

# --- Gson ---
# Secure approach: Only keep fields annotated with @SerializedName
-keepattributes Signature
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
    @com.google.gson.annotations.Expose <fields>;
}

# --- Retrofit / OkHttp ---
# Keep interfaces and methods annotated with HTTP verbs
-keep class retrofit2.** { *; }
-keepclasseswithmembers interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**

# --- Firebase & GMS ---
-keep class com.google.firebase.** { *; }
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.firebase.**
-dontwarn com.google.android.gms.**

# --- Room / SQLite ---
-keep class androidx.room.** { *; }
-dontwarn androidx.room.**

# --- MediaPipe / GenAI / LLM Inference ---
# Critical for your LLM functionality. Keep specific LLM inference classes.
-keep class com.google.mediapipe.tasks.genai.llminference.** { *; }
-keep class com.google.mediapipe.tasks.core.** { *; }
-keep class com.google.mediapipe.framework.image.** { *; }
-dontwarn com.google.mediapipe.framework.image.**
-dontwarn com.google.protobuf.**

# =============================================================================
#  ANNOTATIONS & REFLECTION
#  (Sources: 57, 74)
# =============================================================================
# Respect @Keep annotations provided by AndroidX
-keep,allowobfuscation @interface androidx.annotation.Keep
-keep @androidx.annotation.Keep class * { *; }
-keepclassmembers class * {
    @androidx.annotation.Keep *;
}
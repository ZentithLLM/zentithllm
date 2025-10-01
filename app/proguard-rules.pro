# ==============================================================
# --- Maximum Obfuscation ---
# ==============================================================
# Aggressive optimization and obfuscation settings
-optimizationpasses 10
-optimizationpasses 5
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-optimizationpasses 5
-optimizations !code/simplification/arithmetic,!code/simplification/cast,!field/*,!class/merging/*
-allowaccessmodification
-mergeinterfacesaggressively
-repackageclasses ''
-overloadaggressively
-useuniqueclassmembernames
-flattenpackagehierarchy ''
-adaptclassstrings
-adaptresourcefilenames
-adaptresourcefilecontents
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,*Annotation*,EnclosingMethod
-renamesourcefileattribute SourceFile
-dontpreverify
-verbose
-printmapping out.map
-printusage out.usage
-printseeds out.seeds
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*,!code/allocation/variable
-optimizationpasses 10
-dontusemixedcaseclassnames
-dontskipnonpubliclibraryclassmembers
-dontskipnonpubliclibraryclasses
-dontnote
-dontwarn
-ignorewarnings
-keepattributes *Annotation*,Signature,InnerClasses
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
-keepattributes Exceptions,Signature,Deprecated,Annotation,InnerClasses,EnclosingMethod
-keepattributes RuntimeVisibleAnnotations,RuntimeInvisibleAnnotations,RuntimeVisibleParameterAnnotations,RuntimeInvisibleParameterAnnotations
-keepattributes *Annotation*
-keepclassmembers enum * { *; }
-keepclassmembers class * implements java.io.Serializable {
    static final long serialVersionUID;
    private static final java.io.ObjectStreamField[] serialPersistentFields;
    private void writeObject(java.io.ObjectOutputStream);
    private void readObject(java.io.ObjectInputStream);
    java.lang.Object writeReplace();
    java.lang.Object readResolve();
}
-keepclassmembers class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator *;
}

# ==============================================================
# --- Core Android components (minimal keep) ---
# ==============================================================
-keep public class * extends android.app.Activity {
    public void *(android.view.View);
    protected void onCreate(android.os.Bundle);
    protected void onStart();
    protected void onResume();
    protected void onPause();
    protected void onStop();
    protected void onDestroy();
}

-keep public class * extends android.app.Service {
    protected void attachBaseContext(android.content.Context);
    public void onCreate();
    public int onStartCommand(android.content.Intent, int, int);
    public android.os.IBinder onBind(android.content.Intent);
    public void onDestroy();
}

-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider

-keep public class * extends android.app.Application {
    protected void attachBaseContext(android.content.Context);
    public void onCreate();
}

-keep public class * extends androidx.fragment.app.Fragment {
    public void onViewCreated(android.view.View, android.os.Bundle);
    public void onActivityCreated(android.os.Bundle);
    public void onResume();
    public void onPause();
    public void onDestroy();
}

# Only keep what's absolutely necessary for views
-keepclassmembers class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
    public void set*(***);
    public *** get*();
}

-keep public class * extends android.app.Dialog {
    public <init>(android.content.Context);
    public <init>(android.content.Context, int);
    protected void onCreate(android.os.Bundle);
}

# Keep only the necessary constructors for custom views
-keepclasseswithmembers class * {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Keep only the necessary methods for click listeners
-keepclassmembers class * {
    void *(**On*Click*);
    void *(**on*Click*);
    void *(**on*ItemClick*);
}

# Keep only the necessary methods for adapters
-keepclassmembers class * extends android.widget.AdapterView {
    void setOnItemClickListener(android.widget.AdapterView$OnItemClickListener);
    void setOnItemLongClickListener(android.widget.AdapterView$OnItemLongClickListener);
}

# Keep only the necessary methods for menus
-keepclassmembers class * {
    boolean onOptionsItemSelected(android.view.MenuItem);
    boolean onContextItemSelected(android.view.MenuItem);
    boolean onPrepareOptionsMenu(android.view.Menu);
    void onCreateOptionsMenu(android.view.Menu, android.view.MenuInflater);
}

# ==============================================================
# --- Firebase / Play Services ---
# ==============================================================
-keep class com.google.firebase.** { *; }
-dontwarn com.google.firebase.**
-keep class com.google.android.gms.** { *; }
-dontwarn com.google.android.gms.**
-keep class com.google.firebase.provider.** { *; }
-keep class com.google.firebase.iid.FirebaseInstanceId { *; }
-keep class com.google.firebase.messaging.FirebaseMessagingService { *; }

# ==============================================================
# --- Gson ---
# ==============================================================
-keep class com.google.gson.** { *; }
-keep class * implements com.google.gson.TypeAdapterFactory
-keep class * implements com.google.gson.JsonSerializer
-keep class * implements com.google.gson.JsonDeserializer
-keep class * {
    @com.google.gson.annotations.SerializedName <fields>;
    @com.google.gson.annotations.Expose <fields>;
}
-keepclassmembers,allowobfuscation class * {
    @com.google.gson.annotations.SerializedName <fields>;
    @com.google.gson.annotations.Expose <fields>;
}

# ==============================================================
# --- Retrofit / OkHttp ---
# ==============================================================
-keepattributes Signature
-keepattributes *Annotation*
-keepattributes EnclosingMethod
-keep class retrofit2.** { *; }
-keep interface retrofit2.** { *; }
-keepclasseswithmembers class * {
    @retrofit2.http.* <methods>;
}
-keepclasseswithmembers interface * {
    @retrofit2.http.* <methods>;
}
-dontwarn okhttp3.**
-dontwarn okio.**
-dontwarn javax.annotation.**
-dontwarn org.conscrypt.**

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
# --- LLM Callbacks and Models (minimal keep) ---
# ==============================================================
# Only keep the essential method signature, obfuscate the rest
-keepclassmembers class in.nishantapps.zentithllmai.** {
    void onAsyncResponse(byte[]);
    public <init>();
    private <fields>;
}

# Obfuscate model classes but keep their structure
-keepclassmembers,allowobfuscation class in.nishantapps.zentithllmai.models.** {
    *;
}
-keepclassmembernames class in.nishantapps.zentithllmai.models.** {
    <fields>;
}

# Add aggressive obfuscation for all other classes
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

# Obfuscate all method and field names in your code
-keepclassmembers,allowobfuscation class ** {
    <methods>;
    <fields>;
}

# Obfuscate all class names except for those that must be kept
-keepnames class !in.nishantapps.zentithllmai.R$*,
    !in.nishantapps.zentithllmai.BuildConfig,
    !in.nishantapps.zentithllmai.managers.**,
    !in.nishantapps.zentithllmai.services.**,
    !in.nishantapps.zentithllmai.receivers.**,
    !in.nishantapps.zentithllmai.activities.**,
    !in.nishantapps.zentithllmai.fragments.**,
    !in.nishantapps.zentithllmai.adapters.**,
    !in.nishantapps.zentithllmai.utils.**,
    !in.nishantapps.zentithllmai.views.**,
    !in.nishantapps.zentithllmai.widgets.**

# Obfuscate all package names
-repackageclasses ''
-allowaccessmodification
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 10

# Keep Parcelable models
-keep class * implements android.os.Parcelable {
  public static final android.os.Parcelable$Creator *;
}

# Keep R classes
-keepclassmembers class **.R$* {
    public static <fields>;
}

# ==============================================================
# --- General keep attributes ---
# ==============================================================
-keepattributes Signature, InnerClasses, EnclosingMethod
-keepattributes RuntimeVisibleAnnotations, RuntimeVisibleParameterAnnotations, RuntimeVisibleTypeAnnotations
-keepattributes *Annotation*
-keepattributes Exceptions
-keepattributes SourceFile,LineNumberTable
-keep public class * extends java.lang.Exception

# ==============================================================
# --- Advanced Obfuscation Rules ---
# ==============================================================
# Remove all debug information and logs
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
    public static *** wtf(...);
    public static *** println(...);
}

# Obfuscate resource names
-adaptclassstrings
-adaptresourcefilenames
-adaptresourcefilecontents

# Obfuscate string constants
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 10

# Obfuscate control flow
-overloadaggressively
-useuniqueclassmembernames
-flattenpackagehierarchy ''
-repackageclasses ''
-allowaccessmodification
-dontusemixedcaseclassnames

# Remove debug information
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable

# Obfuscate native method names
-keepclasseswithmembernames class * {
    native <methods>;
}

# Obfuscate enum values
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Obfuscate R classes
-keepclassmembers class **.R$* {
    public static <fields>;
}

# Obfuscate annotations
-keepattributes *Annotation*

# Obfuscate reflection targets
-keepclassmembers class * {
    @java.lang.Override <methods>;
    @androidx.annotation.Keep <methods>;
    @android.support.annotation.Keep <methods>;
}

# Obfuscate all other classes and members
-keepclassmembers,allowobfuscation class * {
    <fields>;
    <methods>;
}

# Final aggressive obfuscation settings
-optimizationpasses 10
-overloadaggressively
-useuniqueclassmembernames
-flattenpackagehierarchy ''
-repackageclasses ''
-allowaccessmodification
-dontusemixedcaseclassnames
-keepattributes Exceptions,InnerClasses,Signature,Deprecated,SourceFile,LineNumberTable,*Annotation*,EnclosingMethod
-renamesourcefileattribute SourceFile

# Keep native methods
-keepclasseswithmembernames class * {
    native <methods>;
}

# Keep View bindings
-keepclassmembers public class * extends android.view.View {
    void set*(***);
    *** get*();
}

# Keep onClick handlers
-keepclassmembers class * extends android.app.Activity {
    public void *(android.view.View);
}

# Keep enum classes
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep resource classes
-keepclassmembers class **.R$* {
    public static <fields>;
}

# For custom views
-keep public class * extends android.view.View {
    public <init>(android.content.Context);
    public <init>(android.content.Context, android.util.AttributeSet);
    public <init>(android.content.Context, android.util.AttributeSet, int);
}

# Keep application class
-keep public class * extends android.app.Application {
    public <init>();
    protected void attachBaseContext(android.content.Context);
}

# Keep the special static methods that are required in all enumeration classes.
-keepclassmembers class * extends java.lang.Enum {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}

# Keep names of classes that are used in layouts
-keep public class * extends android.view.View
-keep public class * extends android.app.Activity
-keep public class * extends android.app.Fragment
-keep public class * extends android.support.v4.app.Fragment
-keep public class * extends android.app.Application
-keep public class * extends android.app.Service
-keep public class * extends android.content.BroadcastReceiver
-keep public class * extends android.content.ContentProvider
-keep public class * extends android.app.backup.BackupAgentHelper
-keep public class * extends android.preference.Preference
-keep public class * extends android.support.v4.view.ViewPager
-keep public class * extends android.support.v4.app.FragmentActivity
-keep public class * extends android.support.v4.app.DialogFragment
-keep public class * extends android.support.v7.app.ActionBarActivity
-keep public class * extends android.support.v7.app.AppCompatActivity
-keep public class * extends com.actionbarsherlock.app.SherlockActivity
-keep public class * extends com.actionbarsherlock.app.SherlockFragmentActivity
-keep public class * extends com.actionbarsherlock.app.SherlockListFragment
-keep public class * extends com.actionbarsherlock.app.SherlockFragment
-keep public class * extends com.actionbarsherlock.app.SherlockListActivity

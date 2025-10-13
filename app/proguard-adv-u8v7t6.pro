# === ADVANCED u8v7t6 ===
-assumenosideeffects class android.util.Log {
    public static *** d(...);
    public static *** v(...);
    public static *** i(...);
    public static *** w(...);
    public static *** e(...);
    public static *** wtf(...);
    public static *** println(...);
}
-adaptclassstrings
-adaptresourcefilenames
-adaptresourcefilecontents
-optimizations !code/simplification/arithmetic,!field/*,!class/merging/*
-optimizationpasses 10
-overloadaggressively
-useuniqueclassmembernames
-flattenpackagehierarchy ''
-repackageclasses ''
-allowaccessmodification
-dontusemixedcaseclassnames
-renamesourcefileattribute SourceFile
-keepattributes SourceFile,LineNumberTable
-keepclasseswithmembernames class * {
    native <methods>;
}
-keepclassmembers enum * {
    public static **[] values();
    public static ** valueOf(java.lang.String);
}
-keepclassmembers class **.R$* {
    public static <fields>;
}
-keepattributes *Annotation*
-keepclassmembers class * {
    @java.lang.Override <methods>;
    @androidx.annotation.Keep <methods>;
    @android.support.annotation.Keep <methods>;
}
-keepclassmembers,allowobfuscation class * {
    <fields>;
    <methods>;
}

# === MODELS & LLM m3n4b5 ===
-keepclassmembers class in.nishantapps.zentithllmai.models.** {
    public <init>();
    public *;
}
-keepclassmembers class in.nishantapps.zentithllmai.** {
    void onAsyncResponse(byte[]);
    public <init>();
    private <fields>;
}
-keepclassmembers,allowobfuscation class in.nishantapps.zentithllmai.models.** {
    *;
}
-keepclassmembernames class in.nishantapps.zentithllmai.models.** {
    <fields>;
}
-keepclassmembernames class !in.nishantapps.zentithllmai.R$*,!in.nishantapps.zentithllmai.BuildConfig,!in.nishantapps.zentithllmai.managers.**,!in.nishantapps.zentithllmai.services.**,!in.nishantapps.zentithllmai.receivers.**,!in.nishantapps.zentithllmai.activities.**,!in.nishantapps.zentithllmai.fragments.**,!in.nishantapps.zentithllmai.adapters.**,!in.nishantapps.zentithllmai.utils.**,!in.nishantapps.zentithllmai.views.**,!in.nishantapps.zentithllmai.widgets.** {
    <fields>;
    <methods>;
}

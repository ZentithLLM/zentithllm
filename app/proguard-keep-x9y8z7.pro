# === KEEP RULES x9y8z7 ===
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

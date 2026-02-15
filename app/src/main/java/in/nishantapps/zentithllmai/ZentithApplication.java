package in.nishantapps.zentithllmai;

import android.app.Application;
import android.content.Context;
import com.google.android.play.core.splitcompat.SplitCompat;

public class ZentithApplication extends Application {
    @Override
    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        SplitCompat.install(this);
    }
}

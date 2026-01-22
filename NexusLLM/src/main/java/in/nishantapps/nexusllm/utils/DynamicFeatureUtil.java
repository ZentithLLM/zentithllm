package in.nishantapps.zentithllmai.utils;

import android.content.Context;
import com.google.android.play.core.splitinstall.SplitInstallManager;
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory;

public class DynamicFeatureUtil {

    public static boolean isFeatureInstalled(Context context, String moduleName) {
        SplitInstallManager manager =
                SplitInstallManagerFactory.create(context);

        return manager.getInstalledModules().contains(moduleName);
    }
}

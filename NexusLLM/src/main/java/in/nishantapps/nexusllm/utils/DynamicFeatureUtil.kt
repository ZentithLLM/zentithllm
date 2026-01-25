package `in`.nishantapps.nexusllm.utils

import android.content.Context
import com.google.android.play.core.splitinstall.SplitInstallManagerFactory

object DynamicFeatureUtil {
    fun isFeatureInstalled(context: Context, moduleName: String?): Boolean {
        val manager =
            SplitInstallManagerFactory.create(context)

        return manager.getInstalledModules().contains(moduleName)
    }
}

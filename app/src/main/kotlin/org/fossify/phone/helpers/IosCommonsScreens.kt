package org.fossify.phone.helpers

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.widget.LinearLayout
import com.google.android.material.appbar.MaterialToolbar
import org.fossify.commons.activities.CustomizationActivity

/**
 * Gives the screens of Fossify Commons that are built from views the same iOS grouped look as the
 * app's own settings. It runs after the screen colored itself in onResume.
 */
object IosCommonsScreens : Application.ActivityLifecycleCallbacks {
    override fun onActivityResumed(activity: Activity) {
        if (activity is CustomizationActivity) {
            activity.window.decorView.post { styleCustomization(activity) }
        }
    }

    private fun styleCustomization(activity: Activity) {
        if (activity.isFinishing) {
            return
        }

        val holder = activity.findViewById<LinearLayout>(org.fossify.phone.R.id.customization_holder) ?: return
        val toolbar = activity.findViewById<MaterialToolbar>(org.fossify.phone.R.id.customization_toolbar)
        activity.applyIosSettingsStyle(holder, toolbar)
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) = Unit

    override fun onActivityPaused(activity: Activity) = Unit

    override fun onActivityStopped(activity: Activity) = Unit

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

    override fun onActivityDestroyed(activity: Activity) = Unit
}

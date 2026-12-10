package org.fossify.phone

import org.fossify.commons.FossifyApp
import org.fossify.phone.helpers.IosCommonsScreens

/** The Fossify app, plus the iOS look for the screens that come from Fossify Commons. */
class IosApp : FossifyApp() {
    override fun onCreate() {
        super.onCreate()
        registerActivityLifecycleCallbacks(IosCommonsScreens)
    }
}

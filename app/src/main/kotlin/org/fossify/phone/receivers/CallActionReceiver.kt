package org.fossify.phone.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import org.fossify.phone.activities.CallActivity
import org.fossify.phone.extensions.keyguardManager
import org.fossify.phone.helpers.ACCEPT_CALL
import org.fossify.phone.helpers.CallManager
import org.fossify.phone.helpers.DECLINE_CALL
import org.fossify.phone.helpers.TOGGLE_MUTE
import org.fossify.phone.helpers.TOGGLE_SPEAKER

class CallActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            ACCEPT_CALL -> {
                CallManager.accept()
                // don't pull the user out of the app they are using, the notification leads to the call screen
                if (context.keyguardManager.isKeyguardLocked) {
                    context.startActivity(CallActivity.getStartIntent(context))
                }
            }

            DECLINE_CALL -> CallManager.reject()
            TOGGLE_SPEAKER -> CallManager.toggleSpeaker()
            TOGGLE_MUTE -> CallManager.toggleMute()
        }
    }
}

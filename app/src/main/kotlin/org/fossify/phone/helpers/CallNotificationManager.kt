package org.fossify.phone.helpers

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager.IMPORTANCE_DEFAULT
import android.app.NotificationManager.IMPORTANCE_HIGH
import android.app.PendingIntent
import android.app.Person
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.widget.RemoteViews
import org.fossify.commons.extensions.notificationManager
import org.fossify.commons.extensions.setText
import org.fossify.commons.extensions.setVisibleIf
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.commons.helpers.isQPlus
import org.fossify.commons.helpers.isSPlus
import org.fossify.phone.R
import org.fossify.phone.activities.CallActivity
import org.fossify.phone.receivers.CallActionReceiver

class CallNotificationManager(private val service: Service) {
    companion object {
        private const val CALL_NOTIFICATION_ID = 42
        private const val ACCEPT_CALL_CODE = 0
        private const val DECLINE_CALL_CODE = 1
        private val ENDED_STATES = arrayOf(Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED)
    }

    private val context: Context = service
    private val mainHandler = Handler(Looper.getMainLooper())
    private val notificationManager = context.notificationManager
    private val callContactAvatarHelper = CallContactAvatarHelper(context)

    @SuppressLint("NewApi")
    fun setupNotification(lowPriority: Boolean = false) = ensureBackgroundThread {
        val call = CallManager.getPrimaryCall()
        getCallContact(context.applicationContext, call) { callContact ->
            val callContactAvatar = callContactAvatarHelper.getCallContactAvatar(callContact)
            // without a call there is nothing to show, it can end while the contact is being loaded
            val callState = CallManager.getState() ?: return@getCallContact
            val isHighPriority = callState == Call.STATE_RINGING && !lowPriority
            val channelId =
                if (isHighPriority) "simple_dialer_call_high_priority" else "simple_dialer_call"
            createNotificationChannel(isHighPriority, channelId)

            val openAppIntent = CallActivity.getStartIntent(context)
            val openAppPendingIntent =
                PendingIntent.getActivity(context, 0, openAppIntent, PendingIntent.FLAG_MUTABLE)

            val acceptCallIntent = Intent(context, CallActionReceiver::class.java)
            acceptCallIntent.action = ACCEPT_CALL
            val acceptPendingIntent =
                PendingIntent.getBroadcast(
                    context,
                    ACCEPT_CALL_CODE,
                    acceptCallIntent,
                    PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE
                )

            val declineCallIntent = Intent(context, CallActionReceiver::class.java)
            declineCallIntent.action = DECLINE_CALL
            val declinePendingIntent =
                PendingIntent.getBroadcast(
                    context,
                    DECLINE_CALL_CODE,
                    declineCallIntent,
                    PendingIntent.FLAG_CANCEL_CURRENT or PendingIntent.FLAG_MUTABLE
                )

            var callerName = callContact.name.ifEmpty { context.getString(R.string.unknown_caller) }
            if (callContact.numberLabel.isNotEmpty()) {
                callerName += " - ${callContact.numberLabel}"
            }

            val contentTextId = getStatusTextId(callState)

            val collapsedView = RemoteViews(context.packageName, R.layout.call_notification).apply {
                setText(R.id.notification_caller_name, callerName)
                setText(R.id.notification_call_status, context.getString(contentTextId))
                setVisibleIf(R.id.notification_accept_call, callState == Call.STATE_RINGING)

                setOnClickPendingIntent(R.id.notification_decline_call, declinePendingIntent)
                setOnClickPendingIntent(R.id.notification_accept_call, acceptPendingIntent)

                if (callContactAvatar != null) {
                    setImageViewBitmap(
                        R.id.notification_thumbnail,
                        callContactAvatarHelper.getCircularBitmap(callContactAvatar)
                    )
                }
            }

            val builder = Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_phone_vector)
                .setContentIntent(openAppPendingIntent)
                .setCategory(Notification.CATEGORY_CALL)
                .setCustomContentView(collapsedView)
                .setOngoing(true)
                .setUsesChronometer(callState == Call.STATE_ACTIVE)
                .setChannelId(channelId)
                .setStyle(Notification.DecoratedCustomViewStyle())

            if (isHighPriority) {
                builder.setFullScreenIntent(openAppPendingIntent, true)
            }

            val notification = builder.build()
            if (callState in ENDED_STATES || !isSPlus()) {
                postNotification(callState, notification)
                return@getCallContact
            }

            val status = context.getString(contentTextId)
            val person = Person.Builder()
                .setName(callerName)
                .setIcon(callContactAvatar?.let { Icon.createWithBitmap(it) })
                .setImportant(true)
                .build()

            val callStyleBuilder = Notification.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_phone_vector)
                .setContentIntent(openAppPendingIntent)
                .setCategory(Notification.CATEGORY_CALL)
                .setOngoing(true)

            if (callState == Call.STATE_RINGING) {
                callStyleBuilder
                    .setContentText(status)
                    .setStyle(Notification.CallStyle.forIncomingCall(person, declinePendingIntent, acceptPendingIntent))
            } else {
                callStyleBuilder
                    .setContentText(getAudioStatus() ?: status)
                    .setStyle(Notification.CallStyle.forOngoingCall(person, declinePendingIntent))
                    .addAction(getAction(TOGGLE_SPEAKER, R.drawable.ic_ios_speaker_fill, R.string.audio_route_speaker))
                    .addAction(getAction(TOGGLE_MUTE, R.drawable.ic_ios_mic_slash_fill, R.string.mute))
                showCallTimer(callStyleBuilder, call, callState)
            }

            if (isHighPriority) {
                callStyleBuilder.setFullScreenIntent(openAppPendingIntent, true)
            }

            postNotification(callState, notification, callStyleBuilder.build(), openAppPendingIntent)
        }
    }

    private fun getStatusTextId(callState: Int?) = when (callState) {
        Call.STATE_RINGING -> R.string.is_calling
        Call.STATE_DIALING -> R.string.dialing
        Call.STATE_DISCONNECTED -> R.string.call_ended
        Call.STATE_DISCONNECTING -> R.string.call_ending
        else -> R.string.ongoing_call
    }

    private fun showCallTimer(builder: Notification.Builder, call: Call?, callState: Int) {
        val connectTime = call?.details?.connectTimeMillis ?: 0L
        if (callState == Call.STATE_ACTIVE && connectTime > 0L) {
            builder.setWhen(connectTime).setShowWhen(true).setUsesChronometer(true)
        }
    }

    /** What is turned on, as the buttons of the call style look the same in both states. */
    private fun getAudioStatus(): String? {
        return listOfNotNull(
            R.string.audio_route_speaker.takeIf { CallManager.isSpeakerOn() },
            R.string.mute.takeIf { CallManager.isMuted() }
        ).joinToString(" · ") { context.getString(it) }.ifEmpty { null }
    }

    private fun getAction(action: String, iconId: Int, titleId: Int): Notification.Action {
        val intent = Intent(context, CallActionReceiver::class.java).setAction(action)
        val pendingIntent = PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
        val icon = Icon.createWithResource(context, iconId)
        return Notification.Action.Builder(icon, context.getString(titleId), pendingIntent).build()
    }

    /**
     * The call style of the system is kept at the top of the notification shade, custom layouts are not on every phone.
     * It is also as tall when expanded as when it pops up, so there is no expand arrow on an incoming call.
     */
    private fun postNotification(
        callState: Int?,
        notification: Notification,
        callStyleNotification: Notification? = null,
        fullScreenIntent: PendingIntent? = null
    ) {
        mainHandler.post {
            // it's rare but possible for the call state to change by now
            if (CallManager.getState() == callState) {
                val isPosted = callStyleNotification != null && (
                    startForeground(callStyleNotification) || notifyCallStyle(callStyleNotification, fullScreenIntent)
                    )
                if (!isPosted) {
                    notificationManager.notify(CALL_NOTIFICATION_ID, notification)
                }
            }
        }
    }

    /**
     * Without a foreground service the system accepts the call style only with a full screen intent. It does not open
     * anything during a call, the notification channel used then is not important enough for that.
     */
    private fun notifyCallStyle(notification: Notification, fullScreenIntent: PendingIntent?): Boolean {
        if (fullScreenIntent == null) {
            return false
        }

        return try {
            notification.fullScreenIntent = fullScreenIntent
            notificationManager.notify(CALL_NOTIFICATION_ID, notification)
            true
        } catch (_: Exception) {
            false
        }
    }

    /** Returns false if the system refused it, a plain notification has to be shown then. */
    private fun startForeground(notification: Notification): Boolean {
        return try {
            if (isQPlus()) {
                service.startForeground(
                    CALL_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL
                )
            } else {
                service.startForeground(CALL_NOTIFICATION_ID, notification)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    fun createNotificationChannel(isHighPriority: Boolean, channelId: String) {
        val name = if (isHighPriority) {
            context.getString(R.string.call_notification_channel_high_priority)
        } else {
            context.getString(R.string.call_notification_channel)
        }

        val importance = if (isHighPriority) IMPORTANCE_HIGH else IMPORTANCE_DEFAULT
        NotificationChannel(channelId, name, importance).apply {
            setSound(null, null)
            notificationManager.createNotificationChannel(this)
        }
    }

    fun cancelNotification() {
        service.stopForeground(Service.STOP_FOREGROUND_REMOVE)
        notificationManager.cancel(CALL_NOTIFICATION_ID)
    }
}

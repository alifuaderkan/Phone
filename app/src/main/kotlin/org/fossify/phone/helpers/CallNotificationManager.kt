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
import android.content.res.Configuration
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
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
        private const val DARK_BACKGROUND = 0xFF1C1C1E.toInt()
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
            if (callState in ENDED_STATES) {
                postNotification(callState, notification)
                return@getCallContact
            }

            if (callState != Call.STATE_RINGING) {
                val ongoingNotification = buildOngoingNotification(
                    channelId = channelId,
                    callerName = callerName,
                    status = context.getString(contentTextId),
                    connectTime = getConnectTime(call, callState),
                    openAppIntent = openAppPendingIntent,
                    endCallIntent = declinePendingIntent
                )
                postNotification(callState, ongoingNotification, ongoingNotification)
                return@getCallContact
            }

            val callStyleNotification = if (isSPlus()) {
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
                    .setContentText(context.getString(contentTextId))
                    .setStyle(Notification.CallStyle.forIncomingCall(person, declinePendingIntent, acceptPendingIntent))

                if (isHighPriority) {
                    callStyleBuilder.setFullScreenIntent(openAppPendingIntent, true)
                }

                callStyleBuilder.build()
            } else {
                notification
            }

            postNotification(callState, notification, callStyleNotification)
        }
    }

    private fun getStatusTextId(callState: Int?) = when (callState) {
        Call.STATE_RINGING -> R.string.is_calling
        Call.STATE_DIALING -> R.string.dialing
        Call.STATE_DISCONNECTED -> R.string.call_ended
        Call.STATE_DISCONNECTING -> R.string.call_ending
        else -> R.string.ongoing_call
    }

    private fun getConnectTime(call: Call?, callState: Int): Long {
        return if (callState == Call.STATE_ACTIVE) call?.details?.connectTimeMillis ?: 0L else 0L
    }

    /**
     * Not the call style of the system, that always has the end call button first. As a colorized foreground service
     * it is still kept at the top of the notification shade.
     */
    private fun buildOngoingNotification(
        channelId: String,
        callerName: String,
        status: String,
        connectTime: Long,
        openAppIntent: PendingIntent,
        endCallIntent: PendingIntent
    ): Notification {
        val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        val isDark = nightMode == Configuration.UI_MODE_NIGHT_YES

        fun getView(layoutId: Int) = RemoteViews(context.packageName, layoutId).apply {
            val textColor = if (isDark) Color.WHITE else Color.BLACK
            setTextColor(R.id.notification_caller_name, textColor)
            setTextColor(R.id.notification_call_status, textColor)
            setTextColor(R.id.notification_call_timer, textColor)

            setText(R.id.notification_caller_name, callerName)
            setText(R.id.notification_call_status, status)
            setVisibleIf(R.id.notification_call_status, connectTime == 0L)
            setVisibleIf(R.id.notification_call_timer, connectTime > 0L)
            if (connectTime > 0L) {
                val base = SystemClock.elapsedRealtime() - (System.currentTimeMillis() - connectTime)
                setChronometer(R.id.notification_call_timer, base, null, true)
            }

            val isSpeakerOn = CallManager.isSpeakerOn()
            val speakerDescription = if (isSpeakerOn) R.string.turn_speaker_off else R.string.turn_speaker_on
            setupToggle(R.id.notification_speaker, isSpeakerOn, isDark, speakerDescription, TOGGLE_SPEAKER)

            val isMuted = CallManager.isMuted()
            val muteDescription = if (isMuted) R.string.turn_microphone_on else R.string.turn_microphone_off
            setupToggle(R.id.notification_mute, isMuted, isDark, muteDescription, TOGGLE_MUTE)

            setOnClickPendingIntent(R.id.notification_end_call, endCallIntent)
        }

        return Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_phone_vector)
            .setContentIntent(openAppIntent)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setShowWhen(false)
            .setColor(if (isDark) DARK_BACKGROUND else Color.WHITE)
            .setColorized(true)
            .setCustomContentView(getView(R.layout.call_notification_ongoing))
            .setCustomBigContentView(getView(R.layout.call_notification_ongoing_expanded))
            .setStyle(Notification.DecoratedCustomViewStyle())
            .build()
    }

    /** Like on the call screen, a control that is turned on is filled and its glyph is inverted. */
    private fun RemoteViews.setupToggle(id: Int, isOn: Boolean, isDark: Boolean, descriptionId: Int, action: String) {
        val background = when {
            !isOn -> R.drawable.call_notification_button
            isDark -> R.drawable.call_notification_button_on_dark
            else -> R.drawable.call_notification_button_on_light
        }
        setInt(id, "setBackgroundResource", background)
        setInt(id, "setColorFilter", if (isOn == isDark) Color.BLACK else Color.WHITE)
        setContentDescription(id, context.getString(descriptionId))

        val intent = Intent(context, CallActionReceiver::class.java).setAction(action)
        setOnClickPendingIntent(id, PendingIntent.getBroadcast(context, 0, intent, PendingIntent.FLAG_IMMUTABLE))
    }

    /**
     * The call style of the system is as tall when expanded as when it pops up, unlike a custom layout, so there is no
     * expand arrow on an incoming call. Both this style and a colorized notification require a foreground service.
     */
    private fun postNotification(
        callState: Int?,
        notification: Notification,
        foregroundNotification: Notification? = null
    ) {
        mainHandler.post {
            // it's rare but possible for the call state to change by now
            if (CallManager.getState() == callState) {
                if (foregroundNotification == null || !startForeground(foregroundNotification)) {
                    notificationManager.notify(CALL_NOTIFICATION_ID, notification)
                }
            }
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

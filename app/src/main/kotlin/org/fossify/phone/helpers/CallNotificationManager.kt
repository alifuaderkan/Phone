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
import android.graphics.Bitmap
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.telecom.Call
import android.widget.RemoteViews
import androidx.annotation.RequiresApi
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
        private val NOT_ONGOING_STATES = arrayOf(Call.STATE_RINGING, Call.STATE_DISCONNECTING, Call.STATE_DISCONNECTED)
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
                // Give the expanded and heads-up states the same layout as the collapsed one, so
                // the system sees nothing to expand and hides the chevron in the top right.
                .setCustomBigContentView(collapsedView)
                .setCustomHeadsUpContentView(collapsedView)
                .setOngoing(true)
                .setUsesChronometer(callState == Call.STATE_ACTIVE)
                .setChannelId(channelId)
                .setStyle(Notification.DecoratedCustomViewStyle())

            if (isHighPriority) {
                builder.setFullScreenIntent(openAppPendingIntent, true)
            }

            val notification = builder.build()
            if (callState in NOT_ONGOING_STATES) {
                postNotification(callState, notification)
                return@getCallContact
            }

            val ongoingNotification = if (isSPlus()) {
                buildOngoingCallNotification(
                    channelId = channelId,
                    callerName = callerName,
                    avatar = callContactAvatar,
                    status = context.getString(contentTextId),
                    connectTime = getConnectTime(call, callState),
                    openAppIntent = openAppPendingIntent,
                    hangUpIntent = declinePendingIntent
                )
            } else {
                notification
            }

            postNotification(callState, notification, ongoingNotification)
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

    private fun postNotification(
        callState: Int?,
        notification: Notification,
        ongoingNotification: Notification? = null
    ) {
        mainHandler.post {
            // it's rare but possible for the call state to change by now
            if (CallManager.getState() == callState) {
                if (ongoingNotification == null || !startForeground(ongoingNotification)) {
                    notificationManager.notify(CALL_NOTIFICATION_ID, notification)
                }
            }
        }
    }

    /**
     * The system's own ongoing call style. Together with the foreground service it is kept at the top of the
     * notification shade, and Android shows a call timer in the status bar that leads back to the call.
     */
    @RequiresApi(Build.VERSION_CODES.S)
    private fun buildOngoingCallNotification(
        channelId: String,
        callerName: String,
        avatar: Bitmap?,
        status: String,
        connectTime: Long,
        openAppIntent: PendingIntent,
        hangUpIntent: PendingIntent
    ): Notification {
        val person = Person.Builder()
            .setName(callerName)
            .setIcon(avatar?.let { Icon.createWithBitmap(it) })
            .setImportant(true)
            .build()

        val builder = Notification.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_phone_vector)
            .setContentIntent(openAppIntent)
            .setContentText(status)
            .setCategory(Notification.CATEGORY_CALL)
            .setOngoing(true)
            .setStyle(Notification.CallStyle.forOngoingCall(person, hangUpIntent))

        if (connectTime > 0) {
            builder.setWhen(connectTime).setShowWhen(true).setUsesChronometer(true)
        }

        return builder.build()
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

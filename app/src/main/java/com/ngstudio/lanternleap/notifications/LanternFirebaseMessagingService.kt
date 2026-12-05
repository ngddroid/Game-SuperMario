package com.ngstudio.lanternleap.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.analytics.Analytics

/**
 * Handles incoming Firebase Cloud Messaging push notifications (both foreground notification
 * payloads and data payloads) and registration token updates.
 */
class LanternFirebaseMessagingService : FirebaseMessagingService() {
    companion object {
        private const val TAG = "LanternFCM"
    }

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "FCM Token refreshed: $token")
        Notifications.onNewToken(applicationContext, token)
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return
        val target = message.data["target"] ?: ""

        Log.i(TAG, "Push message received from=${message.from} title=$title target=$target")
        Analytics.notificationEvent("received", "push", target)
        Notifications.showPushNotification(applicationContext, title, body, target)
    }
}

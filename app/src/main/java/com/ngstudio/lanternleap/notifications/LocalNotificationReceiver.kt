package com.ngstudio.lanternleap.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.ngstudio.lanternleap.data.Save

/**
 * Receives scheduled local reminder alarms and device boot broadcasts to show or reschedule
 * daily Lantern Leap reminders.
 */
class LocalNotificationReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_REMINDER = "com.ngstudio.lanternleap.ACTION_LOCAL_REMINDER"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val appCtx = context.applicationContext
        Save.initIfNeeded(appCtx)

        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                Notifications.createChannels(appCtx)
                Notifications.scheduleReminders(appCtx)
            }
            ACTION_REMINDER -> {
                if (!Save.notificationsEnabled) return
                val id = intent.getIntExtra(Notifications.EXTRA_REMINDER_ID, Notifications.REMINDER_DAILY_ID)
                val title = intent.getStringExtra(Notifications.EXTRA_TITLE) ?: "Daily Lanterns Ready!"
                val body = intent.getStringExtra(Notifications.EXTRA_BODY)
                    ?: "Jump back into Lantern Leap for today's rewards!"
                val target = intent.getStringExtra(Notifications.EXTRA_NOTIF_TARGET) ?: "daily"
                Notifications.showNotification(
                    context = appCtx,
                    channelId = Notifications.CHANNEL_REMINDERS,
                    notificationId = id,
                    title = title,
                    body = body,
                    kind = "local",
                    target = target,
                    priority = NotificationCompat.PRIORITY_DEFAULT,
                )
                Notifications.scheduleReminders(appCtx)
            }
        }
    }
}

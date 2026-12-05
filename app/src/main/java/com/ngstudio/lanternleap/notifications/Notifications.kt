package com.ngstudio.lanternleap.notifications

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import com.ngstudio.lanternleap.MainActivity
import com.ngstudio.lanternleap.R
import com.ngstudio.lanternleap.analytics.Analytics
import com.ngstudio.lanternleap.data.Save
import com.ngstudio.lanternleap.ui.Nav
import com.ngstudio.lanternleap.ui.Screen
import java.util.Calendar
import java.util.concurrent.atomic.AtomicInteger

/**
 * Manages notification channels, FCM token retrieval, local reminder scheduling,
 * and notification tap routing.
 */
object Notifications {
    private const val TAG = "LanternFCM"
    private const val PREFS = "lantern_notifs"
    private const val KEY_TOKEN = "fcm_token"
    private const val KEY_PERMISSION_ASKED = "perm_asked"

    const val CHANNEL_PUSH = "lantern_push"
    const val CHANNEL_REMINDERS = "lantern_reminders"

    const val EXTRA_NOTIF_KIND = "notif_kind"
    const val EXTRA_NOTIF_TARGET = "notif_target"
    const val EXTRA_REMINDER_ID = "reminder_id"
    const val EXTRA_TITLE = "notif_title"
    const val EXTRA_BODY = "notif_body"

    const val REMINDER_DAILY_ID = 1001
    const val REMINDER_COMEBACK_ID = 1002
    private const val TEST_LOCAL_ID = 2001
    private val pushIdSeq = AtomicInteger(3000)

    var fcmToken by mutableStateOf<String?>(null)
        private set

    var pendingOpenDaily by mutableStateOf(false)

    fun init(context: Context) {
        val appCtx = context.applicationContext
        createChannels(appCtx)
        val cached = appCtx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_TOKEN, null)
        if (!cached.isNullOrBlank()) {
            fcmToken = cached
            Log.i(TAG, "Cached FCM Token: $cached")
        }
        fetchFcmToken(appCtx)
    }

    fun createChannels(context: Context) {
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        val push = NotificationChannel(
            CHANNEL_PUSH,
            context.getString(R.string.notif_channel_push),
            NotificationManager.IMPORTANCE_HIGH,
        ).apply {
            description = context.getString(R.string.notif_channel_push_desc)
            enableVibration(true)
        }
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            context.getString(R.string.notif_channel_reminders),
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply {
            description = context.getString(R.string.notif_channel_reminders_desc)
        }
        nm.createNotificationChannel(push)
        nm.createNotificationChannel(reminders)
    }

    fun fetchFcmToken(context: Context) {
        try {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) return
            FirebaseMessaging.getInstance().token.addOnCompleteListener { task ->
                if (!task.isSuccessful) {
                    Log.w(TAG, "Fetching FCM registration token failed", task.exception)
                    return@addOnCompleteListener
                }
                val token = task.result
                if (!token.isNullOrBlank()) {
                    onNewToken(appCtx, token)
                }
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to fetch FCM token: ${t.message}")
        }
    }

    fun onNewToken(context: Context, token: String) {
        fcmToken = token
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_TOKEN, token)
            .apply()
        Log.i(TAG, "FCM Token: $token")
        Analytics.setCrashKey("fcm_token_ready", "true")
    }

    fun hasPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun wasPermissionPrompted(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_PERMISSION_ASKED, false)

    fun markPermissionPrompted(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_PERMISSION_ASKED, true)
            .apply()
    }

    fun showPushNotification(context: Context, title: String, body: String, target: String = "") {
        showNotification(
            context = context,
            channelId = CHANNEL_PUSH,
            notificationId = pushIdSeq.incrementAndGet(),
            title = title,
            body = body,
            kind = "push",
            target = target,
            priority = NotificationCompat.PRIORITY_HIGH,
        )
    }

    fun showTestLocalNotification(context: Context) {
        createChannels(context)
        showNotification(
            context = context,
            channelId = CHANNEL_REMINDERS,
            notificationId = TEST_LOCAL_ID,
            title = "Lantern Leap Reminder",
            body = "Rufi's lanterns are glowing! Tap to claim today's rewards.",
            kind = "local_test",
            target = "daily",
            priority = NotificationCompat.PRIORITY_DEFAULT,
        )
    }

    fun showNotification(
        context: Context,
        channelId: String,
        notificationId: Int,
        title: String,
        body: String,
        kind: String,
        target: String = "",
        priority: Int = NotificationCompat.PRIORITY_DEFAULT,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            Log.d(TAG, "Skipping notification ($kind): POST_NOTIFICATIONS not granted")
            return
        }
        createChannels(context)

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_NOTIF_KIND, kind)
            putExtra(EXTRA_NOTIF_TARGET, target)
        }
        val pi = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.icon_mono)
            .setColor(0xFFFFB84A.toInt())
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()

        try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            Analytics.notificationEvent("displayed", kind, target)
        } catch (se: SecurityException) {
            Log.w(TAG, "Notification security exception: ${se.message}")
        }
    }

    fun scheduleReminders(context: Context) {
        val appCtx = context.applicationContext
        if (!Save.notificationsEnabled) {
            cancelReminders(appCtx)
            return
        }
        val am = appCtx.getSystemService(AlarmManager::class.java) ?: return
        createChannels(appCtx)

        val now = System.currentTimeMillis()
        // Daily reward & challenge reminder: next 10:00 AM at least 12 hours from now.
        val cal = Calendar.getInstance().apply {
            timeInMillis = now
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            while (timeInMillis - now < 12L * 60 * 60 * 1000) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        scheduleAlarm(
            context = appCtx,
            am = am,
            requestCode = REMINDER_DAILY_ID,
            triggerAtMs = cal.timeInMillis,
            title = "Daily Lanterns Ready!",
            body = "Claim your daily login reward, spin the wheel, and try today's challenge!",
            target = "daily",
        )

        // Comeback reminder: 48 hours from last backgrounding.
        scheduleAlarm(
            context = appCtx,
            am = am,
            requestCode = REMINDER_COMEBACK_ID,
            triggerAtMs = now + 48L * 60 * 60 * 1000,
            title = "Rufi is waiting by the lantern!",
            body = "Jump back into Lantern Leap to collect Star Gems and unlock new blasters.",
            target = "play",
        )
    }

    fun cancelReminders(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        for (id in intArrayOf(REMINDER_DAILY_ID, REMINDER_COMEBACK_ID)) {
            val pi = reminderPendingIntent(context, id, "", "", "", PendingIntent.FLAG_NO_CREATE)
            if (pi != null) {
                am.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun scheduleAlarm(
        context: Context,
        am: AlarmManager,
        requestCode: Int,
        triggerAtMs: Long,
        title: String,
        body: String,
        target: String,
    ) {
        val pi = reminderPendingIntent(
            context = context,
            requestCode = requestCode,
            title = title,
            body = body,
            target = target,
            extraFlags = PendingIntent.FLAG_UPDATE_CURRENT,
        ) ?: return
        try {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMs, pi)
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to schedule local reminder $requestCode: ${t.message}")
        }
    }

    private fun reminderPendingIntent(
        context: Context,
        requestCode: Int,
        title: String,
        body: String,
        target: String,
        extraFlags: Int,
    ): PendingIntent? {
        val intent = Intent(context, LocalNotificationReceiver::class.java).apply {
            action = LocalNotificationReceiver.ACTION_REMINDER
            putExtra(EXTRA_REMINDER_ID, requestCode)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIF_TARGET, target)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            extraFlags or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun handleLaunchIntent(intent: Intent?) {
        intent ?: return
        val kind = intent.getStringExtra(EXTRA_NOTIF_KIND)
            ?: if (intent.hasExtra("google.message_id")) "push" else return
        val target = intent.getStringExtra(EXTRA_NOTIF_TARGET)
            ?: intent.getStringExtra("target")
            ?: ""
        Analytics.notificationEvent("opened", kind, target)
        when (target.lowercase()) {
            "daily" -> {
                pendingOpenDaily = true
                if (Save.onboardingDone && Nav.current !is Screen.Main) Nav.reset(Screen.Main)
                Nav.tab = 0
            }
            "levels" -> {
                if (Save.onboardingDone && Nav.current !is Screen.Main) Nav.reset(Screen.Main)
                Nav.tab = 1
            }
            "store" -> {
                if (Save.onboardingDone && Nav.current !is Screen.Main) Nav.reset(Screen.Main)
                Nav.tab = 2
            }
            "profile" -> {
                if (Save.onboardingDone && Nav.current !is Screen.Main) Nav.reset(Screen.Main)
                Nav.tab = 3
            }
        }
        intent.removeExtra(EXTRA_NOTIF_KIND)
        intent.removeExtra(EXTRA_NOTIF_TARGET)
    }
}

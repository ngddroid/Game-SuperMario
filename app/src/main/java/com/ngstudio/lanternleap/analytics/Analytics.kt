package com.ngstudio.lanternleap.analytics

import android.content.Context
import android.os.Bundle
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.ngstudio.lanternleap.BuildConfig

/**
 * Centralized wrapper for Firebase Analytics and Firebase Crashlytics.
 * All methods are safe no-ops when Firebase is not initialized (e.g. JVM unit tests).
 */
object Analytics {
    private const val TAG = "LanternAnalytics"

    @Volatile
    private var analytics: FirebaseAnalytics? = null

    @Volatile
    private var crashlytics: FirebaseCrashlytics? = null

    fun init(context: Context) {
        try {
            val appCtx = context.applicationContext
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                FirebaseApp.initializeApp(appCtx)
            }
            if (FirebaseApp.getApps(appCtx).isEmpty()) {
                Log.w(TAG, "FirebaseApp could not be initialized")
                return
            }
            analytics = FirebaseAnalytics.getInstance(appCtx).apply {
                setAnalyticsCollectionEnabled(true)
            }
            crashlytics = FirebaseCrashlytics.getInstance().apply {
                isCrashlyticsCollectionEnabled = true
                setCustomKey("app_version", BuildConfig.VERSION_NAME)
                setCustomKey("version_code", BuildConfig.VERSION_CODE)
                setCustomKey("build_type", BuildConfig.BUILD_TYPE)
            }
            Log.i(TAG, "Firebase Analytics & Crashlytics initialized")
        } catch (t: Throwable) {
            Log.w(TAG, "Failed to initialize Firebase telemetry: ${t.message}")
        }
    }

    fun syncPlayerState(
        clearedCount: Int,
        nextLevel: Int,
        coins: Int,
        gems: Int,
        graphicsMode: Int,
        godotFailed: Boolean,
        skin: String,
        weapon: String,
    ) {
        try {
            crashlytics?.apply {
                setCustomKey("levels_cleared", clearedCount)
                setCustomKey("next_level", nextLevel)
                setCustomKey("coins", coins)
                setCustomKey("gems", gems)
                setCustomKey("graphics_mode", graphicsMode)
                setCustomKey("godot_failed", godotFailed)
            }
            analytics?.apply {
                setUserProperty("graphics_mode", graphicsMode.toString())
                setUserProperty("equipped_skin", skin.take(36))
                setUserProperty("equipped_weapon", weapon.take(36))
            }
        } catch (_: Throwable) {
        }
    }

    fun logEvent(name: String, params: Bundle.() -> Unit = {}) {
        try {
            val fa = analytics ?: return
            val bundle = Bundle().apply(params)
            fa.logEvent(name, bundle)
        } catch (_: Throwable) {
        }
    }

    fun logScreen(screenName: String) {
        logBreadcrumb("screen:$screenName")
        logEvent(FirebaseAnalytics.Event.SCREEN_VIEW) {
            putString(FirebaseAnalytics.Param.SCREEN_NAME, screenName)
            putString(FirebaseAnalytics.Param.SCREEN_CLASS, "ComposeScreen")
        }
    }

    fun logBreadcrumb(message: String) {
        try {
            crashlytics?.log(message)
        } catch (_: Throwable) {
        }
    }

    fun recordNonFatal(tag: String, message: String, error: Throwable? = null) {
        try {
            val cr = crashlytics ?: return
            cr.log("[$tag] $message")
            cr.recordException(error ?: IllegalStateException("$tag: $message"))
        } catch (_: Throwable) {
        }
    }

    fun setCrashKey(key: String, value: String) {
        try {
            crashlytics?.setCustomKey(key, value)
        } catch (_: Throwable) {
        }
    }

    fun levelStart(level: Int, mode: Int, world: Int, graphics: Int) {
        logBreadcrumb("level_start:$level mode=$mode world=${world + 1}")
        logEvent("level_start") {
            putInt("level", level)
            putInt("mode", mode)
            putInt("world", world + 1)
            putInt("graphics_mode", graphics)
        }
    }

    fun levelEnd(
        level: Int,
        mode: Int,
        completed: Boolean,
        stars: Int,
        coins: Int,
        timeSec: Float,
        deaths: Int,
        zaps: Int,
        firstClear: Boolean,
    ) {
        logBreadcrumb("level_end:$level mode=$mode completed=$completed stars=$stars")
        logEvent("level_end") {
            putInt("level", level)
            putInt("mode", mode)
            putInt("completed", if (completed) 1 else 0)
            putInt("stars", stars)
            putInt("coins_earned", coins)
            putInt("time_sec", timeSec.toInt())
            putInt("deaths", deaths)
            putInt("zaps", zaps)
            putInt("first_clear", if (firstClear) 1 else 0)
        }
    }

    fun bossEvent(level: Int, bossName: String, defeated: Boolean) {
        logBreadcrumb("boss:${if (defeated) "defeated" else "start"} $bossName lvl=$level")
        logEvent(if (defeated) "boss_defeated" else "boss_start") {
            putInt("level", level)
            putString("boss_name", bossName)
        }
    }

    fun purchase(category: String, itemId: String, currency: String, price: Int) {
        logBreadcrumb("purchase:$category:$itemId price=$price $currency")
        logEvent("purchase_item") {
            putString("category", category)
            putString(FirebaseAnalytics.Param.ITEM_ID, itemId)
            putString(FirebaseAnalytics.Param.CURRENCY, currency)
            putInt(FirebaseAnalytics.Param.PRICE, price)
        }
    }

    fun weaponAction(action: String, weaponId: String, level: Int) {
        logEvent("weapon_$action") {
            putString("weapon_id", weaponId)
            putInt("weapon_level", level)
        }
    }

    fun dailyClaimed(streak: Int, rewardType: Int, amount: Int) {
        logEvent("daily_reward_claimed") {
            putInt("streak", streak)
            putInt("reward_type", rewardType)
            putInt("amount", amount)
        }
    }

    fun luckySpin(prizeType: Int, amount: Int) {
        logEvent("lucky_spin") {
            putInt("prize_type", prizeType)
            putInt("amount", amount)
        }
    }

    fun missionClaimed(missionId: String, reward: Int) {
        logEvent("mission_claimed") {
            putString("mission_id", missionId)
            putInt("reward", reward)
        }
    }

    fun achievementClaimed(achievementId: String, gems: Int) {
        logEvent("achievement_claimed") {
            putString("achievement_id", achievementId)
            putInt("gems", gems)
        }
    }

    fun onboardingCompleted() {
        logEvent("onboarding_complete")
    }

    fun updateEvent(status: String, detail: String = "") {
        logBreadcrumb("in_app_update:$status $detail".trim())
        logEvent("in_app_update") {
            putString("status", status)
            if (detail.isNotEmpty()) putString("detail", detail.take(96))
        }
    }

    fun notificationEvent(action: String, kind: String, target: String = "") {
        logEvent("notification_$action") {
            putString("kind", kind)
            if (target.isNotEmpty()) putString("target", target.take(64))
        }
    }

    /** Debug-only helper to verify Crashlytics crash reporting on a test device. */
    fun triggerTestCrash() {
        if (!BuildConfig.DEBUG_TOOLS) return
        logBreadcrumb("Manual Crashlytics test crash triggered")
        throw RuntimeException("Lantern Leap Crashlytics test crash")
    }
}

package com.ngstudio.lanternleap.ads

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.ngstudio.lanternleap.BuildConfig

/**
 * Rewarded ads abstraction. Debug builds use a simulated 5-second sponsor screen; release builds
 * report "not available" until a real provider (e.g. AdMob, Families-certified, child-directed settings)
 * is plugged in and BuildConfig.ADS_UNLOCK_ENABLED is set to true for release.
 */
interface RewardedAds {
    val available: Boolean
    /** Show an ad; [onReward] only fires if the user watched to the end. */
    fun show(placement: String, onReward: () -> Unit, onClosed: () -> Unit = {})
}

object Ads {
    val rewarded: RewardedAds = if (BuildConfig.ADS_UNLOCK_ENABLED) DebugRewardedAds else NoAds
}

object NoAds : RewardedAds {
    override val available = false
    override fun show(placement: String, onReward: () -> Unit, onClosed: () -> Unit) = onClosed()
}

/** Debug-only fake ad: the UI renders [request] as a full-screen sponsor card with a countdown. */
object DebugRewardedAds : RewardedAds {
    class Request(val placement: String, val onReward: () -> Unit, val onClosed: () -> Unit)
    var request by mutableStateOf<Request?>(null)
    override val available = true
    override fun show(placement: String, onReward: () -> Unit, onClosed: () -> Unit) { request = Request(placement, onReward, onClosed) }
}

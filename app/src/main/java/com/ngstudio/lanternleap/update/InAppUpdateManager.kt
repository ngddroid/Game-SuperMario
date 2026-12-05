package com.ngstudio.lanternleap.update

import android.app.Activity
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.play.core.appupdate.AppUpdateInfo
import com.google.android.play.core.appupdate.AppUpdateManager
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import com.ngstudio.lanternleap.analytics.Analytics

/**
 * Coordinates Google Play In-App Updates (both Immediate for high-priority/stale updates
 * and Flexible with an in-app restart prompt once downloaded).
 */
class InAppUpdateManager(private val activity: ComponentActivity) {
    companion object {
        private const val TAG = "LanternUpdate"
        private const val HIGH_PRIORITY_THRESHOLD = 4
        private const val IMMEDIATE_STALENESS_DAYS = 7

        /** Observable Compose state used by AppRoot to surface a Flexible-update restart prompt. */
        var updateDownloaded by mutableStateOf(false)
            private set

        @Volatile
        private var activeInstance: InAppUpdateManager? = null

        fun completeUpdate() {
            activeInstance?.triggerCompleteUpdate()
        }

        fun dismissDownloadedPrompt() {
            updateDownloaded = false
        }
    }

    private val appUpdateManager: AppUpdateManager by lazy {
        AppUpdateManagerFactory.create(activity)
    }
    private var updatePromptAttempted = false
    private var activeUpdateType: Int? = null

    private val updateLauncher: ActivityResultLauncher<IntentSenderRequest> =
        activity.registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
            when (result.resultCode) {
                Activity.RESULT_OK -> {
                    Log.i(TAG, "In-app update flow accepted (type=$activeUpdateType)")
                    Analytics.updateEvent("accepted", "type=$activeUpdateType")
                }
                Activity.RESULT_CANCELED -> {
                    Log.i(TAG, "In-app update flow cancelled by user")
                    Analytics.updateEvent("cancelled", "type=$activeUpdateType")
                }
                else -> {
                    Log.w(TAG, "In-app update flow failed with resultCode=${result.resultCode}")
                    Analytics.updateEvent("flow_failed", "code=${result.resultCode}")
                }
            }
        }

    private val installStateListener = InstallStateUpdatedListener { state ->
        when (state.installStatus()) {
            InstallStatus.DOWNLOADING -> {
                val total = state.totalBytesToDownload()
                if (total > 0) {
                    val pct = (state.bytesDownloaded() * 100L / total).toInt()
                    Log.d(TAG, "Update downloading: $pct%")
                }
            }
            InstallStatus.DOWNLOADED -> {
                Log.i(TAG, "Flexible update downloaded; ready to install")
                updateDownloaded = true
                Analytics.updateEvent("downloaded")
            }
            InstallStatus.INSTALLED -> {
                Log.i(TAG, "Update installed")
                updateDownloaded = false
                Analytics.updateEvent("installed")
            }
            InstallStatus.FAILED -> {
                Log.w(TAG, "Update install failed: errorCode=${state.installErrorCode()}")
                Analytics.updateEvent("install_failed", "code=${state.installErrorCode()}")
            }
            InstallStatus.CANCELED -> {
                Log.i(TAG, "Update install cancelled")
                Analytics.updateEvent("install_cancelled")
            }
            else -> Unit
        }
    }

    fun onCreate() {
        activeInstance = this
        appUpdateManager.registerListener(installStateListener)
        checkForUpdate()
    }

    fun onResume() {
        activeInstance = this
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    updateDownloaded = true
                } else if (
                    info.updateAvailability() == UpdateAvailability.DEVELOPER_TRIGGERED_UPDATE_IN_PROGRESS &&
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE)
                ) {
                    startUpdateFlow(info, AppUpdateType.IMMEDIATE)
                }
            }
            .addOnFailureListener { e ->
                Log.d(TAG, "onResume update check skipped: ${e.message}")
            }
    }

    fun onDestroy() {
        appUpdateManager.unregisterListener(installStateListener)
        if (activeInstance === this) activeInstance = null
    }

    fun checkForUpdate(forcePrompt: Boolean = false) {
        if (updatePromptAttempted && !forcePrompt) return
        appUpdateManager.appUpdateInfo
            .addOnSuccessListener { info ->
                if (info.installStatus() == InstallStatus.DOWNLOADED) {
                    updateDownloaded = true
                    return@addOnSuccessListener
                }
                if (info.updateAvailability() != UpdateAvailability.UPDATE_AVAILABLE) {
                    Log.d(TAG, "No Play Store update available (availability=${info.updateAvailability()})")
                    return@addOnSuccessListener
                }
                val staleness = info.clientVersionStalenessDays() ?: 0
                val priority = info.updatePriority()
                val updateType = when {
                    (priority >= HIGH_PRIORITY_THRESHOLD || staleness >= IMMEDIATE_STALENESS_DAYS) &&
                        info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                    info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE) -> AppUpdateType.FLEXIBLE
                    info.isUpdateTypeAllowed(AppUpdateType.IMMEDIATE) -> AppUpdateType.IMMEDIATE
                    else -> null
                } ?: return@addOnSuccessListener

                updatePromptAttempted = true
                Analytics.updateEvent("available", "type=$updateType priority=$priority staleness=$staleness")
                startUpdateFlow(info, updateType)
            }
            .addOnFailureListener { e ->
                // Expected on sideloaded/debug builds not installed from Google Play.
                Log.d(TAG, "In-app update check unavailable: ${e.message}")
            }
    }

    private fun startUpdateFlow(info: AppUpdateInfo, updateType: Int) {
        try {
            activeUpdateType = updateType
            val options = AppUpdateOptions.defaultOptions(updateType)
            val started = appUpdateManager.startUpdateFlowForResult(info, updateLauncher, options)
            if (started) {
                Analytics.updateEvent("prompted", "type=$updateType")
            }
        } catch (t: Throwable) {
            Log.w(TAG, "Unable to launch in-app update flow: ${t.message}")
            Analytics.recordNonFatal(TAG, "Failed to launch update flow", t)
        }
    }

    private fun triggerCompleteUpdate() {
        appUpdateManager.completeUpdate()
            .addOnSuccessListener {
                updateDownloaded = false
                Analytics.updateEvent("complete_requested")
            }
            .addOnFailureListener { e ->
                Log.w(TAG, "completeUpdate failed: ${e.message}")
                Analytics.updateEvent("complete_failed", e.message.orEmpty())
            }
    }
}

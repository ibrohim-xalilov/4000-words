package uz.alien.dictup.feature.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.appupdate.AppUpdateOptions
import com.google.android.play.core.install.model.AppUpdateType
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.install.model.UpdateAvailability
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import uz.alien.dictup.core.common.AppLog

/**
 * Play Market orqali yangilash (fonda yuklanadigan, FLEXIBLE). Ekran ochilganda yangi versiya bo'lsa
 * taklif qilinadi; yuklab bo'lingan yangilanish ekranga qaytilganda o'rnatiladi.
 * (Eskisida IMMEDIATE tekshirilib, FLEXIBLE boshlanardi; endi bitta izchil turi.)
 */
@Composable
fun InAppUpdateEffect() {
    val context = LocalContext.current
    val manager = remember { AppUpdateManagerFactory.create(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { }

    LaunchedEffect(manager) {
        try {
            val info = manager.appUpdateInfo.await()
            if (info.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE &&
                info.isUpdateTypeAllowed(AppUpdateType.FLEXIBLE)
            ) {
                manager.startUpdateFlowForResult(info, launcher, AppUpdateOptions.defaultOptions(AppUpdateType.FLEXIBLE))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Play Market yo'q yoki ilova Play'dan o'rnatilmagan (masalan, debug)
            AppLog.w(TAG, e) { "Update check failed" }
        }
    }

    LifecycleResumeEffect(manager) {
        manager.appUpdateInfo.addOnSuccessListener { info ->
            if (info.installStatus() == InstallStatus.DOWNLOADED) manager.completeUpdate()
        }
        onPauseOrDispose { }
    }
}

private const val TAG = "InAppUpdate"

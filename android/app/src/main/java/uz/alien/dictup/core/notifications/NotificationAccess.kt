package uz.alien.dictup.core.notifications

import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat

/**
 * Bildirishnomaga ruxsat so'rash. Android 13+ da tizim oynasi; ruxsat butunlay rad etilgan yoki
 * sozlamalardan o'chirilgan bo'lsa ([openSettings]) ilovaning bildirishnoma sozlamalari ochiladi.
 */
@Composable
fun rememberNotificationRequest(openSettings: Boolean, onResult: () -> Unit): () -> Unit {
    val activity = LocalActivity.current
    var couldExplain by rememberSaveable { mutableStateOf(false) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        // Oldin ham, keyin ham tushuntirib bo'lmasa: tizim oynani umuman ko'rsatmagan
        val blocked = !granted && !couldExplain && activity?.canExplain() == false
        if (blocked && openSettings) activity.openNotificationSettings()
        onResult()
    }
    return {
        if (activity != null) {
            val needsPermission = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !NotificationManagerCompat.from(activity).areNotificationsEnabled()
            if (needsPermission) {
                couldExplain = activity.canExplain()
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else if (openSettings) {
                activity.openNotificationSettings()
            }
        }
    }
}

private fun Activity.canExplain(): Boolean = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
    ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)

private fun Context.openNotificationSettings() {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
    }
    try {
        startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // Sozlamalar ekrani yo'q qurilma: hech narsa qilinmaydi
    }
}

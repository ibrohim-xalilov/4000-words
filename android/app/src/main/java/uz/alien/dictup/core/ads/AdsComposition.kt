package uz.alien.dictup.core.ads

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface AdsEntryPoint {
    fun adsManager(): AdsManager
}

/**
 * Reklama Activity bilan ko'rsatiladi, shuning uchun ekran (ViewModel emas) boshqaradi.
 * ViewModel'ga Activity berilmaydi.
 */
@Composable
fun rememberAdsManager(): AdsManager {
    val context = LocalContext.current.applicationContext
    return remember(context) { EntryPointAccessors.fromApplication(context, AdsEntryPoint::class.java).adsManager() }
}

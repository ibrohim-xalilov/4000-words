package uz.alien.dictup

import android.content.Intent
import androidx.lifecycle.ViewModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import uz.alien.dictup.core.data.sync.ContentSyncManager
import uz.alien.dictup.navigation.DeepLink
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    contentSyncManager: ContentSyncManager,
) : ViewModel() {

    /** Splash shu true bo'lguncha turadi (birinchi ochilishda ma'lumot bazaga yozilguncha). */
    val isContentReady: StateFlow<Boolean> = contentSyncManager.isLocalContentReady

    private val _deepLinks = Channel<DeepLink>(Channel.BUFFERED)

    /** Har bir havola bir marta, navigatsiya tayyor bo'lgach bajariladi. */
    val deepLinks: Flow<DeepLink> = _deepLinks.receiveAsFlow()

    fun onIntent(intent: Intent?) {
        if (intent?.action != Intent.ACTION_VIEW) return
        val uri = intent.data ?: return
        val link = DeepLink.parse(uri.scheme, uri.host, uri.path, uri.toString(), uri::getQueryParameter)
        if (link != null) _deepLinks.trySend(link)
    }
}

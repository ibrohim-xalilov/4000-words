package uz.alien.dictup.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.theme.AppTheme

/**
 * Hali ko'chirilmagan ekran o'rni (navigatsiya va deep linklarni tekshirish uchun).
 * Har bir ekran o'z bosqichida haqiqiysi bilan almashtiriladi; oxirida bu fayl o'chiriladi.
 */
@Composable
internal fun PendingScreen(title: String, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(AppTheme.colors.mainBackground)) {
        AppBar(title = title, navigation = AppBarNavigation.Back, onNavigationClick = onBack)
    }
}

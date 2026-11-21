package uz.alien.dictup.debug

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import uz.alien.dictup.core.designsystem.DesignSystemCatalog
import uz.alien.dictup.core.designsystem.theme.AppTheme

class DesignSystemCatalogActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { AppTheme { DesignSystemCatalog() } }
    }
}

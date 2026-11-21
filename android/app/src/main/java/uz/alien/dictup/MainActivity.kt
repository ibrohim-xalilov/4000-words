package uz.alien.dictup

import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.navigation.AppNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { viewModel.launchState.value is LaunchState.Loading }
        super.onCreate(savedInstanceState)
        useFadeTransitions()
        enableEdgeToEdge()
        // Qayta yaratilganda (burilish) havola qayta ochilmasin
        if (savedInstanceState == null) viewModel.onIntent(intent)

        setContent {
            AppTheme {
                val launch by viewModel.launchState.collectAsStateWithLifecycle()
                val ready = launch as? LaunchState.Ready ?: return@AppTheme
                AppNavHost(
                    navController = rememberNavController(),
                    deepLinks = viewModel.deepLinks,
                    showWelcome = ready.showWelcome,
                    resolveNextLesson = viewModel::resolveNextLesson,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.onIntent(intent)
    }

    /**
     * Ilovaga kirish va chiqish hamma qurilmada bir xil fade bo'lsin (eskisidagidek). Aks holda ba'zi
     * qurilmalar (masalan, Pixel) o'zining zoom animatsiyasini ko'rsatadi. Tizimning "orqaga" oldindan
     * ko'rish animatsiyasi esa manifestda o'chirilgan (`enableOnBackInvokedCallback`).
     */
    private fun useFadeTransitions() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, R.anim.fade_in, R.anim.fade_out)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, R.anim.fade_in, R.anim.fade_out)
        }
    }
}

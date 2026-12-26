package uz.alien.dictup

import android.content.Intent
import android.graphics.Color
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.splashscreen.SplashScreenViewProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.rememberNavController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.navigation.AppNavHost

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { viewModel.launchState.value is LaunchState.Loading }
        super.onCreate(savedInstanceState)
        useFadeTransitions()
        useTransparentSystemBars()
        // Welcome animatsiyasi splash ekrandan to'liq ketgach boshlanadi, uning ostida emas
        var splashGone by mutableStateOf(savedInstanceState != null)
        splash.setOnExitAnimationListener { provider -> fadeOutSplash(provider) { splashGone = true } }
        // Qayta yaratilganda (burilish) havola qayta ochilmasin
        if (savedInstanceState == null) viewModel.onIntent(intent)

        setContent {
            AppTheme {
                val launch by viewModel.launchState.collectAsStateWithLifecycle()
                val ready = launch as? LaunchState.Ready ?: return@AppTheme
                // Tizim splash ko'rsatmagan bo'lsa, yuqoridagi tinglovchi chaqirilmaydi
                LaunchedEffect(Unit) {
                    delay(SPLASH_FALLBACK_MS)
                    splashGone = true
                }
                AppNavHost(
                    navController = rememberNavController(),
                    deepLinks = viewModel.deepLinks,
                    showWelcome = ready.showWelcome,
                    playWelcome = splashGone,
                    resolveNextLesson = viewModel::resolveNextLesson,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        viewModel.onIntent(intent)
    }

    /** Welcome oldidan logo animatsiyasi oxirigacha kutiladi; oddiy ochilishda splash darhol yopiladi. */
    private fun fadeOutSplash(provider: SplashScreenViewProvider, onGone: () -> Unit) {
        // Kutubxona bu yerda panellarga tema ranglarini qaytaradi
        useTransparentSystemBars()
        val beforeWelcome = (viewModel.launchState.value as? LaunchState.Ready)?.showWelcome == true
        val animationMs = resources.getInteger(R.integer.splash_animation_ms).toLong()
        // Boshlanish vaqti Android 12+ da devor soati bo'yicha, eskilarida 0 (animatsiya yo'q)
        val animationEnd = provider.iconAnimationStartMillis + animationMs
        val hold = if (beforeWelcome) (animationEnd - System.currentTimeMillis()).coerceIn(0L, animationMs) else 0L
        provider.view.postDelayed({
            provider.view.animate().alpha(0f).setDuration(SPLASH_FADE_MS).withEndAction {
                provider.remove()
                onGone()
            }.start()
        }, hold)
    }

    /**
     * Kontent panellar ostidan o'tadi, panellarning o'z foni yo'q. Standart `enableEdgeToEdge()` navigatsiya
     * paneliga yarim shaffof kontrast qatlami qo'shadi. Android 8 dan oldin panel tugmalarini qoraytirib
     * bo'lmaydi, shuning uchun u yerda qoramtir fon qoladi.
     */
    private fun useTransparentSystemBars() {
        val darkScrim = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) Color.TRANSPARENT else LEGACY_NAV_SCRIM
        enableEdgeToEdge(navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, darkScrim))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) window.isNavigationBarContrastEnforced = false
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

    private companion object {
        const val LEGACY_NAV_SCRIM = 0x801B1B1B.toInt()
        const val SPLASH_FADE_MS = 250L
        const val SPLASH_FALLBACK_MS = 4000L
    }
}

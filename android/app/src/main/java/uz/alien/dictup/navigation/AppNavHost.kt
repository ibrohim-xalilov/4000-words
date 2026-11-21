package uz.alien.dictup.navigation

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.coroutines.flow.Flow
import uz.alien.dictup.core.common.ExternalActions
import uz.alien.dictup.feature.home.HomeScreen
import kotlin.math.PI
import kotlin.math.cos

/** Eski `fade_in`/`fade_out`: 274 ms, `accelerate_decelerate`. */
const val SCREEN_TRANSITION_MS = 274

/** Android `AccelerateDecelerateInterpolator`: `cos((t + 1)π) / 2 + 0.5`. */
private val AccelerateDecelerate = Easing { t -> (cos((t + 1) * PI) / 2.0 + 0.5).toFloat() }

@Composable
fun AppNavHost(
    navController: NavHostController,
    deepLinks: Flow<DeepLink>,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    LaunchedEffect(navController, deepLinks) {
        deepLinks.collect { link ->
            when (link) {
                is DeepLink.Lesson -> navController.navigate(
                    PickRoute(link.collection, link.part, unit = link.unit, storyNumber = link.storyNumber),
                )
                DeepLink.NextLesson -> Unit // 5-bosqich: "keyingi dars" mantiqi Home bilan birga
                DeepLink.Test -> navController.navigate(SelectRoute)
                DeepLink.Settings -> navController.navigate(SettingsRoute)
                DeepLink.About -> navController.navigate(AboutRoute)
                DeepLink.Share -> ExternalActions.shareApp(context)
                DeepLink.Rate -> ExternalActions.openPlayStore(context)
                is DeepLink.Donate -> ExternalActions.openInBrowser(context, link.url.toUri())
            }
        }
    }

    val fade = tween<Float>(SCREEN_TRANSITION_MS, easing = AccelerateDecelerate)
    NavHost(
        navController = navController,
        startDestination = HomeRoute,
        modifier = modifier,
        enterTransition = { fadeIn(fade) },
        exitTransition = { fadeOut(fade) },
        popEnterTransition = { fadeIn(fade) },
        popExitTransition = { fadeOut(fade) },
    ) {
        composable<HomeRoute> {
            HomeScreen(
                onOpenNews = { navController.navigate(NewsRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenAbout = { navController.navigate(AboutRoute) },
            )
        }
        composable<PickRoute> { entry ->
            val route = entry.toRoute<PickRoute>()
            PendingScreen("Pick ${route.collection}/${route.part}", onBack = navController::popBackStack)
        }
        composable<SelectRoute> { PendingScreen("Select", onBack = navController::popBackStack) }
        composable<SettingsRoute> { PendingScreen("Sozlamalar", onBack = navController::popBackStack) }
        composable<AboutRoute> { PendingScreen("Biz haqimizda", onBack = navController::popBackStack) }
        composable<NewsRoute> { PendingScreen("Yangiliklar", onBack = navController::popBackStack) }
    }
}

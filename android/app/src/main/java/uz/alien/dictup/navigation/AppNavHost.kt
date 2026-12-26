package uz.alien.dictup.navigation

import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.tween
import android.widget.Toast
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.common.ExternalActions
import uz.alien.dictup.core.domain.NextLessonTarget
import uz.alien.dictup.feature.about.AboutScreen
import uz.alien.dictup.feature.home.HomeScreen
import uz.alien.dictup.feature.lesson.LessonScreen
import uz.alien.dictup.feature.news.NewsScreen
import uz.alien.dictup.feature.pick.PickScreen
import uz.alien.dictup.feature.quiz.QuizScreen
import uz.alien.dictup.feature.select.SelectScreen
import uz.alien.dictup.feature.settings.SettingsScreen
import uz.alien.dictup.feature.story.StoryScreen
import uz.alien.dictup.feature.welcome.WelcomeScreen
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
    showWelcome: Boolean,
    playWelcome: Boolean,
    resolveNextLesson: suspend () -> NextLessonTarget,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val notificationPermission = rememberNotificationPermissionRequest()

    // Welcome bir marta ochiladi: burilish yoki jarayon tiklanganda qayta emas
    var welcomeLaunched by rememberSaveable { mutableStateOf(false) }
    if (showWelcome && !welcomeLaunched) {
        // Splash ostidan to'g'ridan-to'g'ri (fon bir xil): ochilish animatsiyasisiz
        LaunchedEffect(Unit) {
            welcomeLaunched = true
            navController.navigate(WelcomeRoute)
        }
    }

    LaunchedEffect(navController, deepLinks) {
        deepLinks.collect { link ->
            // Welcome ochiq bo'lsa, havola u yopilgandan keyin bajariladi
            navController.currentBackStackEntryFlow.first { !it.destination.hasRoute<WelcomeRoute>() }
            when (link) {
                is DeepLink.Lesson -> navController.navigate(
                    PickRoute(link.collection, link.part, unit = link.unit, storyNumber = link.storyNumber),
                )
                DeepLink.NextLesson -> when (val target = resolveNextLesson()) {
                    is NextLessonTarget.Part -> navController.navigate(
                        PickRoute(target.course.id, target.part, autoOpen = true),
                    )
                    NextLessonTarget.AllCompleted -> {
                        Toast.makeText(context, R.string.all_lessons_completed, Toast.LENGTH_LONG).show()
                        navController.navigate(SelectRoute)
                    }
                }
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
        composable<WelcomeRoute>(
            enterTransition = { EnterTransition.None },
        ) {
            WelcomeScreen(
                play = playWelcome,
                onFinished = {
                    if (navController.currentDestination?.hasRoute<WelcomeRoute>() == true) {
                        navController.popBackStack()
                        // Eskisidagidek: Welcome yopilgach, o'tish tugagach ruxsat so'raladi
                        scope.launch {
                            delay(SCREEN_TRANSITION_MS.toLong())
                            notificationPermission()
                        }
                    }
                },
            )
        }
        composable<HomeRoute> {
            HomeScreen(
                onOpenBook = { course, part -> navController.navigate(PickRoute(course.id, part)) },
                onOpenTest = { navController.navigate(SelectRoute) },
                onOpenNews = { navController.navigate(NewsRoute) },
                onOpenSettings = { navController.navigate(SettingsRoute) },
                onOpenAbout = { navController.navigate(AboutRoute) },
            )
        }
        composable<PickRoute> {
            PickScreen(
                onBack = navController::popBackStack,
                onOpenLesson = { course, part, unit, story ->
                    navController.navigate(LessonRoute(course.id, part, unit, story))
                },
                onAllCompleted = { navController.navigate(SelectRoute) },
            )
        }
        composable<SelectRoute> {
            SelectScreen(onStartQuiz = { navController.navigate(it) })
        }
        composable<LessonRoute> {
            LessonScreen(
                onBack = navController::popBackStack,
                // Joriy unit stack'da qolmaydi: "orqaga" unitlar ro'yxatiga qaytaradi (eskisidagidek)
                onOpenUnit = { next ->
                    navController.navigate(LessonRoute(next.course.id, next.part, next.unit)) {
                        popUpTo<LessonRoute> { inclusive = true }
                    }
                },
                onOpenStory = { unit, story ->
                    navController.navigate(StoryRoute(unit.course.id, unit.part, unit.unit, story.id))
                },
                onOpenQuiz = { unit ->
                    navController.navigate(QuizRoute(unit.course.id, listOf(unit.part), listOf(unit.unit), questionCount = 20))
                },
            )
        }
        composable<StoryRoute> {
            StoryScreen(onBack = navController::popBackStack)
        }
        composable<QuizRoute> {
            QuizScreen(onExit = navController::popBackStack)
        }
        composable<SettingsRoute> { SettingsScreen(onBack = navController::popBackStack) }
        composable<AboutRoute> { AboutScreen(onBack = navController::popBackStack) }
        composable<NewsRoute> { NewsScreen(onBack = navController::popBackStack) }
    }
}

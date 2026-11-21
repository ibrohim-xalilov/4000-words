package uz.alien.dictup.feature.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.background
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import uz.alien.dictup.R
import uz.alien.dictup.core.common.ExternalActions
import uz.alien.dictup.core.designsystem.component.AppBar
import uz.alien.dictup.core.designsystem.component.AppBarNavigation
import uz.alien.dictup.core.designsystem.theme.AppTheme
import uz.alien.dictup.core.model.Course

@Composable
fun HomeScreen(
    onOpenBook: (Course, Int) -> Unit,
    onOpenTest: () -> Unit,
    onOpenNews: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenAbout: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // Eskisidagidek: bosh ekran har ochilganda yangi postlar so'raladi (10 daqiqada bir martadan ko'p emas)
    LifecycleStartEffect(viewModel) {
        viewModel.refreshNews()
        onStopOrDispose { }
    }
    val context = LocalContext.current
    InAppUpdateEffect()
    HomeScreen(
        state = state,
        onBookClick = { course, part ->
            viewModel.onBookOpened(course)
            onOpenBook(course, part)
        },
        onTestClick = onOpenTest,
        drawerActions = DrawerActions(
            onSubscribe = { ExternalActions.openTelegram(context, TELEGRAM_CHANNEL) },
            onNews = onOpenNews,
            onSettings = onOpenSettings,
            onAbout = onOpenAbout,
            onVersion = { ExternalActions.openTelegram(context, TELEGRAM_DEVELOPER) },
        ),
    )
}

@Composable
private fun HomeScreen(
    state: HomeUiState,
    onBookClick: (Course, Int) -> Unit,
    onTestClick: () -> Unit,
    drawerActions: DrawerActions,
) {
    val colors = AppTheme.colors
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BackHandler(enabled = drawerState.isOpen) { scope.launch { drawerState.close() } }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        // DrawerLayout qoidasi: chetdan kamida 64dp bo'sh joy, ko'pi bilan 360dp
        val drawerWidth = min(maxWidth - 64.dp, 360.dp)
        val drawerWidthPx = with(density) { drawerWidth.toPx() }

        // Chiziqlar drawer ko'rina boshlagan zahoti to'la boshlaydi, yopilganda 0 ga qaytadi
        val progressVisible by remember(drawerWidthPx) {
            derivedStateOf {
                val offset = drawerState.currentOffset
                !offset.isNaN() && offset > -drawerWidthPx + 0.5f
            }
        }

        // Yopiq drawer faqat chap chetdan (20dp) tortib ochiladi, eskisidagi DrawerLayout kabi
        var edgeTouch by remember { mutableStateOf(false) }
        val edgePx = with(density) { DRAWER_EDGE.toPx() }

        ModalNavigationDrawer(
            drawerState = drawerState,
            gesturesEnabled = drawerState.isOpen || edgeTouch,
            scrimColor = DRAWER_SCRIM,
            modifier = Modifier.pointerInput(edgePx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    edgeTouch = down.position.x <= edgePx
                    waitForUpOrCancellation(PointerEventPass.Initial)
                    edgeTouch = false
                }
            },
            drawerContent = {
                ModalDrawerSheet(
                    modifier = Modifier.width(drawerWidth),
                    // Eskisida NavigationView fon rangiga yengil tonal qatlam qo'shardi
                    drawerContainerColor = colors.primary.copy(alpha = DRAWER_TONAL_ALPHA).compositeOver(colors.background),
                    drawerTonalElevation = 0.dp,
                    windowInsets = WindowInsets(0),
                ) {
                    AppDrawerContent(
                        progress = state.drawerProgress,
                        progressVisible = progressVisible,
                        unreadNews = state.unreadNews,
                        actions = drawerActions,
                    )
                }
            },
        ) {
            Column(
                Modifier
                    .fillMaxSize()
                    .background(colors.mainBackground)
                    .windowInsetsPadding(CONTENT_INSETS)
                    // Chap chetdagi tortish tizimning "orqaga" ishorasi bilan to'qnashmasin
                    .systemGestureExclusion { Rect(0f, 0f, GESTURE_EXCLUSION_PX, it.size.height.toFloat()) },
            ) {
                AppBar(
                    title = stringResource(R.string.home_title),
                    navigation = AppBarNavigation.Menu,
                    onNavigationClick = { scope.launch { drawerState.open() } },
                    showNavigationBadge = state.unreadNews > 0,
                )
                HomeContent(
                    beginnerBooks = state.beginnerBooks,
                    essentialBooks = state.essentialBooks,
                    onBookClick = onBookClick,
                    onTestClick = onTestClick,
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

private const val TELEGRAM_CHANNEL = "dictup"
private const val TELEGRAM_DEVELOPER = "ibrohim_xalilov"
private val DRAWER_EDGE = 20.dp
private const val GESTURE_EXCLUSION_PX = 100f
/** App bar o'zi tepani oladi; kontent esa pastdagi panel va yonlardan chekinadi. */
private val CONTENT_INSETS: WindowInsets
    @Composable get() = WindowInsets.systemBars.union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)

private val DRAWER_SCRIM = Color(0x99000000)

/** Eski skrinshotdan o'lchangan: `#FBF6EC` ustida `primary` ning ~5.5% i (`#EFF1E3`). */
private const val DRAWER_TONAL_ALPHA = 0.055f

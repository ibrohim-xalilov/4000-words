package uz.alien.dictup.feature.welcome

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uz.alien.dictup.core.designsystem.theme.AppTextStyle
import uz.alien.dictup.R
import uz.alien.dictup.core.common.ExternalActions
import kotlin.random.Random

/**
 * Xush kelibsiz ekrani (har versiyada bir marta). Jami ~5 soniya, ekranga bosilsa darhol yopiladi:
 *  - kubning uch qirrasi navbat bilan aylanib, 0.5 dan kattalashib "moddiylashadi", so'ng ko'tariladi;
 *  - "4000 Words" va tagline harfma-harf pastdan chiqadi;
 *  - pastdagi muallif nomi "matrix decode" bilan ochiladi (bosilsa Telegram).
 * [play]: animatsiya splash ekrandan ketgach boshlanadi.
 */
@Composable
fun WelcomeScreen(play: Boolean, onFinished: () -> Unit) {
    val context = LocalContext.current
    val brand = stringResource(R.string.welcome_brand)
    val tagline = stringResource(R.string.welcome_tagline)
    val footer = stringResource(R.string.welcome_footer)
    val state = remember(footer) { WelcomeAnimationState(footer) }

    val density = LocalDensity.current.density
    // Eskisidagidek: ekran balandligining 1/6 qismi (displayMetrics)
    val riseDistancePx = context.resources.displayMetrics.heightPixels / 6f

    BackHandler(onBack = onFinished)
    LaunchedEffect(state, play) {
        if (!play) return@LaunchedEffect
        state.play(riseDistancePx = riseDistancePx, textBasePx = TEXT_BASE_OFFSET_DP * density)
        onFinished()
    }

    // Splash bilan bitta resurs: splash -> welcome o'tishi sezilmaydi
    val splashBackground = colorResource(R.color.ic_words_splashscreen_background)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashBackground)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onFinished,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(256.dp)
                .graphicsLayer { translationY = state.cubeY },
        ) {
            // Chizish tartibi eskisidagidek: tepa, chap, o'ng
            CubeFace(R.drawable.v_ilova_2, state.top)
            CubeFace(R.drawable.v_ilova_1, state.left)
            CubeFace(R.drawable.v_ilova_3, state.right)
        }

        Column(
            modifier = Modifier.graphicsLayer { translationY = state.textsY },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CascadeRow(brand, state.brandProgress, fontSize = 28.sp, bold = true, slidePx = 24f, alpha = 1f)
            CascadeRow(
                tagline, state.taglineProgress, fontSize = 14.sp, bold = false, slidePx = 14f, alpha = 0.8f,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        Text(
            text = state.footerText,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 64.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { ExternalActions.openTelegram(context, TELEGRAM_AUTHOR) }
                .padding(8.dp)
                .graphicsLayer { alpha = 0.75f },
            style = AppTextStyle(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = colorResource(R.color.welcome_foreground),
            ),
        )
    }
}

@Composable
private fun CubeFace(@DrawableRes icon: Int, face: FaceState) {
    Image(
        painter = painterResource(icon),
        contentDescription = null,
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = face.progress
                val scale = 0.5f + 0.5f * face.progress
                scaleX = scale
                scaleY = scale
                rotationZ = face.startRotation * (1f - face.progress)
            },
        contentScale = ContentScale.Fit,
        colorFilter = ColorFilter.tint(colorResource(R.color.welcome_foreground)),
    )
}

/** Har bir harf alohida (eskisida alohida TextView'lar): navbat bilan 0 -> 1. */
@Composable
private fun CascadeRow(
    text: String,
    progress: () -> Float,
    fontSize: TextUnit,
    bold: Boolean,
    slidePx: Float,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    val style = AppTextStyle(
        fontSize = fontSize,
        fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal,
        color = colorResource(R.color.welcome_foreground),
    )
    Row(modifier.graphicsLayer { this.alpha = alpha }) {
        text.forEachIndexed { index, char ->
            Text(
                text = char.toString(),
                style = style,
                modifier = Modifier.graphicsLayer {
                    val local = (progress() * text.length - index).coerceIn(0f, 1f)
                    this.alpha = local
                    translationY = (1f - local) * slidePx
                },
            )
        }
    }
}

@Stable
private class FaceState(val startRotation: Float) {
    var progress by mutableFloatStateOf(0f)
}

@Stable
private class WelcomeAnimationState(private val footer: String) {
    val left = FaceState(startRotation = -20f)
    val top = FaceState(startRotation = 12f)
    val right = FaceState(startRotation = 20f)

    var cubeY by mutableFloatStateOf(0f)
    var textsY by mutableFloatStateOf(0f)

    private var brand by mutableFloatStateOf(0f)
    private var tagline by mutableFloatStateOf(0f)
    val brandProgress: () -> Float = { brand }
    val taglineProgress: () -> Float = { tagline }

    // Joy oldindan band (monospace): dekodlanishda matn sakramaydi
    var footerText by mutableStateOf(" ".repeat(footer.length))

    suspend fun play(riseDistancePx: Float, textBasePx: Float) {
        setOffset(0f, textBasePx)
        delay(150)
        coroutineScope {
            launch { materialize(left) }
            launch { delay(70); materialize(top) }
            launch { delay(140); materialize(right) }
        }
        delay(150)
        animate(450, FastOutSlowInEasing) { setOffset(-riseDistancePx * it, textBasePx) }
        delay(100)
        animate(600, LinearEasing) { brand = it }
        delay(100)
        animate(900, FastOutSlowInEasing) { tagline = it }
        delay(200)
        scrambleFooter()
        delay(1200)
    }

    private fun setOffset(cube: Float, textBase: Float) {
        cubeY = cube
        textsY = cube + textBase
    }

    private suspend fun materialize(face: FaceState) = animate(400, FastOutSlowInEasing) { face.progress = it }

    private suspend fun scrambleFooter() {
        val frames = 14
        repeat(frames) { frame ->
            val reveal = footer.length * (frame + 1) / frames
            footerText = footer.mapIndexed { i, c ->
                when {
                    c == ' ' -> ' '
                    i < reveal -> c
                    else -> SCRAMBLE_CHARS[Random.nextInt(SCRAMBLE_CHARS.length)]
                }
            }.joinToString("")
            delay(45)
        }
        footerText = footer
    }

    private suspend fun animate(durationMs: Int, easing: Easing, onUpdate: (Float) -> Unit) {
        animate(0f, 1f, animationSpec = tween(durationMs, easing = easing)) { value, _ -> onUpdate(value) }
    }
}

/** Matnlar kubning (u to'xtagan joydagi) pastki chetidan 40dp pastda. */
private const val TEXT_BASE_OFFSET_DP = 108 + 40
private const val TELEGRAM_AUTHOR = "ibrohim_xalilov"
private const val SCRAMBLE_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789!@#$%&*<>/\\"

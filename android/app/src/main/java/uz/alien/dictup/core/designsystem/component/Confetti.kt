package uz.alien.dictup.core.designsystem.component

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.flow.filter
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * Yumshoq konfetti (eski `ConfettiView`): faqat yumaloq shakllar (doiracha va "kapsula").
 * Teginishlarni ushlamaydi. Ishga tushirish: [ConfettiState.salute].
 */
@Stable
class ConfettiState internal constructor(private val random: Random) {

    internal class Piece(
        var x: Float, var y: Float,
        var vx: Float, var vy: Float,
        val isCircle: Boolean,
        val size: Float,
        val color: Color,
        var rotation: Float,
        val rotationSpeed: Float,
        var flutterPhase: Float,
        val flutterSpeed: Float,
        var flutterAmp: Float,
        var fluttering: Boolean,
    )

    private class Volley(val atNanos: Long, val shots: Int, val piecesPerShot: Int)

    internal val pieces = ArrayList<Piece>()
    private val volleys = ArrayList<Volley>()
    private var clockNanos = 0L
    private var gravityScale = 1f

    internal var size = IntSize.Zero
    internal var density = 1f

    /** Chizishni qayta boshlatish uchun (har kadrda o'zgaradi). */
    internal var frame by mutableLongStateOf(0L)
    internal var isActive by mutableStateOf(false)

    /**
     * Salyut: har [intervalMs] da bir yo'la [shotsPerVolley] ta portlash, jami [volleys] zarb.
     * Portlash nuqtalari ekranning yuqori qismida, chetlardan biroz ichkarida.
     */
    fun salute(volleys: Int = 4, shotsPerVolley: Int = 5, intervalMs: Long = 200, piecesPerShot: Int = 10) {
        repeat(volleys) { v ->
            this.volleys += Volley(clockNanos + v * intervalMs * 1_000_000, shotsPerVolley, piecesPerShot)
        }
        isActive = true
    }

    fun clear() {
        pieces.clear()
        volleys.clear()
        isActive = false
        frame++
    }

    internal fun step(dtNanos: Long) {
        clockNanos += dtNanos
        val width = size.width.toFloat()
        val height = size.height.toFloat()
        if (width <= 0f) return

        volleys.filter { it.atNanos <= clockNanos }.forEach { volley ->
            volleys.remove(volley)
            val marginX = width * 0.12f
            repeat(volley.shots) {
                burst(rnd(marginX, width - marginX), rnd(height * 0.12f, height * 0.65f), volley.piecesPerShot)
            }
        }

        val dp = density
        val dt = (dtNanos / 1_000_000_000f).coerceIn(0f, 1f / 40f)
        if (gravityScale > 0.2f) gravityScale = max(0.2f, gravityScale - 6f * dt)

        val it = pieces.iterator()
        while (it.hasNext()) {
            val p = it.next()
            // Ko'tarilishda to'liq gravitatsiya, tushishda kamaytirilgan (suzish)
            p.vy += GRAVITY_DP * dp * dt * (if (p.vy > 0) gravityScale else 1f)
            if (!p.fluttering) {
                val decay = 520f * dp * dt
                p.vx = if (p.vx > 0) max(0f, p.vx - decay) else min(0f, p.vx + decay)
                if (p.vx == 0f) p.fluttering = true
            } else {
                p.flutterAmp = min(34f * dp, p.flutterAmp + 40f * dp * dt)
                p.flutterPhase += p.flutterSpeed * dt
                p.vx = sin(p.flutterPhase) * p.flutterAmp
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (!p.isCircle) p.rotation += p.rotationSpeed * dt
            if (p.y - p.size > height) it.remove()
        }
        if (pieces.isEmpty() && volleys.isEmpty()) isActive = false
        frame++
    }

    private fun burst(cx: Float, cy: Float, count: Int) {
        val dp = density
        repeat(count) {
            val a = random.nextFloat() * 2 * PI
            val speed = rnd(120f, 420f) * dp
            pieces += newPiece(cx, cy, (cos(a) * speed).toFloat(), (sin(a) * speed).toFloat() - 260f * dp)
        }
    }

    private fun newPiece(x: Float, y: Float, vx: Float, vy: Float): Piece {
        val dp = density
        val circle = random.nextBoolean()
        return Piece(
            x = x, y = y, vx = vx, vy = vy,
            isCircle = circle,
            size = if (circle) rnd(3.5f, 5f) * dp else rnd(4f, 7f) * dp,
            color = COLORS[random.nextInt(COLORS.size)],
            rotation = random.nextFloat() * 360f,
            rotationSpeed = rnd(380f, 640f) * (if (random.nextBoolean()) 1 else -1),
            flutterPhase = random.nextFloat() * (2 * PI).toFloat(),
            flutterSpeed = rnd(4f, 7f),
            flutterAmp = 0f,
            fluttering = false,
        )
    }

    private fun rnd(from: Float, to: Float) = from + random.nextFloat() * (to - from)

    internal companion object {
        const val GRAVITY_DP = 1250f // dp/s²
        const val PILL_THICKNESS_DP = 4f
        val COLORS = listOf(
            Color(0xFF2CBCE8), Color(0xFF9E04D0), Color(0xFFFECB02),
            Color(0xFFFD2357), Color(0xFF278CFE), Color(0xFF1E9E48),
        )
    }
}

@Composable
fun rememberConfettiState(): ConfettiState = remember { ConfettiState(Random.Default) }

/** Konfetti qatlami: boshqa elementlar ustida turadi, teginishlarni o'tkazib yuboradi. */
@Composable
fun ConfettiOverlay(state: ConfettiState, modifier: Modifier = Modifier) {
    val density = LocalDensity.current.density
    SideEffect { state.density = density }
    LaunchedEffect(state) {
        snapshotFlow { state.isActive }.filter { it }.collect {
            var last = withFrameNanos { it }
            while (state.isActive) {
                withFrameNanos { now ->
                    state.step(now - last)
                    last = now
                }
            }
        }
    }
    Canvas(modifier = modifier.onSizeChanged { state.size = it }) {
        // Kadr hisoblagichini o'qish: har kadrda faqat chizish bosqichi qayta ishlaydi
        if (state.frame < 0) return@Canvas
        val pill = ConfettiState.PILL_THICKNESS_DP * density
        state.pieces.forEach { p ->
            if (p.isCircle) {
                drawCircle(p.color, radius = p.size, center = Offset(p.x, p.y))
            } else {
                rotate(p.rotation, pivot = Offset(p.x, p.y)) {
                    drawRoundRect(
                        color = p.color,
                        topLeft = Offset(p.x - p.size, p.y - pill / 2),
                        size = Size(p.size * 2, pill),
                        cornerRadius = CornerRadius(pill / 2),
                    )
                }
            }
        }
    }
}

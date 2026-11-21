package uz.alien.dictup.core.designsystem.component

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.isSpecified
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.core.content.res.ResourcesCompat
import uz.alien.dictup.R
import uz.alien.dictup.core.designsystem.theme.AppFonts
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/**
 * Telegram uslubidagi spoiler (eski `SpoilerTextView`): yashirilgan matn o'rnida har bir qator
 * shaklida miltillab suzuvchi zarrachalar. Ochilganda matn [revealOrigin] nuqtadan doira bo'lib
 * kengayadi, yopilganda zarrachalar qaytib qoplaydi. Matn joyida qoladi, o'lcham o'zgarmaydi.
 *
 * @param revealOrigin animatsiya markazi (matn koordinatalarida); null bo'lsa, o'rtasi
 */
@Composable
fun SpoilerText(
    text: String,
    spoiled: Boolean,
    modifier: Modifier = Modifier,
    style: TextStyle = LocalTextStyle.current,
    animate: Boolean = true,
    revealOrigin: Offset? = null,
) {
    val reveal = remember { Animatable(if (spoiled) 0f else 1f) }
    var origin by remember { mutableStateOf(Offset.Unspecified) }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val field = remember { ParticleField() }
    var frameMillis by remember { mutableLongStateOf(0L) }

    LaunchedEffect(spoiled) {
        val target = if (spoiled) 0f else 1f
        if (reveal.targetValue == target && reveal.value == target) return@LaunchedEffect
        origin = revealOrigin ?: Offset.Unspecified
        if (!animate) {
            reveal.snapTo(target)
        } else {
            reveal.animateTo(
                targetValue = target,
                animationSpec = tween(if (spoiled) 380 else 520, easing = decelerateEasing(1.4f)),
            )
        }
    }

    // Zarrachalar ko'rinib turganda har kadrda yangilanadi
    val particlesVisible = reveal.value < 1f
    LaunchedEffect(particlesVisible) {
        while (particlesVisible) withFrameMillis { frameMillis = it }
    }

    val particleColor = style.color.takeOrElse { LocalContentColor.current }
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val fontSizePx = with(LocalDensity.current) { style.fontSize.toPx() }
    val metrics = remember(style.fontFamily, style.fontWeight, fontSizePx) {
        Paint().apply {
            textSize = fontSizePx
            val base = if (style.fontFamily == AppFonts.Golos) ResourcesCompat.getFont(context, R.font.golos) else null
            typeface = Typeface.create(base, if (style.fontWeight == FontWeight.Bold) Typeface.BOLD else Typeface.NORMAL)
        }.fontMetrics
    }

    Box(
        modifier = modifier.drawWithContent {
            val progress = reveal.value
            if (progress >= 1f) {
                drawContent()
                return@drawWithContent
            }
            val center = if (origin.isSpecified) origin else Offset(size.width / 2, size.height / 2)
            val radius = progress * maxRadius(center, size.width, size.height)
            if (progress > 0f) {
                val circle = Path().apply { addOval(Rect(center, radius)) }
                clipPath(circle) { this@drawWithContent.drawContent() }
            }
            val textLayout = layout ?: return@drawWithContent
            field.ensure(textLayout, metrics, density, frameMillis)
            field.draw(this, frameMillis, center, radius, particleColor, density)
        },
    ) {
        // To'liq kenglik: textAlign (masalan, o'ngga) bir qatorli matnda ham ishlasin
        Text(text = text, style = style, onTextLayout = { layout = it }, modifier = Modifier.fillMaxWidth())
    }
}

private fun maxRadius(c: Offset, w: Float, h: Float): Float = max(
    max(hypot(c.x, c.y), hypot(w - c.x, c.y)),
    max(hypot(c.x, h - c.y), hypot(w - c.x, h - c.y)),
)

/** Har bir qator ichida suzuvchi zarrachalar. */
private class ParticleField {

    private class Particle(
        var x: Float, var y: Float,
        var vx: Float, var vy: Float,
        var born: Long, var life: Long,
        var big: Boolean,
        val line: Int,
    )

    private val particles = ArrayList<Particle>()
    private val lines = ArrayList<Rect>()
    private var builtFor: TextLayoutResult? = null
    private var lastFrame = 0L
    private val buckets = Array(ALPHA_LEVELS * 2) { ArrayList<Offset>(32) }

    fun ensure(layout: TextLayoutResult, fm: Paint.FontMetrics, density: Float, now: Long) {
        if (layout === builtFor) return
        builtFor = layout
        lines.clear()
        particles.clear()
        for (i in 0 until layout.lineCount) {
            val left = layout.getLineLeft(i)
            val right = layout.getLineRight(i)
            if (right - left < 1f) continue
            val baseline = layout.getLineBaseline(i)
            lines += Rect(left, baseline + fm.ascent * 0.78f, right, baseline + fm.descent * 0.55f)
        }
        lines.forEachIndexed { line, rect ->
            val areaDp = rect.width * rect.height / (density * density)
            val count = (areaDp / DP2_PER_PARTICLE).toInt().coerceAtLeast(8)
            repeat(count) { particles += newParticle(line, now, density, randomAge = true) }
        }
    }

    private fun newParticle(line: Int, now: Long, density: Float, randomAge: Boolean): Particle {
        val rect = lines[line]
        val life = Random.nextLong(900, 2200)
        val speed = Random.nextFloat() * 6f * density
        val angle = Random.nextDouble(0.0, 2 * PI)
        return Particle(
            x = rect.left + Random.nextFloat() * rect.width,
            y = rect.top + Random.nextFloat() * rect.height,
            vx = (cos(angle) * speed).toFloat(),
            vy = (sin(angle) * speed).toFloat(),
            born = if (randomAge) now - Random.nextLong(0, life) else now,
            life = life,
            big = Random.nextFloat() < 0.35f,
            line = line,
        )
    }

    fun draw(
        scope: androidx.compose.ui.graphics.drawscope.DrawScope,
        now: Long, center: Offset, radius: Float,
        color: androidx.compose.ui.graphics.Color, density: Float,
    ) {
        if (particles.isEmpty()) return
        val dt = if (lastFrame == 0L) 0f else (now - lastFrame).coerceIn(0, 50) / 1000f
        lastFrame = now
        buckets.forEach { it.clear() }
        val r2 = radius * radius

        for (p in particles) {
            val rect = lines[p.line]
            var age = now - p.born
            if (age >= p.life) {
                val fresh = newParticle(p.line, now, density, randomAge = false)
                p.x = fresh.x; p.y = fresh.y; p.vx = fresh.vx; p.vy = fresh.vy
                p.born = now; p.life = fresh.life; p.big = fresh.big
                age = 0
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            if (p.x < rect.left || p.x > rect.right) p.vx = -p.vx
            if (p.y < rect.top || p.y > rect.bottom) p.vy = -p.vy
            p.x = p.x.coerceIn(rect.left, rect.right)
            p.y = p.y.coerceIn(rect.top, rect.bottom)

            if (radius > 0f) {
                val dx = p.x - center.x
                val dy = p.y - center.y
                if (dx * dx + dy * dy < r2) continue
            }
            val alpha = sin(PI * age / p.life).toFloat() // 0 -> 1 -> 0 (miltillash)
            val level = (alpha * ALPHA_LEVELS).toInt().coerceIn(0, ALPHA_LEVELS - 1)
            buckets[level * 2 + if (p.big) 1 else 0] += Offset(p.x, p.y)
        }

        for (level in 0 until ALPHA_LEVELS) {
            val levelColor = color.copy(alpha = color.alpha * (level + 1f) / ALPHA_LEVELS)
            for (big in 0..1) {
                val points = buckets[level * 2 + big]
                if (points.isEmpty()) continue
                scope.drawPoints(
                    points = points,
                    pointMode = PointMode.Points,
                    color = levelColor,
                    strokeWidth = density * if (big == 1) 1.6f else 1.1f,
                    cap = StrokeCap.Round,
                )
            }
        }
    }

    private companion object {
        const val ALPHA_LEVELS = 4

        /** Zichlik: har shuncha dp² ga bitta zarracha. */
        const val DP2_PER_PARTICLE = 7f
    }
}

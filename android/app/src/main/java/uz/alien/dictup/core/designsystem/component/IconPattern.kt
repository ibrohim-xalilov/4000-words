package uz.alien.dictup.core.designsystem.component

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import uz.alien.dictup.R
import kotlin.random.Random

/**
 * Fon naqshi (eski `IconPatternDrawable`): ta'limga oid kichik ikonkalar va "Aa"/"ABC" harflari,
 * siyrak, biroz qiya, zo'rg'a ko'rinadigan rangda. Bir marta kichik plitkaga chiziladi va
 * takrorlanadi. Algoritm va seed eskisi bilan bir xil, shuning uchun naqsh ham aynan o'sha.
 */
@Composable
fun Modifier.iconPatternBackground(baseColor: Color, iconColor: Color): Modifier {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val brush = remember(baseColor, iconColor, density) {
        val tile = IconPatternTile.render(context, baseColor.toArgb(), iconColor.toArgb(), density)
        ShaderBrush(ImageShader(tile.asImageBitmap(), TileMode.Repeated, TileMode.Repeated))
    }
    return this.background(brush)
}

private object IconPatternTile {
    private const val COLS = 8
    private const val ROWS = 12 // juft: qatorlar siljishi plitka chegarasida mos tushadi
    private const val CELL_DP = 44f
    private const val ICON_DP = 18f
    private const val SEED = 7

    private val ICONS = listOf(
        R.drawable.pattern_book, R.drawable.pattern_question, R.drawable.pattern_check,
        R.drawable.pattern_pencil, R.drawable.pattern_bulb, R.drawable.pattern_translate,
        R.drawable.pattern_school, R.drawable.pattern_bubble, R.drawable.pattern_headphones,
        R.drawable.pattern_bookmark,
    )

    private sealed interface Glyph {
        class Icon(val drawable: Drawable) : Glyph
        class Text(val text: String) : Glyph
    }

    fun render(context: Context, baseColor: Int, iconColor: Int, density: Float): Bitmap {
        val cellPx = CELL_DP * density
        val iconPx = ICON_DP * density
        val glyphs = buildList {
            ICONS.forEach { res ->
                ContextCompat.getDrawable(context, res)?.mutate()?.let {
                    it.setTint(iconColor)
                    add(Glyph.Icon(it))
                }
            }
            add(Glyph.Text("Aa"))
            add(Glyph.Text("ABC"))
        }
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconColor
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(ResourcesCompat.getFont(context, R.font.golos), Typeface.BOLD)
        }

        val w = (COLS * cellPx).toInt()
        val h = (ROWS * cellPx).toInt()
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(baseColor)

        val rnd = Random(SEED)
        val grid = Array(ROWS) { IntArray(COLS) { -1 } }
        val bag = ArrayDeque<Int>()
        for (r in 0 until ROWS) {
            for (c in 0 until COLS) {
                val index = pickGlyph(grid, r, c, bag, rnd, glyphs.size)
                grid[r][c] = index

                val shift = if (r % 2 == 1) cellPx / 2 else 0f
                val cx = c * cellPx + cellPx / 2 + shift + (rnd.nextFloat() - 0.5f) * cellPx * 0.28f
                val cy = r * cellPx + cellPx / 2 + (rnd.nextFloat() - 0.5f) * cellPx * 0.28f
                val angle = (rnd.nextFloat() - 0.5f) * 44f
                val scale = 0.85f + rnd.nextFloat() * 0.3f

                // Chegaradan chiqqan qism qarama-qarshi tomonda davom etadi (choksiz takrorlanish)
                for (dx in intArrayOf(-w, 0, w)) for (dy in intArrayOf(-h, 0, h)) {
                    drawGlyph(canvas, glyphs[index], cx + dx, cy + dy, angle, scale, iconPx, textPaint)
                }
            }
        }
        return bitmap
    }

    /**
     * "Qop" usuli: hamma belgi bir martadan chiqmaguncha hech biri qaytmaydi; atrofdagi qo'shnilarda
     * (plitka chegarasi orqali ham) shu belgi bo'lmaydi. Mos nomzod topilmasa, doira toraytiriladi.
     */
    private fun pickGlyph(grid: Array<IntArray>, r: Int, c: Int, bag: ArrayDeque<Int>, rnd: Random, count: Int): Int {
        fun forbidden(wide: Boolean): Set<Int> {
            val set = HashSet<Int>()
            fun at(dr: Int, dc: Int) {
                val v = grid[(r + dr).mod(ROWS)][(c + dc).mod(COLS)]
                if (v >= 0) set += v
            }
            val touch = if (r % 2 == 0) intArrayOf(-1, 0) else intArrayOf(0, 1)
            at(0, -1); at(0, 1)
            for (dr in intArrayOf(-1, 1)) touch.forEach { at(dr, it) }
            if (wide) {
                at(0, -2); at(0, 2); at(-2, 0); at(2, 0)
            }
            return set
        }

        val indices = 0 until count
        for (wide in booleanArrayOf(true, false)) {
            val banned = forbidden(wide)
            if (bag.isEmpty()) bag.addAll(indices.shuffled(rnd))
            bag.firstOrNull { it !in banned }?.let { bag.remove(it); return it }
            indices.filter { it !in banned }.takeIf { it.isNotEmpty() }?.let { return it.random(rnd) }
        }
        return rnd.nextInt(count)
    }

    private fun drawGlyph(
        canvas: Canvas, glyph: Glyph, cx: Float, cy: Float, angle: Float, scale: Float,
        iconPx: Float, textPaint: Paint,
    ) {
        canvas.save()
        canvas.rotate(angle, cx, cy)
        canvas.scale(scale, scale, cx, cy)
        when (glyph) {
            is Glyph.Icon -> {
                val half = (iconPx / 2).toInt()
                glyph.drawable.setBounds(cx.toInt() - half, cy.toInt() - half, cx.toInt() + half, cy.toInt() + half)
                glyph.drawable.draw(canvas)
            }
            is Glyph.Text -> {
                textPaint.textSize = if (glyph.text.length > 2) iconPx * 0.62f else iconPx * 0.82f
                val baseline = cy - (textPaint.descent() + textPaint.ascent()) / 2
                canvas.drawText(glyph.text, cx, baseline, textPaint)
            }
        }
        canvas.restore()
    }
}

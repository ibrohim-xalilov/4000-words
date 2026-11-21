package uz.alien.dictup.feature.news

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.em

/**
 * Yangilik matnidagi Markdown'ni [AnnotatedString] ga aylantiradi (eskisidagi Markwon o'rniga).
 * Qo'llanadigan qism: sarlavhalar (#), **qalin**, *kursiv*, ~~o'chirilgan~~, `kod`, [havola](url),
 * oddiy URL'lar, ro'yxatlar (-, *, +, 1.), iqtibos (>) va ``` bloklari.
 *
 * Telegram'dagidek har bir yangi qator saqlanadi; paragraflar orasidagi bo'sh qator yarim balandlikda.
 */
object NewsMarkdown {

    data class Style(val link: Color, val quote: Color)

    fun toAnnotatedString(markdown: String, style: Style): AnnotatedString = buildAnnotatedString {
        val blocks = blocks(markdown.replace("\r\n", "\n"))
        blocks.forEachIndexed { index, block ->
            if (index > 0) {
                append('\n')
                withStyle(SpanStyle(fontSize = PARAGRAPH_GAP)) { append('\n') }
            }
            block.forEachIndexed { lineIndex, line ->
                if (lineIndex > 0) append('\n')
                appendLine(line, style)
            }
        }
    }

    /** Bo'sh qatorlar bilan ajratilgan bloklar; ``` ichidagi bo'sh qatorlar blokni bo'lmaydi. */
    private fun blocks(text: String): List<List<Line>> {
        val result = mutableListOf<List<Line>>()
        var current = mutableListOf<Line>()
        var inFence = false
        for (raw in text.split('\n')) {
            if (raw.trimStart().startsWith("```")) {
                inFence = !inFence
                continue
            }
            when {
                inFence -> current += Line.Code(raw)
                raw.isBlank() -> if (current.isNotEmpty()) {
                    result += current
                    current = mutableListOf()
                }
                else -> current += Line.Text(raw.trimEnd())
            }
        }
        if (current.isNotEmpty()) result += current
        return result
    }

    private sealed interface Line {
        data class Text(val value: String) : Line
        data class Code(val value: String) : Line
    }

    private fun AnnotatedString.Builder.appendLine(line: Line, style: Style) {
        when (line) {
            is Line.Code -> withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(line.value) }
            is Line.Text -> {
                val text = line.value
                val heading = HEADING.matchEntire(text)
                val bullet = BULLET.matchEntire(text)
                val ordered = ORDERED.matchEntire(text)
                val quote = QUOTE.matchEntire(text)
                when {
                    heading != null -> {
                        val level = heading.groupValues[1].length
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = HEADING_SIZES[level - 1].em)) {
                            appendInline(heading.groupValues[2], style)
                        }
                    }
                    bullet != null -> {
                        append(bullet.groupValues[1].replace("\t", "  "))
                        append("•  ")
                        appendInline(bullet.groupValues[2], style)
                    }
                    ordered != null -> {
                        append(ordered.groupValues[1])
                        append("${ordered.groupValues[2]}. ")
                        appendInline(ordered.groupValues[3], style)
                    }
                    quote != null -> withStyle(SpanStyle(color = style.quote, fontStyle = FontStyle.Italic)) {
                        appendInline(quote.groupValues[1], style)
                    }
                    else -> appendInline(text, style)
                }
            }
        }
    }

    /** Qator ichidagi belgilash. Yopilmagan belgi oddiy matn sifatida qoladi. */
    private fun AnnotatedString.Builder.appendInline(text: String, style: Style) {
        var i = 0
        val plain = StringBuilder()
        fun flush() {
            if (plain.isNotEmpty()) {
                append(plain.toString())
                plain.clear()
            }
        }
        while (i < text.length) {
            val c = text[i]
            // \* kabi ekranlangan belgi
            if (c == '\\' && i + 1 < text.length && text[i + 1] in ESCAPABLE) {
                plain.append(text[i + 1])
                i += 2
                continue
            }
            if (c == '`') {
                val end = text.indexOf('`', i + 1)
                if (end > i + 1) {
                    flush()
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) { append(text.substring(i + 1, end)) }
                    i = end + 1
                    continue
                }
            }
            if (c == '[') {
                val link = LINK.matchAt(text, i)
                if (link != null) {
                    flush()
                    withLink(LinkAnnotation.Url(link.groupValues[2], linkStyles(style))) {
                        appendInline(link.groupValues[1], style)
                    }
                    i = link.range.last + 1
                    continue
                }
            }
            if (c == '<') {
                val auto = AUTOLINK.matchAt(text, i)
                if (auto != null) {
                    flush()
                    appendUrl(auto.groupValues[1], style)
                    i = auto.range.last + 1
                    continue
                }
            }
            if (c == 'h' && (i == 0 || !text[i - 1].isLetterOrDigit())) {
                val url = BARE_URL.matchAt(text, i)
                if (url != null) {
                    val value = url.value.trimEnd(*TRAILING_PUNCTUATION)
                    flush()
                    appendUrl(value, style)
                    i += value.length
                    continue
                }
            }
            val emphasis = EMPHASIS.firstOrNull { text.startsWith(it.marker, i) }
            if (emphasis != null && canOpen(text, i, emphasis.marker)) {
                val end = findClose(text, i + emphasis.marker.length, emphasis.marker)
                if (end != null) {
                    flush()
                    withStyle(emphasis.style) {
                        appendInline(text.substring(i + emphasis.marker.length, end), style)
                    }
                    i = end + emphasis.marker.length
                    continue
                }
            }
            plain.append(c)
            i++
        }
        flush()
    }

    private fun AnnotatedString.Builder.appendUrl(url: String, style: Style) {
        withLink(LinkAnnotation.Url(url, linkStyles(style))) { append(url) }
    }

    private fun linkStyles(style: Style) = TextLinkStyles(SpanStyle(color = style.link))

    /** `_` so'z ichida (snake_case) belgi emas; ochuvchidan keyin bo'sh joy bo'lmasligi kerak. */
    private fun canOpen(text: String, at: Int, marker: String): Boolean {
        val next = text.getOrNull(at + marker.length) ?: return false
        if (next.isWhitespace()) return false
        if (marker[0] == '_' && at > 0 && text[at - 1].isLetterOrDigit()) return false
        return true
    }

    private fun findClose(text: String, from: Int, marker: String): Int? {
        var j = from
        while (true) {
            val end = text.indexOf(marker, j)
            if (end < 0) return null
            val escaped = end > 0 && text[end - 1] == '\\'
            val afterSpace = text[end - 1].isWhitespace()
            val intraWord = marker[0] == '_' && text.getOrNull(end + marker.length)?.isLetterOrDigit() == true
            // "**" ni "*" yopuvchisi deb olmaslik uchun
            val partOfLonger = marker.length == 1 && text.getOrNull(end + 1) == marker[0]
            if (end > from && !escaped && !afterSpace && !intraWord && !partOfLonger) {
                // "***" oxirida: ichki "*" avval yopilsin, "**" eng oxirgi ikki belgi
                var close = end
                while (marker.length == 2 && text.getOrNull(close + 2) == marker[0]) close++
                return close
            }
            j = if (partOfLonger) end + 2 else end + 1
        }
    }

    private class Emphasis(val marker: String, val style: SpanStyle)

    // Uzunroq belgilar birinchi tekshiriladi
    private val EMPHASIS = listOf(
        Emphasis("**", SpanStyle(fontWeight = FontWeight.Bold)),
        Emphasis("__", SpanStyle(fontWeight = FontWeight.Bold)),
        Emphasis("~~", SpanStyle(textDecoration = TextDecoration.LineThrough)),
        Emphasis("*", SpanStyle(fontStyle = FontStyle.Italic)),
        Emphasis("_", SpanStyle(fontStyle = FontStyle.Italic)),
    )

    private val HEADING = Regex("""^ {0,3}(#{1,6})\s+(.*?)\s*#*$""")
    private val BULLET = Regex("""^(\s*)[-*+]\s+(.*)$""")
    private val ORDERED = Regex("""^(\s*)(\d{1,9})[.)]\s+(.*)$""")
    private val QUOTE = Regex("""^\s{0,3}>\s?(.*)$""")
    private val LINK = Regex("""\[([^\]]+)]\(\s*(\S+?)\s*\)""")
    private val AUTOLINK = Regex("""<(https?://[^\s>]+)>""")
    private val BARE_URL = Regex("""https?://[^\s<>()\[\]]+""")
    private val TRAILING_PUNCTUATION = charArrayOf('.', ',', ':', ';', '!', '?', '"', '\'')
    private const val ESCAPABLE = "\\`*_{}[]()#+-.!~>|"

    /** Markwon sarlavha o'lchamlari (h1…h6). */
    private val HEADING_SIZES = floatArrayOf(2f, 1.5f, 1.17f, 1f, 0.83f, 0.67f)

    /** Eskisida paragraflar orasidagi bo'sh qator `RelativeSizeSpan(0.45f)` bilan. */
    private val PARAGRAPH_GAP = 0.45.em
}

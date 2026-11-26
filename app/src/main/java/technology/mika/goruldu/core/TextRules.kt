package technology.mika.goruldu.core

import java.util.Locale

/**
 * Text helpers that mirror the Python reference (`reference/report.py`) code point by code point.
 * Nothing here may depend on the device locale.
 */
internal object TextRules {

    private val BIDI: Set<Int> = setOf(
        0x200E, 0x200F, 0x202A, 0x202B, 0x202C, 0x202D, 0x202E,
        0x2066, 0x2067, 0x2068, 0x2069, 0xFEFF,
    )

    fun isBidi(codePoint: Int): Boolean = codePoint in BIDI

    fun stripBidi(text: String): String {
        if (text.none { isBidi(it.code) }) return text
        val builder = StringBuilder(text.length)
        for (ch in text) {
            if (!isBidi(ch.code)) builder.append(ch)
        }
        return builder.toString()
    }

    fun lower(text: String, turkish: Boolean): String {
        var result = text.replace('\u0130', 'i').replace('\u2019', '\'')
        if (turkish) result = result.replace('I', '\u0131')
        return result.lowercase(Locale.ROOT)
    }

    fun isTokenChar(codePoint: Int): Boolean =
        codePoint in 0x61..0x7A ||
            codePoint in 0xDF..0xF6 ||
            codePoint in 0xF8..0xFF ||
            codePoint in 0x100..0x17F

    /** Tokens of an already lowered text. URL chunks are skipped. */
    fun tokens(lowered: String): List<String> {
        val result = ArrayList<String>()
        var chunkStart = 0
        val length = lowered.length
        var index = 0
        while (index <= length) {
            val atEnd = index == length
            if (atEnd || lowered[index] == ' ' || lowered[index] == '\n' || lowered[index] == '\t') {
                if (index > chunkStart) addChunkTokens(lowered, chunkStart, index, result)
                chunkStart = index + 1
            }
            index++
        }
        return result
    }

    private fun addChunkTokens(text: String, start: Int, end: Int, into: MutableList<String>) {
        if (text.startsWith("http://", start) || text.startsWith("https://", start) || text.startsWith("www.", start)) {
            return
        }
        var tokenStart = -1
        var index = start
        while (index < end) {
            val codePoint = text.codePointAt(index)
            val width = Character.charCount(codePoint)
            if (isTokenChar(codePoint)) {
                if (tokenStart < 0) tokenStart = index
            } else if (tokenStart >= 0) {
                into.add(text.substring(tokenStart, index))
                tokenStart = -1
            }
            index += width
        }
        if (tokenStart >= 0) into.add(text.substring(tokenStart, end))
    }

    /** Same set as Python's `str.isspace`, which is what `str.strip()` removes. */
    private fun isPythonSpace(ch: Char): Boolean = when (ch.code) {
        in 0x09..0x0D, in 0x1C..0x1F, 0x20, 0x85, 0xA0, 0x1680,
        in 0x2000..0x200A, 0x2028, 0x2029, 0x202F, 0x205F, 0x3000,
        -> true
        else -> false
    }

    fun strip(text: String): String {
        var start = 0
        var end = text.length
        while (start < end && isPythonSpace(text[start])) start++
        while (end > start && isPythonSpace(text[end - 1])) end--
        return text.substring(start, end)
    }

    fun codePointLength(text: String): Int = text.codePointCount(0, text.length)

    /** Decimal value of a run of Unicode decimal digits, or -1 when it does not fit a sane range. */
    fun parseDigits(text: String): Int {
        var value = 0L
        var index = 0
        while (index < text.length) {
            val codePoint = text.codePointAt(index)
            val digit = Character.digit(codePoint, 10)
            if (digit < 0) return -1
            value = value * 10 + digit
            if (value > Int.MAX_VALUE) return -1
            index += Character.charCount(codePoint)
        }
        return value.toInt()
    }
}

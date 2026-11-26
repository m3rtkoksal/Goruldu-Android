package technology.mika.goruldu.core

import java.time.DateTimeException
import java.time.LocalDateTime
import java.util.regex.Pattern

enum class MessageKind { TEXT, MEDIA, DELETED }

class ChatMessage(
    val sender: String,
    val time: LocalDateTime,
    val kind: MessageKind,
    val text: String,
)

/** Parses a WhatsApp export. Port of `parse` in the Python reference. */
object ChatParser {

    private const val DIGIT = "\\p{Nd}"
    private const val DATE =
        "($DIGIT{1,2})[./-]($DIGIT{1,2})[./-]($DIGIT{2,4}),? ($DIGIT{1,2})[:.]($DIGIT{2})(?:[:.]($DIGIT{2}))?" +
            "(?: ?([AaPp]\\.?[Mm]\\.?|\u00D6\u00D6|\u00D6S))?"
    private val IOS_HEADER: Pattern = Pattern.compile("\\[$DATE\\] (.*)", Pattern.DOTALL)
    private val ANDROID_HEADER: Pattern = Pattern.compile("$DATE - (.*)", Pattern.DOTALL)

    private val MEDIA_EXACT = setOf(
        "<medya dahil edilmedi>", "<media omitted>", "null",
        "görüntü dahil edilmedi", "video dahil edilmedi", "ses dahil edilmedi",
        "çıkartma dahil edilmedi", "gif dahil edilmedi", "belge dahil edilmedi",
        "kişi kartı dahil edilmedi",
        "image omitted", "video omitted", "audio omitted", "sticker omitted",
        "gif omitted", "document omitted", "contact card omitted",
    )
    private val MEDIA_PREFIXES = listOf("<ekli: ", "<attached: ")
    private val MEDIA_SUFFIXES = listOf("(dosya ekli)", "(file attached)")
    private val DELETED_EXACT = setOf(
        "bu mesaj silindi", "bu mesajı sildiniz",
        "this message was deleted", "you deleted this message",
    )
    private val SYSTEM_CONTAINS = listOf("uçtan uca şifreli", "end-to-end encrypted")
    private val EDITED_SUFFIXES = listOf("<bu mesaj düzenlendi>", "<this message was edited>")

    private const val MAX_SENDER_LENGTH = 50
    private const val LEFT_TO_RIGHT_MARK = '\u200E'

    private class Header(
        val first: Int,
        val second: Int,
        val year: Int,
        val hour: Int,
        val minute: Int,
        val second60: Int,
        val meridiem: String?,
        val rest: String,
    )

    private class Draft(
        val sender: String,
        val time: LocalDateTime,
        val text: StringBuilder,
        val marked: Boolean,
    )

    /** Decodes export bytes as UTF-8 and drops one leading byte order mark. */
    fun decode(bytes: ByteArray): String {
        val text = String(bytes, Charsets.UTF_8)
        return if (text.startsWith('\uFEFF')) text.substring(1) else text
    }

    @Throws(ReportException::class)
    fun parse(input: String): List<ChatMessage> {
        val text = input
            .replace("\r\n", "\n")
            .replace('\r', '\n')
            .replace('\u202F', ' ')
            .replace('\u00A0', ' ')

        val raw = ArrayList<Any>()
        var headerCount = 0
        for (line in text.split('\n')) {
            var start = 0
            while (start < line.length && TextRules.isBidi(line[start].code)) start++
            val header = matchHeader(if (start == 0) line else line.substring(start))
            if (header != null) {
                raw.add(header)
                headerCount++
            } else {
                raw.add(TextRules.stripBidi(line))
            }
        }
        if (headerCount == 0) throw ReportException(ReportError.UNRECOGNIZED)

        val headers = raw.filterIsInstance<Header>()
        val dayFirst = decideDayFirst(headers)

        val drafts = ArrayList<Draft>()
        var current: Draft? = null
        for (item in raw) {
            if (item is String) {
                current?.text?.append('\n')?.append(item)
                continue
            }
            current = null
            val header = item as Header
            val time = toDateTime(header, dayFirst)
            val rest = header.rest
            val split = rest.indexOf(": ")
            if (time == null || split < 0) continue
            val sender = TextRules.strip(TextRules.stripBidi(rest.substring(0, split)))
            val body = rest.substring(split + 2)
            if (sender.isEmpty() || TextRules.codePointLength(sender) > MAX_SENDER_LENGTH) continue
            val marked = body.trimStart(' ').startsWith(LEFT_TO_RIGHT_MARK)
            val draft = Draft(sender, time, StringBuilder(TextRules.stripBidi(body)), marked)
            drafts.add(draft)
            current = draft
        }

        val result = ArrayList<ChatMessage>(drafts.size)
        for (draft in drafts) {
            var body = TextRules.strip(draft.text.toString())
            var low = TextRules.lower(body, false)
            for (suffix in EDITED_SUFFIXES) {
                if (low.endsWith(suffix)) {
                    body = TextRules.strip(body.dropLast(suffix.length))
                    low = TextRules.lower(body, false)
                }
            }
            val probe = low.trimEnd('.')
            val kind = when {
                probe in MEDIA_EXACT ||
                    MEDIA_PREFIXES.any { probe.startsWith(it) } ||
                    MEDIA_SUFFIXES.any { probe.endsWith(it) } -> MessageKind.MEDIA
                probe in DELETED_EXACT -> MessageKind.DELETED
                draft.marked || SYSTEM_CONTAINS.any { low.contains(it) } -> continue
                else -> MessageKind.TEXT
            }
            result.add(ChatMessage(draft.sender, draft.time, kind, body))
        }
        if (result.isEmpty()) throw ReportException(ReportError.UNRECOGNIZED)
        return result
    }

    private fun matchHeader(candidate: String): Header? {
        if (candidate.isEmpty()) return null
        val first = candidate[0]
        val pattern = if (first == '[') IOS_HEADER else ANDROID_HEADER
        val matcher = pattern.matcher(candidate)
        if (!matcher.matches()) return null
        return Header(
            first = TextRules.parseDigits(matcher.group(1).orEmpty()),
            second = TextRules.parseDigits(matcher.group(2).orEmpty()),
            year = TextRules.parseDigits(matcher.group(3).orEmpty()),
            hour = TextRules.parseDigits(matcher.group(4).orEmpty()),
            minute = TextRules.parseDigits(matcher.group(5).orEmpty()),
            second60 = matcher.group(6)?.let(TextRules::parseDigits) ?: 0,
            meridiem = matcher.group(7),
            rest = matcher.group(8).orEmpty(),
        )
    }

    /** Day first or month first. See "Gün mü ay mı önce" in KARNE-KURALLARI.md. */
    internal fun decideDayFirst(firstAndSecond: List<Pair<Int, Int>>, inversions: (Boolean) -> Int): Boolean {
        if (firstAndSecond.any { it.first > 12 }) return true
        if (firstAndSecond.any { it.second > 12 }) return false
        return inversions(true) <= inversions(false)
    }

    private fun decideDayFirst(headers: List<Header>): Boolean =
        decideDayFirst(headers.map { it.first to it.second }) { dayFirst ->
            var count = 0
            var previous: LocalDateTime? = null
            for (header in headers) {
                val time = toDateTime(header, dayFirst) ?: continue
                if (previous != null && time < previous) count++
                previous = time
            }
            count
        }

    private fun toDateTime(header: Header, dayFirst: Boolean): LocalDateTime? {
        val day = if (dayFirst) header.first else header.second
        val month = if (dayFirst) header.second else header.first
        var year = header.year
        if (year < 100) year += 2000
        var hour = header.hour
        val meridiem = header.meridiem
        if (!meridiem.isNullOrEmpty()) {
            val isPm = meridiem == "\u00D6S" || meridiem[0] == 'P' || meridiem[0] == 'p'
            if (hour == 12) {
                hour = if (isPm) 12 else 0
            } else if (isPm) {
                hour += 12
            }
        }
        if (year < 1 || year > 9999) return null
        return try {
            LocalDateTime.of(year, month, day, hour, header.minute, header.second60)
        } catch (_: DateTimeException) {
            null
        }
    }
}

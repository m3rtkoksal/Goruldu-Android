package technology.mika.goruldu.core

import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Statistics behind the report card. Port of `build_report` in the Python reference
 * (`reference/report.py`); every rule is described in KARNE-KURALLARI.md.
 */
object ReportEngine {

    private val PLAN_PHRASES = listOf(
        "gelemiyorum", "gelemem", "gelemicem", "gelemiycem", "gelemeyeceğim",
        "gelemiyoruz", "gelemeyiz", "iptal",
        "can't come", "cant come", "can't make it", "cant make it",
    )
    private val DRAMA_MARKS = listOf("!!", "??", "?!", "!?")
    private val LAUGH_EMOJI = listOf("\uD83D\uDE02", "\uD83E\uDD23")
    private val LAUGH_PARTS = listOf("haha", "hehe", "ahah", "jaja")
    private const val VOWELS = "aeiouyıöü"
    private const val TURKISH_MARKERS = "ığşİĞŞ"

    private const val MIN_MESSAGES = 20
    private const val REPLY_WINDOW_SECONDS = 72L * 3600
    private const val SLOW_REPLY_SECONDS = 6L * 3600
    private const val REPLY_MIN_COUNT = 3
    private const val REPLY_ELIGIBLE_COUNT = 10
    private const val NIGHT_ELIGIBLE_MESSAGES = 20
    private const val NIGHT_END_HOUR = 4
    private const val TOP_WORDS = 5
    private const val MIN_WORD_LENGTH = 3
    private const val MIN_WORD_COUNT = 2
    private const val KEYSMASH_MIN_LENGTH = 6
    private const val KEYSMASH_LONG_LENGTH = 8

    private class AwardRule(
        val id: String,
        val threshold: Int,
        val premium: Boolean,
        val value: (Participant) -> Int,
    )

    private val AWARDS = listOf(
        AwardRule(AwardIds.PLAN_BREAKER, 2, false) { it.planBreaks },
        AwardRule(AwardIds.GHOST, 7, false) { it.longestSilenceDays },
        AwardRule(AwardIds.CAPS_LOCK, 3, false) { it.capsCount },
        AwardRule(AwardIds.MONOLOGUE, 5, true) { it.longestMonologue },
        AwardRule(AwardIds.DRAMA, 3, true) { it.dramaCount },
        AwardRule(AwardIds.MEDIA_SPAMMER, 5, true) { it.mediaCount },
        AwardRule(AwardIds.LAUGHER, 3, true) { it.laughCount },
    )

    private class Tally(val name: String) {
        var messages = 0
        var replySeconds = 0L
        var replyCount = 0
        var slowReplies = 0
        var night = 0
        val hours = IntArray(24)
        var capsCount = 0
        var mediaCount = 0
        var planBreaks = 0
        var dramaCount = 0
        var laughCount = 0
        var longestMonologue = 0
        val days = ArrayList<Long>()
    }

    /** Parses [text] and builds the report, mapping rule violations to [ReportResult.Failure]. */
    fun analyze(text: String, title: String, stopwords: Set<String>): ReportResult =
        try {
            ReportResult.Success(buildReport(ChatParser.parse(text), title, stopwords))
        } catch (exception: ReportException) {
            ReportResult.Failure(exception.error)
        }

    /** Integer division rounding half up, for non-negative values. */
    internal fun roundDiv(numerator: Long, denominator: Long): Int =
        ((2 * numerator + denominator) / (2 * denominator)).toInt()

    @Throws(ReportException::class)
    fun buildReport(messages: List<ChatMessage>, title: String, stopwords: Set<String>): Report {
        val people = LinkedHashMap<String, Tally>()
        for (message in messages) {
            if (message.sender !in people) people[message.sender] = Tally(message.sender)
        }
        if (messages.size < MIN_MESSAGES || people.size < 2) throw ReportException(ReportError.TOO_SHORT)

        var textMessages = 0L
        var turkishChars = 0L
        for (message in messages) {
            if (message.kind != MessageKind.TEXT) continue
            textMessages++
            for (ch in message.text) {
                if (TURKISH_MARKERS.indexOf(ch) >= 0) turkishChars++
            }
        }
        val turkish = turkishChars >= 3 && turkishChars * 50 >= textMessages

        val wordCounts = HashMap<String, Int>()
        var runSender: String? = null
        var runLength = 0
        var previousSender: String? = null
        var previousSeconds = 0L
        var firstSeconds = Long.MAX_VALUE
        var lastSeconds = Long.MIN_VALUE
        var firstDay = Long.MAX_VALUE
        var lastDay = Long.MIN_VALUE
        val activeDays = HashSet<Long>()

        for (message in messages) {
            val person = people.getValue(message.sender)
            person.messages++
            val hour = message.time.hour
            person.hours[hour]++
            if (hour < NIGHT_END_HOUR) person.night++
            val day = message.time.toLocalDate().toEpochDay()
            if (person.days.isEmpty() || person.days.last() != day) person.days.add(day)
            activeDays.add(day)

            val seconds = message.time.toEpochSecond(ZoneOffset.UTC)
            if (seconds > lastSeconds) {
                lastSeconds = seconds
                lastDay = day
            }
            if (seconds < firstSeconds) {
                firstSeconds = seconds
                firstDay = day
            }

            if (message.sender == runSender) {
                runLength++
            } else {
                runSender = message.sender
                runLength = 1
            }
            if (runLength > person.longestMonologue) person.longestMonologue = runLength

            if (previousSender != null && previousSender != message.sender) {
                val delay = seconds - previousSeconds
                if (delay in 0..REPLY_WINDOW_SECONDS) {
                    person.replySeconds += delay
                    person.replyCount++
                    if (delay >= SLOW_REPLY_SECONDS) person.slowReplies++
                }
            }
            previousSender = message.sender
            previousSeconds = seconds

            if (message.kind == MessageKind.MEDIA) person.mediaCount++
            if (message.kind != MessageKind.TEXT) continue

            val body = message.text
            val lowered = TextRules.lower(body, turkish)
            if (isCapsMessage(body, turkish)) person.capsCount++
            if (PLAN_PHRASES.any { lowered.contains(it) }) person.planBreaks++
            if (DRAMA_MARKS.any { body.contains(it) }) person.dramaCount++
            val messageTokens = TextRules.tokens(lowered)
            if (
                LAUGH_EMOJI.any { body.contains(it) } ||
                LAUGH_PARTS.any { lowered.contains(it) } ||
                messageTokens.any(::isKeysmash)
            ) {
                person.laughCount++
            }
            for (token in messageTokens) {
                if (TextRules.codePointLength(token) >= MIN_WORD_LENGTH && token !in stopwords) {
                    wordCounts[token] = (wordCounts[token] ?: 0) + 1
                }
            }
        }

        val total = messages.size
        val ranked = people.values.sortedByDescending { it.messages }
        val participants = ranked.map { person ->
            val days = person.days.toSortedSet().toList()
            var silence = lastDay - days.last()
            for (index in 1 until days.size) {
                silence = maxOf(silence, days[index] - days[index - 1] - 1)
            }
            Participant(
                name = person.name,
                messages = person.messages,
                sharePercent = roundDiv(person.messages * 100L, total.toLong()),
                avgReplyMinutes = if (person.replyCount >= REPLY_MIN_COUNT) {
                    roundDiv(person.replySeconds, person.replyCount * 60L)
                } else {
                    null
                },
                replyCount = person.replyCount,
                slowReplies = person.slowReplies,
                nightPercent = roundDiv(person.night * 100L, person.messages.toLong()),
                capsCount = person.capsCount,
                mediaCount = person.mediaCount,
                longestSilenceDays = silence.toInt(),
                longestMonologue = person.longestMonologue,
                planBreaks = person.planBreaks,
                dramaCount = person.dramaCount,
                laughCount = person.laughCount,
            )
        }

        val words = wordCounts.entries
            .filter { it.value >= MIN_WORD_COUNT }
            .sortedWith(compareByDescending<Map.Entry<String, Int>> { it.value }.thenBy { it.key })
            .take(TOP_WORDS)
            .map { WordCount(it.key, it.value) }

        val awards = AWARDS.mapNotNull { rule ->
            var winner = participants.first()
            for (candidate in participants.drop(1)) {
                if (rule.value(candidate) > rule.value(winner)) winner = candidate
            }
            val value = rule.value(winner)
            if (value >= rule.threshold) Award(rule.id, winner.name, value, rule.premium) else null
        }

        val top = participants.first()
        return Report(
            title = title,
            turkish = turkish,
            totalMessages = total,
            participantCount = participants.size,
            activeDays = activeDays.size,
            firstDate = LocalDate.ofEpochDay(firstDay).toString(),
            lastDate = LocalDate.ofEpochDay(lastDay).toString(),
            participants = participants,
            talker = Talker(top.name, top.messages, top.sharePercent),
            slowReplier = slowReplier(participants),
            nightOwl = nightOwl(ranked),
            topWords = words,
            awards = awards,
        )
    }

    private fun isCapsMessage(body: String, turkish: Boolean): Boolean {
        var upper = 0
        var lowerCount = 0
        var index = 0
        while (index < body.length) {
            val codePoint = body.codePointAt(index)
            val width = Character.charCount(codePoint)
            if (codePoint < 0x80) {
                if (codePoint in 'A'.code..'Z'.code) upper++ else if (codePoint in 'a'.code..'z'.code) lowerCount++
                index += width
                continue
            }
            val original = body.substring(index, index + width)
            val lowered = TextRules.lower(original, turkish)
            if (lowered != original && lowered.isNotEmpty() && TextRules.isTokenChar(lowered.codePointAt(0))) {
                upper++
            } else if (TextRules.isTokenChar(codePoint)) {
                lowerCount++
            }
            index += width
        }
        return upper >= 5 && lowerCount == 0
    }

    /** Random keyboard laughter such as "sjsjsj" or "asdfghjkl". */
    private fun isKeysmash(token: String): Boolean {
        val length = TextRules.codePointLength(token)
        val vowels = token.count { VOWELS.indexOf(it) >= 0 }
        if (vowels == 0) return length >= KEYSMASH_MIN_LENGTH
        return length >= KEYSMASH_LONG_LENGTH && vowels * 4 < length
    }

    private fun slowReplier(participants: List<Participant>): SlowReplier? {
        var eligible = participants.filter { it.replyCount >= REPLY_ELIGIBLE_COUNT }
        if (eligible.size < 2) eligible = participants.filter { it.replyCount >= REPLY_MIN_COUNT }
        if (eligible.isEmpty()) return null

        var slowest = eligible.first()
        for (candidate in eligible.drop(1)) {
            if ((candidate.avgReplyMinutes ?: 0) > (slowest.avgReplyMinutes ?: 0)) slowest = candidate
        }
        var fastest: Participant? = null
        for (candidate in eligible) {
            if (candidate === slowest) continue
            val current = fastest
            if (current == null || (candidate.avgReplyMinutes ?: 0) < (current.avgReplyMinutes ?: 0)) {
                fastest = candidate
            }
        }
        return SlowReplier(
            name = slowest.name,
            avgReplyMinutes = slowest.avgReplyMinutes ?: 0,
            slowReplies = slowest.slowReplies,
            fastestName = fastest?.name,
            fastestAvgReplyMinutes = fastest?.avgReplyMinutes,
        )
    }

    private fun nightOwl(ranked: List<Tally>): NightOwl? {
        val pool = ranked.filter { it.messages >= NIGHT_ELIGIBLE_MESSAGES }.ifEmpty { ranked }
        var owl = pool.first()
        for (candidate in pool.drop(1)) {
            if (candidate.night.toLong() * owl.messages > owl.night.toLong() * candidate.messages) owl = candidate
        }
        if (owl.night <= 0) return null
        val hours = owl.hours.toList()
        return NightOwl(
            name = owl.name,
            nightPercent = roundDiv(owl.night * 100L, owl.messages.toLong()),
            peakHour = hours.indexOf(hours.max()),
            hours = hours,
        )
    }
}

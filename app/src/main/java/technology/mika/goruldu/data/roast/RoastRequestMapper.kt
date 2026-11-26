package technology.mika.goruldu.data.roast

import technology.mika.goruldu.core.Report

/** Builds the statistics summary sent to the backend. Message texts are not part of a report at all. */
object RoastRequestMapper {

    const val MAX_PARTICIPANTS = 12
    const val MAX_TITLE_LENGTH = 80
    const val MAX_NAME_LENGTH = 40
    const val LOCALE_TURKISH = "tr"
    const val LOCALE_ENGLISH = "en"

    fun localeFor(appLanguage: String): String =
        if (appLanguage == LOCALE_TURKISH) LOCALE_TURKISH else LOCALE_ENGLISH

    fun map(report: Report, appLanguage: String): RoastRequest = RoastRequest(
        locale = localeFor(appLanguage),
        chat = RoastChat(
            title = truncate(report.title, MAX_TITLE_LENGTH),
            participantCount = report.participantCount,
            totalMessages = report.totalMessages,
            activeDays = report.activeDays,
            topWords = report.topWords,
        ),
        participants = report.participants.take(MAX_PARTICIPANTS).map { person ->
            RoastParticipant(
                name = truncate(person.name, MAX_NAME_LENGTH),
                messages = person.messages,
                sharePercent = person.sharePercent,
                avgReplyMinutes = person.avgReplyMinutes,
                nightPercent = person.nightPercent,
                capsCount = person.capsCount,
                mediaCount = person.mediaCount,
                longestSilenceDays = person.longestSilenceDays,
                longestMonologue = person.longestMonologue,
                planBreaks = person.planBreaks,
                dramaCount = person.dramaCount,
                laughCount = person.laughCount,
            )
        },
    )

    /** Cuts to at most [max] UTF-16 units without leaving half of a surrogate pair behind. */
    fun truncate(text: String, max: Int): String {
        if (text.length <= max) return text
        val end = if (Character.isHighSurrogate(text[max - 1])) max - 1 else max
        return text.substring(0, end)
    }
}

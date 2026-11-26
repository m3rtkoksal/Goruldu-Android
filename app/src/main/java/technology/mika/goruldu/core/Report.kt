package technology.mika.goruldu.core

import kotlinx.serialization.Serializable

@Serializable
data class Report(
    val title: String,
    val turkish: Boolean,
    val totalMessages: Int,
    val participantCount: Int,
    val activeDays: Int,
    val firstDate: String,
    val lastDate: String,
    val participants: List<Participant>,
    val talker: Talker,
    val slowReplier: SlowReplier?,
    val nightOwl: NightOwl?,
    val topWords: List<WordCount>,
    val awards: List<Award>,
)

@Serializable
data class Participant(
    val name: String,
    val messages: Int,
    val sharePercent: Int,
    val avgReplyMinutes: Int?,
    val replyCount: Int,
    val slowReplies: Int,
    val nightPercent: Int,
    val capsCount: Int,
    val mediaCount: Int,
    val longestSilenceDays: Int,
    val longestMonologue: Int,
    val planBreaks: Int,
    val dramaCount: Int,
    val laughCount: Int,
)

@Serializable
data class Talker(
    val name: String,
    val messages: Int,
    val sharePercent: Int,
)

@Serializable
data class SlowReplier(
    val name: String,
    val avgReplyMinutes: Int,
    val slowReplies: Int,
    val fastestName: String?,
    val fastestAvgReplyMinutes: Int?,
)

@Serializable
data class NightOwl(
    val name: String,
    val nightPercent: Int,
    val peakHour: Int,
    val hours: List<Int>,
)

@Serializable
data class WordCount(
    val word: String,
    val count: Int,
)

@Serializable
data class Award(
    val id: String,
    val name: String,
    val value: Int,
    val premium: Boolean,
)

object AwardIds {
    const val PLAN_BREAKER = "planBreaker"
    const val GHOST = "ghost"
    const val CAPS_LOCK = "capsLock"
    const val MONOLOGUE = "monologue"
    const val DRAMA = "drama"
    const val MEDIA_SPAMMER = "mediaSpammer"
    const val LAUGHER = "laugher"
}

enum class ReportError(val code: String) {
    UNRECOGNIZED("unrecognized"),
    TOO_SHORT("tooShort"),
}

class ReportException(val error: ReportError) : Exception(error.code)

sealed interface ReportResult {
    data class Success(val report: Report) : ReportResult
    data class Failure(val error: ReportError) : ReportResult
}

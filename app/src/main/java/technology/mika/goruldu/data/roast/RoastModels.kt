package technology.mika.goruldu.data.roast

import kotlinx.serialization.Serializable
import technology.mika.goruldu.core.WordCount

@Serializable
data class RoastRequest(
    val locale: String,
    val chat: RoastChat,
    val participants: List<RoastParticipant>,
)

@Serializable
data class RoastChat(
    val title: String,
    val participantCount: Int,
    val totalMessages: Int,
    val activeDays: Int,
    val topWords: List<WordCount>,
)

@Serializable
data class RoastParticipant(
    val name: String,
    val messages: Int,
    val sharePercent: Int,
    val avgReplyMinutes: Int?,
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
data class RoastResponse(
    val source: String = "",
    val roasts: List<RoastResponseLine> = emptyList(),
)

@Serializable
data class RoastResponseLine(
    val name: String = "",
    val line: String = "",
)

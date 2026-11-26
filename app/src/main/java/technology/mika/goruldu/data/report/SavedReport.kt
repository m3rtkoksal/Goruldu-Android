package technology.mika.goruldu.data.report

import kotlinx.serialization.Serializable
import technology.mika.goruldu.core.Report

/** What is kept on the phone for one chat: the computed report and the roast lines, never message texts. */
@Serializable
data class SavedReport(
    val id: String,
    val createdAt: Long,
    val report: Report,
    val roasts: List<RoastLine>? = null,
    val roastSource: String? = null,
    val roastEdition: Int? = null,
)

/** Bumped when the roast wording changes, so an older saved line is fetched again. */
const val CURRENT_ROAST_EDITION = 2

@Serializable
data class RoastLine(
    val name: String,
    val line: String,
)

/** Year of the last message, shown as "2026 Karnesi". Null when the stored date is malformed. */
val Report.year: String?
    get() = lastDate.take(4).takeIf { it.length == 4 && it.all(Char::isDigit) }

val Report.isCouple: Boolean
    get() = participantCount == 2

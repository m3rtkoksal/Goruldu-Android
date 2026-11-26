package technology.mika.goruldu.data.report

import technology.mika.goruldu.core.Award
import technology.mika.goruldu.core.Report

enum class StoryCardType { COVER, TALKER, SLOW_REPLIER, NIGHT_OWL, WORDS, AWARDS, ROAST }

object StoryCards {

    const val MAX_RANKED_PEOPLE = 8
    const val FREE_ROAST_LINES = 1

    /** Cards of a report in story order. A card is left out when the report has no data for it. */
    fun forReport(report: Report): List<StoryCardType> = buildList {
        add(StoryCardType.COVER)
        add(StoryCardType.TALKER)
        if (report.slowReplier != null) add(StoryCardType.SLOW_REPLIER)
        if (report.nightOwl != null) add(StoryCardType.NIGHT_OWL)
        if (report.topWords.isNotEmpty()) add(StoryCardType.WORDS)
        if (report.awards.isNotEmpty()) add(StoryCardType.AWARDS)
        add(StoryCardType.ROAST)
    }

    /** Awards a viewer may read, and how many stay locked behind the subscription. */
    fun awards(report: Report, premium: Boolean): AwardsAccess {
        if (premium) return AwardsAccess(report.awards, 0)
        val open = report.awards.filter { !it.premium }
        return AwardsAccess(open, report.awards.size - open.size)
    }

    /** Roast lines a viewer may read, and how many stay locked behind the subscription. */
    fun roasts(lines: List<RoastLine>, premium: Boolean): RoastAccess {
        if (premium) return RoastAccess(lines, 0)
        val open = lines.take(FREE_ROAST_LINES)
        return RoastAccess(open, lines.size - open.size)
    }
}

data class AwardsAccess(val open: List<Award>, val lockedCount: Int)

data class RoastAccess(val open: List<RoastLine>, val lockedCount: Int)

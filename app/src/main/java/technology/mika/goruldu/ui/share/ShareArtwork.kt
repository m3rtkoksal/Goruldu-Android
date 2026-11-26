package technology.mika.goruldu.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import technology.mika.goruldu.R
import technology.mika.goruldu.core.Report
import technology.mika.goruldu.data.report.SavedReport
import technology.mika.goruldu.data.report.StoryCardType
import technology.mika.goruldu.data.report.isCouple
import technology.mika.goruldu.data.report.year
import technology.mika.goruldu.ui.format.GorulduFormatter
import technology.mika.goruldu.ui.format.maskName
import technology.mika.goruldu.ui.story.paletteOf
import technology.mika.goruldu.ui.theme.GorulduType
import technology.mika.goruldu.ui.theme.bodyStyle
import technology.mika.goruldu.ui.theme.displayStyle

@Composable
fun ShareArtwork(
    saved: SavedReport,
    card: StoryCardType,
    hideNames: Boolean,
    formatter: GorulduFormatter,
) {
    val report = saved.report
    val palette = paletteOf(card)
    val name = displayName(report, card, hideNames, formatter)
    Column(Modifier.fillMaxSize().background(palette.background).padding(22.dp)) {
        Text(stringResource(R.string.app_name), style = GorulduType.Eyebrow, color = palette.accent)
        Spacer(Modifier.height(12.dp))
        Text(
            report.title,
            style = if (report.title.length > 18) {
                bodyStyle(22f, FontWeight.Bold, lineHeight = 1.15f, tracking = -0.02f)
            } else {
                displayStyle(28f, lineHeight = 1f)
            },
            color = palette.foreground,
            maxLines = if (report.title.length > 18) 3 else 2,
            overflow = TextOverflow.Ellipsis,
        )
        val year = report.year
        Text(
            if (year != null) stringResource(R.string.story_subtitle, year) else stringResource(R.string.story_subtitle_no_year),
            style = GorulduType.Caption,
            color = palette.foreground.copy(alpha = 0.7f),
        )
        Spacer(Modifier.height(16.dp))
        Text(cardLabel(card), style = GorulduType.Eyebrow, color = palette.accent)
        if (name.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(name, style = displayStyle(36f, lineHeight = 0.95f), color = palette.foreground, maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(10.dp))
        Text(cardFact(report, card, formatter), style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.85f))
        Spacer(Modifier.weight(1f))
        Text(stringResource(R.string.share_made_with), style = GorulduType.Caption, color = palette.foreground.copy(alpha = 0.6f))
    }
}

private fun displayName(report: Report, card: StoryCardType, hideNames: Boolean, formatter: GorulduFormatter): String {
    val raw = when (card) {
        StoryCardType.COVER, StoryCardType.WORDS, StoryCardType.AWARDS -> ""
        StoryCardType.TALKER -> report.talker.name
        StoryCardType.SLOW_REPLIER -> report.slowReplier?.name.orEmpty()
        StoryCardType.NIGHT_OWL -> report.nightOwl?.name.orEmpty()
        StoryCardType.ROAST -> report.talker.name
    }
    if (raw.isEmpty() || !hideNames) return raw
    return maskName(raw, formatter.locale)
}

@Composable
private fun cardLabel(card: StoryCardType): String = when (card) {
    StoryCardType.COVER -> stringResource(R.string.card_cover)
    StoryCardType.TALKER -> stringResource(R.string.card_talker)
    StoryCardType.SLOW_REPLIER -> stringResource(R.string.card_slow_replier)
    StoryCardType.NIGHT_OWL -> stringResource(R.string.card_night_owl)
    StoryCardType.WORDS -> stringResource(R.string.card_words)
    StoryCardType.AWARDS -> stringResource(R.string.card_awards)
    StoryCardType.ROAST -> stringResource(R.string.card_roast)
}

@Composable
private fun cardFact(report: Report, card: StoryCardType, formatter: GorulduFormatter): String = when (card) {
    StoryCardType.COVER -> stringResource(
        R.string.share_cover_note,
        stringResource(R.string.share_count_people, formatter.number(report.participantCount)),
        formatter.messages(report.totalMessages),
    )
    StoryCardType.TALKER -> {
        val share = formatter.percentAccusative(report.talker.sharePercent)
        stringResource(if (report.isCouple) R.string.talker_note_couple else R.string.talker_note_group, share)
    }
    StoryCardType.SLOW_REPLIER -> report.slowReplier?.let { formatter.duration(it.avgReplyMinutes) }.orEmpty()
    StoryCardType.NIGHT_OWL -> report.nightOwl?.let { formatter.percent(it.nightPercent) }.orEmpty()
    StoryCardType.WORDS -> report.topWords.firstOrNull()?.let { word ->
        stringResource(R.string.words_callout, word.word, formatter.number(word.count))
    }.orEmpty()
    StoryCardType.AWARDS -> report.awards.firstOrNull()?.name.orEmpty()
    StoryCardType.ROAST -> stringResource(R.string.roast_title)
}

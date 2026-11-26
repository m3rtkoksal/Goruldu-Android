package technology.mika.goruldu.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import technology.mika.goruldu.R
import technology.mika.goruldu.core.Award
import technology.mika.goruldu.core.AwardIds
import technology.mika.goruldu.core.NightOwl
import technology.mika.goruldu.core.Report
import technology.mika.goruldu.core.SlowReplier
import technology.mika.goruldu.data.report.SavedReport
import technology.mika.goruldu.data.report.StoryCardType
import technology.mika.goruldu.data.report.StoryCards
import technology.mika.goruldu.data.report.isCouple
import technology.mika.goruldu.data.report.year
import technology.mika.goruldu.ui.components.AutoSizeText
import technology.mika.goruldu.ui.components.ButtonTone
import technology.mika.goruldu.ui.components.GorulduButton
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.LoadingPanel
import technology.mika.goruldu.ui.components.ScaleToFitColumn
import technology.mika.goruldu.ui.format.GorulduFormatter
import technology.mika.goruldu.ui.format.rememberFormatter
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.GorulduType
import technology.mika.goruldu.ui.theme.StoryPalette
import technology.mika.goruldu.ui.theme.bodyStyle
import technology.mika.goruldu.ui.theme.displayStyle

@Composable
fun StoryPage(
    card: StoryCardType,
    saved: SavedReport,
    premium: Boolean,
    roast: RoastState,
    formatter: GorulduFormatter,
    onPaywall: () -> Unit,
    onRetryRoast: () -> Unit,
) {
    val palette = paletteOf(card)
    ScaleToFitColumn(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = GorulduMetrics.ScreenPadding)
            .padding(top = GorulduMetrics.StoryChromeHeight + GorulduMetrics.StoryContentTopGap, bottom = 24.dp),
    ) {
        when (card) {
            StoryCardType.COVER -> CoverPage(saved.report, palette, formatter)
            StoryCardType.TALKER -> TalkerPage(saved.report, palette, formatter)
            StoryCardType.SLOW_REPLIER -> saved.report.slowReplier?.let { SlowPage(it, palette, formatter) }
            StoryCardType.NIGHT_OWL -> saved.report.nightOwl?.let { NightPage(it, palette, formatter) }
            StoryCardType.WORDS -> WordsPage(saved.report, palette, formatter)
            StoryCardType.AWARDS -> AwardsPage(saved.report, premium, palette, formatter, onPaywall)
            StoryCardType.ROAST -> RoastPage(premium, roast, palette, onPaywall, onRetryRoast)
        }
    }
}

@Composable
private fun Eyebrow(text: String, palette: StoryPalette) {
    val formatter = rememberFormatter()
    Text(formatter.upper(text), style = GorulduType.Eyebrow, color = palette.accent)
}

@Composable
private fun BigName(name: String, palette: StoryPalette) {
    val long = name.length > 18
    AutoSizeText(
        name,
        if (long) bodyStyle(34f, FontWeight.Bold, lineHeight = 1.12f, tracking = -0.02f) else displayStyle(52f, lineHeight = 0.95f),
        palette.foreground,
        maxLines = if (long) 3 else 2,
        minFontSize = if (long) 22.sp else 22.sp,
    )
}

@Composable
private fun CoverPage(report: Report, palette: StoryPalette, formatter: GorulduFormatter) {
    val year = report.year
    Eyebrow(
        if (year != null) stringResource(R.string.story_subtitle, year) else stringResource(R.string.story_subtitle_no_year),
        palette,
    )
    Spacer(Modifier.height(10.dp))
    BigName(report.title, palette)
    Spacer(Modifier.height(10.dp))
    Text(stringResource(R.string.cover_lead), style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.75f))
    Spacer(Modifier.height(16.dp))
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Fact(formatter.messages(report.totalMessages), report.firstDate + " – " + report.lastDate, palette, Modifier.weight(1f))
        Fact(
            stringResource(R.string.share_count_people, formatter.number(report.participantCount)),
            stringResource(R.string.share_count_active_days, formatter.number(report.activeDays)),
            palette,
            Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(16.dp))
    val ranked = report.participants.sortedByDescending { it.messages }.take(StoryCards.MAX_RANKED_PEOPLE)
    val widest = (ranked.maxOfOrNull { it.messages } ?: 1).coerceAtLeast(1)
    ranked.forEach { person ->
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                person.name,
                style = GorulduType.BodyStrong,
                color = palette.foreground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.width(100.dp),
            )
            Box(
                Modifier
                    .weight(1f)
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(palette.foreground.copy(alpha = 0.12f)),
            ) {
                Box(
                    Modifier
                        .fillMaxWidth(person.messages.toFloat() / widest)
                        .height(8.dp)
                        .background(palette.accent),
                )
            }
            Text(
                formatter.percent(person.sharePercent),
                style = GorulduType.Caption,
                color = palette.foreground,
                modifier = Modifier.padding(start = 8.dp),
            )
        }
    }
}

@Composable
private fun TalkerPage(report: Report, palette: StoryPalette, formatter: GorulduFormatter) {
    Eyebrow(stringResource(R.string.card_talker), palette)
    Spacer(Modifier.height(8.dp))
    BigName(report.talker.name, palette)
    Spacer(Modifier.height(8.dp))
    val share = formatter.percentAccusative(report.talker.sharePercent)
    Text(
        stringResource(if (report.isCouple) R.string.talker_note_couple else R.string.talker_note_group, share),
        style = GorulduType.Body,
        color = palette.foreground.copy(alpha = 0.8f),
    )
    Spacer(Modifier.height(14.dp))
    Text(formatter.messages(report.talker.messages), style = displayStyle(40f), color = palette.foreground)
}

@Composable
private fun SlowPage(slow: SlowReplier, palette: StoryPalette, formatter: GorulduFormatter) {
    Eyebrow(stringResource(R.string.card_slow_replier), palette)
    Spacer(Modifier.height(8.dp))
    BigName(slow.name, palette)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.slow_note), style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.8f))
    Spacer(Modifier.height(14.dp))
    Text(formatter.duration(slow.avgReplyMinutes), style = displayStyle(44f), color = palette.foreground)
    Spacer(Modifier.height(10.dp))
    Text(
        pluralStringResource(R.plurals.slow_fact_late, slow.slowReplies, formatter.number(slow.slowReplies)),
        style = GorulduType.BodyStrong,
        color = palette.foreground,
    )
    val fastest = slow.fastestName
    val fastestMinutes = slow.fastestAvgReplyMinutes
    if (fastest != null && fastestMinutes != null) {
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.slow_fact_fastest, fastest + " · " + formatter.duration(fastestMinutes)),
            style = GorulduType.Caption,
            color = palette.foreground.copy(alpha = 0.75f),
        )
    }
}

@Composable
private fun NightPage(night: NightOwl, palette: StoryPalette, formatter: GorulduFormatter) {
    Eyebrow(stringResource(R.string.card_night_owl), palette)
    Spacer(Modifier.height(8.dp))
    BigName(night.name, palette)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.night_note), style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.8f))
    Spacer(Modifier.height(10.dp))
    Text(formatter.percent(night.nightPercent), style = displayStyle(52f), color = palette.accent)
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(
            R.string.night_callout,
            formatter.hour(night.peakHour),
            formatter.number(night.hours.getOrElse(night.peakHour) { 0 }),
        ).replace("<b>", "").replace("</b>", ""),
        style = GorulduType.Body,
        color = palette.foreground,
    )
    Spacer(Modifier.height(12.dp))
    val peak = (night.hours.maxOrNull() ?: 1).coerceAtLeast(1)
    Row(
        Modifier.fillMaxWidth().height(64.dp),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        night.hours.forEach { count ->
            val tallest = count == peak && count > 0
            Box(
                Modifier
                    .weight(1f)
                    .height((6 + 58f * count / peak).dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (tallest) palette.accent else palette.foreground.copy(alpha = 0.35f)),
            )
        }
    }
}

@Composable
private fun WordsPage(report: Report, palette: StoryPalette, formatter: GorulduFormatter) {
    val top = report.topWords.firstOrNull()
    Eyebrow(stringResource(R.string.card_words), palette)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.words_title), style = displayStyle(30f, lineHeight = 1f), color = palette.foreground)
    if (top != null) {
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.words_callout, top.word, formatter.number(top.count)),
            style = GorulduType.Body,
            color = palette.foreground.copy(alpha = 0.8f),
        )
    }
    Spacer(Modifier.height(12.dp))
    report.topWords.take(8).forEachIndexed { index, word ->
        Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(formatter.twoDigits(index + 1), style = GorulduType.Caption, color = palette.foreground.copy(alpha = 0.5f))
            Text(
                word.word,
                style = GorulduType.BodyStrong,
                color = palette.foreground,
                modifier = Modifier.weight(1f).padding(horizontal = 10.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(formatter.number(word.count), style = GorulduType.BodyStrong, color = palette.foreground)
        }
    }
}

@Composable
private fun AwardsPage(
    report: Report,
    premium: Boolean,
    palette: StoryPalette,
    formatter: GorulduFormatter,
    onPaywall: () -> Unit,
) {
    val access = StoryCards.awards(report, premium)
    Eyebrow(stringResource(R.string.card_awards), palette)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.awards_title), style = displayStyle(28f, lineHeight = 1.02f), color = palette.foreground)
    Spacer(Modifier.height(10.dp))
    access.open.forEach { award ->
        AwardRow(award, palette, formatter)
    }
    val locked = if (premium) emptyList() else report.awards.filter { it.premium }
    if (locked.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Column(Modifier.fillMaxWidth().blur(7.dp)) {
                locked.take(2).forEach { award ->
                    AwardRow(award, palette, formatter)
                }
            }
            GorulduButton(
                pluralStringResource(R.plurals.awards_locked_cta, locked.size, locked.size),
                onPaywall,
                tone = ButtonTone.Ink,
                leading = GorulduIcon.Lock,
            )
        }
    }
}

@Composable
private fun AwardRow(award: Award, palette: StoryPalette, formatter: GorulduFormatter) {
    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Text(awardTitle(award), style = GorulduType.Eyebrow, color = palette.accent)
        Text(award.name, style = GorulduType.BodyStrong, color = palette.foreground)
        Text(awardSentence(award, formatter), style = GorulduType.Caption, color = palette.foreground.copy(alpha = 0.75f))
    }
}

@Composable
private fun RoastPage(
    premium: Boolean,
    roast: RoastState,
    palette: StoryPalette,
    onPaywall: () -> Unit,
    onRetry: () -> Unit,
) {
    Eyebrow(stringResource(R.string.card_roast), palette)
    Spacer(Modifier.height(8.dp))
    Text(stringResource(R.string.roast_title), style = displayStyle(32f, lineHeight = 1f), color = palette.foreground)
    Spacer(Modifier.height(12.dp))
    when (roast) {
        RoastState.Loading -> LoadingPanel(stringResource(R.string.roast_loading), palette.foreground)
        is RoastState.Failed -> {
            Text(stringResource(R.string.roast_error_title), style = GorulduType.BodyStrong, color = palette.foreground)
            Spacer(Modifier.height(6.dp))
            Text(roastMessage(roast), style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.8f))
            Spacer(Modifier.height(12.dp))
            GorulduButton(stringResource(R.string.action_retry), onRetry, tone = ButtonTone.Ink)
        }
        is RoastState.Ready -> {
            val access = StoryCards.roasts(roast.lines, premium)
            access.open.forEach { line ->
                Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                    Text(line.name, style = GorulduType.BodyStrong, color = palette.foreground)
                    Text(line.line, style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.85f))
                }
            }
            val locked = if (premium) emptyList() else roast.lines.drop(StoryCards.FREE_ROAST_LINES)
            if (locked.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(Modifier.fillMaxWidth().blur(8.dp)) {
                        locked.take(2).forEach { line ->
                            Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                                Text(line.name, style = GorulduType.BodyStrong, color = palette.foreground)
                                Text(line.line, style = GorulduType.Body, color = palette.foreground.copy(alpha = 0.85f))
                            }
                        }
                    }
                    GorulduButton(
                        pluralStringResource(R.plurals.roast_locked_cta, locked.size, locked.size),
                        onPaywall,
                        tone = ButtonTone.Ink,
                        leading = GorulduIcon.Lock,
                    )
                }
            }
        }
    }
}

@Composable
private fun Fact(primary: String, secondary: String, palette: StoryPalette, modifier: Modifier) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.foreground.copy(alpha = 0.08f))
            .padding(12.dp),
    ) {
        Text(primary, style = GorulduType.BodyStrong, color = palette.foreground, maxLines = 2, overflow = TextOverflow.Ellipsis)
        Text(secondary, style = GorulduType.Caption, color = palette.foreground.copy(alpha = 0.65f), maxLines = 2)
    }
}

@Composable
private fun awardTitle(award: Award): String = when (award.id) {
    AwardIds.PLAN_BREAKER -> stringResource(R.string.award_plan_breaker)
    AwardIds.GHOST -> stringResource(R.string.award_ghost)
    AwardIds.CAPS_LOCK -> stringResource(R.string.award_caps_lock)
    AwardIds.MONOLOGUE -> stringResource(R.string.award_monologue)
    AwardIds.DRAMA -> stringResource(R.string.award_drama)
    AwardIds.MEDIA_SPAMMER -> stringResource(R.string.award_media_spammer)
    AwardIds.LAUGHER -> stringResource(R.string.award_laugher)
    else -> stringResource(R.string.award_unknown)
}

@Composable
private fun awardSentence(award: Award, formatter: GorulduFormatter): String {
    val shown = formatter.number(award.value)
    val plural = when (award.id) {
        AwardIds.PLAN_BREAKER -> R.plurals.award_value_plan_breaker
        AwardIds.GHOST -> R.plurals.award_value_ghost
        AwardIds.CAPS_LOCK -> R.plurals.award_value_caps_lock
        AwardIds.MONOLOGUE -> R.plurals.award_value_monologue
        AwardIds.DRAMA -> R.plurals.award_value_drama
        AwardIds.MEDIA_SPAMMER -> R.plurals.award_value_media_spammer
        AwardIds.LAUGHER -> R.plurals.award_value_laugher
        else -> null
    }
    return if (plural == null) stringResource(R.string.award_value_unknown, shown) else pluralStringResource(plural, award.value, shown)
}

@Composable
private fun roastMessage(roast: RoastState.Failed): String = when (roast.problem) {
    RoastProblem.NOT_CONFIGURED -> stringResource(R.string.roast_error_not_configured)
    RoastProblem.NETWORK -> stringResource(R.string.roast_error_network)
    RoastProblem.RATE_LIMITED -> stringResource(R.string.roast_error_rate_limited)
    RoastProblem.SERVER -> stringResource(R.string.roast_error_server, roast.httpCode ?: 0)
    RoastProblem.INVALID -> stringResource(R.string.roast_error_invalid)
}

package technology.mika.goruldu.ui.story

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import technology.mika.goruldu.R
import technology.mika.goruldu.data.report.StoryCardType
import technology.mika.goruldu.data.report.StoryCards
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduIconButton
import technology.mika.goruldu.ui.components.LoadingPanel
import technology.mika.goruldu.ui.components.MessagePanel
import technology.mika.goruldu.ui.components.ScreenColumn
import technology.mika.goruldu.ui.components.SystemBarIcons
import technology.mika.goruldu.ui.format.rememberFormatter
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.GorulduType
import technology.mika.goruldu.ui.theme.StoryPalette
import technology.mika.goruldu.ui.theme.StoryPalettes

@Composable
fun StoryScreen(
    viewModel: StoryViewModel,
    onClose: () -> Unit,
    onShare: (reportId: String, card: StoryCardType) -> Unit,
    onPaywall: () -> Unit,
) {
    val content by viewModel.content.collectAsStateWithLifecycle()
    when (val current = content) {
        StoryContent.Loading -> StatusScreen {
            LoadingPanel(stringResource(R.string.story_loading), GorulduColors.Muted)
        }
        StoryContent.StorageFailed -> StatusScreen {
            MessagePanel(
                title = stringResource(R.string.home_error_title),
                text = stringResource(R.string.home_error_text),
                titleColor = GorulduColors.Paper,
                textColor = GorulduColors.Muted,
                actionLabel = stringResource(R.string.story_missing_action),
                onAction = onClose,
            )
        }
        StoryContent.Missing -> StatusScreen {
            MessagePanel(
                title = stringResource(R.string.story_missing_title),
                text = stringResource(R.string.story_missing_text),
                titleColor = GorulduColors.Paper,
                textColor = GorulduColors.Muted,
                actionLabel = stringResource(R.string.story_missing_action),
                onAction = onClose,
            )
        }
        is StoryContent.Open -> StoryPager(
            content = current,
            onClose = onClose,
            onShare = { card -> onShare(current.saved.id, card) },
            onPaywall = onPaywall,
            onRetryRoast = viewModel::retryRoast,
        )
    }
}

@Composable
private fun StatusScreen(body: @Composable () -> Unit) {
    ScreenColumn(background = GorulduColors.Ink, lightBackground = false, scrollable = false) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { body() }
    }
}

@Composable
private fun StoryPager(
    content: StoryContent.Open,
    onClose: () -> Unit,
    onShare: (StoryCardType) -> Unit,
    onPaywall: () -> Unit,
    onRetryRoast: () -> Unit,
) {
    val cards = StoryCards.forReport(content.saved.report)
    val pagerState = rememberPagerState { cards.size }
    val scope = rememberCoroutineScope()
    val formatter = rememberFormatter()
    val card = cards[pagerState.currentPage]
    val palette = paletteOf(card)
    SystemBarIcons(darkIcons = palette.lightBackground)
    Box(Modifier.fillMaxSize().background(palette.background)) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
            StoryPage(
                card = cards[page],
                saved = content.saved,
                premium = content.premium,
                roast = content.roast,
                formatter = formatter,
                onPaywall = onPaywall,
                onRetryRoast = onRetryRoast,
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = GorulduMetrics.StoryChromeHeight + 28.dp)
                .pointerInput(pagerState.currentPage, cards.size) {
                    detectTapGestures { offset ->
                        val forward = offset.x > size.width * GorulduMetrics.StoryPreviousTapFraction
                        val target = pagerState.currentPage + if (forward) 1 else -1
                        if (target in cards.indices) scope.launch { pagerState.animateScrollToPage(target) }
                    }
                },
        )
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = GorulduMetrics.StoryChromePadding)
                .padding(top = GorulduMetrics.StoryChromeTopGap),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GorulduIconButton(
                    GorulduIcon.Close,
                    stringResource(R.string.story_close),
                    onClose,
                    onDark = !palette.lightBackground,
                )
                Text(
                    text = stringResource(R.string.story_page, pagerState.currentPage + 1, cards.size),
                    style = GorulduType.Caption,
                    color = palette.foreground.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                GorulduIconButton(
                    GorulduIcon.Share,
                    stringResource(R.string.story_share),
                    { onShare(card) },
                    onDark = !palette.lightBackground,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                cards.forEachIndexed { index, _ ->
                    val filled = index <= pagerState.currentPage
                    Box(
                        Modifier
                            .weight(1f)
                            .height(3.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(palette.foreground.copy(alpha = if (filled) 1f else 0.28f)),
                    )
                }
            }
        }
    }
}

fun paletteOf(card: StoryCardType): StoryPalette = when (card) {
    StoryCardType.COVER -> StoryPalettes.Ink
    StoryCardType.TALKER -> StoryPalettes.Lime
    StoryCardType.SLOW_REPLIER -> StoryPalettes.Pink
    StoryCardType.NIGHT_OWL -> StoryPalettes.Navy
    StoryCardType.WORDS -> StoryPalettes.Paper
    StoryCardType.AWARDS -> StoryPalettes.Violet
    StoryCardType.ROAST -> StoryPalettes.Orange
}

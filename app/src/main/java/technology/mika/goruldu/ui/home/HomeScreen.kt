package technology.mika.goruldu.ui.home

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import technology.mika.goruldu.R
import technology.mika.goruldu.data.report.SavedReport
import technology.mika.goruldu.data.report.isCouple
import technology.mika.goruldu.data.report.year
import technology.mika.goruldu.ui.components.Brand
import technology.mika.goruldu.ui.components.ButtonTone
import technology.mika.goruldu.ui.components.GIcon
import technology.mika.goruldu.ui.components.GorulduButton
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduIconButton
import technology.mika.goruldu.ui.components.LoadingPanel
import technology.mika.goruldu.ui.components.MessagePanel
import technology.mika.goruldu.ui.components.NoticePill
import technology.mika.goruldu.ui.components.ScreenColumn
import technology.mika.goruldu.ui.format.GorulduFormatter
import technology.mika.goruldu.ui.format.rememberFormatter
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.GorulduType
import technology.mika.goruldu.ui.theme.TilePalettes
import technology.mika.goruldu.ui.theme.bodyStyle
import technology.mika.goruldu.ui.theme.displayStyle

@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onImport: () -> Unit,
    onOpenReport: (String) -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    var deleteCandidate by rememberSaveable { mutableStateOf<String?>(null) }
    val content = state.content
    val reports = (content as? HomeContent.Reports)?.reports.orEmpty()
    val isEmpty = content is HomeContent.Reports && reports.isEmpty()

    Box(Modifier.fillMaxSize()) {
        ScreenColumn(background = GorulduColors.Paper, lightBackground = true, scrollable = false) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(GorulduMetrics.NavBarHeight),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Brand(onDark = false)
                GorulduIconButton(
                    icon = GorulduIcon.More,
                    label = stringResource(R.string.home_settings),
                    onClick = { settingsOpen = true },
                    onDark = false,
                )
            }
            Text(
                text = stringResource(R.string.home_title),
                style = GorulduType.ScreenTitle,
                color = GorulduColors.Ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 18.dp),
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                when (content) {
                    HomeContent.Loading -> LoadingPanel(
                        text = stringResource(R.string.home_loading),
                        color = GorulduColors.Ink.copy(alpha = 0.66f),
                        modifier = Modifier.align(Alignment.Center),
                    )
                    HomeContent.Failed -> MessagePanel(
                        title = stringResource(R.string.home_error_title),
                        text = stringResource(R.string.home_error_text),
                        titleColor = GorulduColors.Ink,
                        textColor = GorulduColors.Ink.copy(alpha = 0.66f),
                        actionLabel = stringResource(R.string.action_retry),
                        actionTone = ButtonTone.Ink,
                        onAction = viewModel::retryLoading,
                        modifier = Modifier.align(Alignment.Center),
                    )
                    is HomeContent.Reports -> if (reports.isEmpty()) {
                        EmptyReports(content.unreadableCount, Modifier.align(Alignment.Center))
                    } else {
                        ReportList(
                            reports = reports,
                            unreadableCount = content.unreadableCount,
                            onOpen = onOpenReport,
                            onLongPress = { deleteCandidate = it },
                        )
                    }
                }
            }

            GorulduButton(
                text = stringResource(if (isEmpty) R.string.home_empty_cta else R.string.home_new),
                onClick = onImport,
                tone = ButtonTone.Ink,
                leading = if (isEmpty) GorulduIcon.Upload else GorulduIcon.Plus,
                modifier = Modifier.padding(top = 16.dp),
            )
        }

        NoticePill(
            message = state.notice?.let { stringResource(it.messageRes()) },
            onShown = viewModel::onNoticeShown,
            onDark = false,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 120.dp),
        )
    }

    val candidate = reports.firstOrNull { it.id == deleteCandidate }
    if (candidate != null) {
        ConfirmDialog(
            title = stringResource(R.string.home_delete_title),
            text = stringResource(R.string.home_delete_text, candidate.report.title),
            onConfirm = {
                viewModel.delete(candidate.id)
                deleteCandidate = null
            },
            onDismiss = { deleteCandidate = null },
        )
    }

    if (settingsOpen) {
        SettingsSheet(
            state = state,
            reportCount = reports.size + ((content as? HomeContent.Reports)?.unreadableCount ?: 0),
            onDismiss = { settingsOpen = false },
            onRestore = viewModel::restorePurchases,
            onDeleteAll = viewModel::deleteAll,
            onDeveloperPremium = viewModel::setDeveloperPremium,
            onLinkFailed = viewModel::onLinkFailed,
        )
    }
}

private fun HomeNotice.messageRes(): Int = when (this) {
    HomeNotice.RESTORE_ACTIVE -> R.string.restore_result_active
    HomeNotice.RESTORE_NOTHING -> R.string.restore_result_none
    HomeNotice.RESTORE_FAILED -> R.string.restore_result_failed
    HomeNotice.DELETE_FAILED -> R.string.home_delete_failed
    HomeNotice.DELETED_ALL -> R.string.settings_delete_all_done
    HomeNotice.NOTHING_TO_DELETE -> R.string.settings_delete_all_empty
    HomeNotice.LINK_FAILED -> R.string.settings_link_failed
}

@Composable
private fun ReportList(
    reports: List<SavedReport>,
    unreadableCount: Int,
    onOpen: (String) -> Unit,
    onLongPress: (String) -> Unit,
) {
    val formatter = rememberFormatter()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(top = 18.dp, bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        itemsIndexed(reports, key = { _, saved -> saved.id }) { index, saved ->
            ReportTile(
                saved = saved,
                colorIndex = reports.size - 1 - index,
                formatter = formatter,
                onClick = { onOpen(saved.id) },
                onLongClick = { onLongPress(saved.id) },
            )
        }
        item(key = "footer") {
            Column(Modifier.fillMaxWidth()) {
                if (unreadableCount > 0) UnreadableNote(unreadableCount)
                Text(
                    text = stringResource(R.string.home_long_press_hint),
                    style = bodyStyle(12.5f, FontWeight.Medium),
                    color = GorulduColors.Ink.copy(alpha = 0.5f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun UnreadableNote(count: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(GorulduColors.Ink.copy(alpha = 0.07f))
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        GIcon(GorulduIcon.Alert, 18.dp, GorulduColors.Ink)
        Spacer(Modifier.width(10.dp))
        Text(
            text = pluralStringResource(R.plurals.home_unreadable, count, count),
            style = bodyStyle(13.5f, FontWeight.SemiBold, lineHeight = 1.35f),
            color = GorulduColors.Ink,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ReportTile(
    saved: SavedReport,
    colorIndex: Int,
    formatter: GorulduFormatter,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val palette = TilePalettes.forIndex(colorIndex)
    val report = saved.report
    val haptics = LocalHapticFeedback.current
    val openLabel = stringResource(R.string.home_open_report)
    val deleteLabel = stringResource(R.string.action_delete)
    val top = report.talker
    val hook = stringResource(
        if (report.isCouple) R.string.home_hook_couple else R.string.home_hook_group,
        top.name,
        formatter.percentAccusative(top.sharePercent),
    )
    val meta = report.year?.let { year ->
        stringResource(R.string.home_meta, formatter.messages(report.totalMessages), year)
    } ?: formatter.messages(report.totalMessages)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(GorulduMetrics.CardRadius))
            .background(palette.background)
            .combinedClickable(
                onClickLabel = openLabel,
                onLongClickLabel = deleteLabel,
                onLongClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                },
                onClick = onClick,
            )
            .padding(18.dp),
    ) {
        Column(Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(end = 44.dp),
            ) {
                GIcon(
                    icon = if (report.isCouple) GorulduIcon.Heart else GorulduIcon.Users,
                    size = 15.dp,
                    tint = palette.foreground,
                    strokeWidth = 2.4f,
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = formatter.upper(
                        if (report.isCouple) {
                            stringResource(R.string.home_kind_couple)
                        } else {
                            stringResource(R.string.home_kind_group, formatter.number(report.participantCount))
                        },
                    ),
                    style = bodyStyle(12f, FontWeight.Bold, lineHeight = 1.3f, tracking = 0.06f),
                    color = palette.foreground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = report.title,
                style = displayStyle(32f, lineHeight = 1f, tracking = -0.04f),
                color = palette.foreground,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 8.dp, end = 44.dp),
            )
            Text(
                text = meta,
                style = bodyStyle(13.5f, FontWeight.SemiBold),
                color = palette.foreground.copy(alpha = 0.72f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 4.dp),
            )
            Text(
                text = hook,
                style = bodyStyle(15f, FontWeight.SemiBold, lineHeight = 1.3f),
                color = palette.foreground,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 12.dp),
            )
        }
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .graphicsLayer {
                    translationX = 2.dp.toPx()
                    translationY = -2.dp.toPx()
                }
                .size(38.dp)
                .clip(CircleShape)
                .background(palette.badge),
            contentAlignment = Alignment.Center,
        ) {
            GIcon(GorulduIcon.ArrowRight, 18.dp, palette.onBadge)
        }
    }
}

@Composable
private fun EmptyReports(unreadableCount: Int, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(width = 200.dp, height = 170.dp)
                .clearAndSetSemantics {},
            contentAlignment = Alignment.TopCenter,
        ) {
            val sheet = Modifier
                .padding(top = 12.dp)
                .size(width = 110.dp, height = 146.dp)
            Box(
                sheet
                    .graphicsLayer {
                        translationX = -44.dp.toPx()
                        rotationZ = -14f
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(GorulduColors.Pink),
            )
            Box(
                sheet
                    .graphicsLayer {
                        translationX = 44.dp.toPx()
                        rotationZ = 11f
                    }
                    .clip(RoundedCornerShape(22.dp))
                    .background(GorulduColors.Blue),
            )
            Box(
                sheet
                    .graphicsLayer { rotationZ = -2f }
                    .clip(RoundedCornerShape(22.dp))
                    .background(GorulduColors.Ink),
                contentAlignment = Alignment.Center,
            ) {
                GIcon(GorulduIcon.Ticks, 46.dp, GorulduColors.Lime)
            }
        }
        Text(
            text = stringResource(R.string.home_empty_title),
            style = displayStyle(30f, lineHeight = 1.05f, tracking = -0.035f),
            color = GorulduColors.Ink,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 28.dp),
        )
        Text(
            text = stringResource(R.string.home_empty_text),
            style = bodyStyle(15.5f, lineHeight = 1.45f),
            color = GorulduColors.Ink.copy(alpha = 0.66f),
            textAlign = TextAlign.Center,
            modifier = Modifier
                .padding(top = 8.dp)
                .widthIn(max = 250.dp),
        )
        if (unreadableCount > 0) {
            Spacer(Modifier.height(20.dp))
            UnreadableNote(unreadableCount)
        }
    }
}

@Composable
fun ConfirmDialog(
    title: String,
    text: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, style = displayStyle(22f, lineHeight = 1.1f, tracking = -0.03f)) },
        text = { Text(text, style = GorulduType.Body) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(stringResource(R.string.action_delete), style = GorulduType.TextButton, color = GorulduColors.Pink)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel), style = GorulduType.TextButton, color = GorulduColors.Paper)
            }
        },
        containerColor = GorulduColors.Ink2,
        titleContentColor = GorulduColors.Paper,
        textContentColor = GorulduColors.Paper.copy(alpha = 0.8f),
    )
}

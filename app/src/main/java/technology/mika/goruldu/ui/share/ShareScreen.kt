package technology.mika.goruldu.ui.share

import android.content.ActivityNotFoundException
import android.content.Intent
import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.launch
import technology.mika.goruldu.R
import technology.mika.goruldu.data.share.ShareImageStore
import technology.mika.goruldu.ui.components.GorulduButton
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduNavBar
import technology.mika.goruldu.ui.components.GorulduSwitch
import technology.mika.goruldu.ui.components.GorulduTextButton
import technology.mika.goruldu.ui.components.LoadingPanel
import technology.mika.goruldu.ui.components.MessagePanel
import technology.mika.goruldu.ui.components.NoticePill
import technology.mika.goruldu.ui.components.ScreenColumn
import technology.mika.goruldu.ui.format.maskName
import technology.mika.goruldu.ui.format.rememberFormatter
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.GorulduType
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.asAndroidBitmap

@Composable
fun ShareScreen(viewModel: ShareViewModel, onBack: () -> Unit, onOpenReports: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val formatter = rememberFormatter()
    val layer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()
    val chooserTitle = stringResource(R.string.share_chooser)
    LaunchedEffect(state.shareUri) {
        val uri = state.shareUri ?: return@LaunchedEffect
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = ShareImageStore.PNG_MIME_TYPE
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, chooserTitle))
        } catch (_: ActivityNotFoundException) {
            viewModel.reportNoApp()
        }
        viewModel.shareConsumed()
    }
    Box(Modifier.fillMaxSize()) {
        ScreenColumn(background = GorulduColors.Ink, lightBackground = false, scrollable = false) {
            GorulduNavBar(
                title = stringResource(R.string.share_title),
                backLabel = stringResource(R.string.action_back),
                onBack = onBack,
            )
            when (val content = state.content) {
                ShareContent.Loading -> {
                    Spacer(Modifier.weight(1f))
                    LoadingPanel(stringResource(R.string.story_loading), GorulduColors.Muted)
                    Spacer(Modifier.weight(1f))
                }
                ShareContent.Missing -> {
                    Spacer(Modifier.weight(1f))
                    MessagePanel(
                        title = stringResource(R.string.story_missing_title),
                        text = stringResource(R.string.story_missing_text),
                        titleColor = GorulduColors.Paper,
                        textColor = GorulduColors.Muted,
                        actionLabel = stringResource(R.string.story_missing_action),
                        onAction = onOpenReports,
                    )
                    Spacer(Modifier.weight(1f))
                }
                is ShareContent.Ready -> {
                    val shownName = if (state.hideNames) {
                        maskName(content.saved.report.talker.name, formatter.locale)
                    } else {
                        content.saved.report.talker.name
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(18.dp))
                                .height(GorulduMetrics.ShareCardHeight)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                Modifier
                                    .height(GorulduMetrics.ShareCardHeight)
                                    .fillMaxWidth()
                                    .drawWithContent {
                                        layer.record { this@drawWithContent.drawContent() }
                                        drawLayer(layer)
                                    },
                            ) {
                                ShareArtwork(
                                    saved = content.saved,
                                    card = content.card,
                                    hideNames = state.hideNames,
                                    formatter = formatter,
                                )
                            }
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.share_hide_names),
                            style = GorulduType.BodyStrong,
                            color = GorulduColors.Paper,
                            modifier = Modifier.weight(1f),
                        )
                        GorulduSwitch(state.hideNames, viewModel::setHideNames, stringResource(R.string.share_hide_names))
                    }
                    Text(
                        stringResource(R.string.share_hide_names_hint, content.saved.report.talker.name, shownName),
                        style = GorulduType.Caption,
                        color = GorulduColors.Muted,
                    )
                    Spacer(Modifier.height(10.dp))
                    val capture = { action: (Bitmap) -> Unit ->
                        scope.launch {
                            val bitmap = layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false)
                            action(bitmap)
                        }
                    }
                    GorulduButton(
                        text = stringResource(R.string.share_action_share),
                        onClick = { capture(viewModel::share) },
                        busy = state.working,
                        leading = GorulduIcon.Share,
                    )
                    if (viewModel.canSaveToGallery) {
                        GorulduTextButton(
                            stringResource(R.string.share_action_save),
                            onClick = { capture(viewModel::save) },
                        )
                    }
                }
            }
        }
        NoticePill(
            message = state.notice?.let { noticeText(it) },
            onShown = viewModel::noticeShown,
            modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp),
        )
    }
}

@Composable
private fun noticeText(notice: ShareNotice): String = when (notice) {
    ShareNotice.SAVED -> stringResource(R.string.share_saved)
    ShareNotice.SAVE_FAILED -> stringResource(R.string.share_save_failed)
    ShareNotice.PREPARE_FAILED -> stringResource(R.string.share_failed)
    ShareNotice.NO_APP -> stringResource(R.string.share_no_app)
}

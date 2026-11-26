package technology.mika.goruldu.ui.importchat

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.delay
import technology.mika.goruldu.R
import technology.mika.goruldu.data.AppConfig
import technology.mika.goruldu.data.chat.ImportSource
import technology.mika.goruldu.ui.components.ButtonTone
import technology.mika.goruldu.ui.components.GIcon
import technology.mika.goruldu.ui.components.GorulduButton
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduNavBar
import technology.mika.goruldu.ui.components.GorulduTextButton
import technology.mika.goruldu.ui.components.ScreenColumn
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduType
import technology.mika.goruldu.ui.theme.bodyStyle

private val CHAT_MIME_TYPES = arrayOf("application/zip", "text/plain", "application/octet-stream", "*/*")
private const val STEP_COUNT = 4
private const val STEP_MILLIS = 420L

@Composable
fun ImportScreen(
    viewModel: ImportViewModel,
    onBack: () -> Unit,
    onReportReady: (String) -> Unit,
) {
    val phase by viewModel.phase.collectAsStateWithLifecycle()
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) viewModel.start(ImportSource.Document(uri))
    }
    val openPicker = {
        try {
            picker.launch(CHAT_MIME_TYPES)
        } catch (_: ActivityNotFoundException) {
            viewModel.reportPickerMissing()
        }
    }
    LaunchedEffect(phase) {
        val ready = phase as? ImportPhase.Ready ?: return@LaunchedEffect
        onReportReady(ready.reportId)
    }
    when (val current = phase) {
        ImportPhase.Guide -> ImportGuide(onBack = onBack, onPick = openPicker, onSample = { viewModel.start(ImportSource.Sample) })
        is ImportPhase.Analyzing -> Analyzing(current.title)
        is ImportPhase.Failed -> ImportFailed(
            problem = current.problem,
            fileName = current.fileName,
            onBack = onBack,
            onPick = openPicker,
            onGuide = viewModel::showGuide,
        )
        is ImportPhase.Ready -> Analyzing(stringResource(R.string.default_chat_title))
    }
}

@Composable
private fun ImportGuide(onBack: () -> Unit, onPick: () -> Unit, onSample: () -> Unit) {
    ScreenColumn(background = GorulduColors.Ink, lightBackground = false) {
        GorulduNavBar(
            title = stringResource(R.string.import_title),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        )
        Spacer(Modifier.height(12.dp))
        Step(1, stringResource(R.string.import_step_1))
        Step(2, stringResource(R.string.import_step_2))
        Step(3, stringResource(R.string.import_step_3))
        Spacer(Modifier.height(22.dp))
        Text(stringResource(R.string.import_pick_title), style = GorulduType.BodyStrong, color = GorulduColors.Paper)
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.import_pick_hint), style = GorulduType.Caption, color = GorulduColors.Muted)
        Spacer(Modifier.height(14.dp))
        GorulduButton(
            text = stringResource(R.string.import_pick_title),
            onClick = onPick,
            leading = GorulduIcon.File,
        )
        GorulduTextButton(stringResource(R.string.import_sample), onSample)
        Spacer(Modifier.weight(1f))
        Row(verticalAlignment = Alignment.Top) {
            GIcon(GorulduIcon.Shield, 18.dp, GorulduColors.Lime)
            Text(
                text = stringResource(R.string.import_privacy),
                style = GorulduType.Caption,
                color = GorulduColors.Muted,
                modifier = Modifier.padding(start = 10.dp),
            )
        }
    }
}

@Composable
private fun Step(number: Int, text: String) {
    Row(modifier = Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.Top) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(GorulduColors.Lime),
            contentAlignment = Alignment.Center,
        ) {
            Text(number.toString(), style = bodyStyle(14f, FontWeight.Bold), color = GorulduColors.Ink)
        }
        Text(
            text = markup(text),
            style = GorulduType.Body,
            color = GorulduColors.Paper,
            modifier = Modifier.padding(start = 12.dp, top = 3.dp),
        )
    }
}

@Composable
private fun Analyzing(title: String) {
    var doneSteps by remember { mutableIntStateOf(0) }
    LaunchedEffect(title) {
        doneSteps = 0
        repeat(STEP_COUNT) { index ->
            delay(STEP_MILLIS)
            doneSteps = index + 1
        }
    }
    val steps = listOf(
        R.string.analyzing_step_1,
        R.string.analyzing_step_2,
        R.string.analyzing_step_3,
        R.string.analyzing_step_4,
    )
    ScreenColumn(background = GorulduColors.Ink, lightBackground = false, scrollable = false) {
        Spacer(Modifier.height(28.dp))
        Text(text = title, style = GorulduType.Eyebrow, color = GorulduColors.Lime)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.analyzing_unit_opening), style = GorulduType.ScreenTitle, color = GorulduColors.Paper)
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.analyzing_foot), style = GorulduType.Body, color = GorulduColors.Muted)
        Spacer(Modifier.height(28.dp))
        steps.forEachIndexed { index, label ->
            val reached = index < doneSteps
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GIcon(
                    if (reached) GorulduIcon.Check else GorulduIcon.Clock,
                    18.dp,
                    if (reached) GorulduColors.Lime else GorulduColors.Muted,
                )
                Text(
                    text = stringResource(label),
                    style = GorulduType.BodyStrong,
                    color = if (reached) GorulduColors.Paper else GorulduColors.Muted,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
        }
    }
}

@Composable
private fun ImportFailed(
    problem: ImportProblem,
    fileName: String?,
    onBack: () -> Unit,
    onPick: () -> Unit,
    onGuide: () -> Unit,
) {
    val title = when (problem) {
        ImportProblem.TOO_SHORT -> stringResource(R.string.import_error_too_short_title)
        ImportProblem.TOO_LARGE -> stringResource(R.string.import_error_too_large_title)
        ImportProblem.SAVE_FAILED -> stringResource(R.string.import_error_save_title)
        else -> stringResource(R.string.import_error_title)
    }
    val text = when (problem) {
        ImportProblem.UNRECOGNIZED -> stringResource(R.string.import_error_unrecognized)
        ImportProblem.TOO_SHORT -> stringResource(R.string.import_error_too_short)
        ImportProblem.UNREADABLE -> stringResource(R.string.import_error_unreadable)
        ImportProblem.TOO_LARGE -> stringResource(R.string.import_error_too_large, AppConfig.MAX_IMPORT_MEGABYTES)
        ImportProblem.SAVE_FAILED -> stringResource(R.string.import_error_save)
        ImportProblem.NO_PICKER -> stringResource(R.string.import_picker_missing)
    }
    ScreenColumn(background = GorulduColors.Ink, lightBackground = false) {
        GorulduNavBar(
            title = fileName ?: stringResource(R.string.import_error_unnamed_file),
            backLabel = stringResource(R.string.action_back),
            onBack = onBack,
        )
        Spacer(Modifier.weight(1f))
        Text(title, style = GorulduType.ScreenTitle, color = GorulduColors.Paper)
        Spacer(Modifier.height(10.dp))
        Text(text, style = GorulduType.Body, color = GorulduColors.Muted)
        Spacer(Modifier.weight(1f))
        if (problem != ImportProblem.NO_PICKER) {
            GorulduButton(stringResource(R.string.import_error_retry), onPick)
        }
        GorulduTextButton(stringResource(R.string.import_error_how), onGuide)
    }
}

/** The export steps mark the WhatsApp menu names with b tags. */
private fun markup(source: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    val pattern = Regex("<b>(.*?)</b>")
    for (match in pattern.findAll(source)) {
        append(source.substring(cursor, match.range.first))
        withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = GorulduColors.Paper)) {
            append(match.groupValues[1])
        }
        cursor = match.range.last + 1
    }
    append(source.substring(cursor))
}

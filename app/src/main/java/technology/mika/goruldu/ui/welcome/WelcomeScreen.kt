package technology.mika.goruldu.ui.welcome

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import technology.mika.goruldu.R
import technology.mika.goruldu.ui.components.AutoSizeText
import technology.mika.goruldu.ui.components.Brand
import technology.mika.goruldu.ui.components.ButtonTone
import technology.mika.goruldu.ui.components.GorulduButton
import technology.mika.goruldu.ui.components.GorulduIcon
import technology.mika.goruldu.ui.components.GorulduTextButton
import technology.mika.goruldu.ui.components.ScreenColumn
import technology.mika.goruldu.ui.format.GorulduFormatter
import technology.mika.goruldu.ui.format.rememberFormatter
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.bodyStyle
import technology.mika.goruldu.ui.theme.displayStyle

private const val SAMPLE_SLOW_MINUTES = 554
private const val SAMPLE_NIGHT_HOUR = 2
private const val SAMPLE_TALKER_MESSAGES = 9812

@Composable
fun WelcomeScreen(onUpload: () -> Unit, onOpenReports: () -> Unit) {
    val formatter = rememberFormatter()
    ScreenColumn(background = GorulduColors.Ink, lightBackground = false) {
        SampleFan(formatter)
        Spacer(Modifier.weight(1f))
        Brand()
        Text(
            text = stringResource(R.string.welcome_title),
            style = displayStyle(44f, lineHeight = 0.98f, tracking = -0.045f),
            color = GorulduColors.Paper,
            modifier = Modifier.padding(top = 18.dp),
        )
        Text(
            text = stringResource(R.string.welcome_lead),
            style = bodyStyle(16f, lineHeight = 1.45f),
            color = GorulduColors.Paper.copy(alpha = 0.72f),
            modifier = Modifier.padding(top = 14.dp),
        )
        GorulduButton(
            text = stringResource(R.string.welcome_cta),
            onClick = onUpload,
            tone = ButtonTone.Lime,
            trailing = GorulduIcon.ArrowRight,
            modifier = Modifier.padding(top = 24.dp),
        )
        GorulduTextButton(
            text = stringResource(R.string.welcome_secondary),
            onClick = onOpenReports,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

/** Three sample cards fanned out; decoration only, with made-up numbers. */
@Composable
private fun SampleFan(formatter: GorulduFormatter) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(296.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.TopCenter,
    ) {
        FanCard(
            label = stringResource(R.string.card_slow_replier),
            name = stringResource(R.string.sample_name_slow),
            stat = formatter.duration(SAMPLE_SLOW_MINUTES),
            background = GorulduColors.Pink,
            content = GorulduColors.Ink,
            modifier = Modifier
                .offset(x = (-102).dp, y = 52.dp)
                .graphicsLayer { rotationZ = -12f },
        )
        FanCard(
            label = stringResource(R.string.card_talker),
            name = stringResource(R.string.sample_name_talker),
            stat = formatter.messages(SAMPLE_TALKER_MESSAGES),
            background = GorulduColors.Lime,
            content = GorulduColors.Ink,
            modifier = Modifier
                .offset(x = 102.dp, y = 52.dp)
                .graphicsLayer { rotationZ = 12f },
        )
        FanCard(
            label = stringResource(R.string.card_night_owl),
            name = stringResource(R.string.sample_name_night),
            stat = formatter.hour(SAMPLE_NIGHT_HOUR),
            background = GorulduColors.Blue,
            content = GorulduColors.White,
            modifier = Modifier
                .offset(y = 34.dp)
                .zIndex(1f),
        )
    }
}

@Composable
private fun FanCard(
    label: String,
    name: String,
    stat: String,
    background: Color,
    content: Color,
    modifier: Modifier = Modifier,
) {
    val formatter = rememberFormatter()
    val shape = RoundedCornerShape(GorulduMetrics.CardRadius)
    Column(
        modifier = modifier
            .size(width = 168.dp, height = 224.dp)
            .shadow(elevation = 18.dp, shape = shape, clip = false)
            .clip(shape)
            .background(background)
            .padding(16.dp),
    ) {
        Text(
            text = formatter.upper(label),
            style = bodyStyle(11.5f, FontWeight.Bold, lineHeight = 1.3f, tracking = 0.06f),
            color = content,
            maxLines = 2,
        )
        Spacer(Modifier.weight(1f))
        AutoSizeText(
            text = name,
            style = displayStyle(36f, lineHeight = 0.95f, tracking = -0.04f),
            color = content,
            maxLines = 1,
        )
        Text(
            text = stat,
            style = bodyStyle(15f, FontWeight.Bold, lineHeight = 1.3f),
            color = content,
            maxLines = 1,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

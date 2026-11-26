package technology.mika.goruldu.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import technology.mika.goruldu.R
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.GorulduType

enum class ButtonTone(val background: Color, val content: Color) {
    Lime(GorulduColors.Lime, GorulduColors.Ink),
    Ink(GorulduColors.Ink, GorulduColors.Paper),
    Ghost(GorulduColors.White.copy(alpha = 0.08f), GorulduColors.Paper),
}

private const val PRESSED_SCALE = 0.98f
private const val DISABLED_ALPHA = 0.45f

@Composable
fun GorulduButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tone: ButtonTone = ButtonTone.Lime,
    leading: GorulduIcon? = null,
    trailing: GorulduIcon? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) PRESSED_SCALE else 1f, label = "buttonScale")
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(GorulduMetrics.ButtonHeight)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .clip(RoundedCornerShape(GorulduMetrics.ButtonRadius))
            .background(tone.background)
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                enabled = enabled && !busy,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (busy) {
            Spinner(color = tone.content, size = 20.dp)
            Spacer(Modifier.width(10.dp))
        } else if (leading != null) {
            GIcon(leading, 20.dp, tone.content, strokeWidth = 2.4f)
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = text,
            style = GorulduType.Button,
            color = tone.content,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (trailing != null && !busy) {
            Spacer(Modifier.width(10.dp))
            GIcon(trailing, 20.dp, tone.content, strokeWidth = 2.4f)
        }
    }
}

@Composable
fun GorulduTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = GorulduColors.Paper.copy(alpha = 0.7f),
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GorulduMetrics.TextButtonHeight)
            .clip(RoundedCornerShape(GorulduMetrics.ButtonRadius))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = GorulduType.TextButton,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

/** Square 40 dp icon button. [onDark] picks the translucent fill that suits the screen behind it. */
@Composable
fun GorulduIconButton(
    icon: GorulduIcon,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onDark: Boolean = true,
) {
    val background = if (onDark) GorulduColors.White.copy(alpha = 0.08f) else GorulduColors.Ink.copy(alpha = 0.07f)
    val tint = if (onDark) GorulduColors.Paper else GorulduColors.Ink
    Box(
        modifier = modifier
            .size(GorulduMetrics.IconButtonSize)
            .clip(RoundedCornerShape(GorulduMetrics.IconButtonRadius))
            .background(background)
            .clickable(role = Role.Button, onClickLabel = label, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        GIcon(icon, 20.dp, tint)
    }
}

@Composable
fun GorulduNavBar(
    title: String?,
    modifier: Modifier = Modifier,
    backLabel: String? = null,
    onBack: (() -> Unit)? = null,
    closeLabel: String? = null,
    onClose: (() -> Unit)? = null,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(GorulduMetrics.NavBarHeight),
    ) {
        if (onBack != null && backLabel != null) {
            GorulduIconButton(
                GorulduIcon.ChevronLeft,
                backLabel,
                onBack,
                Modifier.align(Alignment.CenterStart),
            )
        }
        if (title != null) {
            Text(
                text = title,
                style = GorulduType.NavTitle,
                color = GorulduColors.Paper,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(horizontal = GorulduMetrics.IconButtonSize + 12.dp),
            )
        }
        if (onClose != null && closeLabel != null) {
            GorulduIconButton(
                GorulduIcon.Close,
                closeLabel,
                onClose,
                Modifier.align(Alignment.CenterEnd),
            )
        }
    }
}

@Composable
fun Brand(modifier: Modifier = Modifier, onDark: Boolean = true) {
    val markBackground = if (onDark) GorulduColors.Lime else GorulduColors.Ink
    val markContent = if (onDark) GorulduColors.Ink else GorulduColors.Lime
    val nameColor = if (onDark) GorulduColors.Paper else GorulduColors.Ink
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(GorulduMetrics.BrandMarkSize)
                .clip(RoundedCornerShape(GorulduMetrics.BrandMarkRadius))
                .background(markBackground),
            contentAlignment = Alignment.Center,
        ) {
            GIcon(GorulduIcon.Ticks, 18.dp, markContent, strokeWidth = 2.6f)
        }
        Spacer(Modifier.width(9.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = GorulduType.BrandName,
            color = nameColor,
        )
    }
}

/** A ring with a gap that turns; the app's only loading indicator. */
@Composable
fun Spinner(color: Color, size: Dp, modifier: Modifier = Modifier, strokeWidth: Dp = 2.dp) {
    val transition = rememberInfiniteTransition(label = "spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(900, easing = LinearEasing), RepeatMode.Restart),
        label = "spinnerAngle",
    )
    Canvas(modifier.size(size)) {
        val stroke = strokeWidth.toPx()
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 270f,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(this.size.width - stroke, this.size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

@Composable
fun GorulduSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
) {
    val offset by animateFloatAsState(if (checked) 1f else 0f, label = "switchThumb")
    Box(
        modifier = modifier
            .size(width = 50.dp, height = 30.dp)
            .clip(CircleShape)
            .background(if (checked) GorulduColors.Lime else GorulduColors.SwitchOff)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .semantics { contentDescription = label },
    ) {
        Box(
            modifier = Modifier
                .padding(3.dp)
                .graphicsLayer { translationX = offset * 20.dp.toPx() }
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) GorulduColors.Ink else GorulduColors.Paper),
        )
    }
}

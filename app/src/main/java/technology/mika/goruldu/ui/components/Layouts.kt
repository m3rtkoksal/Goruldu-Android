package technology.mika.goruldu.ui.components

import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import technology.mika.goruldu.ui.theme.GorulduColors
import technology.mika.goruldu.ui.theme.GorulduMetrics
import technology.mika.goruldu.ui.theme.bodyStyle
import technology.mika.goruldu.ui.theme.displayStyle

/** Dark status and navigation bar icons on light screens, light icons on dark ones. */
@Composable
fun SystemBarIcons(darkIcons: Boolean) {
    val activity = LocalActivity.current
    val view = LocalView.current
    LifecycleResumeEffect(darkIcons, activity) {
        val window = activity?.window
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = darkIcons
            controller.isAppearanceLightNavigationBars = darkIcons
        }
        onPauseOrDispose {}
    }
}

/**
 * Full-screen page: edge-to-edge background, content kept inside the system bars with the design's
 * 24 dp side padding. The column fills the screen when the content is short and scrolls when it is
 * not, so `Spacer(Modifier.weight(1f))` pushes things to the bottom like `margin-top: auto`.
 */
@Composable
fun ScreenColumn(
    background: Color,
    lightBackground: Boolean,
    modifier: Modifier = Modifier,
    scrollable: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    SystemBarIcons(darkIcons = lightBackground)
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        val padding = Modifier.padding(
            start = GorulduMetrics.ScreenPadding,
            end = GorulduMetrics.ScreenPadding,
            top = GorulduMetrics.ScreenTopGap,
            bottom = GorulduMetrics.ScreenBottomGap,
        )
        if (scrollable) {
            BoxWithConstraints(Modifier.fillMaxSize()) {
                val viewport = maxHeight
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = viewport)
                            .then(padding),
                        content = content,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(padding),
                content = content,
            )
        }
    }
}

/**
 * Lays its content out at the given size and, when the content needs more height than there is,
 * draws it scaled down instead of letting the bottom be cut off. Children must support intrinsic
 * measurement (no lazy lists or BoxWithConstraints inside).
 */
@Composable
fun ScaleToFitColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier.layout { measurable, constraints ->
            val width = constraints.maxWidth
            val height = constraints.maxHeight
            val needed = measurable.minIntrinsicHeight(width)
            if (needed <= height || height <= 0) {
                val placeable = measurable.measure(Constraints.fixed(width, height.coerceAtLeast(0)))
                layout(width, height) { placeable.place(0, 0) }
            } else {
                val scale = height.toFloat() / needed
                val wide = (width / scale).roundToInt()
                val tall = measurable.minIntrinsicHeight(wide).coerceAtLeast((height / scale).roundToInt())
                val fitted = height.toFloat() / tall
                val placeable = measurable.measure(Constraints.fixed((width / fitted).roundToInt(), tall))
                layout(width, height) {
                    placeable.placeWithLayer(0, 0) {
                        scaleX = fitted
                        scaleY = fitted
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                }
            }
        },
        content = content,
    )
}

/** Centered spinner with a line of text: the loading state of a screen. */
@Composable
fun LoadingPanel(text: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Spinner(color = color, size = 28.dp, strokeWidth = 3.dp)
        Spacer(Modifier.height(14.dp))
        Text(
            text = text,
            style = bodyStyle(15f, FontWeight.SemiBold),
            color = color,
            textAlign = TextAlign.Center,
        )
    }
}

/** Title, explanation and one action: the error and missing-data state of a screen. */
@Composable
fun MessagePanel(
    title: String,
    text: String,
    titleColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    actionTone: ButtonTone = ButtonTone.Lime,
    onAction: (() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = title,
            style = displayStyle(28f, lineHeight = 1.05f, tracking = -0.035f),
            color = titleColor,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = text,
            style = bodyStyle(15.5f, lineHeight = 1.45f),
            color = textColor,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 300.dp),
        )
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(20.dp))
            GorulduButton(actionLabel, onAction, tone = actionTone)
        }
    }
}

private const val NOTICE_MILLIS = 3500L

/** Short message pill above the bottom edge that hides itself; used for one-off results and errors. */
@Composable
fun NoticePill(message: String?, onShown: () -> Unit, modifier: Modifier = Modifier, onDark: Boolean = true) {
    if (message == null) return
    LaunchedEffect(message) {
        delay(NOTICE_MILLIS)
        onShown()
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = GorulduMetrics.ScreenPadding),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = bodyStyle(14f, FontWeight.SemiBold, lineHeight = 1.35f),
            color = if (onDark) GorulduColors.Ink else GorulduColors.Paper,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .clip(RoundedCornerShape(18.dp))
                .background(if (onDark) GorulduColors.Paper else GorulduColors.Ink)
                .padding(horizontal = 18.dp, vertical = 12.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

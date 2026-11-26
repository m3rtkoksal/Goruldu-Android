package technology.mika.goruldu.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp

private const val SIZE_STEP = 2f

/**
 * Text that shrinks until it fits: no word is ever broken or clipped and the text takes at most
 * [maxLines] lines. Used for big names such as "Burak" or "+90 532 111 22 33". Below [minFontSize]
 * the text ends with an ellipsis instead of overflowing.
 */
@Composable
fun AutoSizeText(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    maxLines: Int = 2,
    minFontSize: TextUnit = 18.sp,
    fillWidth: Boolean = true,
) {
    val measurer = rememberTextMeasurer()
    var layoutResult by remember { mutableStateOf<TextLayoutResult?>(null) }
    val base = style.copy(color = color)

    Layout(
        modifier = (if (fillWidth) modifier.fillMaxWidth() else modifier)
            .semantics { contentDescription = text }
            .drawBehind { layoutResult?.let { drawText(it) } },
    ) { _, constraints ->
        val result = fit(measurer, text, base, constraints.maxWidth, maxLines, minFontSize.value)
        layoutResult = result
        val width = if (fillWidth && constraints.hasBoundedWidth) constraints.maxWidth else result.size.width
        val layoutWidth = width.coerceIn(constraints.minWidth, constraints.maxWidth)
        val layoutHeight = result.size.height.coerceIn(constraints.minHeight, constraints.maxHeight)
        layout(layoutWidth, layoutHeight) {}
    }
}

private fun fit(
    measurer: TextMeasurer,
    text: String,
    style: TextStyle,
    maxWidth: Int,
    maxLines: Int,
    minSize: Float,
): TextLayoutResult {
    val maxSize = style.fontSize.value
    val words = text.split(' ', '\n', '\t').filter { it.isNotEmpty() }
    val steps = ((maxSize - minSize) / SIZE_STEP).toInt().coerceAtLeast(0)

    fun sizeAt(step: Int): Float = (maxSize - step * SIZE_STEP).coerceAtLeast(minSize)

    fun measure(size: Float): TextLayoutResult = measurer.measure(
        text = text,
        style = style.copy(fontSize = size.sp),
        constraints = Constraints(maxWidth = maxWidth),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )

    fun fits(size: Float): Boolean {
        val sized = style.copy(fontSize = size.sp)
        for (word in words) {
            if (measurer.measure(word, sized, softWrap = false, maxLines = 1).size.width > maxWidth) return false
        }
        val result = measurer.measure(text, sized, constraints = Constraints(maxWidth = maxWidth))
        return result.lineCount <= maxLines
    }

    if (maxWidth == Constraints.Infinity || fits(maxSize)) return measure(maxSize)
    var low = 1
    var high = steps
    var best = steps
    while (low <= high) {
        val middle = (low + high) / 2
        if (fits(sizeAt(middle))) {
            best = middle
            high = middle - 1
        } else {
            low = middle + 1
        }
    }
    return measure(sizeAt(best))
}

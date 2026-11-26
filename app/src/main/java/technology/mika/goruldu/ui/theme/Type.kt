package technology.mika.goruldu.ui.theme

import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import technology.mika.goruldu.R

/** Bricolage Grotesque, used for headlines and big names. */
val DisplayFontFamily = FontFamily(
    Font(R.font.bricolage_grotesque_bold, FontWeight.Bold),
    Font(R.font.bricolage_grotesque_extrabold, FontWeight.ExtraBold),
)

/** Instrument Sans, used for everything else. Its heaviest cut is Bold. */
val BodyFontFamily = FontFamily(
    Font(R.font.instrument_sans_regular, FontWeight.Normal),
    Font(R.font.instrument_sans_medium, FontWeight.Medium),
    Font(R.font.instrument_sans_semibold, FontWeight.SemiBold),
    Font(R.font.instrument_sans_bold, FontWeight.Bold),
)

private val CssLineHeight = LineHeightStyle(
    alignment = LineHeightStyle.Alignment.Center,
    trim = LineHeightStyle.Trim.None,
)

private val NoFontPadding = PlatformTextStyle(includeFontPadding = false)

/** Headline style. Sizes are the design's px values used as sp; line height and tracking are in em. */
fun displayStyle(size: Float, lineHeight: Float = 1f, tracking: Float = -0.04f): TextStyle = TextStyle(
    fontFamily = DisplayFontFamily,
    fontWeight = FontWeight.ExtraBold,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
    letterSpacing = tracking.em,
    lineHeightStyle = CssLineHeight,
    platformStyle = NoFontPadding,
)

/** Body style. Sizes are the design's px values used as sp; line height and tracking are in em. */
fun bodyStyle(
    size: Float,
    weight: FontWeight = FontWeight.Normal,
    lineHeight: Float = 1.4f,
    tracking: Float = 0f,
): TextStyle = TextStyle(
    fontFamily = BodyFontFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.em,
    letterSpacing = tracking.em,
    lineHeightStyle = CssLineHeight,
    platformStyle = NoFontPadding,
)

/** Styles shared by more than one screen. Screen specific sizes are built with the functions above. */
object GorulduType {
    val Button = bodyStyle(17f, FontWeight.Bold, lineHeight = 1.2f, tracking = -0.01f)
    val TextButton = bodyStyle(15f, FontWeight.SemiBold, lineHeight = 1.2f)
    val NavTitle = bodyStyle(17f, FontWeight.Bold, lineHeight = 1.2f)
    val BrandName = displayStyle(20f, lineHeight = 1f, tracking = -0.03f)
    val Eyebrow = bodyStyle(13f, FontWeight.Bold, lineHeight = 1.3f, tracking = 0.07f)
    val Sticker = bodyStyle(13f, FontWeight.Bold, lineHeight = 1.3f, tracking = 0.06f)
    val Callout = bodyStyle(15f, FontWeight.Normal, lineHeight = 1.4f)
    val ScreenTitle = displayStyle(44f, lineHeight = 1f, tracking = -0.045f)
    val Body = bodyStyle(15f, FontWeight.Normal, lineHeight = 1.45f)
    val BodyStrong = bodyStyle(15f, FontWeight.Bold, lineHeight = 1.3f)
    val Caption = bodyStyle(12.5f, FontWeight.Normal, lineHeight = 1.45f)
    val Pill = bodyStyle(15f, FontWeight.Bold, lineHeight = 1.2f)
}

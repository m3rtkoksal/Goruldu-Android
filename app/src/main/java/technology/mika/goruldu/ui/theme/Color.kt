package technology.mika.goruldu.ui.theme

import androidx.compose.ui.graphics.Color

/** Color tokens from the design (`base.css`). Nothing outside the theme declares a color. */
object GorulduColors {
    val Ink = Color(0xFF0B0B0F)
    val Ink2 = Color(0xFF16161D)
    val Ink3 = Color(0xFF23232D)
    val Paper = Color(0xFFF6F2EA)
    val Muted = Color(0xFF9A9AA6)
    val Lime = Color(0xFFC8F751)
    val Pink = Color(0xFFFF4D8D)
    val Blue = Color(0xFF2F5BFF)
    val Orange = Color(0xFFFF7A1A)
    val Violet = Color(0xFF7B3FF2)
    val Navy = Color(0xFF101A4D)
    val Tick = Color(0xFF34B7F1)
    val White = Color(0xFFFFFFFF)
    val Black = Color(0xFF000000)
    val SwitchOff = Color(0xFF3A3A47)
    val Transparent = Color(0x00000000)
}

/** Colors of one story card: background, text, accent and the text drawn on the accent. */
data class StoryPalette(
    val background: Color,
    val foreground: Color,
    val accent: Color,
    val onAccent: Color,
    val lightBackground: Boolean,
)

object StoryPalettes {
    val Ink = StoryPalette(GorulduColors.Ink, GorulduColors.Paper, GorulduColors.Lime, GorulduColors.Ink, false)
    val Violet = StoryPalette(GorulduColors.Violet, GorulduColors.White, GorulduColors.Lime, GorulduColors.Ink, false)
    val Navy = StoryPalette(GorulduColors.Navy, GorulduColors.White, GorulduColors.Lime, GorulduColors.Ink, false)
    val Lime = StoryPalette(GorulduColors.Lime, GorulduColors.Ink, GorulduColors.Ink, GorulduColors.Lime, true)
    val Pink = StoryPalette(GorulduColors.Pink, GorulduColors.Ink, GorulduColors.Ink, GorulduColors.Paper, true)
    val Orange = StoryPalette(GorulduColors.Orange, GorulduColors.Ink, GorulduColors.Ink, GorulduColors.Paper, true)
    val Paper = StoryPalette(GorulduColors.Paper, GorulduColors.Ink, GorulduColors.Ink, GorulduColors.Paper, true)
}

/** The three tile colors that saved reports cycle through on the home screen. */
data class TilePalette(val background: Color, val foreground: Color, val badge: Color, val onBadge: Color)

object TilePalettes {
    private val Lime = TilePalette(GorulduColors.Lime, GorulduColors.Ink, GorulduColors.Ink, GorulduColors.Paper)
    private val Pink = TilePalette(GorulduColors.Pink, GorulduColors.Ink, GorulduColors.Ink, GorulduColors.Paper)
    private val Blue = TilePalette(GorulduColors.Blue, GorulduColors.White, GorulduColors.White, GorulduColors.Ink)
    private val cycle = listOf(Lime, Pink, Blue)

    fun forIndex(index: Int): TilePalette = cycle[index.mod(cycle.size)]
}

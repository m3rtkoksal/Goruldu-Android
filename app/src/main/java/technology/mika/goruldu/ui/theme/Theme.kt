package technology.mika.goruldu.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ColorScheme = darkColorScheme(
    primary = GorulduColors.Lime,
    onPrimary = GorulduColors.Ink,
    secondary = GorulduColors.Pink,
    onSecondary = GorulduColors.Ink,
    background = GorulduColors.Ink,
    onBackground = GorulduColors.Paper,
    surface = GorulduColors.Ink2,
    onSurface = GorulduColors.Paper,
    surfaceVariant = GorulduColors.Ink3,
    onSurfaceVariant = GorulduColors.Muted,
    surfaceContainer = GorulduColors.Ink2,
    surfaceContainerHigh = GorulduColors.Ink2,
    surfaceContainerHighest = GorulduColors.Ink3,
    surfaceContainerLow = GorulduColors.Ink2,
    error = GorulduColors.Pink,
    onError = GorulduColors.Ink,
    outline = GorulduColors.Ink3,
)

private val MaterialTypography = Typography().let { base ->
    base.copy(
        headlineSmall = displayStyle(24f, lineHeight = 1.1f, tracking = -0.03f),
        titleLarge = displayStyle(22f, lineHeight = 1.1f, tracking = -0.03f),
        titleMedium = GorulduType.NavTitle,
        bodyLarge = bodyStyle(16f, lineHeight = 1.45f),
        bodyMedium = GorulduType.Body,
        bodySmall = GorulduType.Caption,
        labelLarge = GorulduType.TextButton,
    )
}

/** Material 3 is only a base for dialogs and sheets; the screens draw their own look. */
@Composable
fun GorulduTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ColorScheme,
        typography = MaterialTypography,
        content = content,
    )
}

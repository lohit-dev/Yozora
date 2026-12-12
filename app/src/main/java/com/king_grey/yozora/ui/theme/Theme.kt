package com.king_grey.yozora.ui.theme

import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleAlpha
import androidx.compose.material3.RippleConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

// Not static: the colours animate on a theme change, and a static local would recompose the whole tree every frame.
val LocalYozoraColors = compositionLocalOf { AppTheme.Black.colors }

/** Short accessor for screens: Yozora.colors.text */
object Yozora {
    val colors: YozoraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalYozoraColors.current
}

private val SoftRipple = RippleAlpha(draggedAlpha = 0.10f, focusedAlpha = 0.10f, hoveredAlpha = 0.06f, pressedAlpha = 0.10f)

/** Maps our roles onto Material 3 so stock components (Scaffold, Switch, Sheet) match the design. */
private fun YozoraColors.toMaterial() = darkColorScheme(
    primary = btn,
    onPrimary = onBtn,
    primaryContainer = surface2,
    onPrimaryContainer = text,
    secondary = text2,
    onSecondary = bg,
    secondaryContainer = surface2,
    onSecondaryContainer = text,
    tertiary = ok,
    onTertiary = bg,
    background = bg,
    onBackground = text,
    surface = bg,
    onSurface = text,
    surfaceVariant = surface2,
    onSurfaceVariant = text2,
    surfaceTint = btn,
    surfaceContainerLowest = bg,
    surfaceContainerLow = surface,
    surfaceContainer = surface,
    surfaceContainerHigh = surface2,
    surfaceContainerHighest = surface2,
    outline = line,
    outlineVariant = line,
    error = err,
    onError = bg,
    inverseSurface = text,
    inverseOnSurface = bg,
    scrim = Color.Black,
)

/** Yozora is dark only: no light scheme and no dynamic colour. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun YozoraTheme(
    theme: AppTheme = AppTheme.Black,
    content: @Composable () -> Unit,
) {
    val colors = theme.colors.animated()
    CompositionLocalProvider(LocalYozoraColors provides colors) {
        MaterialExpressiveTheme(
            colorScheme = colors.toMaterial(),
            typography = YozoraTypography,
            motionScheme = MotionScheme.expressive(),
        ) {
            // One ripple for every tappable: the text colour at a soft strength, so it reads on all five themes.
            CompositionLocalProvider(
                LocalRippleConfiguration provides RippleConfiguration(color = colors.text, rippleAlpha = SoftRipple),
                content = content,
            )
        }
    }
}

package com.king_grey.yozora.ui.theme


import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollFactory
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.foundation.LocalIndication
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.king_grey.yozora.ui.components.RubberBandOverscrollFactory

// Not static: the colours animate on a theme change, and a static local would recompose the whole tree every frame.
val LocalYozoraColors = compositionLocalOf { AppTheme.Black.colors }

/** The font picked in Settings, for the few styles (numbers) that are not part of the Material type scale. */
val LocalAppFont = staticCompositionLocalOf { AppFont.System }

/** "Reduce motion" from Settings. */
val LocalReduceMotion = staticCompositionLocalOf { false }

/** Short accessor for screens: Yozora.colors.text */
object Yozora {
    val colors: YozoraColors
        @Composable
        @ReadOnlyComposable
        get() = LocalYozoraColors.current
}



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
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun YozoraTheme(
    theme: AppTheme = AppTheme.Black,
    font: AppFont = AppFont.System,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colors = theme.colors.animated()
    CompositionLocalProvider(LocalYozoraColors provides colors, LocalAppFont provides font, LocalReduceMotion provides reduceMotion) {
        MaterialExpressiveTheme(
            colorScheme = colors.toMaterial(),
            typography = remember(font) { yozoraTypography(font.family) },
            motionScheme = MotionScheme.expressive(),
        ) {
            // No ripple anywhere. Material's own components get none, and everything tappable through
            // foundation gets the soft wash instead.
            CompositionLocalProvider(
                LocalRippleConfiguration provides null,
                LocalIndication provides remember(colors.text) { SoftPress(colors.text) },
                // Every list, pager and scroll view stretches and springs back the same way.
                LocalOverscrollFactory provides RubberBandOverscrollFactory,
                content = content,
            )
        }
    }
}

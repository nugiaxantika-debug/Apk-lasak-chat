package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

private val LasakDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = PureWhite,
    primaryContainer = CrimsonDark,
    onPrimaryContainer = PureWhite,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedSlate,
    onSecondaryContainer = SoftWhite,
    tertiary = GoldPremium,
    onTertiary = ObsidianBlack,
    background = ObsidianBlack,
    onBackground = SoftWhite,
    surface = CarbonSurface,
    onSurface = SoftWhite,
    surfaceVariant = GraphiteCard,
    onSurfaceVariant = MutedSilver,
    outline = SubtleBorder,
    outlineVariant = ElevatedSlate,
    error = RoseDanger,
    onError = ObsidianBlack
)

val LasakShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun LasakChatTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = false
                    isAppearanceLightNavigationBars = false
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = LasakDarkColorScheme,
        typography = LasakTypography,
        shapes = LasakShapes,
        content = content
    )
}

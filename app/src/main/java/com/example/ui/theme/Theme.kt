package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val OmniLinkDarkColorScheme = darkColorScheme(
    primary = CrimsonPrimary,
    onPrimary = PureWhite,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = PureWhite,
    secondary = PureWhite,
    onSecondary = ObsidianBlack,
    secondaryContainer = ElevatedCarbon,
    onSecondaryContainer = CrispWhite,
    tertiary = CrimsonBright,
    onTertiary = PureWhite,
    background = ObsidianBlack,
    onBackground = PureWhite,
    surface = VoidSurface,
    onSurface = PureWhite,
    surfaceVariant = ElevatedCarbon,
    onSurfaceVariant = MistGray,
    surfaceContainerLow = VoidSurface,
    surfaceContainer = ElevatedCarbon,
    surfaceContainerHigh = HighCarbon,
    outline = CarbonOutline,
    outlineVariant = MutedZinc,
    error = CrimsonBright,
    onError = PureWhite,
    errorContainer = CrimsonContainer,
    onErrorContainer = PureWhite
)

val OmniLinkShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun OmniLinkTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OmniLinkDarkColorScheme,
        typography = OmniLinkTypography,
        shapes = OmniLinkShapes,
        content = content
    )
}

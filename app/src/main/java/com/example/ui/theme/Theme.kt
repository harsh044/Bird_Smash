package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BirdSmashColorScheme = lightColorScheme(
    primary = SkyBluePrimary,
    onPrimary = SoftWhite,
    primaryContainer = SkyBlueLight,
    onPrimaryContainer = InkBrown,
    secondary = MeadowGreen,
    onSecondary = SoftWhite,
    secondaryContainer = ParchmentWarm,
    onSecondaryContainer = InkBrown,
    tertiary = SunsetOrange,
    onTertiary = SoftWhite,
    background = SkyBlueLight,
    onBackground = InkBrown,
    surface = ParchmentCream,
    onSurface = InkBrown,
    surfaceVariant = ParchmentWarm,
    onSurfaceVariant = WoodBrownDark,
    outline = WoodBrown,
    error = DangerRed,
    onError = SoftWhite,
)

private val BirdSmashShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun BirdSmashTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = BirdSmashColorScheme,
        typography = Typography,
        shapes = BirdSmashShapes,
        content = content,
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val HimalDarkColorScheme = darkColorScheme(
    primary = MarigoldAmber,
    onPrimary = ObsidianVoid,
    primaryContainer = MarigoldDark,
    onPrimaryContainer = ChalkWhite,
    secondary = AlpineTeal,
    onSecondary = ObsidianVoid,
    secondaryContainer = AlpineTealDark,
    onSecondaryContainer = ChalkWhite,
    tertiary = SandstoneWarm,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = ChalkWhite,
    surface = SlateCockpit,
    onSurface = ChalkWhite,
    surfaceVariant = SteelPanel,
    onSurfaceVariant = MistGray,
    outline = BorderHairline,
    outlineVariant = SteelHighlight,
    error = RhododendronCrimson,
    onError = ChalkWhite
)

val HimalShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun HimalDriveTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HimalDarkColorScheme,
        typography = HimalTypography,
        shapes = HimalShapes,
        content = content
    )
}

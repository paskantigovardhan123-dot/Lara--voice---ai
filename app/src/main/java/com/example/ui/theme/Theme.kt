package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val VermilionContainer = Color(0xFF2A140C)
private val AmberContainer = Color(0xFF261E0D)

private val LaraColorScheme = darkColorScheme(
    primary = SignalVermilion,
    onPrimary = Alabaster,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = VermilionSoft,
    secondary = TungstenAmber,
    onSecondary = VoidBlack,
    secondaryContainer = AmberContainer,
    onSecondaryContainer = TungstenAmber,
    tertiary = PhosphorMint,
    onTertiary = VoidBlack,
    background = ObsidianBase,
    onBackground = Alabaster,
    surface = CarbonSurface,
    onSurface = Alabaster,
    surfaceVariant = GraphiteElevated,
    onSurfaceVariant = Pewter,
    surfaceContainerLowest = VoidBlack,
    surfaceContainerLow = ObsidianBase,
    surfaceContainer = GraphiteCard,
    surfaceContainerHigh = GraphiteElevated,
    surfaceContainerHighest = HairlineSubtle,
    outline = HairlineBorder,
    outlineVariant = HairlineSubtle,
    error = InstrumentRed,
    onError = Alabaster,
)

private val LaraShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun LaraTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = LaraColorScheme,
        typography = LaraTypography,
        shapes = LaraShapes,
        content = content,
    )
}

package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val MidoVrColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = VoidNavy,
    primaryContainer = TacticalSurfaceHigh,
    onPrimaryContainer = PulseCyan,
    secondary = NeonAzure,
    onSecondary = TextPrimary,
    secondaryContainer = TacticalSurfaceElevated,
    onSecondaryContainer = BrightSkyBlue,
    tertiary = EmeraldHeal,
    onTertiary = VoidNavy,
    error = CrimsonAlert,
    onError = TextPrimary,
    background = VoidNavy,
    onBackground = TextPrimary,
    surface = DeepNavy,
    onSurface = TextPrimary,
    surfaceVariant = TacticalSurface,
    onSurfaceVariant = TextSecondary,
    outline = OutlineCyber,
    outlineVariant = TacticalSurfaceElevated
)

val MidoVrShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun MidoVrTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = MidoVrColorScheme,
        typography = MidoVrTypography,
        shapes = MidoVrShapes,
        content = content
    )
}

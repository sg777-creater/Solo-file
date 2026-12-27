package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ShadowVaultColorScheme = darkColorScheme(
    primary = ElectricCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = CyanContainer,
    onPrimaryContainer = CyanBright,
    secondary = ShadowViolet,
    onSecondary = HoloWhite,
    secondaryContainer = VioletContainer,
    onSecondaryContainer = HoloWhite,
    tertiary = RankSGold,
    onTertiary = ObsidianVoid,
    background = ObsidianVoid,
    onBackground = HoloWhite,
    surface = MidnightVault,
    onSurface = HoloWhite,
    surfaceVariant = SlateGlass,
    onSurfaceVariant = HoloSilver,
    outline = HairlineGlow,
    outlineVariant = ElevatedHolo,
    error = SystemDanger,
    onError = ObsidianVoid,
    errorContainer = SystemDangerContainer,
    onErrorContainer = HoloWhite,
)

val ShadowShapes = Shapes(
    small = RoundedCornerShape(6.dp),
    medium = RoundedCornerShape(10.dp),
    large = RoundedCornerShape(14.dp),
    extraLarge = RoundedCornerShape(18.dp),
)

@Composable
fun ShadowVaultTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = ShadowVaultColorScheme,
        typography = ShadowTypography,
        shapes = ShadowShapes,
        content = content,
    )
}

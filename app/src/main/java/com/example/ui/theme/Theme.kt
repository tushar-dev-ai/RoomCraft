package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightColors = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = CrispIvory,
    primaryContainer = TerracottaSoft,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = SageSecondary,
    onSecondary = CrispIvory,
    secondaryContainer = SageSoft,
    onSecondaryContainer = OnSageContainer,
    tertiary = OchreTertiary,
    onTertiary = CrispIvory,
    tertiaryContainer = OchreSoft,
    onTertiaryContainer = OnOchreContainer,
    background = WarmAlabaster,
    onBackground = WalnutInk,
    surface = WarmAlabaster,
    onSurface = WalnutInk,
    surfaceVariant = SoftStone,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLowest = CrispIvory,
    surfaceContainerLow = ColorTokens.SurfaceLowLight,
    surfaceContainer = SoftStone,
    surfaceContainerHigh = TravertineSurface,
    surfaceContainerHighest = WarmDivider,
    outline = MutedTaupe,
    outlineVariant = WarmDivider,
    error = ErrorBrick,
    onError = CrispIvory,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ColorTokens.OnErrorLight,
)

private val DarkColors = darkColorScheme(
    primary = TerracottaGlow,
    onPrimary = DarkEspressoBg,
    primaryContainer = TerracottaContainerDark,
    onPrimaryContainer = TerracottaSoft,
    secondary = SageGlow,
    onSecondary = DarkEspressoBg,
    secondaryContainer = SageContainerDark,
    onSecondaryContainer = SageSoft,
    tertiary = OchreGlow,
    onTertiary = DarkEspressoBg,
    tertiaryContainer = OchreContainerDark,
    onTertiaryContainer = OchreSoft,
    background = DarkEspressoBg,
    onBackground = BoneInk,
    surface = DarkEspressoBg,
    onSurface = BoneInk,
    surfaceVariant = DarkVariant,
    onSurfaceVariant = WarmSandText,
    surfaceContainerLowest = ColorTokens.SurfaceLowestDark,
    surfaceContainerLow = DarkCharcoalSurface,
    surfaceContainer = DarkElevated,
    surfaceContainerHigh = DarkVariant,
    surfaceContainerHighest = DarkDivider,
    outline = WarmSandText,
    outlineVariant = DarkDivider,
    error = ErrorGlow,
    onError = DarkEspressoBg,
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorContainerLight,
)

private object ColorTokens {
    val SurfaceLowLight = androidx.compose.ui.graphics.Color(0xFFFAF8F4)
    val OnErrorLight = androidx.compose.ui.graphics.Color(0xFF470D08)
    val SurfaceLowestDark = androidx.compose.ui.graphics.Color(0xFF0E0C0B)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun RoomCraftTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}

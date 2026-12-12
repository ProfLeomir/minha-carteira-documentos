package com.leomir.minhacarteira.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val WalletLightColorScheme = lightColorScheme(
    primary = GovBluePrimary,
    onPrimary = Color.White,
    primaryContainer = GovBlueLight,
    onPrimaryContainer = GovBlueDark,
    secondary = GovGreen,
    onSecondary = Color.White,
    secondaryContainer = GovGreenContainer,
    onSecondaryContainer = GovGreenDark,
    tertiary = GovYellow,
    onTertiary = GovBlueDark,
    tertiaryContainer = GovYellowContainer,
    onTertiaryContainer = GovBlueDark,
    error = GovRed,
    onError = Color.White,
    errorContainer = GovRedContainer,
    onErrorContainer = Color(0xFF7A0D00),
    background = WalletBackground,
    onBackground = TextPrimary,
    surface = WalletSurface,
    onSurface = TextPrimary,
    surfaceVariant = WalletSurfaceVariant,
    onSurfaceVariant = TextSecondary,
    outline = WalletBorder,
    outlineVariant = Color(0xFFE2E8F0)
)

@Composable
fun MinhaCarteiraTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = WalletLightColorScheme,
        typography = WalletTypography,
        content = content
    )
}

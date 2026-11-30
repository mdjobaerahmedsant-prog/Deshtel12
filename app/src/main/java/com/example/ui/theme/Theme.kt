package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DeshTelLightColorScheme = lightColorScheme(
    primary = VermilionPrimary,
    onPrimary = Color.White,
    primaryContainer = SoftPeachContainer,
    onPrimaryContainer = CrimsonDeep,
    secondary = AmberGold,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFFF0D9),
    onSecondaryContainer = Color(0xFF5A3200),
    tertiary = EmeraldSuccess,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldSoftBg,
    onTertiaryContainer = Color(0xFF084B2A),
    background = WarmIvoryBackground,
    onBackground = WarmInk,
    surface = PureWhiteSurface,
    onSurface = WarmInk,
    surfaceVariant = SoftRoseVariant,
    onSurfaceVariant = WarmMutedInk,
    outline = WarmOutline,
    error = ErrorRed,
    onError = Color.White
)

private val DeshTelDarkColorScheme = darkColorScheme(
    primary = DarkCoralPrimary,
    onPrimary = Color(0xFF3E0803),
    primaryContainer = DarkCoralContainer,
    onPrimaryContainer = Color(0xFFFFDAD3),
    secondary = AmberBright,
    onSecondary = Color(0xFF3E2200),
    secondaryContainer = Color(0xFF4D2E05),
    onSecondaryContainer = Color(0xFFFFDFB5),
    tertiary = Color(0xFF4ADE80),
    onTertiary = Color(0xFF05331B),
    tertiaryContainer = Color(0xFF0D4428),
    onTertiaryContainer = Color(0xFFBDF7D4),
    background = DarkEspressoBackground,
    onBackground = DarkWarmText,
    surface = DarkSurfaceCard,
    onSurface = DarkWarmText,
    surfaceVariant = DarkSurfaceElevated,
    onSurfaceVariant = DarkMutedText,
    outline = DarkOutline,
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF4A0A0A)
)

val DeshTelShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Composable
fun DeshTelTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DeshTelDarkColorScheme else DeshTelLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = DeshTelTypography,
        shapes = DeshTelShapes,
        content = content
    )
}

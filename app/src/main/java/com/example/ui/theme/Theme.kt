package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val NovaDarkColorScheme = darkColorScheme(
    primary = NovaPurple,
    onPrimary = Color.White,
    primaryContainer = NovaPurpleDeep,
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = NovaBlue,
    onSecondary = Color.White,
    secondaryContainer = NovaBlueDeep,
    onSecondaryContainer = Color(0xFFDBEAFE),
    tertiary = NovaCyan,
    onTertiary = NovaVoidBlack,
    tertiaryContainer = Color(0xFF0E2A47),
    onTertiaryContainer = Color(0xFFBAE6FD),
    background = NovaVoidBlack,
    onBackground = NovaTextPrimary,
    surface = NovaSurface,
    onSurface = NovaTextPrimary,
    surfaceVariant = NovaSurfaceElevated,
    onSurfaceVariant = NovaTextSecondary,
    outline = NovaBorder,
    outlineVariant = Color(0xFF1F1E3A),
    error = NovaError,
    onError = Color.White,
    errorContainer = NovaErrorContainer,
    onErrorContainer = Color(0xFFFFE4E6),
    surfaceContainerLowest = NovaVoidBlack,
    surfaceContainerLow = NovaObsidian,
    surfaceContainer = NovaSurface,
    surfaceContainerHigh = NovaSurfaceElevated,
    surfaceContainerHighest = NovaSurfaceHighlight,
)

val NovaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

val NovaBrandGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(NovaPurple, NovaIndigo, NovaBlue),
    )

val NovaSoftGlowGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(
            NovaPurple.copy(alpha = 0.35f),
            NovaIndigo.copy(alpha = 0.25f),
            NovaBlue.copy(alpha = 0.35f),
        ),
    )

val NovaUserBubbleGradient: Brush
    get() = Brush.linearGradient(
        colors = listOf(
            Color(0xFF281D4D),
            Color(0xFF1B2147),
        ),
    )

val NovaBackgroundGradient: Brush
    get() = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF090716),
            NovaVoidBlack,
            Color(0xFF050712),
        ),
    )

@Composable
fun NovaTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = NovaDarkColorScheme,
        typography = NovaTypography,
        shapes = NovaShapes,
        content = content,
    )
}

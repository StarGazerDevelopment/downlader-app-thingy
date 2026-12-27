package com.stargazer.silo.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val SiloColorScheme = darkColorScheme(
    primary = Pure,
    onPrimary = Ink,
    primaryContainer = SurfaceHigher,
    onPrimaryContainer = TextPrimary,
    secondary = Grey,
    onSecondary = Ink,
    secondaryContainer = SurfaceHigh,
    onSecondaryContainer = TextPrimary,
    tertiary = TextSecondary,
    onTertiary = Ink,
    background = Background,
    onBackground = TextPrimary,
    surface = Surface,
    onSurface = TextPrimary,
    surfaceVariant = SurfaceHigh,
    onSurfaceVariant = TextSecondary,
    surfaceContainer = Surface,
    surfaceContainerHigh = SurfaceHigh,
    surfaceContainerHighest = SurfaceHigher,
    outline = Outline,
    outlineVariant = OutlineSoft,
    error = ErrorRed,
    onError = OnErrorBlack,
    scrim = Color(0xCC000000),
)

@Composable
fun SiloTheme(
    @Suppress("UNUSED_PARAMETER") darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    // The app is intentionally always-dark: black / grey / white only.
    MaterialTheme(
        colorScheme = SiloColorScheme,
        typography = SiloTypography,
        shapes = SiloShapes,
        content = content,
    )
}

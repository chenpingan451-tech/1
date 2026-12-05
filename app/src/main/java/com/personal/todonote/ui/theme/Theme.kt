package com.personal.todonote.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AppBackground = Color(0xFFF4F6F9)
val CardSurface = Color(0xFFFFFFFF)
val PrimaryBlue = Color(0xFF2563EB)
val PrimaryBlueSoft = Color(0xFFEFF6FF)
val TextPrimary = Color(0xFF111827)
val TextSecondary = Color(0xFF6B7280)
val DividerLight = Color(0xFFE5E7EB)
val AccentGreen = Color(0xFF10B981)
val AccentGreenSoft = Color(0xFFECFDF5)
val AccentAmber = Color(0xFFF59E0B)
val AccentAmberSoft = Color(0xFFFFFBEB)
val AccentRed = Color(0xFFEF4444)

private val LightColors = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = Color.White,
    primaryContainer = PrimaryBlueSoft,
    onPrimaryContainer = PrimaryBlue,
    secondary = AccentGreen,
    background = AppBackground,
    onBackground = TextPrimary,
    surface = CardSurface,
    onSurface = TextPrimary,
    surfaceVariant = Color(0xFFF3F4F6),
    onSurfaceVariant = TextSecondary,
    outline = DividerLight
)

@Composable
fun TodoNoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightColors,
        content = content
    )
}

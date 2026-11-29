package com.diarytasks.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF3F6B5E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD7E8E0),
    onPrimaryContainer = Color(0xFF1E3A32),
    secondary = Color(0xFF8C6D4F),
    secondaryContainer = Color(0xFFF0E3D4),
    background = Color(0xFFFAF9F7),
    surface = Color(0xFFFAF9F7),
    surfaceVariant = Color(0xFFECEAE5),
    error = Color(0xFFB3261E)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA7CCC0),
    onPrimary = Color(0xFF12312A),
    primaryContainer = Color(0xFF2E4A42),
    onPrimaryContainer = Color(0xFFD7E8E0),
    secondary = Color(0xFFD8BFA6),
    secondaryContainer = Color(0xFF4A3A2A),
    background = Color(0xFF191B1A),
    surface = Color(0xFF191B1A),
    surfaceVariant = Color(0xFF2A2D2B)
)

@Composable
fun DiaryTasksTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}

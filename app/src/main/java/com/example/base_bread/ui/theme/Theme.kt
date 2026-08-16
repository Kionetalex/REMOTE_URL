package com.example.base_bread.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = BreadPrimaryContainer,
    onPrimary = BreadOnPrimaryContainer,
    secondary = BreadSecondaryContainer,
    onSecondary = BreadOnSecondaryContainer,
    background = Color(0xFF1A120A),
    onBackground = Color(0xFFF1DFCF),
    surface = Color(0xFF1A120A),
    onSurface = Color(0xFFF1DFCF),
    surfaceVariant = Color(0xFF4A3B2D),
    onSurfaceVariant = Color(0xFFD5C4B5),
    error = BreadError,
    onError = BreadOnError
)

private val LightColorScheme = lightColorScheme(
    primary = BreadPrimary,
    onPrimary = BreadOnPrimary,
    primaryContainer = BreadPrimaryContainer,
    onPrimaryContainer = BreadOnPrimaryContainer,
    secondary = BreadSecondary,
    onSecondary = BreadOnSecondary,
    secondaryContainer = BreadSecondaryContainer,
    onSecondaryContainer = BreadOnSecondaryContainer,
    background = BreadBackground,
    onBackground = BreadOnBackground,
    surface = BreadSurface,
    onSurface = BreadOnSurface,
    surfaceVariant = BreadSurfaceVariant,
    onSurfaceVariant = BreadOnSurfaceVariant,
    error = BreadError,
    onError = BreadOnError
)

@Composable
fun Base_BreadTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
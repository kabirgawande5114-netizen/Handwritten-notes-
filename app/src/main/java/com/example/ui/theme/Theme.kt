package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = SleekPrimaryDark,
    onPrimary = SleekOnPrimaryDark,
    primaryContainer = SleekPrimaryContainerDark,
    onPrimaryContainer = SleekOnPrimaryContainerDark,
    secondary = SleekSecondaryDark,
    onSecondary = SleekOnSecondaryDark,
    secondaryContainer = SleekSecondaryContainerDark,
    onSecondaryContainer = SleekOnSecondaryContainerDark,
    tertiary = SleekTertiaryDark,
    onTertiary = SleekOnTertiaryDark,
    tertiaryContainer = SleekTertiaryContainerDark,
    onTertiaryContainer = SleekOnTertiaryContainerDark,
    background = SleekBackgroundDark,
    surface = SleekSurfaceDark,
    onBackground = SleekOnSurfaceDark,
    onSurface = SleekOnSurfaceDark,
    surfaceVariant = SleekSurfaceVariantDark,
    onSurfaceVariant = SleekOnSurfaceVariantDark,
    outline = SleekOutlineDark,
    outlineVariant = SleekOutlineVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = SleekPrimaryLight,
    onPrimary = SleekOnPrimaryLight,
    primaryContainer = SleekPrimaryContainerLight,
    onPrimaryContainer = SleekOnPrimaryContainerLight,
    secondary = SleekSecondaryLight,
    onSecondary = SleekOnSecondaryLight,
    secondaryContainer = SleekSecondaryContainerLight,
    onSecondaryContainer = SleekOnSecondaryContainerLight,
    tertiary = SleekTertiaryLight,
    onTertiary = SleekOnTertiaryLight,
    tertiaryContainer = SleekTertiaryContainerLight,
    onTertiaryContainer = SleekOnTertiaryContainerLight,
    background = SleekBackgroundLight,
    surface = SleekSurfaceLight,
    onBackground = SleekOnSurfaceLight,
    onSurface = SleekOnSurfaceLight,
    surfaceVariant = SleekSurfaceVariantLight,
    onSurfaceVariant = SleekOnSurfaceVariantLight,
    outline = SleekOutlineLight,
    outlineVariant = SleekOutlineVariantLight
)

@Composable
fun HandwrittenNotesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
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

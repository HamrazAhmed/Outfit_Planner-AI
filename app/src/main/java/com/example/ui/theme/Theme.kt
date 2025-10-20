package com.example.ui.theme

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
    primary = GoldLight,
    onPrimary = EspressoDark,
    primaryContainer = GoldDark,
    onPrimaryContainer = GoldLight,
    secondary = GoldPrimary,
    onSecondary = EspressoDark,
    tertiary = OliveAccent,
    background = EspressoDark,
    onBackground = LightText,
    surface = EspressoSurface,
    onSurface = LightText,
    surfaceVariant = EspressoSurfaceVariant,
    onSurfaceVariant = LightMutedText,
    error = Color(0xFFCF6679)
)

private val LightColorScheme = lightColorScheme(
    primary = GoldDark,
    onPrimary = Color.White,
    primaryContainer = GoldLight,
    onPrimaryContainer = EspressoDark,
    secondary = GoldPrimary,
    onSecondary = Color.White,
    tertiary = OliveAccent,
    background = CreamBackground,
    onBackground = DarkText,
    surface = WarmSurface,
    onSurface = DarkText,
    surfaceVariant = WarmSurfaceVariant,
    onSurfaceVariant = MutedText,
    error = TerracottaAccent
)

@Composable
fun OutfitPlannerTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Keep tailored brand palette for editorial feel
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

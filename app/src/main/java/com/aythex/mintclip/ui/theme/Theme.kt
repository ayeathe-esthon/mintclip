package com.aythex.mintclip.ui.theme

import android.os.Build
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = MintPrimary,
    onPrimary = MintBackground,
    primaryContainer = Color(0xFF214C3D),
    onPrimaryContainer = MintAccent,
    secondary = MintAccent,
    onSecondary = MintBackground,
    tertiary = MintAccent,
    onTertiary = MintBackground,
    background = MintBackground,
    onBackground = MintText,
    surface = MintSurface,
    onSurface = MintText,
    surfaceVariant = MintSurfaceVariant,
    onSurfaceVariant = MintMutedText,
    outline = MintOutline,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF5A2526),
    onErrorContainer = Color(0xFFFFDAD6)
)

private val LightColorScheme = lightColorScheme(
    primary = MintPrimary,
    onPrimary = Color.White,
    secondary = MintPrimary,
    onSecondary = MintBackground,
    tertiary = MintAccent
)

@Composable
fun MintClipTheme(
    darkTheme: Boolean = true,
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
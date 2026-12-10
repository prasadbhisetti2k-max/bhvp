package com.example.studyplanner.ui

import android.content.Context
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

val THEME_NAMES = listOf("AMOLED Black", "Nordic Slate", "Warm Sepia", "Material You", "High-Contrast Day")

fun schemeFor(index: Int, ctx: Context, dark: Boolean): ColorScheme = when (index) {
    0 -> darkColorScheme(
        background = Color.Black, surface = Color.Black, surfaceVariant = Color(0xFF161616),
        onBackground = Color(0xFFE6E6E6), onSurface = Color(0xFFE6E6E6), onSurfaceVariant = Color(0xFFB0B0B0),
        primary = Color(0xFFFFC107), secondary = Color(0xFF26C6DA), onPrimary = Color.Black)
    1 -> darkColorScheme(
        background = Color(0xFF2E3440), surface = Color(0xFF2E3440), surfaceVariant = Color(0xFF3B4252),
        onBackground = Color(0xFFECEFF4), onSurface = Color(0xFFECEFF4), onSurfaceVariant = Color(0xFFD8DEE9),
        primary = Color(0xFF88C0D0), secondary = Color(0xFFA3BE8C), onPrimary = Color(0xFF2E3440))
    2 -> lightColorScheme(
        background = Color(0xFFF4ECD8), surface = Color(0xFFF4ECD8), surfaceVariant = Color(0xFFE8DCC0),
        onBackground = Color(0xFF3E2C1C), onSurface = Color(0xFF3E2C1C), onSurfaceVariant = Color(0xFF6B5441),
        primary = Color(0xFF8B5E3C), secondary = Color(0xFF6B7F4E), onPrimary = Color.White)
    3 -> if (Build.VERSION.SDK_INT >= 31)
        (if (dark) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx))
    else (if (dark) darkColorScheme() else lightColorScheme())
    else -> lightColorScheme(
        background = Color.White, surface = Color.White, surfaceVariant = Color(0xFFE9EDF3),
        onBackground = Color(0xFF1B2330), onSurface = Color(0xFF1B2330), onSurfaceVariant = Color(0xFF3A4556),
        primary = Color(0xFF0B57D0), secondary = Color(0xFF006D3B), onPrimary = Color.White)
}

@Composable
fun AppTheme(index: Int, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = schemeFor(index, LocalContext.current, isSystemInDarkTheme()), content = content)
}

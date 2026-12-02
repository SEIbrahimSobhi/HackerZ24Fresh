package com.example.hackerz24.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

// HackerZ24 brand
private val HZ = darkColorScheme(primary = Color(0xFFF97316), secondary = Color(0xFFFB923C), background = Color(0xFF0D0F12), surface = Color(0xFF161A20))
private val HZLight = lightColorScheme(primary = Color(0xFFEA580C))
// ChromeSkin palette (Google Chrome look)
private val ChromeDark = darkColorScheme(primary = Color(0xFF8AB4F8), background = Color(0xFF202124), surface = Color(0xFF292A2D), onSurface = Color(0xFFE8EAED), surfaceVariant = Color(0xFF3C4043))
private val ChromeLight = lightColorScheme(primary = Color(0xFF1A73E8), background = Color(0xFFFFFFFF), surface = Color(0xFFF1F3F4), onSurface = Color(0xFF202124), surfaceVariant = Color(0xFFE8EAED))

@Composable
fun HackerZ24Theme(chromeSkin: Boolean = false, darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    val scheme = when {
        chromeSkin && darkTheme -> ChromeDark
        chromeSkin -> ChromeLight
        !chromeSkin && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && darkTheme -> dynamicDarkColorScheme(ctx)
        !chromeSkin && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> dynamicLightColorScheme(ctx)
        !chromeSkin && darkTheme -> HZ
        else -> HZLight
    }
    val shapes = if (chromeSkin) Shapes(small = RoundedCornerShape(8.dp), medium = RoundedCornerShape(12.dp), large = RoundedCornerShape(16.dp)) else Shapes()
    val view = LocalView.current
    if (!view.isInEditMode) SideEffect { val w = (view.context as Activity).window; WindowCompat.getInsetsController(w, view).isAppearanceLightStatusBars = !darkTheme }
    MaterialTheme(colorScheme = scheme, typography = Typography(), shapes = shapes, content = content)
}

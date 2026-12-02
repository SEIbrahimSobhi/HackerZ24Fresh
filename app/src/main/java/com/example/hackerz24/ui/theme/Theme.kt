package com.example.hackerz24.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val HackerDark = darkColorScheme(
    primary = Color(0xFF39FFB0),
    onPrimary = Color(0xFF002014),
    primaryContainer = Color(0xFF0B3B2B),
    onPrimaryContainer = Color(0xFFB8FFDD),
    secondary = Color(0xFF7DD3FC),
    onSecondary = Color(0xFF04212F),
    secondaryContainer = Color(0xFF123447),
    onSecondaryContainer = Color(0xFFC8EEFF),
    tertiary = Color(0xFFFFC857),
    onTertiary = Color(0xFF2C1D00),
    background = Color(0xFF080C10),
    onBackground = Color(0xFFE5ECEF),
    surface = Color(0xFF0F151B),
    onSurface = Color(0xFFE5ECEF),
    surfaceVariant = Color(0xFF1A232C),
    onSurfaceVariant = Color(0xFFA9B8C3),
    outline = Color(0xFF3A4A57),
    outlineVariant = Color(0xFF24313B),
    error = Color(0xFFFF7A7A),
    onError = Color(0xFF360000),
    errorContainer = Color(0xFF4D1414),
    onErrorContainer = Color(0xFFFFD9D9),
    inverseSurface = Color(0xFFE5ECEF),
    inverseOnSurface = Color(0xFF0F151B)
)

private val ChromeLight = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF5F6368),
    onSecondary = Color.White,
    background = Color(0xFFF8F9FA),
    onBackground = Color(0xFF202124),
    surface = Color.White,
    onSurface = Color(0xFF202124),
    surfaceVariant = Color(0xFFF1F3F4),
    onSurfaceVariant = Color(0xFF5F6368),
    outline = Color(0xFFDADCE0),
    outlineVariant = Color(0xFFE8EAED),
    error = Color(0xFFD93025),
    onError = Color.White,
    errorContainer = Color(0xFFFCE8E6),
    onErrorContainer = Color(0xFF5F150F)
)

private val ChromeDark = darkColorScheme(
    primary = Color(0xFF8AB4F8),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF9AA0A6),
    onSecondary = Color(0xFF202124),
    background = Color(0xFF202124),
    onBackground = Color(0xFFE8EAED),
    surface = Color(0xFF292A2D),
    onSurface = Color(0xFFE8EAED),
    surfaceVariant = Color(0xFF3C4043),
    onSurfaceVariant = Color(0xFFBDC1C6),
    outline = Color(0xFF5F6368),
    outlineVariant = Color(0xFF3C4043),
    error = Color(0xFFF28B82),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC)
)

@Composable
fun HackerZ24Theme(
    chromeSkin: Boolean,
    themeMode: Int,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (themeMode) {
        0 -> false
        1 -> true
        else -> systemDark
    }
    val scheme = when {
        chromeSkin && dark -> ChromeDark
        chromeSkin -> ChromeLight
        else -> HackerDark
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            val window = activity.window
            window.statusBarColor = scheme.surface.toArgb()
            window.navigationBarColor = scheme.surface.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography(),
        content = content
    )
}

/** Safe replacement for `context as Activity`; never throws on a themed wrapper. */
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

/** Chrome-like tab count / brand strip does not need Build flags, kept for callers. */
val isAtLeastQ: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q

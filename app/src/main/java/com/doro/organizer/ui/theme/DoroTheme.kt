package com.doro.organizer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import com.doro.organizer.model.AppTheme

/** Follows the system light/dark setting, dynamic color on API 31+, M3 baseline schemes below (DEC-56). */
@Composable
fun DoroTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    // Built inside the SDK check, not in colorSchemeOf, so lint's NewApi sees the guard of the API 31 calls.
    val dynamic: (() -> ColorScheme)? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        { if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context) }
    } else {
        null
    }
    val colors = colorSchemeOf(AppTheme.Default, dark, dynamic)
    MaterialTheme(colorScheme = colors, typography = Typography(), shapes = Shapes(), content = content)
}

/**
 * The scheme of [theme] in light or [dark] mode: the only production place that picks one (DEC-117 (3)). [dynamic]
 * gives the wallpaper scheme where the platform has one (API 31+); only Default uses it, Ark and Doro never call it.
 */
fun colorSchemeOf(theme: AppTheme, dark: Boolean, dynamic: (() -> ColorScheme)?): ColorScheme = when (theme) {
    AppTheme.Default -> dynamic?.invoke() ?: if (dark) darkColorScheme() else lightColorScheme() // DEC-56
    AppTheme.Ark -> if (dark) ArkDark else ArkLight
    AppTheme.Doro -> if (dark) DoroDark else DoroLight
}

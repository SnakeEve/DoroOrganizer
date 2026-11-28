package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.takeOrElse
import com.doro.organizer.model.AppTheme

/**
 * The colors of a theme beyond its scheme (DEC-117 (6)): the gate screens' logo tint ([Color.Unspecified]: the logo's
 * own colors) and the today marks of the Calendar and the date pickers.
 */
@Immutable
data class ThemeAccents(val logoTint: Color, val today: Color) {
    override fun toString() = "ThemeAccents(logoTint=$logoTint, today=$today)" // colors only, no user data (rule 2)
}

/**
 * The accents of [theme] over its [colors]: the only place that picks them (SPEC V45). Default keeps the look it had
 * before the themes (DEC-56): the logo's own `#6750A4` and `primary` today marks. Ark and Doro tint the logo `primary`
 * and mark today in `tertiary`, a role no material3 component the app uses draws (DEC-117 (6)).
 */
fun accentsOf(theme: AppTheme, colors: ColorScheme): ThemeAccents = when (theme) {
    AppTheme.Default -> ThemeAccents(logoTint = Color.Unspecified, today = colors.primary)
    AppTheme.Ark, AppTheme.Doro -> ThemeAccents(logoTint = colors.primary, today = colors.tertiary)
}

/** Provided by `DoroTheme`; outside it both accents are unspecified, so [todayAccent] falls back to `primary`. */
val LocalThemeAccents = staticCompositionLocalOf { ThemeAccents(Color.Unspecified, Color.Unspecified) }

/** The color of the today marks: the today ring and number and the "Today" label (ui.md § 4.4.1, § 4.4.2). */
@Composable
@ReadOnlyComposable
fun todayAccent(): Color = LocalThemeAccents.current.today.takeOrElse { MaterialTheme.colorScheme.primary }

/** M3's date picker colors with today's ring and number in [todayAccent]; in Default those are M3's own `primary`. */
@Composable
fun todayAccentPickerColors(): DatePickerColors =
    DatePickerDefaults.colors(todayContentColor = todayAccent(), todayDateBorderColor = todayAccent())

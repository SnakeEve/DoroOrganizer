package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color

/**
 * The 48 color roles of material3 1.4.0's `ColorScheme`, by name, in the order of its 48-role constructor and of
 * ui.md § 13.1's table. `ThemeSchemesTest` proves the list matches the library's roles.
 */
internal val COLOR_ROLES: List<Pair<String, (ColorScheme) -> Color>> = listOf(
    "primary" to ColorScheme::primary,
    "onPrimary" to ColorScheme::onPrimary,
    "primaryContainer" to ColorScheme::primaryContainer,
    "onPrimaryContainer" to ColorScheme::onPrimaryContainer,
    "inversePrimary" to ColorScheme::inversePrimary,
    "secondary" to ColorScheme::secondary,
    "onSecondary" to ColorScheme::onSecondary,
    "secondaryContainer" to ColorScheme::secondaryContainer,
    "onSecondaryContainer" to ColorScheme::onSecondaryContainer,
    "tertiary" to ColorScheme::tertiary,
    "onTertiary" to ColorScheme::onTertiary,
    "tertiaryContainer" to ColorScheme::tertiaryContainer,
    "onTertiaryContainer" to ColorScheme::onTertiaryContainer,
    "background" to ColorScheme::background,
    "onBackground" to ColorScheme::onBackground,
    "surface" to ColorScheme::surface,
    "onSurface" to ColorScheme::onSurface,
    "surfaceVariant" to ColorScheme::surfaceVariant,
    "onSurfaceVariant" to ColorScheme::onSurfaceVariant,
    "surfaceTint" to ColorScheme::surfaceTint,
    "inverseSurface" to ColorScheme::inverseSurface,
    "inverseOnSurface" to ColorScheme::inverseOnSurface,
    "error" to ColorScheme::error,
    "onError" to ColorScheme::onError,
    "errorContainer" to ColorScheme::errorContainer,
    "onErrorContainer" to ColorScheme::onErrorContainer,
    "outline" to ColorScheme::outline,
    "outlineVariant" to ColorScheme::outlineVariant,
    "scrim" to ColorScheme::scrim,
    "surfaceBright" to ColorScheme::surfaceBright,
    "surfaceContainer" to ColorScheme::surfaceContainer,
    "surfaceContainerHigh" to ColorScheme::surfaceContainerHigh,
    "surfaceContainerHighest" to ColorScheme::surfaceContainerHighest,
    "surfaceContainerLow" to ColorScheme::surfaceContainerLow,
    "surfaceContainerLowest" to ColorScheme::surfaceContainerLowest,
    "surfaceDim" to ColorScheme::surfaceDim,
    "primaryFixed" to ColorScheme::primaryFixed,
    "primaryFixedDim" to ColorScheme::primaryFixedDim,
    "onPrimaryFixed" to ColorScheme::onPrimaryFixed,
    "onPrimaryFixedVariant" to ColorScheme::onPrimaryFixedVariant,
    "secondaryFixed" to ColorScheme::secondaryFixed,
    "secondaryFixedDim" to ColorScheme::secondaryFixedDim,
    "onSecondaryFixed" to ColorScheme::onSecondaryFixed,
    "onSecondaryFixedVariant" to ColorScheme::onSecondaryFixedVariant,
    "tertiaryFixed" to ColorScheme::tertiaryFixed,
    "tertiaryFixedDim" to ColorScheme::tertiaryFixedDim,
    "onTertiaryFixed" to ColorScheme::onTertiaryFixed,
    "onTertiaryFixedVariant" to ColorScheme::onTertiaryFixedVariant,
)

private val ROLES_BY_NAME = COLOR_ROLES.toMap()

/** The role called [name] of this scheme; a name outside [COLOR_ROLES] fails with that name. */
internal fun ColorScheme.role(name: String): Color =
    (ROLES_BY_NAME[name] ?: error("No color role '$name' in COLOR_ROLES"))(this)

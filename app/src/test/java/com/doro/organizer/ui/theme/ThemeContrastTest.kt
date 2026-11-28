package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testing.md I-71, theme contrast (DEC-117 (3), ui.md § 12.6): 104 WCAG 2.2 rules on each of Ark's and Doro's four
 * schemes and on the baseline schemes that Default shows below API 31.
 *
 * Exempt, as in the baseline: `outlineVariant` (decorative); `outline` on `surfaceVariant` (not drawn; the baseline
 * dark scheme is below 3:1 there); the text-selection highlight (`primary` at 0.4 alpha under `onSurface`); the state
 * fills (`secondaryContainer` behind the navigation indicator and selected rows and chips, whose state has non-color
 * cues); disabled content.
 */
class ThemeContrastTest {
    private val schemes = listOf(
        Scheme("ArkLight", ArkLight, dark = false),
        Scheme("ArkDark", ArkDark, dark = true),
        Scheme("DoroLight", DoroLight, dark = false),
        Scheme("DoroDark", DoroDark, dark = true),
        Scheme("lightColorScheme()", lightColorScheme(), dark = false),
        Scheme("darkColorScheme()", darkColorScheme(), dark = true),
    )

    @Test
    fun theRuleCount_isPinned() {
        assertEquals(23, contentPairs().size)
        assertEquals(60 + 3, textPairs().size)
        assertEquals(9, outlines().size)
        assertEquals(4, marks().size)
        assertEquals(5, BAR_BACKGROUNDS.size)
        for (scheme in schemes) assertEquals(scheme.name, 104, rules(scheme).size)
    }

    @Test
    fun everySchemeMeetsEveryRule() {
        val failures = schemes.flatMap { scheme ->
            rules(scheme).mapNotNull { rule ->
                val ratio = contrast(rule.fg, rule.bg)
                // Truncated, not rounded, so a near miss such as 4.497 prints 4.49, never 4.50 < 4.5.
                val shown = "%.2f".format(Locale.ROOT, floor(ratio * 100) / 100)
                "${scheme.name}: ${rule.fgName} on ${rule.bgName} = $shown < ${rule.min}".takeIf { ratio < rule.min }
            }
        }
        assertTrue(failures.joinToString("\n", prefix = "Contrast below the minimum (testing.md I-71):\n"), failures.isEmpty())
    }

    @Test
    fun contrast_isWcagsRatio() {
        assertEquals(21.0, contrast(Color.Black, Color.White), 1e-9)
        assertEquals(1.0, contrast(Color(0xFF006495), Color(0xFF006495)), 1e-9)
        // #777777 on white is WCAG's often-quoted 4.48:1; on black 4.69:1. The ratio is symmetric.
        assertEquals(4.48, contrast(Color(0xFF777777), Color.White), 0.005)
        assertEquals(4.69, contrast(Color.Black, Color(0xFF777777)), 0.005)
    }

    private fun rules(scheme: Scheme): List<Rule> {
        val c = scheme.colors
        val icons = if (scheme.dark) "white bar icons" to Color.White else "black bar icons" to Color.Black
        return contentPairs().map { (fg, bg) -> Rule(fg, c.role(fg), bg, c.role(bg), TEXT) } +
            textPairs().map { (fg, bg) -> Rule(fg, c.role(fg), bg, c.role(bg), TEXT) } +
            outlines().map { (fg, bg) -> Rule(fg, c.role(fg), bg, c.role(bg), GRAPHIC) } +
            marks().map { (fg, bg) -> Rule(fg, c.role(fg), bg, c.role(bg), GRAPHIC) } +
            BAR_BACKGROUNDS.map { bg -> Rule(icons.first, icons.second, bg, c.role(bg), TEXT) } // DEC-13: icons follow the night mode
    }

    /** Every on-role on its role, and the inverse and fixed pairs. */
    private fun contentPairs(): List<Pair<String, String>> =
        listOf("primary", "secondary", "tertiary", "error").flatMap { x ->
            listOf("on${x.cap()}" to x, "on${x.cap()}Container" to "${x}Container")
        } +
            listOf(
                "onBackground" to "background",
                "inverseOnSurface" to "inverseSurface",
                "inversePrimary" to "inverseSurface",
            ) +
            listOf("primary", "secondary", "tertiary").flatMap { x ->
                listOf("on${x.cap()}Fixed", "on${x.cap()}FixedVariant").flatMap { fg ->
                    listOf(fg to "${x}Fixed", fg to "${x}FixedDim")
                }
            }

    /** Every text role on the ten surface roles, and the text of a selected row on `secondaryContainer`. */
    private fun textPairs(): List<Pair<String, String>> =
        TEXT_ROLES.flatMap { fg -> SURFACES.map { bg -> fg to bg } } +
            listOf("onSurface", "onSurfaceVariant", "error").map { it to "secondaryContainer" }

    private fun outlines(): List<Pair<String, String>> = (SURFACES - "surfaceVariant").map { "outline" to it }

    /** The selection mark, checked checkbox and progress track; the has-notes dot and the today rings in their bands. */
    private fun marks(): List<Pair<String, String>> = listOf(
        "primary" to "secondaryContainer",
        "primary" to "primaryContainer",
        "tertiary" to "primaryContainer",
        "tertiary" to "secondaryContainer",
    )

    private fun String.cap() = replaceFirstChar(Char::uppercaseChar)

    private class Scheme(val name: String, val colors: ColorScheme, val dark: Boolean)

    private class Rule(val fgName: String, val fg: Color, val bgName: String, val bg: Color, val min: Double)

    private companion object {
        const val TEXT = 4.5
        const val GRAPHIC = 3.0

        val TEXT_ROLES = listOf("onSurface", "onSurfaceVariant", "primary", "secondary", "tertiary", "error")
        val SURFACES = listOf(
            "background", "surface", "surfaceDim", "surfaceBright", "surfaceContainerLowest", "surfaceContainerLow",
            "surfaceContainer", "surfaceContainerHigh", "surfaceContainerHighest", "surfaceVariant",
        )

        /** What the system bars draw over, the selection bar's `secondaryContainer` included. */
        val BAR_BACKGROUNDS = listOf("background", "surface", "surfaceContainerLow", "surfaceContainer", "secondaryContainer")

        /** WCAG 2.2 contrast ratio, (L1 + 0.05) / (L2 + 0.05), of two opaque sRGB colors. */
        fun contrast(a: Color, b: Color): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
        }

        /** WCAG 2.2 relative luminance, the sRGB channels linearized at 0.04045. */
        fun luminance(color: Color): Double {
            val argb = color.toArgb()
            fun channel(shift: Int): Double {
                val c = (argb shr shift and 0xFF) / 255.0
                return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(16) + 0.7152 * channel(8) + 0.0722 * channel(0)
        }
    }
}

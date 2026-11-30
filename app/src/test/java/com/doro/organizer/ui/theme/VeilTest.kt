package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import java.util.Locale
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testing.md I-77, the after-unlock veil (DEC-118 (7), SPEC V48): the floors of the six fixed schemes, the 14 contrast
 * rules each meets there as drawn (the picture's alpha and every channel in 8 bits), the rise that each kind of rule
 * causes on its own, and the 1.0 that draws no picture.
 */
class VeilTest {
    private val schemes = listOf(
        Scheme("ArkLight", ArkLight, VEIL_LIGHT),
        Scheme("DoroLight", DoroLight, VEIL_LIGHT),
        Scheme("lightColorScheme()", lightColorScheme(), VEIL_LIGHT),
        Scheme("ArkDark", ArkDark, VEIL_DARK),
        Scheme("DoroDark", DoroDark, VEIL_DARK),
        Scheme("darkColorScheme()", darkColorScheme(), VEIL_DARK),
    )

    @Test
    fun theFixedSchemes_takeTheirFloor() {
        assertEquals(0.88f, VEIL_LIGHT)
        assertEquals(0.85f, VEIL_DARK)
        for (scheme in schemes) assertEquals(scheme.name, scheme.floor, veilAlphaOf(scheme.colors))
    }

    @Test
    fun atItsVeil_everyFixedSchemeMeetsEveryRule() {
        val results = schemes.flatMap { scheme ->
            rules(scheme.colors, veilAlphaOf(scheme.colors)).map { scheme to it }
        }
        // The count is pinned (testing.md I-77): 2 backdrops × 7 roles for each of the six schemes.
        assertEquals(schemes.size * 14, results.size)
        val failures = results.filter { (_, rule) -> rule.ratio < rule.min }.map { (scheme, rule) ->
            "${scheme.name}: ${rule.name} = ${rule.ratio.shown()} < ${rule.min}"
        }
        // Reported, not pinned (testing.md I-77): the weakest text rule of the light and of the dark schemes.
        for (dark in listOf(false, true)) {
            val (scheme, rule) = results
                .filter { (scheme, rule) -> (scheme.floor == VEIL_DARK) == dark && rule.min == TEXT }
                .minBy { (_, rule) -> rule.ratio }
            val mode = if (dark) "dark" else "light"
            println("Weakest text rule in $mode: ${scheme.name}, ${rule.name} = ${rule.ratio.shown()}")
        }
        val report = failures.joinToString(
            "\n",
            prefix = "Contrast over the veil below the minimum (testing.md I-77):\n",
        )
        assertTrue(report, failures.isEmpty())
    }

    @Test
    fun aPrimaryThatFailsAtTheFloor_raisesTheVeilToTheFirstPassingStep() {
        // #6E6E6E is 5.1:1 on white but 3.9:1 on white veiled at 0.88 over black (#E0E0E0): it passes only once the
        // veil lets less of the black through, near 0.95.
        val colors = lightColorScheme(background = Color.White, primary = MID_GRAY)
        val alpha = veilAlphaOf(colors)
        val step = ((alpha - VEIL_LIGHT) / VEIL_STEP).roundToInt()
        assertTrue("rose above the floor: $alpha", step >= 1 && alpha < 1f)
        assertEquals("a whole number of steps above the floor", VEIL_LIGHT + step * VEIL_STEP, alpha, 1e-6f)
        assertTrue("passes at $alpha", minRatio(colors, alpha) >= TEXT)
        assertTrue("fails one step below", minRatio(colors, alpha - VEIL_STEP) < TEXT)
    }

    @Test
    fun eachTextRoleAndTheOutline_raisesTheVeilOnItsOwn_overTheVeiledBlack() {
        // All roles black on white pass at the floor; one role at a mid gray passes on plain white but not over the
        // veiled black. The outline's gray, #898989, is 3.5:1 on white and 2.65:1 at the floor.
        assertEquals(VEIL_LIGHT, veilAlphaOf(allBlackOnWhite()))
        val cases = TEXT_ROLES.map { it to MID_GRAY } + ("outline" to Color(0xFF898989))
        val failures = cases.mapNotNull { (role, gray) ->
            val alpha = veilAlphaOf(allBlackOnWhite().withRole(role, gray))
            "$role at a mid gray left the veil at $alpha".takeIf { alpha <= VEIL_LIGHT || alpha >= 1f }
        }
        assertTrue(failures.joinToString("\n"), failures.isEmpty())
    }

    @Test
    fun aRoleThatFailsOnlyOverTheVeiledWhite_raisesTheVeil() {
        // #767676 is 4.6:1 on black, but 3.3:1 over black veiled at 0.85 over white (#262626).
        val colors = darkColorScheme(
            background = Color.Black,
            onSurface = Color.White,
            onSurfaceVariant = Color.White,
            primary = Color(0xFF767676),
            secondary = Color.White,
            tertiary = Color.White,
            error = Color.White,
            outline = Color.White,
        )
        val alpha = veilAlphaOf(colors)
        assertTrue("rose above the dark floor: $alpha", alpha > VEIL_DARK && alpha < 1f)
    }

    @Test
    fun theOutline_needsOnly3To1_whereATextRoleNeeds4_5() {
        // #7B7B7B is 3.2:1 over the veiled black and 4.2:1 over the veiled white at the floor: a graphic, not text.
        val gray = Color(0xFF7B7B7B)
        assertEquals("as outline", VEIL_LIGHT, veilAlphaOf(allBlackOnWhite().withRole("outline", gray)))
        assertTrue("as primary", veilAlphaOf(allBlackOnWhite().withRole("primary", gray)) > VEIL_LIGHT)
    }

    @Test
    fun aSchemeThatFailsOnItsPlainBackground_drawsNoPicture() {
        val colors = lightColorScheme(background = Color.White, primary = Color(0xFF9E9E9E))
        assertEquals(1f, veilAlphaOf(colors))
    }

    @Test
    fun aLightSchemeWithADarkBackground_takesTheDarkFloor() {
        val colors = lightColorScheme(
            background = DoroDark.background,
            onSurface = DoroDark.onSurface,
            onSurfaceVariant = DoroDark.onSurfaceVariant,
            primary = DoroDark.primary,
            secondary = DoroDark.secondary,
            tertiary = DoroDark.tertiary,
            error = DoroDark.error,
            outline = DoroDark.outline,
        )
        assertEquals(VEIL_DARK, veilAlphaOf(colors))
    }

    private fun allBlackOnWhite(): ColorScheme = lightColorScheme(
        background = Color.White,
        onSurface = Color.Black,
        onSurfaceVariant = Color.Black,
        primary = Color.Black,
        secondary = Color.Black,
        tertiary = Color.Black,
        error = Color.Black,
        outline = Color.Black,
    )

    private fun ColorScheme.withRole(role: String, color: Color): ColorScheme = when (role) {
        "onSurface" -> copy(onSurface = color)
        "onSurfaceVariant" -> copy(onSurfaceVariant = color)
        "primary" -> copy(primary = color)
        "secondary" -> copy(secondary = color)
        "tertiary" -> copy(tertiary = color)
        "error" -> copy(error = color)
        "outline" -> copy(outline = color)
        else -> error("No veil rule for '$role'")
    }

    /** The lowest text ratio of [colors]' six text roles over `background` veiled at [alpha] over black and white. */
    private fun minRatio(colors: ColorScheme, alpha: Float): Double =
        rules(colors, alpha).filter { it.min == TEXT }.minOf { it.ratio }

    /** The 14 rules: six text roles at 4.5:1 and `outline` at 3:1, over the veiled black and the veiled white. */
    private fun rules(colors: ColorScheme, alpha: Float): List<Rule> =
        listOf("black" to 0, "white" to 255).flatMap { (extremeName, extreme) ->
            val backdrop = veiled(colors.background, alpha, extreme)
            TEXT_ROLES.map { role ->
                Rule("$role over veiled $extremeName", contrast(colors.role(role).argb(), backdrop), TEXT)
            } + Rule("outline over veiled $extremeName", contrast(colors.outline.argb(), backdrop), GRAPHIC)
        }

    /** Rounded half up to two decimals, as the docs quote ratios; the assertions compare the unrounded value. */
    private fun Double.shown() = "%.2f".format(Locale.ROOT, this)

    private class Scheme(val name: String, val colors: ColorScheme, val floor: Float)

    private class Rule(val name: String, val ratio: Double, val min: Double)

    private companion object {
        const val TEXT = 4.5
        const val GRAPHIC = 3.0

        val TEXT_ROLES = listOf("onSurface", "onSurfaceVariant", "primary", "secondary", "tertiary", "error")

        /** 5.1:1 on white, 3.9:1 on white veiled at 0.88 over black. */
        val MID_GRAY = Color(0xFF6E6E6E)

        fun Color.argb(): IntArray = toArgb().let { intArrayOf(it shr 16 and 0xFF, it shr 8 and 0xFF, it and 0xFF) }

        /**
         * [background] veiled at [alpha] over a gray of [extreme] (0 or 255) as drawn: the picture at its alpha in
         * 8 bits over the opaque background, each channel rounded to 8 bits.
         */
        fun veiled(background: Color, alpha: Float, extreme: Int): IntArray {
            val picture = ((1 - alpha) * 255).roundToInt() / 255.0
            return background.argb().map { ((1 - picture) * it + picture * extreme).roundToInt() }.toIntArray()
        }

        fun contrast(a: IntArray, b: IntArray): Double {
            val la = luminance(a)
            val lb = luminance(b)
            return (max(la, lb) + 0.05) / (min(la, lb) + 0.05)
        }

        /** WCAG 2.2 relative luminance of 8-bit sRGB channels, linearized at 0.04045. */
        fun luminance(rgb: IntArray): Double {
            fun channel(v: Int): Double {
                val c = v / 255.0
                return if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
            }
            return 0.2126 * channel(rgb[0]) + 0.7152 * channel(rgb[1]) + 0.0722 * channel(rgb[2])
        }
    }
}

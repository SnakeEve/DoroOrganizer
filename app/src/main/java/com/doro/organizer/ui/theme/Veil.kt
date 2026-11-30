package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** The veil over the after-unlock picture on a light `background`: the picture shows at 12 % (DEC-118 (7)). */
const val VEIL_LIGHT = 0.88f

/** The veil on a dark `background`: the picture shows at 15 % (DEC-118 (7)). */
const val VEIL_DARK = 0.85f

/** The rise of the veil while a role misses its contrast minimum (DEC-118 (7)). */
const val VEIL_STEP = 0.01f

private const val TEXT_MIN = 4.5f
private const val GRAPHIC_MIN = 3.0f

/**
 * The alpha of [colors]' `background` over the after-unlock picture (DEC-118 (7), SPEC V48): the only production place
 * that picks it. Starts at the floor of a light or dark `background` and rises by [VEIL_STEP] until every text role
 * keeps 4.5:1 and `outline` 3:1 (WCAG 2.2) over the veiled black and the veiled white, the extremes of any picture,
 * each as drawn in 8 bits. 1.0 when no veil below it passes: the picture is then not drawn.
 */
fun veilAlphaOf(colors: ColorScheme): Float {
    val floor = if (colors.background.luminance() < 0.5f) VEIL_DARK else VEIL_LIGHT
    // Counted in whole steps from the floor, so the floor itself is returned exactly and no float sum passes 1.0.
    val steps = ((1f - floor) / VEIL_STEP).roundToInt()
    for (i in 0 until steps) {
        val alpha = floor + i * VEIL_STEP
        if (passes(colors, alpha)) return alpha
    }
    return 1f
}

private fun passes(colors: ColorScheme, alpha: Float): Boolean {
    // Judged as drawn (testing.md I-77): the paint takes the picture's alpha in 8 bits, and the blend lands in 8 bits
    // per channel, so a scheme at a threshold is never accepted on a ratio the screen does not reach.
    val picture = eightBit(1f - alpha)
    val texts = listOf(
        colors.onSurface, colors.onSurfaceVariant, colors.primary, colors.secondary, colors.tertiary, colors.error,
    )
    return listOf(Color.Black, Color.White).all { extreme ->
        val backdrop = extreme.copy(alpha = picture).compositeOver(colors.background).let {
            Color(eightBit(it.red), eightBit(it.green), eightBit(it.blue))
        }
        texts.all { contrast(it, backdrop) >= TEXT_MIN } && contrast(colors.outline, backdrop) >= GRAPHIC_MIN
    }
}

private fun eightBit(value: Float): Float = (value * 255f).roundToInt() / 255f

/** WCAG 2.2 contrast ratio of two opaque colors. */
private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (max(la, lb) + 0.05f) / (min(la, lb) + 0.05f)
}

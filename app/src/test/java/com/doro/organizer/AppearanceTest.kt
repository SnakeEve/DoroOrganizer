package com.doro.organizer

import com.doro.organizer.model.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * testing.md L-56, the start-up appearance (DEC-117 (4), (5)): [splashHeld] over every combination of the policy
 * applied, the gate `Starting`, the stored and the composed theme, 64 cases; [applyAppearance] at every API level the
 * branches distinguish, for every theme and every change.
 */
class AppearanceTest {
    private val themes: List<AppTheme?> = listOf(null) + AppTheme.entries

    @Test
    fun splashHeld_isReleasedInExactlySevenCases_policyAppliedNotStarting_andNoOtherStoredTheme() {
        val cases = listOf(false, true).flatMap { policyApplied ->
            listOf(false, true).flatMap { starting ->
                themes.flatMap { stored -> themes.map { composed -> Case(policyApplied, starting, stored, composed) } }
            }
        }
        // Unread settings never hold it (null stored, whatever is composed, testing.md L-22), and a known theme only
        // until a composition used it.
        val released = themes.map { Case(true, false, null, it) } + AppTheme.entries.map { Case(true, false, it, it) }

        assertEquals(64, cases.toSet().size)
        assertEquals(7, released.toSet().size)
        for (case in cases) {
            val held = splashHeld(case.policyApplied, case.starting, case.stored, case.composed)
            assertEquals("$case held", case !in released, held)
        }
    }

    @Test
    fun applyAppearance_setsTheBackgroundOnEveryCall_andTheSplashOnlyFrom31_onTheFirstThemeAndOnEveryChange() {
        // Distinct ids, so a mapping that swaps two themes fails below.
        assertEquals("distinct nonzero background ids", 3, backgrounds.values.filter { it != 0 }.toSet().size)
        assertEquals("distinct nonzero ids of the 2 styles", 2, splashes.values.filter { it != 0 }.toSet().size)
        for (sdkInt in SDK_LEVELS) {
            for (first in AppTheme.entries) {
                for (next in AppTheme.entries - first) {
                    val window = RecordingWindow()
                    val record = SplashThemeRecord()
                    val splash = sdkInt >= 31
                    val at = "API $sdkInt, $first then $next"

                    applyAppearance(first, window, record, sdkInt)
                    assertEquals("$at: first value", expected(first, splash), window.take())
                    assertEquals("$at: record after the first value", first.takeIf { splash }, record.applied)

                    applyAppearance(first, window, record, sdkInt) // a recreation: same process, same theme
                    assertEquals("$at: same value again", expected(first, splash = false), window.take())

                    applyAppearance(next, window, record, sdkInt)
                    assertEquals("$at: a change", expected(next, splash), window.take())
                    assertEquals("$at: record after the change", next.takeIf { splash }, record.applied)

                    applyAppearance(first, window, record, sdkInt)
                    assertEquals("$at: a change back", expected(first, splash), window.take())
                    assertEquals("$at: record after the change back", first.takeIf { splash }, record.applied)
                }
            }
        }
    }

    private fun expected(theme: AppTheme, splash: Boolean): List<Call> =
        listOfNotNull(
            Call.Background(backgrounds.getValue(theme)),
            Call.Splash(splashes.getValue(theme)).takeIf { splash },
        )

    /** Records the calls in order; [take] returns those since the last take. */
    private class RecordingWindow : AppearanceWindow {
        private val calls = mutableListOf<Call>()

        override fun setWindowBackground(color: Int) {
            calls += Call.Background(color)
        }

        override fun setSplashScreenTheme(style: Int) {
            calls += Call.Splash(style)
        }

        fun take(): List<Call> = calls.toList().also { calls.clear() }
    }

    private sealed interface Call {
        data class Background(val color: Int) : Call
        data class Splash(val style: Int) : Call
    }

    private data class Case(
        val policyApplied: Boolean,
        val starting: Boolean,
        val stored: AppTheme?,
        val composed: AppTheme?,
    )

    private companion object {
        /** Below and above 31 (`setSplashScreenTheme`), and the levels the other window branches use (DEC-15). */
        val SDK_LEVELS = listOf(28, 29, 30, 31, 32, 33, 35, 36)

        val backgrounds = mapOf(
            AppTheme.Default to R.color.window_background,
            AppTheme.Ark to R.color.ark_background,
            AppTheme.Doro to R.color.doro_background,
        )

        /** 0 is `Resources.ID_NULL`: back to the manifest's `Theme.Doro.Starting`. */
        val splashes = mapOf(
            AppTheme.Default to 0,
            AppTheme.Ark to R.style.Theme_Doro_Starting_Ark,
            AppTheme.Doro to R.style.Theme_Doro_Starting_Doro,
        )
    }
}

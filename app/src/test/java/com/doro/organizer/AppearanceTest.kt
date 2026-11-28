package com.doro.organizer

import com.doro.organizer.model.AppTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * testing.md L-56, the start-up appearance (DEC-117 (4)): [splashHeld] over every combination of the policy applied,
 * the gate `Starting`, the stored and the composed theme, 64 cases.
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

    private data class Case(
        val policyApplied: Boolean,
        val starting: Boolean,
        val stored: AppTheme?,
        val composed: AppTheme?,
    )
}

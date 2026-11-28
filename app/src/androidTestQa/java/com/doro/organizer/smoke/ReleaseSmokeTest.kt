package com.doro.organizer.smoke

import android.annotation.SuppressLint
import android.os.Build
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.MainActivity
import com.doro.organizer.testing.ReleaseSmoke
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The `release-smoke` job (testing.md § 9, DEC-13) on the R8-minified `qa` build: what R8 can break in a release, seen
 * from outside. Black-box: only `MainActivity`, the test tags of ui.md § 12.8, literals copied from ui.md § 11 and
 * resource names, because R8 renames every other app class; no `R` field, so the `qa` keep rules stay the same. Each
 * test starts from cleared data (the Orchestrator's `pm clear`), so its first launch is a cold start that loads
 * SQLCipher's JNI library and creates the database through Room. The class lives in the `qa` test source set: the
 * debug and benchmark runs start no app container without a test rule.
 */
@ReleaseSmoke
@RunWith(AndroidJUnit4::class)
class ReleaseSmokeTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private var scenario: ActivityScenario<MainActivity>? = null

    @After
    fun closeActivity() {
        scenario?.close()
    }

    @Test
    fun coldStart_showsTheEmptyAllList() {
        launch()
        awaitText(TITLE_ALL)
        awaitText(NO_DATA)
    }

    @Test
    fun aCreatedNote_isListed_reopens_andOutlivesARecreateAndARelaunch() {
        launch()
        awaitText(TITLE_ALL)
        compose.onNodeWithContentDescription(CREATE_NOTE).performClick()
        awaitTag(CONTENT)
        compose.onNodeWithTag(CONTENT).performTextInput(NOTE)
        compose.onNodeWithContentDescription(SAVE).performClick()
        awaitListWith(NOTE)

        // The editor's navigation key carries the note id through kotlinx.serialization on a saved-state round trip.
        compose.onNodeWithContentDescription(NOTE, substring = true).performClick()
        awaitText(EDIT_NOTE)
        compose.onNodeWithTag(CONTENT).assert(hasText(NOTE))
        checkNotNull(scenario).recreate()
        awaitText(EDIT_NOTE)
        awaitTag(CONTENT)
        compose.onNodeWithTag(CONTENT).assert(hasText(NOTE))
        compose.onNodeWithContentDescription(BACK).performClick()
        awaitListWith(NOTE)

        checkNotNull(scenario).close()
        launch()
        awaitListWith(NOTE)
    }

    /**
     * L-57 (DEC-117 (5)): `setSplashScreenTheme` persists the style by name and the system looks that name up at later
     * starts, so the release configuration must keep both names, and on API 31+ each style still has its background.
     */
    @Test
    fun theSplashStyles_resolveByName_toTheirBackground() {
        assertSplashStyle("Theme.Doro.Starting.Ark", background = "ark_background")
        assertSplashStyle("Theme.Doro.Starting.Doro", background = "doro_background")
    }

    @SuppressLint("DiscouragedApi") // the lookup by name is what this test checks
    private fun assertSplashStyle(style: String, background: String) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val resources = context.resources
        val name = "${context.packageName}:style/$style"
        val id = resources.getIdentifier(name, null, null)
        assertNotEquals("$name has no id", 0, id)
        assertEquals(name, resources.getResourceName(id))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val color = resources.getIdentifier(background, "color", context.packageName)
            assertNotEquals("$background has no id", 0, color)
            val attributes = resources.newTheme()
                .apply { applyStyle(id, true) }
                .obtainStyledAttributes(intArrayOf(android.R.attr.windowSplashScreenBackground))
            try {
                assertEquals("$name: windowSplashScreenBackground", context.getColor(color), attributes.getColor(0, 0))
            } finally {
                attributes.recycle()
            }
        }
    }

    private fun launch() {
        scenario = ActivityScenario.launch(MainActivity::class.java)
    }

    /** The All list once the editor has left it, with a row for the note whose title is [title]. */
    private fun awaitListWith(title: String) {
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithTag(CONTENT).fetchSemanticsNodes().isEmpty() }
        awaitText(TITLE_ALL)
        awaitRow(title)
    }

    /**
     * A note row is one node whose content description starts with the note's title (ui.md § 12.1, "Row (merged)"):
     * its texts carry `clearAndSetSemantics {}`, so the title is not a text node and a text finder never sees it
     * (T22 `release-smoke`: the saved note was listed as "Release smoke note, Orphaned").
     */
    private fun awaitRow(title: String) =
        compose.waitUntil(TIMEOUT_MS) {
            compose.onAllNodesWithContentDescription(title, substring = true).fetchSemanticsNodes().isNotEmpty()
        }

    private fun awaitTag(tag: String) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    private fun awaitText(text: String) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    private companion object {
        /** A cold start includes creating and keying the database. */
        const val TIMEOUT_MS = 20_000L
        const val NOTE = "Release smoke note"

        // Test tags of ui.md § 12.8.
        const val CONTENT = "editor_content"

        // Literals copied from ui.md § 11.
        const val TITLE_ALL = "All notes"
        const val NO_DATA = "(No data)"
        const val CREATE_NOTE = "Create new note"
        const val SAVE = "Save"
        const val EDIT_NOTE = "Edit note"
        const val BACK = "Back"
    }
}

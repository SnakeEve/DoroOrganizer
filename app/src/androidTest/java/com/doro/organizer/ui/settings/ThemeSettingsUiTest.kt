package com.doro.organizer.ui.settings

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.MainActivity
import com.doro.organizer.data.maintenance.MaintenanceOp
import com.doro.organizer.model.AppTheme
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Origin
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.assertTouchTarget
import com.doro.organizer.testing.hasHeadingText
import com.doro.organizer.testing.themeScheme
import com.doro.organizer.testing.unclippedTop
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-73, Settings › Appearance › Theme (DEC-117 (7), ui.md § 8.19, § 9.1) over a scripted `Ready` gate: the
 * section's place, the row's name of the stored theme, the dialog's heading and options, a choice that writes once and
 * recolors the same activity, the ways out that write nothing, the dialog across recreation and process death, a
 * failed write, and the maintenance overlay that hides the dialog until it is gone. The ViewModel rules are
 * `SettingsViewModelTest`.
 */
@RunWith(AndroidJUnit4::class)
class ThemeSettingsUiTest : ScriptedGateComposeTest() {
    @Test
    fun theAppearanceSection_followsTheSecurityRows_andPrecedesAbout_andItsRowNamesDefault() {
        openSettings()

        val lastSecurityRow = compose.onNodeWithTag(ENCRYPT_BACKUPS).unclippedTop()
        val header = compose.onNode(hasHeadingText(APPEARANCE)).unclippedTop()
        val row = compose.onNodeWithTag(THEME_ROW).unclippedTop()
        val about = compose.onNode(hasHeadingText(ABOUT)).unclippedTop()
        assertTrue(
            "Security rows $lastSecurityRow < Appearance $header < Theme $row < About $about",
            lastSecurityRow < header && header < row && row < about,
        )
        themeRow().assert(hasText(THEME)).assert(hasText(DEFAULT))
    }

    @Test
    fun theRow_namesArk_whileArkIsStored() {
        runBlocking { scene.settings.setTheme(AppTheme.Ark) }
        openSettings()
        themeRow().assert(hasText(THEME)).assert(hasText(ARK))
    }

    @Test
    fun aTapOnTheRow_opensTheDialog_withItsHeading_andTheThreeThemesAsRadioButtons() {
        runBlocking { scene.settings.setTheme(AppTheme.Doro) }
        openSettings()
        openDialog()

        compose.onNode(hasHeadingText(THEME) and hasAnyAncestor(hasTestTag(DIALOG))).assertExists()
        val options = listOf(AppTheme.Default to DEFAULT, AppTheme.Ark to ARK, AppTheme.Doro to DORO)
        val tops = options.map { (theme, name) ->
            val option = compose.onNodeWithTag(optionTag(theme))
                .assert(hasText(name))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assertTouchTarget()
            if (theme == AppTheme.Doro) option.assertIsSelected() else option.assertIsNotSelected()
            option.unclippedTop()
        }
        assertEquals("the options in the order Default, Ark, Doro", tops.sorted(), tops)
        assertEquals("distinct option rows", tops.size, tops.toSet().size)
        compose.onNode(hasText(CANCEL) and hasClickAction() and hasAnyAncestor(hasTestTag(DIALOG))).assertExists()
    }

    @Test
    fun choosingArk_writesOnce_closesTheDialog_namesArk_andRecolorsTheSameActivity() {
        // From Doro, whose fixed background differs from Ark's: Default's would follow the wallpaper on API 31+.
        val doro = themeScheme(AppTheme.Doro).background
        val ark = themeScheme(AppTheme.Ark).background
        assertFalse("Doro's background equals Ark's", doro.near(ark))
        runBlocking { scene.settings.setTheme(AppTheme.Doro) }
        openSettings()
        compose.waitUntil("the screen is drawn in Doro's background", GateUi.TIMEOUT_MS) {
            backgroundPixel().near(doro)
        }
        val before = activity()
        val edits = scene.settings.edits
        openDialog()

        compose.onNodeWithTag(optionTag(AppTheme.Ark)).performClick()

        awaitDialogGone()
        compose.waitUntil("the row names Ark", GateUi.TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(THEME_ROW) and hasText(ARK)).fetchSemanticsNodes().isNotEmpty()
        }
        assertEquals("one write", edits + 1, scene.settings.edits)
        assertEquals(AppTheme.Ark, scene.settings.settings.value?.theme)
        compose.waitUntil("the screen is drawn in Ark's background", GateUi.TIMEOUT_MS) { backgroundPixel().near(ark) }
        assertSame("the theme changed on another activity instance", before, activity())
    }

    @Test
    fun theStoredTheme_cancel_andBack_writeNothing() {
        openSettings()
        val edits = scene.settings.edits

        openDialog()
        compose.onNodeWithTag(optionTag(AppTheme.Default)).performClick()
        awaitDialogGone()

        openDialog()
        compose.onNode(hasText(CANCEL) and hasClickAction() and hasAnyAncestor(hasTestTag(DIALOG))).performClick()
        awaitDialogGone()

        openDialog()
        ui.pressBack()
        awaitDialogGone()

        compose.waitForIdle()
        assertEquals("no write", edits, scene.settings.edits)
        themeRow().assert(hasText(DEFAULT))
    }

    @Test
    fun theDialog_comesBackAfterRecreation_andAfterProcessDeath_withoutAWrite() {
        runBlocking { scene.settings.setTheme(AppTheme.Ark) }
        openSettings()
        val edits = scene.settings.edits
        openDialog()

        scene.recreateActivity()
        ui.awaitTag(DIALOG)
        compose.onNodeWithTag(optionTag(AppTheme.Ark)).assertIsSelected()

        scene.recreateAfterProcessDeath()
        ui.awaitTag(DIALOG)
        compose.onNodeWithTag(optionTag(AppTheme.Ark)).assertIsSelected()

        compose.waitForIdle()
        assertEquals("no write", edits, scene.settings.edits)
    }

    @Test
    fun aFailedWrite_closesTheDialog_showsTheStorageTextInALongSnackbar_andKeepsTheRow() {
        openSettings()
        scene.settings.failEdits = true
        openDialog()

        compose.onNodeWithTag(optionTag(AppTheme.Ark)).performClick()

        awaitDialogGone()
        ui.awaitText(STORAGE_FULL)
        // A Short snackbar (4 s) would be gone by now; a Long one (10 s) still shows (ui.md § 2.4). A user's
        // accessibility timeout lengthens Short too, so the binding check is the JVM one: `isError`, which
        // `MessageEffect` shows as Long (SettingsViewModelTest).
        compose.mainClock.advanceTimeBy(BEYOND_SHORT_MS)
        assertEquals("the storage text after $BEYOND_SHORT_MS ms", 1, ui.countText(STORAGE_FULL))
        themeRow().assert(hasText(DEFAULT))
        assertEquals(AppTheme.Default, scene.settings.settings.value?.theme)
    }

    @Test
    fun duringMaintenance_theDialogIsHidden_andComesBackAfterIt() {
        openSettings()
        val edits = scene.settings.edits
        openDialog()

        scene.gate.moveTo(GateState.Maintenance(MaintenanceOp.Backup, Origin.Ready))
        awaitDialogGone()

        // Hidden, not closed: it comes back unchanged once the overlay is gone.
        scene.gate.moveTo(GateState.Ready)
        ui.awaitTag(DIALOG)
        compose.onNodeWithTag(optionTag(AppTheme.Default)).assertIsSelected()
        compose.waitForIdle()
        assertEquals("no write", edits, scene.settings.edits)
    }

    private fun openSettings() {
        scene.launch(GateState.Ready)
        ui.awaitShell()
        compose.onNodeWithTag(SETTINGS_ACTION).performClick()
        ui.awaitTag(SETTINGS_LIST)
        ui.awaitTag(THEME_ROW) // the row waits for the settings
    }

    private fun openDialog() {
        themeRow().performClick()
        ui.awaitTag(DIALOG)
    }

    private fun awaitDialogGone() = compose.waitUntil("the theme dialog is gone", GateUi.TIMEOUT_MS) {
        compose.onAllNodes(hasTestTag(DIALOG)).fetchSemanticsNodes().isEmpty()
    }

    private fun themeRow(): SemanticsNodeInteraction = compose.onNodeWithTag(THEME_ROW).performScrollTo()

    private fun activity(): MainActivity {
        var current: MainActivity? = null
        scene.onActivity { current = it }
        return checkNotNull(current)
    }

    /** A pixel of the screen's own background: at the right edge, halfway down, beside the rows' texts. */
    private fun backgroundPixel(): Color {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        return pixels[pixels.width - 2, pixels.height / 2]
    }

    private companion object {
        const val SETTINGS_ACTION = "action_settings"
        const val SETTINGS_LIST = "settings_list"
        const val ENCRYPT_BACKUPS = "settings_encrypt_backups"
        const val THEME_ROW = "settings_theme"
        const val DIALOG = "theme_dialog"

        /** More than `SnackbarDuration.Short` with its animations, well under `Long` (ui.md § 2.4). */
        const val BEYOND_SHORT_MS = 6_000L

        // Literals copied from ui.md § 11.
        const val APPEARANCE = "Appearance"
        const val ABOUT = "About"
        const val THEME = "Theme"
        const val DEFAULT = "Default"
        const val ARK = "Ark"
        const val DORO = "Doro"
        const val CANCEL = "Cancel"
        const val STORAGE_FULL = "Not enough free storage, so nothing was changed. Free up some space and try again."

        fun optionTag(theme: AppTheme) = "theme_option_${theme.name}"

        /** Equal within 1 of 255 per channel, the rounding of a captured pixel. */
        fun Color.near(other: Color): Boolean = listOf(red to other.red, green to other.green, blue to other.blue)
            .all { (a, b) -> abs(a - b) * 255 <= 1.001f }
    }
}

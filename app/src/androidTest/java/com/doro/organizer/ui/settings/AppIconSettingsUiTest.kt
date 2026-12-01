package com.doro.organizer.ui.settings

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.UiDevice
import com.doro.organizer.core.launcher.SwitchOutcome
import com.doro.organizer.data.maintenance.MaintenanceOp
import com.doro.organizer.model.AppIcon
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.pictures.Pictures
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Origin
import com.doro.organizer.testing.FakeBackgroundPictures
import com.doro.organizer.testing.FakeLauncherIcons
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.assertTouchTarget
import com.doro.organizer.testing.hasHeadingText
import com.doro.organizer.testing.unclippedTop
import com.doro.organizer.ui.settings.AppIconUi.APP_ICON
import com.doro.organizer.ui.settings.AppIconUi.CANCEL
import com.doro.organizer.ui.settings.AppIconUi.CHANGE_AND_CLOSE
import com.doro.organizer.ui.settings.AppIconUi.CONFIRM
import com.doro.organizer.ui.settings.AppIconUi.CONFIRMATION
import com.doro.organizer.ui.settings.AppIconUi.CONFIRM_BODY
import com.doro.organizer.ui.settings.AppIconUi.CONFIRM_TITLE
import com.doro.organizer.ui.settings.AppIconUi.DEFAULT
import com.doro.organizer.ui.settings.AppIconUi.DORO
import com.doro.organizer.ui.settings.AppIconUi.FAILED
import com.doro.organizer.ui.settings.AppIconUi.LIST
import com.doro.organizer.ui.settings.AppIconUi.ROW
import com.doro.organizer.ui.settings.AppIconUi.optionTag
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-82, Settings › Appearance › App icon (DEC-119 (6), ui.md § 8.20, § 9.1) over a scripted `Ready` gate
 * and a [FakeLauncherIcons]: the row's place and name, the list and the confirmation with their headings, the ways
 * out that write and switch nothing, the confirmation across recreation and process death, each outcome of the switch,
 * the close of a switch that ends while the app is stopped, the disabled buttons while it runs or a picture is copied, and the maintenance overlay that hides both dialogs. The
 * ViewModel rules are `SettingsViewModelTest`; the switch of the real aliases is `AppIconSwitchTest` (I-83).
 */
@RunWith(AndroidJUnit4::class)
class AppIconSettingsUiTest : ScriptedGateComposeTest() {
    private val icons = FakeLauncherIcons()

    init {
        scene.launcherIcons = icons
    }

    @Test
    fun theRow_namesDefault_afterThePictureRows_andBeforeAbout() {
        openSettings()
        ui.awaitTag(PICTURE_AFTER_ROW)

        val pictureRow = compose.onNodeWithTag(PICTURE_AFTER_ROW).unclippedTop()
        val row = compose.onNodeWithTag(ROW).unclippedTop()
        val about = compose.onNode(hasHeadingText(ABOUT)).unclippedTop()
        assertTrue("Picture after unlock $pictureRow < App icon $row < About $about", pictureRow < row && row < about)
        row().assert(hasText(APP_ICON)).assert(hasText(DEFAULT))
    }

    @Test
    fun theRow_namesDoro_whileDoroIsStored() {
        runBlocking { scene.settings.setAppIcon(AppIcon.Doro) }
        openSettings()
        row().assert(hasText(APP_ICON)).assert(hasText(DORO))
    }

    @Test
    fun aTapOnTheRow_opensTheList_withItsHeading_andBothIconsAsRadioButtons() {
        runBlocking { scene.settings.setAppIcon(AppIcon.Doro) }
        openSettings()
        AppIconUi.openList(compose, ui)

        compose.onNode(hasHeadingText(APP_ICON) and hasAnyAncestor(hasTestTag(LIST))).assertExists()
        val tops = listOf(AppIcon.Default to DEFAULT, AppIcon.Doro to DORO).map { (icon, name) ->
            val option = compose.onNodeWithTag(optionTag(icon))
                .assert(hasText(name))
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
                .assertTouchTarget()
            if (icon == AppIcon.Doro) option.assertIsSelected() else option.assertIsNotSelected()
            option.unclippedTop()
        }
        assertTrue("the options in the order Default, Doro: $tops", tops[0] < tops[1])
        compose.onNode(hasText(CANCEL) and hasClickAction() and hasAnyAncestor(hasTestTag(LIST))).assertExists()
    }

    @Test
    fun theStoredIcon_closesTheList_withoutAWriteOrASwitch() {
        openSettings()
        val edits = scene.settings.edits
        AppIconUi.openList(compose, ui)

        compose.onNodeWithTag(optionTag(AppIcon.Default)).performClick()

        AppIconUi.awaitGone(compose, LIST)
        compose.onNodeWithTag(CONFIRMATION).assertDoesNotExist()
        assertNothingDone(edits)
    }

    @Test
    fun doro_opensTheConfirmation_withItsHeading_theName_theBody_andBothButtons() {
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)

        AppIconUi.awaitGone(compose, LIST)
        val inConfirmation = hasAnyAncestor(hasTestTag(CONFIRMATION))
        compose.onNode(hasHeadingText(CONFIRM_TITLE) and inConfirmation).assertExists()
        compose.onNode(hasText(DORO) and inConfirmation).assertExists()
        compose.onNode(hasText(CONFIRM_BODY) and inConfirmation).assertExists()
        cancelButton().assertIsEnabled()
        compose.onNodeWithTag(CONFIRM).assert(hasText(CHANGE_AND_CLOSE)).assertIsEnabled().assertTouchTarget()
    }

    @Test
    fun cancel_back_andATapOutside_closeBothDialogs_withoutAWriteOrASwitch() {
        openSettings()
        val edits = scene.settings.edits
        val waysOut = listOf<Pair<String, (String) -> Unit>>(
            "Cancel" to { dialog -> cancelIn(dialog).performClick() },
            "Back" to { _ -> ui.pressBack() },
            "a tap outside" to { _ -> tapOutside() },
        )
        for ((way, leave) in waysOut) {
            AppIconUi.openList(compose, ui)
            leave(LIST)
            AppIconUi.awaitGone(compose, LIST)

            AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)
            leave(CONFIRMATION)
            AppIconUi.awaitGone(compose, CONFIRMATION)
            val lists = compose.onAllNodes(hasTestTag(LIST)).fetchSemanticsNodes()
            assertEquals("$way out of the confirmation reopens no list", 0, lists.size)
        }
        assertNothingDone(edits)
        row().assert(hasText(DEFAULT))
    }

    @Test
    fun theConfirmation_comesBackAfterRecreation_andAfterProcessDeath_withoutAWrite() {
        openSettings()
        val edits = scene.settings.edits
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)

        scene.recreateActivity()
        ui.awaitTag(CONFIRMATION)
        compose.onNode(hasText(DORO) and hasAnyAncestor(hasTestTag(CONFIRMATION))).assertExists()

        // Restored from the saved `settingsDialog` = "AppIconConfirm:doro" (SettingsDialogKeyTest).
        scene.recreateAfterProcessDeath()
        ui.awaitTag(CONFIRMATION)
        compose.onNode(hasText(DORO) and hasAnyAncestor(hasTestTag(CONFIRMATION))).assertExists()

        assertNothingDone(edits)
    }

    @Test
    fun changeAndClose_switchesOnce_fromDefaultToDoro_andTheActivityIsDestroyed() {
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)
        val destroyed = AppIconUi.destroyedSignal(scene)

        compose.onNodeWithTag(CONFIRM).performClick()

        AppIconUi.assertDestroyedInTime(destroyed)
        assertEquals(listOf(FakeLauncherIcons.Switch(AppIcon.Doro, previous = AppIcon.Default)), icons.switches)
        assertEquals(AppIcon.Doro, scene.settings.settings.value?.appIcon)
    }

    @Test
    fun aSwitchThatEndsWhileTheAppIsStopped_stillDestroysTheActivity() {
        val running = CompletableDeferred<Unit>()
        icons.gate = running
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)
        val destroyed = AppIconUi.destroyedSignal(scene)
        compose.onNodeWithTag(CONFIRM).performClick()
        compose.waitUntil("the switch runs", GateUi.TIMEOUT_MS) { icons.switches.isNotEmpty() }

        scene.moveActivityTo(Lifecycle.State.CREATED) // Home while the switch runs
        running.complete(Unit)

        AppIconUi.assertDestroyedInTime(destroyed)
        assertEquals(AppIcon.Doro, scene.settings.settings.value?.appIcon)
    }

    @Test
    fun writeFailed_closesTheDialog_showsTheStorageTextInALongSnackbar_andKeepsTheRow() {
        icons.outcome = SwitchOutcome.WriteFailed
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)

        compose.onNodeWithTag(CONFIRM).performClick()

        AppIconUi.awaitGone(compose, CONFIRMATION)
        assertLongSnackbar(STORAGE_FULL)
        row().assert(hasText(DEFAULT))
        assertEquals(AppIcon.Default, scene.settings.settings.value?.appIcon)
        assertEquals(Lifecycle.State.RESUMED, activityState())
    }

    @Test
    fun notSwitched_showsTheFailedTextInALongSnackbar_andTheActivityStaysResumed() {
        icons.outcome = SwitchOutcome.NotSwitched
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)

        compose.onNodeWithTag(CONFIRM).performClick()

        AppIconUi.awaitGone(compose, CONFIRMATION)
        assertLongSnackbar(FAILED)
        assertEquals(Lifecycle.State.RESUMED, activityState())
        assertEquals(1, icons.switches.size)
        row().assert(hasText(DEFAULT))
    }

    @Test
    fun whileTheSwitchRuns_bothButtonsAreDisabled_andBackDoesNotClose() {
        val running = CompletableDeferred<Unit>()
        icons.gate = running
        icons.outcome = SwitchOutcome.NotSwitched // so that the activity stays for the last check
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)

        compose.onNodeWithTag(CONFIRM).performClick()

        compose.waitUntil("the confirmation is busy", GateUi.TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(CONFIRM) and isNotEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        cancelButton().assertIsNotEnabled()
        ui.pressBack()
        compose.waitForIdle()
        compose.onNodeWithTag(CONFIRMATION).assertExists()
        assertEquals("one switch", 1, icons.switches.size)

        running.complete(Unit)
        AppIconUi.awaitGone(compose, CONFIRMATION)
        ui.awaitText(FAILED)
    }

    @Test
    fun whileAPictureIsCopied_changeAndCloseIsDisabled() {
        openSettings()
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)

        scene.pictures.state.value = copying(PictureSlot.AfterUnlock)
        compose.waitUntil("Change and close is disabled", GateUi.TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(CONFIRM) and isNotEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        cancelButton().assertIsNotEnabled()

        scene.pictures.state.value = copying(null)
        compose.waitUntil("Change and close is enabled again", GateUi.TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(CONFIRM) and isNotEnabled()).fetchSemanticsNodes().isEmpty()
        }
        assertEquals(emptyList<FakeLauncherIcons.Switch>(), icons.switches)
    }

    @Test
    fun duringMaintenance_bothDialogsAreHidden_andComeBackAfterIt_withoutASwitch() {
        openSettings()
        val edits = scene.settings.edits
        for (dialog in listOf(LIST, CONFIRMATION)) {
            when (dialog) {
                LIST -> AppIconUi.openList(compose, ui)
                else -> AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)
            }

            scene.gate.moveTo(GateState.Maintenance(MaintenanceOp.Backup, Origin.Ready))
            AppIconUi.awaitGone(compose, dialog)

            // Hidden, not closed: it comes back unchanged once the overlay is gone.
            scene.gate.moveTo(GateState.Ready)
            ui.awaitTag(dialog)
            if (dialog == LIST) compose.onNodeWithTag(optionTag(AppIcon.Default)).assertIsSelected()
            cancelIn(dialog).performClick()
            AppIconUi.awaitGone(compose, dialog)
        }
        assertNothingDone(edits)
    }

    private fun openSettings() {
        scene.launch(GateState.Ready)
        ui.awaitShell()
        AppIconUi.openSettings(compose, ui)
    }

    private fun row(): SemanticsNodeInteraction = compose.onNodeWithTag(ROW).performScrollTo()

    private fun cancelIn(dialog: String): SemanticsNodeInteraction =
        compose.onNode(hasText(CANCEL) and hasClickAction() and hasAnyAncestor(hasTestTag(dialog)))

    private fun cancelButton(): SemanticsNodeInteraction = cancelIn(CONFIRMATION)

    private fun assertNothingDone(editsBefore: Int) {
        compose.waitForIdle()
        assertEquals("no write", editsBefore, scene.settings.edits)
        assertEquals("no switch", emptyList<FakeLauncherIcons.Switch>(), icons.switches)
    }

    /**
     * [text] still shows after a Short snackbar's time (ui.md § 2.4). One-sided, as in ThemeSettingsUiTest: the binding
     * check is the JVM `isError`, which `MessageEffect` shows as Long (SettingsViewModelTest).
     */
    private fun assertLongSnackbar(text: String) {
        ui.awaitText(text)
        compose.mainClock.advanceTimeBy(BEYOND_SHORT_MS)
        assertEquals("$text after $BEYOND_SHORT_MS ms", 1, ui.countText(text))
    }

    private fun activityState(): Lifecycle.State {
        var state: Lifecycle.State? = null
        scene.onActivity { state = it.lifecycle.currentState }
        return checkNotNull(state)
    }

    /** A tap near the top of the screen, below the status bar: on the scrim, outside the centered dialog. */
    private fun tapOutside() {
        val device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation())
        device.click(device.displayWidth / 2, device.displayHeight / 10)
    }

    private companion object {
        const val PICTURE_AFTER_ROW = "settings_picture_after"

        /** More than `SnackbarDuration.Short` with its animations, well under `Long` (ui.md § 2.4). */
        const val BEYOND_SHORT_MS = 6_000L

        // Literals copied from ui.md § 11.
        const val ABOUT = "About"
        const val STORAGE_FULL = "Not enough free storage, so nothing was changed. Free up some space and try again."

        /** No picture in either slot, [slot] being copied. */
        fun copying(slot: PictureSlot?) =
            Pictures(FakeBackgroundPictures.NONE, FakeBackgroundPictures.NONE, busySlot = slot)
    }
}

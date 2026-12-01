package com.doro.organizer.ui

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onLast
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.toSize
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.model.EntityKind
import com.doro.organizer.pictures.PictureSlotState
import com.doro.organizer.pictures.PictureStatus
import com.doro.organizer.pictures.Pictures
import com.doro.organizer.security.FingerprintAvailability
import com.doro.organizer.security.SlotOffer
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Resume
import com.doro.organizer.testing.EditorUi
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.ListWindow
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.TAB_LABELS
import com.doro.organizer.testing.assertNotCutOff
import com.doro.organizer.testing.assertTouchTarget
import com.doro.organizer.testing.atFontScale
import com.doro.organizer.testing.dialogCatalog
import com.doro.organizer.testing.hideActivityKeyboard
import com.doro.organizer.testing.hideDialogKeyboard
import com.doro.organizer.testing.showDialog
import com.doro.organizer.testing.textLayout
import com.doro.organizer.testing.visitListWindows
import com.doro.organizer.testing.visitShellDialogs
import com.doro.organizer.ui.settings.KeyFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.experimental.runners.Enclosed
import org.junit.runner.RunWith

/**
 * testing.md I-35 (DEC-54, DEC-55; ui.md § 12): every clickable node of the rows, the calendar, the editor, the gate
 * screens and every dialog, sheet and menu has a touch target of at least 48 × 48 dp; at 200 % font scale the spec
 * strings stay displayed, the create button and the checkboxes stay reachable, and the buttons of the fingerprint
 * set-up offer, the kekBroken notice and the recovery screens' "Restore from backup" stay whole, and so do People's
 * overflow menu and its rename dialog (DEC-113), a new note's menu and its template dialog (DEC-120), the Settings rows
 * "Picture before unlock" and "Picture after unlock", and the lock, password and Forgot password screens on their panel
 * over the before-unlock picture (DEC-118); a row is one merged node and its checkbox a separate node with
 * `Role.Checkbox`. The font scale is set in the activity's configuration (`atFontScale`), which also reaches the dialog
 * windows.
 *
 * testing.md I-68 (DEC-116; ui.md § 8.1, § 12.2): the title of every dialog and sheet window that `visitListWindows`,
 * `visitShellDialogs` and `dialogCatalog` open is a heading, so TalkBack's heading navigation reaches it.
 */
@RunWith(Enclosed::class)
class AccessibilityTest {
    @RunWith(AndroidJUnit4::class)
    class Lists : ListComposeTest() {
        @Test
        fun rowsCalendarEditorAndTheirDialogsSheetsAndMenus_everyClickable_hasA48dpTouchTarget() =
            visitListWindows { name, _ -> ui.assertEveryClickableHasATouchTarget(name) }

        /** I-68: every window of the `ListWindow.Dialog` stops, the date filter sheet below its end picker included. */
        @Test
        fun listAndEditorDialogsAndSheets_everyTitle_isAHeading() {
            val titles = TitleHeadings()
            visitListWindows { name, window -> if (window == ListWindow.Dialog) titles.check(compose, name) }
            titles.assertEveryOneIsAHeading(windows = LIST_DIALOG_WINDOWS)
        }

        @Test
        fun aRow_isOneMergedNode_andItsCheckbox_aSeparateCheckboxNode() {
            var id = 0L
            startWith { id = note(content = "Weekly sync\nBudget", createdAt = now) }
            awaitRow(id)

            val row = compose.onNodeWithTag(rowTag(id)).fetchSemanticsNode()
            val checkbox = compose.onNodeWithTag(checkboxTag(id)).fetchSemanticsNode()

            // The note has no link, so its description ends with "Orphaned" (ui.md § 12.1, § 3.7; DEC-27).
            val description = row.config.getOrNull(SemanticsProperties.ContentDescription)
            assertEquals(listOf("Weekly sync, Budget, $ORPHANED"), description)
            assertNull("the row reads its description, not its texts", row.config.getOrNull(SemanticsProperties.Text))
            val rowToggle = row.config.getOrNull(SemanticsProperties.ToggleableState)
            assertNull("the checkbox is not merged into the row", rowToggle)
            assertNotEquals(row.id, checkbox.id)
            assertEquals(Role.Checkbox, checkbox.config.getOrNull(SemanticsProperties.Role))
            assertEquals(ToggleableState.Off, checkbox.config.getOrNull(SemanticsProperties.ToggleableState))
        }

        @Test
        fun atTwiceTheFontScale_theSpecStringsStayDisplayed_andTheCreateButtonAndCheckboxesStayReachable() =
            atFontScale(2f) {
                val ids = mutableListOf<Long>()
                var overdueOrphan = 0L
                startWith {
                    overdueOrphan = note(content = "Call the bank", createdAt = now, date = today - 1)
                    ids += overdueOrphan
                    repeat(2) { ids += note(content = "Note $it", createdAt = now) }
                }
                ids.forEach(::awaitRow)

                for ((tag, label) in TAB_LABELS) compose.onNodeWithTag(tag).assertIsDisplayed().assert(hasText(label))
                compose.onNodeWithTag(FAB).assertIsDisplayed().assertTouchTarget()
                for (id in ids) {
                    compose.onNodeWithTag(checkboxTag(id)).performScrollTo().assertIsDisplayed().assertTouchTarget()
                }
                // The row's own texts are cleared from its semantics (ui.md § 12.1); its description carries them.
                compose.onNodeWithTag(rowTag(overdueOrphan)).performScrollTo().assertIsDisplayed()
                val description = rowDescription(overdueOrphan)
                assertTrue(description, description.endsWith(", $OVERDUE, $ORPHANED"))

                compose.onNodeWithTag(DATE_CHIP).performClick()
                ui.awaitText(UNDATED)
                assertWhole(compose.onNodeWithText(UNDATED, useUnmergedTree = true).assertIsDisplayed().textLayout())
                ui.pressBack()

                compose.onNodeWithTag(rowTag(overdueOrphan)).performClick()
                ui.awaitTag(EditorUi.CONTENT)
                compose.onNodeWithContentDescription(ASSOCIATE).performScrollTo().assertIsDisplayed()
                compose.onNodeWithTag(EDITOR_DATE).performScrollTo().assertIsDisplayed().assertTouchTarget()
                compose.onNodeWithContentDescription(BACK).performClick()

                awaitRow(overdueOrphan)
                compose.onNodeWithTag(SETTINGS_ACTION).performClick()
                ui.awaitTag(SETTINGS_LIST)
                for (row in listOf(BACKUP_ALL_DATA, RESTORE_FROM_BACKUP)) {
                    val text = compose.onNode(hasText(row), useUnmergedTree = true).performScrollTo()
                    assertWhole(text.assertIsDisplayed().textLayout())
                }
                compose.onNodeWithContentDescription(BACK).performClick()

                awaitRow(overdueOrphan)
                compose.onNodeWithContentDescription(SEARCH).performClick()
                compose.onNodeWithTag(SEARCH_FIELD).performTextInput("no such text")
                ui.awaitText(NO_DATA)
                assertWhole(compose.onNodeWithText(NO_DATA, useUnmergedTree = true).assertIsDisplayed().textLayout())
            }

        /**
         * People at twice the font scale (DEC-113; ui.md § 2.2, § 8.17): Search, Settings and "More options" stay
         * displayed with 48 dp touch targets, and so does the title button; the menu's two items stay whole; the rename
         * dialog's title, field and buttons, measured with its keyboard hidden, stay whole and reachable.
         */
        @Test
        fun atTwiceTheFontScale_theEntityMenuAndTheRenameDialog_stayWholeAndReachable() = atFontScale(2f) {
            var alice = 0L
            startWith(settings = { setRemembered(EntityKind.Person, alice) }) { alice = person("Alice", now) }
            compose.onNodeWithTag(TAB_PEOPLE).performClick()
            ui.awaitTag(ENTITY_MENU)

            compose.onNodeWithContentDescription(SEARCH).assertIsDisplayed().assertTouchTarget()
            compose.onNodeWithTag(SETTINGS_ACTION).assertIsDisplayed().assertTouchTarget()
            compose.onNodeWithTag(ENTITY_MENU).assertIsDisplayed().assertTouchTarget()
                .assert(hasContentDescription(MORE_OPTIONS))
            compose.onNode(titleButton("Alice")).assertIsDisplayed().assertTouchTarget()

            compose.onNodeWithTag(ENTITY_MENU).performClick()
            ui.awaitText(RENAME_ITEM)
            for (item in listOf(RENAME_ITEM, DELETE_ITEM)) {
                compose.onNode(hasText(item) and hasClickAction()).assertIsDisplayed().assertTouchTarget()
                assertWhole(compose.onNodeWithText(item, useUnmergedTree = true).textLayout())
            }
            compose.onNodeWithText(RENAME_ITEM).performClick()
            ui.awaitText(RENAME_PERSON)
            compose.hideDialogKeyboard()

            assertWhole(compose.onNodeWithText(RENAME_PERSON, useUnmergedTree = true).assertIsDisplayed().textLayout())
            val field = compose.onNodeWithTag(RENAME_FIELD).performScrollTo().assertIsDisplayed().assertTouchTarget()
            // As laid out, not clipped: a field cut off by the dialog does not pass.
            val dialog = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
            val node = field.fetchSemanticsNode()
            val fieldBounds = Rect(node.positionInRoot, node.size.toSize())
            val inside = fieldBounds.left >= dialog.left && fieldBounds.top >= dialog.top &&
                fieldBounds.right <= dialog.right && fieldBounds.bottom <= dialog.bottom
            assertTrue("the field $fieldBounds lies inside the dialog $dialog", inside)
            val label = hasText(NAME) and hasAnyAncestor(hasTestTag(RENAME_FIELD))
            assertWhole(compose.onNode(label, useUnmergedTree = true).assertIsDisplayed().textLayout())
            for (button in listOf(CANCEL, RENAME)) {
                compose.onNode(hasText(button) and hasClickAction()).assertIsDisplayed().assertTouchTarget()
                val text = hasText(button) and hasAnyAncestor(hasClickAction())
                assertWhole(compose.onNode(text, useUnmergedTree = true).textLayout())
            }
        }

        /**
         * testing.md I-86 (c), a new note's menu and the template dialog at twice the font scale (DEC-120; ui.md § 6.2,
         * § 8.21): the five items stay whole with 48 dp touch targets; the title stays whole; each of the six options,
         * scrolled into view, keeps its name and labels whole and its touch target; "Cancel" stays reachable.
         */
        @Test
        fun atTwiceTheFontScale_theNewNoteMenuAndTheTemplateDialog_stayWholeAndReachable() = atFontScale(2f) {
            startWith()
            editor.createNote()
            compose.hideActivityKeyboard(scene::onActivity)
            compose.onNodeWithContentDescription(EditorUi.MORE_OPTIONS).performClick()
            ui.awaitText(EditorUi.DELETE_NOTE)
            for (item in NEW_NOTE_MENU) {
                compose.onNodeWithText(item).performScrollTo().assertIsDisplayed().assertTouchTarget()
                assertWhole(compose.onNodeWithText(item, useUnmergedTree = true).textLayout())
            }

            compose.onNodeWithText(EditorUi.USE_TEMPLATE).performClick()
            ui.awaitText(EditorUi.TEMPLATE_TITLE)
            val title = compose.onNodeWithText(EditorUi.TEMPLATE_TITLE, useUnmergedTree = true)
            assertWhole(title.assertIsDisplayed().textLayout())
            for ((template, texts) in TEMPLATE_OPTIONS) {
                val tag = "template_option_$template"
                compose.onNodeWithTag(tag).performScrollTo().assertIsDisplayed().assertTouchTarget()
                for (text in texts) {
                    val inOption = hasText(text) and hasAnyAncestor(hasTestTag(tag))
                    assertWhole(compose.onNode(inOption, useUnmergedTree = true).assertIsDisplayed().textLayout())
                }
            }
            compose.onNode(hasText(CANCEL) and hasClickAction()).assertIsDisplayed().assertTouchTarget()
        }

        private companion object {
            const val FAB = "fab_create"
            const val SEARCH_FIELD = "search_field"
            const val DATE_CHIP = "chip_Date"
            const val EDITOR_DATE = "editor_date"
            const val SETTINGS_ACTION = "action_settings"
            const val SETTINGS_LIST = "settings_list"
            const val TAB_PEOPLE = "tab_Individual"

            // Literals copied from ui.md § 11.
            const val UNDATED = "Undated"
            const val ASSOCIATE = "Associate persons and projects"
            const val BACK = "Back"
            const val BACKUP_ALL_DATA = "Backup all data"
            const val RESTORE_FROM_BACKUP = "Restore from backup"
            const val RENAME_ITEM = "Rename…"
            const val DELETE_ITEM = "Delete…"
            const val RENAME_PERSON = "Rename person"
            const val NAME = "Name"
            const val RENAME = "Rename"
            const val CANCEL = "Cancel"
            val NEW_NOTE_MENU = listOf(
                EditorUi.USE_TEMPLATE,
                "Unlink person or project…",
                EditorUi.DELETE_PERSON,
                EditorUi.DELETE_PROJECT,
                EditorUi.DELETE_NOTE,
            )

            /** Each `BuiltInTemplate` by name, with its name and its labels as the dialog shows them (ui.md § 8.21). */
            val TEMPLATE_OPTIONS = listOf(
                "OneOnOne" to listOf("1:1", "Agreed, Follow-up, Topics"),
                "Meeting" to listOf("Meeting", "Outcomes, Actions, Purpose"),
                "Interview" to listOf("Interview", "Key points, Actions, Questions"),
                "Analysis" to listOf("Analysis", "Recommendation, Summary, Evidence"),
                "Decision" to listOf("Decision", "Decided, Context, Options"),
                "Risk" to listOf("Risk", "Mitigation, Impact, Likelihood"),
            )
        }
    }

    @RunWith(AndroidJUnit4::class)
    class Gates : ScriptedGateComposeTest() {
        @Test
        fun gateScreens_everyClickable_hasA48dpTouchTarget() {
            scene.lock.fingerprintAvailable = FingerprintAvailability.Available
            scene.launch(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
            ui.awaitPasswordScreen()
            ui.assertEveryClickableHasATouchTarget("password screen")

            ui.click(GateUi.FORGOT) // the sweep may have left the screen scrolled
            ui.awaitForgotScreen()
            ui.assertEveryClickableHasATouchTarget("Forgot password screen")

            scene.gate.moveTo(GateState.Locked(Resume.Ready))
            ui.awaitLockScreen()
            ui.assertEveryClickableHasATouchTarget("lock screen")

            scene.gate.moveTo(GateState.Corrupt)
            ui.awaitRecoveryScreen(CORRUPT_TITLE)
            ui.assertEveryClickableHasATouchTarget("Corrupt screen")

            scene.gate.moveTo(GateState.KeyUnavailable)
            ui.awaitRecoveryScreen(GateUi.KEY_UNAVAILABLE_TITLE)
            ui.assertEveryClickableHasATouchTarget("KeyUnavailable screen")

            scene.gate.moveTo(GateState.Opening(viaPassword = false, lockPending = false, transientError = true))
            ui.awaitText(OPEN_ERROR_TITLE)
            ui.assertEveryClickableHasATouchTarget("open error screen")
        }

        @Test
        fun dialogs_everyClickable_hasA48dpTouchTarget() {
            scene.launch(GateState.Ready)
            ui.awaitShell()
            visitShellDialogs { name -> ui.assertEveryClickableHasATouchTarget(name) }

            for (dialog in dialogCatalog(scene.time, app.container.dispatchers)) {
                showDialog(dialog.content)
                ui.assertEveryClickableHasATouchTarget(dialog.name)
            }
        }

        /** I-68: the four shell dialogs, then every dialog of the catalog, each shown alone. */
        @Test
        fun dialogs_everyTitle_isAHeading() {
            scene.launch(GateState.Ready)
            ui.awaitShell()
            val titles = TitleHeadings()
            visitShellDialogs { name -> titles.check(compose, name) }

            for (dialog in dialogCatalog(scene.time, app.container.dispatchers)) {
                showDialog(dialog.content)
                titles.check(compose, dialog.name)
            }
            titles.assertEveryOneIsAHeading(windows = GATES_DIALOG_WINDOWS)
        }

        @Test
        fun atTwiceTheFontScale_theOfferTheKekNoticeAndRestoreFromBackup_stayWholeAndReachable() = atFontScale(2f) {
            scene.lock.kekNotice.value = true
            scene.launch(GateState.Ready)

            ui.awaitTag(KEK_NOTICE)
            assertWholeButton(BACKUP_NOW, inside = KEK_NOTICE)
            assertWholeButton(OK, inside = KEK_NOTICE)

            scene.lock.kekNotice.value = false
            scene.lock.slotOffer.value = SlotOffer.Missing
            ui.awaitTag(SLOT_OFFER)
            assertWholeButton(SET_UP, inside = SLOT_OFFER_SETUP)
            assertWholeButton(NOT_NOW, inside = SLOT_OFFER_DISMISS)

            scene.lock.slotOffer.value = null
            scene.gate.moveTo(GateState.Corrupt)
            ui.awaitTag(RECOVERY_RESTORE)
            compose.onNodeWithTag(RECOVERY_RESTORE).performScrollTo()
            assertWholeButton(RESTORE_FROM_BACKUP, inside = RECOVERY_RESTORE)
        }

        /** The sweep over Settings with both picture rows and all four of their buttons (SPEC T42, T43). */
        @Test
        fun settingsWithThePictureRows_everyClickable_hasA48dpTouchTarget() {
            openSettingsWithPictures()
            ui.assertEveryClickableHasATouchTarget("Settings with the picture rows")
        }

        /**
         * ui.md § 9.9: at 200 % the picture rows' texts wrap whole, and "Choose" and "Remove" stay whole, each of the
         * four buttons with its 48 dp touch target.
         */
        @Test
        fun atTwiceTheFontScale_thePictureRows_stayWholeAndReachable() = atFontScale(2f) {
            openSettingsWithPictures()
            val rows = listOf(
                Triple(BEFORE_ROW, listOf(PICTURE_BEFORE, BEFORE_SUMMARY), "before"),
                Triple(AFTER_ROW, listOf(PICTURE_AFTER, AFTER_SUMMARY), "after"),
            )
            for ((row, texts, suffix) in rows) {
                for (text in texts + listOf(YOUR_PICTURE, STORAGE_NOTE)) {
                    val inRow = hasText(text) and hasAnyAncestor(hasTestTag(row))
                    val node = compose.onNode(inRow, useUnmergedTree = true)
                    assertWhole(node.performScrollTo().assertIsDisplayed().textLayout())
                }
                for ((tag, label) in listOf("picture_choose_$suffix" to CHOOSE, "picture_remove_$suffix" to REMOVE)) {
                    compose.onNodeWithTag(tag).performScrollTo()
                    assertWholeButton(label, inside = tag)
                }
            }
        }

        private fun openSettingsWithPictures() {
            scene.pictures.state.value = Pictures(
                PictureSlotState(PictureStatus.Chosen, bitmap = null),
                PictureSlotState(PictureStatus.Chosen, bitmap = null),
                busySlot = null,
            )
            scene.launch(GateState.Ready)
            ui.awaitShell()
            compose.onNodeWithTag(SETTINGS_ACTION).performClick()
            ui.awaitTag(BEFORE_ROW)
            ui.awaitTag(AFTER_ROW)
        }

        /**
         * ui.md § 10.1 (SPEC T43): at 200 % the lock, password and Forgot password screens keep every clickable at
         * 48 dp and their texts whole on the panel over the before-unlock picture, which the panel scrolls over.
         */
        @Test
        fun atTwiceTheFontScale_theGatePanel_keepsTheGateScreensWholeAndReachable() = atFontScale(2f) {
            val picture = Bitmap.createBitmap(PICTURE_SIDE, PICTURE_SIDE, Bitmap.Config.ARGB_8888)
            scene.pictures.state.value = Pictures(
                PictureSlotState(PictureStatus.Chosen, picture),
                PictureSlotState(PictureStatus.None, bitmap = null),
                busySlot = null,
            )
            scene.lock.fingerprintAvailable = FingerprintAvailability.Available
            scene.launch(GateState.Locked(Resume.Open))
            ui.awaitLockScreen()
            assertWholeOnThePanel(listOf(APP_NAME, GateUi.LOCKED_BODY))
            assertWholeButton(UNLOCK, inside = GATE_PANEL)
            ui.assertEveryClickableHasATouchTarget("lock screen on its panel")

            scene.gate.moveTo(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
            ui.awaitPasswordScreen()
            assertWholeOnThePanel(listOf(PASSWORD_TITLE, GateUi.PASSWORD_BODY))
            ui.assertEveryClickableHasATouchTarget("password screen on its panel")

            ui.click(GateUi.FORGOT)
            ui.awaitForgotScreen()
            ui.awaitTag(GateUi.FORGOT_RESET)
            assertWholeOnThePanel(listOf(FORGOT_BODY_FINGERPRINT, OR_START_OVER))
            ui.assertEveryClickableHasATouchTarget("Forgot password screen on its panel")
        }

        /** Each of [texts] lies on `gate_panel`, scrolled into view, displayed and not cut off. */
        private fun assertWholeOnThePanel(texts: List<String>) {
            ui.awaitTag(GATE_PANEL)
            for (text in texts) {
                val onPanel = hasText(text) and hasAnyAncestor(hasTestTag(GATE_PANEL))
                val node = compose.onNode(onPanel, useUnmergedTree = true)
                assertWhole(node.performScrollTo().assertIsDisplayed().textLayout())
            }
        }

        /** A dialog with three password fields stays usable at 200 %: its scrolling body reaches every field. */
        @Test
        fun atTwiceTheFontScale_aKeyChangeDialog_reachesEveryFieldAndItsButtons() = atFontScale(2f) {
            scene.launch(GateState.Ready)
            ui.awaitShell()
            val dialog = dialogCatalog(scene.time, app.container.dispatchers)
                .single { it.name == "key change ${KeyFlow.ChangePassword}" }
            showDialog(dialog.content)

            compose.onAllNodes(isPassword).onLast().performScrollTo().assertIsDisplayed().assertTouchTarget()
            for (button in listOf(CHANGE_PASSWORD, CANCEL)) {
                compose.onNode(hasText(button) and hasClickAction()).assertIsDisplayed().assertTouchTarget()
                val text = hasText(button) and hasAnyAncestor(hasClickAction())
                assertWhole(compose.onNode(text, useUnmergedTree = true).textLayout())
            }
        }

        /**
         * The button with [label], tagged [inside] or inside the node tagged [inside], is shown whole and is at least
         * 48 dp. Both lookups stay within [inside]: other buttons can show the same label, such as "Choose" and
         * "Remove" in both picture rows (ui.md § 9.9).
         */
        private fun assertWholeButton(label: String, inside: String) {
            val text = hasText(label) and hasAnyAncestor(hasTestTag(inside))
            assertWhole(compose.onNode(text, useUnmergedTree = true).assertIsDisplayed().textLayout())
            // A node is not its own ancestor, so the button that carries the tag itself needs the first matcher.
            val inScope = hasTestTag(inside) or hasAnyAncestor(hasTestTag(inside))
            compose.onNode(hasText(label) and hasClickAction() and inScope).assertTouchTarget()
        }

        private companion object {
            const val KEK_NOTICE = "kek_notice"
            const val SLOT_OFFER = "slot_offer"
            const val SLOT_OFFER_SETUP = "slot_offer_setup"
            const val SLOT_OFFER_DISMISS = "slot_offer_dismiss"
            const val RECOVERY_RESTORE = "recovery_restore"
            const val SETTINGS_ACTION = "action_settings"
            const val BEFORE_ROW = "settings_picture_before"
            const val AFTER_ROW = "settings_picture_after"
            const val GATE_PANEL = "gate_panel"
            const val UNLOCK = "Unlock"
            const val PICTURE_SIDE = 16

            val isPassword = SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)

            // Literals copied from ui.md § 11.
            const val CORRUPT_TITLE = "The database is damaged"
            const val OPEN_ERROR_TITLE = "The database could not be opened"
            const val BACKUP_NOW = "Back up now"
            const val OK = "OK"
            const val SET_UP = "Set up"
            const val NOT_NOW = "Not now"
            const val RESTORE_FROM_BACKUP = "Restore from backup"
            const val CHANGE_PASSWORD = "Change password"
            const val CANCEL = "Cancel"
            const val PICTURE_BEFORE = "Picture before unlock"
            const val PICTURE_AFTER = "Picture after unlock"
            const val BEFORE_SUMMARY = "Shows on the lock and password screens, which appear only with the biometric " +
                "lock or a startup password. Anyone holding the phone sees it there."
            const val APP_NAME = "Doro Organizer"
            const val PASSWORD_TITLE = "Enter your password"
            const val FORGOT_BODY_FINGERPRINT =
                "You can set a new startup password with your fingerprint. Your notes stay as they are."
            const val OR_START_OVER = "Or start over"
            const val YOUR_PICTURE = "Your picture"
            const val AFTER_SUMMARY = "Shows faintly behind the lists of the five tabs."
            const val STORAGE_NOTE = "Kept on this phone without the app's encryption, and not in backups."
            const val CHOOSE = "Choose"
            const val REMOVE = "Remove"
        }
    }

    private companion object {
        // The dialog windows testing.md I-68 names, so a visit that stops opening one fails (DEC-116: a dialog that
        // no visitor opens goes unchecked).
        const val GATES_DIALOG_WINDOWS = 29
        const val LIST_DIALOG_WINDOWS = 14

        /** Laid out at twice the font scale and not cut off (ui.md § 12.5). */
        fun assertWhole(layout: TextLayoutResult) {
            assertEquals(2f, layout.layoutInput.density.fontScale)
            layout.assertNotCutOff()
        }

        /**
         * I-68 over the visits of one test. [check] looks at every open dialog window, a node with `IsDialog` and its
         * descendants in the unmerged tree, and takes its topmost text of non-zero size as the window's title, since
         * every title of the app sits above its window's other texts. The top is the unclipped `positionInRoot`, so
         * a title that a visit left scrolled out of its sheet (`performScrollTo`) still counts as the title. A visit
         * without a dialog window fails at once.
         */
        class TitleHeadings {
            private var checked = 0
            private val notHeadings = mutableListOf<String>()

            fun check(compose: SemanticsNodeInteractionsProvider, name: String) {
                val open = compose.onAllNodes(isDialog(), useUnmergedTree = true).fetchSemanticsNodes()
                assertTrue("$name: no dialog window is open", open.isNotEmpty())
                checked += open.size
                for (window in open) {
                    val title = window.texts()
                        .filter { it.size.width > 0 && it.size.height > 0 }
                        .minByOrNull { it.positionInRoot.y }
                    when {
                        title == null -> notHeadings += "$name: no text"
                        SemanticsProperties.Heading !in title.config ->
                            notHeadings += "$name: ${title.config[SemanticsProperties.Text].joinToString()}"
                    }
                }
            }

            /** The one assertion of a test: every title is a heading, over exactly [windows] dialog windows. */
            fun assertEveryOneIsAHeading(windows: Int) = assertEquals(
                "dialog and sheet titles that are no heading, and the windows checked (I-68)",
                emptyList<String>() to windows,
                notHeadings.toList() to checked,
            )
        }

        /** This node and its descendants that carry a text. */
        fun SemanticsNode.texts(): Sequence<SemanticsNode> = sequence {
            if (SemanticsProperties.Text in config) yield(this@texts)
            for (child in children) yieldAll(child.texts())
        }
    }
}

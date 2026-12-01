package com.doro.organizer.ui.editor

import androidx.compose.material3.DividerDefaults
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.withKeyDown
import androidx.compose.ui.text.TextRange
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.model.EntityKind
import com.doro.organizer.model.Perspective
import com.doro.organizer.testing.EditorUi
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.hideActivityKeyboard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-86 (b), the template entry over the real app (ui.md § 6.2, § 6.13, § 6.15, § 8.21; DEC-120 (3)–(5)): a
 * new note's ⋮ menu starts with "Use template…" and a divider, a stored note's has the four §3 items only; a pick fills
 * the outline, puts the cursor after the name, focuses the content and shows the keyboard once; typed text disables the
 * item; an untouched template note is not kept on Back while Save keeps it; the tab's prefill stays; the dialog
 * survives a rotation; Cancel changes nothing and leaves the keyboard down; Ctrl+Z back to the outline of the first of
 * two picks offers the item again and Back keeps nothing (DEC-120 (11)). A check that the keyboard stays down runs
 * once the activity window has focus again, when the focus effect could run. Literals copied from ui.md § 11 and
 * § 6.15.
 */
@RunWith(AndroidJUnit4::class)
class TemplateUiTest : ListComposeTest() {
    @Test
    fun aNewNotesMenu_startsWithUseTemplate_enabled() {
        startWith()
        editor.createNote()

        openEditorMenu()

        assertEquals(listOf(EditorUi.USE_TEMPLATE) + STORED_NOTE_MENU, menuItems())
        compose.onNodeWithText(EditorUi.USE_TEMPLATE).assertIsEnabled()
        // The divider below "Use template…" (ui.md § 6.2, § 6.15): a gap of at least its thickness, where items touch.
        val thickness = with(compose.density) { DividerDefaults.Thickness.toPx() }
        assertTrue(gapBetween(EditorUi.USE_TEMPLATE, UNLINK) >= thickness)
        assertEquals(0f, gapBetween(EditorUi.DELETE_PERSON, EditorUi.DELETE_PROJECT), GAP_TOLERANCE_PX)
    }

    @Test
    fun aStoredNotesMenu_hasTheFourItems_andNoUseTemplate() {
        var id = 0L
        startWith { id = note(content = "", createdAt = now) }
        awaitRow(id)
        ui.click(rowTag(id))
        ui.awaitTag(EditorUi.CONTENT)

        openEditorMenu()

        assertEquals(STORED_NOTE_MENU, menuItems())
    }

    @Test
    fun aPick_fillsTheOutline_withTheCursorAfterTheName_andFocusesTheContentWithTheKeyboard() {
        startWith()
        editor.createNote()

        pickTemplate(DECISION)

        assertEquals(DECISION_OUTLINE, editor.contentText())
        assertEquals(TextRange(DECISION_CURSOR), contentSelection())
        awaitContentFocusedWithKeyboard()
    }

    @Test
    fun typedText_disablesTheItem_andBackKeepsTheNoteWithItsOutline() {
        startWith()
        editor.createNote()
        pickTemplate(DECISION)
        awaitContentFocusedWithKeyboard()

        compose.onNodeWithTag(EditorUi.CONTENT).performTextInput("QA")
        compose.hideActivityKeyboard(scene::onActivity)
        openEditorMenu()
        compose.onNodeWithText(EditorUi.USE_TEMPLATE).assertIsNotEnabled()
        ui.pressBack()
        compose.waitUntil(GateUi.TIMEOUT_MS) { menuItems().isEmpty() }
        awaitDetachedWork { compose.onNodeWithContentDescription(BACK).performClick() }

        val id = count("SELECT MAX(id) FROM notes")
        assertEquals(1L, noteCount())
        awaitRow(id)
        val description = rowDescription(id)
        assertTrue(description, description.startsWith("Decision – QA, "))
        assertTrue(description, "Decided:" in description && "Context:" in description)
    }

    @Test
    fun anUntouchedTemplate_isNotKeptOnBack_butSaveKeepsIt() {
        startWith()
        editor.createNote()
        pickTemplate(MEETING)
        awaitDetachedWork { compose.onNodeWithContentDescription(BACK).performClick() }
        assertEquals(0L, noteCount())

        ui.awaitShell()
        editor.createNote()
        pickTemplate(RISK)
        awaitDetachedWork { compose.onNodeWithContentDescription(SAVE).performClick() }

        val id = count("SELECT MAX(id) FROM notes")
        assertEquals(1L, noteCount())
        awaitRow(id)
        val description = rowDescription(id)
        assertTrue(description, description.startsWith("Risk –, "))
    }

    @Test
    fun fromPeople_aPickKeepsThePersonChip_andBackKeepsNothing() {
        var alice = 0L
        startWith(settings = { setRemembered(EntityKind.Person, alice) }) { alice = person("Alice", now) }
        openTab(Perspective.Individual)
        ui.awaitTag(ENTITY_MENU)
        editor.createNote()
        ui.awaitDescription(REMOVE_ALICE)

        pickTemplate(ONE_ON_ONE)

        assertEquals(ONE_ON_ONE_OUTLINE, editor.contentText())
        compose.onNodeWithContentDescription(REMOVE_ALICE).assertExists()
        awaitDetachedWork { compose.onNodeWithContentDescription(BACK).performClick() }
        assertEquals(0L, noteCount())
    }

    @Test
    fun theDialog_survivesARotation_andAPickThenWorks() {
        startWith()
        editor.createNote()
        openTemplateDialog()

        scene.recreateActivity()
        ui.awaitText(EditorUi.TEMPLATE_TITLE)
        chooseTemplate(DECISION)

        assertEquals(DECISION_OUTLINE, editor.contentText())
        assertEquals(TextRange(DECISION_CURSOR), contentSelection())
        awaitContentFocusedWithKeyboard()
    }

    @Test
    fun cancel_leavesTheContentEmpty_andTheFieldUnfocused_withTheKeyboardDown() {
        startWith()
        editor.createNote()
        openTemplateDialog()
        awaitKeyboardHidden()

        compose.onNodeWithText(EditorUi.CANCEL).performClick()
        awaitTemplateDialogGone()

        assertKeyboardStaysDown()
        assertEquals("", editor.contentText())
        compose.onNodeWithTag(EditorUi.CONTENT).assertIsNotFocused()
    }

    @Test
    fun afterAPickWhoseFocusWasTaken_aRotation_doesNotRaiseTheKeyboardAgain() {
        startWith()
        editor.createNote()
        pickTemplate(DECISION)
        awaitContentFocusedWithKeyboard()
        compose.hideActivityKeyboard(scene::onActivity)

        scene.recreateActivity()
        ui.awaitTag(EditorUi.CONTENT)

        assertKeyboardStaysDown()
        assertEquals(DECISION_OUTLINE, editor.contentText())
    }

    /**
     * T47-CR-2 (DEC-120 (11), SPEC T50): "x" typed and cleared leaves two steps of the user's own, so both picks keep
     * the history (DEC-120 (4)); Ctrl+Z through foundation's key handler then brings back the first pick's outline,
     * which is untouched. The key input goes straight to the view, so touch mode stays as it is (testing.md § 1).
     */
    @Test
    fun ctrlZBackToTheFirstOfTwoPicks_offersTheItemAgain_andBackKeepsNothing() {
        startWith()
        editor.createNote()
        compose.onNodeWithTag(EditorUi.CONTENT).performTextInput("x")
        compose.onNodeWithTag(EditorUi.CONTENT).performTextClearance()
        pickTemplate(DECISION)
        awaitContentFocusedWithKeyboard()
        pickTemplate(MEETING)
        awaitContentFocusedWithKeyboard()

        compose.onNodeWithTag(EditorUi.CONTENT).performKeyInput { withKeyDown(Key.CtrlLeft) { pressKey(Key.Z) } }
        compose.waitUntil("Decision's outline is back", GateUi.TIMEOUT_MS) {
            editor.contentText() == DECISION_OUTLINE
        }

        compose.hideActivityKeyboard(scene::onActivity)
        openEditorMenu()
        compose.onNodeWithText(EditorUi.USE_TEMPLATE).assertIsEnabled()
        ui.pressBack()
        compose.waitUntil(GateUi.TIMEOUT_MS) { menuItems().isEmpty() }
        awaitDetachedWork { compose.onNodeWithContentDescription(BACK).performClick() }
        assertEquals(0L, noteCount())
    }

    /** The vertical gap between the menu items showing [upper] and [lower], in pixels. */
    private fun gapBetween(upper: String, lower: String): Float = menuItem(lower).top - menuItem(upper).bottom

    private fun menuItem(text: String): Rect =
        compose.onNode(hasText(text) and hasAnyAncestor(isPopup())).fetchSemanticsNode().boundsInRoot

    private companion object {
        const val DECISION = "Decision"
        const val MEETING = "Meeting"
        const val RISK = "Risk"
        const val ONE_ON_ONE = "OneOnOne"

        /** Item bounds are laid out in whole pixels; half a pixel absorbs float rounding only. */
        const val GAP_TOLERANCE_PX = 0.5f

        // Literals copied from ui.md § 11.
        const val BACK = "Back"
        const val SAVE = "Save"
        const val REMOVE_ALICE = "Remove Alice"
        const val UNLINK = "Unlink person or project…"
        val STORED_NOTE_MENU = listOf(
            UNLINK,
            EditorUi.DELETE_PERSON,
            EditorUi.DELETE_PROJECT,
            EditorUi.DELETE_NOTE,
        )
    }
}

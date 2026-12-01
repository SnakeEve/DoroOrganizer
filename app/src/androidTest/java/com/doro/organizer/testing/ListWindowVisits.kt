package com.doro.organizer.testing

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.doro.organizer.model.Perspective
import com.doro.organizer.testing.ListComposeTest.Companion.ENTITY_MENU

/** What [visitListWindows] stops at: a screen of the activity window, a dialog or sheet window, or a menu popup. */
enum class ListWindow { Screen, Dialog, Menu }

/**
 * Plants a note dated yesterday and linked to a person and a project, a done note and an empty note, then opens one
 * after another every screen, dialog, sheet and menu of the list (ui.md § 3–§ 5) and of the editor (ui.md § 6) and
 * calls [visit] in each while it is shown: All, the date filter sheet and its end picker, Calendar and its range
 * picker, the selection menu, Set date, the remove-date confirmation that replaces it (DEC-36), batch delete, the
 * editor, its date picker, its menu, the unlink sheet, the delete-note and delete-person dialogs, a new note's menu
 * with "Use template…" and its template dialog (DEC-120), then the People tab's overflow menu with its rename and
 * delete dialogs (DEC-113). The new note's keyboard ([hideActivityKeyboard]) and the rename dialog's
 * ([hideDialogKeyboard]) are awaited and hidden first, so a visit measures a fixed layout; the new note is left
 * untouched, so it adds no row. Each window is closed, or replaced as Set date is by its remove-date confirmation
 * (DEC-36), before the next opens.
 */
fun ListComposeTest.visitListWindows(visit: (name: String, window: ListWindow) -> Unit) {
    var linked = 0L
    var alice = 0L
    startWith {
        linked = note(content = "Weekly sync\nBudget", createdAt = now, date = today - 1)
        alice = person("Alice", now)
        linkPerson(linked, alice)
        linkProject(linked, project("Alpha", now))
        note(content = "Done", createdAt = now, checkedAt = now)
        note(content = "", createdAt = now)
    }
    awaitRow(linked)
    visit("All", ListWindow.Screen)

    ui.click(DATE_CHIP) // a visit may leave the chip row scrolled (the touch-target sweep)
    ui.awaitText(FILTER_BY_DATE)
    visit("date filter sheet", ListWindow.Dialog)
    ui.click(compose.onNodeWithText(FROM)) // a visit may leave the sheet scrolled (the touch-target sweep)
    awaitButton(CANCEL)
    visit("date filter end picker", ListWindow.Dialog)
    closeWith(CANCEL)
    compose.onNode(hasText(DONE) and hasClickAction()).performClick()
    awaitNoText(FILTER_BY_DATE)

    openTab(Perspective.Date)
    ui.awaitTag(MONTH_GRID)
    visit("Calendar", ListWindow.Screen)
    compose.onNodeWithText(SELECT_RANGE).performClick()
    awaitButton(CANCEL)
    visit("range picker", ListWindow.Dialog)
    closeWith(CANCEL)

    openTab(Perspective.All)
    awaitRow(linked)
    longPress(linked)
    ui.awaitText(ListComposeTest.selectedTitle(1))
    tapAction(ListComposeTest.MORE_OPTIONS)
    ui.awaitText(ListComposeTest.SET_DATE)
    visit("selection menu", ListWindow.Menu)
    compose.onNodeWithText(ListComposeTest.SET_DATE).performClick()
    ui.awaitText(SET_DATE_TITLE)
    visit("Set date", ListWindow.Dialog)
    // The picker's buttons sit in no scrolling container, so GateUi.click's performScrollTo fails there
    // (testing.md § 7, window fixtures).
    compose.onNode(hasText(REMOVE_DATE) and hasClickAction()).performClick()
    ui.awaitText(REMOVE_DATE_TITLE)
    visit("remove date", ListWindow.Dialog)
    closeWith(CANCEL)
    tapAction(ListComposeTest.MORE_OPTIONS)
    ui.awaitText(ListComposeTest.DELETE)
    compose.onNodeWithText(ListComposeTest.DELETE).performClick()
    ui.awaitText(BATCH_DELETE_TITLE)
    visit("batch delete", ListWindow.Dialog)
    closeWith(CANCEL)
    tapAction(ListComposeTest.EXIT_SELECTION)
    awaitNoSelection()

    ui.click(ListComposeTest.rowTag(linked)) // a visit may leave the list scrolled (the touch-target sweep)
    ui.awaitTag(EditorUi.CONTENT)
    visit("editor", ListWindow.Screen)
    ui.click(EDITOR_DATE) // a visit may leave the editor scrolled (the touch-target sweep)
    awaitButton(CANCEL)
    visit("editor date picker", ListWindow.Dialog)
    closeWith(CANCEL)
    compose.onNodeWithContentDescription(EditorUi.MORE_OPTIONS).performClick()
    ui.awaitText(EditorUi.DELETE_NOTE)
    visit("editor menu", ListWindow.Menu)
    compose.onNodeWithText(UNLINK_ITEM).performClick()
    ui.awaitText(UNLINK_TITLE)
    visit("unlink sheet", ListWindow.Dialog)
    // Alice and Alpha are still linked, so the sheet has no "Done" (ui.md § 6.10); a user closes it with Back.
    ui.pressBack()
    awaitNoText(UNLINK_TITLE)
    editor.menu(EditorUi.DELETE_NOTE)
    ui.awaitText(DELETE_NOTE_TITLE)
    visit("delete note", ListWindow.Dialog)
    closeWith(CANCEL)
    editor.menu(EditorUi.DELETE_PERSON)
    ui.awaitTag(pickerRowTag(alice))
    compose.onNodeWithTag(pickerRowTag(alice)).performClick()
    ui.awaitText(DELETE_ALICE_TITLE)
    visit("delete person", ListWindow.Dialog)
    closeWith(CANCEL)

    compose.onNodeWithContentDescription(BACK).performClick()
    awaitRow(linked)
    editor.createNote()
    compose.hideActivityKeyboard(scene::onActivity)
    compose.onNodeWithContentDescription(EditorUi.MORE_OPTIONS).performClick()
    ui.awaitText(EditorUi.USE_TEMPLATE)
    visit("new note menu", ListWindow.Menu)
    compose.onNodeWithText(EditorUi.USE_TEMPLATE).performClick()
    ui.awaitText(EditorUi.TEMPLATE_TITLE)
    visit("template dialog", ListWindow.Dialog)
    closeWith(CANCEL)
    compose.onNodeWithContentDescription(BACK).performClick()
    awaitRow(linked)
    openTab(Perspective.Individual)
    ui.awaitTag(pickerRowTag(alice))
    compose.onNodeWithTag(pickerRowTag(alice)).performClick()
    awaitRow(linked)
    compose.onNodeWithTag(ENTITY_MENU).performClick()
    ui.awaitText(RENAME_ITEM)
    visit("entity menu", ListWindow.Menu)
    compose.onNodeWithText(RENAME_ITEM).performClick()
    ui.awaitText(RENAME_TITLE)
    compose.hideDialogKeyboard()
    visit("rename dialog", ListWindow.Dialog)
    closeWith(CANCEL)
    compose.onNodeWithTag(ENTITY_MENU).performClick()
    ui.awaitText(DELETE_ITEM)
    compose.onNodeWithText(DELETE_ITEM).performClick()
    ui.awaitText(DELETE_ALICE_TITLE)
    visit("tab delete dialog", ListWindow.Dialog)
    closeWith(CANCEL)
}

private fun ListComposeTest.awaitButton(text: String) = compose.waitUntil(GateUi.TIMEOUT_MS) {
    compose.onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isNotEmpty()
}

/** Taps the button [text] of the open dialog and waits until it is gone. */
private fun ListComposeTest.closeWith(text: String) {
    compose.onNode(hasText(text) and hasClickAction()).performClick()
    compose.waitUntil(GateUi.TIMEOUT_MS) {
        compose.onAllNodes(hasText(text) and hasClickAction()).fetchSemanticsNodes().isEmpty()
    }
}

private fun ListComposeTest.awaitNoText(text: String) = compose.waitUntil(GateUi.TIMEOUT_MS) {
    compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()
}

private const val DATE_CHIP = "chip_Date"
private const val MONTH_GRID = "month_grid"
private const val EDITOR_DATE = "editor_date"

// Literals copied from ui.md § 11.
private const val FILTER_BY_DATE = "Filter by date"
private const val FROM = "From"
private const val DONE = "Done"
private const val CANCEL = "Cancel"
private const val SELECT_RANGE = "Select range"
private const val SET_DATE_TITLE = "Set date"
private const val REMOVE_DATE = "Remove date"
private const val REMOVE_DATE_TITLE = "Remove the date from 1 note?"
private const val BATCH_DELETE_TITLE = "Delete 1 note?"
private const val UNLINK_ITEM = "Unlink person or project…"
private const val UNLINK_TITLE = "Unlink person or project"
private const val DELETE_NOTE_TITLE = "Delete this note?"
private const val DELETE_ALICE_TITLE = "Delete person \"Alice\"?"
private const val BACK = "Back"
private const val RENAME_ITEM = "Rename…"
private const val DELETE_ITEM = "Delete…"
private const val RENAME_TITLE = "Rename person"

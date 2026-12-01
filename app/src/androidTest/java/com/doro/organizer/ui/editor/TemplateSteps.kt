package com.doro.organizer.ui.editor

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextRange
import com.doro.organizer.testing.EditorUi
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.imeVisibleOn
import org.junit.Assert.assertFalse

// The steps of the template tests (testing.md I-86 (b), L-63) over the real editor (ui.md § 6.2, § 6.15, § 8.21).

/** Opens the editor's ⋮ menu and waits for its last item, "Delete note", so every item is composed. */
internal fun ListComposeTest.openEditorMenu() {
    compose.onNodeWithContentDescription(EditorUi.MORE_OPTIONS).performClick()
    ui.awaitText(EditorUi.DELETE_NOTE)
}

/** The texts of the open menu's items, top first (one merged node per `DropdownMenuItem`). */
internal fun ListComposeTest.menuItems(): List<String> =
    compose.onAllNodes(hasAnyAncestor(isPopup()) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Text))
        .fetchSemanticsNodes()
        .sortedBy { it.positionInRoot.y }
        .map { it.config[SemanticsProperties.Text].joinToString() }

/** "Use template…" from a new note's menu, then waits for the template dialog. */
internal fun ListComposeTest.openTemplateDialog() {
    openEditorMenu()
    compose.onNodeWithText(EditorUi.USE_TEMPLATE).performClick()
    ui.awaitText(EditorUi.TEMPLATE_TITLE)
}

/** Taps the option of the open template dialog for the [BuiltInTemplate] named [template]; waits until it is gone. */
internal fun ListComposeTest.chooseTemplate(template: String) {
    ui.click("template_option_$template")
    awaitTemplateDialogGone()
}

/** Opens the template dialog and picks [template] there. */
internal fun ListComposeTest.pickTemplate(template: String) {
    openTemplateDialog()
    chooseTemplate(template)
}

internal fun ListComposeTest.awaitTemplateDialogGone() = compose.waitUntil(GateUi.TIMEOUT_MS) {
    compose.onAllNodesWithText(EditorUi.TEMPLATE_TITLE).fetchSemanticsNodes().isEmpty()
}

/** The selection of the content field. */
internal fun ListComposeTest.contentSelection(): TextRange =
    compose.onNodeWithTag(EditorUi.CONTENT).fetchSemanticsNode().config[SemanticsProperties.TextSelectionRange]

/** Waits until the content field has focus and the activity's insets show the soft keyboard (DEC-120 (4)). */
internal fun ListComposeTest.awaitContentFocusedWithKeyboard() {
    compose.waitUntil("the content field is focused", GateUi.TIMEOUT_MS) {
        compose.onNodeWithTag(EditorUi.CONTENT).fetchSemanticsNode().config
            .getOrElse(SemanticsProperties.Focused) { false }
    }
    compose.waitUntil("the soft keyboard is shown", GateUi.TIMEOUT_MS) { imeVisibleOn(scene::onActivity) }
}

/**
 * Waits until the activity window has focus again, then for idle: the editor's focus effect is keyed on window focus
 * (DEC-120 (4)), so only from here can a check that the content stays unfocused, or the keyboard down, fail.
 */
internal fun ListComposeTest.awaitActivityWindowFocused() {
    compose.waitUntil("the activity window has focus", GateUi.TIMEOUT_MS) {
        var focused = false
        scene.onActivity { focused = it.hasWindowFocus() }
        focused
    }
    compose.waitForIdle()
}

/** Once the activity window has focus again ([awaitActivityWindowFocused]), the keyboard is down (ui.md § 6.13). */
internal fun ListComposeTest.assertKeyboardStaysDown() {
    awaitActivityWindowFocused()
    assertFalse("the soft keyboard came up", imeVisibleOn(scene::onActivity))
}

/** Waits until the soft keyboard of the activity window is down, as a dialog or menu leaves it (ui.md § 6.13). */
internal fun ListComposeTest.awaitKeyboardHidden() =
    compose.waitUntil("the soft keyboard is hidden", GateUi.TIMEOUT_MS) { !imeVisibleOn(scene::onActivity) }

/** The number of notes in the open database. */
internal fun ListComposeTest.noteCount(): Long = count("SELECT COUNT(*) FROM notes")

// Literals copied from ui.md § 6.15 (the English outlines; `\n` is `LINE_BREAK`).
internal const val DECISION_OUTLINE = "Decision – \nDecided: \nContext: \nOptions: "
internal const val ONE_ON_ONE_OUTLINE = "1:1 – \nAgreed: \nFollow-up: \nTopics: "

/** The end of line 1 of the Decision outline, where a pick leaves the cursor. */
internal const val DECISION_CURSOR = 11

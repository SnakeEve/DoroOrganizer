package com.doro.organizer.ui.editor

import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.model.KeyMode
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Resume
import com.doro.organizer.testing.EditorUi
import com.doro.organizer.testing.GateScene
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.hideActivityKeyboard
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md L-63, a template note across lifecycle events (DEC-37 as amended, DEC-58, DEC-66, DEC-120 (5); ui.md
 * § 6.15): after process death an untouched outline comes back with its cursor and its menu item enabled and is not
 * kept, a typed one is; Home keeps a typed template note and no untouched one; a lock with the template dialog open,
 * in the phone's order (the activity stops, then the process, security.md § 7.7), keeps nothing and prompts only once
 * the activity resumes, the dialog is back after the unlock, and a pick then Back keeps nothing. A pick whose focus
 * request is still pending when the activity stops raises no keyboard after the return (DEC-120 (4), ui.md § 6.13).
 */
@RunWith(AndroidJUnit4::class)
class TemplateLifecycleTest : ListComposeTest() {
    @Test
    fun afterProcessDeath_anUntouchedOutline_comesBackWithItsCursor_andBackKeepsNothing() {
        startWith()
        editor.createNote()
        pickTemplate(DECISION)
        awaitContentFocusedWithKeyboard()
        compose.hideActivityKeyboard(scene::onActivity)

        scene.recreateAfterProcessDeath()
        ui.awaitTag(EditorUi.CONTENT)
        // The focus request is not saved, so the restored editor raises no keyboard (DEC-120 (4)).
        assertKeyboardStaysDown()

        assertEquals(DECISION_OUTLINE, editor.contentText())
        assertEquals(TextRange(DECISION_CURSOR), contentSelection())
        openEditorMenu()
        compose.onNodeWithText(EditorUi.USE_TEMPLATE).assertIsEnabled()
        ui.pressBack()
        compose.waitUntil(GateUi.TIMEOUT_MS) { menuItems().isEmpty() }
        leaveWithBack()
        assertEquals(0L, noteCount())
    }

    @Test
    fun afterProcessDeath_aTypedOutline_isKeptOnce() {
        startWith()
        editor.createNote()
        pickTemplate(DECISION)
        compose.onNodeWithTag(EditorUi.CONTENT).performTextInput(TOPIC)

        scene.recreateAfterProcessDeath()
        ui.awaitTag(EditorUi.CONTENT)
        assertEquals(TYPED, editor.contentText())
        leaveWithBack()

        assertEquals(1L, noteCount())
    }

    @Test
    fun home_keepsNoUntouchedTemplateNote() {
        startWith()
        editor.createNote()
        pickTemplate(DECISION)

        goHomeAndBack()

        assertEquals(0L, noteCount())
        assertEquals(DECISION_OUTLINE, editor.contentText())
    }

    @Test
    fun home_keepsATypedTemplateNote() {
        startWith()
        editor.createNote()
        pickTemplate(DECISION)
        compose.onNodeWithTag(EditorUi.CONTENT).performTextInput(TOPIC)

        goHomeAndBack()

        assertEquals(1L, noteCount())
    }

    @Test
    fun aLockWithTheDialogOpen_keepsNothing_andAfterTheUnlockTheDialogIsBack() = runBlocking<Unit> {
        scene.plant(KeyMode.PLAIN, lock = true)
        scene.gateway.succeed()
        scene.coldStart()
        ui.awaitShell()
        editor.createNote()
        openTemplateDialog()

        // As on the phone: the activity stops, then the process ON_STOP locks (ProcessLifecycleOwner, security.md
        // § 7.7), so the lock's auto-prompt waits for the next ON_RESUME (§ 7.3). Under a RESUMED activity it would
        // prompt at once, and its detached unlock would wait for an answer that is scripted only below.
        awaitDetachedWork {
            scene.moveActivityTo(Lifecycle.State.CREATED)
            GateScene.onMain { scene.process.moveTo(Lifecycle.State.CREATED) }
            runBlocking { scene.awaitGate(GateState.Locked(Resume.Ready)) }
        }
        assertEquals(0L, noteCount())
        assertEquals("no prompt while the activity is stopped", 1, scene.gateway.prompts.size)

        // The return, in the phone's order: the process ON_START comes first and only arms the prompt, which starts at
        // the activity's ON_RESUME (§ 7.3). The answer is scripted before it, so a prompt started too early would be
        // answered at once, joined with the ON_START's detached work and counted here, instead of being left open.
        scene.gateway.succeed()
        awaitDetachedWork { GateScene.onMain { scene.process.moveTo(Lifecycle.State.RESUMED) } }
        assertEquals("no prompt before the activity resumes", 1, scene.gateway.prompts.size)
        scene.moveActivityTo(Lifecycle.State.RESUMED)
        awaitPrompts(2)
        scene.awaitGate(GateState.Ready)
        ui.awaitText(EditorUi.TEMPLATE_TITLE)
        chooseTemplate(DECISION)
        assertEquals(DECISION_OUTLINE, editor.contentText())
        leaveWithBack()

        assertEquals(0L, noteCount())
    }

    @Test
    fun aPickWhoseFocusIsStillPendingAtTheStop_raisesNoKeyboardAfterTheReturn() {
        startWith()
        editor.createNote()
        openTemplateDialog()
        awaitKeyboardHidden()

        // With the clock paused no frame runs the focus effect, so the request is still pending at ON_STOP.
        awaitDetachedWork {
            compose.mainClock.autoAdvance = false
            try {
                compose.onNodeWithTag("template_option_$DECISION").performSemanticsAction(SemanticsActions.OnClick)
                scene.moveActivityTo(Lifecycle.State.CREATED)
                scene.moveActivityTo(Lifecycle.State.RESUMED)
            } finally {
                compose.mainClock.autoAdvance = true
            }
        }
        awaitTemplateDialogGone()

        assertKeyboardStaysDown()
        compose.onNodeWithTag(EditorUi.CONTENT).assertIsNotFocused()
        assertEquals(DECISION_OUTLINE, editor.contentText())
        assertEquals(0L, noteCount())
    }

    /** Home and back: the activity stops, so the editor's `ON_STOP` saves a changed draft (DEC-37), then resumes. */
    private fun goHomeAndBack() = awaitDetachedWork {
        scene.moveActivityTo(Lifecycle.State.CREATED)
        scene.moveActivityTo(Lifecycle.State.RESUMED)
    }

    /** The toolbar's Back, then the save on leave it started. */
    private fun leaveWithBack() = awaitDetachedWork { compose.onNodeWithContentDescription(BACK).performClick() }

    private companion object {
        const val DECISION = "Decision"
        const val TOPIC = "QA"
        const val TYPED = "Decision – QA\nDecided: \nContext: \nOptions: "

        // Literals copied from ui.md § 11.
        const val BACK = "Back"
    }
}

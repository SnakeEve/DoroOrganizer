package com.doro.organizer.ui.notes

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.data.NoteRepository
import com.doro.organizer.model.BatchResult
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import java.util.concurrent.CopyOnWriteArrayList
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-69 (a), (b) (DEC-36; ui.md § 8.18, § 5.3): the batch date picker's "Remove date" asks first. Its
 * confirmation replaces the picker and writes nothing until its own "Remove date", which removes the dates of the
 * selected notes in one `setDate` call; "Cancel" and Back write nothing, keep the selection and bring no picker back.
 * Planted: a (dated yesterday), b (dated in three days) and c (dated today); a and b are selected. The note
 * repository's `setDate` calls are recorded by [SetDateRecorder].
 */
@RunWith(AndroidJUnit4::class)
class RemoveDateUiTest : ListComposeTest() {
    private lateinit var recorder: SetDateRecorder

    private var a = 0L
    private var b = 0L
    private var c = 0L

    init {
        scene.wrapNoteRepository = { real -> SetDateRecorder(real).also { recorder = it } }
    }

    @Test
    fun removeDate_asksFirst_andCancelOrBack_writeNothing_keepTheSelection_andBringNoPicker() {
        selectAAndB()

        openConfirmation()
        scene.recreateActivity()
        ui.awaitText(CONFIRM_TITLE)
        assertConfirmationShown()
        closeConfirmationWith { compose.onNode(hasText(CANCEL) and hasClickAction()).performClick() }

        openConfirmation()
        closeConfirmationWith(ui::pressBack)

        assertEquals("no setDate call", emptyList<SetDateCall>(), recorder.calls)
    }

    @Test
    fun theConfirmationsRemoveDate_removesTheSelectedDates_inOneCall_andEndsSelectionMode() {
        selectAAndB()
        openConfirmation()

        compose.onNode(hasText(REMOVE_DATE) and hasClickAction()).performClick()

        ui.awaitText("Date removed from 2 notes")
        awaitNoSelection()
        assertEquals(listOf(SetDateCall(setOf(a, b), null)), recorder.calls)
        assertEquals(2L, count("SELECT COUNT(*) FROM notes WHERE id IN (?, ?) AND date IS NULL", a, b))
        assertEquals(1L, count("SELECT COUNT(*) FROM notes WHERE id = ? AND date = ?", c, today))
    }

    private fun selectAAndB() {
        startWith {
            a = note("a", createdAt = now - 1, date = today - 1)
            b = note("b", createdAt = now - 2, date = today + 3)
            c = note("c", createdAt = now - 3, date = today)
        }
        awaitRow(a)
        longPress(a)
        compose.onNodeWithTag(rowTag(b)).performClick()
        ui.awaitText(selectedTitle(2))
    }

    /** "Set date…", then the picker's "Remove date": the confirmation replaces the picker, and nothing is written. */
    private fun openConfirmation() {
        tapAction(MORE_OPTIONS)
        compose.onNodeWithText(SET_DATE).performClick()
        ui.awaitText(SET_DATE_TITLE)
        // The picker's buttons sit in no scrolling container, so GateUi.click's performScrollTo fails there
        // (testing.md § 7, window fixtures).
        compose.onNode(hasText(REMOVE_DATE) and hasClickAction()).performClick()
        compose.waitUntil(GateUi.TIMEOUT_MS) { recorder.calls.isNotEmpty() || ui.countText(CONFIRM_TITLE) > 0 }
        assertEquals("nothing is written before the confirmation", emptyList<SetDateCall>(), recorder.calls)
        assertConfirmationShown()
    }

    private fun assertConfirmationShown() {
        assertEquals("its title", 1, ui.countText(CONFIRM_TITLE))
        assertEquals("the picker is gone", 0, ui.countText(SET_DATE_TITLE))
        assertEquals(1, ui.countText(IRREVERSIBLE))
        assertEquals(1, compose.onAllNodes(hasText(CANCEL) and hasClickAction()).fetchSemanticsNodes().size)
        val removeButtons = compose.onAllNodes(hasText(REMOVE_DATE) and hasClickAction()).fetchSemanticsNodes()
        assertEquals("one Remove date", 1, removeButtons.size)
        assertDatesUnchanged()
    }

    /** Closes the open confirmation with [close]: no picker comes back, and the selection and every date stay. */
    private fun closeConfirmationWith(close: () -> Unit) {
        close()
        compose.waitUntil(GateUi.TIMEOUT_MS) { ui.countText(CONFIRM_TITLE) == 0 }
        compose.waitForIdle()
        assertEquals("no picker comes back", 0, ui.countText(SET_DATE_TITLE))
        assertEquals(1, ui.countText(selectedTitle(2)))
        assertDatesUnchanged()
    }

    /** Every planted note keeps its date and its `updated_at`. */
    private fun assertDatesUnchanged() {
        val planted = listOf(Triple(a, today - 1, now - 1), Triple(b, today + 3, now - 2), Triple(c, today, now - 3))
        for ((id, date, updatedAt) in planted) {
            val sql = "SELECT COUNT(*) FROM notes WHERE id = ? AND date = ? AND updated_at = ?"
            assertEquals("note $id keeps its date and updated_at", 1L, count(sql, id, date, updatedAt))
        }
    }

    /** One `setDate` call of the note repository. */
    private data class SetDateCall(val noteIds: Set<Long>, val date: Long?)

    /** The app's note repository, recording every `setDate` call; calls run on the app's threads. */
    private class SetDateRecorder(private val real: NoteRepository) : NoteRepository by real {
        val calls: List<SetDateCall> get() = recorded.toList()

        private val recorded = CopyOnWriteArrayList<SetDateCall>()

        override suspend fun setDate(noteIds: Collection<Long>, date: Long?): AppResult<BatchResult> {
            recorded += SetDateCall(noteIds.toSet(), date)
            return real.setDate(noteIds, date)
        }
    }

    private companion object {
        // Literals copied from ui.md § 11.
        const val SET_DATE_TITLE = "Set date"
        const val REMOVE_DATE = "Remove date"
        const val CONFIRM_TITLE = "Remove the date from 2 notes?"
        const val IRREVERSIBLE = "This cannot be undone."
    }
}

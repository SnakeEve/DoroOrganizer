package com.doro.organizer.ui.editor

import androidx.lifecycle.SavedStateHandle
import com.doro.organizer.model.EntityKind
import com.doro.organizer.model.NewEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The editor's save-on-leave rule (ui.md § 6.8, DEC-37; the ViewModel side of testing.md I-36), with a template's
 * outline in the initial value and the earlier outlines of the visit (DEC-120 (5), (11); I-85), and the saved form
 * of its dialogs (ui.md § 6.14, key `editorDialog`; I-38).
 */
class EditorDraftTest {
    private val prefilled = fields(personIds = setOf(3), date = 20_774)
    private val initial = prefilled.baseline("")
    private val outlined = prefilled.baseline(OUTLINE)

    @Test
    fun aNewBlankDraft_isNotSaved() {
        val blank = fields()

        assertFalse(savesOnLeave(blank, "", blank.baseline("")))
    }

    @Test
    fun aNewDraftHoldingOnlyItsPrefill_isNotSaved() {
        assertFalse(savesOnLeave(prefilled, "", initial))
    }

    @Test
    fun aRemovedPrefill_differsButIsBlank_soItIsNotSaved() {
        assertFalse(savesOnLeave(fields(), "", initial))
    }

    @Test
    fun aNewDraft_isSavedForAnyContent_includingWhitespace() {
        assertTrue(savesOnLeave(prefilled, "x", initial))
        assertTrue(savesOnLeave(prefilled, " ", initial))
    }

    @Test
    fun aNewDraft_isSavedForAChangedDate_link_check_orCreatedEntity() {
        assertTrue(savesOnLeave(prefilled.copy(date = 20_775), "", initial))
        assertTrue(savesOnLeave(prefilled.copy(projectIds = setOf(4)), "", initial))
        assertTrue(savesOnLeave(prefilled.copy(checked = true), "", initial))
        assertTrue(savesOnLeave(prefilled.copy(newProjects = listOf(NewEntity("k", "Alpha"))), "", initial))
    }

    @Test
    fun anUntouchedTemplateOutline_isNotSaved_withOrWithoutAPrefill() {
        assertFalse(savesOnLeave(prefilled, OUTLINE, outlined))
        assertFalse(savesOnLeave(fields(), OUTLINE, fields().baseline(OUTLINE)))
    }

    @Test
    fun aTemplateOutlineWithItsPrefillRemoved_differsButIsBlank_soItIsNotSaved() {
        assertFalse(savesOnLeave(fields(), OUTLINE, outlined))
    }

    @Test
    fun anErasedTemplateOutline_isBlank_soItIsNotSaved() {
        assertFalse(savesOnLeave(fields(), "", fields().baseline(OUTLINE)))
        assertFalse(savesOnLeave(fields(), "", outlined))
    }

    @Test
    fun anErasedTemplateOutline_withItsPrefillKept_isUnchanged_soItIsNotSaved() {
        assertFalse(savesOnLeave(prefilled, "", outlined))
    }

    @Test
    fun aTemplateOutline_isSavedForAnyOtherContent_link_date_check_orCreatedEntity() {
        assertTrue(savesOnLeave(prefilled, OUTLINE.replace("– ", "– Budget"), outlined))
        assertTrue(savesOnLeave(prefilled, "$OUTLINE ", outlined))
        assertTrue(savesOnLeave(prefilled.copy(projectIds = setOf(4)), OUTLINE, outlined))
        assertTrue(savesOnLeave(prefilled.copy(date = 20_775), OUTLINE, outlined))
        assertTrue(savesOnLeave(prefilled.copy(checked = true), OUTLINE, outlined))
        assertTrue(savesOnLeave(prefilled.copy(newPersons = listOf(NewEntity("k", "Dora"))), OUTLINE, outlined))
        assertTrue("erased, with the date changed", savesOnLeave(prefilled.copy(date = 20_775), "", outlined))
        assertTrue("erased, with a link added", savesOnLeave(prefilled.copy(projectIds = setOf(4)), "", outlined))
        val unprefilled = fields().baseline(OUTLINE)
        assertTrue("a link added without a prefill", savesOnLeave(fields(personIds = setOf(3)), OUTLINE, unprefilled))
    }

    @Test
    fun aStoredNoteHoldingAnOutline_isSavedOnlyWhenContentDateOrLinksDiffer_asAnyStoredNote() {
        val stored = fields(noteId = 1)
        val base = stored.baseline(OUTLINE)

        assertFalse(savesOnLeave(stored, OUTLINE, base))
        assertTrue("the blank rule is a new note's only", savesOnLeave(stored, "", base))
        assertTrue(savesOnLeave(stored, "$OUTLINE.", base))
    }

    @Test
    fun aStoredNote_isSavedOnlyWhenContentDateOrLinksDiffer() {
        val stored = fields(noteId = 1, personIds = setOf(3))
        val base = stored.baseline("text")

        assertFalse(savesOnLeave(stored, "text", base))
        assertFalse("checked is written at once, never by a save", savesOnLeave(stored.copy(checked = true), "text", base))
        assertTrue(savesOnLeave(stored, "text ", base))
        assertTrue(savesOnLeave(stored.copy(date = 1), "text", base))
        assertTrue(savesOnLeave(stored.copy(personIds = emptySet()), "text", base))
        assertTrue(savesOnLeave(stored.copy(newPersons = listOf(NewEntity("k", "Bob"))), "text", base))
    }

    @Test
    fun aRevertedEdit_isNoChange() {
        val stored = fields(noteId = 1)

        assertFalse(savesOnLeave(stored.copy(date = null), "same", stored.baseline("same")))
    }

    // The earlier outlines of the visit (DEC-120 (5), (11); SPEC T50): Meeting picked last, Decision before it.

    @Test
    fun anEarlierOutlineOfThisVisit_isUntouched_soItIsNotSaved_withOrWithoutItsPrefill() {
        val meetingLast = prefilled.baseline(MEETING)
        val earlier = listOf(OUTLINE)

        assertFalse("the prefill kept: unchanged", savesOnLeave(prefilled, OUTLINE, meetingLast, earlier))
        assertFalse("the prefill removed: blank", savesOnLeave(fields(), OUTLINE, meetingLast, earlier))
        assertFalse("no prefill", savesOnLeave(fields(), OUTLINE, fields().baseline(MEETING), earlier))
        val riskLast = prefilled.baseline(RISK)
        assertFalse("two earlier outlines", savesOnLeave(prefilled, OUTLINE, riskLast, listOf(MEETING, OUTLINE)))
        assertFalse("the older of two", savesOnLeave(prefilled, MEETING, riskLast, listOf(MEETING, OUTLINE)))
    }

    @Test
    fun anEarlierOutline_isSavedForAnyOtherContentOrField_andAnOutlineNeverPicked_isContent() {
        val meetingLast = prefilled.baseline(MEETING)
        val earlier = listOf(OUTLINE)
        val created = listOf(NewEntity("k", "Dora"))

        assertTrue(savesOnLeave(prefilled, OUTLINE.replace("– ", "– Budget"), meetingLast, earlier))
        assertTrue("one more space", savesOnLeave(prefilled, "$OUTLINE ", meetingLast, earlier))
        assertTrue(savesOnLeave(prefilled.copy(projectIds = setOf(4)), OUTLINE, meetingLast, earlier))
        assertTrue(savesOnLeave(prefilled.copy(date = 20_775), OUTLINE, meetingLast, earlier))
        assertTrue(savesOnLeave(prefilled.copy(checked = true), OUTLINE, meetingLast, earlier))
        assertTrue(savesOnLeave(prefilled.copy(newPersons = created), OUTLINE, meetingLast, earlier))
        assertTrue("an outline never picked in this visit", savesOnLeave(prefilled, RISK, meetingLast, earlier))
        assertTrue("no earlier outline", savesOnLeave(fields(), OUTLINE, fields().baseline(MEETING)))
    }

    @Test
    fun aStoredNote_ignoresTheEarlierOutlines() {
        val stored = fields(noteId = 1)
        val base = stored.baseline(MEETING)
        val earlier = listOf(OUTLINE)

        assertTrue("an earlier outline over a stored one is an edit", savesOnLeave(stored, OUTLINE, base, earlier))
        assertFalse("the stored text", savesOnLeave(stored, MEETING, base, earlier))
    }

    @Test
    fun theEarlierOutlines_areNoneUntilWritten_andWritingTheInitialValueKeepsThem() {
        val saved = EditorSavedState(SavedStateHandle())
        assertEquals("absent, as in a state saved before SPEC T50", emptyList<String>(), saved.earlierTemplateTexts)
        saved.initial = initial // the editor opened with its prefill
        saved.templateText = MEETING // two picks
        saved.earlierTemplateTexts = listOf(OUTLINE, RISK)

        saved.initial = saved.initial.without(EntityKind.Person, 3) // the prefilled person deleted meanwhile

        assertEquals(listOf(OUTLINE, RISK), saved.earlierTemplateTexts)
        assertEquals(MEETING, saved.templateText)
    }

    @Test
    fun withoutAnEntity_dropsItFromTheBaseline() {
        val base = fields(personIds = setOf(1, 2), projectIds = setOf(1)).baseline("")

        assertEquals(setOf(2L), base.without(EntityKind.Person, 1).personIds)
        assertEquals(setOf(1L), base.without(EntityKind.Person, 1).projectIds)
        assertEquals(emptySet<Long>(), base.without(EntityKind.Project, 1).projectIds)
    }

    @Test
    fun writingTheInitialValue_writesItsOutline_soDroppingADeletedEntityKeepsIt() {
        val saved = EditorSavedState(SavedStateHandle())
        saved.initial = initial // the editor opened with its prefill
        saved.templateText = OUTLINE // a pick

        saved.initial = saved.initial.without(EntityKind.Person, 3) // the prefilled person deleted meanwhile

        assertEquals(OUTLINE, saved.templateText)
        assertEquals(fields(date = 20_774).baseline(OUTLINE), saved.initial)
        saved.initial = prefilled.baseline("")
        assertNull("an empty initial content saves no outline", saved.templateText)
    }

    @Test
    fun everyDialog_roundTripsThroughItsKey_andAnImpactKeepsOnlyKindAndId() {
        val plain =
            listOf(EditorDialog.DeleteNote, EditorDialog.Unlink, EditorDialog.DatePicker, EditorDialog.Template)
        val impact = EditorDialog.DeleteImpact(EntityKind.Project, 12, "Alpha", n = 3, m = 1)

        assertEquals(listOf("DeleteNote", "Unlink", "DatePicker", "Template"), plain.map { it.toKey() })
        assertEquals(plain.map { SavedDialog.Plain(it) }, plain.map { savedDialogOf(it.toKey()) })
        assertEquals("DeleteImpact:Project:12", impact.toKey())
        assertEquals(SavedDialog.Impact(EntityKind.Project, 12), savedDialogOf(impact.toKey()))
    }

    @Test
    fun noKeyOrAnUnknownKey_isNoDialog() {
        assertNull(savedDialogOf(null))
        assertNull(savedDialogOf("Discard"))
        assertNull(savedDialogOf("DeleteImpact:Team:1"))
        assertNull(savedDialogOf("DeleteImpact:Person:x"))
        assertNull(savedDialogOf("DeleteImpact:Person"))
    }

    private fun fields(
        noteId: Long? = null,
        date: Long? = null,
        personIds: Set<Long> = emptySet(),
        projectIds: Set<Long> = emptySet(),
    ) = DraftFields(noteId, date, false, personIds, projectIds, emptyList(), emptyList())

    private companion object {
        /** Decision's English outline (ui.md § 6.15). */
        const val OUTLINE = "Decision – \nDecided: \nContext: \nOptions: "

        /** Meeting's English outline (ui.md § 6.15). */
        const val MEETING = "Meeting – \nOutcomes: \nActions: \nPurpose: "

        /** Risk's English outline (ui.md § 6.15). */
        const val RISK = "Risk – \nMitigation: \nImpact: \nLikelihood: "
    }
}

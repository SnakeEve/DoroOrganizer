package com.doro.organizer.ui.editor

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.text.input.delete
import androidx.compose.foundation.text.input.insert
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.ui.text.TextRange
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.doro.organizer.R
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.core.messages.DefaultAppMessages
import com.doro.organizer.core.messages.UiText
import com.doro.organizer.core.result.AppError
import com.doro.organizer.model.DeleteImpact
import com.doro.organizer.model.DraftInsert
import com.doro.organizer.model.EntityKind
import com.doro.organizer.model.MAX_CONTENT_CHARS
import com.doro.organizer.model.MAX_CONTENT_LINES
import com.doro.organizer.model.NewEntity
import com.doro.organizer.settings.SettingsStore
import com.doro.organizer.testing.FakeAppTime
import com.doro.organizer.testing.FakeSettingsStore
import com.doro.organizer.ui.DefaultNewNoteMarker
import com.doro.organizer.ui.common.PickerResult
import com.doro.organizer.ui.navigation.EditorKey
import com.doro.organizer.ui.navigation.NotePrefill
import com.doro.organizer.ui.navigation.PickerPurpose
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * `EditorViewModel` over in-memory repositories (ui.md § 6.6–§ 6.12; DEC-33, DEC-37): which leaves save, the single
 * insert of a note and of its created entities across saves and across a process death (`draftKey` record), the
 * Save action, the cut on load by either limit of the content cap and the notice of each limit, on load and on input
 * (testing.md I-08, JVM part; Q14), a load that undo never reverts (DEC-104), a vanished note, an older data epoch,
 * the deletes, the checkbox of a saved note, the chip names and the picker results, the save before the Add pickers
 * (I-62 (c), DEC-111 (7)) and before the delete picker (I-67 (c), DEC-111 (8)) over an entity created in an earlier
 * visit, the mark of a new note when the editor's entry is cleared (I-59 (g), DEC-110), and the templates: a pick,
 * its undo rule, availability and the save rule of DEC-120 (5), with the earlier outlines that undo or redo brings
 * back (DEC-120 (11), SPEC T50) (I-85). The same rules over the real repositories are
 * `EditorViewModelTest` (I-36, I-85).
 */
@OptIn(ExperimentalCoroutinesApi::class)
class EditorViewModelRulesTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val entities = EditorEntities()
    private val notes = EditorNotes(entities)
    private val settings = FakeSettingsStore().apply { load() }
    private val messages = DefaultAppMessages()
    private val marker = DefaultNewNoteMarker()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun aNewNoteLeftUntouched_insertsNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 1)))
        entities.put(EntityKind.Person, 1, "Alice")

        vm.saveOnLeave()

        assertEquals(0, notes.saves.size)
    }

    @Test
    fun typedContent_isInsertedOnce_andAnUnchangedSecondLeaveWritesNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))

        vm.content.setTextAndPlaceCursorAtEnd("Call Bob")
        vm.saveOnLeave()
        vm.saveOnLeave()

        assertEquals(1, notes.saves.size)
        val noteId = notes.notes.keys.single()
        assertEquals("Call Bob", notes.notes.getValue(noteId).content)
        assertEquals(noteId, settings.draftInsert(notes.saves.single().draftKey)?.noteId)
    }

    @Test
    fun aCreatedEntity_isInsertedWithTheNote_andNeverAgain() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.onPickerResult(PickerResult.Links(EntityKind.Person, emptySet(), listOf(NewEntity("k1", "Dora"))))

        vm.saveOnLeave()
        vm.content.setTextAndPlaceCursorAtEnd("more")
        vm.saveOnLeave()

        val (first, second) = notes.saves
        assertEquals(listOf("Dora"), first.newPersons.map { it.name })
        assertEquals(emptyList<NewEntity>(), second.newPersons)
        assertNull(first.noteId)
        assertEquals(setOf(500L), second.personIds)
        assertEquals(listOf(LinkChip(500, null, "Dora")), vm.uiState.value.people)
    }

    @Test
    fun loading_endsOnce_andAPauseLongerThanTheSharingTimeout_neverBringsItBack() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        notes.notes[7] = StoredNote("x", persons = setOf(1))
        val vm = editor(EditorKey(7, visit = 1))
        val seen = mutableListOf<Boolean>()

        // Covered by a picker or in the background: nothing collects for longer than WhileSubscribed's 5 s.
        backgroundScope.launch { vm.uiState.collect { seen += it.loading } }.cancel()
        advanceTimeBy(6_000)
        backgroundScope.launch { vm.uiState.collect { seen += it.loading } }

        assertEquals("loading after it ended", emptyList<Boolean>(), seen.dropWhile { it }.filter { it })
        assertFalse(vm.uiState.value.loading)
        assertEquals(listOf(LinkChip(1, null, "Alice")), vm.uiState.value.people)
    }

    @Test
    fun chips_takeTheirNamesFromTheLoadAndTheProbes_inCollatorOrder() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "bob")
        entities.put(EntityKind.Person, 2, "Anna")
        entities.put(EntityKind.Person, 3, "Émile")
        notes.notes[7] = StoredNote("x", persons = setOf(1))
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)

        vm.onPickerResult(PickerResult.Links(EntityKind.Person, setOf(1, 2, 3, 4), emptyList()))

        assertEquals(listOf("Anna", "bob", "Émile"), vm.uiState.value.people.map { it.name })
        vm.saveOnLeave()
        assertEquals("a vanished id leaves the draft", setOf(1L, 2L, 3L), notes.saves.single().personIds)
    }

    @Test
    fun aLinksResult_replacesTheIdsThePickerOpenedWith() = runTest(dispatcher) {
        entities.put(EntityKind.Project, 3, "Alpha")
        entities.put(EntityKind.Project, 4, "Beta")
        notes.notes[7] = StoredNote("x", projects = setOf(3))
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)

        val key = vm.linksPicker(EntityKind.Project, visit = 2)
        vm.onPickerResult(PickerResult.Links(EntityKind.Project, setOf(4), emptyList()))

        assertEquals(PickerPurpose.EditorLinks(listOf(3), emptyList(), null, 0), key.purpose)
        assertEquals(listOf(LinkChip(4, null, "Beta")), vm.uiState.value.projects)
    }

    @Test
    fun anIdThatJoinedTheDraftAfterThePickerOpened_staysLinked() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 2, "Bob")
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.content.setTextAndPlaceCursorAtEnd("Call Alice")
        vm.onPickerResult(PickerResult.Links(EntityKind.Person, emptySet(), listOf(NewEntity("k1", "Alice"))))

        // The safety net of ui.md § 6.4: an id that joins the draft while the picker is open is no answer of the picker.
        val key = vm.linksPicker(EntityKind.Person, visit = 2)
        vm.saveOnLeave() // inserts Alice, who joins the draft's ids
        vm.onPickerResult(PickerResult.Links(EntityKind.Person, setOf(2), emptyList()))

        assertEquals(PickerPurpose.EditorLinks(emptyList(), emptyList(), null, 0), key.purpose)
        assertEquals(listOf("Alice", "Bob"), vm.uiState.value.people.map { it.name })
        vm.saveOnLeave()
        assertEquals(setOf(500L, 2L), notes.notes.values.single().persons)
    }

    @Test
    fun linksPicker_addPersonNamesTheStoredProjectsTheNoteAndTheProjectCount_andAddProjectNone() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Ann")
        entities.put(EntityKind.Project, 3, "Alpha")
        entities.put(EntityKind.Project, 9, "Zeta")
        notes.notes[7] = StoredNote("x", persons = setOf(1), projects = setOf(9, 3))
        val stored = editor(EditorKey(7, visit = 1))
        collect(stored)
        stored.onPickerResult(PickerResult.Links(EntityKind.Project, setOf(3, 9), listOf(NewEntity("k1", "Nova"))))

        // DEC-111 (1): the stored projects sorted, not Nova; every project counted, Nova included.
        assertEquals(PickerPurpose.EditorLinks(listOf(1), listOf(3, 9), 7, 3), stored.linksPicker(EntityKind.Person, 2).purpose)
        assertEquals(PickerPurpose.EditorLinks(listOf(3, 9), emptyList(), null, 0), stored.linksPicker(EntityKind.Project, 3).purpose)

        val neverInserted = editor(EditorKey(null, visit = 4, prefill = NotePrefill(projectId = 3)))
        collect(neverInserted)
        assertEquals(PickerPurpose.EditorLinks(emptyList(), listOf(3), null, 1), neverInserted.linksPicker(EntityKind.Person, 5).purpose)

        notes.notes[8] = StoredNote("y", persons = setOf(1))
        val withoutStoredProject = editor(EditorKey(8, visit = 6))
        collect(withoutStoredProject)
        withoutStoredProject.onPickerResult(PickerResult.Links(EntityKind.Project, emptySet(), listOf(NewEntity("k2", "Vega"))))
        assertEquals(
            "a stored note without a stored project names no note",
            PickerPurpose.EditorLinks(listOf(1), emptyList(), null, 1),
            withoutStoredProject.linksPicker(EntityKind.Person, 7).purpose,
        )
    }

    // An entity created in an earlier visit of the same edit (testing.md I-62 (c), DEC-111 (7)).

    @Test
    fun anAddPersonTapOverAPersonCreatedEarlier_savesFirst_thenAsksForThePicker_withHerNewIdChecked() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate

        assertFalse(vm.requestLinks(EntityKind.Person))
        assertEquals("the save before the picker runs", listOf("Dora"), notes.saves.single().newPersons.map { it.name })
        assertNull("no picker while the save runs", vm.uiState.value.openLinks)
        gate.complete(Unit)

        assertEquals(EntityKind.Person, vm.uiState.value.openLinks)
        assertEquals(EntityKind.Person, vm.takeLinksRequest { true })
        assertNull(vm.uiState.value.openLinks)
        assertEquals(PickerPurpose.EditorLinks(listOf(500), emptyList(), null, 0), vm.linksPicker(EntityKind.Person, 2).purpose)
        assertEquals(listOf(LinkChip(500, null, "Dora")), vm.uiState.value.people)
    }

    @Test
    fun anAddProjectTapOverAProjectCreatedEarlier_onAStoredNote_savesFirst_thenAsksForThePicker() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("x")
        val vm = createdEarlier(EditorKey(7, visit = 1), EntityKind.Project, "Nova")

        assertFalse(vm.requestLinks(EntityKind.Project))

        assertEquals(setOf(500L), notes.notes.getValue(7).projects)
        assertEquals(EntityKind.Project, vm.takeLinksRequest { true })
        assertEquals(PickerPurpose.EditorLinks(listOf(500), emptyList(), null, 0), vm.linksPicker(EntityKind.Project, 2).purpose)
    }

    @Test
    fun withoutAnEntityOfThatKindCreatedEarlier_theTapOpensAtOnce_andSavesNothing() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Project, "Nova")

        assertTrue(vm.requestLinks(EntityKind.Person))
        assertTrue(vm.requestLinks(EntityKind.Person))

        assertEquals(0, notes.saves.size)
        assertNull(vm.uiState.value.openLinks)
        assertNull(vm.takeLinksRequest { true })
    }

    @Test
    fun aFailedSaveBeforeThePicker_showsItsError_asksForNoPicker_andANewTapTriesAgain() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        notes.saveError = AppError.StorageFull

        assertFalse(vm.requestLinks(EntityKind.Person))

        assertEquals(UiText.Error(AppError.StorageFull), vm.uiState.value.message?.text)
        assertTrue(vm.uiState.value.message?.isError == true)
        assertNull(vm.uiState.value.openLinks)
        assertNull(vm.takeLinksRequest { true })
        assertFalse(vm.uiState.value.closed)

        notes.saveError = null
        assertFalse(vm.requestLinks(EntityKind.Person))
        assertEquals(EntityKind.Person, vm.uiState.value.openLinks)
    }

    @Test
    fun aNoteGoneBeforeThePicker_closesTheEditorWithNoteGone() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("x")
        val vm = createdEarlier(EditorKey(7, visit = 1), EntityKind.Person, "Dora")
        notes.notes.remove(7)

        assertFalse(vm.requestLinks(EntityKind.Person))

        assertTrue(vm.uiState.value.closed)
        assertEquals(UiText.Res(R.string.note_gone), messages.pending.value.single().text)
        assertNull(vm.uiState.value.openLinks)
    }

    @Test
    fun addTaps_areIgnoredFromTheTapUntilTheRequestIsTaken() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate

        assertFalse(vm.requestLinks(EntityKind.Person))
        assertFalse("ignored while the save runs", vm.requestLinks(EntityKind.Project))
        assertFalse(vm.requestLinks(EntityKind.Person))
        gate.complete(Unit)
        assertFalse("ignored until the request is taken", vm.requestLinks(EntityKind.Project))

        assertEquals(1, notes.saves.size)
        assertEquals(EntityKind.Person, vm.takeLinksRequest { true })
        assertTrue("counts again", vm.requestLinks(EntityKind.Project))
    }

    @Test
    fun anAddTapWhileSaveOrDeleteNoteRuns_isIgnored() = runTest(dispatcher) {
        val saving = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        val saveGate = CompletableDeferred<Unit>()
        notes.saveGate = saveGate
        saving.save()
        assertFalse(saving.requestLinks(EntityKind.Person))
        saveGate.complete(Unit)
        assertEquals("the Save action's only", 1, notes.saves.size)
        assertNull(saving.uiState.value.openLinks)

        notes.notes[7] = StoredNote("x")
        val deleting = createdEarlier(EditorKey(7, visit = 2), EntityKind.Person, "Eve")
        val deleteGate = CompletableDeferred<Unit>()
        notes.deleteGate = deleteGate
        deleting.deleteNote()
        assertFalse(deleting.requestLinks(EntityKind.Person))
        deleteGate.complete(Unit)
        assertEquals(1, notes.saves.size)
        assertNull(deleting.uiState.value.openLinks)
    }

    @Test
    fun anEditorActionStartedAfterTheTap_duringTheSaveOrAfterIt_leavesNoRequest_andAddTapsCountAgain() =
        runTest(dispatcher) {
            val actions = mapOf<String, (EditorViewModel) -> Unit>(
                "Save" to { it.save() },
                "Delete note" to { it.deleteNote() },
                "a dialog" to { it.openDialog(EditorDialog.DatePicker) },
                "the Unlink sheet" to { it.openDialog(EditorDialog.Unlink) },
                "the delete picker" to { it.openDeletePicker(EntityKind.Project, visit = 9) },
            )
            assertEditorActionsLapse(
                actions,
                request = { requestLinks(EntityKind.Person) },
                pending = EditorUiState::openLinks,
                take = { takeLinksRequest { true } },
            )
        }

    @Test
    fun theImpactDialogOfADeletePickMadeBeforeTheTap_opensAfterIt_andTheRequestLapses() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Bob")
        notes.notes[7] = StoredNote("x", persons = setOf(1))
        entities.impact = DeleteImpact(n = 1, m = 0)
        val vm = createdEarlier(EditorKey(7, visit = 1), EntityKind.Person, "Dora")
        vm.openDeletePicker(EntityKind.Person, visit = 2)
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate
        vm.onPickerResult(PickerResult.Delete(EntityKind.Person, 1)) // its save, before the impact dialog, is held

        assertFalse("the tap queues its save behind the held one", vm.requestLinks(EntityKind.Person))
        gate.complete(Unit)

        assertEquals(EditorDialog.DeleteImpact(EntityKind.Person, 1, "Bob", 1, 0), vm.uiState.value.dialog)
        assertNull(vm.takeLinksRequest { true })
        assertNull(vm.uiState.value.openLinks)
        assertEquals("the delete pick's save alone wrote", 1, notes.saves.size)
        assertTrue("counts again", vm.requestLinks(EntityKind.Project))
    }

    @Test
    fun aRequestTakenWhileTheEditorIsNotTheTopEntry_opensNoPicker_andAddTapsCountAgain() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        assertFalse(vm.requestLinks(EntityKind.Person))
        assertEquals(EntityKind.Person, vm.uiState.value.openLinks)

        assertNull(vm.takeLinksRequest { false })

        assertNull(vm.uiState.value.openLinks)
        assertNull("taken once", vm.takeLinksRequest { true })
        assertTrue("Dora is stored now: the picker opens at once", vm.requestLinks(EntityKind.Person))
    }

    @Test
    fun anEditorClearedDuringTheSave_letsItFinish_andAsksForNothing() = runTest(dispatcher) {
        val entry = entry(EditorKey(null, visit = 1))
        collect(entry.vm)
        entry.vm.onPickerResult(PickerResult.Links(EntityKind.Person, emptySet(), listOf(NewEntity("k1", "Dora"))))
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate
        assertFalse(entry.vm.requestLinks(EntityKind.Person))

        entry.store.clear() // Back pops the editor
        gate.complete(Unit)

        assertEquals(setOf(500L), notes.notes.values.single().persons)
        assertNull(entry.vm.takeLinksRequest { true })
    }

    @Test
    fun aChipRemovedDuringTheSave_staysOutOfTheDraft_whileThePickerStillOpens() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate
        assertFalse(vm.requestLinks(EntityKind.Person))

        vm.removeLink(EntityKind.Person, vm.uiState.value.people.single())
        gate.complete(Unit)

        assertEquals(EntityKind.Person, vm.takeLinksRequest { true })
        assertEquals(PickerPurpose.EditorLinks(emptyList(), emptyList(), null, 0), vm.linksPicker(EntityKind.Person, 2).purpose)
        assertEquals(emptyList<LinkChip>(), vm.uiState.value.people)
        assertTrue("the save stored her", entities.exists(EntityKind.Person, 500))
        vm.saveOnLeave()
        assertEquals("the next save unlinks her", emptySet<Long>(), notes.notes.values.single().persons)
    }

    @Test
    fun theNextResultRemovesAnUntickedEntity_andCancelKeepsIt() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        assertFalse(vm.requestLinks(EntityKind.Person))
        assertEquals(EntityKind.Person, vm.takeLinksRequest { true })
        vm.linksPicker(EntityKind.Person, visit = 2) // Cancel: no result

        assertEquals(listOf(LinkChip(500, null, "Dora")), vm.uiState.value.people)

        assertTrue(vm.requestLinks(EntityKind.Person)) // Dora is stored now: the picker opens at once
        vm.linksPicker(EntityKind.Person, visit = 3)
        vm.onPickerResult(PickerResult.Links(EntityKind.Person, emptySet(), emptyList()))

        assertEquals(emptyList<LinkChip>(), vm.uiState.value.people)
        vm.saveOnLeave()
        assertEquals(emptySet<Long>(), notes.notes.values.single().persons)
        assertTrue("an entity stays stored", entities.exists(EntityKind.Person, 500))
    }

    // The delete picker after an entity created in an earlier visit of the same edit (testing.md I-67 (c),
    // DEC-111 (8)).

    @Test
    fun aDeletePersonTapOverAPersonCreatedEarlier_savesFirst_thenAsksForThePicker_withHerNewIdLinked() =
        runTest(dispatcher) {
            val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
            val gate = CompletableDeferred<Unit>()
            notes.saveGate = gate

            assertFalse(vm.requestDeletePicker(EntityKind.Person))
            assertEquals("the save before the picker runs", listOf("Dora"), notes.saves.single().newPersons.map { it.name })
            assertNull("no picker while the save runs", vm.uiState.value.openDelete)
            assertFalse("the editor stays", vm.uiState.value.closed)
            gate.complete(Unit)

            assertEquals(EntityKind.Person, vm.uiState.value.openDelete)
            assertNull("no Add request", vm.uiState.value.openLinks)
            assertEquals(EntityKind.Person, vm.takeDeleteRequest { true })
            assertNull(vm.uiState.value.openDelete)
            assertEquals(PickerPurpose.DeleteEntity(listOf(500)), vm.openDeletePicker(EntityKind.Person, 2).purpose)
        }

    @Test
    fun aDeleteProjectTapOverAProjectCreatedEarlier_onAStoredNote_linksItBesideTheStoredProject() = runTest(dispatcher) {
        entities.put(EntityKind.Project, 3, "Apollo")
        notes.notes[7] = StoredNote("x", projects = setOf(3))
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)
        vm.onPickerResult(PickerResult.Links(EntityKind.Project, setOf(3), listOf(NewEntity("k-Nova", "Nova"))))

        assertFalse(vm.requestDeletePicker(EntityKind.Project))

        assertEquals(setOf(3L, 500L), notes.notes.getValue(7).projects)
        assertEquals(EntityKind.Project, vm.takeDeleteRequest { true })
        assertEquals(PickerPurpose.DeleteEntity(listOf(3, 500)), vm.openDeletePicker(EntityKind.Project, 2).purpose)
    }

    @Test
    fun withoutAnEntityOfThatKindCreatedEarlier_theDeleteTapOpensAtOnce_andSavesNothing() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Project, "Nova")

        assertTrue(vm.requestDeletePicker(EntityKind.Person))
        assertTrue(vm.requestDeletePicker(EntityKind.Person))

        assertEquals(0, notes.saves.size)
        assertNull(vm.uiState.value.openDelete)
        assertNull(vm.takeDeleteRequest { true })
        assertEquals(PickerPurpose.DeleteEntity(emptyList()), vm.openDeletePicker(EntityKind.Person, 2).purpose)
    }

    @Test
    fun aFailedSaveBeforeTheDeletePicker_showsItsError_asksForNoPicker_andANewTapTriesAgain() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        notes.saveError = AppError.StorageFull

        assertFalse(vm.requestDeletePicker(EntityKind.Person))

        assertEquals(UiText.Error(AppError.StorageFull), vm.uiState.value.message?.text)
        assertTrue(vm.uiState.value.message?.isError == true)
        assertNull(vm.uiState.value.openDelete)
        assertNull(vm.takeDeleteRequest { true })
        assertFalse(vm.uiState.value.closed)

        notes.saveError = null
        assertFalse(vm.requestDeletePicker(EntityKind.Person))
        assertEquals(EntityKind.Person, vm.uiState.value.openDelete)
    }

    @Test
    fun aNoteGoneBeforeTheDeletePicker_closesTheEditorWithNoteGone() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("x")
        val vm = createdEarlier(EditorKey(7, visit = 1), EntityKind.Person, "Dora")
        notes.notes.remove(7)

        assertFalse(vm.requestDeletePicker(EntityKind.Person))

        assertTrue(vm.uiState.value.closed)
        assertEquals(UiText.Res(R.string.note_gone), messages.pending.value.single().text)
        assertNull(vm.uiState.value.openDelete)
    }

    @Test
    fun tapsThatWouldSaveFirst_areIgnoredFromADeleteTapUntilItsRequestIsTaken_andWhileSaveOrDeleteNoteRuns() =
        runTest(dispatcher) {
            val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
            val gate = CompletableDeferred<Unit>()
            notes.saveGate = gate

            assertFalse(vm.requestDeletePicker(EntityKind.Person))
            assertFalse("an Add tap while the save runs", vm.requestLinks(EntityKind.Project))
            assertFalse(vm.requestLinks(EntityKind.Person))
            assertFalse("a Delete… tap that would save first", vm.requestDeletePicker(EntityKind.Person))
            gate.complete(Unit)
            assertFalse("ignored until the request is taken", vm.requestLinks(EntityKind.Project))
            assertEquals(1, notes.saves.size)
            assertEquals(EntityKind.Person, vm.takeDeleteRequest { true })
            assertTrue("counts again", vm.requestLinks(EntityKind.Project))

            notes.saveGate = null
            val saving = createdEarlier(EditorKey(null, visit = 2), EntityKind.Person, "Eve")
            val saveGate = CompletableDeferred<Unit>()
            notes.saveGate = saveGate
            saving.save()
            assertFalse("while Save runs", saving.requestDeletePicker(EntityKind.Person))
            assertTrue("the ignored tap set no busy flag", saving.requestLinks(EntityKind.Project))
            saveGate.complete(Unit)
            assertEquals("the Save action's only", 2, notes.saves.size)
            assertNull(saving.uiState.value.openDelete)

            notes.saveGate = null
            notes.notes[7] = StoredNote("x")
            val deleting = createdEarlier(EditorKey(7, visit = 3), EntityKind.Person, "Fay")
            val deleteGate = CompletableDeferred<Unit>()
            notes.deleteGate = deleteGate
            deleting.deleteNote()
            assertFalse("while Delete note runs", deleting.requestDeletePicker(EntityKind.Person))
            assertTrue("the ignored tap set no busy flag", deleting.requestLinks(EntityKind.Project))
            deleteGate.complete(Unit)
            assertEquals(2, notes.saves.size)
            assertNull(deleting.uiState.value.openDelete)
        }

    @Test
    fun aTakeOfTheOtherRequest_whileARequestWaits_leavesItWaiting() = runTest(dispatcher) {
        val deleting = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        assertFalse(deleting.requestDeletePicker(EntityKind.Person))
        assertEquals(EntityKind.Person, deleting.uiState.value.openDelete)

        assertNull(deleting.takeLinksRequest { true })

        assertEquals(EntityKind.Person, deleting.uiState.value.openDelete)
        assertFalse("the busy flag is kept", deleting.requestLinks(EntityKind.Project))
        assertEquals(EntityKind.Person, deleting.takeDeleteRequest { true })
        assertTrue("counts again", deleting.requestLinks(EntityKind.Project))

        val adding = createdEarlier(EditorKey(null, visit = 2), EntityKind.Person, "Eve")
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate
        assertFalse(adding.requestLinks(EntityKind.Person))
        assertFalse("a Delete… tap that would save first is ignored", adding.requestDeletePicker(EntityKind.Person))
        gate.complete(Unit)
        assertEquals(EntityKind.Person, adding.uiState.value.openLinks)
        assertNull(adding.uiState.value.openDelete)

        assertNull(adding.takeDeleteRequest { true })

        assertEquals(EntityKind.Person, adding.uiState.value.openLinks)
        assertFalse("the busy flag is kept", adding.requestLinks(EntityKind.Project))
        assertEquals(EntityKind.Person, adding.takeLinksRequest { true })
        assertTrue("counts again", adding.requestLinks(EntityKind.Project))
        assertEquals("one save per request", 2, notes.saves.size)
    }

    @Test
    fun anEditorActionStartedAfterADeleteTap_duringTheSaveOrAfterIt_leavesNoRequest_andTapsCountAgain() =
        runTest(dispatcher) {
            val actions = mapOf<String, (EditorViewModel) -> Unit>(
                "Save" to { it.save() },
                "Delete note" to { it.deleteNote() },
                "a dialog" to { it.openDialog(EditorDialog.DatePicker) },
                "the Unlink sheet" to { it.openDialog(EditorDialog.Unlink) },
                "the delete picker of the other kind" to { vm ->
                    assertTrue("it opens at once", vm.requestDeletePicker(EntityKind.Project))
                    vm.openDeletePicker(EntityKind.Project, visit = 9)
                },
            )
            assertEditorActionsLapse(
                actions,
                request = { requestDeletePicker(EntityKind.Person) },
                pending = EditorUiState::openDelete,
                take = { takeDeleteRequest { true } },
            )
        }

    @Test
    fun aDeleteRequestTakenWhileTheEditorIsNotTheTopEntry_opensNoPicker_andTapsCountAgain() = runTest(dispatcher) {
        val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
        assertFalse(vm.requestDeletePicker(EntityKind.Person))
        assertEquals(EntityKind.Person, vm.uiState.value.openDelete)

        assertNull(vm.takeDeleteRequest { false })

        assertNull(vm.uiState.value.openDelete)
        assertNull("taken once", vm.takeDeleteRequest { true })
        assertTrue("counts again", vm.requestLinks(EntityKind.Project))
        assertTrue("Dora is stored now: the picker opens at once", vm.requestDeletePicker(EntityKind.Person))
    }

    @Test
    fun anEditorClearedDuringTheSaveBeforeTheDeletePicker_letsItFinish_andAsksForNothing() = runTest(dispatcher) {
        val entry = entry(EditorKey(null, visit = 1))
        collect(entry.vm)
        entry.vm.onPickerResult(PickerResult.Links(EntityKind.Person, emptySet(), listOf(NewEntity("k1", "Dora"))))
        val gate = CompletableDeferred<Unit>()
        notes.saveGate = gate
        assertFalse(entry.vm.requestDeletePicker(EntityKind.Person))

        entry.store.clear() // Back pops the editor
        gate.complete(Unit)

        assertEquals(setOf(500L), notes.notes.values.single().persons)
        assertNull(entry.vm.takeDeleteRequest { true })
    }

    @Test
    fun aChipRemovedDuringTheSaveBeforeTheDeletePicker_staysOutOfTheDraftAndOfLinkedIds_whileThePickerStillOpens() =
        runTest(dispatcher) {
            val vm = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
            val gate = CompletableDeferred<Unit>()
            notes.saveGate = gate
            assertFalse(vm.requestDeletePicker(EntityKind.Person))

            vm.removeLink(EntityKind.Person, vm.uiState.value.people.single())
            gate.complete(Unit)

            assertEquals(EntityKind.Person, vm.takeDeleteRequest { true })
            assertEquals(PickerPurpose.DeleteEntity(emptyList()), vm.openDeletePicker(EntityKind.Person, 2).purpose)
            assertEquals(emptyList<LinkChip>(), vm.uiState.value.people)
            assertTrue("the save stored her", entities.exists(EntityKind.Person, 500))
            vm.saveOnLeave()
            assertEquals("the next save unlinks her", emptySet<Long>(), notes.notes.values.single().persons)
        }

    @Test
    fun theSaveAction_insertsEvenABlankNote_andCloses() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        vm.save()

        assertEquals("", notes.notes.values.single().content)
        assertTrue(vm.uiState.value.closed)
    }

    @Test
    fun aRestoredDraft_adoptsTheInsertItsLostStateMissed() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val before = editor(EditorKey(null, visit = 1), handle)
        before.setDate(20_774)
        // The state Android captured right after onStop, before the ON_STOP insert below finished.
        val captured = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
        before.saveOnLeave()

        val restored = editor(EditorKey(null, visit = 1), captured)
        restored.saveOnLeave()

        assertEquals(1, notes.inserts)
        assertEquals(1, notes.notes.size)
        assertEquals(notes.notes.keys.single(), captured.get<Long>(EditorSavedState.KEY_NOTE_ID))
    }

    @Test
    fun aStoredNoteAboveTheCap_isCutOnLoad_withTheNotice_andLeavingWritesNothing() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("a".repeat(MAX_CONTENT_CHARS - 1) + "😀")
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)

        assertEquals(199_999, vm.content.text.length)
        assertEquals(UiText.Res(R.string.content_truncated), vm.uiState.value.message?.text)
        assertTrue(vm.uiState.value.message?.isError == true)
        vm.saveOnLeave()
        assertEquals(0, notes.saves.size)
    }

    @Test
    fun aStoredNoteOverTheLineLimit_isCutOnLoadToItsFirst100000Lines_withTheLineNotice_andLeavingWritesNothing() =
        runTest(dispatcher) {
            // Q14's probe note: 199,999 line breaks and "x", which crashed the editor at 200 % font (T22).
            notes.notes[7] = StoredNote("\n".repeat(199_999) + "x")
            val vm = editor(EditorKey(7, visit = 1))
            collect(vm)

            assertEquals("\n".repeat(MAX_CONTENT_LINES - 1), vm.content.text.toString())
            assertEquals(UiText.Res(R.string.content_lines_truncated), vm.uiState.value.message?.text)
            assertTrue(vm.uiState.value.message?.isError == true)
            vm.saveOnLeave()
            assertEquals(0, notes.saves.size)
        }

    @Test
    fun aStoredNoteOverBothLimits_isCutToTheShorterText_withTheNoticeOfTheLimitThatCutIt() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("\n".repeat(150_000) + "a".repeat(100_000)) // lines cut at unit 99,999
        notes.notes[8] = StoredNote("a".repeat(250_000) + "\n".repeat(MAX_CONTENT_LINES)) // characters cut first
        val byLines = editor(EditorKey(7, visit = 1))
        val byChars = editor(EditorKey(8, visit = 2))
        collect(byLines)
        collect(byChars)

        assertEquals(MAX_CONTENT_LINES - 1, byLines.content.text.length)
        assertEquals(UiText.Res(R.string.content_lines_truncated), byLines.uiState.value.message?.text)
        assertEquals("a".repeat(MAX_CONTENT_CHARS), byChars.content.text.toString())
        assertEquals(UiText.Res(R.string.content_truncated), byChars.uiState.value.message?.text)
    }

    @Test
    fun theFieldsCap_showsTheNoticeOfTheLimitThatCutTheChange() = runTest(dispatcher) {
        val lines = editor(EditorKey(null, visit = 1))
        val chars = editor(EditorKey(null, visit = 2))
        collect(lines)
        collect(chars)

        lines.content.edit {
            append("x\n".repeat(MAX_CONTENT_LINES))
            with(lines.contentCap) { transformInput() }
        }
        chars.content.edit {
            append("y".repeat(MAX_CONTENT_CHARS + 1))
            with(chars.contentCap) { transformInput() }
        }

        assertEquals("x\n".repeat(MAX_CONTENT_LINES - 1) + "x", lines.content.text.toString())
        assertEquals(UiText.Res(R.string.content_lines_truncated), lines.uiState.value.message?.text)
        assertTrue(lines.uiState.value.message?.isError == true)
        assertEquals(MAX_CONTENT_CHARS, chars.content.text.length)
        assertEquals(UiText.Res(R.string.content_truncated), chars.uiState.value.message?.text)
        assertTrue(chars.uiState.value.message?.isError == true)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun undo_neverRevertsTheLoadOfAStoredNote_onlyTheUsersEdits_andLeavingThenWritesNothing() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("kept")
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)
        val undo = vm.content.undoState

        undo.undo() // Ctrl+Z on a hardware keyboard, right after opening
        assertEquals("kept", vm.content.text.toString())
        vm.content.edit { append(" more") }
        undo.undo()
        undo.undo()

        assertEquals("kept", vm.content.text.toString())
        assertFalse(undo.canUndo)
        vm.saveOnLeave()
        assertEquals(0, notes.saves.size)
        assertEquals("kept", notes.notes.getValue(7).content)
    }

    @Test
    fun aVanishedNote_closesTheEditor_withNoteGone() = runTest(dispatcher) {
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)

        assertTrue(vm.uiState.value.closed)
        assertEquals(UiText.Res(R.string.note_gone), messages.pending.value.single().text)
        vm.saveOnLeave()
        assertEquals(0, notes.saves.size)
    }

    @Test
    fun aDraftOfAnOlderDataEpoch_isNeverSaved() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        vm.content.setTextAndPlaceCursorAtEnd("old data")

        settings.onDataReplaced()
        vm.saveOnLeave()
        vm.save()

        assertEquals(0, notes.saves.size)
    }

    @Test
    fun aFailedSaveOnLeave_reachesTheUserThroughAppMessages() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        vm.content.setTextAndPlaceCursorAtEnd("x")
        notes.saveError = AppError.StorageFull

        vm.saveOnLeave()

        val message = messages.pending.value.single()
        assertEquals(UiText.Res(R.string.editor_save_failed, listOf(UiText.Error(AppError.StorageFull))), message.text)
        assertTrue(message.isError)
    }

    @Test
    fun deletingADraftNeverInserted_closesWithoutAWriteOrAMessage() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.content.setTextAndPlaceCursorAtEnd("never kept")

        vm.deleteNote()
        vm.saveOnLeave()

        assertTrue(vm.uiState.value.closed)
        assertEquals(0, notes.saves.size)
        assertEquals(0, notes.deletes.size)
        assertTrue(messages.pending.value.isEmpty())
    }

    @Test
    fun deletingAnInsertedNote_postsOneNoteDeleted_andDropsTheDraft() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.content.setTextAndPlaceCursorAtEnd("to delete")
        vm.saveOnLeave()
        val noteId = notes.notes.keys.single()

        vm.deleteNote()
        vm.content.setTextAndPlaceCursorAtEnd("edited after")
        vm.saveOnLeave()

        assertEquals(listOf(setOf(noteId)), notes.deletes)
        assertEquals(1, notes.saves.size)
        assertEquals(UiText.Plural(R.plurals.batch_deleted, 1), messages.pending.value.single().text)
        assertNull(settings.draftInsert(notes.saves.single().draftKey))
        assertTrue(vm.uiState.value.closed)
    }

    @Test
    fun aSecondDeleteTap_whileTheDeleteRuns_orAfterIt_deletesNothingMore_andPostsNoSecondMessage() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("x")
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)
        val gate = CompletableDeferred<Unit>()
        notes.deleteGate = gate
        vm.openDialog(EditorDialog.DeleteNote)

        vm.deleteNote()
        assertNull("the dialog closes at once", vm.uiState.value.dialog)
        vm.deleteNote()
        gate.complete(Unit)
        vm.deleteNote()

        assertEquals(listOf(setOf(7L)), notes.deletes)
        assertEquals(UiText.Plural(R.plurals.batch_deleted, 1), messages.pending.value.single().text)
        assertTrue(vm.uiState.value.closed)
    }

    @Test
    fun deletingANoteAlreadyDeletedElsewhere_closesWithNoteGone() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("x")
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)
        notes.notes.remove(7)

        vm.deleteNote()

        assertEquals(UiText.Res(R.string.note_gone), messages.pending.value.single().text)
        assertTrue(vm.uiState.value.closed)
    }

    @Test
    fun theCheckboxOfASavedNote_writesAtOnce_andIsNoDraftChange() = runTest(dispatcher) {
        notes.notes[7] = StoredNote("kept")
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)
        var changed: Boolean? = null

        vm.setChecked(true) { changed = it }
        vm.saveOnLeave()

        assertEquals(true, changed)
        assertTrue(notes.notes.getValue(7).checked)
        assertTrue(vm.uiState.value.checked)
        assertEquals(0, notes.saves.size)
    }

    @Test
    fun aDeletePick_savesTheDraftFirst_thenShowsTheImpact_andTheDeleteDropsTheLink() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        entities.put(EntityKind.Person, 2, "Bob")
        notes.notes[7] = StoredNote("x", persons = setOf(1))
        entities.impact = DeleteImpact(n = 2, m = 1)
        val vm = editor(EditorKey(7, visit = 1))
        collect(vm)
        vm.linksPicker(EntityKind.Person, visit = 2)
        vm.onPickerResult(PickerResult.Links(EntityKind.Person, setOf(1, 2), emptyList()))

        vm.onPickerResult(PickerResult.Delete(EntityKind.Person, 2))

        assertEquals(setOf(1L, 2L), notes.notes.getValue(7).persons)
        assertEquals(EditorDialog.DeleteImpact(EntityKind.Person, 2, "Bob", 2, 1), vm.uiState.value.dialog)
        vm.deleteEntity(EntityKind.Person, 2)
        assertNull(vm.uiState.value.dialog)
        assertEquals(listOf("Alice"), vm.uiState.value.people.map { it.name })
        assertEquals(UiText.Res(R.string.person_deleted), vm.uiState.value.message?.text)
        vm.saveOnLeave()
        assertEquals("the delete alone changes no note", 1, notes.saves.size)
    }

    @Test
    fun aRestoredImpactDialog_rereadsItsNameAndCounts() = runTest(dispatcher) {
        entities.put(EntityKind.Project, 3, "Alpha")
        entities.impact = DeleteImpact(n = 4, m = 0)
        val handle = SavedStateHandle()
        editor(EditorKey(null, visit = 1), handle)
        handle[EditorSavedState.KEY_DIALOG] = "DeleteImpact:Project:3"

        val restored = editor(EditorKey(null, visit = 1), handle)
        collect(restored)

        assertEquals(EditorDialog.DeleteImpact(EntityKind.Project, 3, "Alpha", 4, 0), restored.uiState.value.dialog)
    }

    @Test
    fun aPrefilledEntityThatNoLongerExists_isDroppedFromTheChips() = runTest(dispatcher) {
        entities.put(EntityKind.Project, 3, "Alpha")
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 9, projectId = 3, epochDay = 20_774)))
        collect(vm)

        val state = vm.uiState.value
        assertFalse(state.loading)
        assertEquals(emptyList<LinkChip>(), state.people)
        assertEquals(listOf(LinkChip(3, null, "Alpha")), state.projects)
        assertEquals(20_774L, state.date?.toEpochDay())
    }

    @Test
    fun theFirstInsert_recordsItsDraftKey_beforeTheSavedStateSaysInserted() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        var savedStateAtThePut: Pair<Long?, List<String>?>? = null
        val recording = object : SettingsStore by settings {
            override suspend fun putDraftInsert(draftKey: String, record: DraftInsert) {
                savedStateAtThePut = handle.get<Long>(EditorSavedState.KEY_NOTE_ID) to
                    handle.get<ArrayList<String>>(EditorSavedState.KEY_NEW_PROJECT_KEYS)
                this@EditorViewModelRulesTest.settings.putDraftInsert(draftKey, record)
            }
        }
        val vm = editor(EditorKey(null, visit = 1), handle, recording)
        vm.onPickerResult(PickerResult.Links(EntityKind.Project, emptySet(), listOf(NewEntity("k9", "Beta"))))

        vm.saveOnLeave()

        assertEquals("not inserted yet when the record is put", null to listOf("k9"), savedStateAtThePut)
        val key = handle.get<String>(EditorSavedState.KEY_DRAFT_KEY)!!
        val noteId = handle.get<Long>(EditorSavedState.KEY_NOTE_ID)!!
        assertEquals(DraftInsert(noteId, emptyMap(), mapOf("k9" to 500L)), settings.draftInsert(key))
        assertEquals(emptyList<String>(), handle.get<ArrayList<String>>(EditorSavedState.KEY_NEW_PROJECT_KEYS))
    }

    // The mark of a note just created (DEC-110; testing.md I-59 (g)).

    @Test
    fun aNewNotesEditor_marksTheInsertedNote_whenCleared_afterTheRunningSave_andBeforeTheRecordIsDropped() =
        runTest(dispatcher) {
            val marksAtDrops = mutableListOf<Long?>()
            val recording = object : SettingsStore by settings {
                override suspend fun dropDraftInsert(draftKey: String) {
                    marksAtDrops += marker.noteId.value
                    this@EditorViewModelRulesTest.settings.dropDraftInsert(draftKey)
                }
            }
            marker.expect(1)
            val entry = entry(EditorKey(null, visit = 1), settingsStore = recording)
            entry.vm.content.setTextAndPlaceCursorAtEnd("Call Bob")
            entry.vm.saveOnLeave()
            val noteId = notes.notes.keys.single()
            assertNull("no mark while the entry lives", marker.noteId.value)
            val gate = CompletableDeferred<Unit>().also { notes.saveGate = it }
            entry.vm.content.setTextAndPlaceCursorAtEnd("Call Bob today")
            entry.vm.saveOnLeave()

            entry.store.clear()
            assertNull("not before the running save returned", marker.noteId.value)
            gate.complete(Unit)

            assertEquals(noteId, marker.noteId.value)
            assertEquals("Call Bob today", notes.notes.getValue(noteId).content)
            assertEquals("marked before its record is dropped", noteId, marksAtDrops.last())
        }

    @Test
    fun aRestoredDraftThatAdoptedItsInsert_isMarked() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val before = editor(EditorKey(null, visit = 1), handle)
        before.setDate(20_774)
        val captured = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
        before.saveOnLeave()
        marker.expect(1)

        entry(EditorKey(null, visit = 1), captured).store.clear()

        assertEquals(notes.notes.keys.single(), marker.noteId.value)
    }

    @Test
    fun aFailedLastSave_stillMarksTheInsertedNote() = runTest(dispatcher) {
        marker.expect(1)
        val entry = entry(EditorKey(null, visit = 1))
        entry.vm.content.setTextAndPlaceCursorAtEnd("x")
        entry.vm.saveOnLeave()
        notes.saveError = AppError.StorageFull
        entry.vm.content.setTextAndPlaceCursorAtEnd("xy")
        entry.vm.saveOnLeave()

        entry.store.clear()

        assertEquals(notes.notes.keys.single(), marker.noteId.value)
    }

    @Test
    fun anExistingNote_isNeverMarked() = assertNoMark(EditorKey(7, visit = 1)) { vm ->
        vm.content.setTextAndPlaceCursorAtEnd("edited")
        vm.saveOnLeave()
    }

    @Test
    fun aDraftNeverInserted_isNeverMarked() = assertNoMark(EditorKey(null, visit = 1)) { vm ->
        vm.saveOnLeave()
    }

    @Test
    fun aNoteDeletedInTheEditor_isNeverMarked() = assertNoMark(EditorKey(null, visit = 1)) { vm ->
        vm.content.setTextAndPlaceCursorAtEnd("x")
        vm.saveOnLeave()
        vm.deleteNote()
    }

    @Test
    fun aNoteGoneMeanwhile_isNeverMarked() = assertNoMark(EditorKey(null, visit = 1)) { vm ->
        vm.content.setTextAndPlaceCursorAtEnd("x")
        vm.saveOnLeave()
        notes.notes.clear()
        vm.content.setTextAndPlaceCursorAtEnd("xy")
        vm.saveOnLeave()
    }

    @Test
    fun aDraftOfAnOlderDataEpoch_isNeverMarked() = assertNoMark(EditorKey(null, visit = 1)) { vm ->
        vm.content.setTextAndPlaceCursorAtEnd("x")
        vm.saveOnLeave()
        settings.onDataReplaced()
    }

    // Templates (I-85; DEC-120 (3)–(5), ui.md § 6.15).

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun aPick_fillsTheOutline_atItsCursor_withoutAnUndoStep_closesTheDialog_andAsksForFocusOnce() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        vm.openTemplates()
        assertEquals(EditorDialog.Template, vm.uiState.value.dialog)
        vm.applyTemplate(DECISION)

        assertEquals(DECISION.text, vm.content.text.toString())
        assertEquals(TextRange(11), vm.content.selection)
        assertFalse("the outline is no undo step", vm.content.undoState.canUndo)
        assertNull(vm.uiState.value.dialog)
        assertTrue(vm.uiState.value.focusContent)
        vm.onContentFocused()
        assertFalse(vm.uiState.value.focusContent)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun aPickAfterTextTypedAndErased_keepsTheHistory_andTheFirstUndoRevertsThePick() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.content.edit { append("x") }
        vm.content.edit { delete(0, length) }

        pick(vm, DECISION)
        assertEquals(DECISION.text, vm.content.text.toString())
        vm.content.undoState.undo()
        assertEquals("", vm.content.text.toString())
        vm.content.undoState.undo()

        assertEquals("the user's own step is still there", "x", vm.content.text.toString())
    }

    @Test
    fun aPickWithoutTheDialogOpen_orASecondTap_doesNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        vm.applyTemplate(DECISION)
        assertEquals("", vm.content.text.toString())
        assertFalse(vm.uiState.value.focusContent)

        pick(vm, DECISION)
        vm.onContentFocused()
        vm.applyTemplate(MEETING) // a second tap before the dialog is gone

        assertEquals(DECISION.text, vm.content.text.toString())
        assertFalse(vm.uiState.value.focusContent)
    }

    @Test
    fun aPickOverBlankText_replacesItWhole_whereverTheCursorWas() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.content.edit {
            append(" \n\t ")
            selection = TextRange(2)
        }

        pick(vm, DECISION)

        assertEquals("the blanks are replaced, not kept", DECISION.text, vm.content.text.toString())
        assertEquals(TextRange(DECISION.cursor), vm.content.selection)
    }

    @Test
    fun aPickAfterTextArrivedWhileTheDialogWasOpen_closesTheDialog_andChangesNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.openTemplates()
        vm.content.edit { append("x") }

        vm.applyTemplate(DECISION)

        assertEquals("typed text is never replaced", "x", vm.content.text.toString())
        assertNull(vm.uiState.value.dialog)
        assertFalse(vm.uiState.value.focusContent)
        vm.saveOnLeave()
        assertEquals(StoredNote("x"), notes.notes.values.single())
    }

    @Test
    fun templates_areAvailableOnBlankOrUntouchedText_onlyForANewNote_andNeverOnceTheEditorClosed() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        assertTrue("empty", vm.templateAvailable())
        vm.content.edit { append(" \n\t") }
        assertTrue("spaces and line breaks", vm.templateAvailable())
        pick(vm, DECISION)
        assertTrue("the untouched outline", vm.templateAvailable())

        vm.content.edit { insert(DECISION.cursor, "Q") }
        assertFalse("typed", vm.templateAvailable())
        vm.openTemplates()
        assertNull("no dialog while unavailable", vm.uiState.value.dialog)
        vm.content.edit { delete(0, length) }
        assertTrue("cleared again", vm.templateAvailable())

        notes.notes[7] = StoredNote("")
        val stored = editor(EditorKey(7, visit = 2))
        collect(stored)
        assertFalse("a stored note, blank or not", stored.templateAvailable())
        stored.openTemplates()
        assertNull(stored.uiState.value.dialog)

        vm.save()
        assertTrue(vm.uiState.value.closed)
        assertFalse("a closed editor", vm.templateAvailable())
    }

    @Test
    fun anUntouchedTemplate_insertsNothing() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 1)))
        collect(vm)

        pick(vm, DECISION)
        vm.saveOnLeave()

        assertEquals(0, notes.saves.size)
    }

    @Test
    fun aPickedTemplateWithItsPrefillRemoved_insertsNothing() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 1)))
        collect(vm)

        pick(vm, DECISION)
        vm.removeLink(EntityKind.Person, vm.uiState.value.people.single())
        vm.saveOnLeave()

        assertEquals(0, notes.saves.size)
    }

    @Test
    fun anErasedTemplateWithItsPrefillKept_insertsNothing() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 1)))
        collect(vm)

        pick(vm, DECISION)
        vm.content.edit { delete(0, length) }
        vm.saveOnLeave()

        assertEquals(0, notes.saves.size)
    }

    @Test
    fun anErasedTemplateWithADateAdded_insertsTheEmptyNote() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 1)))
        collect(vm)

        pick(vm, DECISION)
        vm.content.edit { delete(0, length) }
        vm.setDate(20_774)
        vm.saveOnLeave()

        assertEquals(StoredNote("", date = 20_774, persons = setOf(1)), notes.notes.values.single())
    }

    @Test
    fun aPersonAddedToAnUntouchedTemplate_insertsTheNoteWithItsOutline() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 2, "Bob")
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        pick(vm, DECISION)
        vm.onPickerResult(PickerResult.Links(EntityKind.Person, setOf(2), emptyList()))
        vm.saveOnLeave()

        assertEquals(1, notes.saves.size)
        assertEquals(StoredNote(DECISION.text, persons = setOf(2)), notes.notes.values.single())
    }

    @Test
    fun aTopicTypedIntoTheOutline_insertsTheNoteOnce() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        pick(vm, DECISION)
        vm.content.edit { insert(DECISION.cursor, "Budget") }
        vm.saveOnLeave()
        vm.saveOnLeave()

        assertEquals(1, notes.saves.size)
        assertEquals("Decision – Budget\nDecided: \nContext: \nOptions: ", notes.notes.values.single().content)
    }

    @Test
    fun saveOnAnUntouchedTemplate_insertsItWithItsOutline() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        pick(vm, DECISION)
        vm.save()

        assertEquals(1, notes.saves.size)
        assertEquals(DECISION.text, notes.notes.values.single().content)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun aSecondTemplateOverAnUntouchedFirst_replacesIt_andInsertsNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)

        pick(vm, DECISION)
        pick(vm, MEETING)
        vm.saveOnLeave()

        assertEquals(MEETING.text, vm.content.text.toString())
        assertFalse("undo never brings back the first outline", vm.content.undoState.canUndo)
        assertEquals(0, notes.saves.size)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun undoAfterTyping_revertsOnlyTheTyping_andLeavingThenInsertsNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pick(vm, DECISION)
        vm.content.edit { insert(DECISION.cursor, "Budget") }

        vm.content.undoState.undo()
        vm.saveOnLeave()

        assertEquals(DECISION.text, vm.content.text.toString())
        assertFalse(vm.content.undoState.canUndo)
        assertEquals(0, notes.saves.size)
    }

    /**
     * The state copied as in [aRestoredDraft_adoptsTheInsertItsLostStateMissed]: a JVM `SavedStateHandle` cannot
     * restore `ContentStateSaver`'s content, so the outline and its cursor are put back by hand, as the real restore
     * does (the device half of I-85 restores it through a `Parcel`).
     */
    @Test
    fun aRebuiltEditor_keepsTheOutlineAsItsInitialContent_andTheOpenTemplateDialog() = runTest(dispatcher) {
        val restored = rebuiltAfterAPick(keepTemplateText = true)
        collect(restored)

        assertEquals(EditorDialog.Template, restored.uiState.value.dialog)
        restored.saveOnLeave()
        assertEquals("an untouched outline", 0, notes.saves.size)
        restored.content.edit { insert(DECISION.cursor, "Q") }
        restored.saveOnLeave()

        assertEquals(1, notes.inserts)
        assertEquals("Decision – Q\nDecided: \nContext: \nOptions: ", notes.notes.values.single().content)
    }

    @Test
    fun aRebuiltEditorWithoutTheSavedOutline_insertsTheOutline_theNegativeControl() = runTest(dispatcher) {
        val restored = rebuiltAfterAPick(keepTemplateText = false)
        collect(restored)

        restored.saveOnLeave()

        assertEquals(DECISION.text, notes.notes.values.single().content)
    }

    @Test
    fun aPickOnADraftAlreadyInsertedByALeave_isWrittenOnLeave_toTheSameNote() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        vm.setDate(20_774)
        vm.saveOnLeave() // a picker or Home covered the editor: the first insert
        val noteId = notes.notes.keys.single()

        pick(vm, DECISION)
        vm.saveOnLeave()

        assertEquals(2, notes.saves.size)
        assertEquals(noteId, notes.saves.last().noteId)
        assertEquals(DECISION.text, notes.notes.getValue(noteId).content)
    }

    // An earlier outline of the visit that undo or redo brings back (DEC-120 (5), (11); SPEC T50, T47-CR-2). Undo and
    // redo are called on `undoState` directly, as the key handler does.

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun undoBackToTheFirstOfTwoPicks_insertsNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)

        vm.content.undoState.undo()
        vm.saveOnLeave()

        assertEquals(DECISION.text, vm.content.text.toString())
        assertEquals(0, notes.saves.size)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun undoBackToAnEarlierOutline_offersTemplatesAgain_andAThirdPickReplacesIt() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)
        vm.content.undoState.undo()

        assertTrue("templates offered on Decision's untouched outline", vm.templateAvailable())
        pick(vm, RISK)
        assertEquals(RISK.text, vm.content.text.toString())
        vm.content.undoState.undo()
        vm.saveOnLeave()

        assertEquals(DECISION.text, vm.content.text.toString())
        assertEquals(0, notes.saves.size)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun anOutlineErasedBetweenTwoPicks_thenUndoneBackTo_insertsNothing() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pick(vm, DECISION)
        vm.content.edit { delete(0, length) }
        pick(vm, MEETING)

        vm.content.undoState.undo()
        assertEquals("", vm.content.text.toString())
        vm.content.undoState.undo()
        vm.saveOnLeave()

        assertEquals(DECISION.text, vm.content.text.toString())
        assertEquals(0, notes.saves.size)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun redoBackToAnEarlierOutline_insertsNothing_butUndoBackToTheUsersOwnTextInsertsIt() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)
        val undo = vm.content.undoState

        undo.undo()
        undo.undo()
        undo.redo()
        assertEquals(DECISION.text, vm.content.text.toString())
        vm.saveOnLeave()
        assertEquals(0, notes.saves.size)
        undo.redo()
        assertEquals(MEETING.text, vm.content.text.toString())
        vm.saveOnLeave()
        assertEquals(0, notes.saves.size)
        repeat(3) { undo.undo() }
        vm.saveOnLeave()

        assertEquals("the user's own text", StoredNote("x"), notes.notes.values.single())
        assertEquals(1, notes.saves.size)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun typingOverAnEarlierOutline_isAChange_andUndoingItIsNone() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)
        vm.content.undoState.undo()

        vm.content.edit { insert(DECISION.cursor, "Q") }
        assertFalse("typed", vm.templateAvailable())
        vm.content.undoState.undo()
        vm.saveOnLeave()
        assertEquals("typing reverted to an earlier outline is no change", 0, notes.saves.size)
        vm.content.edit { insert(DECISION.cursor, "Q") }
        vm.saveOnLeave()
        vm.saveOnLeave()

        assertEquals(1, notes.saves.size)
        assertEquals("Decision – Q\nDecided: \nContext: \nOptions: ", notes.notes.values.single().content)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun anEarlierOutlineWithTheTabsPrefill_keptOrRemoved_insertsNothing() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 1, "Alice")
        val vm = editor(EditorKey(null, visit = 1, prefill = NotePrefill(personId = 1)))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)
        vm.content.undoState.undo()

        vm.saveOnLeave()
        assertEquals("the prefill kept", 0, notes.saves.size)
        vm.removeLink(EntityKind.Person, vm.uiState.value.people.single())
        vm.saveOnLeave()

        assertEquals("the prefill removed", 0, notes.saves.size)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun aPersonAddedToAnEarlierOutline_insertsItWithThatOutline() = runTest(dispatcher) {
        entities.put(EntityKind.Person, 2, "Bob")
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)
        vm.content.undoState.undo()

        vm.onPickerResult(PickerResult.Links(EntityKind.Person, setOf(2), emptyList()))
        vm.saveOnLeave()

        assertEquals(1, notes.saves.size)
        assertEquals(StoredNote(DECISION.text, persons = setOf(2)), notes.notes.values.single())
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun saveOnAnEarlierOutline_insertsIt() = runTest(dispatcher) {
        val vm = editor(EditorKey(null, visit = 1))
        collect(vm)
        pickTwoOverTheUsersOwnSteps(vm)
        vm.content.undoState.undo()

        vm.save()

        assertEquals(1, notes.saves.size)
        assertEquals(DECISION.text, notes.notes.values.single().content)
    }

    @OptIn(ExperimentalFoundationApi::class)
    @Test
    fun afterTheFirstInsert_undoBackToAnEarlierOutline_isWrittenAsAnyEdit_andStillOffersTemplates() =
        runTest(dispatcher) {
            val vm = editor(EditorKey(null, visit = 1))
            collect(vm)
            vm.setDate(20_774)
            vm.saveOnLeave() // a picker or Home covered the editor: the first insert
            val noteId = notes.notes.keys.single()

            pickTwoOverTheUsersOwnSteps(vm)
            vm.saveOnLeave()
            assertEquals(MEETING.text, notes.notes.getValue(noteId).content)
            vm.content.undoState.undo()
            vm.saveOnLeave()

            assertEquals(3, notes.saves.size)
            assertEquals(listOf(null, noteId, noteId), notes.saves.map { it.noteId })
            assertEquals(StoredNote(DECISION.text, date = 20_774), notes.notes.values.single())
            assertTrue(
                "templates still offered on Decision's untouched outline after the first insert",
                vm.templateAvailable(),
            )
        }

    @Test
    fun aRebuiltEditorAfterUndoBackToAnEarlierOutline_insertsNothing() = runTest(dispatcher) {
        val restored = rebuiltAfterUndoBackToDecision(keepEarlierOutlines = true)
        collect(restored)

        restored.saveOnLeave()
        assertEquals("Decision's untouched outline, restored", 0, notes.saves.size)
        assertTrue(restored.templateAvailable())
        restored.content.edit { insert(DECISION.cursor, "Q") }
        restored.saveOnLeave()

        assertEquals(1, notes.inserts)
        assertEquals("Decision – Q\nDecided: \nContext: \nOptions: ", notes.notes.values.single().content)
    }

    @Test
    fun aRebuiltEditorWithoutTheEarlierOutlines_insertsThatOutline_theNegativeControl() = runTest(dispatcher) {
        val restored = rebuiltAfterUndoBackToDecision(keepEarlierOutlines = false)
        collect(restored)

        restored.saveOnLeave()

        assertEquals(DECISION.text, notes.notes.values.single().content)
    }

    /** Each earlier outline is kept once, oldest first, and never the last one, which is `templateText` (DEC-57). */
    @Test
    fun picks_recordEachEarlierOutlineOnce_andNeverTheLastOne() = runTest(dispatcher) {
        val handle = SavedStateHandle()
        val vm = editor(EditorKey(null, visit = 1), handle)
        collect(vm)
        val saved = EditorSavedState(handle)

        val recorded = listOf(DECISION, MEETING, DECISION, RISK, MEETING).map { outline ->
            pick(vm, outline)
            assertEquals(outline.text, saved.templateText)
            saved.earlierTemplateTexts
        }

        val expected = listOf(
            emptyList(),
            listOf(DECISION.text),
            listOf(MEETING.text),
            listOf(MEETING.text, DECISION.text),
            listOf(DECISION.text, RISK.text),
        )
        assertEquals(expected, recorded)
    }

    /** The template dialog opened and [outline] tapped. */
    private fun pick(vm: EditorViewModel, outline: TemplateOutline) {
        vm.openTemplates()
        vm.applyTemplate(outline)
    }

    /**
     * An editor rebuilt from the state of one that picked Decision and opened the template dialog again, without
     * `templateText` unless [keepTemplateText]; its content holds the outline at its cursor.
     */
    private fun TestScope.rebuiltAfterAPick(keepTemplateText: Boolean): EditorViewModel {
        val handle = SavedStateHandle()
        val before = editor(EditorKey(null, visit = 1), handle)
        collect(before)
        pick(before, DECISION)
        before.openTemplates()
        val captured = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
        if (!keepTemplateText) captured.remove<String>(EditorSavedState.KEY_TEMPLATE_TEXT)

        val restored = editor(EditorKey(null, visit = 1), captured)
        restored.content.edit {
            replace(0, length, DECISION.text)
            selection = TextRange(DECISION.cursor)
        }
        return restored
    }

    /**
     * "x" typed and erased in two steps, then Decision and Meeting picked: both picks keep the history (DEC-120 (4)),
     * so undo can bring Decision's outline back.
     */
    private fun pickTwoOverTheUsersOwnSteps(vm: EditorViewModel) {
        vm.content.edit { append("x") }
        vm.content.edit { delete(0, length) }
        pick(vm, DECISION)
        pick(vm, MEETING)
    }

    /**
     * An editor rebuilt, as in [rebuiltAfterAPick], from the state of one whose undo brought Decision's outline back
     * over Meeting's, without `earlierTemplateTexts` unless [keepEarlierOutlines]; its content holds Decision's
     * outline at its cursor with an empty history, as a restore leaves it.
     */
    @OptIn(ExperimentalFoundationApi::class)
    private fun TestScope.rebuiltAfterUndoBackToDecision(keepEarlierOutlines: Boolean): EditorViewModel {
        val handle = SavedStateHandle()
        val before = editor(EditorKey(null, visit = 1), handle)
        collect(before)
        pickTwoOverTheUsersOwnSteps(before)
        before.content.undoState.undo()
        val captured = SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) })
        if (!keepEarlierOutlines) captured.remove<ArrayList<String>>(EditorSavedState.KEY_EARLIER_TEMPLATE_TEXTS)

        val restored = editor(EditorKey(null, visit = 1), captured)
        restored.content.edit {
            replace(0, length, DECISION.text)
            selection = TextRange(DECISION.cursor)
        }
        restored.content.undoState.clearHistory()
        return restored
    }

    /** A collected editor of [key] whose draft holds an entity of [kind] named [name], created in a picker visit. */
    private fun TestScope.createdEarlier(key: EditorKey, kind: EntityKind, name: String): EditorViewModel {
        val vm = editor(key)
        collect(vm)
        vm.onPickerResult(PickerResult.Links(kind, emptySet(), listOf(NewEntity("k-$name", name))))
        return vm
    }

    /**
     * Each of [actions] started after a tap that saves first, during that save or after it, makes the tap's request
     * lapse, and taps count again (DEC-111 (7), (8)): the one check of I-62 (c) and I-67 (c), so their rules cannot
     * drift apart. [request] taps over a person created earlier, [pending] reads its waiting request, [take] takes it.
     */
    private fun TestScope.assertEditorActionsLapse(
        actions: Map<String, (EditorViewModel) -> Unit>,
        request: EditorViewModel.() -> Boolean,
        pending: (EditorUiState) -> EntityKind?,
        take: EditorViewModel.() -> EntityKind?,
    ) {
        actions.forEach { (name, action) ->
            val during = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
            val gate = CompletableDeferred<Unit>()
            notes.saveGate = gate
            assertFalse(during.request())
            action(during)
            gate.complete(Unit)
            assertNull("$name during the save", pending(during.uiState.value))
            assertTrue("$name during the save: counts again", during.requestLinks(EntityKind.Project))

            notes.saveGate = null
            val after = createdEarlier(EditorKey(null, visit = 1), EntityKind.Person, "Dora")
            assertFalse(after.request())
            assertEquals(EntityKind.Person, pending(after.uiState.value))
            // Save and Delete note are held, so the editor is still open: the count is what makes the request lapse.
            after.setDate(20_000)
            val held = CompletableDeferred<Unit>()
            notes.saveGate = held
            notes.deleteGate = held
            action(after)
            assertFalse("$name after the save: the editor is open", after.uiState.value.closed)
            assertNull("$name after the save", after.take())
            assertNull(pending(after.uiState.value))
            assertTrue("$name after the save: counts again", after.requestLinks(EntityKind.Project))
            held.complete(Unit)
            notes.saveGate = null
            notes.deleteGate = null
        }
    }

    /** An editor of [key] whose [change] leaves no mark once its entry is cleared, with its `visit` expected. */
    private fun assertNoMark(key: EditorKey, change: suspend (EditorViewModel) -> Unit) = runTest(dispatcher) {
        notes.notes[7] = StoredNote("stored")
        marker.expect(key.visit)
        val entry = entry(key)
        collect(entry.vm)
        change(entry.vm)

        entry.store.clear()

        assertNull(marker.noteId.value)
    }

    /** An editor built in its own [store], as a `NavEntry` holds it; clearing the store clears the editor. */
    private class Entry(val vm: EditorViewModel, val store: ViewModelStore)

    private fun TestScope.entry(
        key: EditorKey,
        handle: SavedStateHandle = SavedStateHandle(),
        settingsStore: SettingsStore = settings,
    ): Entry {
        val store = ViewModelStore()
        val factory = viewModelFactory { initializer { this@entry.editor(key, handle, settingsStore) } }
        return Entry(ViewModelProvider.create(store, factory)[EditorViewModel::class], store)
    }

    private fun TestScope.collect(vm: EditorViewModel) {
        backgroundScope.launch { vm.uiState.collect {} }
    }

    private fun TestScope.editor(
        key: EditorKey,
        handle: SavedStateHandle = SavedStateHandle(),
        settingsStore: SettingsStore = settings,
    ) = EditorViewModel(
        key,
        handle,
        notes,
        entities,
        settingsStore,
        messages,
        marker,
        FakeAppTime(),
        backgroundScope,
        AppDispatchers(dispatcher, dispatcher, dispatcher),
    )

    private companion object {
        /** The English outlines of Decision, Meeting and Risk (ui.md § 6.15), as the dialog hands them over. */
        val DECISION = TemplateOutline("Decision – \nDecided: \nContext: \nOptions: ", 11)
        val MEETING = TemplateOutline("Meeting – \nOutcomes: \nActions: \nPurpose: ", 10)
        val RISK = TemplateOutline("Risk – \nMitigation: \nImpact: \nLikelihood: ", 7)
    }
}

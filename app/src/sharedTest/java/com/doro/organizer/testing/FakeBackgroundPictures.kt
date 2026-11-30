package com.doro.organizer.testing

import android.net.Uri
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.pictures.BackgroundPictures
import com.doro.organizer.pictures.PictureSlotState
import com.doro.organizer.pictures.PictureStatus
import com.doro.organizer.pictures.Pictures
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * [BackgroundPictures] in memory (testing.md § 7): the test sets [state]; [choose] and [remove] are answered by
 * [onChoose] and [onRemove], which may suspend to hold the call; every call is recorded. Bound through
 * `TestOverrides.backgroundPictures`.
 */
class FakeBackgroundPictures(
    initial: Pictures = Pictures(NONE, NONE, busySlot = null),
) : BackgroundPictures {
    val state = MutableStateFlow(initial)
    override val pictures: StateFlow<Pictures> = state.asStateFlow()

    @Volatile
    var onChoose: suspend (PictureSlot) -> AppResult<Unit> = { AppResult.Ok(Unit) }

    @Volatile
    var onRemove: suspend (PictureSlot) -> AppResult<Unit> = { AppResult.Ok(Unit) }

    private val recorded = mutableListOf<Call>()

    /** Every call so far, oldest first. */
    val calls: List<Call> get() = synchronized(recorded) { recorded.toList() }

    override fun start() = record(Call.Start)

    override suspend fun choose(slot: PictureSlot, source: Uri): AppResult<Unit> {
        record(Call.Choose(slot))
        return onChoose(slot)
    }

    override suspend fun remove(slot: PictureSlot): AppResult<Unit> {
        record(Call.Remove(slot))
        return onRemove(slot)
    }

    private fun record(call: Call) = synchronized(recorded) { recorded += call }

    override fun toString() = "FakeBackgroundPictures"

    /** One recorded call; a `choose` keeps only its slot, never the document's Uri. */
    sealed interface Call {
        data object Start : Call

        data class Choose(val slot: PictureSlot) : Call

        data class Remove(val slot: PictureSlot) : Call
    }

    companion object {
        val NONE = PictureSlotState(PictureStatus.None, bitmap = null)
    }
}

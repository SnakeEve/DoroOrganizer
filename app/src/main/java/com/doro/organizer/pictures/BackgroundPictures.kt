package com.doro.organizer.pictures

import android.graphics.Bitmap
import android.net.Uri
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.model.PictureSlot
import kotlinx.coroutines.flow.StateFlow

/** What is known about a slot's stored copy (DEC-118 (4)). */
enum class PictureStatus {
    /** Not read yet: `start()` has not probed the slot. */
    Unknown,
    None,
    Chosen,

    /** The file exists but does not decode: shown nowhere, removable. */
    Unreadable,
}

/** A slot's status and its decoded picture while it is held (DEC-118 (5)). */
class PictureSlotState(val status: PictureStatus, val bitmap: Bitmap?) {
    override fun toString() = "PictureSlotState($status)" // never the picture (DEC-70)

    companion object {
        val UNKNOWN = PictureSlotState(PictureStatus.Unknown, null)
    }
}

/** Both slots and the slot an operation works on, if any. */
data class Pictures(val before: PictureSlotState, val after: PictureSlotState, val busySlot: PictureSlot?) {
    fun with(slot: PictureSlot, state: PictureSlotState): Pictures = when (slot) {
        PictureSlot.BeforeUnlock -> copy(before = state)
        PictureSlot.AfterUnlock -> copy(after = state)
    }

    override fun toString() = "Pictures(before=${before.status}, after=${after.status}, busySlot=$busySlot)"

    companion object {
        val UNKNOWN = Pictures(PictureSlotState.UNKNOWN, PictureSlotState.UNKNOWN, busySlot = null)
    }
}

/**
 * The two background pictures (DEC-118, architecture.md § Background pictures): one copy per slot in
 * `noBackupFilesDir/pictures/`, outside the database. One operation at a time; a second one is `AppError.Busy`.
 */
interface BackgroundPictures {
    val pictures: StateFlow<Pictures>

    /** Once, at process start: sweeps leftovers, probes both slots and decodes the after-unlock picture; detached. */
    fun start()

    /**
     * Copies the document [source] into [slot], detached from the caller. [source] stays in memory and is never
     * logged; a failure before the commit keeps the previous picture.
     */
    suspend fun choose(slot: PictureSlot, source: Uri): AppResult<Unit>

    /** Deletes the copy of [slot], detached from the caller. */
    suspend fun remove(slot: PictureSlot): AppResult<Unit>
}

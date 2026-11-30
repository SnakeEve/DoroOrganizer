package com.doro.organizer.testing

import com.doro.organizer.pictures.BackgroundPictures
import com.doro.organizer.pictures.PictureStatus
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout

/** An io dispatcher that runs one task at a time: the store's, so that [awaitStarted] can queue behind its start. */
fun serialIo(): CoroutineDispatcher = Dispatchers.IO.limitedParallelism(1)

/**
 * Returns once the started store's first part of `start()` has ended on [io], its [serialIo]: both slots probed, the
 * after-unlock picture decoded and the store's lock released, so a `choose` or `remove` that follows never finds it
 * taken. The probe's statuses appear while the lock is still held; the empty task queued after them on [io] runs only
 * once that first part has finished.
 */
suspend fun BackgroundPictures.awaitStarted(io: CoroutineDispatcher) {
    withTimeout(START_TIMEOUT_MS) {
        pictures.first { it.before.status != PictureStatus.Unknown && it.after.status != PictureStatus.Unknown }
    }
    withContext(io) {}
}

private const val START_TIMEOUT_MS = 30_000L

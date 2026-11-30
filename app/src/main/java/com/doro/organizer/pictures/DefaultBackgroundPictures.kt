package com.doro.organizer.pictures

import android.content.ContentResolver
import android.graphics.Bitmap
import android.net.Uri
import android.provider.OpenableColumns
import android.system.ErrnoException
import android.system.Os
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.core.coroutines.runDetached
import com.doro.organizer.core.io.isNoSpace
import com.doro.organizer.core.io.syncDirectory
import com.doro.organizer.core.io.syncFile
import com.doro.organizer.core.log.AppLog
import com.doro.organizer.core.result.AppError
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.core.result.PictureRejection
import com.doro.organizer.model.PictureSlot
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.InputStream
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Test seams with the production behavior as defaults (as `DefaultKeyVault`'s): [openNew] opens the encoded copy
 * `<file>.new`, [beforeCommit] runs between its sync and the verifying decode.
 */
class PictureSeams(
    val openNew: (File) -> FileOutputStream = ::FileOutputStream,
    val beforeCommit: () -> Unit = {},
) {
    override fun toString() = "PictureSeams"
}

/**
 * The production [BackgroundPictures] (DEC-118 (4), (5); architecture.md § Background pictures) over [dir]
 * (`noBackupFilesDir/pictures`). One [Mutex] serializes every file operation; `choose` and `remove` take it with
 * `tryLock` and are `Busy` otherwise. All file work and every decode run on `dispatchers.io` in [applicationScope].
 * [screen] is the screen's short and long side; [beforeWanted] says when the before-unlock picture is held.
 */
class DefaultBackgroundPictures(
    private val resolver: ContentResolver,
    dir: File,
    private val screen: () -> PixelSize,
    private val dispatchers: AppDispatchers,
    private val applicationScope: CoroutineScope,
    private val beforeWanted: Flow<Boolean>,
    private val seams: PictureSeams = PictureSeams(),
) : BackgroundPictures {
    private val files = PictureFiles(dir)
    private val mutex = Mutex()
    private val started = AtomicBoolean(false)
    private val state = MutableStateFlow(Pictures.UNKNOWN)

    /** The last [beforeWanted] value, written under [mutex]. */
    @Volatile
    private var beforeHeld = false

    override val pictures: StateFlow<Pictures> = state.asStateFlow()

    override fun start() {
        if (!started.compareAndSet(false, true)) return
        applicationScope.launch(dispatchers.io) {
            mutex.withLock {
                files.sweep()
                for (slot in PictureSlot.entries) {
                    val probed = probed(slot)
                    state.update { it.with(slot, probed) }
                }
                if (state.value.after.status == PictureStatus.Chosen) display(PictureSlot.AfterUnlock)
            }
            beforeWanted.distinctUntilChanged().collect { wanted ->
                // A first `false` matches the initial state, in which no before bitmap is ever held: nothing to do,
                // so no lock that a `choose` right after the probe would find taken.
                if (wanted == beforeHeld) return@collect
                mutex.withLock {
                    beforeHeld = wanted
                    val before = state.value.before
                    if (!wanted) {
                        state.update { it.with(PictureSlot.BeforeUnlock, PictureSlotState(before.status, null)) }
                    } else if (before.status == PictureStatus.Chosen && before.bitmap == null) {
                        display(PictureSlot.BeforeUnlock)
                    }
                }
            }
        }
    }

    override suspend fun choose(slot: PictureSlot, source: Uri): AppResult<Unit> {
        if (!mutex.tryLock()) return AppResult.Err(AppError.Busy)
        state.update { it.copy(busySlot = slot) }
        return applicationScope.runDetached {
            withContext(dispatchers.io) {
                try {
                    copyAndCommit(slot, source)
                    AppResult.Ok(Unit)
                } catch (e: Refused) {
                    AppResult.Err(e.error)
                } finally {
                    files.incoming.delete()
                    files.pending(slot).delete()
                    state.update { it.copy(busySlot = null) }
                    mutex.unlock()
                }
            }
        }
    }

    override suspend fun remove(slot: PictureSlot): AppResult<Unit> {
        if (!mutex.tryLock()) return AppResult.Err(AppError.Busy)
        return applicationScope.runDetached {
            withContext(dispatchers.io) {
                try {
                    val file = files.of(slot)
                    file.delete()
                    files.pending(slot).delete()
                    if (file.exists()) {
                        AppResult.Err(AppError.FileAccess)
                    } else {
                        state.update { it.with(slot, PictureSlotState(PictureStatus.None, null)) }
                        AppResult.Ok(Unit)
                    }
                } finally {
                    mutex.unlock()
                }
            }
        }
    }

    /** Steps (i) to (iv) of `choose` (DEC-118 (4)); a [Refused] before the rename leaves the slot as it was. */
    private fun copyAndCommit(slot: PictureSlot, source: Uri) {
        if ((reportedSize(source) ?: 0L) > PictureLimits.MAX_BYTES) refuse(PictureRejection.TooLarge)
        copyToIncoming(source)
        val supported = try {
            pictureFormatOf(files.incoming) != null
        } catch (e: IOException) {
            throw failed("format check", e, AppError.FileAccess)
        }
        if (!supported) refuse(PictureRejection.UnsupportedFormat) // before any decode (DEC-118 (12)(c))
        val bitmap = try {
            decodeForStore(files.incoming, screen())
        } catch (e: HeaderRefusal) {
            refuse(e.reason)
        } catch (e: IOException) {
            refuse(PictureRejection.NotAPicture)
        }
        val pending = files.pending(slot)
        encode(bitmap, pending)
        seams.beforeCommit()
        val verified = try {
            decodeForDisplay(pending)
        } catch (e: Exception) { // as display(): any failure of this decode, not only an IOException
            AppLog.d("pictures: verify decode failed: ${e.javaClass.simpleName}")
            refuse(PictureRejection.NotAPicture)
        }
        try {
            Os.rename(pending.path, files.of(slot).path)
        } catch (e: ErrnoException) {
            throw failed("commit", e, ownWriteError(e))
        }
        syncDirectory(files.dir)
        val held = slot == PictureSlot.AfterUnlock || beforeHeld
        state.update { it.with(slot, PictureSlotState(PictureStatus.Chosen, verified.takeIf { held })) }
    }

    /**
     * Step (i): the size the provider reports; null when it reports none or its query fails. The column is looked up by
     * name: a provider may ignore the projection and return its own columns.
     */
    private fun reportedSize(source: Uri): Long? = try {
        resolver.query(source, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
            val column = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (column >= 0 && cursor.moveToFirst() && !cursor.isNull(column)) {
                cursor.getLong(column).takeIf { it > 0 }
            } else {
                null
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        AppLog.d("pictures: size query failed: ${e.javaClass.simpleName}")
        null
    }

    /**
     * Step (ii): copies [source] to the private `incoming.tmp`, refused once it passes [PictureLimits.MAX_BYTES].
     * Every exception from the provider's side is `FileAccess`, a failed write of the copy `StorageFull` or
     * `FileAccess`; none leaves the store, because a provider's exception may carry the Uri.
     */
    private fun copyToIncoming(source: Uri) {
        val input = fromProvider("open") { resolver.openInputStream(source) }
            ?: throw failed("open", null, AppError.FileAccess)
        var failure: Refused? = null
        try {
            files.dir.mkdirs()
            ownWrite("copy") { FileOutputStream(files.incoming).use { out -> copy(input, out) } }
        } catch (e: Refused) {
            failure = e
        }
        try {
            fromProvider("close") { input.close() }
        } catch (e: Refused) {
            failure = failure ?: e
        }
        failure?.let { throw it }
    }

    private fun copy(input: InputStream, out: FileOutputStream) {
        val buffer = ByteArray(COPY_BUFFER_BYTES)
        var total = 0L
        while (true) {
            val count = fromProvider("read") { input.read(buffer) }
            if (count < 0) return
            total += count
            if (total > PictureLimits.MAX_BYTES) refuse(PictureRejection.TooLarge)
            ownWrite("copy") { out.write(buffer, 0, count) }
        }
    }

    /**
     * Step (iv): encodes [bitmap] into [target] without metadata, as JPEG at quality 90 or as PNG when it has an
     * alpha channel, and syncs it. `Bitmap.compress` swallows its stream's exception (it returns false, and may return
     * true when only a flush failed), so the stream records the first one: any recorded failure fails the encode and
     * decides its class.
     */
    private fun encode(bitmap: Bitmap, target: File) {
        val format = if (bitmap.hasAlpha()) Bitmap.CompressFormat.PNG else Bitmap.CompressFormat.JPEG
        ownWrite("encode") {
            seams.openNew(target).use { out ->
                val recording = RecordingOutputStream(out)
                val written = try {
                    bitmap.compress(format, JPEG_QUALITY, recording)
                } catch (e: Exception) {
                    AppLog.d("pictures: compress threw: ${e.javaClass.simpleName}")
                    false
                }
                val cause = recording.failure
                if (!written || cause != null) {
                    throw failed("encode", cause, cause?.let(::ownWriteError) ?: AppError.FileAccess)
                }
                syncFile(out.fd)
            }
        }
    }

    /** The status of [slot]'s file from a header-only probe. */
    private fun probed(slot: PictureSlot): PictureSlotState {
        val file = files.of(slot)
        val status = when {
            !file.exists() -> PictureStatus.None
            headerDecodes(file) -> PictureStatus.Chosen
            else -> PictureStatus.Unreadable
        }
        return PictureSlotState(status, null)
    }

    /** Decodes [slot]'s file for display; a file that does not decode turns the slot `Unreadable`. Under [mutex]. */
    private fun display(slot: PictureSlot) {
        val bitmap = try {
            decodeForDisplay(files.of(slot))
        } catch (e: Exception) {
            AppLog.d("pictures: display decode failed: ${e.javaClass.simpleName}")
            null
        }
        val status = if (bitmap != null) PictureStatus.Chosen else PictureStatus.Unreadable
        state.update { it.with(slot, PictureSlotState(status, bitmap)) }
    }

    /** Runs [block] on the provider's side: every exception but a cancellation is `FileAccess`. */
    private inline fun <T> fromProvider(step: String, block: () -> T): T = try {
        block()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw failed(step, e, AppError.FileAccess)
    }

    /** Runs [block] on the app's own files: an `IOException` is `StorageFull` or `FileAccess`. */
    private inline fun <T> ownWrite(step: String, block: () -> T): T = try {
        block()
    } catch (e: IOException) {
        throw failed(step, e, ownWriteError(e))
    }

    private fun ownWriteError(e: Throwable): AppError = if (e.isNoSpace()) AppError.StorageFull else AppError.FileAccess

    /** Logs the class name only (DEC-70): the exception of a provider may carry the Uri. */
    private fun failed(step: String, cause: Throwable?, error: AppError): Refused {
        AppLog.d("pictures: $step failed: ${cause?.javaClass?.simpleName ?: "no stream"}")
        return Refused(error)
    }

    private fun refuse(reason: PictureRejection): Nothing = throw Refused(AppError.InvalidPicture(reason))

    override fun toString() = "DefaultBackgroundPictures"

    /** Ends a `choose` with [error]; never leaves the store and holds no cause, so no Uri travels with it. */
    private class Refused(val error: AppError) : Exception()

    private companion object {
        const val COPY_BUFFER_BYTES = 64 * 1024
        const val JPEG_QUALITY = 90
    }
}

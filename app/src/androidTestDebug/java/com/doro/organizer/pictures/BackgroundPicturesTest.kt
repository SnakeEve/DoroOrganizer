package com.doro.organizer.pictures

import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Debug
import android.system.ErrnoException
import android.system.OsConstants
import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.core.result.AppError
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.core.result.PictureRejection
import com.doro.organizer.debug.RecordingDocumentsProvider
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.testing.ApplicationScopeRule
import com.doro.organizer.testing.PictureFixtures
import com.doro.organizer.testing.SENTINEL
import com.doro.organizer.testing.TestDocument
import com.doro.organizer.testing.awaitStarted
import com.doro.organizer.testing.ownLogThrough
import com.doro.organizer.testing.resetRecordingProvider
import com.doro.organizer.testing.serialIo
import com.doro.organizer.testing.shellLines
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.util.concurrent.CountDownLatch
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/**
 * testing.md I-76 (DEC-118 (4)): the real store on a temporary directory, with documents of the debug
 * `RecordingDocumentsProvider` as the pickers return them. A small screen (600 × 1000) keeps the copies small.
 */
@RunWith(AndroidJUnit4::class)
class BackgroundPicturesTest {
    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val scope = ApplicationScopeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private lateinit var dir: File

    @Before
    fun setUp() {
        resetRecordingProvider(context)
        dir = File(folder.root, "pictures")
    }

    @After
    fun tearDown() = resetRecordingProvider(context)

    @Test
    fun anOpaquePhoto_isStoredAsAJpegAtItsTargetSize_withoutMetadata() = runBlocking<Unit> {
        val store = started()

        assertEquals(AppResult.Ok(Unit), store.choose(PictureSlot.AfterUnlock, document("photo.jpg", PictureFixtures.photoJpeg())))

        val bytes = slotFile(PictureSlot.AfterUnlock).readBytes()
        assertEquals(PictureFormat.Jpeg, pictureFormatOf(slotFile(PictureSlot.AfterUnlock)))
        assertEquals(pictureTargetSize(1200, 1600, SCREEN.width, SCREEN.height), boundsOf(bytes))
        assertFalse("no EXIF in a stored copy", PictureFixtures.hasExifSegment(bytes))
        val after = store.pictures.value.after
        assertEquals(PictureStatus.Chosen, after.status)
        assertEquals(PixelSize(750, 1000), after.bitmap?.let { PixelSize(it.width, it.height) })
        assertEquals(listOf(AFTER_FILE), dir.list().orEmpty().sorted())
    }

    @Test
    fun aPngWithTransparentPixels_isStoredAsAPngThatKeepsThem() = runBlocking<Unit> {
        val store = started()

        assertEquals(AppResult.Ok(Unit), store.choose(PictureSlot.AfterUnlock, document("clear.png", PictureFixtures.transparentPng())))

        assertEquals(PictureFormat.Png, pictureFormatOf(slotFile(PictureSlot.AfterUnlock)))
        val stored = checkNotNull(BitmapFactory.decodeFile(slotFile(PictureSlot.AfterUnlock).path))
        assertEquals(PixelSize(300, 200), PixelSize(stored.width, stored.height)) // smaller than the screen: never upscaled
        assertEquals(0, stored.getPixel(10, 100) ushr 24)
        assertEquals(0xFF, stored.getPixel(290, 100) ushr 24)
    }

    @Test
    fun anOrientation6Jpeg_comesOutUpright_andWithoutItsExif() = runBlocking<Unit> {
        val store = started()
        val oriented = PictureFixtures.orientedJpeg()
        assertTrue(PictureFixtures.hasExifSegment(oriented))

        assertEquals(AppResult.Ok(Unit), store.choose(PictureSlot.BeforeUnlock, document("turned.jpg", oriented)))

        val bytes = slotFile(PictureSlot.BeforeUnlock).readBytes()
        assertEquals(
            PixelSize(PictureFixtures.ORIENTED_STORED_HEIGHT, PictureFixtures.ORIENTED_STORED_WIDTH),
            boundsOf(bytes),
        )
        assertFalse("no EXIF (orientation, GPS) in a stored copy", PictureFixtures.hasExifSegment(bytes))
    }

    @Test
    fun aStillPngNamedJpg_isStoredLikeAnyPng() = runBlocking<Unit> {
        val store = started()

        assertEquals(AppResult.Ok(Unit), store.choose(PictureSlot.AfterUnlock, document("png-as.jpg", PictureFixtures.transparentPng())))

        assertEquals(PictureFormat.Png, pictureFormatOf(slotFile(PictureSlot.AfterUnlock)))
    }

    @Test
    fun otherFormats_andAnAnimatedPng_areUnsupported_andKeepThePreviousPicture() = runBlocking<Unit> {
        val store = withPrevious()
        val refused = mapOf(
            "gif-as.jpg" to PictureFixtures.twoFrameGif(),
            "anim.png" to PictureFixtures.animatedPng(),
            "notes.txt" to PictureFixtures.text(),
            "noise.png" to PictureFixtures.randomBytes(),
        )
        for ((name, bytes) in refused) {
            store.assertRefused(PictureRejection.UnsupportedFormat, document(name, bytes), name)
        }
    }

    @Test
    fun aJpegThatDoesNotDecode_isNotAPicture() = runBlocking<Unit> {
        val store = withPrevious()

        store.assertRefused(PictureRejection.NotAPicture, document("broken.jpg", PictureFixtures.jpegSignatureThenRandomBytes()))
    }

    @Test
    fun aReportedSizeAbove64MiB_isTooLarge_withoutACopy() = runBlocking<Unit> {
        val store = withPrevious()
        RecordingDocumentsProvider.reportedSize = PictureLimits.MAX_BYTES + 1

        store.assertRefused(PictureRejection.TooLarge, document("big.jpg", PictureFixtures.photoJpeg()))
        assertEquals("the size alone decided: nothing was opened", emptyList<String>(), RecordingDocumentsProvider.modes)
    }

    @Test
    fun anUnreportedSize_thatPasses64MiBWhileCopying_isTooLarge() = runBlocking<Unit> {
        val store = withPrevious()
        RecordingDocumentsProvider.sizeUnknown = true
        val big = TestDocument.named(context, "unreported.jpg")
        RandomAccessFile(big.file, "rw").use { file ->
            file.write(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()))
            file.setLength(PictureLimits.MAX_BYTES + 1)
        }

        store.assertRefused(PictureRejection.TooLarge, big.uri)
    }

    /** The owed device check of DEC-118: the header listener refuses before any pixel allocation (17,000 × 6,000 × 4 B). */
    @Test
    fun a17000x6000Header_isTooLarge_beforeAnyPixelIsAllocated() = runBlocking<Unit> {
        val store = withPrevious()
        val nativeBefore = Debug.getNativeHeapAllocatedSize()

        store.assertRefused(PictureRejection.TooLarge, document("huge.png", PictureFixtures.hugePngHeader()))

        val grown = Debug.getNativeHeapAllocatedSize() - nativeBefore
        assertTrue("the native heap grew by $grown bytes", grown < 50L * 1024 * 1024)
    }

    @Test
    fun providerFailures_areFileAccess_withoutACrash_andWithoutTheUriOrMessageInTheLog() = runBlocking<Unit> {
        val store = withPrevious()
        shellLines("logcat -c")
        val uri = TestDocument.inFolder(context, SENTINEL, "photo.jpg").apply { file.writeBytes(PictureFixtures.photoJpeg()) }.uri

        RecordingDocumentsProvider.readFailsInStream = true
        store.assertFailed(AppError.FileAccess, uri, "a stream that throws")
        RecordingDocumentsProvider.readFailsInStream = false
        RecordingDocumentsProvider.failRead = UnsupportedOperationException("no stream for $SENTINEL")
        store.assertFailed(AppError.FileAccess, uri, "UnsupportedOperationException")
        RecordingDocumentsProvider.failRead = NullPointerException()
        store.assertFailed(AppError.FileAccess, uri, "NullPointerException")
        Log.i(LOG_TAG, END_MARKER)

        val log = ownLogThrough(END_MARKER)
        assertTrue("the end marker did not reach this process's log (${log.size} lines read)", log.any { END_MARKER in it })
        assertFalse("the sentinel reached this process's log", log.any { SENTINEL in it })
    }

    @Test
    fun aWriteThatFailsHalfway_isFileAccess() = runBlocking<Unit> {
        val store = withPrevious(PictureSeams(openNew = { FailingStream(it, IOException("injected")) }))

        store.assertFailed(AppError.FileAccess, document("photo.jpg", PictureFixtures.photoJpeg()))
    }

    @Test
    fun aWriteThatFailsWithNoSpace_isStorageFull() = runBlocking<Unit> {
        val noSpace = IOException(ErrnoException("write", OsConstants.ENOSPC))
        val store = withPrevious(PictureSeams(openNew = { FailingStream(it, noSpace) }))

        store.assertFailed(AppError.StorageFull, document("photo.jpg", PictureFixtures.photoJpeg()))
    }

    @Test
    fun aSecondOperation_whileOneIsHeldBeforeItsCommit_isBusy() = runBlocking<Unit> {
        val reached = CompletableDeferred<Unit>()
        val release = CountDownLatch(1)
        val store = started(PictureSeams(beforeCommit = { reached.complete(Unit); release.await() }))
        val photo = document("photo.jpg", PictureFixtures.photoJpeg())

        val first = async { store.choose(PictureSlot.AfterUnlock, photo) }
        try {
            withTimeout(TIMEOUT) { reached.await() }
            assertEquals(PictureSlot.AfterUnlock, store.pictures.value.busySlot)
            assertEquals(AppResult.Err(AppError.Busy), store.choose(PictureSlot.BeforeUnlock, photo))
            assertEquals(AppResult.Err(AppError.Busy), store.remove(PictureSlot.AfterUnlock))
        } finally {
            release.countDown() // a failed check must not leave the held choose blocking an io thread
        }

        assertEquals(AppResult.Ok(Unit), first.await())
        assertNull(store.pictures.value.busySlot)
        assertEquals(PictureStatus.None, store.pictures.value.before.status)
    }

    @Test
    fun remove_deletesTheCopy_andGivesNone() = runBlocking<Unit> {
        val store = withPrevious()

        assertEquals(AppResult.Ok(Unit), store.remove(PictureSlot.AfterUnlock))

        assertFalse(slotFile(PictureSlot.AfterUnlock).exists())
        assertEquals(PictureStatus.None, store.pictures.value.after.status)
        assertNull(store.pictures.value.after.bitmap)
        assertEquals(emptyList<String>(), dir.list().orEmpty().toList())
    }

    /** A started store whose start has ended ([awaitStarted]): both slots probed and its lock free. */
    private suspend fun started(seams: PictureSeams = PictureSeams()): DefaultBackgroundPictures {
        val io = serialIo()
        val production = AppDispatchers.production()
        val store = DefaultBackgroundPictures(
            context.contentResolver, dir, { SCREEN }, AppDispatchers(production.main, io, production.default), scope.scope,
            MutableStateFlow(false), seams,
        )
        store.start()
        store.awaitStarted(io)
        return store
    }

    /**
     * A started store whose after-unlock slot already holds a picture, the previous one every failure must keep. With
     * [seams], a second store with them is started on the same directory, which reads that picture back from disk.
     */
    private suspend fun withPrevious(seams: PictureSeams? = null): DefaultBackgroundPictures {
        val store = started()
        val previous = document("previous.jpg", PictureFixtures.photoJpeg(640, 480))
        assertEquals(AppResult.Ok(Unit), store.choose(PictureSlot.AfterUnlock, previous))
        synchronized(RecordingDocumentsProvider.modes) { RecordingDocumentsProvider.modes.clear() }
        if (seams == null) return store
        val seamed = started(seams)
        assertNotNull("the previous picture, decoded at start", seamed.pictures.value.after.bitmap)
        return seamed
    }

    private suspend fun DefaultBackgroundPictures.assertRefused(reason: PictureRejection, source: Uri, label: String = "") =
        assertFailed(AppError.InvalidPicture(reason), source, label)

    /** [source] fails with [error], and the previous picture's file, status and bitmap are all unchanged. */
    private suspend fun DefaultBackgroundPictures.assertFailed(error: AppError, source: Uri, label: String = "") {
        val file = slotFile(PictureSlot.AfterUnlock)
        val bytes = file.readBytes()
        val before = pictures.value.after

        assertEquals(label, AppResult.Err(error), choose(PictureSlot.AfterUnlock, source))

        assertArrayEquals(label, bytes, file.readBytes())
        assertEquals(label, PictureStatus.Chosen, pictures.value.after.status)
        assertSame(label, before.bitmap, pictures.value.after.bitmap)
        assertNotNull(label, before.bitmap)
        assertNull(label, pictures.value.busySlot)
        assertEquals(label, listOf(AFTER_FILE), dir.list().orEmpty().toList())
    }

    private fun document(name: String, bytes: ByteArray): Uri =
        TestDocument.named(context, name).apply { file.writeBytes(bytes) }.uri

    private fun slotFile(slot: PictureSlot) =
        File(dir, if (slot == PictureSlot.AfterUnlock) AFTER_FILE else "before-unlock.img")

    private fun boundsOf(bytes: ByteArray): PixelSize {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        return PixelSize(options.outWidth, options.outHeight)
    }

    /** Writes 1 KiB of the encoded copy, then every write throws [failure]. */
    private class FailingStream(file: File, private val failure: IOException) : FileOutputStream(file) {
        private var written = 0

        override fun write(b: Int) = write(byteArrayOf(b.toByte()), 0, 1)

        override fun write(b: ByteArray, off: Int, len: Int) {
            if (written >= HALF_WRITTEN_BYTES) throw failure
            super.write(b, off, len)
            written += len
        }
    }

    private companion object {
        val SCREEN = PixelSize(600, 1000)
        val TIMEOUT = 30.seconds
        const val AFTER_FILE = "after-unlock.img"
        const val HALF_WRITTEN_BYTES = 1024
        const val LOG_TAG = "BackgroundPicturesTest"
        const val END_MARKER = "BackgroundPicturesTest: end of the provider failures"
    }
}

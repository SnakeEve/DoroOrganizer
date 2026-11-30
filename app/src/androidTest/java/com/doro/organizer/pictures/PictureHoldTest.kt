package com.doro.organizer.pictures

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.testing.ApplicationScopeRule
import com.doro.organizer.testing.PictureFixtures
import java.io.File
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/**
 * testing.md L-60 (DEC-118 (4), (5)): what `start()` reads and sweeps, and which bitmap is held when, with a
 * [MutableStateFlow] as `beforeWanted`. Files are planted before `start()`, as a previous process left them.
 */
@RunWith(AndroidJUnit4::class)
class PictureHoldTest {
    @get:Rule
    val folder = TemporaryFolder()

    @get:Rule
    val scope = ApplicationScopeRule()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val wanted = MutableStateFlow(false)
    private val dir by lazy { File(folder.root, "pictures").apply { check(mkdirs()) } }

    @Test
    fun atStart_theStatusesComeFromProbes_andOnlyTheAfterUnlockPictureIsDecoded() = runBlocking<Unit> {
        plant(BEFORE, PictureFixtures.photoJpeg(320, 480))
        plant(AFTER, PictureFixtures.photoJpeg(480, 320))

        val pictures = started().pictures.awaitFirst { it.after.bitmap != null }

        assertEquals(PictureStatus.Chosen, pictures.before.status)
        assertNull(pictures.before.bitmap)
        assertEquals(PictureStatus.Chosen, pictures.after.status)
        assertEquals(480, pictures.after.bitmap?.width)
    }

    @Test
    fun beforeWanted_decodesTheBeforeUnlockPicture_andDropsItAgain_keepingItsStatus() = runBlocking<Unit> {
        plant(BEFORE, PictureFixtures.photoJpeg(320, 480))
        plant(AFTER, PictureFixtures.photoJpeg(480, 320))
        val store = started()
        val after = store.pictures.awaitFirst { it.after.bitmap != null }.after.bitmap

        wanted.value = true
        assertEquals(320, store.pictures.awaitFirst { it.before.bitmap != null }.before.bitmap?.width)

        wanted.value = false
        val dropped = store.pictures.awaitFirst { it.before.bitmap == null }
        assertEquals(PictureStatus.Chosen, dropped.before.status)
        assertSame(after, dropped.after.bitmap)
    }

    @Test
    fun leftoversOfAnInterruptedChoose_areDeletedAtStart_andTheOldPictureShows() = runBlocking<Unit> {
        val old = PictureFixtures.photoJpeg(480, 320)
        plant(AFTER, old)
        plant("incoming.tmp", PictureFixtures.photoJpeg(64, 64))
        plant("$BEFORE.new", PictureFixtures.truncated(PictureFixtures.photoJpeg(64, 64)))
        plant("$AFTER.new", PictureFixtures.photoJpeg(64, 64))

        val pictures = started().pictures.awaitFirst { it.after.bitmap != null }

        assertEquals(listOf(AFTER), dir.list().orEmpty().toList())
        assertArrayEquals(old, File(dir, AFTER).readBytes())
        assertEquals(480, pictures.after.bitmap?.width)
        assertEquals(PictureStatus.None, pictures.before.status)
    }

    @Test
    fun aDamagedStoredFile_isUnreadable_drawsNothing_andIsKept() = runBlocking<Unit> {
        plant(AFTER, PictureFixtures.randomBytes())

        val pictures = started().pictures.awaitFirst { it.after.status != PictureStatus.Unknown }

        assertEquals(PictureStatus.Unreadable, pictures.after.status)
        assertNull(pictures.after.bitmap)
        assertTrue(File(dir, AFTER).exists())
    }

    @Test
    fun aFileWhoseHeaderDecodesButNotItsBody_turnsUnreadableAtItsDisplayDecode() = runBlocking<Unit> {
        plant(BEFORE, PictureFixtures.truncated(PictureFixtures.photoJpeg()))
        val store = started()
        val probed = store.pictures.awaitFirst { it.before.status != PictureStatus.Unknown }
        assertEquals("the header-only probe passes", PictureStatus.Chosen, probed.before.status)

        wanted.value = true

        val shown = store.pictures.awaitFirst { it.before.status != PictureStatus.Chosen }
        assertEquals(PictureStatus.Unreadable, shown.before.status)
        assertNull(shown.before.bitmap)
    }

    private fun plant(name: String, bytes: ByteArray) = File(dir, name).writeBytes(bytes)

    private fun started(): DefaultBackgroundPictures = DefaultBackgroundPictures(
        context.contentResolver, dir, { PixelSize(600, 1000) }, AppDispatchers.production(), scope.scope, wanted,
    ).apply { start() }

    private suspend fun StateFlow<Pictures>.awaitFirst(predicate: (Pictures) -> Boolean) =
        withTimeout(30.seconds) { first(predicate) }

    private companion object {
        const val BEFORE = "before-unlock.img"
        const val AFTER = "after-unlock.img"
    }
}

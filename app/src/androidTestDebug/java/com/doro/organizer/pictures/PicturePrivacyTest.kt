package com.doro.organizer.pictures

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.data.DbFiles
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.settings.DefaultSettingsStore
import com.doro.organizer.testing.ApplicationScopeRule
import com.doro.organizer.testing.DoroAppRule
import com.doro.organizer.testing.PictureFixtures
import com.doro.organizer.testing.SENTINEL
import com.doro.organizer.testing.TestDocument
import com.doro.organizer.testing.awaitStarted
import com.doro.organizer.testing.ownLogThrough
import com.doro.organizer.testing.resetRecordingProvider
import com.doro.organizer.testing.serialIo
import com.doro.organizer.testing.shellLines
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/**
 * testing.md L-58 (a) (DEC-118 (3), (4), (9), DEC-70, SPEC V1): both slots are chosen through the container's store
 * from documents whose Uri holds [SENTINEL] in a middle path segment; afterwards nothing of the Uri or the document's
 * name is left anywhere the app writes. The container's roots and its settings file are temporary files inside the
 * app's data directory, so the whole data directory is searched; a setting is written first, so the settings file
 * exists and is checked whatever the store does.
 */
@RunWith(AndroidJUnit4::class)
class PicturePrivacyTest {
    @get:Rule(order = 0)
    val folder = TemporaryFolder()

    @get:Rule(order = 1)
    val scope = ApplicationScopeRule()

    private val io = serialIo()

    @get:Rule(order = 2)
    val app = DoroAppRule(autoStart = false) {
        files = DbFiles(File(folder.root, "databases"), File(folder.root, "no_backup"), File(folder.root, "cache"))
        settingsStore = DefaultSettingsStore(settingsFile, scope.scope)
        val production = AppDispatchers.production()
        dispatchers = AppDispatchers(production.main, io, production.default)
    }

    private val settingsFile get() = File(folder.root, "settings.preferences_pb")

    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun cleanDocuments() = resetRecordingProvider(context)

    @After
    fun removeDocuments() = resetRecordingProvider(context)

    @Test
    fun choosingThroughASentinelUri_leavesNoTraceOfTheUriOrTheName() = runBlocking<Unit> {
        shellLines("logcat -c")
        app.container.settingsStore.setEncryptBackups(true)
        lateinit var store: BackgroundPictures
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            store = app.container.backgroundPictures.apply { start() }
        }
        store.awaitStarted(io)
        for (slot in PictureSlot.entries) {
            val document = TestDocument.inFolder(context, SENTINEL, "holiday-${slot.name}.jpg")
            document.file.writeBytes(PictureFixtures.photoJpeg())
            assertEquals(AppResult.Ok(Unit), store.choose(slot, document.uri))
        }
        Log.i(LOG_TAG, END_MARKER)

        val log = ownLogThrough(END_MARKER)
        assertTrue("the end marker did not reach this process's log (${log.size} lines read)", log.any { END_MARKER in it })
        assertFalse("the sentinel reached this process's log", log.any { SENTINEL in it })

        val dataDir = File(context.applicationInfo.dataDir)
        assertEquals(emptyList<File>(), dataDir.walkTopDown().filter { SENTINEL in it.name }.toList())

        assertTrue("the settings file", settingsFile.isFile)
        val settings = settingsFile.readBytes().toString(Charsets.ISO_8859_1)
        assertFalse("a Uri in the settings", "content:" in settings || SENTINEL in settings)

        val pictures = File(app.container.files.noBackupDir, "pictures")
        assertEquals(listOf("after-unlock.img", "before-unlock.img"), pictures.list().orEmpty().sorted())
        val copies = pictures.listFiles().orEmpty().map { it.readBytes() }
        val elsewhere = dataDir.walkTopDown()
            .filter { it.isFile && it.parentFile != pictures }
            .filter { file -> copies.any { it.size.toLong() == file.length() && it.contentEquals(file.readBytes()) } }
            .toList()
        assertEquals("a copy outside the pictures directory", emptyList<File>(), elsewhere)
    }

    private companion object {
        const val LOG_TAG = "PicturePrivacyTest"
        const val END_MARKER = "PicturePrivacyTest: end of the choices"
    }
}

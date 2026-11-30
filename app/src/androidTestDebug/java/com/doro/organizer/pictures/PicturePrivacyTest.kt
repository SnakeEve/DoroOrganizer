package com.doro.organizer.pictures

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.util.Log
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.data.DbFiles
import com.doro.organizer.debug.RecordingDocumentsProvider
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.settings.DefaultSettingsStore
import com.doro.organizer.testing.ApplicationScopeRule
import com.doro.organizer.testing.DoroAppRule
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.PictureFixtures
import com.doro.organizer.testing.SENTINEL
import com.doro.organizer.testing.TestDocument
import com.doro.organizer.testing.awaitStarted
import com.doro.organizer.testing.captureSavedState
import com.doro.organizer.testing.holdsText
import com.doro.organizer.testing.marshalled
import com.doro.organizer.testing.ownLogThrough
import com.doro.organizer.testing.resetRecordingProvider
import com.doro.organizer.testing.serialIo
import com.doro.organizer.testing.shellLines
import java.io.File
import java.util.concurrent.CountDownLatch
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.experimental.runners.Enclosed
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith

/**
 * testing.md L-58 (DEC-118 (3), (4), (9), DEC-70, SPEC V1): a document whose Uri holds [SENTINEL] in a middle path
 * segment is chosen, and afterwards nothing of the Uri or the document's name is left where the app writes or keeps
 * state. [ThroughTheStore] is (a), SPEC T41; [ThroughSettings] is (b), SPEC T42.
 */
@RunWith(Enclosed::class)
class PicturePrivacyTest {
    /**
     * (a): both slots are chosen through the container's store. The container's roots and its settings file are
     * temporary files inside the app's data directory, so the whole data directory is searched; a setting is written
     * first, so the settings file exists and is checked whatever the store does.
     */
    @RunWith(AndroidJUnit4::class)
    class ThroughTheStore {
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

            assertNoSentinelInTheLog()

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
                .filter { file ->
                    copies.any { it.size.toLong() == file.length() && it.contentEquals(file.readBytes()) }
                }
                .toList()
            assertEquals("a copy outside the pictures directory", emptyList<File>(), elsewhere)
        }
    }

    /**
     * (b): the after-unlock picture is chosen in Settings over the real store, the picker answered with
     * Espresso-Intents as `RestoreUiTest` does. Neither the activity's saved state, which holds the Settings entry's
     * `SavedStateHandle` and every back stack's keys, while the copy runs and after it, nor this process's log holds
     * the Uri.
     */
    @RunWith(AndroidJUnit4::class)
    class ThroughSettings : ListComposeTest() {
        private val context = InstrumentationRegistry.getInstrumentation().targetContext

        @Before
        fun recordIntents() {
            resetRecordingProvider(context)
            Intents.init()
        }

        @After
        fun releaseIntents() {
            Intents.release()
            resetRecordingProvider(context)
        }

        @Test
        fun aPictureChosenInSettings_leavesNoUriInTheSavedStateOrTheLog() = runBlocking<Unit> {
            shellLines("logcat -c")
            val document = TestDocument.inFolder(context, SENTINEL, "holiday.jpg")
            document.file.writeBytes(PictureFixtures.photoJpeg())
            intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
                .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(document.uri)))
            startWith()
            compose.onNodeWithTag(SETTINGS_ACTION).performClick()
            ui.awaitTag(PICTURE_ROW)

            // The Uri is in memory from the picker's result to the end of the copy (DEC-118 (3)): the activity stops
            // while the copy is held at its first read of the document.
            val held = CountDownLatch(1)
            RecordingDocumentsProvider.holdReads = held
            ui.click(CHOOSE_AFTER)
            compose.waitUntil("the copy reads the document", GateUi.TIMEOUT_MS) {
                synchronized(RecordingDocumentsProvider.modes) { "r" in RecordingDocumentsProvider.modes }
            }
            assertEquals(PictureSlot.AfterUnlock, app.container.backgroundPictures.pictures.value.busySlot)
            val duringCopy = captureSavedState { scene.moveActivityTo(Lifecycle.State.CREATED) }.marshalled()
            held.countDown()
            assertNoUri("while the copy runs", duringCopy, document)

            scene.moveActivityTo(Lifecycle.State.RESUMED)
            ui.awaitText(PICTURE_SET)
            assertEquals(PictureStatus.Chosen, app.container.backgroundPictures.pictures.value.after.status)
            val afterCopy = captureSavedState { scene.moveActivityTo(Lifecycle.State.CREATED) }.marshalled()
            assertNoUri("after the copy", afterCopy, document)
            Log.i(LOG_TAG, END_MARKER)
            assertNoSentinelInTheLog()
        }

        private fun assertNoUri(moment: String, saved: ByteArray, document: TestDocument) {
            assertFalse("the sentinel in the saved state $moment", saved.holdsText(SENTINEL))
            assertFalse("the document's Uri in the saved state $moment", saved.holdsText(document.uri.toString()))
        }

        private companion object {
            const val SETTINGS_ACTION = "action_settings"
            const val PICTURE_ROW = "settings_picture_after"
            const val CHOOSE_AFTER = "picture_choose_after"

            // Literals copied from ui.md § 11.
            const val PICTURE_SET = "Picture set"
        }
    }

    private companion object {
        const val LOG_TAG = "PicturePrivacyTest"
        const val END_MARKER = "PicturePrivacyTest: end of the choices"

        /** This process's log up to [END_MARKER], which the test has just written, holds no [SENTINEL]. */
        suspend fun assertNoSentinelInTheLog() {
            val log = ownLogThrough(END_MARKER)
            assertTrue(
                "the end marker did not reach this process's log (${log.size} lines read)",
                log.any { END_MARKER in it },
            )
            assertFalse("the sentinel reached this process's log", log.any { SENTINEL in it })
        }
    }
}

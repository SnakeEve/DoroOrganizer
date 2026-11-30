package com.doro.organizer.pictures

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.data.maintenance.MaintenanceOp
import com.doro.organizer.data.maintenance.MaintenanceOrigin
import com.doro.organizer.data.maintenance.MaintenanceResult
import com.doro.organizer.data.maintenance.PipelineStep
import com.doro.organizer.model.KeyMode
import com.doro.organizer.session.GateState
import com.doro.organizer.testing.CorruptRestoreScene
import com.doro.organizer.testing.GateTest
import com.doro.organizer.testing.MaintenanceSetup
import com.doro.organizer.testing.PictureFixtures
import com.doro.organizer.testing.RestoreAnswer.Companion.confirm
import com.doro.organizer.testing.enterCorrupt
import com.doro.organizer.testing.maintenanceFiles
import com.doro.organizer.testing.resetRecordingProvider
import com.doro.organizer.testing.restoreAnswering
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md L-59 (DEC-118 (8), the owner's answer (d)): Erase from every password screen, the first-run reset that
 * completes an interrupted Erase, a Restore and a Start fresh keep both background pictures. The slot files are planted
 * before the app starts; afterwards they are byte-identical, and after a process restart the new container's store
 * probes both as `Chosen` (the running store probed them once, before the operation).
 */
@RunWith(AndroidJUnit4::class)
class PictureDataResetTest : GateTest() {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun cleanDocuments() = resetRecordingProvider(context)

    @After
    fun removeDocuments() = resetRecordingProvider(context)

    @Test
    fun erase_fromNeedsPassword_keepsBothPictures() = runBlocking<Unit> {
        plantPictures()
        scene.plant(KeyMode.PASSWORD, PASSWORD)
        scene.coldStart()
        scene.awaitGate { it is GateState.NeedsPassword }

        assertEquals(AppResult.Ok(MaintenanceResult.Erased), maintenance.erase(MaintenanceOrigin.NeedsPassword))

        scene.awaitGate(GateState.Ready)
        assertPicturesKept()
    }

    @Test
    fun erase_fromTheLockedReadyPasswordScreen_keepsBothPictures() = runBlocking<Unit> {
        plantPictures()
        scene.plant(KeyMode.PASSWORD, PASSWORD, lock = true) // no slot: every unlock asks the password
        scene.coldStart()
        scene.awaitGate { it is GateState.NeedsPassword }
        scene.submit(PASSWORD)
        scene.awaitGate(GateState.Ready)
        scene.backgroundTrip()
        scene.awaitGate { it is GateState.Locked && it.password != null }
        scene.gateway.succeed() // the prompt without a key of the fresh Locked(Maintenance(Erase, Ready)) (T12)

        assertEquals(AppResult.Ok(MaintenanceResult.Erased), maintenance.erase(MaintenanceOrigin.Ready))

        scene.awaitGate(GateState.Ready)
        assertPicturesKept()
    }

    /**
     * The Erase's best-effort settings reset (step 6) fails: the Erase still ends `Ok(Erased)` with the security
     * settings untouched, and the first-run reset of the restart's reconciliation completes it (DEC-95).
     */
    @Test
    fun theFirstRunReset_afterAnEraseWhoseSettingsResetFailed_keepsBothPictures() = runBlocking<Unit> {
        plantPictures()
        scene.plant(KeyMode.PASSWORD, PASSWORD)
        scene.settings.setScreenshotProtection(true)
        scene.coldStart()
        scene.awaitGate { it is GateState.NeedsPassword }
        scene.faultHook.throwAt(MaintenanceOp.Erase, PipelineStep.RESET_SETTINGS, IOException("injected"))

        assertEquals(AppResult.Ok(MaintenanceResult.Erased), maintenance.erase(MaintenanceOrigin.NeedsPassword))

        scene.awaitGate(GateState.Ready)
        assertFalse("reset by the first run", scene.settings.snapshot().screenshotProtection)
        assertEquals(KeyMode.PLAIN, maintenance.keyMode.value)
        assertPicturesKept()
    }

    @Test
    fun aRestore_keepsBothPictures() = runBlocking<Unit> {
        val restore = plantedInCorrupt()

        val result = maintenance.restoreAnswering(restore.backup.uri, MaintenanceOrigin.Corrupt, confirm())

        assertTrue("$result", (result as AppResult.Ok).value is MaintenanceResult.Restored)
        scene.awaitGate(GateState.Ready)
        assertPicturesKept()
    }

    @Test
    fun aStartFresh_keepsBothPictures() = runBlocking<Unit> {
        plantedInCorrupt()

        assertTrue(maintenance.startFresh(MaintenanceOrigin.Corrupt) is AppResult.Ok)

        scene.awaitGate(GateState.Ready)
        assertPicturesKept()
    }

    @Test
    fun deleteEverything_leavesThePicturesDirectory() {
        val files = maintenanceFiles(databases, vaults)
        val dir = File(files.noBackupDir, PICTURES).apply { check(isDirectory || mkdirs()) }
        SLOTS.forEach { (name, bytes) -> File(dir, name).writeBytes(bytes) }

        files.deleteEverything(committed = null)

        assertSlotFiles(dir)
    }

    private val maintenance get() = app.container.dbMaintenance

    /** Both slot files, in the directory the container derives from its `noBackupDir`, before anything starts. */
    private fun plantPictures() {
        val dir = File(app.container.files.noBackupDir, PICTURES).apply { check(isDirectory || mkdirs()) }
        SLOTS.forEach { (name, bytes) -> File(dir, name).writeBytes(bytes) }
    }

    /** PLAIN data, a plain backup of it, other data, then `Corrupt` at the cold start; this test is the status host. */
    private suspend fun plantedInCorrupt(): CorruptRestoreScene {
        plantPictures()
        val setup = MaintenanceSetup(databases, vaults, scope.scope, scene.settings, scene.time, scene.kek, scene.bio)
        val restore = CorruptRestoreScene(setup, vaults, context)
        setup.start()
        restore.backupAndChangeData()
        setup.enterCorrupt()
        scene.coldStart()
        scene.awaitGate(GateState.Corrupt)
        scene.closeActivity() // exactly one status host: this test
        return restore
    }

    /**
     * Both files byte-identical, and a new process reads both as `Chosen`: after a process restart, the new
     * container's store is started alone (its gate stays unstarted) and its own probe is awaited.
     */
    private suspend fun assertPicturesKept() {
        assertSlotFiles(File(app.container.files.noBackupDir, PICTURES))
        scene.restart()
        lateinit var store: BackgroundPictures
        InstrumentationRegistry.getInstrumentation().runOnMainSync { // built with the gate, on the main thread
            store = app.container.backgroundPictures.apply { start() }
        }
        val pictures = withTimeout(TIMEOUT_MS) {
            store.pictures.first { it.before.status != PictureStatus.Unknown && it.after.status != PictureStatus.Unknown }
        }
        assertEquals(PictureStatus.Chosen, pictures.before.status)
        assertEquals(PictureStatus.Chosen, pictures.after.status)
    }

    /** Both slot files still in [dir], byte-identical; a missing one fails by name. */
    private fun assertSlotFiles(dir: File) {
        SLOTS.forEach { (name, bytes) ->
            val file = File(dir, name)
            assertTrue("$name kept", file.isFile)
            assertArrayEquals(name, bytes, file.readBytes())
        }
    }

    private companion object {
        const val PASSWORD = "correct horse"
        const val PICTURES = "pictures"
        const val TIMEOUT_MS = 20_000L
        val SLOTS = mapOf(
            "before-unlock.img" to PictureFixtures.photoJpeg(320, 480),
            "after-unlock.img" to PictureFixtures.photoJpeg(480, 320),
        )
    }
}

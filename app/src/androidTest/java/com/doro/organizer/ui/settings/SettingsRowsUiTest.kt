package com.doro.organizer.ui.settings

import android.os.Build
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.FontScale
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.model.KeyMode
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.pictures.PictureSlotState
import com.doro.organizer.pictures.PictureStatus
import com.doro.organizer.pictures.Pictures
import com.doro.organizer.security.BiometricAvailability
import com.doro.organizer.security.LockAvailability
import com.doro.organizer.security.SlotState
import com.doro.organizer.session.GateState
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.assertNotCutOff
import com.doro.organizer.testing.assertTouchTarget
import com.doro.organizer.testing.hasHeadingText
import com.doro.organizer.testing.textLayout
import com.doro.organizer.testing.unclippedTop
import com.doro.organizer.ui.DoroRoot
import com.doro.organizer.ui.LocalUiGraph
import com.doro.organizer.ui.theme.DoroTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The order of the Settings sections (ui.md § 9.1) and the rows of § 9.3–§ 9.5 (DEC-72) from the committed key mode,
 * the settings and the biometric availability, all scripted: the encryption switch and the startup-password rows per
 * mode, the biometric row per availability with its enrollment and slot "Set up" buttons, the Recents hints of
 * API 28–32, Encrypt backups forced on while the database is encrypted, and the no-screen-lock card; the "Picture
 * before unlock" and "Picture after unlock" rows of § 9.9 from the scripted pictures' state (testing.md I-78 (b),
 * DEC-118) and the place of the Appearance rows (I-73). The flows behind the rows are `SettingsViewModelTest`, `BackupUiTest`, `RestoreUiTest`,
 * `SettingsLockUiTest`, `ThemeSettingsUiTest` and `PictureSettingsUiTest`.
 */
@RunWith(AndroidJUnit4::class)
class SettingsRowsUiTest : ScriptedGateComposeTest() {
    private val oldRecents = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU

    @Test
    fun plainMode_encryptionOff_aStartupPasswordToSet_andEncryptBackupsFollowsItsSetting() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.PLAIN
        openSettings()

        row(ENCRYPTION).assertIsOff().assertIsEnabled()
        compose.onNodeWithText(ENCRYPTION_OFF).assertExists()
        compose.onNodeWithText(ENCRYPTION_RECENTS, substring = true).assertDoesNotExist()
        row(PASSWORD_SET).assert(hasText(STARTUP_PASSWORD)).assert(hasText(OFF))
        compose.onNodeWithTag(PASSWORD_CHANGE).assertDoesNotExist()
        compose.onNodeWithTag(PASSWORD_REMOVE).assertDoesNotExist()

        row(ENCRYPT_BACKUPS).assertIsOff().assertIsEnabled().assert(hasText(ENCRYPT_BACKUPS_SUMMARY))
        row(ENCRYPT_BACKUPS).performClick()
        compose.waitUntil(GateUi.TIMEOUT_MS) { scene.settings.settings.value?.encryptBackups == true }
        row(ENCRYPT_BACKUPS).assertIsOn()
        row(SCREENSHOT).assertIsOff().performClick()
        compose.waitUntil(GateUi.TIMEOUT_MS) { scene.settings.settings.value?.screenshotProtection == true }
    }

    @Test
    fun deviceMode_encryptionOn_andEncryptBackupsForcedOn() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.DEVICE
        openSettings()

        row(ENCRYPTION).assertIsOn().assertIsEnabled()
        compose.onNodeWithText(ENCRYPTION_ON).assertExists()
        // Below API 33 only screenshot protection hides the Recents thumbnail (security.md § 12).
        assertEquals(oldRecents, ui.countText(ENCRYPTION_RECENTS, substring = true) > 0)
        row(PASSWORD_SET).assert(hasText(OFF))
        row(ENCRYPT_BACKUPS).assertIsOn().assertIsNotEnabled().assert(hasText(ENCRYPT_BACKUPS_FORCED))
        assertEquals("the stored value is kept for a later PLAIN", false, scene.settings.settings.value?.encryptBackups)
    }

    @Test
    fun passwordMode_changeAndRemove_withTheLockOn_thePasswordIsAskedWhenTheFingerprintCannotBeUsed() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.PASSWORD
        scene.settings.setBiometricLock(true)
        openSettings()

        row(PASSWORD_CHANGE).assert(hasText(CHANGE_PASSWORD)).assert(hasText(ASKED_WITH_FINGERPRINT))
        row(PASSWORD_REMOVE).assert(hasText(REMOVE_PASSWORD))
        compose.onNodeWithTag(PASSWORD_SET).assertDoesNotExist()
        compose.onNodeWithText(ENCRYPTION_RECENTS, substring = true).assertDoesNotExist()

        scene.settings.setBiometricLock(false)
        compose.waitUntil(GateUi.TIMEOUT_MS) { ui.countText(ASKED_EVERY_START) > 0 }
        assertEquals(oldRecents, ui.countText(ENCRYPTION_RECENTS, substring = true) > 0)
    }

    @Test
    fun theBiometricRow_isHidden_whileUnusable_andTheLockIsOff() = runBlocking<Unit> {
        scene.lock.lockAvailability = available(BiometricAvailability.Unavailable)
        openSettings()
        row(SCREENSHOT)
        compose.onNodeWithTag(BIOMETRIC).assertDoesNotExist()
    }

    @Test
    fun theBiometricRow_staysShown_whileTheLockIsOn_evenWhenUnusable() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.DEVICE
        scene.settings.setBiometricLock(true)
        scene.lock.lockAvailability = available(BiometricAvailability.Unavailable)
        openSettings()
        row(BIOMETRIC).assertIsOn().assertIsEnabled().assert(hasText(BIOMETRIC_SUMMARY))
        compose.onNodeWithTag(SLOT_SET_UP).assertDoesNotExist()
        assertEquals(oldRecents, ui.countText(BIOMETRIC_RECENTS) > 0)
    }

    @Test
    fun noBiometricEnrolled_theSwitchIsDisabled_andSetUpOpensTheEnrollment() = runBlocking<Unit> {
        scene.lock.lockAvailability = available(BiometricAvailability.NoneEnrolled)
        openSettings()
        row(BIOMETRIC).assertIsOff().assertIsNotEnabled().assert(hasText(NONE_ENROLLED))
        compose.onNodeWithTag(ENROLL).performScrollTo().assertTouchTarget().assertIsEnabled().performClick()
        compose.waitUntil(GateUi.TIMEOUT_MS) { "enroll" in scene.lock.calls }
        assertEquals(listOf("enroll"), scene.lock.calls)
    }

    @Test
    fun passwordMode_withTheLockOn_aMissingSlot_isNamed_withItsOwnSetUp() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.PASSWORD
        scene.settings.setBiometricLock(true)
        scene.lock.lockAvailability = available(BiometricAvailability.Success, SlotState.Missing)
        openSettings()
        row(BIOMETRIC).assertIsOn().assert(hasText(BIOMETRIC_SUMMARY_PASSWORD)).assert(hasText(SLOT_MISSING))
        compose.onNodeWithTag(SLOT_SET_UP).performScrollTo().assertTouchTarget().performClick()
        ui.awaitText(SLOT_SETUP_TITLE)
    }

    /** DEC-77 as the owner signed it off: a slot that could not be looked up is not called missing. */
    @Test
    fun aSlotThatCannotBeLookedUp_showsNoSlotLine_andOffersNoSetUp() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.PASSWORD
        scene.settings.setBiometricLock(true)
        scene.lock.lockAvailability = available(BiometricAvailability.Success, SlotState.Unknown)
        openSettings()
        row(BIOMETRIC).assertIsOn().assert(hasText(BIOMETRIC_SUMMARY_PASSWORD))
        compose.onNodeWithText(SLOT_MISSING).assertDoesNotExist()
        compose.onNodeWithTag(SLOT_SET_UP).assertDoesNotExist()
    }

    @Test
    fun aLiveSlot_orTheLockOff_showsNoSlotLine() = runBlocking<Unit> {
        scene.maintenance.keyMode.value = KeyMode.PASSWORD
        scene.lock.lockAvailability = available(BiometricAvailability.Success, SlotState.Missing)
        openSettings()
        row(BIOMETRIC).assertIsOff().assertIsEnabled()
        compose.onNodeWithText(SLOT_MISSING).assertDoesNotExist()

        scene.settings.setBiometricLock(true)
        scene.lock.lockAvailability = available(BiometricAvailability.Success, SlotState.Ready)
        ui.pressBack()
        openSettingsFromTheShell()
        row(BIOMETRIC).assertIsOn()
        compose.onNodeWithText(SLOT_MISSING).assertDoesNotExist()
    }

    @Test
    fun withoutAScreenLock_theCardSaysSo_andNothingIsBlocked() = runBlocking<Unit> {
        scene.lock.lockAvailability = available(BiometricAvailability.Success).copy(deviceSecure = false)
        openSettings()
        // A non-clickable M3 card does not merge its children (Surface: mergeDescendants = false): its text is a child.
        compose.onNodeWithTag(NO_SCREEN_LOCK).assert(hasAnyDescendant(hasText(NO_SCREEN_LOCK_TEXT)))
        compose.onNodeWithTag(NO_SCREEN_LOCK).assertHasNoClickAction()
        row(BIOMETRIC).assertIsEnabled()
        row(ENCRYPTION).assertIsEnabled()
    }

    @Test
    fun withAScreenLock_thereIsNoCard() = runBlocking<Unit> {
        openSettings()
        row(BIOMETRIC)
        compose.onNodeWithTag(NO_SCREEN_LOCK).assertDoesNotExist()
    }

    @Test
    fun theEnrollmentButton_wrapsWithoutTruncation_at200PercentFont() = runBlocking<Unit> {
        scene.lock.lockAvailability = available(BiometricAvailability.NoneEnrolled)
        openSettings()
        // The same root and graph as MainActivity's, at twice the font scale (testing.md I-35).
        scene.onActivity { activity ->
            activity.setContent {
                CompositionLocalProvider(LocalUiGraph provides app.container) {
                    DoroTheme {
                        DeviceConfigurationOverride(DeviceConfigurationOverride.FontScale(2f)) { DoroRoot() }
                    }
                }
            }
        }
        ui.awaitShell()
        openSettingsFromTheShell()
        val label = compose.onNode(hasText(NONE_ENROLLED), useUnmergedTree = true).performScrollTo().textLayout()
        assertEquals(2f, label.layoutInput.density.fontScale)
        label.assertNotCutOff()
        compose.onNodeWithTag(ENROLL).performScrollTo().assertTouchTarget()
    }

    /** ui.md § 9.1: the four section headers, top to bottom (DEC-117 (7) put Appearance between Security and About). */
    @Test
    fun theSectionHeaders_followTheOrderOfTheLayout() {
        openSettings()
        val headers = listOf(SECTION_BACKUP, SECTION_SECURITY, SECTION_APPEARANCE, SECTION_ABOUT)
        val tops = headers.map { compose.onNode(hasHeadingText(it)).unclippedTop() }
        assertEquals("tops of $headers", tops.sorted(), tops)
        assertEquals("distinct tops of $headers", headers.size, tops.toSet().size)
    }

    /**
     * ui.md § 9.1: last Security row < Appearance < Theme < Picture before unlock < Picture after unlock < App icon <
     * About (I-73, SPEC T42, T43, T46).
     */
    @Test
    fun theAppearanceRows_followTheOrderOfTheLayout() {
        openSettings()
        ui.awaitTag(BEFORE.row)
        ui.awaitTag(AFTER.row)
        ui.awaitTag(APP_ICON)
        val tops = listOf(
            "Encrypt backups" to compose.onNodeWithTag(ENCRYPT_BACKUPS).unclippedTop(),
            SECTION_APPEARANCE to compose.onNode(hasHeadingText(SECTION_APPEARANCE)).unclippedTop(),
            "Theme" to compose.onNodeWithTag(THEME).unclippedTop(),
            BEFORE.title to compose.onNodeWithTag(BEFORE.row).unclippedTop(),
            AFTER.title to compose.onNodeWithTag(AFTER.row).unclippedTop(),
            "App icon" to compose.onNodeWithTag(APP_ICON).unclippedTop(),
            SECTION_ABOUT to compose.onNode(hasHeadingText(SECTION_ABOUT)).unclippedTop(),
        )
        val inLayoutOrder = tops.sortedBy { it.second }.map { it.first }
        assertEquals("rows in the order of the layout", inLayoutOrder, tops.map { it.first })
        assertEquals("distinct tops", tops.size, tops.map { it.second }.toSet().size)
    }

    /**
     * I-78 (b), each picture row in turn: no picture, a picture, an unreadable copy; "Remove" only while a copy of its
     * own slot exists, never because of the other slot's.
     */
    @Test
    fun eachPictureRow_showsItsSlotsState_andRemoveOnlyWhileACopyExists() {
        openSettings()
        for (spec in ROWS) {
            val other = ROWS.single { it != spec }
            scene.pictures.state.value = picturesWith(PictureStatus.None, PictureStatus.None)
            compose.waitUntil(GateUi.TIMEOUT_MS) { removeButtons().isEmpty() }
            row(spec.row).assert(hasText(spec.title)).assert(hasText(NO_PICTURE)).assert(hasText(spec.summary))
                .assert(hasText(STORAGE_NOTE))
            compose.onNodeWithTag(spec.choose).assertIsEnabled()
            compose.onNodeWithTag(spec.remove).assertDoesNotExist()

            scene.pictures.state.value = picturesWith(spec.slot, PictureStatus.Chosen)
            ui.awaitTag(spec.remove)
            row(spec.row).assert(hasText(YOUR_PICTURE))
            row(other.row).assert(hasText(NO_PICTURE))
            compose.onNodeWithTag(spec.remove).assertIsEnabled()
            compose.onNodeWithTag(other.remove).assertDoesNotExist()

            scene.pictures.state.value = picturesWith(spec.slot, PictureStatus.Unreadable)
            compose.waitUntil(GateUi.TIMEOUT_MS) { ui.countText(UNREADABLE) > 0 }
            row(spec.row).assert(hasText(UNREADABLE))
            compose.onNodeWithTag(spec.remove).assertIsEnabled()

            scene.pictures.state.value = picturesWith(spec.slot, PictureStatus.None)
            compose.waitUntil(GateUi.TIMEOUT_MS) { removeButtons().isEmpty() }
            row(spec.row).assert(hasText(NO_PICTURE))
        }
    }

    /** ui.md § 9.1: each row appears once its own slot has been read, independently of the other rows. */
    @Test
    fun eachPictureRow_waitsUntilItsSlotIsRead() {
        scene.pictures.state.value = Pictures.UNKNOWN
        openSettings()
        ui.awaitTag(THEME)
        compose.onNodeWithTag(BEFORE.row).assertDoesNotExist()
        compose.onNodeWithTag(AFTER.row).assertDoesNotExist()

        scene.pictures.state.value = Pictures.UNKNOWN.copy(before = PictureSlotState(PictureStatus.None, bitmap = null))
        ui.awaitTag(BEFORE.row)
        compose.onNodeWithTag(AFTER.row).assertDoesNotExist()

        scene.pictures.state.value = picturesWith(PictureStatus.None, PictureStatus.None)
        ui.awaitTag(AFTER.row)
    }

    /** I-78 (b): "Copying the picture…" only on the row of the slot in work; every picture button disabled then. */
    @Test
    fun whileAPictureOperationRuns_onlyItsRowSaysCopying_andEveryPictureButtonIsDisabled() {
        scene.pictures.state.value = picturesWith(PictureStatus.Chosen, PictureStatus.Chosen)
        openSettings()
        for (spec in ROWS) {
            val other = ROWS.single { it != spec }
            scene.pictures.state.value = picturesWith(PictureStatus.Chosen, PictureStatus.Chosen, busySlot = spec.slot)
            compose.waitUntil(GateUi.TIMEOUT_MS) { ui.countText(COPYING) > 0 }
            row(spec.row).assert(hasText(COPYING))
            // The other row keeps its own state line.
            row(other.row).assert(hasText(YOUR_PICTURE))
            assertEquals("rows saying copying", 1, ui.countText(COPYING))
            for (button in ROWS.flatMap { listOf(it.choose, it.remove) }) {
                compose.onNodeWithTag(button).performScrollTo().assertIsNotEnabled()
            }
        }

        scene.pictures.state.value = picturesWith(PictureStatus.Chosen, PictureStatus.Chosen)
        compose.waitUntil(GateUi.TIMEOUT_MS) {
            compose.onAllNodes(hasTestTag(AFTER.choose) and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText(COPYING).assertDoesNotExist()
        for (button in ROWS.flatMap { listOf(it.choose, it.remove) }) {
            compose.onNodeWithTag(button).performScrollTo().assertIsEnabled()
        }
    }

    /** I-78 (b), ui.md § 12.2: each row's texts are one node; each button is its own, named, with a 48 dp target. */
    @Test
    fun thePictureButtons_areTheirOwnNamedStops_withTouchTargets() {
        scene.pictures.state.value = picturesWith(PictureStatus.Chosen, PictureStatus.Chosen)
        openSettings()
        for (spec in ROWS) {
            val row = row(spec.row).assertHasNoClickAction().fetchSemanticsNode()
            val choose = compose.onNodeWithContentDescription(spec.a11yChoose).performScrollTo().assertTouchTarget()
            val remove = compose.onNodeWithContentDescription(spec.a11yRemove).performScrollTo().assertTouchTarget()
            choose.assert(hasTestTag(spec.choose)).assert(hasText(CHOOSE))
            remove.assert(hasTestTag(spec.remove)).assert(hasText(REMOVE))
            assertNotEquals("${spec.title}: Choose is not merged into the row", row.id, choose.fetchSemanticsNode().id)
            assertNotEquals("${spec.title}: Remove is not merged into the row", row.id, remove.fetchSemanticsNode().id)
        }
    }

    private fun picturesWith(before: PictureStatus, after: PictureStatus, busySlot: PictureSlot? = null) = Pictures(
        PictureSlotState(before, bitmap = null),
        PictureSlotState(after, bitmap = null),
        busySlot,
    )

    /** [slot] in [status], the other slot without a picture. */
    private fun picturesWith(slot: PictureSlot, status: PictureStatus) = when (slot) {
        PictureSlot.BeforeUnlock -> picturesWith(status, PictureStatus.None)
        PictureSlot.AfterUnlock -> picturesWith(PictureStatus.None, status)
    }

    private fun removeButtons() =
        compose.onAllNodes(hasTestTag(BEFORE.remove) or hasTestTag(AFTER.remove)).fetchSemanticsNodes()

    private fun available(biometric: BiometricAvailability, slot: SlotState = SlotState.NotUsed) =
        LockAvailability(biometric, deviceSecure = true, slot)

    private fun openSettings() {
        scene.launch(GateState.Ready)
        ui.awaitShell()
        openSettingsFromTheShell()
    }

    private fun openSettingsFromTheShell() {
        compose.onNodeWithTag(SETTINGS_ACTION).performClick()
        ui.awaitTag(SETTINGS_LIST)
        ui.awaitTag(SCREENSHOT) // the security rows wait for the settings and the key mode
    }

    /** The row with [tag], scrolled into view. */
    private fun row(tag: String): SemanticsNodeInteraction = compose.onNodeWithTag(tag).performScrollTo()

    private companion object {
        const val SETTINGS_ACTION = "action_settings"
        const val SETTINGS_LIST = "settings_list"
        const val ENCRYPTION = "settings_encryption"
        const val PASSWORD_SET = "settings_password_set"
        const val PASSWORD_CHANGE = "settings_password_change"
        const val PASSWORD_REMOVE = "settings_password_remove"
        const val BIOMETRIC = "settings_biometric"
        const val ENROLL = "settings_enroll"
        const val SLOT_SET_UP = "settings_slot_setup"
        const val SCREENSHOT = "settings_screenshot"
        const val ENCRYPT_BACKUPS = "settings_encrypt_backups"
        const val NO_SCREEN_LOCK = "settings_no_screen_lock"
        const val THEME = "settings_theme"
        const val APP_ICON = "settings_app_icon"

        // Literals copied from ui.md § 11.
        const val SECTION_BACKUP = "Backup and restore"
        const val SECTION_SECURITY = "Security"
        const val SECTION_APPEARANCE = "Appearance"
        const val SECTION_ABOUT = "About"
        const val ENCRYPTION_OFF = "Off. Notes are stored unencrypted on this device."
        const val ENCRYPTION_ON = "On. Notes are encrypted with a key kept on this device."
        const val ENCRYPTION_RECENTS = "On this Android version the recent apps screen can still show the app's last " +
            "screen, even though the database is encrypted."
        const val STARTUP_PASSWORD = "Startup password"
        const val OFF = "Off"
        const val CHANGE_PASSWORD = "Change startup password"
        const val REMOVE_PASSWORD = "Remove startup password"
        const val ASKED_EVERY_START = "Asked every time the app starts"
        const val ASKED_WITH_FINGERPRINT = "Asked when your fingerprint cannot be used, and every 14 days"
        const val BIOMETRIC_SUMMARY =
            "Ask for your fingerprint or face when the app opens or comes back from the background"
        const val BIOMETRIC_SUMMARY_PASSWORD = "Open the app with your fingerprint instead of the startup password. " +
            "The password is still asked every 14 days and whenever the fingerprint cannot be used."
        const val BIOMETRIC_RECENTS = "On this Android version the recent apps screen can still show the app's last " +
            "screen. Turn on screenshot protection to hide it."
        const val NONE_ENROLLED = "No fingerprint or face is set up for unlocking."
        const val SLOT_MISSING = "Fingerprint unlock is not set up, so the app asks for your password."
        const val SLOT_SETUP_TITLE = "Set up fingerprint unlock?"
        const val ENCRYPT_BACKUPS_SUMMARY = "Protect backup files with a separate password"
        const val ENCRYPT_BACKUPS_FORCED = "Always on while the database is encrypted"
        const val NO_PICTURE = "No picture"
        const val YOUR_PICTURE = "Your picture"
        const val COPYING = "Copying the picture…"
        const val UNREADABLE = "The picture could not be shown. Choose it again or remove it."
        const val STORAGE_NOTE = "Kept on this phone without the app's encryption, and not in backups."
        const val CHOOSE = "Choose"
        const val REMOVE = "Remove"

        /** The "Picture before unlock" row, with its tags and the literals of ui.md § 11.9. */
        val BEFORE = PictureRowUnderTest(
            PictureSlot.BeforeUnlock,
            row = "settings_picture_before",
            choose = "picture_choose_before",
            remove = "picture_remove_before",
            title = "Picture before unlock",
            summary = "Shows on the lock and password screens, which appear only with the biometric lock or a " +
                "startup password. Anyone holding the phone sees it there.",
            a11yChoose = "Choose the picture before unlock",
            a11yRemove = "Remove the picture before unlock",
        )

        /** The "Picture after unlock" row. */
        val AFTER = PictureRowUnderTest(
            PictureSlot.AfterUnlock,
            row = "settings_picture_after",
            choose = "picture_choose_after",
            remove = "picture_remove_after",
            title = "Picture after unlock",
            summary = "Shows faintly behind the lists of the five tabs.",
            a11yChoose = "Choose the picture after unlock",
            a11yRemove = "Remove the picture after unlock",
        )

        val ROWS = listOf(BEFORE, AFTER)
        const val NO_SCREEN_LOCK_TEXT = "This device has no screen lock, so anyone holding it can open its apps. Set " +
            "a screen lock in system settings, or use a startup password."
    }
}

/** A Settings picture row as the tests see it: its slot, its tags and its texts. */
private data class PictureRowUnderTest(
    val slot: PictureSlot,
    val row: String,
    val choose: String,
    val remove: String,
    val title: String,
    val summary: String,
    val a11yChoose: String,
    val a11yRemove: String,
)

package com.doro.organizer.ui.settings

import android.app.Activity
import android.app.Instrumentation
import android.content.Intent
import android.net.Uri
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.espresso.intent.Intents
import androidx.test.espresso.intent.Intents.intending
import androidx.test.espresso.intent.matcher.IntentMatchers.hasAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.core.external.ExternalKind
import com.doro.organizer.core.result.AppError
import com.doro.organizer.core.result.AppResult
import com.doro.organizer.core.result.PictureRejection
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.pictures.PictureSlotState
import com.doro.organizer.pictures.PictureStatus
import com.doro.organizer.pictures.Pictures
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Resume
import com.doro.organizer.testing.FakeBackgroundPictures
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.PlantedInbox
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.appIntents
import kotlinx.coroutines.CompletableDeferred
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.experimental.runners.Enclosed
import org.junit.runner.RunWith

/**
 * testing.md I-78 (b), the Settings flow of the "Picture after unlock" row (DEC-118 (3), (11), (12); ui.md § 9.9) over
 * a scripted gate and `FakeBackgroundPictures`: [Picker] answers the system picker with Espresso-Intents; [Inbox]
 * plants a picked result that arrives while the app is locked.
 */
@RunWith(Enclosed::class)
class PictureSettingsUiTest {
    /** The picker's intent, every outcome's text, an outcome after Settings was left, and a picker that cannot open. */
    @RunWith(AndroidJUnit4::class)
    class Picker : ScriptedGateComposeTest() {
        @Before
        fun recordIntents() = Intents.init()

        @After
        fun releaseIntents() = Intents.release()

        @Test
        fun choose_opensTheDocumentPicker_forJpegAndPngOnly_andAPickSaysPictureSet() {
            answerWithAPicture()
            openSettings()
            ui.click(CHOOSE_AFTER)

            ui.awaitText(PICTURE_SET)
            val picker = appIntents().single { it.action == Intent.ACTION_OPEN_DOCUMENT }
            assertEquals(listOf("image/jpeg", "image/png"), picker.getStringArrayExtra(Intent.EXTRA_MIME_TYPES)?.toList())
            assertEquals(listOf(FakeBackgroundPictures.Call.Choose(PictureSlot.AfterUnlock)), chooseCalls())
        }

        @Test
        fun everyFailedChoice_showsItsText_asALongSnackbar() {
            answerWithAPicture()
            openSettings()
            for ((error, text) in FAILURES) {
                scene.pictures.onChoose = { AppResult.Err(error) }
                ui.click(CHOOSE_AFTER)
                ui.awaitText(text)
                // One-sided, as in ThemeSettingsUiTest: still shown after a Short snackbar's time.
                compose.mainClock.advanceTimeBy(BEYOND_SHORT_MS)
                assertEquals("$error: the text after $BEYOND_SHORT_MS ms", 1, ui.countText(text))
                compose.mainClock.advanceTimeBy(BEYOND_LONG_MS)
                compose.waitUntil("$error: the snackbar is gone", GateUi.TIMEOUT_MS) { ui.countText(text) == 0 }
            }
            assertEquals(FAILURES.size, chooseCalls().size)
        }

        @Test
        fun removePicture_saysPictureRemoved() {
            scene.pictures.state.value = withAfter(PictureStatus.Chosen)
            openSettings()
            ui.click(REMOVE_AFTER)

            ui.awaitText(PICTURE_REMOVED)
            assertEquals(
                listOf(FakeBackgroundPictures.Call.Remove(PictureSlot.AfterUnlock)),
                scene.pictures.calls.filterIsInstance<FakeBackgroundPictures.Call.Remove>(),
            )
        }

        @Test
        fun aChoiceThatEndsAfterSettingsWasLeft_showsItsOutcomeOnAll() {
            val finish = CompletableDeferred<AppResult<Unit>>()
            scene.pictures.onChoose = { finish.await() }
            answerWithAPicture()
            openSettings()
            ui.click(CHOOSE_AFTER)
            compose.waitUntil(GateUi.TIMEOUT_MS) { chooseCalls().isNotEmpty() }

            ui.pressBack()
            ui.awaitTag(TAB_ALL)
            compose.onNodeWithTag(SETTINGS_LIST).assertDoesNotExist()
            finish.complete(AppResult.Ok(Unit))

            ui.awaitText(PICTURE_SET)
            compose.onNodeWithTag(SETTINGS_LIST).assertDoesNotExist()
        }

        @Test
        fun aPickerThatCannotOpen_showsTheFileAccessText() {
            openSettings()
            compose.waitUntil(GateUi.TIMEOUT_MS) { scene.launchFailures.subscriptionCount.value > 0 }
            scene.launchFailures.tryEmit(ExternalKind.PictureAfterUnlock)

            ui.awaitText(FILE_ACCESS)
            assertEquals(emptyList<FakeBackgroundPictures.Call>(), chooseCalls())
        }

        private fun answerWithAPicture() {
            intending(hasAction(Intent.ACTION_OPEN_DOCUMENT))
                .respondWith(Instrumentation.ActivityResult(Activity.RESULT_OK, Intent().setData(PICTURE)))
        }

        private fun chooseCalls() = scene.pictures.calls.filterIsInstance<FakeBackgroundPictures.Call.Choose>()

        private fun openSettings() = openSettingsOf(this)
    }

    /**
     * A picked picture that reaches the inbox while the gate is `Locked` waits there and is copied exactly once, after
     * the unlock, when Settings is the top entry again (architecture.md § Result launchers and process death).
     */
    @RunWith(AndroidJUnit4::class)
    class Inbox : ScriptedGateComposeTest() {
        private lateinit var inbox: PlantedInbox

        init {
            scene.wrapExternalActivities = { real -> PlantedInbox(real).also { inbox = it } }
        }

        @Test
        fun aPictureResultThatArrivesWhileLocked_isCopiedOnce_afterTheUnlock() {
            openSettingsOf(this)
            scene.gate.moveTo(GateState.Locked(Resume.Ready))
            ui.awaitLockScreen()

            inbox.plant(ExternalKind.PictureAfterUnlock)
            compose.waitForIdle()
            assertEquals("copied while locked", emptyList<FakeBackgroundPictures.Call>(), chooseCalls())

            scene.gate.moveTo(GateState.Ready)
            ui.awaitTag(SETTINGS_LIST)
            ui.awaitText(PICTURE_SET)
            compose.waitForIdle()
            assertEquals(listOf(FakeBackgroundPictures.Call.Choose(PictureSlot.AfterUnlock)), chooseCalls())
        }

        private fun chooseCalls() = scene.pictures.calls.filterIsInstance<FakeBackgroundPictures.Call.Choose>()
    }

    private companion object {
        val PICTURE: Uri = Uri.parse("content://com.doro.organizer.test.documents/document/picture")
        const val TAB_ALL = "tab_All"
        const val SETTINGS_ACTION = "action_settings"
        const val SETTINGS_LIST = "settings_list"
        const val PICTURE_ROW = "settings_picture_after"
        const val CHOOSE_AFTER = "picture_choose_after"
        const val REMOVE_AFTER = "picture_remove_after"

        /** More than `SnackbarDuration.Short` with its animations, well under `Long` (ui.md § 2.4). */
        const val BEYOND_SHORT_MS = 6_000L

        /** With [BEYOND_SHORT_MS], past `SnackbarDuration.Long` and its exit animation. */
        const val BEYOND_LONG_MS = 6_000L

        // Literals copied from ui.md § 11.
        const val PICTURE_SET = "Picture set"
        const val PICTURE_REMOVED = "Picture removed"
        const val FILE_ACCESS = "The file could not be read or written. Try again, or choose another location."
        val FAILURES = listOf(
            AppError.InvalidPicture(PictureRejection.TooLarge) to
                "This picture is too large. Choose one under 64 MB and 100 megapixels.",
            AppError.InvalidPicture(PictureRejection.NotAPicture) to "This file could not be read as a picture.",
            AppError.InvalidPicture(PictureRejection.UnsupportedFormat) to
                "This file cannot be used. Choose a JPEG or PNG picture that is not animated.",
            AppError.FileAccess to FILE_ACCESS,
            AppError.StorageFull to "Not enough free storage, so nothing was changed. Free up some space and try again.",
            AppError.Busy to "Another operation is still running. Try again when it has finished.",
        )

        fun withAfter(status: PictureStatus) = Pictures(
            PictureSlotState(PictureStatus.None, bitmap = null),
            PictureSlotState(status, bitmap = null),
            busySlot = null,
        )

        /** Opens Settings from All over a `Ready` gate and waits for the picture row. */
        fun openSettingsOf(test: ScriptedGateComposeTest) = with(test) {
            scene.launch(GateState.Ready)
            ui.awaitShell()
            compose.onNodeWithTag(SETTINGS_ACTION).performClick()
            ui.awaitTag(SETTINGS_LIST)
            ui.awaitTag(PICTURE_ROW)
        }
    }
}

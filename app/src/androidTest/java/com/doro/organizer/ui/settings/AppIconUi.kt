package com.doro.organizer.ui.settings

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.doro.organizer.model.AppIcon
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ScriptedGateScene
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertTrue

/** The tags, texts and steps of Settings › App icon (ui.md § 8.20): `AppIconSettingsUiTest`, `AppIconSwitchTest`. */
internal object AppIconUi {
    const val SETTINGS_ACTION = "action_settings"
    const val SETTINGS_LIST = "settings_list"
    const val ROW = "settings_app_icon"
    const val LIST = "app_icon_dialog"
    const val CONFIRMATION = "app_icon_confirm_dialog"
    const val CONFIRM = "app_icon_confirm"

    /** How long the app may take to close after "Change and close" (testing.md I-82, I-83). */
    const val CLOSE_TIMEOUT_S = 5L

    // Literals copied from ui.md § 11.9.
    const val APP_ICON = "App icon"
    const val DEFAULT = "Default"
    const val DORO = "Doro"
    const val CONFIRM_TITLE = "Change the app icon?"
    const val CONFIRM_BODY = "The app closes to change its icon. Open it again from the new icon; it can take a few " +
        "seconds to appear, and your home screen may put it in another place."
    const val CHANGE_AND_CLOSE = "Change and close"
    const val FAILED = "The app icon could not be changed."
    const val CANCEL = "Cancel"

    fun optionTag(icon: AppIcon) = "app_icon_option_${icon.name}"

    /** From the shell of a launched scene: the Settings screen, once its App icon row shows the stored icon. */
    fun openSettings(compose: ComposeTestRule, ui: GateUi) {
        compose.onNodeWithTag(SETTINGS_ACTION).performClick()
        ui.awaitTag(SETTINGS_LIST)
        ui.awaitTag(ROW) // the row waits for the settings
    }

    /** From the Settings screen: the App icon list. */
    fun openList(compose: ComposeTestRule, ui: GateUi) {
        compose.onNodeWithTag(ROW).performScrollTo().performClick()
        ui.awaitTag(LIST)
    }

    /** From the Settings screen: the list, then the confirmation of [icon], which is not the stored icon. */
    fun openConfirmation(compose: ComposeTestRule, ui: GateUi, icon: AppIcon) {
        openList(compose, ui)
        compose.onNodeWithTag(optionTag(icon)).performClick()
        ui.awaitTag(CONFIRMATION)
    }

    fun awaitGone(compose: ComposeTestRule, tag: String) = compose.waitUntil("$tag is gone", GateUi.TIMEOUT_MS) {
        compose.onAllNodes(hasTestTag(tag)).fetchSemanticsNodes().isEmpty()
    }

    /** Counts down once [scene]'s current `MainActivity` is destroyed. */
    fun destroyedSignal(scene: ScriptedGateScene): CountDownLatch {
        val destroyed = CountDownLatch(1)
        scene.onActivity { activity ->
            activity.lifecycle.addObserver(
                LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_DESTROY) destroyed.countDown() },
            )
        }
        return destroyed
    }

    fun assertDestroyedInTime(destroyed: CountDownLatch) = assertTrue(
        "the activity is DESTROYED within $CLOSE_TIMEOUT_S s of \"$CHANGE_AND_CLOSE\"",
        destroyed.await(CLOSE_TIMEOUT_S, TimeUnit.SECONDS),
    )
}

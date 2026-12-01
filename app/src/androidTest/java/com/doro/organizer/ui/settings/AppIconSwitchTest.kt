package com.doro.organizer.ui.settings

import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.launcher.aliasOf
import com.doro.organizer.model.AppIcon
import com.doro.organizer.session.GateState
import com.doro.organizer.testing.LauncherAliasReset
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.launcherEntries
import com.doro.organizer.ui.settings.AppIconUi.CONFIRM
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-83, the end-to-end icon switch (DEC-119 (4), (6)): Settings › App icon › Doro › "Change and close" with
 * the production `DefaultLauncherIcons` over the debug app's real aliases. [LauncherAliasReset] puts both aliases back
 * before and after the test. The scenario's task is based on `MainActivity`, never on a disabled alias, so only the
 * screen's `finishAndRemoveTask()` closes it here (task removal by the platform is M-38's).
 */
@RunWith(AndroidJUnit4::class)
class AppIconSwitchTest : ScriptedGateComposeTest() {
    @get:Rule(order = 2)
    val aliases = LauncherAliasReset()

    @Test
    fun changeAndClose_toDoro_closesTheActivity_keepsTheProcess_andLeavesOnlyTheDoroEntry() {
        scene.launch(GateState.Ready)
        ui.awaitShell()
        AppIconUi.openSettings(compose, ui)
        AppIconUi.openConfirmation(compose, ui, AppIcon.Doro)
        val destroyed = AppIconUi.destroyedSignal(scene)

        compose.onNodeWithTag(CONFIRM).performClick()

        AppIconUi.assertDestroyedInTime(destroyed)
        // The same process (DONT_KILL_APP): the instrumentation runs in it, so a killed one would end this run here.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("the launcher entries", listOf(aliasOf(AppIcon.Doro)), launcherEntries(context).map { it.name })
        assertEquals(AppIcon.Doro, scene.settings.settings.value?.appIcon)
    }
}

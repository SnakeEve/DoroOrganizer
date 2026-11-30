package com.doro.organizer.testing

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.core.launcher.aliasOf
import com.doro.organizer.model.AppIcon
import org.junit.Assert.assertEquals
import org.junit.rules.ExternalResource

/**
 * Puts both launcher aliases back to `COMPONENT_ENABLED_STATE_DEFAULT`, with `DONT_KILL_APP`, before and after each
 * test, so every test starts with `LauncherDefault` as the debug app's only launcher entry and leaves it so (testing.md
 * § 7, DEC-119). Before: explicit states survive an update install, and a run killed mid-test never reached its after.
 * The Orchestrator's `pm clear` resets them too (`resetEnabledSettingsOnAppDataCleared`), but only on API 33+.
 */
class LauncherAliasReset : ExternalResource() {
    override fun before() = reset()

    override fun after() = reset()

    private fun reset() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        AppIcon.entries.forEach {
            context.packageManager.setComponentEnabledSetting(
                ComponentName(context.packageName, aliasOf(it)),
                PackageManager.COMPONENT_ENABLED_STATE_DEFAULT,
                PackageManager.DONT_KILL_APP,
            )
        }
        val entries = launcherEntries(context).map { it.name }
        assertEquals("launcher entries after the reset", listOf(aliasOf(AppIcon.Default)), entries)
    }
}

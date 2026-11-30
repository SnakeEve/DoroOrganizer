package com.doro.organizer.core.launcher

import android.content.ComponentName
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.os.Build
import android.os.SystemClock
import androidx.lifecycle.Lifecycle
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.R
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.model.AppIcon
import com.doro.organizer.session.GateState
import com.doro.organizer.testing.LauncherAliasReset
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.launcherEntries
import java.io.IOException
import kotlin.coroutines.CoroutineContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Runnable
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md L-62 (DEC-119 (3)–(5), (7), SPEC V50): the real [PackageManagerAliasStates] of the debug app switches its
 * launcher aliases without killing the process, and [DefaultLauncherIcons] repairs them at start. [LauncherAliasReset]
 * puts both aliases back before and after each test.
 */
@RunWith(AndroidJUnit4::class)
class LauncherIconsDeviceTest : ScriptedGateComposeTest() {
    @get:Rule(order = 2)
    val aliases = LauncherAliasReset()

    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val recorder = RecordingAliasStates(PackageManagerAliasStates(context))
    private val icons = DefaultLauncherIcons(recorder, AppDispatchers(Dispatchers.Main, OnIo, Dispatchers.Default))
    private val writes = mutableListOf<AppIcon>()
    private val write: suspend (AppIcon) -> Unit = { synchronized(writes) { writes += it } }

    @Test
    fun reconcile_withDefaultStored_onAFreshInstall_makesNoCall() = runBlocking {
        icons.reconcile(stored = { AppIcon.Default }, adopt = write)

        assertEquals(emptyList<AliasCall>(), recorder.calls)
        assertEquals(emptyList<AppIcon>(), writes)
        assertEquals(listOf(DEFAULT, DEFAULT), states())
    }

    @Test
    fun switchTo_doro_leavesOnlyItsEntry_andKeepsTheProcessAndTheActivity() {
        scene.launch(GateState.Ready)
        ui.awaitShell()

        assertEquals(SwitchOutcome.Switched, runBlocking { icons.switchTo(AppIcon.Doro, AppIcon.Default, write) })

        assertEquals(listOf(AppIcon.Doro), writes)
        val entry = launcherEntries(context).single()
        assertEquals(aliasOf(AppIcon.Doro), entry.name)
        assertEquals("com.doro.organizer.MainActivity", entry.targetActivity)
        val doroIcons = setOf(R.mipmap.ic_launcher_doro, R.mipmap.ic_launcher_doro_round)
        assertTrue("icon ${entry.iconResource}", entry.iconResource in doroIcons)
        // DONT_KILL_APP: without it the platform kills the process, and with it this instrumentation, so the run ends
        // as "Process crashed" before the check below; the pid cannot be compared from inside the process. The
        // scenario's task is based on MainActivity, never on a disabled alias, so the platform does not remove it
        // (task removal is M-38's).
        SystemClock.sleep(SURVIVAL_MS)
        var state: Lifecycle.State? = null
        scene.onActivity { state = it.lifecycle.currentState }
        assertEquals(Lifecycle.State.RESUMED, state)
    }

    @Test
    fun switchTo_default_switchesBack() = runBlocking {
        assertEquals(SwitchOutcome.Switched, icons.switchTo(AppIcon.Doro, AppIcon.Default, write))

        assertEquals(SwitchOutcome.Switched, icons.switchTo(AppIcon.Default, AppIcon.Doro, write))

        assertEquals(listOf(AppIcon.Doro, AppIcon.Default), writes)
        assertEquals(listOf(aliasOf(AppIcon.Default)), launcherEntries(context).map { it.name })
    }

    @Test
    fun switchTo_aFailedWrite_returnsWriteFailed_andLeavesTheStates() = runBlocking {
        val outcome = icons.switchTo(AppIcon.Doro, AppIcon.Default) { throw IOException("disk full") }

        assertEquals(SwitchOutcome.WriteFailed, outcome)
        assertEquals(emptyList<AliasCall>(), recorder.calls)
        assertEquals(listOf(DEFAULT, DEFAULT), states())
    }

    @Test
    fun reconcile_bothOrNoneOn_leavesExactlyTheStoredIcon() = runBlocking {
        setBoth(PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        icons.reconcile(stored = { AppIcon.Doro }, adopt = write)
        assertEquals(listOf(aliasOf(AppIcon.Doro)), launcherEntries(context).map { it.name })

        setBoth(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        icons.reconcile(stored = { AppIcon.Default }, adopt = write)

        assertEquals(listOf(aliasOf(AppIcon.Default)), launcherEntries(context).map { it.name })
        assertEquals("no adoption", emptyList<AppIcon>(), writes)
    }

    @Test
    fun reconcile_oneOtherAliasOn_adoptsIt_andChangesNoAlias() = runBlocking {
        icons.reconcile(stored = { AppIcon.Doro }, adopt = write)

        assertEquals(listOf(AppIcon.Default), writes)
        assertEquals(emptyList<AliasCall>(), recorder.calls)
        assertEquals(listOf(DEFAULT, DEFAULT), states())
    }

    @Test
    fun everyPlatformCall_runsOnTheIoDispatcher() = runBlocking {
        icons.switchTo(AppIcon.Doro, AppIcon.Default, write)
        icons.reconcile(stored = { AppIcon.Default }, adopt = write)

        assertTrue("calls ${recorder.calls}", recorder.calls.isNotEmpty())
        assertEquals("platform calls off the io dispatcher", 0, recorder.offIo)
    }

    @Test
    fun theDoroIcon_isAdaptive_withABitmapForeground() {
        val icon = context.getDrawable(R.mipmap.ic_launcher_doro)

        assertTrue("$icon", icon is AdaptiveIconDrawable)
        val foreground = (icon as AdaptiveIconDrawable).foreground
        assertTrue("foreground $foreground", foreground is BitmapDrawable)
    }

    @Test
    fun theDoroIcon_hasAVisibleBitmapMonochrome_fromApi33() {
        assumeTrue("monochrome layers need API 33", Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU)
        val monochrome = (context.getDrawable(R.mipmap.ic_launcher_doro) as AdaptiveIconDrawable).monochrome
        assertTrue("monochrome $monochrome", monochrome is BitmapDrawable)

        val bitmap = Bitmap.createBitmap(LAYER_PX, LAYER_PX, Bitmap.Config.ARGB_8888)
        monochrome!!.mutate().apply { setBounds(0, 0, LAYER_PX, LAYER_PX); setTint(Color.BLACK) }.draw(Canvas(bitmap))
        val centre = LAYER_PX / 2
        val radius = SAFE_DP * LAYER_PX / LAYER_DP / 2
        var inCircle = 0
        var opaque = 0
        for (y in 0 until LAYER_PX) {
            for (x in 0 until LAYER_PX) {
                val dx = x - centre
                val dy = y - centre
                if (dx * dx + dy * dy > radius * radius) continue
                inCircle++
                if (Color.alpha(bitmap.getPixel(x, y)) == OPAQUE) opaque++
            }
        }
        assertTrue("opaque pixels $opaque of $inCircle in the 66 dp circle", opaque * 100 >= inCircle)
    }

    @Test
    fun checkLauncherIcon_withDoroStoredAndBothAliasesOn_leavesExactlyDoro() {
        runBlocking { scene.settings.setAppIcon(AppIcon.Doro) }
        setBoth(PackageManager.COMPONENT_ENABLED_STATE_ENABLED)

        app.container.checkLauncherIcon()

        val expected = listOf(aliasOf(AppIcon.Doro))
        val deadline = SystemClock.uptimeMillis() + CHECK_TIMEOUT_MS
        var entries = launcherEntries(context).map { it.name }
        while (entries != expected && SystemClock.uptimeMillis() < deadline) {
            SystemClock.sleep(POLL_MS)
            entries = launcherEntries(context).map { it.name }
        }
        assertEquals("launcher entries within 5 s", expected, entries)
    }

    private fun states(): List<Int> = AppIcon.entries.map { context.packageManager.getComponentEnabledSetting(componentOf(it)) }

    private fun setBoth(state: Int) = AppIcon.entries.forEach {
        context.packageManager.setComponentEnabledSetting(componentOf(it), state, PackageManager.DONT_KILL_APP)
    }

    private fun componentOf(icon: AppIcon) = ComponentName(context.packageName, aliasOf(icon))

    /** The real states, recording each applied call and counting the platform calls made off [OnIo]. */
    private class RecordingAliasStates(private val real: AliasStates) : AliasStates {
        private val applied = mutableListOf<AliasCall>()

        val calls: List<AliasCall> get() = synchronized(applied) { applied.toList() }

        @Volatile
        var offIo = 0
            private set

        override fun state(icon: AppIcon): Int {
            countOffIo()
            return real.state(icon)
        }

        override fun apply(call: AliasCall) {
            countOffIo()
            synchronized(applied) { applied += call }
            real.apply(call)
        }

        private fun countOffIo() {
            if (OnIo.inside.get() != true) offIo++
        }
    }

    /** `Dispatchers.IO` that marks the threads while they run its tasks. */
    private object OnIo : CoroutineDispatcher() {
        val inside = ThreadLocal<Boolean>()

        override fun dispatch(context: CoroutineContext, block: Runnable) = Dispatchers.IO.dispatch(context) {
            inside.set(true)
            try {
                block.run()
            } finally {
                inside.set(false)
            }
        }
    }

    private companion object {
        const val DEFAULT = PackageManager.COMPONENT_ENABLED_STATE_DEFAULT
        const val SURVIVAL_MS = 3_000L
        const val CHECK_TIMEOUT_MS = 5_000L
        const val POLL_MS = 50L

        /** The 108 dp layer drawn at 2 px per dp, and the 66 dp safe circle of adaptive icons. */
        const val LAYER_DP = 108
        const val LAYER_PX = 216
        const val SAFE_DP = 66

        /** Fully opaque: the ink lines have alpha 1 (DEC-119 (7)) and keep it through the platform's scaling. */
        const val OPAQUE = 255
    }
}

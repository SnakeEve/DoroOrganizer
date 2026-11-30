package com.doro.organizer.core.launcher

import android.content.pm.PackageManager
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.model.AppIcon
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testing.md L-61, [DefaultLauncherIcons] over a fake [AliasStates] (DEC-119 (4), (5), SPEC V50): the order write then
 * switch, the switch back after a failure, platform refusals as failures, the start check's repairs, and one lock.
 */
class LauncherIconsTest {
    private val dispatcher = StandardTestDispatcher()
    private val events = mutableListOf<String>()
    private val states = FakeAliasStates(events)
    private val icons = DefaultLauncherIcons(states, AppDispatchers(dispatcher, dispatcher, dispatcher), sdkInt = 35)

    private val write: suspend (AppIcon) -> Unit = { events += "write $it" }

    @Test
    fun switchTo_writesBeforeItSwitches() = test {
        assertEquals(SwitchOutcome.Switched, icons.switchTo(AppIcon.Doro, AppIcon.Default, write))

        assertEquals("write before switch", listOf("write Doro", "apply [Doro on, Default off]"), events)
        assertEquals(setOf(AppIcon.Doro), states.enabled())
    }

    @Test
    fun switchTo_aFailedWrite_returnsWriteFailed_andSwitchesNothing() = test {
        val outcome = icons.switchTo(AppIcon.Doro, AppIcon.Default) { throw IOException("disk full") }

        assertEquals(SwitchOutcome.WriteFailed, outcome)
        assertEquals(emptyList<String>(), events)
        assertEquals(setOf(AppIcon.Default), states.enabled())
    }

    @Test
    fun switchTo_aFailedReadBack_switchesBackAndWritesThePrevious() = test {
        states.stuck = setOf(AppIcon.Doro) // the platform ignores enabling Doro

        assertEquals(SwitchOutcome.NotSwitched, icons.switchTo(AppIcon.Doro, AppIcon.Default, write))

        assertEquals(
            listOf("write Doro", "apply [Doro on, Default off]", "apply [Default on, Doro off]", "write Default"),
            events,
        )
        assertEquals(setOf(AppIcon.Default), states.enabled())
    }

    @Test
    fun switchTo_aFailedWriteBack_stillReturnsNotSwitched() = test {
        states.stuck = setOf(AppIcon.Doro)
        var writes = 0

        val outcome = icons.switchTo(AppIcon.Doro, AppIcon.Default) {
            if (++writes == 2) throw IOException("disk full")
        }

        assertEquals(SwitchOutcome.NotSwitched, outcome)
        assertEquals(2, writes)
        assertEquals(setOf(AppIcon.Default), states.enabled())
    }

    @Test
    fun switchTo_aSecurityExceptionFromApply_isAFailure_notACrash() = test {
        states.refusal = SecurityException("refused")

        assertEquals(SwitchOutcome.NotSwitched, icons.switchTo(AppIcon.Doro, AppIcon.Default, write))

        assertEquals(listOf("write Doro", "write Default"), events)
        assertEquals(setOf(AppIcon.Default), states.enabled())
    }

    @Test
    fun switchTo_belowApi33_enablesTheTargetBeforeDisablingTheOther() = test {
        val old = DefaultLauncherIcons(states, AppDispatchers(dispatcher, dispatcher, dispatcher), sdkInt = 32)

        assertEquals(SwitchOutcome.Switched, old.switchTo(AppIcon.Doro, AppIcon.Default, write))

        assertEquals(listOf("write Doro", "apply [Doro on]", "apply [Default off]"), events)
    }

    @Test
    fun reconcile_theStoredAliasOn_doesNothing() = test {
        icons.reconcile(stored = { AppIcon.Default }, adopt = { events += "adopt $it" })

        assertEquals(emptyList<String>(), events)
    }

    @Test
    fun reconcile_oneOtherAliasOn_adoptsIt_withoutAnAliasChange() = test {
        icons.reconcile(stored = { AppIcon.Doro }, adopt = { events += "adopt $it" })

        assertEquals("1 other alias on → Adopt", listOf("adopt Default"), events)
        assertEquals(setOf(AppIcon.Default), states.enabled())
    }

    @Test
    fun reconcile_aFailedAdoption_changesNothing() = test {
        icons.reconcile(stored = { AppIcon.Doro }, adopt = { throw IOException("disk full") })

        assertEquals(emptyList<String>(), events)
        assertEquals(setOf(AppIcon.Default), states.enabled())
    }

    @Test
    fun reconcile_aRefusedStateRead_changesNothing_andNeitherReadsNorAdopts() = test {
        for (refusal in listOf(SecurityException("refused"), IllegalArgumentException("unknown component"))) {
            states.stateRefusal = refusal

            icons.reconcile(stored = { AppIcon.Doro.also { events += "stored" } }, adopt = { events += "adopt $it" })

            assertEquals("$refusal from state()", emptyList<String>(), events)
            assertEquals(setOf(AppIcon.Default), states.enabled())
        }
    }

    @Test
    fun reconcile_noneOrBothOn_switchesToTheStoredIcon() = test {
        states.set(AppIcon.Default, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
        icons.reconcile(stored = { AppIcon.Default }, adopt = { events += "adopt $it" })
        assertEquals(setOf(AppIcon.Default), states.enabled())

        states.set(AppIcon.Doro, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
        icons.reconcile(stored = { AppIcon.Doro }, adopt = { events += "adopt $it" })

        assertEquals(listOf("apply [Default on, Doro off]", "apply [Doro on, Default off]"), events)
        assertEquals(setOf(AppIcon.Doro), states.enabled())
    }

    @Test
    fun switchTo_startedWhileReconcileHoldsTheLock_waitsForIt() = test {
        val stored = CompletableDeferred<AppIcon>()
        launch { icons.reconcile(stored = { stored.await() }, adopt = { events += "adopt $it" }) }
        runCurrent()
        val switch = launch { icons.switchTo(AppIcon.Doro, AppIcon.Default, write) }
        runCurrent()
        assertTrue("switchTo ran inside reconcile: $events", events.isEmpty())

        stored.complete(AppIcon.Default)
        switch.join()

        assertEquals(listOf("write Doro", "apply [Doro on, Default off]"), events)
    }

    private fun test(body: suspend TestScope.() -> Unit) = runTest(dispatcher) { body() }

    /** Alias states in memory, all `DEFAULT` at first, like a fresh install; [events] records every applied call. */
    private class FakeAliasStates(private val events: MutableList<String>) : AliasStates {
        private val states = AppIcon.entries.associateWith { PackageManager.COMPONENT_ENABLED_STATE_DEFAULT }.toMutableMap()

        /** Icons whose enabling the platform silently ignores, so the read-back fails. */
        var stuck = emptySet<AppIcon>()

        /** Thrown by every [apply], as a refusing platform would. */
        var refusal: RuntimeException? = null

        /** Thrown by every [state], as a refusing platform would. */
        var stateRefusal: RuntimeException? = null

        fun set(icon: AppIcon, state: Int) {
            states[icon] = state
        }

        fun enabled(): Set<AppIcon> =
            AppIcon.entries.filterTo(mutableSetOf()) { effectiveEnabled(states.getValue(it), it in MANIFEST_ENABLED) }

        override fun state(icon: AppIcon): Int {
            stateRefusal?.let { throw it }
            return states.getValue(icon)
        }

        override fun apply(call: AliasCall) {
            refusal?.let { throw it }
            events += "apply " + call.changes.joinToString(prefix = "[", postfix = "]") {
                "${it.icon} ${if (it.enabled) "on" else "off"}"
            }
            call.changes.filterNot { it.enabled && it.icon in stuck }.forEach {
                states[it.icon] = if (it.enabled) {
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                } else {
                    PackageManager.COMPONENT_ENABLED_STATE_DISABLED
                }
            }
        }
    }
}

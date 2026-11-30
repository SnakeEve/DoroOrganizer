package com.doro.organizer.core.launcher

import android.content.pm.PackageManager
import com.doro.organizer.model.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** testing.md L-61, the pure plan (DEC-119 (4), (5), SPEC V50): the alias calls, the effective states, the start check. */
class LauncherPlanTest {
    @Test
    fun aliasOf_namesTheFrozenAliases() {
        assertEquals("com.doro.organizer.LauncherDefault", aliasOf(AppIcon.Default))
        assertEquals("com.doro.organizer.LauncherDoro", aliasOf(AppIcon.Doro))
        assertEquals(setOf(AppIcon.Default), MANIFEST_ENABLED)
    }

    @Test
    fun aliasCalls_areNone_exactlyWhenOnlyTheTargetIsOn() {
        forEveryCase { sdk, target, enabledNow, calls ->
            assertEquals(case(sdk, target, enabledNow), enabledNow == setOf(target), calls.isEmpty())
        }
    }

    @Test
    fun aliasCalls_fromApi33_areOneCallSettingEveryAliasExplicitly() {
        forEveryCase { sdk, target, enabledNow, calls ->
            if (sdk < 33 || calls.isEmpty()) return@forEveryCase
            val expected = listOf(AliasChange(target, enabled = true)) +
                AppIcon.entries.filter { it != target }.map { AliasChange(it, enabled = false) }
            assertEquals(case(sdk, target, enabledNow), listOf(expected), calls.map { it.changes })
        }
    }

    @Test
    fun aliasCalls_belowApi33_enableTheTargetFirst_thenDisableEachOtherAliasAlone() {
        forEveryCase { sdk, target, enabledNow, calls ->
            if (sdk >= 33 || calls.isEmpty()) return@forEveryCase
            val expected = listOf(listOf(AliasChange(target, enabled = true))) +
                AppIcon.entries.filter { it != target }.map { listOf(AliasChange(it, enabled = false)) }
            assertEquals(case(sdk, target, enabledNow), expected, calls.map { it.changes })
        }
    }

    @Test
    fun aliasCalls_replayed_neverLeaveNoAliasOn_andEndWithOnlyTheTarget() {
        forEveryCase { sdk, target, enabledNow, calls ->
            val on = enabledNow.toMutableSet()
            calls.forEachIndexed { index, call ->
                call.changes.forEach { if (it.enabled) on += it.icon else on -= it.icon }
                assertTrue("${case(sdk, target, enabledNow)}: no launcher alias on after call ${index + 1}", on.isNotEmpty())
            }
            assertEquals(case(sdk, target, enabledNow), setOf(target), on)
        }
    }

    @Test
    fun aliasCalls_areSynchronous_fromApi30() {
        forEveryCase { sdk, target, enabledNow, calls ->
            calls.forEach { assertEquals(case(sdk, target, enabledNow), sdk >= 30, it.synchronous) }
        }
    }

    @Test
    fun effectiveEnabled_fallsBackToTheManifestOnlyForDefault() {
        for (manifestEnabled in listOf(true, false)) {
            assertEquals(manifestEnabled, effectiveEnabled(PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, manifestEnabled))
            assertEquals(true, effectiveEnabled(PackageManager.COMPONENT_ENABLED_STATE_ENABLED, manifestEnabled))
            for (disabled in DISABLED_STATES) assertEquals("state $disabled", false, effectiveEnabled(disabled, manifestEnabled))
            assertEquals("an unknown state counts as off", false, effectiveEnabled(UNKNOWN_STATE, manifestEnabled))
        }
    }

    @Test
    fun startRepair_nothingForTheStoredAlias_adoptsASingleOther_switchesForNoneOrBoth() {
        for (stored in AppIcon.entries) {
            val other = AppIcon.entries.single { it != stored }
            assertEquals(StartRepair.None, startRepair(stored, setOf(stored)))
            assertEquals("1 other alias on → Adopt", StartRepair.Adopt(other), startRepair(stored, setOf(other)))
            assertEquals(StartRepair.Switch(stored), startRepair(stored, emptySet()))
            assertEquals(StartRepair.Switch(stored), startRepair(stored, AppIcon.entries.toSet()))
        }
    }

    @Test
    fun toString_namesOnlyIconsAndFlags() {
        val call = AliasCall(listOf(AliasChange(AppIcon.Doro, enabled = true)), synchronous = true)
        assertEquals("AliasCall(changes=[AliasChange(icon=Doro, enabled=true)], synchronous=true)", call.toString())
    }

    /** [check] for sdkInt 28..37 × both targets × the four enabled sets, with the planned calls. */
    private fun forEveryCase(check: (sdk: Int, target: AppIcon, enabledNow: Set<AppIcon>, calls: List<AliasCall>) -> Unit) {
        for (sdk in 28..37) {
            for (target in AppIcon.entries) {
                for (enabledNow in ENABLED_SETS) check(sdk, target, enabledNow, aliasCalls(target, enabledNow, sdk))
            }
        }
    }

    private fun case(sdk: Int, target: AppIcon, enabledNow: Set<AppIcon>) = "sdk $sdk $enabledNow→$target"

    private companion object {
        val ENABLED_SETS = listOf(emptySet(), setOf(AppIcon.Default), setOf(AppIcon.Doro), AppIcon.entries.toSet())
        /** No `COMPONENT_ENABLED_STATE_*` value: a state a later platform might add. */
        const val UNKNOWN_STATE = 99

        val DISABLED_STATES = listOf(
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
            PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
        )
    }
}

package com.doro.organizer.core.launcher

import android.content.pm.PackageManager
import android.os.Build
import com.doro.organizer.model.AppIcon

/*
 * The pure plan of the launcher-alias switch and the start check (DEC-119 (4), (5)): which alias states to set in
 * which calls, and what the start check repairs. No Android call; only the platform's constants.
 */

/**
 * The `<activity-alias>` of [icon] (DEC-119 (3)). Class names under the namespace, not the applicationId, so the debug
 * app has the same ones. Frozen once released: launchers keep home-screen icons by component.
 */
fun aliasOf(icon: AppIcon): String = when (icon) {
    AppIcon.Default -> "com.doro.organizer.LauncherDefault"
    AppIcon.Doro -> "com.doro.organizer.LauncherDoro"
}

/** The icons whose alias the manifest declares `android:enabled="true"`: what a `DEFAULT` state means. */
val MANIFEST_ENABLED: Set<AppIcon> = setOf(AppIcon.Default)

/** One alias set explicitly on or off. */
data class AliasChange(val icon: AppIcon, val enabled: Boolean) {
    override fun toString() = "AliasChange(icon=$icon, enabled=$enabled)"
}

/** One platform call: every change in it is applied together, with `SYNCHRONOUS` when [synchronous]. */
data class AliasCall(val changes: List<AliasChange>, val synchronous: Boolean) {
    override fun toString() = "AliasCall(changes=$changes, synchronous=$synchronous)"
}

/** Whether an alias in the platform [state] is on; `DEFAULT` falls back to the manifest's value. */
fun effectiveEnabled(state: Int, manifestEnabled: Boolean): Boolean = when (state) {
    PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> manifestEnabled
    PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
    PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
    PackageManager.COMPONENT_ENABLED_STATE_DISABLED_USER,
    PackageManager.COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED,
    -> false
    // A state a later platform adds counts as off: the start check then switches to the stored icon, never adopts it.
    else -> false
}

/**
 * The calls that leave exactly [target]'s alias on, from [enabledNow]; none when that already holds. API 33+ sets every
 * alias in one atomic call; below, [target] is enabled first and each other alias disabled in a call of its own after
 * it, so no moment is without a launcher entry. Every state is explicit, never `DEFAULT`. `SYNCHRONOUS` from API 30.
 */
fun aliasCalls(target: AppIcon, enabledNow: Set<AppIcon>, sdkInt: Int): List<AliasCall> {
    if (enabledNow == setOf(target)) return emptyList()
    val synchronous = sdkInt >= Build.VERSION_CODES.R
    val changes = listOf(AliasChange(target, enabled = true)) +
        AppIcon.entries.filter { it != target }.map { AliasChange(it, enabled = false) }
    return if (sdkInt >= Build.VERSION_CODES.TIRAMISU) {
        listOf(AliasCall(changes, synchronous))
    } else {
        changes.map { AliasCall(listOf(it), synchronous) }
    }
}

/** What the start check does (DEC-119 (5)). */
sealed interface StartRepair {
    /** Exactly the stored icon's alias is on. */
    data object None : StartRepair

    /** Exactly one other alias is on: store its icon, change no alias, so a check never closes the app. */
    data class Adopt(val icon: AppIcon) : StartRepair

    /** No alias or both are on: switch to the stored icon. */
    data class Switch(val target: AppIcon) : StartRepair
}

fun startRepair(stored: AppIcon, enabledNow: Set<AppIcon>): StartRepair = when {
    enabledNow == setOf(stored) -> StartRepair.None
    enabledNow.size == 1 -> StartRepair.Adopt(enabledNow.single())
    else -> StartRepair.Switch(stored)
}

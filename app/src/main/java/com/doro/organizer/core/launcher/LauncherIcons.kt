package com.doro.organizer.core.launcher

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import com.doro.organizer.core.coroutines.AppDispatchers
import com.doro.organizer.model.AppIcon
import java.io.IOException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

enum class SwitchOutcome { Switched, WriteFailed, NotSwitched }

/**
 * The only switch of the launcher aliases (DEC-119 (4), SPEC V50). Both calls share one lock and run on the IO
 * dispatcher, never on the main thread.
 */
interface LauncherIcons {
    /**
     * Settings' switch: [write]s [icon] first (its `IOException` returns [SwitchOutcome.WriteFailed] and switches
     * nothing), then leaves exactly [icon]'s alias on. A failed switch switches back to [previous] and writes it, both
     * best effort, and returns [SwitchOutcome.NotSwitched].
     */
    suspend fun switchTo(icon: AppIcon, previous: AppIcon, write: suspend (AppIcon) -> Unit): SwitchOutcome

    /**
     * The start check (DEC-119 (5)): reads the alias states and the [stored] icon, then does what [startRepair] says;
     * an adoption only calls [adopt] (its `IOException` changes nothing until the next start).
     */
    suspend fun reconcile(stored: suspend () -> AppIcon, adopt: suspend (AppIcon) -> Unit)
}

/** The platform's alias states, a seam for the tests: each call is a blocking binder call. */
interface AliasStates {
    /** The `PackageManager.COMPONENT_ENABLED_STATE_*` of [icon]'s alias. */
    fun state(icon: AppIcon): Int

    /**
     * Applies [call]: on API 33+ as one atomic platform call, below as one platform call per change, where the plan
     * ([aliasCalls]) puts a single change in each call. Throws `SecurityException` or `IllegalArgumentException` when
     * the platform refuses it.
     */
    fun apply(call: AliasCall)
}

/**
 * [AliasStates] of this app's own components, which need no permission. Every call passes `DONT_KILL_APP`, so the
 * process lives on, plus `SYNCHRONOUS` on API 30+ when [AliasCall.synchronous] (the state is on disk on return).
 */
class PackageManagerAliasStates(private val context: Context) : AliasStates {
    override fun state(icon: AppIcon): Int = context.packageManager.getComponentEnabledSetting(componentOf(icon))

    override fun apply(call: AliasCall) {
        var flags = PackageManager.DONT_KILL_APP
        if (call.synchronous && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            flags = flags or PackageManager.SYNCHRONOUS
        }
        val packageManager = context.packageManager
        // One flag set for all changes: the platform rejects conflicting DONT_KILL_APP flags within one package.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.setComponentEnabledSettings(
                call.changes.map { PackageManager.ComponentEnabledSetting(componentOf(it.icon), stateOf(it), flags) },
            )
        } else {
            call.changes.forEach { packageManager.setComponentEnabledSetting(componentOf(it.icon), stateOf(it), flags) }
        }
    }

    private fun componentOf(icon: AppIcon) = ComponentName(context.packageName, aliasOf(icon))

    private fun stateOf(change: AliasChange) = if (change.enabled) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED
    } else {
        PackageManager.COMPONENT_ENABLED_STATE_DISABLED
    }
}

/**
 * [sdkInt] picks only the plan's grouping of the changes into calls ([aliasCalls]); which platform API applies each call
 * follows the real `Build.VERSION.SDK_INT` in [PackageManagerAliasStates].
 */
class DefaultLauncherIcons(
    private val states: AliasStates,
    private val dispatchers: AppDispatchers,
    private val sdkInt: Int = Build.VERSION.SDK_INT,
) : LauncherIcons {
    private val lock = Mutex()

    override suspend fun switchTo(icon: AppIcon, previous: AppIcon, write: suspend (AppIcon) -> Unit): SwitchOutcome =
        locked {
            if (!wrote(icon, write)) {
                SwitchOutcome.WriteFailed
            } else if (switchAliases(icon)) {
                SwitchOutcome.Switched
            } else {
                // An API 28–32 switch cut between its calls must not leave a second icon (DEC-119 (4)).
                switchAliases(previous)
                wrote(previous, write)
                SwitchOutcome.NotSwitched
            }
        }

    override suspend fun reconcile(stored: suspend () -> AppIcon, adopt: suspend (AppIcon) -> Unit) {
        locked<Unit> {
            val enabled = platform { enabledNow() } ?: return@locked
            when (val repair = startRepair(stored(), enabled)) {
                StartRepair.None -> Unit
                is StartRepair.Adopt -> wrote(repair.icon, adopt)
                is StartRepair.Switch -> switchAliases(repair.target)
            }
        }
    }

    private suspend fun <T> locked(block: suspend () -> T): T =
        withContext(dispatchers.io) { lock.withLock { block() } }

    /** Leaves exactly [target]'s alias on; true only when the read-back after the calls says so. */
    private fun switchAliases(target: AppIcon): Boolean = platform {
        aliasCalls(target, enabledNow(), sdkInt).forEach(states::apply)
        enabledNow() == setOf(target)
    } ?: false

    private fun enabledNow(): Set<AppIcon> =
        AppIcon.entries.filterTo(mutableSetOf()) { effectiveEnabled(states.state(it), it in MANIFEST_ENABLED) }

    /** [write] of [icon]; false on the `IOException` of a failed settings write (a full disk). */
    private suspend fun wrote(icon: AppIcon, write: suspend (AppIcon) -> Unit): Boolean = try {
        write(icon)
        true
    } catch (_: IOException) {
        false
    }

    /** [block], or null when the platform refused it: a failure, never a crash or a log line (DEC-119 (4)). */
    private inline fun <T> platform(block: () -> T): T? = try {
        block()
    } catch (_: SecurityException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

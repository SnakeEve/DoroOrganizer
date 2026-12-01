package com.doro.organizer.testing

import com.doro.organizer.core.launcher.LauncherIcons
import com.doro.organizer.core.launcher.SwitchOutcome
import com.doro.organizer.model.AppIcon
import java.io.IOException
import kotlinx.coroutines.CompletableDeferred

/**
 * [LauncherIcons] without any alias (testing.md § 7): `switchTo` records its icons, waits for [gate] when one is set,
 * then answers [outcome] the way `DefaultLauncherIcons` reaches it: [SwitchOutcome.Switched] after writing the icon,
 * [SwitchOutcome.NotSwitched] after writing it and then the previous one, [SwitchOutcome.WriteFailed] without a write;
 * a write that throws `IOException` also answers [SwitchOutcome.WriteFailed]. Every completed write is recorded in
 * [writes]. Bound through `TestOverrides.launcherIcons`.
 */
class FakeLauncherIcons(@Volatile var outcome: SwitchOutcome = SwitchOutcome.Switched) : LauncherIcons {
    /** While set and not completed, every `switchTo` suspends on it, as a switch that is still running. */
    @Volatile
    var gate: CompletableDeferred<Unit>? = null

    private val switched = mutableListOf<Switch>()
    private val written = mutableListOf<AppIcon>()

    /** Every `switchTo` call so far, oldest first. */
    val switches: List<Switch> get() = synchronized(switched) { switched.toList() }

    /** Every icon a `switchTo` call wrote, oldest first. */
    val writes: List<AppIcon> get() = synchronized(written) { written.toList() }

    override suspend fun switchTo(icon: AppIcon, previous: AppIcon, write: suspend (AppIcon) -> Unit): SwitchOutcome {
        synchronized(switched) { switched += Switch(icon, previous) }
        gate?.await()
        val planned = outcome
        if (planned == SwitchOutcome.WriteFailed) return planned
        try {
            write(icon)
        } catch (e: IOException) {
            return SwitchOutcome.WriteFailed
        }
        synchronized(written) { written += icon }
        if (planned == SwitchOutcome.NotSwitched) {
            try {
                write(previous)
                synchronized(written) { written += previous }
            } catch (e: IOException) {
                // Best effort, as in DefaultLauncherIcons: a failed write-back still answers NotSwitched.
            }
        }
        return planned
    }

    /** The start check changes nothing here: `DoroAppRule` never runs it, and the tests script the stored icon. */
    override suspend fun reconcile(stored: suspend () -> AppIcon, adopt: suspend (AppIcon) -> Unit) = Unit

    override fun toString() = "FakeLauncherIcons"

    /** One `switchTo` call: the confirmed [icon] and the [previous] one. */
    data class Switch(val icon: AppIcon, val previous: AppIcon)
}

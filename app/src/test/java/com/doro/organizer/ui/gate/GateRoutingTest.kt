package com.doro.organizer.ui.gate

import com.doro.organizer.data.maintenance.MaintenanceOp
import com.doro.organizer.data.maintenance.MaintenanceOrigin
import com.doro.organizer.model.PasswordReason
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Origin
import com.doro.organizer.session.PasswordEntry
import com.doro.organizer.session.Resume
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Which gate state shows which password screen and Forgot password screen (ui.md § 10.1–§ 10.3, § 10.5), and where the
 * before-unlock picture shows (testing.md I-79, DEC-118 (6)).
 */
class GateRoutingTest {
    private val entry = PasswordEntry(PasswordReason.Reminder, fingerprintUsable = true, failures = 3, retryAt = 42)
    private val backup = GateState.Maintenance(MaintenanceOp.Backup, Origin.Ready)
    private val reset = GateState.Maintenance(MaintenanceOp.KeyChange, Origin.Ready, resetFrom = entry)

    /** Whether each of [gates], shown in turn from a fresh start, shows the before-unlock picture. */
    private fun shownAlong(vararg gates: GateState): List<Boolean> {
        var previous = false
        return gates.map { gate -> showsBeforePicture(gate, previous).also { previous = it } }
    }

    @Test
    fun needsPassword_showsItsFields() {
        val gate = GateState.NeedsPassword(
            5, 99, couldNotOpen = true, reason = PasswordReason.KeyStoreFailed, fingerprintUsable = true,
        )

        assertEquals(
            PasswordScreenModel(PasswordReason.KeyStoreFailed, true, 5, 99, couldNotOpen = true),
            passwordScreenOf(gate),
        )
    }

    @Test
    fun lockedPasswordEntry_isBusyWhileChecking_andShowsACheckFailure() {
        val checking = GateState.Locked(Resume.Ready, password = entry.copy(checking = true))
        val failed = GateState.Locked(Resume.Corrupt, password = entry.copy(checkFailed = true))

        assertEquals(PasswordScreenModel(PasswordReason.Reminder, true, 3, 42, busy = true), passwordScreenOf(checking))
        assertEquals(
            PasswordScreenModel(PasswordReason.Reminder, true, 3, 42, checkFailed = true),
            passwordScreenOf(failed),
        )
    }

    @Test
    fun anUncountedAttempt_showsTheStorageLine_onBothPasswordScreens() {
        val needs = GateState.NeedsPassword(2, 0, couldNotOpen = false, storageFull = true)
        val locked = GateState.Locked(Resume.Ready, password = entry.copy(storageFull = true))

        assertEquals(PasswordScreenModel(PasswordReason.None, false, 2, 0, storageFull = true), passwordScreenOf(needs))
        assertEquals(PasswordScreenModel(PasswordReason.Reminder, true, 3, 42, storageFull = true), passwordScreenOf(locked))
    }

    @Test
    fun lockedPasswordEntry_overARunningOperation_carriesItsOp() {
        val gate = GateState.Locked(Resume.Maintenance(backup), password = entry)

        assertEquals(MaintenanceOp.Backup, passwordScreenOf(gate)?.maintenance)
    }

    @Test
    fun openingViaPassword_isTheBusyPasswordScreen_untilATransientError() {
        val opening = GateState.Opening(
            viaPassword = true, lockPending = false, transientError = false,
            reason = PasswordReason.FingerprintChanged,
        )

        assertEquals(
            PasswordScreenModel(PasswordReason.FingerprintChanged, false, 0, 0, busy = true),
            passwordScreenOf(opening),
        )
        assertNull(passwordScreenOf(opening.copy(transientError = true)))
    }

    @Test
    fun noOtherState_showsThePasswordScreen() {
        val others = listOf(
            GateState.Starting(false), GateState.Locked(Resume.Ready), GateState.Locked(Resume.Open),
            GateState.Opening(viaPassword = false, lockPending = false, transientError = false, viaSlot = true),
            GateState.Ready, backup, GateState.Corrupt, GateState.KeyUnavailable,
        )

        others.forEach { assertNull(it.toString(), passwordScreenOf(it)) }
    }

    @Test
    fun eraseOrigin_followsThePasswordScreenItStartsFrom() {
        assertEquals(MaintenanceOrigin.NeedsPassword, eraseOriginOf(GateState.NeedsPassword(0, 0, false)))
        assertEquals(MaintenanceOrigin.Ready, eraseOriginOf(GateState.Locked(Resume.Ready, password = entry)))
        assertEquals(MaintenanceOrigin.Corrupt, eraseOriginOf(GateState.Locked(Resume.Corrupt, password = entry)))
    }

    @Test
    fun eraseOrigin_isNull_withoutAPasswordScreen_orOverARunningOperation() {
        assertNull(eraseOriginOf(GateState.Locked(Resume.Ready)))
        assertNull(eraseOriginOf(GateState.Locked(Resume.Maintenance(backup), password = entry)))
        assertNull(eraseOriginOf(GateState.Corrupt))
        assertNull(eraseOriginOf(GateState.Opening(viaPassword = true, lockPending = false, transientError = false)))
    }

    @Test
    fun resetOrigin_neverOverCorrupt() {
        assertEquals(MaintenanceOrigin.NeedsPassword, resetOriginOf(GateState.NeedsPassword(0, 0, false)))
        assertEquals(MaintenanceOrigin.Ready, resetOriginOf(GateState.Locked(Resume.Ready, password = entry)))
        assertNull(resetOriginOf(GateState.Locked(Resume.Corrupt, password = entry)))
    }

    @Test
    fun forgotScreen_survivesAFailedErase_andThePasswordScreens() {
        val kept = listOf(
            GateState.NeedsPassword(0, 0, false),
            GateState.Maintenance(MaintenanceOp.Erase, Origin.NeedsPassword),
            GateState.Maintenance(MaintenanceOp.Erase, Origin.Ready),
            GateState.Starting(authenticated = true),
            GateState.Locked(Resume.Ready, password = entry),
            GateState.Locked(Resume.Corrupt, password = entry),
        )

        kept.forEach { assertFalse(it.toString(), it.closesForgotScreen()) }
    }

    @Test
    fun forgotScreen_closesOnEveryStateThatLeavesThePasswordScreens() {
        val closing = listOf(
            GateState.Opening(viaPassword = true, lockPending = false, transientError = false),
            GateState.Ready, GateState.Corrupt, GateState.KeyUnavailable,
            GateState.Locked(Resume.Ready), GateState.Locked(Resume.Maintenance(reset)),
            GateState.Maintenance(MaintenanceOp.KeyChange, Origin.NeedsPassword, resetFrom = entry),
        )

        closing.forEach { assertTrue(it.toString(), it.closesForgotScreen()) }
    }

    /** testing.md I-79: every password screen and lock screen shows the picture, with or without [previous]. */
    @Test
    fun beforePicture_showsOnEveryPasswordAndLockScreen() {
        val resumes = listOf(
            Resume.Open, Resume.Ready, Resume.Maintenance(backup), Resume.Corrupt, Resume.KeyUnavailable,
        )
        val showing = listOf(
            GateState.NeedsPassword(0, 0, couldNotOpen = false),
            GateState.NeedsPassword(4, 99, couldNotOpen = true, reason = PasswordReason.Reminder, storageFull = true),
        ) + resumes.flatMap { listOf(GateState.Locked(it), GateState.Locked(it, password = entry)) }

        for (gate in showing) {
            for (previous in BOTH) assertTrue("$gate, previous=$previous", showsBeforePicture(gate, previous))
        }
    }

    /** I-79: a running fingerprint reset counts as the unlock, and its progress screen shows no picture (DEC-63). */
    @Test
    fun beforePicture_isNotShownOverARunningFingerprintReset() {
        for (previous in BOTH) {
            assertFalse("previous=$previous", showsBeforePicture(GateState.Locked(Resume.Maintenance(reset)), previous))
        }
    }

    /**
     * I-79: the busy password screen shows it; every other opening moment only after a screen that showed it. For
     * `viaReset` that is DEC-118 (6)'s rule too: it shows none in practice because the reset's progress screen, which
     * shows none, comes before it.
     */
    @Test
    fun beforePicture_onTheOpeningMoment_followsThePreviousScreen() {
        val plain = GateState.Opening(viaPassword = false, lockPending = false, transientError = false)
        val viaPassword = plain.copy(viaPassword = true, lockPending = true)
        val viaSlot = plain.copy(viaSlot = true)
        val viaReset = plain.copy(viaReset = true)

        for (previous in BOTH) {
            assertTrue("viaPassword, previous=$previous", showsBeforePicture(viaPassword, previous))
            assertEquals("plain, previous=$previous", previous, showsBeforePicture(plain, previous))
            assertEquals("viaSlot, previous=$previous", previous, showsBeforePicture(viaSlot, previous))
            assertEquals("viaReset, previous=$previous", previous, showsBeforePicture(viaReset, previous))
        }
    }

    /** I-79: the open error never shows it, whatever came before and whichever opening failed. */
    @Test
    fun beforePicture_isNeverShownOnTheOpenError() {
        val errors = listOf(
            GateState.Opening(viaPassword = false, lockPending = false, transientError = true),
            GateState.Opening(viaPassword = true, lockPending = false, transientError = true),
            GateState.Opening(viaPassword = false, lockPending = false, transientError = true, viaSlot = true),
        )

        for (gate in errors) {
            for (previous in BOTH) assertFalse("$gate, previous=$previous", showsBeforePicture(gate, previous))
        }
    }

    /** I-79: never on `Starting`, the content, a progress screen of any origin, or the recovery screens. */
    @Test
    fun beforePicture_isNeverShownOnStartingProgressOrRecoveryScreens() {
        val never = listOf(
            GateState.Starting(authenticated = false), GateState.Starting(authenticated = true), GateState.Ready,
            GateState.Corrupt, GateState.KeyUnavailable, reset,
        ) + Origin.entries.flatMap { origin ->
            listOf(GateState.Maintenance(MaintenanceOp.Restore, origin), GateState.Maintenance(MaintenanceOp.Erase, origin))
        }

        for (gate in never) {
            for (previous in BOTH) assertFalse("$gate, previous=$previous", showsBeforePicture(gate, previous))
        }
    }

    /**
     * I-79 over sequences of gate states, with `previous` carried from screen to screen as `DoroRoot` carries it: the
     * opening moment after a lock or password screen keeps the picture; after `Starting`, a progress screen (a
     * fingerprint reset's included, `viaReset`) or the open error it shows none.
     */
    @Test
    fun beforePicture_onTheOpeningMoment_dependsOnTheScreenBefore() {
        val plain = GateState.Opening(viaPassword = false, lockPending = false, transientError = false)
        val viaReset = plain.copy(viaReset = true)
        val openError = plain.copy(transientError = true)
        val resetFromNeedsPassword = GateState.Maintenance(MaintenanceOp.KeyChange, Origin.NeedsPassword, resetFrom = entry)

        assertEquals(listOf(true, true), shownAlong(GateState.Locked(Resume.Open), plain))
        assertEquals(listOf(true, true), shownAlong(GateState.NeedsPassword(0, 0, false), plain.copy(viaPassword = true)))
        assertEquals(listOf(false, false), shownAlong(GateState.Starting(authenticated = false), plain))
        assertEquals(listOf(false, false), shownAlong(GateState.Locked(Resume.Maintenance(reset)), viaReset))
        assertEquals(listOf(false, false), shownAlong(resetFromNeedsPassword, viaReset))
        assertEquals(listOf(false, false), shownAlong(backup, plain))
        assertEquals(listOf(true, false, false), shownAlong(GateState.Locked(Resume.Open), openError, plain))
    }

    @Test
    fun passwordScreenModel_printsNoSecret() {
        val text = PasswordScreenModel(PasswordReason.None, false, 1, 2).toString()

        assertEquals(
            "PasswordScreenModel(reason=None, fingerprintUsable=false, failures=1, retryAt=2, couldNotOpen=false, " +
                "busy=false, checkFailed=false, maintenance=null, storageFull=false)",
            text,
        )
    }

    private companion object {
        val BOTH = listOf(false, true)
    }
}

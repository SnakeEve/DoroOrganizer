package com.doro.organizer.ui

import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.MainActivity
import com.doro.organizer.testing.GateUi

// Touch mode in the device tests (testing.md I-79). Not in `testing/`, so the benchmark test APK, which compiles only
// `perf/` and `testing/`, is unchanged (DEC-103 (5)).

/**
 * Runs [block] outside touch mode, as a hardware keyboard leaves the window (ui.md § 12.7), then puts the device back
 * into the touch mode it found ([restoringTouchMode]). It first waits until the window of the activity that
 * [onActivity] runs a block with has left touch mode, and fails if it never does.
 *
 * A button takes focus only there: foundation 1.12.1 gives every `clickable`, and so every Material 3 button,
 * `Focusability.SystemDefined`, which cannot take focus while Compose's input mode, which follows the window's touch
 * mode, is `Touch`; `requestFocus()` on such a node then does nothing, without an error. Text fields and
 * `Modifier.focusable()` take focus in either mode.
 */
internal fun ComposeTestRule.outsideTouchMode(onActivity: ((MainActivity) -> Unit) -> Unit, block: () -> Unit) =
    restoringTouchMode(onActivity) {
        InstrumentationRegistry.getInstrumentation().setInTouchMode(false)
        waitUntil("the window leaves touch mode", GateUi.TIMEOUT_MS) { !inTouchModeOn(onActivity) }
        block()
    }

/**
 * Runs [block], which may leave touch mode, then puts the device back into the touch mode it found and waits until the
 * window of the activity that [onActivity] runs a block with is in it again: a restore the system refused fails the
 * test, so a leak into the next ones is never silent (the device keeps the mode [block] left it in, outside touch mode
 * until a touch comes through the system). When [block] fails, a failed restore is added to that failure as
 * suppressed and never replaces it.
 *
 * Touch mode belongs to the device, not to the app: it outlives the test's process (the Orchestrator starts one per
 * test and clears the app's data) and holds for every later test until a touch comes through the system, and outside
 * it focus behaves differently (each new window, for one, gets a default focus). compose-ui-test's touches and keys go
 * straight to the view (`dispatchTouchEvent`, `dispatchKeyEvent`) and never change it; a key sent through the system
 * (`Instrumentation.sendKeyDownUpSync`) does: a navigation key (Tab, an arrow key, Enter) or a typing key leaves it,
 * as on a hardware keyboard. So a test that leaves touch mode restores it in its own body, while its activity's window
 * has focus, never in an `@After` or a rule after `closeActivity`: without `MODIFY_TOUCH_MODE_STATE` the system takes
 * a switch only from the app that owns the focused window or the window the last input went to, and refuses any other
 * without an error.
 */
internal fun ComposeTestRule.restoringTouchMode(onActivity: ((MainActivity) -> Unit) -> Unit, block: () -> Unit) {
    val found = inTouchModeOn(onActivity)
    try {
        block()
    } catch (failure: Throwable) {
        runCatching { restoreTouchMode(found, onActivity) }.exceptionOrNull()?.let { failure.addSuppressed(it) }
        throw failure
    }
    restoreTouchMode(found, onActivity)
}

/** Puts the device into [inTouchMode], then waits until the activity's window shows it. */
private fun ComposeTestRule.restoreTouchMode(inTouchMode: Boolean, onActivity: ((MainActivity) -> Unit) -> Unit) {
    InstrumentationRegistry.getInstrumentation().setInTouchMode(inTouchMode)
    val mode = if (inTouchMode) "back in touch mode" else "back out of touch mode"
    waitUntil("the window is $mode", GateUi.TIMEOUT_MS) { inTouchModeOn(onActivity) == inTouchMode }
}

/** Whether the window of the activity that [onActivity] runs a block with on the main thread is in touch mode. */
private fun inTouchModeOn(onActivity: ((MainActivity) -> Unit) -> Unit): Boolean {
    var inTouchMode = true
    onActivity { inTouchMode = it.window.decorView.isInTouchMode }
    return inTouchMode
}

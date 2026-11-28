package com.doro.organizer.testing

import android.content.res.Configuration
import android.os.Build
import android.view.KeyEvent
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.dp
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.model.AppTheme
import com.doro.organizer.ui.theme.colorSchemeOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule

/**
 * A gate test that also looks at the screen (testing.md § 1, Compose layer): [compose] finds the nodes of the
 * `MainActivity` that [scene] launches, through the test tags of ui.md § 12.8 and literals copied from ui.md § 11.
 */
abstract class GateComposeTest(realProcessLifecycle: Boolean = false, realBiometrics: Boolean = false) :
    GateTest(realProcessLifecycle, realBiometrics) {
    @get:Rule(order = 4)
    val compose = createEmptyComposeRule()

    val ui by lazy { GateUi(compose) }

    /**
     * Waits until [count] prompts in all were shown; the only prompt wait of the gate tests. It advances the Compose
     * clock: under the Compose rule, recomposition and composable effects run only while the test synchronizes, so a
     * prompt that an effect starts (the maintenance status host's `LaunchedEffect`) never starts during a plain wait on
     * the gateway's count. It suspends the test's coroutine meanwhile, off its thread: a prompt that the test's own
     * coroutine starts (`slotPrompt` resumes there after its Keystore step) shows only while that thread is free.
     */
    suspend fun awaitPrompts(count: Int) = withContext(Dispatchers.IO) {
        compose.waitUntil("$count prompts shown", GateScene.TIMEOUT_MS) { scene.gateway.shownCount.value >= count }
    }
}

/** What a gate test asserts on the screen; every wait pumps Compose frames until the node is there. */
class GateUi(private val compose: ComposeTestRule) {
    /** The password screen, and no `NavDisplay` behind it (DEC-66). */
    fun awaitPasswordScreen() {
        awaitTag(PASSWORD_FIELD)
        assertNoShell()
    }

    /** The lock screen: neither the password screen nor `NavDisplay` (DEC-65, DEC-66). */
    fun awaitLockScreen() {
        awaitText(LOCKED_BODY)
        compose.onNodeWithTag(PASSWORD_FIELD).assertDoesNotExist()
        assertNoShell()
    }

    /** The shell with its tabs (ui.md § 2), and no password screen. */
    fun awaitShell() {
        awaitTag(TAB_ALL)
        compose.onNodeWithTag(PASSWORD_FIELD).assertDoesNotExist()
    }

    /** No `NavDisplay`: the shell and its navigation items are not composed (architecture.md § Rendering). */
    fun assertNoShell() {
        compose.waitForIdle()
        compose.onNodeWithTag(TAB_ALL).assertDoesNotExist()
    }

    /** A recovery screen with [title] (ui.md § 10.7): neither the lock screen, a password screen nor content. */
    fun awaitRecoveryScreen(title: String) {
        awaitText(title)
        compose.onNodeWithTag(PASSWORD_FIELD).assertDoesNotExist()
        compose.onNodeWithText(LOCKED_BODY).assertDoesNotExist()
        assertNoShell()
    }

    /** The Forgot password screen (ui.md § 10.3) once its availability answer is in, and no password screen. */
    fun awaitForgotScreen() {
        awaitTag(FORGOT_ERASE)
        compose.onNodeWithTag(PASSWORD_FIELD).assertDoesNotExist()
    }

    /** The password screen's reason line is [text], or absent for null (ui.md § 10.2). */
    fun assertReasonLine(text: String?) {
        if (text == null) {
            compose.onNodeWithTag(REASON).assertDoesNotExist()
        } else {
            compose.onNodeWithTag(REASON).assertTextEquals(text)
        }
    }

    /** Types [password] into the password screen's field and taps "Unlock". */
    fun enterPassword(password: String) {
        compose.onNodeWithTag(PASSWORD_FIELD).performTextInput(password)
        compose.onNodeWithTag(UNLOCK).performClick()
    }

    /**
     * A Back press as the system delivers it: a key event through the window to the `OnBackPressedDispatcher`. While
     * the soft keyboard is shown, the first Back only hides it, so a Back meant for the app follows `closeKeyboard`.
     */
    fun pressBack() {
        InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(KeyEvent.KEYCODE_BACK)
        compose.waitForIdle()
    }

    fun awaitTag(tag: String) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty() }

    fun awaitText(text: String) =
        compose.waitUntil(TIMEOUT_MS) { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }

    /**
     * Waits for a node whose content description is exactly [text]. A node under `clearAndSetSemantics` (an editor link
     * chip, ui.md § 6) keeps no `Text` in the merged tree that [awaitText] searches; its description is its handle.
     */
    fun awaitDescription(text: String) = compose.waitUntil(TIMEOUT_MS) {
        compose.onAllNodesWithContentDescription(text).fetchSemanticsNodes().isNotEmpty()
    }

    /**
     * Taps the node tagged [tag] in a scrolling container once it is scrolled into view and displayed. `performClick`
     * taps the centre of the node's clipped bounds, which are empty for a node wholly outside the visible part of its
     * container, so an unscrolled tap there is lost without an error. Only for a node with a scrolling ancestor:
     * `performScrollTo` fails for any other.
     */
    fun click(tag: String): SemanticsNodeInteraction = click(compose.onNodeWithTag(tag))

    /** Taps [node] as [click] taps a tagged one: scrolled into view and displayed first. */
    fun click(node: SemanticsNodeInteraction): SemanticsNodeInteraction =
        node.performScrollTo().assertIsDisplayed().performClick()

    /** How many nodes of the unmerged tree show [text], or contain it with [substring]. */
    fun countText(text: String, substring: Boolean = false): Int =
        compose.onAllNodes(hasText(text, substring = substring), useUnmergedTree = true).fetchSemanticsNodes().size

    /**
     * Every node with a click action, in every window of the screen (dialogs included), has touch bounds of at
     * least 48 × 48 dp (testing.md I-35, ui.md § 12.4: no exception). [where] names the screen in the failure.
     *
     * The touch bounds are the area a finger gets: Compose pads every clickable's bounds to its minimum touch target
     * (48 dp), so a visible clickable smaller than 48 dp passes and only one that a clipping ancestor cuts below 48 dp
     * fails (Q13; `TouchTargetSweepTest`). Compose reports 0 × 0 for a node wholly outside a clipping ancestor (a
     * partly hidden one keeps 48 dp), and a lazy list composes its partly visible item whole, such as the next month
     * of the M3 range picker. So a node that fails inside a scroll container is scrolled into view and measured again;
     * a node that fails with no scrolling ancestor still fails. That scrolling stays: a tap after the sweep goes
     * through [click], which scrolls its node back into view.
     */
    fun assertEveryClickableHasATouchTarget(where: String) {
        compose.waitForIdle()
        val nodes = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
        assertTrue("$where: no clickable node", nodes.isNotEmpty())
        val small = nodes.filter { it.underTouchTarget() }.mapNotNull { node ->
            val inScroller =
                SemanticsMatcher("id ${node.id}") { it.id == node.id } and hasAnyAncestor(hasScrollAction())
            if (compose.onAllNodes(inScroller).fetchSemanticsNodes().isEmpty()) return@mapNotNull node
            compose.onNode(inScroller).performScrollTo().fetchSemanticsNode().takeIf { it.underTouchTarget() }
        }
        assertTrue("$where: under 48 dp: ${small.map { it.describe() }}", small.isEmpty())
    }

    /** The bounds of the node tagged [tag] in the root's coordinates. */
    fun boundsOf(tag: String, useUnmergedTree: Boolean = false): Rect =
        compose.onNodeWithTag(tag, useUnmergedTree).fetchSemanticsNode().boundsInRoot

    companion object {
        const val TIMEOUT_MS = 10_000L
        const val PASSWORD_FIELD = "gate_password_field"
        const val UNLOCK = "gate_unlock"
        const val TAB_ALL = "tab_All"
        const val REASON = "gate_password_reason"
        const val USE_FINGERPRINT = "gate_use_fingerprint"
        const val USE_PASSWORD = "gate_use_password"
        const val FORGOT = "gate_forgot"
        const val KEK_LINE = "gate_kek_failed_text"
        const val CHECK_FAILED_LINE = "gate_check_failed_text"
        const val SLOT_FAILED_LINE = "gate_slot_failed_text"
        const val FORGOT_RESET = "forgot_reset_fingerprint"
        const val FORGOT_ERASE = "forgot_erase"
        const val MAINTENANCE = "maintenance_overlay"

        // Literals copied from ui.md § 11.12.
        const val REMINDER_LINE = "Your regular password check: enter it so you keep remembering it."
        const val FINGERPRINT_CHANGED_LINE = "The fingerprints on this phone changed, so your password is needed."
        const val KEK_FAILED_TEXT = "This phone's secure storage failed, so your password cannot open the app right " +
            "now. Your fingerprint still can: as soon as fingerprint unlock works again, \"Use fingerprint\" appears " +
            "here. If it does not come back, a backup is the way back: choose \"Forgot password?\", erase all data, " +
            "then restore the backup from Settings."
        const val FINGERPRINT_AVAILABLE = "Fingerprint unlock is available again."
        const val PASSWORD_BODY = "Doro Organizer is protected by a startup password."

        const val KEY_UNAVAILABLE_TITLE = "The database cannot be unlocked"

        /** `gate_locked_body`, ui.md § 11.12. */
        const val LOCKED_BODY = "Doro Organizer is locked."
    }
}

/** The text layout of a `Text` node: its style, its lines and whether it was cut off. */
fun SemanticsNodeInteraction.textLayout(): TextLayoutResult {
    val results = mutableListOf<TextLayoutResult>()
    val action = checkNotNull(fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action)
    check(action(results)) { "no text layout" }
    return results.single()
}

/**
 * The text of this layout is shown whole (testing.md I-35): no line beyond `maxLines` and the height not clipped, no
 * line ellipsized, and no line wider than the node. The layout is the one the node's `GetTextLayoutResult` gives.
 * For a plain `Text(String)` it is laid out again at the node's maximum width and paired with its real size
 * (foundation 1.12.1 `TextStringSimpleNode`): a text that may wrap keeps its real line breaks, but `didOverflowWidth`,
 * and with it `hasVisualOverflow`, is true for every text narrower than its container, so neither is used; a text that
 * may not wrap (`softWrap = false`) and is wider than the node is broken again at that width, so it shows as lines
 * taller than the node (the height check). A `Text(AnnotatedString)` gives its real layout (`TextAnnotatedStringNode`),
 * where such a text is one line wider than the node (the line-width check).
 */
fun TextLayoutResult.assertNotCutOff() {
    assertFalse("cut off: lines beyond maxLines or the height clipped", didOverflowHeight)
    for (line in 0 until lineCount) {
        assertFalse("cut off: line $line ellipsized", isLineEllipsized(line))
        val width = getLineRight(line) - getLineLeft(line)
        // 0.5 px: the line width is a float, the node's width whole pixels.
        assertTrue("cut off: line $line is $width px, the node ${size.width} px", width <= size.width + 0.5f)
    }
}

/**
 * The touch target of a control is at least 48 × 48 dp (testing.md I-35, ui.md § 12.4): its touch bounds, padded by
 * Compose to 48 dp and cut by any clipping ancestor, as [GateUi.assertEveryClickableHasATouchTarget] measures them
 * (Q13).
 */
fun SemanticsNodeInteraction.assertTouchTarget(): SemanticsNodeInteraction {
    val node = fetchSemanticsNode()
    val minimum = with(node.layoutInfo.density) { 48.dp.toPx() }
    val bounds = node.touchBoundsInRoot
    assertTrue("touch target ${bounds.width} x ${bounds.height} px < 48 dp", bounds.width >= minimum && bounds.height >= minimum)
    return this
}

/** Whether this node's touch target is under 48 dp in width or height (0 × 0 when wholly clipped). */
private fun SemanticsNode.underTouchTarget(): Boolean {
    val minimum = with(layoutInfo.density) { 48.dp.toPx() }
    return touchBoundsInRoot.width < minimum || touchBoundsInRoot.height < minimum
}

/** A node as a failure names it: its tag, description or text, and its touch bounds. */
private fun SemanticsNode.describe(): String {
    val name = config.getOrNull(SemanticsProperties.TestTag)
        ?: config.getOrNull(SemanticsProperties.ContentDescription)?.joinToString()
        ?: config.getOrNull(SemanticsProperties.Text)?.joinToString()
    return "$name ${touchBoundsInRoot.width} x ${touchBoundsInRoot.height} px"
}

/** A node with [text] that is a heading: a section or group header, or a dialog title (ui.md § 12.2). */
fun hasHeadingText(text: String): SemanticsMatcher =
    hasText(text) and SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)

/**
 * The top of this node in the root, unclipped: a node scrolled out of a column's view keeps its place, where its
 * `boundsInRoot` would be cut to the view.
 */
fun SemanticsNodeInteraction.unclippedTop(): Float = fetchSemanticsNode().positionInRoot.y

/**
 * The scheme `DoroTheme` shows for [theme] on this phone, in its current light or dark setting, through the production
 * `colorSchemeOf`: Default with the wallpaper scheme on API 31+ (DEC-56), Ark and Doro with their own (DEC-117).
 */
fun themeScheme(theme: AppTheme = AppTheme.Default): ColorScheme {
    val context = InstrumentationRegistry.getInstrumentation().targetContext
    val night = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
    val dark = night == Configuration.UI_MODE_NIGHT_YES
    val dynamic: (() -> ColorScheme)? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        { if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context) }
    } else {
        null
    }
    return colorSchemeOf(theme, dark, dynamic)
}

/** The `error` color of `DoroTheme` in the Default theme on this phone (DEC-56, DEC-117). */
fun themeErrorColor(): Color = themeScheme().error

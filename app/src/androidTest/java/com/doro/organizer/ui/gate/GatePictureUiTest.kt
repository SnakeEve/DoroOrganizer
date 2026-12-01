package com.doro.organizer.ui.gate

import android.graphics.Bitmap
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.data.maintenance.MaintenanceOp
import com.doro.organizer.model.PasswordReason
import com.doro.organizer.pictures.PictureSlotState
import com.doro.organizer.pictures.PictureStatus
import com.doro.organizer.pictures.Pictures
import com.doro.organizer.security.FingerprintAvailability
import com.doro.organizer.session.GateState
import com.doro.organizer.session.Origin
import com.doro.organizer.session.PasswordEntry
import com.doro.organizer.session.Resume
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.themeScheme
import com.doro.organizer.ui.outsideTouchMode
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-79, the before-unlock picture (DEC-118 (6), DEC-66 amended; ui.md § 10.1–§ 10.5) over a scripted gate
 * and a `FakeBackgroundPictures` holding a solid magenta picture: the lock screen, every password screen, the Forgot
 * password screen and the opening moment after a lock screen show it around one opaque `gate_panel` that holds every
 * text, field and button, with the status bar in `background`; `Starting`, the opening moment after a progress or an
 * error screen, the open error, the recovery and the progress screens show no magenta pixel; without a picture no
 * panel exists and the screens look as before; a picture published while the lock screen shows fades in, and one
 * published while a password or the Forgot password screen shows leaves its field or button focused (the button outside
 * touch mode, as a hardware keyboard leaves it: only there does a button take focus).
 */
@RunWith(AndroidJUnit4::class)
class GatePictureUiTest : ScriptedGateComposeTest() {
    private val entry = PasswordEntry(PasswordReason.None, fingerprintUsable = false, failures = 0, retryAt = 0)
    private val backup = GateState.Maintenance(MaintenanceOp.Backup, Origin.Ready)

    @Test
    fun theLockScreen_showsThePicture_aroundItsPanel() {
        scene.pictures.state.value = withPicture()
        scene.launch(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()

        assertPictureAroundThePanel("lock screen")
    }

    @Test
    fun everyPasswordScreen_showsThePicture_aroundItsPanel() {
        scene.pictures.state.value = withPicture()
        scene.launch(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
        ui.awaitPasswordScreen()
        assertPictureAroundThePanel("startup password screen")

        val countdownUntil = scene.time.elapsed + COUNTDOWN_MS
        // Each screen, and a text that only it shows.
        val screens = listOf(
            Triple("reminder", needsPassword(reason = PasswordReason.Reminder), GateUi.REMINDER_LINE),
            Triple(
                "fingerprints changed",
                needsPassword(reason = PasswordReason.FingerprintChanged),
                GateUi.FINGERPRINT_CHANGED_LINE,
            ),
            Triple("key store failed", needsPassword(reason = PasswordReason.KeyStoreFailed), GateUi.KEK_FAILED_TEXT),
            Triple("wrong password", needsPassword(failures = 1), WRONG_PASSWORD),
            Triple("countdown", needsPassword(failures = 5, retryAt = countdownUntil), COUNTDOWN_START),
            Triple(
                "busy",
                GateState.Opening(viaPassword = true, lockPending = false, transientError = false),
                UNLOCKING,
            ),
            Triple(
                "disabled over a running backup",
                GateState.Locked(Resume.Maintenance(backup), password = entry),
                CREATING_BACKUP,
            ),
        )
        for ((name, state, text) in screens) {
            scene.gate.moveTo(state)
            compose.waitUntil("the $name screen", GateUi.TIMEOUT_MS) { ui.countText(text, substring = true) > 0 }
            assertPictureAroundThePanel("password screen, $name")
        }
    }

    @Test
    fun theOpeningMomentAfterALockScreen_showsThePicture_withItsProgressOnAPanel() {
        scene.pictures.state.value = withPicture()
        scene.launch(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()

        scene.gate.moveTo(GateState.Opening(viaPassword = false, lockPending = false, transientError = false))
        ui.awaitDescription(LOADING)

        assertPictureAroundThePanel("opening moment")
        val indicator = compose.onNode(hasContentDescription(LOADING)).fetchSemanticsNode().boundsInRoot
        val panel = ui.boundsOf(PANEL)
        assertEquals("the panel's width", OPENING_PANEL_DP, panel.width / density(), 1f)
        assertEquals("the panel's height", OPENING_PANEL_DP, panel.height / density(), 1f)
        assertEquals("the indicator is centered on the panel", panel.center.x, indicator.center.x, 1f)
        assertEquals("the indicator is centered on the panel", panel.center.y, indicator.center.y, 1f)
    }

    /** ui.md § 10.3: the top bar stays opaque, the content sits on the panel, the picture shows around it. */
    @Test
    fun theForgotPasswordScreen_keepsItsTopBar_andShowsThePicture_aroundItsPanel() {
        scene.lock.fingerprintAvailable = FingerprintAvailability.Available
        scene.pictures.state.value = withPicture()
        scene.launch(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
        ui.awaitPasswordScreen()
        ui.click(GateUi.FORGOT)
        ui.awaitForgotScreen()
        ui.awaitTag(GateUi.FORGOT_RESET)

        val panel = ui.boundsOf(PANEL)
        val title = compose.onNode(hasText(FORGOT_TITLE) and !hasClickAction()).fetchSemanticsNode()
        val back = compose.onNode(hasContentDescription(BACK) and hasClickAction()).fetchSemanticsNode()
        assertTrue("the title lies in the top bar, above the panel", title.boundsInRoot.bottom <= panel.top)
        assertTrue("Back lies in the top bar, above the panel", back.boundsInRoot.bottom <= panel.top)
        val topBar = setOf(title.id, back.id)
        assertContentInsideThePanel("Forgot password screen", panel, except = { it.id in topBar })

        val image = capture()
        val scheme = themeScheme()
        // M3 1.4.0's `TopAppBar` container, which also lies under the status bar.
        val barPixel = image.pixel(image.width - INSET_PX, title.boundsInRoot.center.y)
        assertColor("the top bar", scheme.surface, barPixel)
        assertColor("the status bar over the top bar", scheme.surface, image.pixel(image.width / 2f, statusBarMiddle()))
        assertColor("the panel", scheme.surface, image.pixel(panel.left + INSET_PX, panel.center.y))
        assertColor("beside the panel", MAGENTA, image.pixel(panel.left / 2, panel.center.y))
    }

    /** The red case of SPEC T43: no recovery, error, progress or starting screen shows the picture. */
    @Test
    fun recoveryAndProgressScreens_showNoPicture() {
        scene.pictures.state.value = withPicture()
        // Each screen, and a text that only it shows (none for the blank Starting).
        val screens = listOf(
            Triple("Corrupt", GateState.Corrupt, CORRUPT_TITLE),
            Triple("KeyUnavailable", GateState.KeyUnavailable, GateUi.KEY_UNAVAILABLE_TITLE),
            Triple(
                "the open error",
                GateState.Opening(viaPassword = false, lockPending = false, transientError = true),
                OPEN_ERROR_TITLE,
            ),
            Triple("an erase in progress", GateState.Maintenance(MaintenanceOp.Erase, Origin.NeedsPassword), ERASING),
            Triple("a fingerprint reset in progress", GateState.Locked(Resume.Maintenance(reset())), UPDATING_ENCRYPTION),
            Triple("Starting", GateState.Starting(authenticated = false), null),
        )
        scene.launch(GateState.Locked(Resume.Open))
        for ((name, state, text) in screens) {
            // From a screen that shows the picture, so a picture left behind would still be magenta.
            scene.gate.moveTo(GateState.Locked(Resume.Open))
            ui.awaitLockScreen()
            assertMagentaShown("the lock screen before $name", true)

            scene.gate.moveTo(state)
            if (text != null) ui.awaitText(text) else awaitTextGone(GateUi.LOCKED_BODY)
            assertMagentaShown(name, false)
        }
    }

    /** The plain opening moment shows the picture only right after a lock or password screen (ui.md § 10.5). */
    @Test
    fun theOpeningMomentAfterStartingAProgressOrAnErrorScreen_showsNoPicture() {
        scene.pictures.state.value = withPicture()
        val plain = GateState.Opening(viaPassword = false, lockPending = false, transientError = false)
        scene.launch(plain) // the first gate screen of this activity: the opening after a cold start's Starting
        ui.awaitDescription(LOADING)
        assertMagentaShown("the opening moment at a cold start", false)

        // A composed Starting clears what the lock screen before it left (architecture.md § Rendering).
        scene.gate.moveTo(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()
        assertMagentaShown("the lock screen before Starting", true)
        scene.gate.moveTo(GateState.Starting(authenticated = false))
        awaitTextGone(GateUi.LOCKED_BODY)
        scene.gate.moveTo(plain)
        ui.awaitDescription(LOADING)
        assertMagentaShown("the opening moment after Starting", false)

        scene.gate.moveTo(GateState.Locked(Resume.Maintenance(reset())))
        ui.awaitText(UPDATING_ENCRYPTION)
        scene.gate.moveTo(plain.copy(viaReset = true))
        ui.awaitDescription(LOADING)
        assertMagentaShown("Opening(viaReset) after the reset's progress screen", false)

        scene.gate.moveTo(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()
        scene.gate.moveTo(plain.copy(transientError = true))
        ui.awaitText(OPEN_ERROR_TITLE)
        scene.gate.moveTo(plain)
        ui.awaitDescription(LOADING)
        assertMagentaShown("the opening moment after the open error", false)
    }

    @Test
    fun withoutAPicture_noScreenHasAPanel_andThePixelsAreAsBefore() {
        scene.lock.fingerprintAvailable = FingerprintAvailability.Available
        scene.launch(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()
        val scheme = themeScheme()
        assertAsBefore("lock screen", root = scheme.surface, statusBar = scheme.surface)

        scene.gate.moveTo(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
        ui.awaitPasswordScreen()
        assertAsBefore("password screen", root = scheme.surface, statusBar = scheme.surface)

        ui.click(GateUi.FORGOT)
        ui.awaitForgotScreen()
        // The Scaffold's `background`, and the top bar's `surface` under the status bar.
        assertAsBefore("Forgot password screen", root = scheme.background, statusBar = scheme.surface)

        scene.gate.moveTo(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()
        scene.gate.moveTo(GateState.Opening(viaPassword = false, lockPending = false, transientError = false))
        ui.awaitDescription(LOADING)
        assertAsBefore("opening moment", root = scheme.surface, statusBar = scheme.surface)
    }

    /**
     * ui.md § 10.1: a picture that arrives while its screen shows fades in over 200 ms. The clock is driven by hand: half
     * way through, the margin beside the panel is a blend of `background` and the picture; after the fade, the picture.
     */
    @Test
    fun aPicturePublishedWhileTheLockScreenShows_fadesIn() {
        scene.launch(GateState.Locked(Resume.Open))
        ui.awaitLockScreen()
        assertMagentaShown("before the picture is published", false)
        val background = themeScheme().background

        compose.mainClock.autoAdvance = false
        try {
            scene.pictures.state.value = withPicture()
            compose.waitUntil("the picture is composed", GateUi.TIMEOUT_MS) {
                compose.mainClock.advanceTimeByFrame()
                compose.onAllNodesWithTag(PICTURE).fetchSemanticsNodes().isNotEmpty()
            }
            compose.mainClock.advanceTimeBy(FADE_MS / 2)
            val half = margin()
            assertTrue(
                "half way through the fade: ${half.toArgb().hex()} is neither the background nor the picture",
                !half.near(background) && !half.near(MAGENTA),
            )

            compose.mainClock.advanceTimeBy(FADE_MS)
            assertColor("after the fade", MAGENTA, margin())
        } finally {
            compose.mainClock.autoAdvance = true
        }
        assertPictureAroundThePanel("lock screen after the fade")
    }

    /**
     * Like a password field, a focused button of the Forgot password screen keeps its focus when the picture arrives:
     * its content moves onto the panel without being rebuilt. A button takes focus only outside touch mode, as with a
     * hardware keyboard (ui.md § 12.7), so the check runs there ([outsideTouchMode]), which restores the touch mode
     * afterwards and checks that the restore took effect.
     */
    @Test
    fun aPicturePublishedWhileTheForgotPasswordScreenShows_keepsTheButtonsFocus() {
        scene.lock.fingerprintAvailable = FingerprintAvailability.Available
        scene.launch(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
        ui.awaitPasswordScreen()
        ui.click(GateUi.FORGOT)
        ui.awaitForgotScreen()
        ui.awaitTag(GateUi.FORGOT_RESET)
        compose.outsideTouchMode(scene::onActivity) {
            val reset = compose.onNodeWithTag(GateUi.FORGOT_RESET)
            reset.requestFocus()
            reset.assertIsFocused()

            scene.pictures.state.value = withPicture()
            ui.awaitTag(PANEL)

            reset.assertIsFocused()
        }
    }

    /**
     * A picture that arrives while a password screen shows (the decode after a lock races the screen) puts the same
     * field on the panel: it keeps its focus and its text.
     */
    @Test
    fun aPicturePublishedWhileAPasswordScreenShows_keepsTheFieldsFocusAndText() {
        scene.launch(GateState.Locked(Resume.Ready, password = entry))
        ui.awaitPasswordScreen()
        val field = compose.onNodeWithTag(GateUi.PASSWORD_FIELD)
        field.performTextInput(TYPED)
        field.assertIsFocused()

        scene.pictures.state.value = withPicture()
        ui.awaitTag(PANEL)

        field.assertIsFocused()
        val text = field.fetchSemanticsNode().config[SemanticsProperties.EditableText]
        assertEquals("the field's text length (shown masked)", TYPED.length, text.length)
        assertPictureAroundThePanel("password screen after the picture arrived")
    }

    private fun needsPassword(
        reason: PasswordReason = PasswordReason.None,
        failures: Int = 0,
        retryAt: Long = 0,
    ) = GateState.NeedsPassword(failures, retryAt, couldNotOpen = false, reason = reason)

    private fun reset() = GateState.Maintenance(MaintenanceOp.KeyChange, Origin.Ready, resetFrom = entry)

    /**
     * The picture shows around `gate_panel`: magenta beside the panel, the panel in `surface` and the status bar in
     * `background`, and every text, field, button and the logo lie inside the panel.
     */
    private fun assertPictureAroundThePanel(where: String) {
        ui.awaitTag(PANEL)
        val panel = ui.boundsOf(PANEL)
        assertContentInsideThePanel(where, panel, except = { false })
        val image = capture()
        val scheme = themeScheme()
        assertColor("$where: beside the panel", MAGENTA, image.pixel(panel.left / 2, panel.center.y))
        assertColor("$where: the panel", scheme.surface, image.pixel(panel.left + INSET_PX, panel.center.y))
        assertColor("$where: the status bar", scheme.background, image.pixel(image.width / 2f, statusBarMiddle()))
    }

    /** Every node with a text, a field, a description or a click action, and the logo, lies inside [panel]. */
    private fun assertContentInsideThePanel(where: String, panel: Rect, except: (SemanticsNode) -> Boolean) {
        val content = SemanticsMatcher.keyIsDefined(SemanticsProperties.Text) or
            SemanticsMatcher.keyIsDefined(SemanticsProperties.EditableText) or
            SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription) or
            hasClickAction() or hasTestTag(LOGO)
        val nodes = compose.onAllNodes(content).fetchSemanticsNodes()
            .filter { it.boundsInRoot.width > 0f && it.boundsInRoot.height > 0f && !except(it) }
        assertTrue("$where: no content", nodes.isNotEmpty())
        val outside = nodes.filterNot { panel.inflate(EDGE_PX).contains(it.boundsInRoot) }
        assertTrue("$where: outside the panel $panel: ${outside.map { it.boundsInRoot }}", outside.isEmpty())
    }

    /** No panel and no picture; the screen's [root] color in its left margin, and [statusBar] under the status bar. */
    private fun assertAsBefore(where: String, root: Color, statusBar: Color) {
        compose.waitForIdle()
        assertEquals("$where: panels", 0, compose.onAllNodesWithTag(PANEL).fetchSemanticsNodes().size)
        assertEquals("$where: pictures", 0, compose.onAllNodesWithTag(PICTURE).fetchSemanticsNodes().size)
        val image = capture()
        assertColor("$where: the left margin", root, image.pixel(INSET_PX, image.height / 2f))
        assertColor("$where: the status bar", statusBar, image.pixel(image.width / 2f, statusBarMiddle()))
    }

    private fun assertMagentaShown(where: String, shown: Boolean) {
        compose.waitForIdle()
        assertEquals("$where: magenta pixels shown", shown, capture().hasMagenta())
    }

    private fun capture(): ImageBitmap = compose.onRoot().captureToImage()

    /** A pixel of the left margin, beside any panel, half way down the screen. */
    private fun margin(): Color = capture().let { it.pixel(INSET_PX, it.height / 2f) }

    /** The vertical middle of the status bar, in the root's pixels. */
    private fun statusBarMiddle(): Float {
        var top = 0
        scene.onActivity { activity ->
            val insets = checkNotNull(ViewCompat.getRootWindowInsets(activity.window.decorView))
            top = insets.getInsets(WindowInsetsCompat.Type.statusBars()).top
        }
        assertTrue("the status bar has a height", top > 0)
        return top / 2f
    }

    private fun density(): Float {
        var density = 0f
        scene.onActivity { density = it.resources.displayMetrics.density }
        return density
    }

    private fun awaitTextGone(text: String) =
        compose.waitUntil("\"$text\" gone", GateUi.TIMEOUT_MS) { ui.countText(text) == 0 }

    private companion object {
        const val PANEL = "gate_panel"
        const val PICTURE = "gate_picture"
        const val LOGO = "gate_logo"
        const val BITMAP_SIDE = 16
        const val INSET_PX = 4f
        const val EDGE_PX = 1f
        const val COUNTDOWN_MS = 60_000L
        const val OPENING_PANEL_DP = 96f
        const val TYPED = "secret"

        /** The fade of ui.md § 10.1. */
        const val FADE_MS = 200L

        val MAGENTA = Color(0xFFFF00FF)

        // Literals copied from ui.md § 11.
        const val LOADING = "Loading"
        const val BACK = "Back"
        const val FORGOT_TITLE = "Forgot password?"
        const val WRONG_PASSWORD = "Wrong password."
        const val COUNTDOWN_START = "Too many attempts. Try again in"
        const val UNLOCKING = "Unlocking…"
        const val CREATING_BACKUP = "Creating backup…"
        const val ERASING = "Erasing all data…"
        const val UPDATING_ENCRYPTION = "Updating encryption…"
        const val CORRUPT_TITLE = "The database is damaged"
        const val OPEN_ERROR_TITLE = "The database could not be opened"

        /** A solid magenta before-unlock picture: no theme color comes near it. */
        fun withPicture(): Pictures {
            val magenta = Bitmap.createBitmap(BITMAP_SIDE, BITMAP_SIDE, Bitmap.Config.ARGB_8888)
            magenta.eraseColor(android.graphics.Color.MAGENTA)
            val none = PictureSlotState(PictureStatus.None, bitmap = null)
            return Pictures(PictureSlotState(PictureStatus.Chosen, magenta), none, busySlot = null)
        }

        fun Rect.contains(other: Rect): Boolean =
            other.left >= left && other.top >= top && other.right <= right && other.bottom <= bottom

        fun ImageBitmap.pixel(x: Float, y: Float): Color {
            val buffer = IntArray(1)
            readPixels(buffer, startX = x.roundToInt(), startY = y.roundToInt(), width = 1, height = 1)
            return Color(buffer[0])
        }

        /** Whether any pixel is magenta, within the rounding of a captured pixel. */
        fun ImageBitmap.hasMagenta(): Boolean {
            val pixels = IntArray(width * height)
            readPixels(pixels)
            return pixels.any { argb ->
                argb shr 16 and 0xFF >= 0xFE && argb shr 8 and 0xFF <= 0x01 && argb and 0xFF >= 0xFE
            }
        }

        /** Equal within 1 of 255 per channel, the rounding of a captured pixel. */
        fun Color.near(other: Color): Boolean = listOf(red to other.red, green to other.green, blue to other.blue)
            .all { (a, b) -> abs(a - b) * 255 <= 1.001f }

        fun assertColor(what: String, expected: Color, actual: Color) =
            assertTrue("$what: expected ${expected.toArgb().hex()}, was ${actual.toArgb().hex()}", actual.near(expected))

        fun Int.hex(): String = "#%08X".format(this)
    }
}

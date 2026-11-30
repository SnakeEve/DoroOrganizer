package com.doro.organizer.ui.notes

import android.content.res.Configuration
import android.graphics.Bitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.doro.organizer.model.AppTheme
import com.doro.organizer.model.Perspective
import com.doro.organizer.pictures.PictureSlotState
import com.doro.organizer.pictures.PictureStatus
import com.doro.organizer.pictures.Pictures
import com.doro.organizer.testing.FakeBackgroundPictures
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.pickerRowTag
import com.doro.organizer.testing.themeScheme
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-78 (a), the after-unlock picture behind the tab roots (DEC-118 (7), ui.md § 3.1, § 3.7): with a solid
 * black picture in [pictures] and Doro stored, the pixels of unselected rows and of empty list space are Doro's
 * `background` veiled at 0.88 (light) or 0.85 (dark) over black, in every tab root and in the picker body; a selected
 * row keeps `secondaryContainer` and the top bar its own `surface`. Removing the picture brings back the plain
 * colors; a theme change re-veils on the same activity; the editor, Settings and a full-screen picker show no
 * picture; the picture has no semantics beyond its tag, and rows keep their labels.
 */
@RunWith(AndroidJUnit4::class)
class ListPictureUiTest : ListComposeTest() {
    private val pictures = FakeBackgroundPictures(withPicture())

    init {
        scene.backgroundPictures = pictures
    }

    @Test
    fun everyTabRoot_veilsThePicture_behindTransparentRows_andKeepsSelectedRowsAndTheTopBarOpaque() {
        val ids = plantAndStart()
        val doro = themeScheme(AppTheme.Doro)
        val veiled = veiledBlack(doro)

        awaitRow(ids.orphan)
        assertVeiled("All", veiled, ids.orphan)
        assertColor("All's top bar", doro.surface, topBarPixel())
        longPress(ids.orphan)
        assertColor("a selected row", doro.secondaryContainer, rowPixel(ids.orphan))
        ui.pressBack()
        awaitNoSelection()

        openTab(Perspective.Individual)
        awaitPickerBody(ids.person)
        assertColor("People's picker body: a row", veiled, rowPixel(pickerRowTag(ids.person)))
        assertColor("People's picker body: empty space", veiled, pixelBelow(pickerRowTag(ids.person)))
        compose.onNodeWithTag(pickerRowTag(ids.person)).performClick()
        awaitRow(ids.withPerson)
        assertVeiled("People with Alice shown", veiled, ids.withPerson)

        openTab(Perspective.Project)
        awaitPickerBody(ids.project)
        assertColor("Projects' picker body: a row", veiled, rowPixel(pickerRowTag(ids.project)))
        assertColor("Projects' picker body: empty space", veiled, pixelBelow(pickerRowTag(ids.project)))
        compose.onNodeWithTag(pickerRowTag(ids.project)).performClick()
        awaitRow(ids.withProject)
        assertVeiled("Projects with Atlas shown", veiled, ids.withProject)

        openTab(Perspective.Date)
        awaitRow(ids.dated)
        assertVeiled("Calendar", veiled, ids.dated)

        openTab(Perspective.Orphan)
        awaitRow(ids.orphan)
        assertVeiled("Orphans", veiled, ids.orphan)
    }

    @Test
    fun removingThePicture_bringsBackThePlainColors_afterItsCrossfade() {
        val ids = plantAndStart()
        val doro = themeScheme(AppTheme.Doro)
        awaitRow(ids.orphan)
        assertVeiled("with the picture", veiledBlack(doro), ids.orphan)

        pictures.state.value = Pictures(NONE, NONE, busySlot = null)

        compose.waitUntil("the plain colors are back", GateUi.TIMEOUT_MS) {
            rowPixel(ids.orphan).near(doro.surface) && emptyListPixel().near(doro.background)
        }
        assertEquals(0, compose.onAllNodesWithTag(LIST_PICTURE, useUnmergedTree = true).fetchSemanticsNodes().size)
    }

    @Test
    fun aThemeChange_reveilsOnTheSameActivity() {
        val ids = plantAndStart()
        awaitRow(ids.orphan)
        assertVeiled("in Doro", veiledBlack(themeScheme(AppTheme.Doro)), ids.orphan)
        var before: Any? = null
        scene.onActivity { before = it }

        runBlocking { scene.settings.setTheme(AppTheme.Ark) }

        val ark = veiledBlack(themeScheme(AppTheme.Ark))
        compose.waitUntil("the list is veiled in Ark", GateUi.TIMEOUT_MS) {
            rowPixel(ids.orphan).near(ark) && emptyListPixel().near(ark)
        }
        scene.onActivity { assertTrue("the theme changed on another activity", it === before) }
    }

    @Test
    fun theEditorSettingsAndAFullScreenPicker_showNoPicture() {
        val ids = plantAndStart()
        awaitRow(ids.orphan)
        assertPictureShown(true)

        compose.onNodeWithTag(rowTag(ids.orphan)).performClick()
        ui.awaitTag(EDITOR_CONTENT)
        assertPictureShown(false)
        compose.onNodeWithContentDescription(BACK).performClick()
        awaitRow(ids.orphan)

        compose.onNodeWithTag(SETTINGS_ACTION).performClick()
        ui.awaitTag(SETTINGS_LIST)
        assertPictureShown(false)
        compose.onNodeWithContentDescription(BACK).performClick()
        awaitRow(ids.orphan)

        compose.onNodeWithTag(PERSON_CHIP).performClick()
        ui.awaitTag(pickerRowTag(ids.person))
        assertPictureShown(false)
    }

    @Test
    fun thePicture_hasNoTextOrDescription_andRowsKeepTheirLabels() {
        val ids = plantAndStart()
        awaitRow(ids.orphan)
        val withPicture = rowDescription(ids.orphan)
        val node = compose.onNodeWithTag(LIST_PICTURE, useUnmergedTree = true).fetchSemanticsNode()
        assertNull("the picture's text", node.config.getOrNull(SemanticsProperties.Text))
        assertNull("the picture's description", node.config.getOrNull(SemanticsProperties.ContentDescription))

        pictures.state.value = Pictures(NONE, NONE, busySlot = null)
        compose.waitUntil(GateUi.TIMEOUT_MS) {
            compose.onAllNodesWithTag(LIST_PICTURE, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()
        }
        assertEquals("the row's label with and without the picture", rowDescription(ids.orphan), withPicture)
    }

    private fun plantAndStart(): Planted {
        lateinit var planted: Planted
        startWith(settings = { setTheme(AppTheme.Doro) }) {
            val person = person("Alice", now)
            val project = project("Atlas", now)
            val withPerson = note(content = "Call Alice", createdAt = now).also { linkPerson(it, person) }
            val withProject = note(content = "Atlas plan", createdAt = now + 1).also { linkProject(it, project) }
            val dated = note(content = "Today's note", createdAt = now + 2, date = today).also { linkPerson(it, person) }
            val orphan = note(content = "Loose idea", createdAt = now + 3)
            planted = Planted(person, project, withPerson, withProject, dated, orphan)
        }
        return planted
    }

    /** An unselected [row] of the list and the list's empty space at its bottom left show the veil. */
    private fun assertVeiled(where: String, veiled: Color, row: Long) {
        assertColor("$where: an unselected row", veiled, rowPixel(row))
        assertColor("$where: empty list space", veiled, emptyListPixel())
    }

    private fun assertPictureShown(shown: Boolean) {
        compose.waitForIdle()
        val nodes = compose.onAllNodesWithTag(LIST_PICTURE, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("the list picture is shown", shown, nodes.isNotEmpty())
    }

    /** A pixel of [row]'s container: inside its top-right corner, where a row has only its padding. */
    private fun rowPixel(row: Long): Color = rowPixel(rowTag(row))

    private fun rowPixel(tag: String): Color = bounds(tag).let { pixel(it.right - INSET_PX, it.top + INSET_PX) }

    /** A pixel just below the node tagged [tag], at its left: the empty space under the picker body's last row. */
    private fun pixelBelow(tag: String): Color = bounds(tag).let { pixel(it.left + INSET_PX, it.bottom + INSET_PX) }

    /** A pixel at the list's bottom left: below its few rows, in the create button's clearance, beside the button. */
    private fun emptyListPixel(): Color = bounds(NOTE_LIST).let { pixel(it.left + INSET_PX, it.bottom - INSET_PX) }

    /** A pixel of the top bar: at its left edge, level with the Settings action. */
    private fun topBarPixel(): Color = bounds(SETTINGS_ACTION).let { pixel(INSET_PX, it.center.y) }

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun pixel(x: Float, y: Float): Color {
        val pixels = compose.onRoot().captureToImage().toPixelMap()
        return pixels[x.roundToInt(), y.roundToInt()]
    }

    private class Planted(
        val person: Long,
        val project: Long,
        val withPerson: Long,
        val withProject: Long,
        val dated: Long,
        val orphan: Long,
    )

    private companion object {
        const val LIST_PICTURE = "list_picture"
        const val SETTINGS_ACTION = "action_settings"
        const val SETTINGS_LIST = "settings_list"
        const val PERSON_CHIP = "chip_Person"
        const val EDITOR_CONTENT = "editor_content"
        const val INSET_PX = 4f
        const val BITMAP_SIDE = 16

        // Literals copied from ui.md § 11.
        const val BACK = "Back"

        val NONE = PictureSlotState(PictureStatus.None, bitmap = null)

        /** A solid black after-unlock picture: over black, the veil is its own color scaled by its alpha. */
        fun withPicture(): Pictures {
            val black = Bitmap.createBitmap(BITMAP_SIDE, BITMAP_SIDE, Bitmap.Config.ARGB_8888)
            black.eraseColor(android.graphics.Color.BLACK)
            return Pictures(NONE, PictureSlotState(PictureStatus.Chosen, black), busySlot = null)
        }

        /**
         * [scheme]'s `background` at the floor veil over black, per channel: round(0.88 × channel) in light mode and
         * round(0.85 × channel) in dark mode, the literals of testing.md I-78 (a).
         */
        fun veiledBlack(scheme: ColorScheme): Color {
            val alpha = if (darkMode()) 0.85f else 0.88f
            val argb = scheme.background.toArgb()
            fun channel(shift: Int) = (alpha * (argb shr shift and 0xFF)).roundToInt()
            return Color(channel(16), channel(8), channel(0))
        }

        /** The phone's night mode, which `DoroTheme` follows. */
        fun darkMode(): Boolean {
            val configuration = InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration
            return configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        }

        /** Equal within 1 of 255 per channel, the rounding of a captured pixel. */
        fun Color.near(other: Color): Boolean = listOf(red to other.red, green to other.green, blue to other.blue)
            .all { (a, b) -> abs(a - b) * 255 <= 1.001f }

        fun assertColor(what: String, expected: Color, actual: Color) =
            assertTrue("$what: expected $expected, was $actual", actual.near(expected))
    }
}

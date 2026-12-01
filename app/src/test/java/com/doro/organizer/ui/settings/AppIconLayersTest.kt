package com.doro.organizer.ui.settings

import com.doro.organizer.R
import com.doro.organizer.architecture.SourceTree
import com.doro.organizer.model.AppIcon
import com.doro.organizer.ui.theme.ResXml
import com.doro.organizer.ui.theme.android
import com.doro.organizer.ui.theme.elements
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * testing.md I-82, the preview layers (ui.md § 8.20, DEC-119 (6)): `appIconLayers` names the background and foreground
 * of each icon's adaptive icon, so the preview in Settings cannot drift from the launcher icon.
 */
class AppIconLayersTest {
    private val anydpi = SourceTree.srcRoot.resolve("main/res/mipmap-anydpi")

    @Test
    fun eachIcon_previewsTheLayersOfItsAdaptiveIcon() {
        val files = mapOf(AppIcon.Default to "ic_launcher.xml", AppIcon.Doro to "ic_launcher_doro.xml")
        assertEquals("every icon has its file", AppIcon.entries.toSet(), files.keys)
        for ((icon, file) in files) {
            val layers = ResXml.parse(anydpi.resolve(file)).elements()
                .associate { it.tagName to it.android("drawable") }
            assertEquals(
                "$icon: $file",
                idOf(checkNotNull(layers["background"])) to idOf(checkNotNull(layers["foreground"])),
                appIconLayers(icon),
            )
        }
    }

    /** The id of a reference such as `@color/ic_launcher_background`, from the app's `R` class. */
    private fun idOf(reference: String): Int {
        val (type, name) = reference.removePrefix("@").split('/')
        return Class.forName("${R::class.java.name}$$type").getField(name).getInt(null)
    }
}

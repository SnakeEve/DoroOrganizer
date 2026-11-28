package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.toArgb
import com.doro.organizer.architecture.SourceTree
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import org.w3c.dom.Node

/**
 * testing.md I-74, the theme resources match the schemes (DEC-117 (5), ui.md § 13.6): the window and splash colors,
 * the two splash icons, the two splash styles and the manifest's launch theme, read from the XML sources. So the
 * splash, the window and the Kotlin schemes cannot drift apart.
 */
class ThemeResourcesTest {
    private val res = SourceTree.srcRoot.resolve("main/res")

    @Test
    fun theThemeColors_areTheSchemeRoles_inBothQualifiers() {
        val expected = mapOf(
            "values" to roles(lightColorScheme(), ArkLight, DoroLight),
            "values-night" to roles(darkColorScheme(), ArkDark, DoroDark),
        )
        val mismatches = expected.flatMap { (qualifier, roles) ->
            val colors = colors(res.resolve("$qualifier/colors.xml"))
            roles.mapNotNull { (name, argb) ->
                val actual = colors[name]
                "$name ($qualifier): expected ${hex(argb)}, was $actual".takeIf { actual?.let(::argbOf) != argb }
            }
        }
        assertTrue(mismatches.joinToString("\n"), mismatches.isEmpty())
    }

    @Test
    fun theSplashIcons_areTheLauncherForeground_inTheThemesPrimary() {
        val foreground = parse(res.resolve("drawable/ic_launcher_foreground.xml"))
        for (theme in listOf("ark", "doro")) {
            val icon = parse(res.resolve("drawable/ic_splash_$theme.xml"))
            val paths = icon.elements().filter { it.tagName == "path" }
            assertEquals("ic_splash_$theme: paths", 1, paths.size)
            assertEquals("ic_splash_$theme: fill", "@color/${theme}_primary", paths.single().android("fillColor"))
            assertEquals("ic_splash_$theme: all but the fill", shape(foreground), shape(icon))
        }
    }

    /**
     * A qualified twin of a starting style would override it unseen: the platform resolves the persisted splash name
     * under the device's configuration at a later start (DEC-117 (5)). So each is defined once, in `values`.
     */
    @Test
    fun theSplashStyles_extendTheLaunchTheme_withTheirBackgroundAndIcon() {
        val styles = styles()
        for (name in listOf(STARTING, "$STARTING.Ark", "$STARTING.Doro")) {
            val qualifiers = styles.filter { (_, style) -> style.getAttribute("name") == name }.map { it.first }
            assertEquals("$name: the qualifiers that define it", listOf("values"), qualifiers)
        }
        for (theme in listOf("Ark", "Doro")) {
            val name = "$STARTING.$theme"
            val style = styles.single { (_, style) -> style.getAttribute("name") == name }.second
            val items = style.elements().drop(1).map { it.getAttribute("name") to it.textContent }
            val prefix = theme.lowercase()
            assertEquals("$name (values): parent", STARTING, style.getAttribute("parent"))
            assertEquals(
                "$name (values): items",
                listOf(
                    "windowSplashScreenAnimatedIcon" to "@drawable/ic_splash_$prefix",
                    "windowSplashScreenBackground" to "@color/${prefix}_background",
                ),
                items.sortedBy { it.first },
            )
        }
    }

    @Test
    fun mainActivity_launchesInTheManifestsStartingTheme() {
        val activity = parse(SourceTree.srcRoot.resolve("main/AndroidManifest.xml")).elements()
            .single { it.tagName == "activity" && it.android("name") == ".MainActivity" }
        assertEquals("MainActivity theme", "@style/$STARTING", activity.android("theme"))
    }

    /** Every `<style>` in every XML file of every `values*` directory, with its directory's name (the qualifier). */
    private fun styles(): List<Pair<String, Element>> =
        res.listFiles { file -> file.isDirectory && file.name.startsWith("values") }.orEmpty().sortedBy { it.name }
            .flatMap { dir ->
                dir.listFiles { file -> file.extension == "xml" }.orEmpty().sortedBy { it.name }.flatMap { file ->
                    parse(file).elements().filter { it.tagName == "style" }.map { dir.name to it }
                }
            }

    private fun roles(baseline: ColorScheme, ark: ColorScheme, doro: ColorScheme): Map<String, Int> = mapOf(
        "window_background" to baseline.background.toArgb(),
        "ark_background" to ark.background.toArgb(),
        "ark_primary" to ark.primary.toArgb(),
        "doro_background" to doro.background.toArgb(),
        "doro_primary" to doro.primary.toArgb(),
    )

    private fun colors(file: File): Map<String, String> =
        parse(file).elements().filter { it.tagName == "color" }.associate { it.getAttribute("name") to it.textContent }

    /** `#RRGGBB` or `#AARRGGBB`; anything else (a reference, a typo) is null, so it can never match. */
    private fun argbOf(value: String): Int? {
        val digits = value.removePrefix("#").takeIf { value.startsWith("#") } ?: return null
        val parsed = digits.toLongOrNull(16) ?: return null
        return when (digits.length) {
            6 -> (0xFF000000 or parsed).toInt()
            8 -> parsed.toInt()
            else -> null
        }
    }

    private fun hex(argb: Int) = "#%08X".format(argb)

    /** Every element in document order with its attributes, `android:fillColor` left out; comments and text ignored. */
    private fun shape(root: Element): List<String> = root.elements().map { element ->
        val attributes = (0 until element.attributes.length).map { element.attributes.item(it) }
            .filterNot { it.namespaceURI == ANDROID && it.localName == "fillColor" }
            .map { "${it.nodeName}=${it.nodeValue}" }
            .sorted()
        "${element.tagName} $attributes"
    }

    private fun parse(file: File): Element = DocumentBuilderFactory.newInstance()
        .apply { isNamespaceAware = true }
        .newDocumentBuilder()
        .parse(file)
        .documentElement

    /** This element and every element below it, in document order. */
    private fun Element.elements(): List<Element> {
        val children = (0 until childNodes.length).map { childNodes.item(it) }
            .filter { it.nodeType == Node.ELEMENT_NODE }
            .map { it as Element }
        return listOf(this) + children.flatMap { it.elements() }
    }

    private fun Element.android(name: String): String? = getAttributeNodeNS(ANDROID, name)?.value

    private companion object {
        const val ANDROID = "http://schemas.android.com/apk/res/android"
        const val STARTING = "Theme.Doro.Starting"
    }
}

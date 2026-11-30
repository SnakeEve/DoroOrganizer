package com.doro.organizer.ui.theme

import com.doro.organizer.architecture.SourceTree
import java.awt.image.BufferedImage
import java.io.File
import java.security.MessageDigest
import javax.imageio.ImageIO
import kotlin.math.abs
import kotlin.math.roundToInt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testing.md I-80, the Doro icon art (DEC-119 (7), SPEC T44): the adaptive icon's XML and background color, and the
 * layers that `dev/icons/make_doro_icon.py` cut from `docs/images/doro.png`, checked against that picture. The crop
 * oracle maps named source points of the picture onto the xxxhdpi layer, so the crop's notation in the docs and the
 * art cannot drift apart.
 */
class DoroIconArtTest {
    private val res = SourceTree.srcRoot.resolve("main/res")

    @Test
    fun thePicture_isTheOneTheCropWasMeasuredOn() {
        val picture = SourceTree.srcRoot.parentFile.parentFile.resolve("docs/images/doro.png")
        val digest = MessageDigest.getInstance("SHA-256").digest(picture.readBytes())
        assertEquals(PICTURE_SHA256, digest.joinToString("") { "%02x".format(it) })
    }

    @Test
    fun theIcon_andItsRoundTwin_areTheSameAdaptiveIcon_ofTheThreeDoroLayers() {
        val icon = ResXml.parse(res.resolve("mipmap-anydpi/ic_launcher_doro.xml"))
        val round = ResXml.parse(res.resolve("mipmap-anydpi/ic_launcher_doro_round.xml"))
        assertEquals("ic_launcher_doro_round", ResXml.structure(icon), ResXml.structure(round))
        // The whole structure, so an extra attribute (an android:inset would move the measured crop) fails too.
        assertEquals(
            listOf(
                "adaptive-icon [xmlns:android=${ResXml.ANDROID}]",
                "background [android:drawable=@color/ic_launcher_doro_background]",
                "foreground [android:drawable=@mipmap/ic_launcher_doro_foreground]",
                "monochrome [android:drawable=@mipmap/ic_launcher_doro_monochrome]",
            ),
            ResXml.structure(icon),
        )
    }

    @Test
    fun theBackground_isWhite_inValuesOnly() {
        val definedIn = res.listFiles { file -> file.isDirectory && file.name.startsWith("values") }.orEmpty()
            .sortedBy { it.name }
            .filter { dir ->
                dir.listFiles { file -> file.extension == "xml" }.orEmpty().any(::definesBackground)
            }
            .map { it.name }
        assertEquals("the qualifiers that define it", listOf("values"), definedIn)
        assertEquals("#FFFFFF", ResXml.colors(res.resolve("values/colors.xml"))[BACKGROUND])
    }

    @Test
    fun everyLayer_isA108DpSquareWithAlpha_andEachForegroundIsOpaqueOverTheVisible72Dp() {
        for ((density, size) in DENSITIES) {
            for (name in listOf(FOREGROUND, MONOCHROME)) {
                val image = layer(density, name)
                assertEquals("$density $name: size", size to size, image.width to image.height)
                assertTrue("$density $name: no alpha channel", image.colorModel.hasAlpha())
            }
            val foreground = layer(density, FOREGROUND)
            val visible = size / 6 until size - size / 6
            val translucent = visible.flatMap { y -> visible.map { x -> x to y } }
                .filter { (x, y) -> alpha(foreground.getRGB(x, y)) != 255 }
            assertTrue("$density foreground: translucent inside the visible 72 dp at $translucent", translucent.isEmpty())
        }
    }

    @Test
    fun everyMonochromeLayer_isBlack() {
        for (density in DENSITIES.keys) {
            val image = layer(density, MONOCHROME)
            val colored = (0 until image.height).flatMap { y -> (0 until image.width).map { x -> x to y } }
                .filter { (x, y) -> image.getRGB(x, y) and 0xFFFFFF != 0 }
            assertTrue("$density monochrome: not black at ${colored.take(5)}", colored.isEmpty())
        }
    }

    @Test
    fun theCrop_putsThePicturesFeaturesWhereTheDocsSay() {
        val foreground = layer("xxxhdpi", FOREGROUND)
        val monochrome = layer("xxxhdpi", MONOCHROME)
        fun at(source: Pair<Int, Int>, expected: Pair<Int, Int>): Pair<Int, Int> {
            val mapped = toLayer(source)
            assertEquals("source $source on the 432 px layer", expected, mapped)
            return mapped
        }
        for ((source, px) in listOf((470 to 199) to (285 to 123), (149 to 250) to (120 to 149))) {
            val rgb = channels(foreground, at(source, px))
            val hair = listOf(253, 178, 209)
            assertTrue("hair $source: $rgb", rgb.zip(hair).all { (actual, wanted) -> abs(actual - wanted) <= 12 })
        }
        channels(foreground, at(330 to 469, 213 to 262)).let { rgb ->
            assertTrue("white paper: $rgb", rgb.all { it >= 250 })
        }
        for ((source, px) in listOf((151 to 316) to (121 to 183), (486 to 396) to (293 to 224))) {
            val point = at(source, px)
            val rgb = channels(foreground, point)
            assertTrue("ink $source: $rgb", rgb.all { it <= 40 })
            val ink = alpha(monochrome.getRGB(point.first, point.second))
            assertTrue("ink $source: monochrome alpha $ink", ink >= 250)
        }
        for ((source, px) in listOf((215 to 382) to (154 to 217), (480 to 440) to (290 to 247))) {
            val point = at(source, px)
            val (r, g, b) = channels(foreground, point)
            assertTrue("iris $source: ($r, $g, $b)", b >= r + 20 && b >= g + 40)
            assertEquals("iris $source: monochrome alpha", 0, alpha(monochrome.getRGB(point.first, point.second)))
        }
        val outside = listOf((-65 to 380) to (10 to 216), (336 to -30) to (216 to 5), (336 to 786) to (216 to 425))
        for ((source, px) in outside) {
            val point = at(source, px)
            assertEquals("outside $source: alpha", 0, alpha(foreground.getRGB(point.first, point.second)))
        }
    }

    /** Whether [file] defines the background color, as `<color>` or as `<item type="color">`. */
    private fun definesBackground(file: File): Boolean = ResXml.parse(file).elements().any {
        val isColor = it.tagName == "color" || (it.tagName == "item" && it.getAttribute("type") == "color")
        isColor && it.getAttribute("name") == BACKGROUND
    }

    private fun layer(density: String, name: String): BufferedImage {
        val file = res.resolve("mipmap-$density/$name.png")
        return checkNotNull(ImageIO.read(file)) { "$file: missing or not an image" }
    }

    /** The 108 dp layer is the source square (−84, −40)–(756, 800), 840 px wide, here at 432 px. */
    private fun toLayer(source: Pair<Int, Int>): Pair<Int, Int> =
        ((source.first + 84) * 432 / 840.0).roundToInt() to ((source.second + 40) * 432 / 840.0).roundToInt()

    private fun channels(image: BufferedImage, point: Pair<Int, Int>): List<Int> =
        image.getRGB(point.first, point.second).let { listOf(it shr 16 and 0xFF, it shr 8 and 0xFF, it and 0xFF) }

    private fun alpha(argb: Int): Int = argb ushr 24

    private companion object {
        const val PICTURE_SHA256 = "1a60fd52abf9c3a384c60c5d1aced12e66518ee45006c0b611c07f84c80b8fd3"
        const val BACKGROUND = "ic_launcher_doro_background"
        const val FOREGROUND = "ic_launcher_doro_foreground"
        const val MONOCHROME = "ic_launcher_doro_monochrome"
        val DENSITIES = mapOf("mdpi" to 108, "hdpi" to 162, "xhdpi" to 216, "xxhdpi" to 324, "xxxhdpi" to 432)
    }
}

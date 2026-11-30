package com.doro.organizer.pictures

import com.doro.organizer.core.result.PictureRejection
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** testing.md I-75 (DEC-118 (4)): the stored size of a picture and the bounds checked before its decode. */
class PictureTargetTest {
    @Test
    fun aPortraitPhoto_isScaledToCoverTheScreen() {
        assertEquals(PixelSize(2079, 2772), target(3000, 4000))
    }

    @Test
    fun aLandscapePhoto_coversTheScreensHeight_thenIsCappedAtTwiceTheScreensPixels() {
        assertEquals(PixelSize(3075, 2306), target(4000, 3000))
        assertEquals(PixelSize(3069, 2311), target(8160, 6144))
    }

    @Test
    fun aPictureNoLargerThanTheScreen_isNeverUpscaled() {
        assertEquals(PixelSize(768, 768), target(768, 768))
        assertEquals(PixelSize(SHORT, LONG), target(SHORT, LONG))
    }

    @Test
    fun everyResult_isWithinTheCap_withSidesOfAtLeastOne_andTheSourceAspect() {
        val sources = listOf(
            3000 to 4000, 4000 to 3000, 8160 to 6144, 768 to 768, 1 to 16_384, 16_384 to 1, 16_384 to 6_000,
            1000 to 16_000, 1281 to 2773, 12_000 to 8_000, 2 to 3,
        )
        for ((width, height) in sources) {
            val size = target(width, height)
            val label = "${width}x$height -> $size"
            assertTrue(label, size.width.toLong() * size.height <= 2L * SHORT * LONG)
            assertTrue(label, size.width >= 1 && size.height >= 1)
            assertTrue(label, size.width <= width && size.height <= height)
            // The aspect within one pixel: the shorter side, derived from the longer one, is off by less than 1.
            val off = if (width <= height) {
                abs(size.width - size.height.toDouble() * width / height)
            } else {
                abs(size.height - size.width.toDouble() * height / width)
            }
            assertTrue(label, off < 1.0)
        }
    }

    @Test
    fun refusalOf_acceptsUpToTheLimits_andRefusesBeyondThem() {
        assertNull(refusalOf(16_384, 6_000))
        assertEquals(PictureRejection.TooLarge, refusalOf(16_385, 10))
        assertEquals(PictureRejection.TooLarge, refusalOf(10, 16_385))
        assertEquals(PictureRejection.TooLarge, refusalOf(10_001, 10_000))
        assertEquals(PictureRejection.NotAPicture, refusalOf(0, 10))
        assertEquals(PictureRejection.NotAPicture, refusalOf(10, 0))
    }

    @Test
    fun theLimits_areTheDesignedOnes() {
        assertEquals(67_108_864L, PictureLimits.MAX_BYTES)
        assertEquals(16_384, PictureLimits.MAX_SIDE)
        assertEquals(100_000_000L, PictureLimits.MAX_PIXELS)
        assertEquals(2, PictureLimits.SCREEN_AREA_MULTIPLE)
    }

    private fun target(width: Int, height: Int) = pictureTargetSize(width, height, SHORT, LONG)

    private companion object {
        /** The owner's Poco F7, held upright. */
        const val SHORT = 1280
        const val LONG = 2772
    }
}

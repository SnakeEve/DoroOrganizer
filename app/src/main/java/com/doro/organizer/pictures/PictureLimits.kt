package com.doro.organizer.pictures

import com.doro.organizer.core.result.PictureRejection
import kotlin.math.max
import kotlin.math.sqrt

/** The bounds of a background picture (DEC-118 (4), (11)). */
object PictureLimits {
    /** The largest picked file, as reported by its provider or as copied. */
    const val MAX_BYTES = 64L * 1024 * 1024

    /** The longest side the decoder accepts, read from the header before any pixel allocation. */
    const val MAX_SIDE = 16_384

    /** The most pixels the decoder accepts. */
    const val MAX_PIXELS = 100_000_000L

    /** A stored copy holds at most this many times the screen's pixels. */
    const val SCREEN_AREA_MULTIPLE = 2
}

/** A size in pixels. */
data class PixelSize(val width: Int, val height: Int) {
    override fun toString() = "PixelSize(${width}x$height)"
}

/** Why a picture of [width] × [height] pixels is refused before it is decoded; null when it is accepted. */
fun refusalOf(width: Int, height: Int): PictureRejection? = when {
    width <= 0 || height <= 0 -> PictureRejection.NotAPicture
    width > PictureLimits.MAX_SIDE || height > PictureLimits.MAX_SIDE -> PictureRejection.TooLarge
    width.toLong() * height > PictureLimits.MAX_PIXELS -> PictureRejection.TooLarge
    else -> null
}

/**
 * The size a picture of [width] × [height] is stored at (DEC-118 (4)): never upscaled, the smallest size that covers
 * the screen held upright ([screenShort] × [screenLong]) with the source's aspect, then shrunk to at most
 * [PictureLimits.SCREEN_AREA_MULTIPLE] times the screen's pixels; sides are rounded down and never below 1.
 */
fun pictureTargetSize(width: Int, height: Int, screenShort: Int, screenLong: Int): PixelSize {
    val byWidth = screenShort.toDouble() / width
    val byHeight = screenLong.toDouble() / height
    val covered = when {
        max(byWidth, byHeight) >= 1.0 -> PixelSize(width, height)
        byWidth >= byHeight -> PixelSize(screenShort, floorTimes(height, screenShort, width))
        else -> PixelSize(floorTimes(width, screenLong, height), screenLong)
    }
    val limit = PictureLimits.SCREEN_AREA_MULTIPLE.toLong() * screenShort * screenLong
    val pixels = covered.width.toLong() * covered.height
    if (pixels <= limit) return covered
    val scale = sqrt(limit.toDouble() / pixels)
    return PixelSize(
        (covered.width * scale).toInt().coerceAtLeast(1),
        (covered.height * scale).toInt().coerceAtLeast(1),
    )
}

/** ⌊[side] · [screen] / [matched]⌋ in integers, at least 1. */
private fun floorTimes(side: Int, screen: Int, matched: Int): Int =
    (side.toLong() * screen / matched).toInt().coerceAtLeast(1)

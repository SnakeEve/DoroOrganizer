package com.doro.organizer.pictures

import android.graphics.Bitmap
import android.graphics.ColorSpace
import android.graphics.ImageDecoder
import android.os.Build
import com.doro.organizer.core.result.PictureRejection
import java.io.File

/** Thrown by the header listener before any pixel allocation: [reason] refuses the picture (DEC-118 (4)(iii)). */
internal class HeaderRefusal(val reason: PictureRejection) : RuntimeException()

/** Ends a header-only probe once the header was read. */
private class HeaderRead : RuntimeException()

/**
 * Choose's decode of the private copy [file]: the platform applies the EXIF orientation and reports the oriented
 * size, which [refusalOf] checks before any pixel allocation; the result is a mutable software bitmap at
 * [pictureTargetSize] for [screen] (short side as width), in sRGB, without a gain map. Throws [HeaderRefusal], or
 * the `IOException` (`DecodeException` included) of a file that does not decode.
 */
internal fun decodeForStore(file: File, screen: PixelSize): Bitmap {
    val bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { decoder, info, _ ->
        val size = info.size
        refusalOf(size.width, size.height)?.let { throw HeaderRefusal(it) }
        val target = pictureTargetSize(size.width, size.height, screen.width, screen.height)
        decoder.setTargetSize(target.width, target.height)
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = true
        decoder.setTargetColorSpace(ColorSpace.get(ColorSpace.Named.SRGB))
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) bitmap.gainmap = null
    return bitmap
}

/** The picture to draw from the app's own copy [file]: the default allocator (hardware where allowed), no resize. */
internal fun decodeForDisplay(file: File): Bitmap = ImageDecoder.decodeBitmap(ImageDecoder.createSource(file))

/** True when the header of [file] decodes; reads no pixels (the status probe at start, DEC-118 (4)). */
internal fun headerDecodes(file: File): Boolean = try {
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(file)) { _, _, _ -> throw HeaderRead() }
    true
} catch (e: HeaderRead) {
    true
} catch (e: Exception) {
    false
}

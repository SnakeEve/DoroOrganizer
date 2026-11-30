package com.doro.organizer.pictures

import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * testing.md I-75, `pictureFormatOf` (the owner's answer of 2026-11-29, DEC-118 (12)(c)): JPEG and PNG only, never
 * animated, decided by the bytes alone. Every file is built here from bytes, so no binary is committed.
 */
class PictureFormatTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun aJpeg_andAStillPng_areAccepted() {
        assertEquals(PictureFormat.Jpeg, formatOf("photo.jpg", JPEG))
        assertEquals(PictureFormat.Png, formatOf("picture.png", png(IHDR, IDAT, IEND)))
    }

    @Test
    fun anAnimatedPng_isRefused_onlyWhenItsAnimationControlComesBeforeTheFirstImageData() {
        assertNull(formatOf("anim.png", png(IHDR, ACTL, IDAT, IEND)))
        assertEquals(PictureFormat.Png, formatOf("late.png", png(IHDR, IDAT, ACTL, IEND)))
    }

    /** The walk passes every chunk, however many come before the animation control. */
    @Test
    fun anAnimationControlAfterManyEmptyChunks_isStillFound() {
        val padded = ByteArrayOutputStream().apply {
            write(png(IHDR))
            repeat(EMPTY_CHUNKS) { write(chunk("tEXt", ByteArray(0))) }
        }.toByteArray()

        assertNull(formatOf("padded-anim.png", padded + ACTL + IDAT + IEND))
        assertEquals(PictureFormat.Png, formatOf("padded.png", padded + IDAT + ACTL + IEND))
    }

    @Test
    fun everyOtherFormat_isRefused() {
        val others = mapOf(
            "gif" to "GIF89a".ascii() + ByteArray(16),
            "webp" to "RIFF".ascii() + byteArrayOf(26, 0, 0, 0) + "WEBPVP8 ".ascii(),
            "heic" to byteArrayOf(0, 0, 0, 24) + "ftypheic".ascii() + ByteArray(12),
            "avif" to byteArrayOf(0, 0, 0, 24) + "ftypavif".ascii() + ByteArray(12),
            "bmp" to "BM".ascii() + ByteArray(52),
            "txt" to "Hello, this is not a picture.\n".ascii(),
            "neither" to byteArrayOf(0x12, 0x34, 0x56, 0x78, 0x9A.toByte(), 0xBC.toByte(), 0xDE.toByte(), 0xF0.toByte()),
            "empty" to ByteArray(0),
            "two jpeg bytes" to byteArrayOf(0xFF.toByte(), 0xD8.toByte()),
            "cut png signature" to PNG_SIGNATURE.copyOf(7),
        )
        for ((name, bytes) in others) assertNull(name, formatOf(name, bytes))
    }

    @Test
    fun theNameNeverCounts() {
        assertEquals(PictureFormat.Png, formatOf("photo.jpg", png(IHDR, IDAT, IEND)))
        assertEquals(PictureFormat.Jpeg, formatOf("picture.png", JPEG))
        assertNull(formatOf("gif-as.jpg", "GIF89a".ascii() + ByteArray(16)))
    }

    @Test
    fun aPngThatEndsBeforeItsFirstImageData_isLeftToTheDecoder() {
        assertEquals(PictureFormat.Png, formatOf("cut.png", png(IHDR)))
        assertEquals(PictureFormat.Png, formatOf("cut-in-chunk.png", png(IHDR).copyOf(PNG_SIGNATURE.size + 10)))
        assertEquals(PictureFormat.Png, formatOf("signature-only.png", PNG_SIGNATURE))
    }

    private fun formatOf(name: String, bytes: ByteArray): PictureFormat? =
        pictureFormatOf(folder.newFile(name.replace(' ', '-')).apply { writeBytes(bytes) })

    private companion object {
        /** Start of image, then a JFIF APP0 segment. */
        val JPEG = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte(), 0, 16) +
            "JFIF".ascii() + byteArrayOf(0, 1, 1, 0, 0, 1, 0, 1, 0, 0) + byteArrayOf(0xFF.toByte(), 0xD9.toByte())

        /** More than one read buffer's worth of 12-byte chunks. */
        const val EMPTY_CHUNKS = 20_000

        val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)

        val IHDR = chunk("IHDR", byteArrayOf(0, 0, 0, 1, 0, 0, 0, 1, 8, 6, 0, 0, 0))
        val ACTL = chunk("acTL", byteArrayOf(0, 0, 0, 2, 0, 0, 0, 0))
        val IDAT = chunk("IDAT", byteArrayOf(0x78, 0x9C.toByte(), 0x63, 0, 1, 0, 0, 5, 0, 1))
        val IEND = chunk("IEND", ByteArray(0))

        fun png(vararg chunks: ByteArray): ByteArray = chunks.fold(PNG_SIGNATURE) { bytes, chunk -> bytes + chunk }

        /** Length, type, data and a CRC; `pictureFormatOf` skips the CRC without checking it. */
        fun chunk(type: String, data: ByteArray): ByteArray = ByteArrayOutputStream().also { bytes ->
            DataOutputStream(bytes).run {
                writeInt(data.size)
                write(type.ascii())
                write(data)
                writeInt(0)
            }
        }.toByteArray()

        fun String.ascii() = toByteArray(Charsets.US_ASCII)
    }
}

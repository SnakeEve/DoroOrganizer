package com.doro.organizer.testing

import android.graphics.Bitmap
import android.graphics.Color
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.util.Arrays
import java.util.Random
import java.util.zip.CRC32
import java.util.zip.Deflater

/**
 * The pictures of the background-picture tests (testing.md § 7, SPEC T41), each built from bytes or drawn in test
 * code, so no binary is committed. No debug reference: the `benchmark` test APK compiles this file for P-2.
 */
object PictureFixtures {
    /** An opaque photo-like picture: smooth gradients with fine noise, so JPEG has real work to do. */
    fun photoJpeg(width: Int = 1200, height: Int = 1600): ByteArray {
        val random = Random(SEED)
        val pixels = IntArray(width * height) { index ->
            val x = index % width
            val y = index / width
            val noise = random.nextInt(NOISE_RANGE) - NOISE_RANGE / 2
            Color.rgb(
                (x * 255 / width + noise).coerceIn(0, 255),
                (y * 255 / height + noise).coerceIn(0, 255),
                ((x + y) * 127 / (width + height) + 64 + noise).coerceIn(0, 255),
            )
        }
        return encoded(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888), Bitmap.CompressFormat.JPEG)
    }

    /** A PNG whose left half is fully transparent and whose right half is opaque red. */
    fun transparentPng(width: Int = 300, height: Int = 200): ByteArray {
        val pixels = IntArray(width * height) { index -> if (index % width < width / 2) Color.TRANSPARENT else Color.RED }
        return encoded(Bitmap.createBitmap(pixels, width, height, Bitmap.Config.ARGB_8888), Bitmap.CompressFormat.PNG)
    }

    /**
     * A JPEG stored 64 × 32 (wider than high) with a hand-built EXIF APP1 segment: orientation 6 (rotate 90°
     * clockwise to show it upright, so it shows 32 × 64) and a GPS IFD holding a latitude reference.
     */
    fun orientedJpeg(): ByteArray {
        val plain = photoJpeg(width = ORIENTED_STORED_WIDTH, height = ORIENTED_STORED_HEIGHT)
        // After SOI (FF D8): APP1 = FF E1, a length that counts itself, then "Exif\0\0" and a big-endian TIFF.
        val exif = concat("Exif".ascii(), byteArrayOf(0, 0), tiffWithOrientationAndGps())
        val app1 = concat(byteArrayOf(0xFF.toByte(), 0xE1.toByte()), bigEndianShort(exif.size + 2), exif)
        return concat(Arrays.copyOfRange(plain, 0, 2), app1, Arrays.copyOfRange(plain, 2, plain.size))
    }

    /** A GIF89a of two 1 × 1 frames. */
    fun twoFrameGif(): ByteArray {
        val header = concat(
            "GIF89a".ascii(), littleEndianShort(1), littleEndianShort(1),
            byteArrayOf(0x80.toByte(), 0, 0), // global color table of 2 entries
            byteArrayOf(0, 0, 0, 0xFF.toByte(), 0xFF.toByte(), 0xFF.toByte()),
        )
        val loop = concat(byteArrayOf(0x21, 0xFF.toByte(), 0x0B), "NETSCAPE2.0".ascii(), byteArrayOf(3, 1, 0, 0, 0))
        // LZW, minimum code size 2: clear (4), the pixel's color index, end (5), 3 bits each, low bits first.
        fun frame(lzw: Byte) = concat(
            byteArrayOf(0x21, 0xF9.toByte(), 4, 0, 10, 0, 0, 0), // graphic control: 100 ms
            byteArrayOf(0x2C, 0, 0, 0, 0, 1, 0, 1, 0, 0), // image descriptor 1 × 1
            byteArrayOf(2, 2, lzw, 0x01, 0),
        )
        return concat(header, loop, frame(0x44), frame(0x4C), byteArrayOf(0x3B))
    }

    /** A real PNG with an `acTL` (animation control) chunk between `IHDR` and the first `IDAT`: an animated PNG. */
    fun animatedPng(): ByteArray {
        val still = transparentPng(width = 4, height = 4)
        val afterIhdr = PNG_SIGNATURE_BYTES + IHDR_CHUNK_BYTES
        return concat(
            Arrays.copyOfRange(still, 0, afterIhdr),
            chunk("acTL", concat(bigEndianInt(1), bigEndianInt(0))),
            Arrays.copyOfRange(still, afterIhdr, still.size),
        )
    }

    /** A PNG whose header says 17,000 × 6,000 RGB, followed by a tiny `IDAT`: the decoder must refuse it unallocated. */
    fun hugePngHeader(): ByteArray {
        val ihdr = concat(bigEndianInt(HUGE_WIDTH), bigEndianInt(HUGE_HEIGHT), byteArrayOf(8, 2, 0, 0, 0))
        val deflater = Deflater().apply {
            setInput(ByteArray(16))
            finish()
        }
        val compressed = ByteArray(64).let { it.copyOf(deflater.deflate(it)) }
        deflater.end()
        return concat(PNG_SIGNATURE, chunk("IHDR", ihdr), chunk("IDAT", compressed), chunk("IEND", ByteArray(0)))
    }

    /** The JPEG start-of-image signature followed by random bytes: it passes the byte check, then fails to decode. */
    fun jpegSignatureThenRandomBytes(): ByteArray =
        concat(byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte()), seededBytes(SEED))

    /** Random bytes that start with neither signature. */
    fun randomBytes(): ByteArray = concat(byteArrayOf(0x42), seededBytes(SEED + 1L))

    /** A text file. */
    fun text(): ByteArray = "These are not the pixels you are looking for.\n".ascii()

    /** [bytes] cut to [fraction] of their length: a header that decodes over a body that does not. */
    fun truncated(bytes: ByteArray, fraction: Double = 0.5): ByteArray = bytes.copyOf((bytes.size * fraction).toInt())

    const val ORIENTED_STORED_WIDTH = 64
    const val ORIENTED_STORED_HEIGHT = 32
    const val HUGE_WIDTH = 17_000
    const val HUGE_HEIGHT = 6_000

    /** True when the JPEG [bytes] hold an APP1 "Exif" segment before their image data (walks the markers to SOS). */
    fun hasExifSegment(bytes: ByteArray): Boolean {
        var at = 2 // after SOI
        while (at + 4 <= bytes.size && bytes[at] == 0xFF.toByte()) {
            val marker = bytes[at + 1].toInt() and 0xFF
            if (marker == START_OF_SCAN) return false
            val length = ((bytes[at + 2].toInt() and 0xFF) shl 8) or (bytes[at + 3].toInt() and 0xFF)
            val exif = "Exif".ascii()
            if (marker == APP1 && Arrays.copyOfRange(bytes, at + 4, minOf(at + 8, bytes.size)) contentEquals exif) {
                return true
            }
            at += 2 + length
        }
        return false
    }

    private fun seededBytes(seed: Long) = ByteArray(RANDOM_BYTES).also { Random(seed).nextBytes(it) }

    private fun encoded(bitmap: Bitmap, format: Bitmap.CompressFormat): ByteArray =
        ByteArrayOutputStream().also { check(bitmap.compress(format, QUALITY, it)) { "compress" } }.toByteArray()

    /** IFD0: Orientation = 6 and the GPS IFD pointer; the GPS IFD: GPSLatitudeRef = "N". Offsets from the TIFF start. */
    private fun tiffWithOrientationAndGps(): ByteArray {
        val ifd0Offset = 8
        val ifd0Size = 2 + 2 * 12 + 4
        val gpsOffset = ifd0Offset + ifd0Size
        return concat(
            "MM".ascii(), bigEndianShort(42), bigEndianInt(ifd0Offset),
            bigEndianShort(2),
            ifdEntry(tag = 0x0112, type = SHORT, count = 1, value = concat(bigEndianShort(6), byteArrayOf(0, 0))),
            ifdEntry(tag = 0x8825, type = LONG, count = 1, value = bigEndianInt(gpsOffset)),
            bigEndianInt(0),
            bigEndianShort(1),
            ifdEntry(tag = 0x0001, type = ASCII, count = 2, value = concat("N".ascii(), byteArrayOf(0, 0, 0))),
            bigEndianInt(0),
        )
    }

    private fun ifdEntry(tag: Int, type: Int, count: Int, value: ByteArray) =
        concat(bigEndianShort(tag), bigEndianShort(type), bigEndianInt(count), value)

    private fun chunk(type: String, data: ByteArray): ByteArray {
        val crc = CRC32().apply {
            update(type.ascii())
            update(data)
        }
        return concat(bigEndianInt(data.size), type.ascii(), data, bigEndianInt(crc.value.toInt()))
    }

    /**
     * The [parts] one after another. Through `java.io` and `java.util` only: the `benchmark` test APK compiles this
     * file, and the release app keeps no Kotlin `ByteArray.plus` or `copyOfRange` (DEC-103 (6)).
     */
    private fun concat(vararg parts: ByteArray): ByteArray =
        ByteArrayOutputStream().also { out -> parts.forEach { out.write(it) } }.toByteArray()

    private fun bigEndianInt(value: Int) =
        ByteArrayOutputStream().also { DataOutputStream(it).writeInt(value) }.toByteArray()

    private fun bigEndianShort(value: Int) = byteArrayOf((value shr 8).toByte(), value.toByte())

    private fun littleEndianShort(value: Int) = byteArrayOf(value.toByte(), (value shr 8).toByte())

    private fun String.ascii() = toByteArray(Charsets.US_ASCII)

    private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
    private const val PNG_SIGNATURE_BYTES = 8
    private const val IHDR_CHUNK_BYTES = 8 + 13 + 4
    private const val START_OF_SCAN = 0xDA
    private const val APP1 = 0xE1
    private const val SHORT = 3
    private const val LONG = 4
    private const val ASCII = 2
    private const val QUALITY = 90
    private const val RANDOM_BYTES = 4_096
    private const val SEED = 41L
    private const val NOISE_RANGE = 25
}

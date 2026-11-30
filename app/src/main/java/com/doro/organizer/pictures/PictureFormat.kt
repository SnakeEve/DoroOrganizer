package com.doro.organizer.pictures

import java.io.BufferedInputStream
import java.io.DataInputStream
import java.io.EOFException
import java.io.File
import java.io.FileInputStream
import java.io.InputStream

/** The two formats a background picture may have (the owner's answer of 2026-11-29, DEC-118 (12)(c)). */
enum class PictureFormat { Jpeg, Png }

/**
 * The format of [file] by its bytes alone, never by its name or the type its provider reports (DEC-118 (4)(iii)):
 * `FF D8 FF` is a JPEG; the PNG signature is a PNG unless an `acTL` chunk (APNG's animation control) comes before the
 * first `IDAT`, which makes it an animated PNG. Null for an animated PNG and every other file. A PNG whose chunks end
 * before an `IDAT` is a PNG: the decoder decides about it. Throws the `IOException` of a failed read.
 */
fun pictureFormatOf(file: File): PictureFormat? = DataInputStream(BufferedInputStream(FileInputStream(file))).use { input ->
    val head = ByteArray(PNG_SIGNATURE.size)
    val read = input.readUpTo(head)
    when {
        read >= JPEG_SIGNATURE.size && head.copyOf(JPEG_SIGNATURE.size).contentEquals(JPEG_SIGNATURE) ->
            PictureFormat.Jpeg
        read == PNG_SIGNATURE.size && head.contentEquals(PNG_SIGNATURE) ->
            PictureFormat.Png.takeUnless { input.animationControlBeforeImageData() }
        else -> null
    }
}

/**
 * Walks the PNG chunks after the signature (length, type, data, CRC) up to the first `IDAT` or the end of the file.
 * The buffered stream reads the file in blocks, so a picked file of millions of tiny chunks costs few reads.
 */
private fun DataInputStream.animationControlBeforeImageData(): Boolean {
    val type = ByteArray(CHUNK_TYPE_BYTES)
    while (true) {
        val dataLength = try {
            readInt().toLong() and UNSIGNED_INT_MASK
        } catch (e: EOFException) {
            return false
        }
        if (readUpTo(type) < CHUNK_TYPE_BYTES) return false
        when {
            type.contentEquals(IMAGE_DATA) -> return false
            type.contentEquals(ANIMATION_CONTROL) -> return true
        }
        if (!skipFully(dataLength + CRC_BYTES)) return false
    }
}

/** Reads into [buffer] until it is full or the stream ends; the number of bytes read. */
private fun InputStream.readUpTo(buffer: ByteArray): Int {
    var total = 0
    while (total < buffer.size) {
        val count = read(buffer, total, buffer.size - total)
        if (count < 0) break
        total += count
    }
    return total
}

/** Skips [count] bytes; false when the stream ends first. */
private fun InputStream.skipFully(count: Long): Boolean {
    var left = count
    while (left > 0) {
        val skipped = skip(left)
        if (skipped > 0) {
            left -= skipped
        } else if (read() < 0) {
            return false
        } else {
            left--
        }
    }
    return true
}

private val JPEG_SIGNATURE = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte())
private val PNG_SIGNATURE = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
private val IMAGE_DATA = "IDAT".toByteArray(Charsets.US_ASCII)
private val ANIMATION_CONTROL = "acTL".toByteArray(Charsets.US_ASCII)
private const val CHUNK_TYPE_BYTES = 4
private const val CRC_BYTES = 4
private const val UNSIGNED_INT_MASK = 0xFFFF_FFFFL

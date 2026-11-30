package com.doro.organizer.pictures

import java.io.IOException
import java.io.OutputStream

/**
 * Passes everything to [out] and keeps the first `IOException` of a write or flush, which it rethrows:
 * `Bitmap.compress` swallows its stream's exception and only returns false (DEC-118 (4)(iv)). Closing is the owner's.
 */
internal class RecordingOutputStream(private val out: OutputStream) : OutputStream() {
    var failure: IOException? = null
        private set

    override fun write(b: Int) = recorded { out.write(b) }

    override fun write(b: ByteArray, off: Int, len: Int) = recorded { out.write(b, off, len) }

    override fun flush() = recorded { out.flush() }

    private inline fun recorded(block: () -> Unit) {
        try {
            block()
        } catch (e: IOException) {
            if (failure == null) failure = e
            throw e
        }
    }

    override fun toString() = "RecordingOutputStream"
}

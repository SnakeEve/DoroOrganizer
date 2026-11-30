package com.doro.organizer.pictures

import com.doro.organizer.model.PictureSlot
import java.io.File

/**
 * The files of the pictures directory (architecture.md § Background pictures): one fixed name per slot, so no
 * original name, URI or path is ever stored, the private copy of a picked document and an encoded copy before its
 * commit.
 */
internal class PictureFiles(val dir: File) {
    val incoming = File(dir, "incoming.tmp")

    fun of(slot: PictureSlot) = File(
        dir,
        when (slot) {
            PictureSlot.BeforeUnlock -> "before-unlock.img"
            PictureSlot.AfterUnlock -> "after-unlock.img"
        },
    )

    /** The encoded copy of [slot] before `Os.rename` commits it. */
    fun pending(slot: PictureSlot) = File(dir, of(slot).name + PENDING_SUFFIX)

    /** Deletes the private copy and every uncommitted encoded copy: none of them was ever a slot's picture. */
    fun sweep() {
        incoming.delete()
        dir.listFiles().orEmpty().filter { it.name.endsWith(PENDING_SUFFIX) }.forEach { it.delete() }
    }

    override fun toString() = "PictureFiles" // no paths in logs (DEC-70)

    private companion object {
        const val PENDING_SUFFIX = ".new"
    }
}

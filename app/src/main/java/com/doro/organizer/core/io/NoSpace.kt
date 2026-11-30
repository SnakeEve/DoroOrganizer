package com.doro.organizer.core.io

import android.system.ErrnoException
import android.system.OsConstants

/**
 * True when an [ErrnoException] with `ENOSPC` or `EDQUOT` is on the cause chain: the storage is full
 * (db-lifecycle.md § Failure classification). `data` and `pictures` share it (DEC-118 (4)).
 */
fun Throwable.isNoSpace(): Boolean = generateSequence(this) { it.cause }
    .filterIsInstance<ErrnoException>()
    .any { it.errno == OsConstants.ENOSPC || it.errno == OsConstants.EDQUOT }

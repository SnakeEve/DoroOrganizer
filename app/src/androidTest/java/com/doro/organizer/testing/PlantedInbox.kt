package com.doro.organizer.testing

import android.app.Activity
import android.net.Uri
import com.doro.organizer.core.external.ExternalActivities
import com.doro.organizer.core.external.ExternalKind
import com.doro.organizer.core.external.ExternalResult
import java.util.concurrent.CopyOnWriteArrayList
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The real launchers with an inbox the test fills: a picked result waiting for the screen that asked for it, as one
 * that arrived while the app was locked (architecture.md § Result launchers and process death). [take] removes it as
 * the real inbox does and records the kind in [taken]: a data reset must take every kind it names (DEC-58), although
 * the one slot can wait for only one of them.
 */
class PlantedInbox(real: ExternalActivities) : ExternalActivities by real {
    private val planted = MutableStateFlow<ExternalResult?>(null)

    /** Every kind [take] was called with, in order. */
    val taken: MutableList<ExternalKind> = CopyOnWriteArrayList()

    override val inbox: StateFlow<ExternalResult?> = planted.asStateFlow()

    fun plant(kind: ExternalKind) {
        planted.value = ExternalResult(kind, Uri.parse("content://planted/document"), Activity.RESULT_OK)
    }

    override fun take(kind: ExternalKind): ExternalResult? {
        taken += kind
        val result = planted.value?.takeIf { it.kind == kind } ?: return null
        return result.takeIf { planted.compareAndSet(it, null) }
    }

    override fun toString() = "PlantedInbox"
}

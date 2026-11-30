package com.doro.organizer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import com.doro.organizer.core.external.ExternalKind
import com.doro.organizer.session.GateState
import com.doro.organizer.session.showsContent
import com.doro.organizer.ui.common.LocalListPicture
import com.doro.organizer.ui.gate.GatePicture
import com.doro.organizer.ui.gate.GateScreen
import com.doro.organizer.ui.gate.LocalGatePicture
import com.doro.organizer.ui.gate.MaintenanceOverlay
import com.doro.organizer.ui.gate.showsBeforePicture

/**
 * One screen per gate state (architecture.md § Rendering): the content only while `showsContent()`, every other state
 * through [GateScreen], which receives the graph as a [GateGraph] only (DEC-66, DEC-90). The content keeps its state
 * in the [DataEpochScope] of the current data epoch, which a data reset replaces (architecture.md § Data reset), and
 * gets the after-unlock picture as [LocalListPicture] (DEC-118 (7)). Behind the gate screens it draws the before-unlock
 * picture where `showsBeforePicture` says so (DEC-118 (6)); the gate screens learn only that it is drawn.
 */
@Composable
fun DoroRoot(graph: UiGraph = LocalUiGraph.current) {
    // Not lifecycle-aware on purpose: a background lock is in state before the first frame.
    val gate by graph.sessionGate.state.collectAsState()
    val settings = graph.settingsStore.settings.collectAsState()
    val dataEpoch by remember { derivedStateOf { settings.value?.dataEpoch } }
    val epochs = rememberDataEpochScope(dataEpoch) {
        // Results picked for the replaced data must not reach the new data (architecture.md § Result launchers).
        graph.externalActivities.take(ExternalKind.Backup)
        graph.externalActivities.take(ExternalKind.Restore)
        graph.externalActivities.take(ExternalKind.PictureBeforeUnlock) // DEC-118 (3)
        graph.externalActivities.take(ExternalKind.PictureAfterUnlock)
        // Its id names a note of the replaced data (DEC-58, DEC-110).
        graph.newNoteMarker.clear()
    }
    // The second stated exception of Layering rule 1 (architecture.md, DEC-118).
    val pictures by graph.backgroundPictures.pictures.collectAsState()
    if (gate.showsContent()) {
        val maintenance = gate as? GateState.Maintenance // origin Ready and not an Erase: showsContent implies it
        Box(Modifier.fillMaxSize()) {
            // Null only before the settings are read, while the gate is still Starting.
            dataEpoch?.let { epoch ->
                epochs.Content(epoch) {
                    // The container is always present and only its modifier changes, so MainContent keeps its single
                    // call site and all of its state. Pointer blocking alone is not enough: TalkBack, Switch Access
                    // and a hardware keyboard bypass it (ui.md § 10.6).
                    val blocked = if (maintenance != null) {
                        Modifier.clearAndSetSemantics { }.focusProperties { canFocus = false }
                    } else {
                        Modifier
                    }
                    val listPicture = pictures.after.bitmap?.let { remember(it) { it.asImageBitmap() } }
                    Box(Modifier.fillMaxSize().then(blocked)) {
                        // Only the tab roots draw it (DEC-118 (7)).
                        CompositionLocalProvider(LocalListPicture provides listPicture) { MainContent(graph, epoch) }
                    }
                }
            }
            if (maintenance != null) MaintenanceOverlay(maintenance.op, graph.dbMaintenance)
        }
    } else {
        // The last gate screen showed the before-unlock picture: the plain opening moment after it shows it too.
        var previous by rememberSaveable { mutableStateOf(false) }
        val byState = showsBeforePicture(gate, previous)
        val image = pictures.before.bitmap?.let { remember(it) { it.asImageBitmap() } }
        SideEffect { previous = byState }
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
            if (byState) GatePicture(image)
            // The gate screens see only whether it is drawn, never the picture (DEC-118 (6)).
            CompositionLocalProvider(LocalGatePicture provides (byState && image != null)) {
                GateScreen(gate, graph)
            }
        }
    }
}

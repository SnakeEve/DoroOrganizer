package com.doro.organizer.ui.gate

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.doro.organizer.R
import com.doro.organizer.ui.common.DelayedProgress

/** The side of the panel under the opening moment's progress indicator over the before-unlock picture. */
private val OPENING_PANEL_SIZE = 96.dp

/** `Starting` after the splash has gone, and every blank moment: the surface without progress or text (ui.md § 10.8). */
@Composable
internal fun BlankScreen() {
    Surface(Modifier.fillMaxSize()) {}
}

/**
 * `Opening` without a password and without an error: blank, then a progress indicator after 500 ms (ui.md § 10.5).
 * Over the before-unlock picture ([LocalGatePicture]) the root is transparent and the indicator appears on a centered
 * 96 dp [GatePanel].
 */
@Composable
internal fun OpeningScreen() {
    val picture = LocalGatePicture.current
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxSize(),
        color = if (picture) Color.Transparent else colors.surface,
        contentColor = colors.onSurface,
    ) {
        DelayedProgress(Modifier.fillMaxSize()) { indicator ->
            if (picture) {
                GatePanel(Modifier.size(OPENING_PANEL_SIZE)) { Box(contentAlignment = Alignment.Center) { indicator() } }
            } else {
                indicator()
            }
        }
    }
}

/** `Opening(transientError)` (ui.md § 10.5): nothing was changed, and "Try again" dispatches `Retry` (T20). */
@Composable
internal fun OpenErrorScreen(onRetry: () -> Unit) {
    GateColumn(stringResource(R.string.gate_open_error_title), header = { ErrorIcon() }) {
        GateBody(stringResource(R.string.gate_open_error_body))
        Button(onClick = onRetry, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_try_again)) }
    }
}

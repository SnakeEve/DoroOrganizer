package com.doro.organizer.ui.gate

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doro.organizer.R
import com.doro.organizer.ui.theme.LocalThemeAccents

/** The widest a gate screen's column grows (ui.md § 13.4). */
internal val GATE_MAX_WIDTH = 400.dp

private val LOGO_SIZE = 72.dp
private val ICON_SIZE = 48.dp

/**
 * True while `DoroRoot` draws the before-unlock picture behind the gate screen (DEC-118 (6), ui.md § 10.1): the gate
 * layouts then put their content on a [GatePanel]. Gate screens never see the picture itself.
 */
val LocalGatePicture = staticCompositionLocalOf { false }

/**
 * The opaque panel that carries a gate screen's content over the before-unlock picture (ui.md § 10.1): an M3 `Surface`
 * in `surface` with `shapes.extraLarge`, so its texts keep the theme's contrast whatever the picture shows.
 */
@Composable
internal fun GatePanel(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    PanelSurface(opaque = true, modifier, content)
}

/**
 * The [GatePanel] while [opaque]; otherwise a transparent surface of the same layout without the panel's tag. A gate
 * layout that follows [LocalGatePicture] calls this once for both, which keeps its content's place in the composition
 * when the picture arrives after its screen showed (it fades in, ui.md § 10.1) or goes: a focused field or button keeps
 * its focus, and a field its keyboard.
 */
@Composable
internal fun PanelSurface(opaque: Boolean, modifier: Modifier, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = if (opaque) modifier.testTag("gate_panel") else modifier,
        shape = if (opaque) MaterialTheme.shapes.extraLarge else RectangleShape,
        color = if (opaque) colors.surface else Color.Transparent,
        contentColor = colors.onSurface,
        content = content,
    )
}

/**
 * The common layout of the gate screens (ui.md § 10.1): a centered, scrollable column inside the safe-drawing insets,
 * so it holds at 200 % font and in landscape, with the decorative [header], the [title] as a heading and the root's
 * `paneTitle`, then [content]. Over the before-unlock picture ([LocalGatePicture]) the root is transparent and the
 * column sits on a [GatePanel] with the same margin and a 16 dp padding; without it the screen looks as before. A gate
 * screen shows no note-derived data (DEC-66).
 */
@Composable
internal fun GateColumn(
    title: String,
    header: @Composable () -> Unit = { AppLogo() },
    content: @Composable ColumnScope.() -> Unit,
) {
    val picture = LocalGatePicture.current
    val colors = MaterialTheme.colorScheme
    Surface(
        Modifier.fillMaxSize().semantics { paneTitle = title },
        color = if (picture) Color.Transparent else colors.surface,
        contentColor = colors.onSurface,
    ) {
        Box(
            Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter,
        ) {
            PanelSurface(picture, Modifier.widthIn(max = GATE_MAX_WIDTH).fillMaxWidth().padding(16.dp)) {
                Column(
                    if (picture) Modifier.padding(16.dp) else Modifier,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Spacer(Modifier.height(24.dp))
                    header()
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    content()
                }
            }
        }
    }
}

/**
 * The app logo (ui.md § 10.1): 72 dp, 96 dp on the lock screen; decorative. Ark and Doro tint it with their `primary`,
 * Default draws its own `#6750A4` (DEC-117 (6)).
 */
@Composable
internal fun AppLogo(size: Dp = LOGO_SIZE) {
    val tint = LocalThemeAccents.current.logoTint
    Image(
        painterResource(R.drawable.ic_app_logo),
        contentDescription = null,
        modifier = Modifier.size(size).testTag("gate_logo"),
        colorFilter = tint.takeIf { it.isSpecified }?.let { ColorFilter.tint(it) },
    )
}

/** The error icon of the open error, Corrupt and KeyUnavailable screens (ui.md § 10.5, § 10.7); decorative. */
@Composable
internal fun ErrorIcon(@DrawableRes icon: Int = R.drawable.ic_error) {
    Icon(
        painterResource(icon),
        contentDescription = null,
        tint = MaterialTheme.colorScheme.error,
        modifier = Modifier.size(ICON_SIZE),
    )
}

/** A body paragraph of a gate screen (`bodyLarge`). */
@Composable
internal fun GateBody(text: String) {
    Text(text, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
}

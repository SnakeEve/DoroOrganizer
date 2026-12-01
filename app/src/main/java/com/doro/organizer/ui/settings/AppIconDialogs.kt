package com.doro.organizer.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.doro.organizer.R
import com.doro.organizer.model.AppIcon
import com.doro.organizer.ui.common.DialogContent
import com.doro.organizer.ui.common.DialogTitle
import com.doro.organizer.ui.common.SecureDialogWindow

/**
 * The app icon list (ui.md § 8.20, DEC-119 (6)): a single-choice list of every [AppIcon] with its preview, [current]
 * selected. A tap on an option is the choice and closes the list or opens the confirmation; "Cancel" is its only
 * button.
 */
@Composable
internal fun AppIconDialog(current: AppIcon, onChoose: (AppIcon) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("app_icon_dialog"),
        title = { DialogTitle(stringResource(R.string.app_icon_title)) },
        text = {
            SecureDialogWindow {
                DialogContent {
                    Column(Modifier.selectableGroup()) {
                        AppIcon.entries.forEach { icon -> AppIconOption(icon, icon == current) { onChoose(icon) } }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun AppIconOption(icon: AppIcon, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag("app_icon_option_${icon.name}"),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        AppIconPreview(icon, 40.dp)
        Text(stringResource(appIconName(icon)), style = MaterialTheme.typography.bodyLarge)
    }
}

/**
 * "Change the app icon?" (ui.md § 8.20): [icon]'s preview and name, and that the app closes. While [busy] (a switch or
 * a picture operation runs) both buttons are disabled; Back and a tap outside still reach [onDismiss], which ignores
 * them only while the switch itself runs (`SettingsViewModel.dismissDialog`, DEC-119 (6)). "Change and close" keeps the
 * default color: no data is lost.
 */
@Composable
internal fun AppIconConfirmDialog(icon: AppIcon, busy: Boolean, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("app_icon_confirm_dialog"),
        title = { DialogTitle(stringResource(R.string.app_icon_confirm_title)) },
        text = {
            SecureDialogWindow {
                DialogContent {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AppIconPreview(icon, 48.dp)
                        Text(stringResource(appIconName(icon)), style = MaterialTheme.typography.titleMedium)
                    }
                    Text(stringResource(R.string.app_icon_confirm_body))
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(stringResource(R.string.action_cancel)) }
        },
        confirmButton = {
            TextButton(onClick = onConfirm, enabled = !busy, modifier = Modifier.testTag("app_icon_confirm")) {
                Text(stringResource(R.string.app_icon_confirm))
            }
        },
    )
}

/**
 * [icon] as a launcher shows it, decorative: its background color in a circle of [size], holding its 108 dp foreground
 * layer drawn at 1.5 × [size], so that the layer's visible 72 dp fill the circle.
 */
@Composable
internal fun AppIconPreview(icon: AppIcon, size: Dp) {
    val (background, foreground) = appIconLayers(icon)
    Box(
        Modifier.size(size).clip(CircleShape).background(colorResource(background)),
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(foreground), contentDescription = null, modifier = Modifier.requiredSize(size * 1.5f))
    }
}

/** The name of [icon] in the App icon row, the list and the confirmation (ui.md § 11.9). */
@StringRes
internal fun appIconName(icon: AppIcon): Int = when (icon) {
    AppIcon.Default -> R.string.app_icon_default
    AppIcon.Doro -> R.string.app_icon_doro
}

/**
 * The layers of [icon]'s adaptive icon (`mipmap-anydpi/ic_launcher.xml`, `ic_launcher_doro.xml`) that its preview
 * draws: the background `@ColorRes` first, then the foreground `@DrawableRes`.
 */
internal fun appIconLayers(icon: AppIcon): Pair<Int, Int> = when (icon) {
    AppIcon.Default -> R.color.ic_launcher_background to R.drawable.ic_launcher_foreground
    AppIcon.Doro -> R.color.ic_launcher_doro_background to R.mipmap.ic_launcher_doro_foreground
}

package com.doro.organizer.ui.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.doro.organizer.R
import com.doro.organizer.model.AppTheme
import com.doro.organizer.ui.common.DialogContent
import com.doro.organizer.ui.common.DialogTitle
import com.doro.organizer.ui.common.SecureDialogWindow

/**
 * The theme dialog (ui.md § 8.19, DEC-117 (7)): a single-choice list of every [AppTheme] with [current] selected. A
 * tap on an option is the choice and closes the dialog; "Cancel" is its only button.
 */
@Composable
internal fun ThemeDialog(current: AppTheme, onChoose: (AppTheme) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("theme_dialog"),
        title = { DialogTitle(stringResource(R.string.theme_title)) },
        text = {
            SecureDialogWindow {
                DialogContent {
                    Column(Modifier.selectableGroup()) {
                        AppTheme.entries.forEach { theme -> ThemeOption(theme, theme == current) { onChoose(theme) } }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

@Composable
private fun ThemeOption(theme: AppTheme, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .testTag("theme_option_${theme.name}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(
            stringResource(themeName(theme)),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(start = 16.dp),
        )
    }
}

/** The name of [theme] in the Theme row and the dialog (ui.md § 11.9). */
@StringRes
internal fun themeName(theme: AppTheme): Int = when (theme) {
    AppTheme.Default -> R.string.theme_default
    AppTheme.Ark -> R.string.theme_ark
    AppTheme.Doro -> R.string.theme_doro
}

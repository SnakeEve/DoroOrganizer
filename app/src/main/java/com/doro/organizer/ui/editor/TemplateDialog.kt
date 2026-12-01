package com.doro.organizer.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.doro.organizer.R
import com.doro.organizer.ui.common.DialogContent
import com.doro.organizer.ui.common.DialogTitle
import com.doro.organizer.ui.common.SecureDialogWindow

/**
 * "Choose a template" (ui.md § 8.21, DEC-120 (3)): every [BuiltInTemplate] in the owner's order, each with its labels
 * below its name. One tap hands its outline to [onChoose]; "Cancel" is the only button.
 */
@Composable
internal fun TemplateDialog(onChoose: (TemplateOutline) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.testTag("template_dialog"),
        title = { DialogTitle(stringResource(R.string.template_dialog_title)) },
        text = {
            SecureDialogWindow {
                DialogContent {
                    Column { BuiltInTemplate.entries.forEach { TemplateOption(it, onChoose) } }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/**
 * One template as a single merged button ("Decision, Decided, Context, Options"). Its outline is resolved here, in the
 * current language, so a translation needs resources only (DEC-120 (4)); no fixed height and no `maxLines`, so it
 * stays whole at 200 % font (ui.md § 12.5).
 */
@Composable
private fun TemplateOption(template: BuiltInTemplate, onChoose: (TemplateOutline) -> Unit) {
    val name = stringResource(template.nameRes)
    val labels = template.labelRes.map { stringResource(it) }
    val outline = templateOutline(
        stringResource(R.string.template_title_line, name),
        labels.map { stringResource(R.string.template_label_line, it) },
    )
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(role = Role.Button) { onChoose(outline) }
            .padding(vertical = 8.dp)
            .testTag("template_option_${template.name}"),
        verticalArrangement = Arrangement.Center,
    ) {
        Text(name, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
        Text(
            labels.joinToString(stringResource(R.string.names_separator)),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

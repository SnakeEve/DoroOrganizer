package com.doro.organizer.ui.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.doro.organizer.R
import com.doro.organizer.model.PictureSlot
import com.doro.organizer.pictures.PictureStatus

// The rows of the Settings screen (ui.md § 9.1): M3 ListItems with a decorative 24 dp leading icon.

@Composable
internal fun SectionHeader(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 8.dp)
            .semantics { heading() },
    )
}

/** One `clickable(role = Button)` node; TalkBack reads its visible label. */
@Composable
internal fun ActionRow(
    @DrawableRes icon: Int,
    headline: String,
    supporting: String?,
    tag: String,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(headline) },
        supportingContent = supporting?.let { { Text(it) } },
        leadingContent = { RowIcon(icon) },
        modifier = Modifier.clickable(role = Role.Button, onClick = onClick).testTag(tag),
    )
}

/** A row without an action, such as the version. */
@Composable
internal fun InfoRow(@DrawableRes icon: Int, headline: String, supporting: String) {
    ListItem(
        headlineContent = { Text(headline) },
        supportingContent = { Text(supporting) },
        leadingContent = { RowIcon(icon) },
    )
}

/**
 * One `toggleable(role = Switch)` node whose `Switch` takes no clicks of its own: its name is the headline and its
 * state the switch's. [extra] adds supporting lines and buttons below the supporting text; a button there is its own
 * focusable node.
 */
@Composable
internal fun SwitchRow(
    @DrawableRes icon: Int,
    headline: String,
    supporting: List<String>,
    checked: Boolean,
    enabled: Boolean,
    tag: String,
    onToggle: () -> Unit,
    extra: @Composable () -> Unit = {},
) {
    ListItem(
        headlineContent = { Text(headline) },
        supportingContent = {
            Column {
                supporting.forEach { Text(it) }
                extra()
            }
        },
        leadingContent = { RowIcon(icon) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null, enabled = enabled) },
        modifier = Modifier
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = { onToggle() })
            .testTag(tag),
    )
}

/** The no-screen-lock hint (DEC-72): informational only, nothing is blocked. */
@Composable
internal fun HintCard(@DrawableRes icon: Int, text: String) {
    OutlinedCard(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp).testTag("settings_no_screen_lock")) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            RowIcon(icon)
            Text(text, modifier = Modifier.padding(start = 16.dp), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/** What differs between the two picture rows (ui.md § 9.9): their slot, icon, texts and test tags. */
internal class PictureRowSpec(
    val slot: PictureSlot,
    @param:DrawableRes val icon: Int,
    @param:StringRes val title: Int,
    @param:StringRes val summary: Int,
    @param:StringRes val chooseLabel: Int,
    @param:StringRes val removeLabel: Int,
    /** `before` or `after`: the end of the tags `settings_picture_*`, `picture_choose_*` and `picture_remove_*`. */
    val tagSuffix: String,
)

/** Row 11, "Picture before unlock" (ui.md § 9.1). */
internal val BEFORE_UNLOCK_ROW = PictureRowSpec(
    slot = PictureSlot.BeforeUnlock,
    icon = R.drawable.ic_screen_lock_portrait,
    title = R.string.picture_before_title,
    summary = R.string.picture_before_summary,
    chooseLabel = R.string.a11y_choose_picture_before,
    removeLabel = R.string.a11y_remove_picture_before,
    tagSuffix = "before",
)

/** Row 12, "Picture after unlock" (ui.md § 9.1). */
internal val AFTER_UNLOCK_ROW = PictureRowSpec(
    slot = PictureSlot.AfterUnlock,
    icon = R.drawable.ic_wallpaper,
    title = R.string.picture_after_title,
    summary = R.string.picture_after_summary,
    chooseLabel = R.string.a11y_choose_picture_after,
    removeLabel = R.string.a11y_remove_picture_after,
    tagSuffix = "after",
)

/**
 * A picture row (ui.md § 9.9, DEC-118): not clickable itself; its texts merge into one node, and "Choose" and, while
 * a copy exists, "Remove" are buttons of their own, all disabled while any picture operation runs. The caller shows
 * the row only once its slot has been read.
 */
@Composable
internal fun PictureRow(
    spec: PictureRowSpec,
    rows: PictureRows,
    onChoose: (PictureSlot) -> Unit,
    onRemove: (PictureSlot) -> Unit,
) {
    val status = when (spec.slot) {
        PictureSlot.BeforeUnlock -> rows.before
        PictureSlot.AfterUnlock -> rows.after
    }
    val stateLine = when {
        rows.busySlot == spec.slot -> R.string.picture_copying
        status == PictureStatus.Chosen -> R.string.picture_chosen
        status == PictureStatus.Unreadable -> R.string.picture_unreadable
        else -> R.string.picture_none
    }
    val idle = rows.busySlot == null
    val hasCopy = status == PictureStatus.Chosen || status == PictureStatus.Unreadable
    ListItem(
        headlineContent = { Text(stringResource(spec.title)) },
        supportingContent = {
            Column {
                Text(stringResource(stateLine))
                Text(stringResource(spec.summary))
                Text(stringResource(R.string.picture_storage_note))
                Row {
                    val suffix = spec.tagSuffix
                    PictureButton(R.string.action_choose_picture, spec.chooseLabel, "picture_choose_$suffix", idle) {
                        onChoose(spec.slot)
                    }
                    if (hasCopy) {
                        val tag = "picture_remove_$suffix"
                        PictureButton(R.string.action_remove_picture, spec.removeLabel, tag, idle) {
                            onRemove(spec.slot)
                        }
                    }
                }
            }
        },
        leadingContent = { RowIcon(spec.icon) },
        modifier = Modifier.semantics(mergeDescendants = true) {}.testTag("settings_picture_${spec.tagSuffix}"),
    )
}

/** A button of a picture row: its own TalkBack stop, named by [description] rather than its short visible [label]. */
@Composable
private fun PictureButton(
    @StringRes label: Int,
    @StringRes description: Int,
    tag: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val name = stringResource(description)
    TextButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.semantics { contentDescription = name }.testTag(tag),
    ) {
        Text(stringResource(label))
    }
}

@Composable
private fun RowIcon(@DrawableRes icon: Int) {
    Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(24.dp))
}

package com.doro.organizer.ui.common

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerState
import androidx.compose.material3.DateRangePickerDefaults
import androidx.compose.material3.DateRangePickerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/**
 * Marks the title of a dialog or sheet as a heading, so TalkBack's heading navigation reaches it (DEC-116,
 * ui.md § 8.1); material3 marks none by itself. The one definition of that mark.
 */
fun Modifier.dialogTitle(): Modifier = semantics { heading() }

/** The title of a dialog: a heading (DEC-116) that takes its style and color from the slot it fills. */
@Composable
fun DialogTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier.dialogTitle())
}

/** material3 1.4.0's private `DatePickerTitlePadding`, copied; re-checked on every material3 change (DEC-116). */
internal val DatePickerTitlePadding = PaddingValues(start = 24.dp, end = 12.dp, top = 16.dp)

/** material3 1.4.0's private `DateRangePickerTitlePadding`, copied; re-checked on every material3 change (DEC-116). */
internal val DateRangePickerTitlePadding = PaddingValues(start = 64.dp, end = 12.dp)

/** M3's own date-picker title for the state's display mode, at M3's padding and color, as a heading (DEC-116). */
@Composable
fun DatePickerDialogTitle(state: DatePickerState) {
    DatePickerDefaults.DatePickerTitle(state.displayMode, Modifier.padding(DatePickerTitlePadding).dialogTitle())
}

/** M3's own range-picker title for the state's display mode, at M3's padding and color, as a heading (DEC-116). */
@Composable
fun DateRangePickerDialogTitle(state: DateRangePickerState) {
    DateRangePickerDefaults.DateRangePickerTitle(
        state.displayMode,
        Modifier.padding(DateRangePickerTitlePadding).dialogTitle(),
    )
}

package com.doro.organizer.ui.common

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.ListItemDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag

/** The after-unlock picture, provided by `DoroRoot` to the content; only the tab roots draw it (DEC-118 (7)). */
val LocalListPicture = staticCompositionLocalOf<ImageBitmap?> { null }

/**
 * The container of unselected list rows: `Color.Transparent` while a tab root draws the after-unlock picture,
 * otherwise unspecified, which leaves the M3 default (DEC-118 (7)).
 */
val LocalRowContainer = staticCompositionLocalOf { Color.Unspecified }

/** The container color of an unselected note row or picker-body row: [LocalRowContainer], else M3's `surface`. */
@Composable
@ReadOnlyComposable
fun rowContainerColor(): Color = LocalRowContainer.current.takeOrElse { ListItemDefaults.containerColor }

/**
 * The after-unlock picture behind a tab's list (ui.md § 3.1, DEC-118 (7)): center-cropped, filling its parent, at
 * [alpha] over the Scaffold's own `background`, which is the veil. Decorative: no description. A change of [image]
 * crossfades over 200 ms; no image or no alpha draws nothing.
 */
@Composable
fun ListPicture(image: ImageBitmap?, alpha: Float, modifier: Modifier = Modifier) {
    if (alpha <= 0f) return
    Crossfade(image, modifier, animationSpec = tween(200), label = "list_picture") { shown ->
        if (shown != null) {
            Image(
                shown,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = alpha,
                // Its own layer: the picture is not redrawn when the rows above it change.
                modifier = Modifier.fillMaxSize().graphicsLayer().testTag("list_picture"),
            )
        }
    }
}

package com.doro.organizer.ui.gate

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag

/** How long a before-unlock picture that arrives after its screen showed takes to fade in (ui.md § 10.1). */
private const val FADE_IN_MS = 200

/**
 * The before-unlock picture (DEC-118 (6), ui.md § 10.1), which `DoroRoot` draws behind the gate screen: center-cropped
 * inside the system-bar insets, so the bars keep the theme's `background` (I-71's bar rule), at full strength and with
 * no semantics but its tag. A picture that arrives while its screen shows fades in; one shown from the first frame
 * does not.
 */
@Composable
fun GatePicture(image: ImageBitmap?, modifier: Modifier = Modifier) {
    AnimatedVisibility(image != null, modifier, enter = fadeIn(tween(FADE_IN_MS))) {
        // Null only while a picture that went away leaves: nothing is left to draw.
        image?.let {
            Image(
                it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).testTag("gate_picture"),
            )
        }
    }
}

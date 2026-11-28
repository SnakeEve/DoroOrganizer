package com.doro.organizer

import android.app.Activity
import android.os.Build
import androidx.annotation.ColorRes
import androidx.annotation.StyleRes
import androidx.core.graphics.drawable.toDrawable
import com.doro.organizer.model.AppTheme

/**
 * Whether the launch splash stays up (architecture.md § MainActivity startup order, DEC-117 (4)): until the window
 * policy is applied, the gate has left `Starting` and, once the [stored] theme is known, the last applied composition
 * used it ([composed]). So the first frame drawn after the splash is in the stored theme. Unread settings ([stored]
 * null) never hold it: E1 awaits them before the gate leaves `Starting`, and the splash must not wait on DataStore
 * otherwise (testing.md L-22).
 */
fun splashHeld(policyApplied: Boolean, starting: Boolean, stored: AppTheme?, composed: AppTheme?): Boolean =
    !policyApplied || starting || (stored != null && stored != composed)

/** The window calls a theme makes (DEC-117 (5)); production [ActivityAppearance], tests record them. */
interface AppearanceWindow {
    fun setWindowBackground(@ColorRes color: Int)

    /** API 31+ only; 0 returns to the manifest's launch theme. */
    fun setSplashScreenTheme(@StyleRes style: Int)
}

/**
 * The theme whose splash style this process last set ([applyAppearance]); one per process, in [AppContainer], main
 * thread only. Null until the first theme value: `SplashScreen` has no getter, so the first value of every process is
 * set, which repairs a style the system kept from before (DEC-117 (5)).
 */
class SplashThemeRecord {
    var applied: AppTheme? = null
}

/**
 * Applies [theme] to the window of an activity, for every value it receives (DEC-117 (5), ui.md § 13.6): the window
 * background always, and on API 31+ the splash style of the next start, for the first value of the process and for
 * every change, but not again on a recreation.
 */
fun applyAppearance(
    theme: AppTheme,
    window: AppearanceWindow,
    record: SplashThemeRecord,
    sdkInt: Int = Build.VERSION.SDK_INT,
) {
    window.setWindowBackground(
        when (theme) {
            AppTheme.Default -> R.color.window_background
            AppTheme.Ark -> R.color.ark_background
            AppTheme.Doro -> R.color.doro_background
        },
    )
    if (sdkInt >= Build.VERSION_CODES.S && record.applied != theme) {
        window.setSplashScreenTheme(
            when (theme) {
                AppTheme.Default -> 0 // Resources.ID_NULL, a constant of API 29
                AppTheme.Ark -> R.style.Theme_Doro_Starting_Ark
                AppTheme.Doro -> R.style.Theme_Doro_Starting_Doro
            },
        )
        record.applied = theme
    }
}

/** [AppearanceWindow] of the single activity's window. */
class ActivityAppearance(private val activity: Activity) : AppearanceWindow {
    override fun setWindowBackground(@ColorRes color: Int) {
        activity.window.setBackgroundDrawable(activity.getColor(color).toDrawable()) // a ColorDrawable
    }

    // The guard repeats applyAppearance's, which takes the level as a parameter so tests can choose it. Posted out of
    // onCreate, because the platform finds the activity by its token. Two posts are lost although the record already
    // holds their theme: one dropped with an activity destroyed before it is attached, and one that runs after its
    // activity is destroyed (the platform no longer finds it by the token). The next process's first value repairs both.
    override fun setSplashScreenTheme(@StyleRes style: Int) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            activity.window.decorView.post { activity.splashScreen.setSplashScreenTheme(style) }
        }
    }
}

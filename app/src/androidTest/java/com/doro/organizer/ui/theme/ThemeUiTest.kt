package com.doro.organizer.ui.theme

import android.app.Activity
import android.app.Application
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Bundle
import androidx.compose.material3.R as MaterialR
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.MainActivity
import com.doro.organizer.R
import com.doro.organizer.model.AppTheme
import com.doro.organizer.model.KeyMode
import com.doro.organizer.model.Perspective
import com.doro.organizer.session.GateState
import com.doro.organizer.testing.GateUi
import com.doro.organizer.testing.ListComposeTest
import com.doro.organizer.testing.RowsProbe
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.themeScheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.experimental.runners.Enclosed
import org.junit.runner.RunWith

/**
 * testing.md I-72 (a)–(c), (e)–(h), the theme on screen (DEC-117 (4)–(6)): the first frame drawn after the splash is
 * composed in the stored theme, the gate screens show it, a change reaches the list and the window background on the
 * same activity without a re-query, and the gate logo and the today marks take the theme's accents. (d) is
 * `WindowSecurityTest$SettingsNeverRead`, unchanged: unread settings never hold the splash.
 */
@RunWith(Enclosed::class)
class ThemeUiTest {
    /** Over the real gate and a `PLAIN` database, the list's queries recorded by [rows]. */
    @RunWith(AndroidJUnit4::class)
    class RealGate : ListComposeTest() {
        private val probe = MainActivityProbe()
        private lateinit var rows: RowsProbe

        init {
            scene.wrapNoteRepository = { real -> RowsProbe(real).also { rows = it } }
        }

        @Before
        fun register() = probe.register()

        @After
        fun unregister() = probe.unregister()

        /**
         * I-72 (a). This fixture's settings are loaded before `onCreate`, so the first composition already uses Ark:
         * the test proves that the stored theme reaches the first drawn frame, not the splash-hold theme term, which
         * only L-56 (`AppearanceTest`) covers, since the ordering race cannot be reproduced on demand (SPEC T37).
         */
        @Test
        fun coldStart_theFirstDrawnFrameIsComposedInTheStoredTheme_andTheLockScreenShowsIt() {
            runBlocking {
                scene.plant(KeyMode.PLAIN, lock = true)
                scene.settings.setTheme(AppTheme.Ark)
            }

            scene.coldStart()
            probe.awaitFirstDraw()

            assertEquals("composedTheme at the first drawn frame", AppTheme.Ark, probe.composedAtFirstDraw)
            ui.awaitLockScreen()
            assertColor("the lock screen's background", themeScheme(AppTheme.Ark).surface, compose.backgroundPixel())
        }

        /**
         * I-72 (c), then (e): the window background follows the change. [rows] is the oracle of "no re-query": the
         * loading area shows its indicator only after 500 ms (`DelayedProgress`), longer than a reload of an empty list
         * lasts, so the `Loading` check is a second guard. (c)'s pixel oracle needs a visible change, (e) does not: when
         * this wallpaper's Default background is Doro's, the change is awaited through `composedTheme` instead, (e) still
         * runs, and the Assume at the end reports (c) as skipped.
         */
        @Test
        fun aThemeChange_reachesTheListAtOnce_onTheSameActivity_withoutALoadingState() {
            startWith()
            ui.awaitText(NO_DATA)
            compose.waitForIdle()
            val created = checkNotNull(probe.activity) { "onActivityCreated was not seen for MainActivity" }
            val default = themeScheme().background
            val doro = themeScheme(AppTheme.Doro).background
            val visible = !default.near(doro)
            assertEquals(AppTheme.Default, composedTheme())
            if (visible) assertColor("the list's background in Default", default, compose.backgroundPixel())
            val queries = rows.collections
            val active = rows.active()
            assertTrue("the list is not collecting its rows", active.isNotEmpty())

            runBlocking { scene.settings.setTheme(AppTheme.Doro) }
            var loadingSeen = false
            var contentLost = false
            compose.waitUntil("the list is composed in Doro", GateUi.TIMEOUT_MS) {
                loadingSeen = loadingSeen || compose.onAllNodes(isLoading).fetchSemanticsNodes().isNotEmpty()
                contentLost = contentLost || compose.onAllNodesWithText(NO_DATA).fetchSemanticsNodes().isEmpty()
                if (visible) compose.backgroundPixel().near(doro) else composedTheme() == AppTheme.Doro
            }
            compose.waitForIdle()

            assertEquals(AppTheme.Doro, composedTheme())
            assertEquals("the list's queries after the change", queries, rows.collections)
            assertEquals("the list's active queries after the change", active, rows.active())
            assertFalse("the list showed its loading state after the change", loadingSeen)
            assertFalse("the list lost \"$NO_DATA\" during the change", contentLost)
            assertEquals("the list kept its content", 1, compose.onAllNodesWithText(NO_DATA).fetchSemanticsNodes().size)
            assertEquals("MainActivity creations", 1, probe.createdCount)
            scene.onActivity { assertSame("the theme changed on another activity instance", created, it) }

            scene.onActivity { activity ->
                val background = windowBackground(activity.window.decorView.background)
                assertTrue("the window background is a ${background.javaClass.name}", background is ColorDrawable)
                val color = (background as ColorDrawable).color
                assertEquals("the window background", hex(activity.getColor(R.color.doro_background)), hex(color))
            }
            assumeTrue("this wallpaper's Default background is Doro's: (c)'s pixel change is invisible", visible)
        }

        /** I-72 (f): Ark tints the lock screen's logo with its `primary`, and none of the logo's own purple is left. */
        @Test
        fun theLockScreenLogo_isTintedWithArksPrimary() {
            val logo = lockScreenLogo(AppTheme.Ark)

            assertAtLeast(100, "px of Ark's primary in the logo", logo.count(themeScheme(AppTheme.Ark).primary))
            assertEquals("px of the logo's own purple", 0, logo.count(LOGO_PURPLE))
        }

        /** I-72 (f): Default draws the logo in its own `#6750A4`, as before the themes. */
        @Test
        fun theLockScreenLogo_keepsItsOwnPurple_inDefault() {
            assertAtLeast(100, "px of the logo's own purple", lockScreenLogo(AppTheme.Default).count(LOGO_PURPLE))
        }

        /**
         * I-72 (g): Ark marks today in its `tertiary`. Another day is selected, so today's ring shows, and no note is
         * dated today, so the cell has no has-notes dot (which stays `primary`).
         */
        @Test
        fun theCalendarsTodayMarks_takeArksTertiary() {
            val cell = calendarTodayCell(AppTheme.Ark)

            val ark = themeScheme(AppTheme.Ark)
            assertAtLeast(50, "px of Ark's tertiary in today's cell", cell.count(ark.tertiary))
            assertEquals("px of Ark's primary in today's cell", 0, cell.count(ark.primary))
        }

        /** I-72 (g): Default keeps `primary` for the today marks. */
        @Test
        fun theCalendarsTodayMarks_stayPrimary_inDefault() {
            val cell = calendarTodayCell(AppTheme.Default)

            assertAtLeast(50, "px of Default's primary in today's cell", cell.count(themeScheme().primary))
        }

        /**
         * I-72 (h): Doro marks today in the editor's date picker in its `tertiary`. M3's picker takes today from the
         * system clock, not from `AppTime`, so the app's clock is set to the phone's: the picker of a new note, which
         * has no date, then opens on today's month with no day selected, and today's day shows its ring. A run that
         * crosses midnight no longer has the two clocks on one day, so it is reported as skipped.
         */
        @Test
        fun theEditorsDatePicker_marksTodayInDorosTertiary() {
            val day = LocalDate.now()
            time.setZone(ZoneId.systemDefault())
            time.setWallClock(Instant.now())
            startWith(settings = { setTheme(AppTheme.Doro) })
            editor.createNote()
            val pickersToday = isPickersToday()

            ui.click(EDITOR_DATE)
            compose.waitUntil("the picker's today", GateUi.TIMEOUT_MS) {
                LocalDate.now() != day || compose.onAllNodes(pickersToday).fetchSemanticsNodes().isNotEmpty()
            }
            assumeTrue("the run crossed midnight", LocalDate.now() == day)
            compose.waitForIdle()
            val cell = compose.onNode(pickersToday).captureToImage().toPixelMap()
            assumeTrue("the run crossed midnight", LocalDate.now() == day)

            val doro = themeScheme(AppTheme.Doro)
            assertAtLeast(20, "px of Doro's tertiary in the picker's today", cell.count(doro.tertiary))
        }

        /** The lock screen's logo after a cold start through the real gate with [theme] stored. */
        private fun lockScreenLogo(theme: AppTheme): PixelMap {
            runBlocking {
                scene.plant(KeyMode.PLAIN, lock = true)
                scene.settings.setTheme(theme)
            }
            scene.coldStart()
            ui.awaitLockScreen()
            compose.waitForIdle()
            return compose.onNodeWithTag(GATE_LOGO).captureToImage().toPixelMap()
        }

        /** Today's cell of the Calendar in day mode, tomorrow selected, with [theme] stored over an empty database. */
        private fun calendarTodayCell(theme: AppTheme): PixelMap {
            startWith(settings = { setTheme(theme) })
            openTab(Perspective.Date)
            ui.awaitTag(dayTag(today + 1))

            compose.onNodeWithTag(dayTag(today + 1)).performClick()
            compose.waitUntil("tomorrow is selected", GateUi.TIMEOUT_MS) {
                compose.onAllNodes(hasTestTag(dayTag(today + 1)) and isSelected()).fetchSemanticsNodes().isNotEmpty()
            }
            compose.waitForIdle()
            return compose.onNodeWithTag(dayTag(today)).captureToImage().toPixelMap()
        }

        private fun composedTheme(): AppTheme? {
            var theme: AppTheme? = null
            scene.onActivity { theme = it.composedTheme }
            return theme
        }

        private companion object {
            const val GATE_LOGO = "gate_logo"
            const val EDITOR_DATE = "editor_date"

            /** The logo's own color, the fill of `ic_launcher_foreground` (ui.md § 10.1). */
            val LOGO_PURPLE = Color(0xFF6750A4)

            val isLoading = describedWith(LOADING)

            /**
             * M3's day button of today in a date picker: its description holds M3's own "Today", read from material3's
             * resources because they follow the phone's language, which the app's English-only strings do not (DEC-55).
             */
            fun isPickersToday(): SemanticsMatcher {
                val todayWord = ApplicationProvider.getApplicationContext<Application>()
                    .getString(MaterialR.string.m3c_date_picker_today_description)
                return SemanticsMatcher("the date picker's today ($todayWord)") { node ->
                    val config = node.config
                    val texts = config.getOrNull(SemanticsProperties.Text).orEmpty().map { it.text } +
                        config.getOrNull(SemanticsProperties.ContentDescription).orEmpty()
                    config.getOrNull(SemanticsProperties.Role) == Role.Button && texts.any { todayWord in it }
                }
            }
        }
    }

    /** Over a scripted gate. */
    @RunWith(AndroidJUnit4::class)
    class ScriptedGate : ScriptedGateComposeTest() {
        /** I-72 (b). */
        @Test
        fun thePasswordScreen_showsTheStoredTheme() {
            runBlocking { scene.settings.setTheme(AppTheme.Doro) }

            scene.launch(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
            ui.awaitPasswordScreen()

            val doro = themeScheme(AppTheme.Doro).surface
            assertColor("the password screen's background", doro, compose.backgroundPixel())
        }
    }
}

/**
 * A pixel of the screen's own background: at the right edge, halfway down, where the gate screens have their side
 * padding and the empty list nothing but its container.
 */
private fun ComposeTestRule.backgroundPixel(): Color {
    val pixels = onRoot().captureToImage().toPixelMap()
    return pixels[pixels.width - 2, pixels.height / 2]
}

/**
 * The window's own drawable under what `DecorView` wraps it in: an `InsetDrawable` for background insets and a
 * `LayerDrawable` with a blur below it (the window's drawable is the top layer).
 */
private fun windowBackground(drawable: Drawable?): Drawable = when (drawable) {
    null -> error("the decor view has no background")
    is InsetDrawable -> windowBackground(drawable.drawable)
    is LayerDrawable -> windowBackground(drawable.getDrawable(drawable.numberOfLayers - 1))
    else -> drawable
}

private fun hex(argb: Int) = "#%08X".format(argb)

/** The number of pixels within 1 of 255 per channel of [color]. */
private fun PixelMap.count(color: Color): Int {
    var count = 0
    for (x in 0 until width) {
        for (y in 0 until height) if (this[x, y].near(color)) count++
    }
    return count
}

private fun assertAtLeast(min: Int, what: String, actual: Int) =
    assertTrue("$what: $actual, expected at least $min", actual >= min)

/** Equal within 1 of 255 per channel, the rounding of a captured pixel. */
private fun Color.near(other: Color): Boolean = listOf(red to other.red, green to other.green, blue to other.blue)
    .all { (a, b) -> abs(a - b) * 255 <= 1.001f }

private fun assertColor(what: String, expected: Color, actual: Color) =
    assertTrue("$what: expected $expected, was $actual", actual.near(expected))

/**
 * The probe of I-72 (a), like L-22's `WindowRecorder`: on the first `MainActivity` created after [register] it counts
 * creations and records [MainActivity.composedTheme] at the first `OnDrawListener` call on the decor view, which only a
 * frame really drawn reaches (the splash's pre-draw hold cancels the others).
 */
private class MainActivityProbe {
    @Volatile var activity: MainActivity? = null
        private set

    @Volatile var createdCount = 0
        private set

    @Volatile var composedAtFirstDraw: AppTheme? = null
        private set

    private val firstDraw = CountDownLatch(1)
    private val application = ApplicationProvider.getApplicationContext<Application>()

    private val callbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) {
            if (activity !is MainActivity) return
            createdCount++
            if (this@MainActivityProbe.activity != null) return
            this@MainActivityProbe.activity = activity
            // Registered before the window is attached: the decor view's floating observer is merged on attach.
            activity.window.decorView.viewTreeObserver.addOnDrawListener {
                if (firstDraw.count > 0) {
                    composedAtFirstDraw = activity.composedTheme
                    firstDraw.countDown()
                }
            }
        }

        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    fun register() = application.registerActivityLifecycleCallbacks(callbacks)

    fun unregister() = application.unregisterActivityLifecycleCallbacks(callbacks)

    fun awaitFirstDraw() =
        check(firstDraw.await(GateUi.TIMEOUT_MS, TimeUnit.MILLISECONDS)) { "MainActivity drew no frame" }
}

package com.doro.organizer.ui.editor

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.doro.organizer.session.GateState
import com.doro.organizer.testing.ScriptedGateComposeTest
import com.doro.organizer.testing.assertTouchTarget
import com.doro.organizer.testing.hasHeadingText
import com.doro.organizer.testing.showDialog
import com.doro.organizer.testing.unclippedTop
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * testing.md I-86 (a), the template dialog alone (ui.md § 8.21, DEC-120 (3), (4); literals copied from ui.md § 11.6
 * and § 6.15): its title is a heading; the six templates in the owner's order, each one merged button with its name and
 * labels and a 48 dp touch target; "Cancel", fixed outside the scrolling list, is displayed with a 48 dp touch target
 * and dismisses; a tap hands over the English outline once.
 */
@RunWith(AndroidJUnit4::class)
class TemplateDialogTest : ScriptedGateComposeTest() {
    /** What the dialog handed over; written on the main thread, read after the UI is idle. */
    private val chosen = mutableListOf<TemplateOutline>()
    private var dismissals = 0

    @Before
    fun showTheDialog() {
        scene.launch(GateState.NeedsPassword(failures = 0, retryAt = 0, couldNotOpen = false))
        ui.awaitPasswordScreen()
        showDialog { TemplateDialog(onChoose = { chosen += it }, onDismiss = { dismissals++ }) }
    }

    @Test
    fun theTitle_isAHeading_andTheSixTemplates_followInOrder_eachOneButtonWithItsNameAndLabels() {
        compose.onNode(hasHeadingText(TITLE)).assertExists()
        compose.onAllNodes(isOption).assertCountEquals(OPTIONS.size)

        // All tops at one scroll offset, before any scroll: a list that scrolls (large font) moves every option.
        val tops = OPTIONS.map { (tag, _) -> compose.onNodeWithTag(tag).unclippedTop() }
        assertEquals("the owner's order", tops.sorted(), tops)
        assertEquals("one option per line", tops.size, tops.toSet().size)

        OPTIONS.forEach { (tag, texts) ->
            compose.onNodeWithTag(tag)
                .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
                .assertTextEquals(*texts.toTypedArray())
                .performScrollTo()
                .assertTouchTarget()
        }
    }

    @Test
    fun cancel_dismisses_andChoosesNothing() {
        // "Cancel" is alone in the confirm slot, outside the scrolling DialogContent, so it stays in view without a
        // scroll (ui.md § 8.1, § 8.21); performScrollTo, and GateUi.click with it, fail on a node with no scrolling
        // ancestor.
        val cancel = compose.onNode(hasText(CANCEL) and hasClickAction() and hasAnyAncestor(hasTestTag(DIALOG)))
        cancel.assertIsDisplayed().assertTouchTarget()
        cancel.performClick()

        compose.runOnIdle {
            assertEquals(1, dismissals)
            assertTrue(chosen.isEmpty())
        }
    }

    @Test
    fun decision_handsOverItsEnglishOutline_once_withTheCursorAfterItsName() {
        ui.click("template_option_Decision")

        compose.runOnIdle {
            assertEquals(listOf(TemplateOutline("Decision – \nDecided: \nContext: \nOptions: ", 11)), chosen)
            assertEquals(0, dismissals)
        }
    }

    private companion object {
        /** The dialog's test tag (ui.md § 12.8). */
        const val DIALOG = "template_dialog"
        const val TITLE = "Choose a template"
        const val CANCEL = "Cancel"

        /** Each option's tag and the texts of its merged node: the name, then the labels joined by ", ". */
        val OPTIONS = listOf(
            "template_option_OneOnOne" to listOf("1:1", "Agreed, Follow-up, Topics"),
            "template_option_Meeting" to listOf("Meeting", "Outcomes, Actions, Purpose"),
            "template_option_Interview" to listOf("Interview", "Key points, Actions, Questions"),
            "template_option_Analysis" to listOf("Analysis", "Recommendation, Summary, Evidence"),
            "template_option_Decision" to listOf("Decision", "Decided, Context, Options"),
            "template_option_Risk" to listOf("Risk", "Mitigation, Impact, Likelihood"),
        )

        val isOption = SemanticsMatcher("a template option") {
            it.config.getOrNull(SemanticsProperties.TestTag)?.startsWith("template_option_") == true
        }
    }
}

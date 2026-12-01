package com.doro.organizer.ui.editor

import com.doro.organizer.R
import com.doro.organizer.architecture.SourceTree
import com.doro.organizer.model.LINE_BREAK
import com.doro.organizer.model.NoteRow
import com.doro.organizer.ui.common.toRowUi
import com.doro.organizer.ui.theme.ResXml
import com.doro.organizer.ui.theme.elements
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testing.md I-84, the built-in templates (DEC-120 (2), (4); ui.md § 6.15, § 11.6): the table in the owner's order,
 * its texts in `values/strings.xml` verbatim, the outline each one builds from them, and the row a saved template note
 * shows (DEC-39).
 */
class NoteTemplatesTest {
    /** Every `<string>` of `values/strings.xml` by name, as written: quotes and escapes not resolved. */
    private val strings: Map<String, String> = ResXml.parse(SourceTree.srcRoot.resolve("main/res/values/strings.xml"))
        .elements()
        .filter { it.tagName == "string" }
        .associate { it.getAttribute("name") to it.textContent }

    @Test
    fun theTable_holdsTheSixTemplatesInTheOwnersOrder_eachWithItsNameAndThreeLabels() {
        assertEquals(
            listOf(
                Triple(
                    "OneOnOne",
                    R.string.template_name_one_on_one,
                    listOf(
                        R.string.template_label_agreed,
                        R.string.template_label_follow_up,
                        R.string.template_label_topics,
                    ),
                ),
                Triple(
                    "Meeting",
                    R.string.template_name_meeting,
                    listOf(
                        R.string.template_label_outcomes,
                        R.string.template_label_actions,
                        R.string.template_label_purpose,
                    ),
                ),
                Triple(
                    "Interview",
                    R.string.template_name_interview,
                    listOf(
                        R.string.template_label_key_points,
                        R.string.template_label_actions,
                        R.string.template_label_questions,
                    ),
                ),
                Triple(
                    "Analysis",
                    R.string.template_name_analysis,
                    listOf(
                        R.string.template_label_recommendation,
                        R.string.template_label_summary,
                        R.string.template_label_evidence,
                    ),
                ),
                Triple(
                    "Decision",
                    R.string.template_name_decision,
                    listOf(
                        R.string.template_label_decided,
                        R.string.template_label_context,
                        R.string.template_label_options,
                    ),
                ),
                Triple(
                    "Risk",
                    R.string.template_name_risk,
                    listOf(
                        R.string.template_label_mitigation,
                        R.string.template_label_impact,
                        R.string.template_label_likelihood,
                    ),
                ),
            ),
            BuiltInTemplate.entries.map { Triple(it.name, it.nameRes, it.labelRes) },
        )
    }

    /** The owner's answers (a) and (c) of DEC-120 (2) and the two line formats of ui.md § 11.6, quotes and U+2013. */
    @Test
    fun theStrings_areTheTableTexts_verbatim() {
        val expected = mapOf(
            "template_dialog_title" to "Choose a template",
            "template_title_line" to "\"%1\$s – \"",
            "template_label_line" to "\"%1\$s: \"",
            "template_name_one_on_one" to "1:1",
            "template_name_meeting" to "Meeting",
            "template_name_interview" to "Interview",
            "template_name_analysis" to "Analysis",
            "template_name_decision" to "Decision",
            "template_name_risk" to "Risk",
            "template_label_agreed" to "Agreed",
            "template_label_follow_up" to "Follow-up",
            "template_label_topics" to "Topics",
            "template_label_outcomes" to "Outcomes",
            "template_label_actions" to "Actions",
            "template_label_purpose" to "Purpose",
            "template_label_key_points" to "Key points",
            "template_label_questions" to "Questions",
            "template_label_recommendation" to "Recommendation",
            "template_label_summary" to "Summary",
            "template_label_evidence" to "Evidence",
            "template_label_decided" to "Decided",
            "template_label_context" to "Context",
            "template_label_options" to "Options",
            "template_label_mitigation" to "Mitigation",
            "template_label_impact" to "Impact",
            "template_label_likelihood" to "Likelihood",
        )

        assertEquals(expected, expected.keys.associateWith { strings[it] })
    }

    @Test
    fun anOutline_isTheTitleLineAndEachLabelLine_onLinesOfTheirOwn_withTheCursorAfterTheTitleLine() {
        val outline = templateOutline("Decision – ", listOf("Decided: ", "Context: ", "Options: "))

        assertEquals(TemplateOutline("Decision – \nDecided: \nContext: \nOptions: ", 11), outline)
    }

    @Test
    fun everyEnglishOutline_isOneTitleLineAndThreeLabelLines_noTrailingBreak_atMost49Characters() {
        val outlines = BuiltInTemplate.entries.map(::englishOutline)

        assertEquals(
            listOf(
                TemplateOutline("1:1 – \nAgreed: \nFollow-up: \nTopics: ", 6),
                TemplateOutline("Meeting – \nOutcomes: \nActions: \nPurpose: ", 10),
                TemplateOutline("Interview – \nKey points: \nActions: \nQuestions: ", 12),
                TemplateOutline("Analysis – \nRecommendation: \nSummary: \nEvidence: ", 11),
                TemplateOutline("Decision – \nDecided: \nContext: \nOptions: ", 11),
                TemplateOutline("Risk – \nMitigation: \nImpact: \nLikelihood: ", 7),
            ),
            outlines,
        )
        for ((template, outline) in BuiltInTemplate.entries.zip(outlines)) {
            val titleLine = formatted("template_title_line", english(template.nameRes))
            assertEquals("$template: line 1", titleLine, outline.text.substringBefore(LINE_BREAK))
            assertEquals("$template: line breaks", 3, outline.text.count { it == LINE_BREAK })
            assertFalse("$template: a trailing line break", outline.text.endsWith(LINE_BREAK))
            assertEquals("$template: cursor", titleLine.length, outline.cursor)
            assertTrue("$template: ${outline.text.length} characters", outline.text.length <= 49)
        }
        assertEquals("the longest, Analysis", 49, outlines.maxOf { it.text.length })
    }

    @Test
    fun aSavedTemplateNote_showsItsNameAsTheTitle_andItsLabelsBelow_andATopicJoinsTheName() {
        val decision = englishOutline(BuiltInTemplate.Decision).text
        val today = LocalDate.of(2026, 11, 17)

        val untouched = row(decision).toRowUi(today)
        val filled = row(decision.replaceFirst("– ", "– Budget")).toRowUi(today)

        assertEquals("Decision –", untouched.title)
        assertEquals("Decided:\nContext:\nOptions:", untouched.body)
        assertEquals("Decision – Budget", filled.title)
    }

    /** [template]'s outline from the English resources, as the dialog builds it from the resolved strings. */
    private fun englishOutline(template: BuiltInTemplate): TemplateOutline = templateOutline(
        formatted("template_title_line", english(template.nameRes)),
        template.labelRes.map { formatted("template_label_line", english(it)) },
    )

    /** The English text of the string [id], found by its resource name. */
    private fun english(id: Int): String = text(R.string::class.java.fields.single { it.getInt(null) == id }.name)

    /** The format [name] applied to [argument], as `stringResource(name, argument)` does. */
    private fun formatted(name: String, argument: String): String = text(name).format(argument)

    /** The string [name] as aapt compiles it: one pair of quotes around the whole text kept its edge spaces. */
    private fun text(name: String): String = checkNotNull(strings[name]) { "no string $name" }.removeSurrounding("\"")

    private fun row(preview: String) = NoteRow(
        id = 1,
        preview = preview,
        date = null,
        checked = false,
        checkedAt = null,
        createdAt = 1,
        updatedAt = 1,
        persons = emptyList(),
        projects = emptyList(),
    )
}

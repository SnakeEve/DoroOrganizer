package com.doro.organizer.ui.editor

import androidx.annotation.StringRes
import com.doro.organizer.R
import com.doro.organizer.model.LINE_BREAK

/**
 * The built-in note templates (DEC-120 (2), ui.md § 6.15), in the owner's order: a name and three labels each, the
 * outcome first. Names and labels are resources, resolved where the dialog shows them (DEC-120 (4)).
 */
internal enum class BuiltInTemplate(@StringRes val nameRes: Int, val labelRes: List<Int>) {
    OneOnOne(
        R.string.template_name_one_on_one,
        listOf(R.string.template_label_agreed, R.string.template_label_follow_up, R.string.template_label_topics),
    ),
    Meeting(
        R.string.template_name_meeting,
        listOf(R.string.template_label_outcomes, R.string.template_label_actions, R.string.template_label_purpose),
    ),
    Interview(
        R.string.template_name_interview,
        listOf(R.string.template_label_key_points, R.string.template_label_actions, R.string.template_label_questions),
    ),
    Analysis(
        R.string.template_name_analysis,
        listOf(
            R.string.template_label_recommendation,
            R.string.template_label_summary,
            R.string.template_label_evidence,
        ),
    ),
    Decision(
        R.string.template_name_decision,
        listOf(R.string.template_label_decided, R.string.template_label_context, R.string.template_label_options),
    ),
    Risk(
        R.string.template_name_risk,
        listOf(R.string.template_label_mitigation, R.string.template_label_impact, R.string.template_label_likelihood),
    ),
}

/**
 * A template's outline as a pick puts it into the content (DEC-120 (4)): [text] and the [cursor] placed after it.
 * The text never prints: wave B's own templates make it user text (rule 2).
 */
internal data class TemplateOutline(val text: String, val cursor: Int) {
    init {
        require(cursor in 0..text.length)
    }

    override fun toString() = "TemplateOutline(length=${text.length}, cursor=$cursor)" // DEC-70
}

/**
 * The outline of [titleLine] and [labelLines] (ui.md § 6.15): each label line on its own line after the title line,
 * no line break after the last; the cursor at the end of the title line, so the topic typed next joins the name in
 * the row title (DEC-39).
 */
internal fun templateOutline(titleLine: String, labelLines: List<String>): TemplateOutline = TemplateOutline(
    text = buildString {
        append(titleLine)
        labelLines.forEach { append(LINE_BREAK).append(it) }
    },
    cursor = titleLine.length,
)

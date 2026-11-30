package com.doro.organizer.core.launcher

import com.doro.organizer.architecture.SourceTree
import com.doro.organizer.model.AppIcon
import com.doro.organizer.ui.theme.ResXml
import com.doro.organizer.ui.theme.android
import com.doro.organizer.ui.theme.elements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

/**
 * testing.md I-81, the launcher entries of the source manifest (DEC-119 (3), SPEC V49): exactly the aliases that
 * [aliasOf] names, after `MainActivity`, enabled as [MANIFEST_ENABLED] says, with their icons and one MAIN/LAUNCHER
 * filter each; `MainActivity` has none. The merged release manifest is the `manifest` gate's (testing.md § 9).
 */
class LauncherEntriesTest {
    private val application = ResXml.parse(SourceTree.srcRoot.resolve("main/AndroidManifest.xml")).elements()
        .single { it.tagName == "application" }
    private val components = application.elements().filter { it.tagName == "activity" || it.tagName == "activity-alias" }

    @Test
    fun exactlyTheTwoAliases_followMainActivity() {
        val mainActivity = components.indexOfFirst { it.qualifiedName() == MAIN_ACTIVITY }
        val aliases = components.filter { it.tagName == "activity-alias" }

        assertEquals(AppIcon.entries.map(::aliasOf), aliases.map { it.qualifiedName() })
        assertEquals("components: ${components.map { it.qualifiedName() }}", 0, mainActivity)
    }

    @Test
    fun eachAlias_isAPlainLauncherEntryOfMainActivity_withItsIconsAndManifestState() {
        for (icon in AppIcon.entries) {
            val alias = aliasOf(icon).let { name -> components.single { it.qualifiedName() == name } }
            val (launcherIcon, roundIcon) = ICONS.getValue(icon)

            assertEquals("$icon enabled", (icon in MANIFEST_ENABLED).toString(), alias.android("enabled"))
            assertEquals("$icon exported", "true", alias.android("exported"))
            assertEquals("$icon target", ".MainActivity", alias.android("targetActivity"))
            assertEquals("$icon icon", launcherIcon, alias.android("icon"))
            assertEquals("$icon round icon", roundIcon, alias.android("roundIcon"))
            for (attribute in listOf("label", "permission")) assertNull("$icon $attribute", alias.android(attribute))
            assertEquals("$icon children", listOf("intent-filter"), alias.children().map { it.tagName })
            assertEquals(
                "$icon filter",
                listOf("action" to ACTION_MAIN, "category" to CATEGORY_LAUNCHER),
                alias.children().single().children().map { it.tagName to it.android("name") },
            )
        }
        assertEquals(setOf(AppIcon.Default), MANIFEST_ENABLED)
    }

    @Test
    fun mainActivity_isExportedWithoutAnIntentFilter() {
        val activity = components.single { it.qualifiedName() == MAIN_ACTIVITY }

        assertEquals("true", activity.android("exported"))
        assertTrue("MainActivity children: ${activity.children().map { it.tagName }}", activity.children().isEmpty())
    }

    @Test
    fun theApplication_keepsItsIcons_andResetsTheAliasesWithItsData() {
        assertEquals("@mipmap/ic_launcher", application.android("icon"))
        assertEquals("@mipmap/ic_launcher_round", application.android("roundIcon"))
        assertEquals("true", application.android("resetEnabledSettingsOnAppDataCleared"))
    }

    private fun Element.qualifiedName(): String = android("name")!!.let { if (it.startsWith(".")) NAMESPACE + it else it }

    private fun Element.children(): List<Element> = elements().drop(1).filter { it.parentNode == this }

    private companion object {
        const val NAMESPACE = "com.doro.organizer"
        const val MAIN_ACTIVITY = "$NAMESPACE.MainActivity"
        const val ACTION_MAIN = "android.intent.action.MAIN"
        const val CATEGORY_LAUNCHER = "android.intent.category.LAUNCHER"

        /** DEC-119 (3): each alias's icon and round icon. */
        val ICONS = mapOf(
            AppIcon.Default to ("@mipmap/ic_launcher" to "@mipmap/ic_launcher_round"),
            AppIcon.Doro to ("@mipmap/ic_launcher_doro" to "@mipmap/ic_launcher_doro_round"),
        )
    }
}

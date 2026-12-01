package com.doro.organizer.ui.settings

import com.doro.organizer.model.AppIcon
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** The saved form of the Settings dialog (ui.md § 9.8): every dialog survives the String key, unknown keys open none. */
class SettingsDialogKeyTest {
    private val every = listOf(
        SettingsDialog.PlainBackupWarning(share = false),
        SettingsDialog.PlainBackupWarning(share = true),
        SettingsDialog.BackupPassword(share = false),
        SettingsDialog.BackupPassword(share = true),
        SettingsDialog.BackupOffer,
        SettingsDialog.LockOnPassword,
        SettingsDialog.SlotSetupPassword,
        SettingsDialog.LockOffPassword,
        SettingsDialog.Notices,
        SettingsDialog.Theme,
        SettingsDialog.AppIconList,
    ) + KeyFlow.entries.map(SettingsDialog::KeyChange) + AppIcon.entries.map(SettingsDialog::AppIconConfirm)

    @Test
    fun everyDialog_survivesItsKey() {
        for (dialog in every) assertEquals(dialog, settingsDialogOf(dialog.toKey()))
        assertEquals("distinct keys", every.size, every.map { it.toKey() }.toSet().size)
    }

    @Test
    fun aMissingOrUnknownKey_opensNoDialog() {
        val unknown = listOf(
            null, "", "Gone", "KeyChange:Gone", "BackupPassword:", "PlainBackupWarning:elsewhere",
            // An app icon key is case-sensitive, and an unknown one is no Default (unlike AppIcon.fromKey).
            "AppIconConfirm:ark", "AppIconConfirm:", "AppIconConfirm", "AppIconConfirm:Doro",
        )
        for (key in unknown) assertNull(key, settingsDialogOf(key))
    }

    @Test
    fun keysHoldNoFieldContent() {
        assertEquals("KeyChange:SetPassword", SettingsDialog.KeyChange(KeyFlow.SetPassword).toKey())
        assertEquals("BackupPassword:share", SettingsDialog.BackupPassword(share = true).toKey())
        assertEquals("Theme", SettingsDialog.Theme.toKey())
        assertEquals("AppIconList", SettingsDialog.AppIconList.toKey())
        assertEquals("AppIconConfirm:default", SettingsDialog.AppIconConfirm(AppIcon.Default).toKey())
        assertEquals("AppIconConfirm:doro", SettingsDialog.AppIconConfirm(AppIcon.Doro).toKey())
    }
}

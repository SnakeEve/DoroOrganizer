package com.doro.organizer.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** testing.md I-70, the stored theme keys (DEC-117 (1), SPEC V45): frozen literals, anything else reads as Default. */
class AppThemeTest {
    @Test
    fun theKeys_areFrozen() {
        assertEquals("default", AppTheme.Default.key)
        assertEquals("ark", AppTheme.Ark.key)
        assertEquals("doro", AppTheme.Doro.key)
        assertEquals(listOf(AppTheme.Default, AppTheme.Ark, AppTheme.Doro), AppTheme.entries)
    }

    @Test
    fun fromKey_readsEachStoredKey() {
        assertEquals(AppTheme.Default, AppTheme.fromKey("default"))
        assertEquals(AppTheme.Ark, AppTheme.fromKey("ark"))
        assertEquals(AppTheme.Doro, AppTheme.fromKey("doro"))
    }

    @Test
    fun fromKey_readsAbsentOrUnknownAsDefault() {
        for (key in listOf(null, "", "Ark", "neon")) assertEquals("key $key", AppTheme.Default, AppTheme.fromKey(key))
    }
}

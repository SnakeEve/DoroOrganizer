package com.doro.organizer.model

import org.junit.Assert.assertEquals
import org.junit.Test

/** testing.md I-81, the stored app-icon keys (DEC-119 (1), SPEC V49): frozen literals, anything else reads as Default. */
class AppIconTest {
    @Test
    fun theKeys_areFrozen() {
        assertEquals("default", AppIcon.Default.key)
        assertEquals("doro", AppIcon.Doro.key)
        assertEquals(listOf(AppIcon.Default, AppIcon.Doro), AppIcon.entries)
    }

    @Test
    fun fromKey_readsEachStoredKey() {
        assertEquals(AppIcon.Default, AppIcon.fromKey("default"))
        assertEquals(AppIcon.Doro, AppIcon.fromKey("doro"))
    }

    @Test
    fun fromKey_readsAbsentOrUnknownAsDefault() {
        for (key in listOf(null, "", "Doro", "ark")) assertEquals("key $key", AppIcon.Default, AppIcon.fromKey(key))
    }
}

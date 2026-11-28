package com.doro.organizer.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.doro.organizer.model.AppTheme
import java.lang.reflect.Method
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * testing.md I-70, the schemes: Ark's and Doro's four schemes set every role of material3 1.4.0 to ui.md § 13.1's
 * value (DEC-117 (3)), hold the owner's colors (DEC-117 (2)), and `colorSchemeOf` picks them while Default stays
 * DEC-56's dynamic or baseline scheme; `accentsOf` gives each theme its accents (DEC-117 (6)). The 192 values are
 * literals here, so an edited scheme or table fails.
 */
class ThemeSchemesTest {
    private val schemes = listOf("ArkLight" to ArkLight, "ArkDark" to ArkDark, "DoroLight" to DoroLight, "DoroDark" to DoroDark)

    @Test
    fun theRoleList_isEveryColorRoleOfTheLibrary() {
        assertEquals(48, COLOR_ROLES.size)
        assertEquals(COLOR_ROLES.map { it.first }.sorted(), libraryGetters().keys.sorted())
        assertEquals(COLOR_ROLES.map { it.first }, TABLE.map { it.role })
    }

    @Test
    fun everyRoleAccessor_readsItsOwnRole() {
        // 48 distinct colors, so an accessor bound to another role (background for surface) cannot pass.
        val longType = Long::class.javaPrimitiveType
        val constructor = ColorScheme::class.java.constructors.single { ctor ->
            ctor.parameterCount == 49 && ctor.parameterTypes.take(48).all { it == longType }
        }
        val values = List(48) { Color(0xFF000000 + it).value.toLong() }
        val scheme = constructor.newInstance(*values.toTypedArray(), null) as ColorScheme
        val getters = libraryGetters()

        assertEquals(48, getters.values.map { it.invoke(scheme) }.toSet().size)
        for ((role, get) in COLOR_ROLES) {
            assertEquals(role, getters.getValue(role).invoke(scheme), get(scheme).value.toLong())
        }
    }

    @Test
    fun everyRole_isOpaque_andSpecified() {
        val problems = schemes.flatMap { (name, scheme) ->
            COLOR_ROLES.mapNotNull { (role, get) ->
                val color = get(scheme)
                "$name.$role".takeIf { color == Color.Unspecified || color.alpha != 1f }
            }
        }
        assertTrue(problems.joinToString(), problems.isEmpty())
    }

    @Test
    fun everyRole_isTheTableValue() {
        val mismatches = TABLE.flatMap { row ->
            schemes.zip(row.values).mapNotNull { (named, expected) ->
                val actual = named.second.role(row.role)
                "${named.first}.${row.role} = ${hex(actual)}, table ${hex(expected)}".takeIf { actual != expected }
            }
        }
        assertEquals(192, TABLE.size * schemes.size)
        assertTrue(mismatches.joinToString("\n"), mismatches.isEmpty())
    }

    @Test
    fun theTwelveFixedRoles_areEqualInLightAndDark() {
        val fixed = COLOR_ROLES.filter { "Fixed" in it.first }
        assertEquals(12, fixed.size)
        for ((role, get) in fixed) {
            assertEquals("Ark $role", get(ArkLight), get(ArkDark))
            assertEquals("Doro $role", get(DoroLight), get(DoroDark))
        }
    }

    @Test
    fun arksFixedPrimary_isItsNightCyan() {
        assertEquals(ArkDark.primary, ArkLight.primaryFixedDim)
        assertEquals(ArkDark.primary, ArkLight.inversePrimary)
    }

    @Test
    fun theOwnersColors() {
        assertEquals(Color(0xFF006495), ArkLight.primary)
        assertEquals(Color(0xFF47D6FD), ArkDark.primary)
        assertEquals(Color(0xFF685589), DoroLight.tertiary)
        assertEquals(Color(0xFFD2BCF7), DoroDark.tertiary)
    }

    @Test
    fun default_withoutDynamicColor_isTheBaseline() {
        assertSameRoles(lightColorScheme(), colorSchemeOf(AppTheme.Default, dark = false, dynamic = null))
        assertSameRoles(darkColorScheme(), colorSchemeOf(AppTheme.Default, dark = true, dynamic = null))
    }

    @Test
    fun default_withDynamicColor_isTheDynamicScheme() {
        for (dark in listOf(false, true)) {
            val dynamic = RecordingDynamic()

            assertSame(dynamic.scheme, colorSchemeOf(AppTheme.Default, dark, dynamic::invoke))
            assertEquals(1, dynamic.calls)
        }
    }

    @Test
    fun arkAndDoro_takeTheirFixedScheme_andIgnoreDynamicColor() {
        val expected = mapOf(
            (AppTheme.Ark to false) to ArkLight,
            (AppTheme.Ark to true) to ArkDark,
            (AppTheme.Doro to false) to DoroLight,
            (AppTheme.Doro to true) to DoroDark,
        )
        for ((key, scheme) in expected) {
            val (theme, dark) = key
            val dynamic = RecordingDynamic()

            assertSame("$theme dark=$dark", scheme, colorSchemeOf(theme, dark, dynamic::invoke))
            assertSame("$theme dark=$dark", scheme, colorSchemeOf(theme, dark, null))
            assertEquals(0, dynamic.calls)
        }
    }

    @Test
    fun default_keepsTheLogosOwnColor_andMarksTodayInPrimary() {
        val baseline = listOf("lightColorScheme()" to lightColorScheme(), "darkColorScheme()" to darkColorScheme())
        for ((name, scheme) in schemes + baseline) {
            val expected = ThemeAccents(logoTint = Color.Unspecified, today = scheme.primary)
            assertEquals(name, expected, accentsOf(AppTheme.Default, scheme))
        }
    }

    @Test
    fun arkAndDoro_tintTheLogoInPrimary_andMarkTodayInTertiary() {
        val cases = listOf(
            Triple("ArkLight", AppTheme.Ark, ArkLight),
            Triple("ArkDark", AppTheme.Ark, ArkDark),
            Triple("DoroLight", AppTheme.Doro, DoroLight),
            Triple("DoroDark", AppTheme.Doro, DoroDark),
        )
        for ((name, theme, scheme) in cases) {
            // Distinct roles, so an accent read from the wrong one fails.
            assertNotEquals(name, scheme.primary, scheme.tertiary)
            val expected = ThemeAccents(logoTint = scheme.primary, today = scheme.tertiary)
            assertEquals(name, expected, accentsOf(theme, scheme))
        }
    }

    /** A dynamic scheme that counts its calls; its own primary tells it apart from the other schemes. */
    private class RecordingDynamic {
        val scheme = lightColorScheme(primary = Color(0xFF123456))
        var calls = 0
            private set

        fun invoke(): ColorScheme {
            calls++
            return scheme
        }
    }

    private fun assertSameRoles(expected: ColorScheme, actual: ColorScheme) {
        for ((role, get) in COLOR_ROLES) assertEquals(role, get(expected), get(actual))
    }

    /** The library's color getters by role name; Kotlin mangles a getter of a value class, as in `getPrimary-0d7_KjU`. */
    private fun libraryGetters(): Map<String, Method> = ColorScheme::class.java.methods
        .filter { it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType && it.name.startsWith("get") }
        .associateBy { it.name.removePrefix("get").substringBefore('-').replaceFirstChar(Char::lowercaseChar) }

    private fun hex(color: Color) = "#%08X".format(color.toArgb())

    /** One row of ui.md § 13.1: a role and its value in each scheme, in the order of [schemes]. */
    private class Row(val role: String, arkLight: Long, arkDark: Long, doroLight: Long, doroDark: Long) {
        val values = listOf(arkLight, arkDark, doroLight, doroDark).map(::Color)
    }

    private companion object {
        /** ui.md § 13.1, copied: role, ArkLight, ArkDark, DoroLight, DoroDark. */
        val TABLE = listOf(
            Row("primary", 0xFF006495, 0xFF47D6FD, 0xFF96416B, 0xFFFEB1D1),
            Row("onPrimary", 0xFFFFFFFF, 0xFF003543, 0xFFFFFFFF, 0xFF5C113B),
            Row("primaryContainer", 0xFFC6E7FF, 0xFF004E5F, 0xFFFEB1D1, 0xFF792952),
            Row("onPrimaryContainer", 0xFF004B71, 0xFFB0ECFF, 0xFF5C113B, 0xFFFFD8E6),
            Row("inversePrimary", 0xFF47D6FD, 0xFF006495, 0xFFFEB1D1, 0xFF96416B),
            Row("secondary", 0xFF455F86, 0xFFABC8F4, 0xFF785668, 0xFFE5BBD0),
            Row("onSecondary", 0xFFFFFFFF, 0xFF193054, 0xFFFFFFFF, 0xFF442738),
            Row("secondaryContainer", 0xFFD2E4FF, 0xFF2E476C, 0xFFFFD8EA, 0xFF5D3D4E),
            Row("onSecondaryContainer", 0xFF2E476C, 0xFFD2E4FF, 0xFF442738, 0xFFFFD8EA),
            Row("tertiary", 0xFF745B00, 0xFFEAC24D, 0xFF685589, 0xFFD2BCF7),
            Row("onTertiary", 0xFFFFFFFF, 0xFF3D2F00, 0xFFFFFFFF, 0xFF382757),
            Row("tertiaryContainer", 0xFFFFE08B, 0xFF584400, 0xFFEBDCFF, 0xFF4F3E70),
            Row("onTertiaryContainer", 0xFF584400, 0xFFFFE08B, 0xFF382757, 0xFFEBDCFF),
            Row("background", 0xFFF7F9FE, 0xFF0D131F, 0xFFFFF8F8, 0xFF191114),
            Row("onBackground", 0xFF1A1C1E, 0xFFE0E3E7, 0xFF21191C, 0xFFEEDFE2),
            Row("surface", 0xFFF7F9FE, 0xFF0D131F, 0xFFFFF8F8, 0xFF191114),
            Row("onSurface", 0xFF1A1C1E, 0xFFE0E3E7, 0xFF21191C, 0xFFEEDFE2),
            Row("surfaceVariant", 0xFFDAE3F0, 0xFF3D4757, 0xFFF6DCE4, 0xFF544249),
            Row("onSurfaceVariant", 0xFF404752, 0xFFBFC7D4, 0xFF544249, 0xFFD9C0C8),
            Row("surfaceTint", 0xFF006495, 0xFF47D6FD, 0xFF96416B, 0xFFFEB1D1),
            Row("inverseSurface", 0xFF2F3033, 0xFFE0E3E7, 0xFF372E31, 0xFFEEDFE2),
            Row("inverseOnSurface", 0xFFEEF1F5, 0xFF29313E, 0xFFFDEDF1, 0xFF372E31),
            Row("error", 0xFFBD0F18, 0xFFFFB4AA, 0xFFBA1A1A, 0xFFFFB4AB),
            Row("onError", 0xFFFFFFFF, 0xFF690006, 0xFFFFFFFF, 0xFF690005),
            Row("errorContainer", 0xFFFFDAD5, 0xFF93000C, 0xFFFFDAD6, 0xFF93000A),
            Row("onErrorContainer", 0xFF93000C, 0xFFFFDAD5, 0xFF690005, 0xFFFFDAD6),
            Row("outline", 0xFF707883, 0xFF8692A3, 0xFF867279, 0xFFA18B92),
            Row("outlineVariant", 0xFFBFC7D4, 0xFF3D4757, 0xFFD9C0C8, 0xFF544249),
            Row("scrim", 0xFF000000, 0xFF000000, 0xFF000000, 0xFF000000),
            Row("surfaceBright", 0xFFF7F9FE, 0xFF323947, 0xFFFFF8F8, 0xFF40373A),
            Row("surfaceContainer", 0xFFECEEF2, 0xFF19202C, 0xFFFAEAEE, 0xFF251D20),
            Row("surfaceContainerHigh", 0xFFE6E8EC, 0xFF232A37, 0xFFF4E4E8, 0xFF30282B),
            Row("surfaceContainerHighest", 0xFFE0E3E7, 0xFF2E3542, 0xFFEEDFE2, 0xFF3B3235),
            Row("surfaceContainerLow", 0xFFF1F4F8, 0xFF151C28, 0xFFFFF0F3, 0xFF21191C),
            Row("surfaceContainerLowest", 0xFFFFFFFF, 0xFF080E19, 0xFFFFFFFF, 0xFF130C0F),
            Row("surfaceDim", 0xFFD8DADE, 0xFF0D131F, 0xFFE6D7DA, 0xFF191114),
            Row("primaryFixed", 0xFFB0ECFF, 0xFFB0ECFF, 0xFFFFD8E6, 0xFFFFD8E6),
            Row("primaryFixedDim", 0xFF47D6FD, 0xFF47D6FD, 0xFFFEB1D1, 0xFFFEB1D1),
            Row("onPrimaryFixed", 0xFF001F28, 0xFF001F28, 0xFF3D0024, 0xFF3D0024),
            Row("onPrimaryFixedVariant", 0xFF004E5F, 0xFF004E5F, 0xFF792952, 0xFF792952),
            Row("secondaryFixed", 0xFFD2E4FF, 0xFFD2E4FF, 0xFFFFD8EA, 0xFFFFD8EA),
            Row("secondaryFixedDim", 0xFFABC8F4, 0xFFABC8F4, 0xFFE5BBD0, 0xFFE5BBD0),
            Row("onSecondaryFixed", 0xFF051B3C, 0xFF051B3C, 0xFF2D1322, 0xFF2D1322),
            Row("onSecondaryFixedVariant", 0xFF2E476C, 0xFF2E476C, 0xFF5D3D4E, 0xFF5D3D4E),
            Row("tertiaryFixed", 0xFFFFE08B, 0xFFFFE08B, 0xFFEBDCFF, 0xFFEBDCFF),
            Row("tertiaryFixedDim", 0xFFEAC24D, 0xFFEAC24D, 0xFFD2BCF7, 0xFFD2BCF7),
            Row("onTertiaryFixed", 0xFF241A00, 0xFF241A00, 0xFF231141, 0xFF231141),
            Row("onTertiaryFixedVariant", 0xFF584400, 0xFF584400, 0xFF4F3E70, 0xFF4F3E70),
        )
    }
}

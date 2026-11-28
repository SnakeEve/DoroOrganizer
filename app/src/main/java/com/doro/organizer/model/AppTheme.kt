package com.doro.organizer.model

/**
 * The color theme the user chose (DEC-117 (1)). [key] is the stored value of the `appearance.theme` setting; the
 * keys are frozen, because a renamed key would read back as [Default] (SPEC V45).
 */
enum class AppTheme(val key: String) {
    Default("default"),
    Ark("ark"),
    Doro("doro"),
    ;

    companion object {
        /** The theme stored under [key]; an absent or unknown key, other letter case included, reads as [Default]. */
        fun fromKey(key: String?): AppTheme = entries.firstOrNull { it.key == key } ?: Default
    }
}

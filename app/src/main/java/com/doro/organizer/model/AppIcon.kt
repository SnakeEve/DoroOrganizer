package com.doro.organizer.model

/**
 * The home-screen (launcher) icon the user chose (DEC-119 (1)). [key] is the stored value of the `appearance.app_icon`
 * setting; the keys are frozen, because a renamed key would read back as [Default] (SPEC V49).
 */
enum class AppIcon(val key: String) {
    Default("default"),
    Doro("doro"),
    ;

    companion object {
        /** The icon stored under [key]; an absent or unknown key, other letter case included, reads as [Default]. */
        fun fromKey(key: String?): AppIcon = entries.firstOrNull { it.key == key } ?: Default
    }
}

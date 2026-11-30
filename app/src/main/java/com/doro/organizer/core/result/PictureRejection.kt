package com.doro.organizer.core.result

/** Why a picked background picture was refused (DEC-118 (4), (12)(c)); one text each (ui.md § 11.13). */
enum class PictureRejection {
    /** Over 64 MiB, a side above 16,384 px or more than 100,000,000 px. */
    TooLarge,

    /** A JPEG or PNG by its bytes that does not decode. */
    NotAPicture,

    /** Neither a JPEG nor a PNG by its bytes, or an animated PNG (the owner's answer of 2026-11-29). */
    UnsupportedFormat,
}

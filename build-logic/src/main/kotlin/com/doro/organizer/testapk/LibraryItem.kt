package com.doro.organizer.testapk

/**
 * A library field, method or type that the `benchmark` test-APK keep rules keep (DEC-103 (6)), in the canonical form
 * the `benchmark-keeps` gate prints and `config/benchmark-library-keeps.txt` lists.
 */
internal sealed interface LibraryItem {
    /** The binary name of the class that declares the member, or of the type kept whole (`a.b.C$D`). */
    val owner: String
    val canonical: String
}

/**
 * A field (`int a.b.C.f`) or method (`long a.b.C.m(int,java.lang.String)`, a constructor as `void a.b.C.<init>()`),
 * written as R8 writes it in `mapping.txt`.
 */
internal data class MemberItem(override val owner: String, val type: String, val nameAndArgs: String) : LibraryItem {
    override val canonical: String get() = "$type $owner.$nameAndArgs"

    /** The member as the section of its own class in `mapping.txt` lists it: without the class name. */
    val ownSectionForm: String get() = "$type $nameAndArgs"
}

/** A library type that rule set 2 or 3 of DEC-103 (5) keeps whole; it covers its own members. */
internal data class WholeTypeItem(override val owner: String) : LibraryItem {
    override val canonical: String get() = "$owner { *; }"
}

package com.doro.organizer.testapk

/**
 * The rule of the `benchmark-keeps` gate (DEC-103 (6), [CheckLibraryKeepsTask]): the `benchmark` test-APK keep rules
 * of DEC-103 (5) keep no library member that the release app does not keep, except those that
 * `config/benchmark-library-keeps.txt` lists. Test code that the `benchmark` test APK compiles changes the measured
 * app through those rules (T22's `RangesKt.coerceIn`, BL-11's `LongIterator.nextLong`), so it should call only
 * library members the app keeps anyway, or inline-only functions.
 *
 * The release app keeps a member when the section of the member's own class in R8's `mapping.txt` (format 2.x) lists
 * it as a field line, or as a method line that is not an inlined frame. A member that R8 moved or merged into another
 * class appears there only qualified, in that class's section, so it counts as not kept: a `benchmark` keep pins it in
 * its own class. A library type kept whole is never kept by the release app. `seeds.txt` is not read: it also lists
 * members that R8 removed afterwards.
 */
internal object LibraryKeeps {
    const val GATE = "benchmark-keeps"
    const val LIST = "config/benchmark-library-keeps.txt"

    private const val APP_PACKAGE = "com.doro.organizer."
    private val MODIFIERS = setOf(
        "public", "protected", "private", "static", "final", "abstract", "native", "synchronized", "volatile", "transient", "strictfp",
    )
    private val KEEP_TYPE = Regex("""^-keep (?:class|interface|enum|@interface) (\S+) \{( \*; \})?$""")
    private val MAPPING_SECTION = Regex("""^(\S+) -> (\S+):$""")
    private val MAPPING_FORMAT = Regex("""^#\s*\{.*"id"\s*:\s*"com\.android\.tools\.r8\.mapping".*}$""")
    private val MAPPING_VERSION_2 = Regex(""""version"\s*:\s*"2\.\d+"""")

    /** `[a:b:]type name(args)[:line[:line]] -> residual`; a qualified name is a member of another class. */
    private val MAPPING_METHOD = Regex("""^(?:(\d+:\d+):)?(\S+) ([^\s(]+)\(([^()]*)\)(?::(\d+)(:\d+)?)? -> (\S+)$""")
    private val MAPPING_FIELD = Regex("""^(\S+) ([^\s(]+) -> \S+$""")
    private const val REMOVED_CLASS = "R8\$\$REMOVED\$\$CLASS\$\$"

    /** The items of the generated rules, and the lines the gate cannot read. */
    class RuleItems(val items: List<LibraryItem>, val unreadable: List<String>) {
        val members: List<MemberItem> get() = items.filterIsInstance<MemberItem>()
    }

    /**
     * Reads the items of the `benchmark` rules: every field and method listed in a `-keep` rule of a class outside
     * [APP_PACKAGE], and every such type kept whole (`-keep class X { *; }`), which covers its own members. A type
     * rule without members, `-keeppackagenames` and comments hold no item; any other line is unreadable.
     */
    fun readRules(rules: Sequence<String>): RuleItems {
        val members = mutableListOf<MemberItem>()
        val wholeTypes = mutableSetOf<String>()
        val unreadable = mutableListOf<String>()
        var owner: String? = null
        rules.forEachIndexed { index, raw ->
            val line = raw.trim()
            val blockOwner = owner
            if (blockOwner != null) {
                if (line == "}") {
                    owner = null
                } else {
                    member(blockOwner, line)?.let(members::add) ?: unreadable.add("line ${index + 1}: $line")
                }
                return@forEachIndexed
            }
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("-keeppackagenames ")) return@forEachIndexed
            val rule = KEEP_TYPE.matchEntire(line)
            when {
                rule == null -> unreadable.add("line ${index + 1}: $line")
                rule.groups[2] != null -> wholeTypes.add(rule.groupValues[1])
                else -> owner = rule.groupValues[1]
            }
        }
        owner?.let { unreadable.add("the rule of $it has no closing '}'") }
        val libraryTypes = wholeTypes.filterNot { it.startsWith(APP_PACKAGE) }.map(::WholeTypeItem)
        val libraryMembers = members.filter { !it.owner.startsWith(APP_PACKAGE) && it.owner !in wholeTypes }
        return RuleItems((libraryTypes + libraryMembers).distinct().sortedBy(LibraryItem::canonical), unreadable)
    }

    /**
     * A member line of a `-keep` rule as TraceReferences writes it: modifiers, then `type name;`, `type name(args);`
     * or, for a constructor, `<init>(args);`. Null when it is none of these.
     */
    private fun member(owner: String, line: String): MemberItem? {
        if (!line.endsWith(";")) return null
        val declaration = line.removeSuffix(";")
        val open = declaration.indexOf('(')
        val args = if (open < 0) null else declaration.substring(open)
        if (args != null && (args.indexOf('(', 1) >= 0 || args.indexOf(')') != args.length - 1)) return null
        val words = declaration.substring(0, if (open < 0) declaration.length else open).split(' ').filter(String::isNotEmpty)
            .dropWhile { it in MODIFIERS }
        val (type, name) = when {
            words.size == 2 -> words[0] to words[1]
            words.size == 1 && args != null && words[0] == "<init>" -> "void" to "<init>"
            else -> return null
        }
        if (args == null) return MemberItem(owner, type, name)
        val argTypes = args.substring(1, args.length - 1).split(',').map(String::trim).filter(String::isNotEmpty)
        return MemberItem(owner, type, "$name(${argTypes.joinToString(",")})")
    }

    /** The wanted members that the release `mapping.txt` keeps in their own class, and its lines the gate cannot read. */
    class ReleaseKeeps(val kept: Set<MemberItem>, val unreadable: List<String>)

    /**
     * Reads the release `mapping.txt` for [members] in one pass; null when it does not start with the R8 mapping header
     * of format 2.x, whose inlined frames this reads.
     *
     * An inlined frame is a method line followed by its caller frame: the next method line, comments skipped, with the
     * same minified range and residual name and a single original line. The section of a class that R8 removed keeps
     * nothing. A section header, or a member line of a wanted class, that the gate cannot read is reported, never
     * skipped; the member lines of other classes are not read.
     */
    fun keptMembers(mapping: Sequence<String>, members: Collection<MemberItem>): ReleaseKeeps? {
        val wanted = members.groupBy(MemberItem::owner).mapValues { (_, items) -> items.associateBy(MemberItem::ownSectionForm) }
        val kept = mutableSetOf<MemberItem>()
        val unreadable = mutableListOf<String>()
        var formatSeen = false
        var section: OwnSection? = null
        mapping.forEachIndexed { index, raw ->
            val line = raw.trimEnd()
            when {
                line.isEmpty() -> Unit
                line.startsWith(" ") -> {
                    val member = line.trimStart()
                    if (section?.accept(member) == false) unreadable.add("line ${index + 1}: $member")
                }
                line.startsWith("#") -> if (!formatSeen && isFormat2Header(line)) formatSeen = true
                else -> {
                    if (!formatSeen) return null
                    section?.finish()
                    val header = MAPPING_SECTION.matchEntire(line)
                    if (header == null) unreadable.add("line ${index + 1}: $line")
                    section = header?.destructured?.let { (name, residual) ->
                        wanted[name]?.takeUnless { residual.startsWith(REMOVED_CLASS) }?.let { OwnSection(it, kept) }
                    }
                }
            }
        }
        if (!formatSeen) return null
        section?.finish()
        return ReleaseKeeps(kept, unreadable)
    }

    private fun isFormat2Header(line: String) = MAPPING_FORMAT.matches(line) && MAPPING_VERSION_2.containsMatchIn(line)

    /** The member lines of one class section whose class declares wanted members. */
    private class OwnSection(private val wanted: Map<String, MemberItem>, private val kept: MutableSet<MemberItem>) {
        private class MethodLine(val range: String?, val form: String, val residual: String, val singleOriginalLine: Boolean)

        private var pending: MethodLine? = null

        /** Reads one member line without its indent; false when it is no comment, method or field line. */
        fun accept(line: String): Boolean {
            if (line.startsWith("#")) return true
            val method = MAPPING_METHOD.matchEntire(line)
            if (method != null) {
                val (range, type, name, args, firstLine, secondLine, residual) = method.destructured
                val next = MethodLine(range.ifEmpty { null }, "$type $name($args)", residual, firstLine.isNotEmpty() && secondLine.isEmpty())
                pending?.let { previous ->
                    val isCaller = next.range == previous.range && next.residual == previous.residual && next.singleOriginalLine
                    if (!isCaller) keep(previous.form)
                }
                pending = next
                return true
            }
            val field = MAPPING_FIELD.matchEntire(line) ?: return false
            finish()
            keep("${field.groupValues[1]} ${field.groupValues[2]}")
            return true
        }

        fun finish() {
            pending?.let { keep(it.form) }
            pending = null
        }

        private fun keep(form: String) {
            wanted[form]?.let(kept::add)
        }
    }

    /**
     * Every problem at once: unreadable rule lines, a mapping that is not format 2.x or holds lines the gate cannot read,
     * each item that the release app does not keep and the list does not name, and each list entry that names no item
     * (stale; so is a member entry whose type the rules now keep whole). The release app never keeps a whole library
     * type, so whole-type items are judged without a readable mapping too. Items and entries stand alone on their lines,
     * so they can be copied.
     */
    fun violations(rules: RuleItems, release: ReleaseKeeps?, entries: List<String>): List<String> = buildList {
        rules.unreadable.forEach { add("the benchmark keep rules hold a line the gate cannot read, $it") }
        if (release == null) {
            add("the release mapping.txt is not R8 mapping format 2.x (no header {\"id\":\"com.android.tools.r8.mapping\",\"version\":\"2.…\"}), in which the gate reads inlined frames")
        }
        release?.unreadable?.forEach { add("the release mapping.txt holds a line the gate cannot read, $it") }
        val listed = entries.toSet()
        val unkept = rules.items.filter { item ->
            item.canonical !in listed && when (item) {
                is WholeTypeItem -> true
                is MemberItem -> release != null && item !in release.kept
            }
        }.map(LibraryItem::canonical)
        if (unkept.isNotEmpty()) {
            add(
                "Not listed in $LIST (${unkept.size}; DEC-103 (6)): library members or types that the benchmark test-APK keep " +
                    "rules keep and the release app does not. Test code in perf, testing, sharedTest and androidTestRelease must " +
                    "call only library members that the app keeps, or inline-only functions; when an app, dependency, AGP or R8 " +
                    "change caused it, list each one with a # reason line directly above it:\n" + unkept.joinToString("\n"),
            )
        }
        val names = rules.items.mapTo(mutableSetOf(), LibraryItem::canonical)
        val stale = entries.filter { it !in names }.distinct().sorted()
        if (stale.isNotEmpty()) {
            add(
                "Stale entries of $LIST (${stale.size}): they name no item of the benchmark keep rules, or a member whose type " +
                    "the rules now keep whole; remove them:\n" + stale.joinToString("\n"),
            )
        }
    }
}

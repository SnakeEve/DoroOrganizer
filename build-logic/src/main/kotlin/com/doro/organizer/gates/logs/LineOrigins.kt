package com.doro.organizer.gates.logs

/**
 * Where the code at a line of a minified method came from, read from the line ranges of `mapping.txt`. R8 merges
 * lambdas of unrelated classes into one class it synthesizes and names after one of them
 * (`ProjectDao_Impl$$ExternalSyntheticLambda4` may hold a Compose lambda that prints to `System.err`), moves methods
 * into other classes and inlines across classes, so the class a dex method sits in does not say whose code a line is.
 * Each mapped range lists its frames innermost first; the origins of a range are the classes of all its frames that R8
 * did not synthesize: the method the code was written in, every method inlined into it and the class it was moved to.
 * The gate counts a line as app code when any origin is, so an app frame never hides behind a library one.
 */
internal class LineOrigins(private val ranges: Map<String, List<OriginRange>>) {
    /**
     * The origin classes of [line] in [method] of the minified class [dexClass], over every range of that name (R8 gives
     * overloads one name); empty when the mapping has none.
     */
    fun of(dexClass: String, method: String, line: Int): Set<String> =
        ranges["$dexClass.$method"].orEmpty().filter { line in it.lines }.flatMapTo(HashSet()) { it.origins }

    data class OriginRange(val lines: IntRange, val origins: Set<String>)

    /** The frames of one range of one minified method, innermost first. */
    private class Group(val key: String, val lines: IntRange) {
        val frames = mutableListOf<String>()
    }

    companion object {
        private val CLASS = Regex("""^(\S+) -> (\S+):$""")
        private val MEMBER = Regex("""^ {4}(\d+):(\d+):\S+ (\S+)\([^)]*\)(?::\d+(?::\d+)?)? -> (\S+)$""")
        private const val SYNTHESIZED = "\"com.android.tools.r8.synthesized\""

        /** Reads the line ranges of every method in [mapping]; members without a range are skipped. */
        fun read(mapping: Sequence<String>): LineOrigins {
            val groups = mutableListOf<Group>()
            // R8 marks a class it synthesized in the metadata lines right after the class line, unindented.
            val synthesized = HashSet<String>()
            val classNames = HashMap<String, String>() // one String per class name: the frames repeat them often
            var original = ""
            var minified = ""
            var inClassHeader = false
            var group: Group? = null
            for (raw in mapping) {
                val line = raw.trimEnd()
                val classLine = CLASS.matchEntire(line)
                if (classLine != null) {
                    group = null
                    original = classLine.groupValues[1]
                    minified = classLine.groupValues[2]
                    inClassHeader = true
                    continue
                }
                if (line.startsWith("#")) {
                    if (inClassHeader && SYNTHESIZED in line) synthesized += original
                    continue
                }
                inClassHeader = false
                val member = MEMBER.matchEntire(line)
                if (member == null) {
                    // A member's own metadata, indented, keeps its range open; a field or a method without a range
                    // ends it.
                    if (!line.trimStart().startsWith("#")) group = null
                    continue
                }
                val (first, last, name, minifiedName) = member.destructured
                val key = "$minified.$minifiedName"
                val lines = first.toInt()..last.toInt()
                val current = group?.takeIf { it.key == key && it.lines == lines }
                    ?: Group(key, lines).also { groups += it }
                group = current
                val frameClass = classOf(name, original)
                current.frames += classNames.getOrPut(frameClass) { frameClass }
            }
            val ranges = HashMap<String, MutableList<OriginRange>>()
            for (g in groups) {
                val origins = g.frames.filterNotTo(HashSet()) { it in synthesized }
                if (origins.isNotEmpty()) ranges.getOrPut(g.key, ::ArrayList) += OriginRange(g.lines, origins)
            }
            return LineOrigins(ranges)
        }

        /**
         * The class of a frame's method [name] read in the class [original]: unqualified, that class; R8 writes a class
         * of the same package without its package.
         */
        private fun classOf(name: String, original: String): String {
            if ('.' !in name) return original
            val qualifier = name.substringBeforeLast('.')
            if ('.' in qualifier || '.' !in original) return qualifier
            return "${original.substringBeforeLast('.')}.$qualifier"
        }
    }
}

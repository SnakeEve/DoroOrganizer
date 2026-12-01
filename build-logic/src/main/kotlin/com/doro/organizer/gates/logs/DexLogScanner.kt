package com.doro.organizer.gates.logs

/**
 * Scans `dexdump -d` output for the calls the `release-logs` gate bans (testing.md § 9, DEC-70, security.md § 10):
 * any `android.util.Log` v/d/i/w/e/wtf/println invoke anywhere (`isLoggable` and `getStackTraceString` stay allowed),
 * and, in app code, `printStackTrace` or a read of `System.out`/`System.err` (`kotlin.io.println` inlines to it).
 *
 * [originalClassName] maps a dex class name (`a.b`) back to its source name through the R8 mapping. A use is in app
 * code when any of the [lineOrigins] of its line (dex class, method, line from the method's `positions`) is, or, where
 * the mapping names none, when its dex class is: R8 merges, moves and inlines code across classes, so every dex class
 * is checked and the class alone decides only without a mapped line.
 */
internal class DexLogScanner(
    private val originalClassName: (String) -> String,
    private val lineOrigins: (dexClass: String, method: String, line: Int) -> Set<String>,
) {
    fun violations(dexdump: Sequence<String>): List<String> {
        val found = LinkedHashSet<String>()
        var dexClass = ""
        var className = "<no class>"
        var method = ""
        // The banned uses of the current method, reported once its line table has been read.
        val uses = mutableListOf<Use>()
        val positions = mutableListOf<Pair<Int, Int>>()
        fun reportUses() {
            for (use in uses) {
                val line = use.address?.let { address -> positions.lastOrNull { it.first <= address }?.second }
                val origins = line?.let { lineOrigins(dexClass, method, it) }.orEmpty().ifEmpty { setOf(className) }
                origins.filter { it.startsWith(APP_PACKAGE) }.forEach { found += "$it ${use.what}" }
            }
            uses.clear()
            positions.clear()
        }
        for (line in dexdump) {
            val descriptor = CLASS_DESCRIPTOR.find(line)
            if (descriptor != null) {
                reportUses()
                dexClass = descriptor.groupValues[1].replace('/', '.')
                className = originalClassName(dexClass)
                continue
            }
            val header = METHOD_HEADER.find(line)
            if (header != null) {
                reportUses()
                method = header.groupValues[1].substringAfterLast('.')
                continue
            }
            val position = POSITION.find(line)
            if (position != null) {
                positions += position.groupValues[1].toInt(16) to position.groupValues[2].toInt()
                continue
            }
            LOG_CALL.find(line)?.let { found += "$className calls android.util.Log.${it.groupValues[1]}" }
            val address = ADDRESS.find(line)?.groupValues?.get(1)?.toInt(16)
            if (PRINT_STACK_TRACE.containsMatchIn(line)) uses += Use("calls printStackTrace", address)
            STANDARD_STREAM.find(line)?.let { uses += Use("reads System.${it.groupValues[1]}", address) }
        }
        reportUses()
        return found.toList()
    }

    private class Use(val what: String, val address: Int?)

    // dexdump prints member references as `Lpkg/Cls;.name:(…)` (build-tools 36) or `Lpkg/Cls;->name(…)` (older), a
    // method's first line as `|[2ca36c] pkg.Cls.name:(…)…`, an instruction as `|0027: op …` and a line table entry as
    // `0x0027 line=40`.
    private companion object {
        const val APP_PACKAGE = "com.doro.organizer."
        val CLASS_DESCRIPTOR = Regex("""^\s*Class descriptor\s*:\s*'L([^;]+);'""")
        val METHOD_HEADER = Regex("""\|\[[0-9a-f]+] ([^:]+):""")
        val POSITION = Regex("""^\s+0x([0-9a-f]+) line=(\d+)$""")
        val ADDRESS = Regex("""\|([0-9a-f]{4,8}): """)
        val LOG_CALL = Regex("""invoke-[\w/-]+ \{[^}]*}, Landroid/util/Log;(?:->|\.)(v|d|i|w|e|wtf|println)[:(]""")
        val PRINT_STACK_TRACE = Regex("""invoke-[\w/-]+ \{[^}]*}, L[^;]+;(?:->|\.)printStackTrace[:(]""")
        val STANDARD_STREAM = Regex("""sget-object \w+, Ljava/lang/System;(?:->|\.)(out|err):""")
    }
}

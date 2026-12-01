package com.doro.organizer.gates.logs

import org.junit.Assert.assertEquals
import org.junit.Test

class DexLogScannerTest {
    private val names = mapOf("a.b" to "androidx.core.Foo", "c.d" to "com.doro.organizer.data.Bar")
    private val scanner = DexLogScanner({ names[it] ?: it }) { _, _, _ -> emptySet() }

    private fun scan(vararg lines: String) = scanner.violations(lines.asSequence())

    @Test
    fun logCallsAnywhere_areReportedUnderTheOriginalClassName() {
        val found = scan(
            "  Class descriptor  : 'La/b;'",
            "0dba16: 7130 e102 5400   |0029: invoke-static {v4, v5, v0}, Landroid/util/Log;.w:(Ljava/lang/String;Ljava/lang/String;Ljava/lang/Throwable;)I // method@02e1",
            "0dba7e: 7130 dd02 0405   |005d: invoke-static/range {v0 .. v5}, Landroid/util/Log;.println:(ILjava/lang/String;Ljava/lang/String;)I // method@02dd",
            "  Class descriptor  : 'Lnet/zetetic/database/LogcatTarget;'",
            "0001b4: 7120 2300 1000   |0000: invoke-static {v0, v1}, Landroid/util/Log;->wtf(Ljava/lang/String;Ljava/lang/String;)I // method@0023",
        )
        assertEquals(
            listOf(
                "androidx.core.Foo calls android.util.Log.w",
                "androidx.core.Foo calls android.util.Log.println",
                "net.zetetic.database.LogcatTarget calls android.util.Log.wtf",
            ),
            found,
        )
    }

    @Test
    fun isLoggableAndGetStackTraceString_areAllowed() {
        val found = scan(
            "  Class descriptor  : 'Lcom/doro/organizer/MainActivity;'",
            "0e58f0: 7120 c302 2100   |0000: invoke-static {v1, v2}, Landroid/util/Log;.isLoggable:(Ljava/lang/String;I)Z // method@02c3",
            "0e58f8: 7110 c402 0000   |0004: invoke-static {v0}, Landroid/util/Log;.getStackTraceString:(Ljava/lang/Throwable;)Ljava/lang/String; // method@02c4",
        )
        assertEquals(emptyList<String>(), found)
    }

    @Test
    fun printStackTraceAndStandardStreams_areReportedOnlyInAppClasses() {
        val printStackTrace = "|0001: invoke-virtual {v0}, Ljava/lang/Exception;.printStackTrace:()V // method@0101"
        val systemOut = "|0002: sget-object v1, Ljava/lang/System;.out:Ljava/io/PrintStream; // field@078f"
        val systemErr = "|0003: sget-object v2, Ljava/lang/System;->err:Ljava/io/PrintStream; // field@078e"
        val found = scan(
            "  Class descriptor  : 'La/b;'", printStackTrace, systemOut, systemErr,
            "  Class descriptor  : 'Lc/d;'", printStackTrace, systemOut, systemErr, printStackTrace,
        )
        assertEquals(
            listOf(
                "com.doro.organizer.data.Bar calls printStackTrace",
                "com.doro.organizer.data.Bar reads System.out",
                "com.doro.organizer.data.Bar reads System.err",
            ),
            found,
        )
    }

    @Test
    fun otherMembersNamedLikeLevels_areNotLogCalls() {
        val found = scan(
            "  Class descriptor  : 'La/b;'",
            "|0000: invoke-static {v0}, Lu6;.i:(Ljava/lang/String;)V // method@1e6f",
            "|0001: invoke-static {v0}, Landroid/util/LogPrinter;.println:(Ljava/lang/String;)V // method@1e70",
        )
        assertEquals(emptyList<String>(), found)
    }

    /**
     * R8 merges lambdas of unrelated classes into one synthesized class named after one of them, moves methods and
     * inlines across classes: a use is judged by the origins of its line, from the method's line table, and is app code
     * when any of them is, whatever class it sits in.
     */
    @Test
    fun aUse_isJudgedByTheOriginsOfItsLine() {
        val origins = mapOf(
            // Library code only, in an app-named class: not app code.
            Triple("c.d", "h", 40) to setOf("androidx.compose.ui.text.SaversKt"),
            // App code in its own class, with library code inlined into it.
            Triple("c.d", "m", 12) to setOf("kotlin.jvm.internal.Intrinsics", "com.doro.organizer.data.Bar"),
            // App code in a library class, alone or inlined into a library method.
            Triple("a.b", "h", 7) to setOf("com.doro.organizer.ui.Baz"),
            Triple("a.b", "h", 8) to setOf("androidx.lifecycle.Lib", "com.doro.organizer.ui.Qux"),
        )
        val scanner = DexLogScanner({ names[it] ?: it }) { dexClass, method, line ->
            origins[Triple(dexClass, method, line)].orEmpty()
        }
        val found = scanner.violations(
            sequenceOf(
                "  Class descriptor  : 'Lc/d;'",
                "2ca36c:                                        |[2ca36c] c.d.h:(Ljava/lang/Object;)Ljava/lang/Object;",
                "2ca3ca: 6203 2a1d                              |0027: sget-object v3, Ljava/lang/System;.err:Ljava/io/PrintStream; // field@1d2a",
                "      positions     :",
                "        0x0000 line=1",
                "        0x0027 line=40",
                "        0x0028 line=41",
                "      locals        :",
                "2ca500:                                        |[2ca500] c.d.k:()V",
                "2ca510: 6200 2a1d                              |0000: sget-object v0, Ljava/lang/System;.out:Ljava/io/PrintStream; // field@1d2b",
                "      positions     :",
                "        0x0000 line=3",
                "2ca600:                                        |[2ca600] c.d.m:()V",
                "2ca610: 6e10 0101 0000                         |0000: invoke-virtual {v0}, Ljava/lang/Exception;.printStackTrace:()V // method@0101",
                "      positions     :",
                "        0x0000 line=12",
                "  Class descriptor  : 'La/b;'",
                "0abc00:                                        |[0abc00] a.b.h:()V",
                "0abc10: 6200 2a1d                              |0002: sget-object v0, Ljava/lang/System;.out:Ljava/io/PrintStream; // field@1d2b",
                "0abc14: 6201 2a1c                              |0004: sget-object v1, Ljava/lang/System;.err:Ljava/io/PrintStream; // field@1d2a",
                "      positions     :",
                "        0x0000 line=6",
                "        0x0002 line=7",
                "        0x0004 line=8",
            ),
        )
        assertEquals(
            listOf(
                // Line 3 of c.d.k has no mapped origin: the dex class stands for it.
                "com.doro.organizer.data.Bar reads System.out",
                "com.doro.organizer.data.Bar calls printStackTrace",
                "com.doro.organizer.ui.Baz reads System.out",
                "com.doro.organizer.ui.Qux reads System.err",
            ),
            found,
        )
    }
}

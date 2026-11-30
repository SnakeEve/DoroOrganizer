package com.doro.organizer

import com.doro.organizer.architecture.KotlinSource
import com.doro.organizer.architecture.SourceTree
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * testing.md L-60, JVM half (DEC-118 (5), DEC-119 (5), architecture.md § Dependency injection): `DoroApplication.startApp`
 * builds the container, installs the process observers, starts the background pictures, the launcher-icon check, then
 * the gate. Read from the source, because a JVM test cannot run an `Application`.
 */
class StartAppOrderTest {
    @Test
    fun startApp_startsThePicturesAndTheIconCheck_afterTheObservers_andBeforeTheGate() {
        assertEquals(
            listOf(
                "container = createContainer()",
                "container.installProcessObservers()",
                "container.backgroundPictures.start()",
                "container.checkLauncherIcon()",
                "container.sessionGate.start()",
            ),
            statementsOf(START_APP),
        )
    }

    /** The statements of the body of `fun <name>()` in `DoroApplication.kt`, comments removed, one per line. */
    private fun statementsOf(name: String): List<String> {
        val path = "main/java/com/doro/organizer/DoroApplication.kt"
        val code = KotlinSource("src/$path", "main", SourceTree.srcRoot.resolve(path).readText()).code
        val declaration = checkNotNull(Regex("""\bfun\s+$name\s*\(\s*\)\s*\{""").find(code)) { "no fun $name()" }
        val open = declaration.range.last
        var depth = 0
        val close = (open until code.length).first { index ->
            when (code[index]) {
                '{' -> depth++
                '}' -> depth--
            }
            depth == 0
        }
        return code.substring(open + 1, close).lines().map(String::trim).filter(String::isNotEmpty)
    }

    private companion object {
        const val START_APP = "startApp"
    }
}

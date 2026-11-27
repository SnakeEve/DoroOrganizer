package com.doro.organizer.testapk

import com.doro.organizer.gates.configEntries
import com.doro.organizer.gates.failOnViolations
import org.gradle.api.DefaultTask
import org.gradle.api.file.RegularFileProperty
import org.gradle.api.tasks.InputFile
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import org.gradle.work.DisableCachingByDefault

/**
 * The `benchmark-keeps` gate (testing.md § 9, DEC-103 (6)), `:app:checkBenchmarkLibraryKeeps`: the `benchmark`
 * test-APK keep rules keep no library member or type that the release app drops, unless
 * `config/benchmark-library-keeps.txt` lists it ([LibraryKeeps]).
 */
@DisableCachingByDefault(because = "A verification gate has no outputs")
abstract class CheckLibraryKeepsTask : DefaultTask() {
    /** The rules of `generateBenchmarkTestApkKeepRules` (DEC-103 (5)). */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val keepRules: RegularFileProperty

    /** The release variant's `OBFUSCATION_MAPPING_FILE`, R8's `mapping.txt`. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val releaseMapping: RegularFileProperty

    /** `config/benchmark-library-keeps.txt`. */
    @get:InputFile
    @get:PathSensitive(PathSensitivity.NONE)
    abstract val libraryKeepsList: RegularFileProperty

    @TaskAction
    fun check() {
        val rules = keepRules.get().asFile.useLines(block = LibraryKeeps::readRules)
        val release = releaseMapping.get().asFile.useLines { LibraryKeeps.keptMembers(it, rules.members) }
        val entries = configEntries(libraryKeepsList.get().asFile.readText())
        failOnViolations(LibraryKeeps.GATE, LibraryKeeps.violations(rules, release, entries))
    }
}

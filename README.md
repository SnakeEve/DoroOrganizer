# Doro Organizer

<p align="center"><img src="docs/images/doro.png" alt="Doro" width="220"></p>

A fully offline Android notepad for analysts and team leads. Each note can be linked to any number of persons and projects, or to none, and the notes are browsed through five perspectives: **All**, **Individual**, **Project**, **Date** and **Orphan**.

> **Status: in daily use.** Version 2.10.2 has run with real notes on the owner's phone (Poco F7, Android 16) since the evening of 2026-12-01; it no longer keeps as a note a template's outline that undo brings back (T50) and gives the Doro app icon a wider crop (T51). 2.10.0, installed earlier that day, added wave A of the future features (T41 to T48; DEC-118 to DEC-120): background pictures before and after unlock, a choice of app icon (Default or Doro) and six built-in note templates. The version before it, 2.7.0 (2026-11-29), added the color themes Default, Ark and Doro (FF-16, DEC-117), two small fixes and a confirmation before removing the dates of selected notes (T32 to T34). Every task in [SPEC.md](SPEC.md) §T up to T48 is built, and T50 and T51 too (2026-12-01: T50 is the fix the owner chose for a finding of T47's review, and its phone tests passed the same evening; T51 is the wider Doro icon crop the owner asked for), except **T23** (the manual QA checklist, done with the owner) and **T27** (the owner's own release key). Wave A's phone session, **T49**, began on 2026-12-01: its full phone test run (1,473 tests) failed four new tests, each on a fault in the test, not in the app, and once fixed they passed on the phone; its 14 owed red runs failed as expected. The rest of T49 (the speed tests with pictures set, a look at three new icons, the manual checks and a lock-screen check at twice the font size that missed by one pixel on the evening of 2026-12-01) is still to do; on the evening of 2026-12-01 the owner postponed it, with T23 and waves B and C after it, in that order, until further notice. The full phone test run of 2026-11-28 passed (1,360 tests, 0 failures), and the speed-test run showed T35's build check running first. In those speed tests the list query (P-1) missed its budget until the phone was restarted, and then sat at the line; the analysis found no slowdown in the code, and the owner's speed sign-off waits for T23. Ideas for later builds are in [docs/future-features.md](docs/future-features.md).

## What the app does

- **Notes with links.** A note links to persons and projects. A note with neither is shown as "Orphaned".
- **Five perspectives.** All notes; per person; per project; by date, with a month calendar; and orphans.
- **Find things fast.** Filters, search, done/undone, "Overdue" for open notes past their date, and "(No data)" for empty notes.
- **Lists that keep their place.** A new note shows at the top, and a scrolled list stays where you left it.
- **Pickers that know your teams.** Adding a person lists the people of the note's projects first; "All people" and "All projects" return to everyone.
- **People and projects you can tidy.** Rename or delete the person or project shown, from the ⋮ menu of the People and Projects tabs.
- **Private by design.**
  - No internet permission at all. No analytics, crash reporting or ads.
  - Android Auto Backup and device-to-device transfer are off.
  - Encryption is optional: none, a device-held key, or your password (SQLCipher).
  - Fingerprint first, with the password as fallback.
  - Screenshot protection, and the keyboard never learns what you type.
- **Backups you control.** Back up to a file or share it, and restore it, also on a new phone.

The full product spec is [stakeholder-notepad-spec.md](stakeholder-notepad-spec.md).

## Tech stack

| Area | Choice |
|---|---|
| Language | Kotlin 2.4.21 (JVM target 17) |
| Build | Gradle 9.9.0 wrapper, Android Gradle Plugin 9.5.1, KSP; built and tested from the command line, no Android Studio needed |
| UI | Jetpack Compose (Material 3, BOM 2026.09.00), Navigation 3 |
| Data | Room 2.8.5 on SQLCipher 4.20.0 (`net.zetetic:sqlcipher-android`) |
| Security | AndroidKeyStore, PBKDF2-HMAC-SHA256, AES-GCM, androidx.biometric 1.1.0 |
| Settings | DataStore |
| SDK levels | minSdk 28, targetSdk 35, compileSdk 37 (minor 2) |
| DI | Manual (`AppContainer`); no Hilt or Koin |

## Build it

You need:

- **JDK 21**, which runs Gradle. The app compiles to Java 17 bytecode.
- **Android SDK command-line tools**, with these packages:
  ```
  sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"
  sdkmanager --licenses
  ```
- **Git.** On Windows, Git for Windows, whose Git Bash runs the shell scripts in `config/` and `dev/claude/`.

Then:

```sh
git clone https://github.com/SnakeEve/DoroOrganizer.git
cd DoroOrganizer
# Point Gradle at your SDK (machine-specific, never committed), for example on Windows:
echo 'sdk.dir=C\:\\Users\\<you>\\AppData\\Local\\Android\\Sdk' > local.properties
./gradlew :app:assembleDebug
```

The first build downloads Gradle and the libraries, so it needs internet. The app itself never does.

**Signing the release app.** A release build updates the installed app only if it is signed with the same key; otherwise Android refuses the update, and uninstalling would delete the notes. That key is in `release key.zip`, so **keep this repository private**. [dev/claude/HANDOFF.md](dev/claude/HANDOFF.md) §5 shows how to set it up on a new computer, either as the machine's debug key or, when other projects need that one, for Doro only through the `DORO_RELEASE_*` lines in `~/.gradle/gradle.properties`.

### Everyday commands

```sh
./gradlew :app:assembleDebug               # build the debug app (com.doro.organizer.debug)
./gradlew :app:installDebug                # install it on the connected phone
./gradlew :app:testDebugUnitTest           # JVM tests (pure Kotlin)
./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.notAnnotation=com.doro.organizer.testing.PerfTest,com.doro.organizer.testing.RealBiometric
                                           # instrumented tests on the phone over USB (without the speed tests and the
                                           # tests that wait for a real finger on the sensor)
sh dev/claude/phone-cooldown.sh && ./gradlew :app:connectedBenchmarkAndroidTest -PtestBuildType=benchmark -Pandroid.testInstrumentationRunnerArguments.annotation=com.doro.organizer.testing.PerfTest
                                           # speed tests on the benchmark build, only on a cool phone (DEC-108);
                                           # the benchmark-keeps gate below runs first
./gradlew :app:lintRelease
./gradlew :app:verificationGates           # manifest permissions, 16 KB pages, release logs, banned dependencies
./gradlew :app:checkBenchmarkLibraryKeeps -PtestBuildType=benchmark
                                           # benchmark-keeps gate, in a Gradle run of its own after verificationGates:
                                           # the speed tests keep no library code the release app drops, beyond the
                                           # entries of config/benchmark-library-keeps.txt (DEC-103)
./gradlew :app:compileQaAndroidTestKotlin -PtestBuildType=qa
                                           # the qa test APK's sources (ReleaseSmokeTest), in a Gradle run of its own
sh config/check-schemas.sh                 # Room schema JSON gate
```

## Testing on a phone

Anything that touches the encrypted database is tested on a real phone, never on the JVM or an emulator.

1. On the phone, open Developer options and turn on **USB debugging**. On Xiaomi phones (HyperOS or MIUI), also turn on **Install via USB**, which needs a Mi account, and **USB debugging (Security settings)**.
2. Connect the USB cable and allow the computer when the phone asks. `adb devices` should list the phone.
3. Add `android.injected.androidTest.leaveApksInstalledAfterRun=true` to your `~/.gradle/gradle.properties`, so the test apps stay installed between runs.
4. Run the instrumented tests (the command above).

What to expect:

- **Install popups.** The first run installs four packages: the debug app, its test app and two test helpers. **HyperOS asks you to confirm each first install and cancels it after about 12 seconds**, so watch the phone and tap *Install*. Automated taps are blocked by the system. Later runs update the installed apps without asking.
- **Switching computers.** Test apps signed by another computer's debug key cannot be updated. Uninstall the debug app and its test app first; that deletes test data only.
- **Size.** The suite has about 1,470 tests. Each test runs in a fresh, cleared copy of the debug app, and only the debug app's data is wiped. A full run is best done in chunks by package.
- **What never gets touched.** The release app (`com.doro.organizer`) and its notes, by any test.
- **Don't open the debug app while tests run.**

The handoff notes cover two more loops in [dev/claude/HANDOFF.md](dev/claude/HANDOFF.md) §4:
- **By hand:** install, launch, read logs and inspect the screen over adb.
- **Fewer install popups:** a test loop through `am instrument` with the packages kept installed.

## Project layout

| Path | Contents |
|---|---|
| `app/` | The app (single module), package `com.doro.organizer`, with its JVM, instrumented and shared test sources |
| `app/schemas/` | Room schema JSON of every database version (committed, never edited; version 1 is released) |
| `build-logic/` | Build-only Gradle plugin with the verification gates |
| `config/` | Gate configuration (permission allowlist, banned dependencies, native-library allowlist) and the schema scripts |
| `docs/` | Design documents (below) |
| `SPEC.md` | Build contract: invariants (§V) and ordered tasks with status (§T); encoding in [FORMAT.md](FORMAT.md) |
| `CLAUDE.md` | Working rules for Claude Code in this repo |
| `dev/claude/` | How the build is run with Claude Code: [handoff notes](dev/claude/HANDOFF.md), build workflows, docs checker, the phone cool-down script |
| `REQUEST_AND_SUGGESTION.md` | The owner's requests and suggestions from real use (2026-11-24) |
| `release key.zip` | The signing key of the owner's installed app, with a README (DEC-109). Never make this repository public |

## Design documents

| Document | Covers |
|---|---|
| [docs/decisions.md](docs/decisions.md) | Every decision (`DEC-nn`) and the owner's answers. Takes precedence over all other documents |
| [docs/architecture.md](docs/architecture.md) | Stack, packages, dependency wiring, navigation, the startup and lock state machine, threading, time |
| [docs/data-layer.md](docs/data-layer.md) | Entities, queries, list order, write rules, transactions, migrations |
| [docs/ui.md](docs/ui.md) | Screens, interactions, dialogs, strings, accessibility |
| [docs/security.md](docs/security.md) | Keys, passwords, fingerprint unlock, screenshot protection, manifest, logging |
| [docs/db-lifecycle.md](docs/db-lifecycle.md) | Database files, open and verify, backup, restore, encryption changes, corruption and crash safety |
| [docs/testing.md](docs/testing.md) | Test layers, invariant catalog, gates, device facts, manual QA checklist |
| [docs/future-features.md](docs/future-features.md) | Deferred, wanted and dropped ideas, each with its size and the rules it touches |

## Working on it with Claude Code

Open a terminal in the repo root and start Claude Code. It reads [CLAUDE.md](CLAUDE.md) on its own, and every session begins with the start-up checklist in [dev/claude/HANDOFF.md](dev/claude/HANDOFF.md) §0: pull, read, verify, then plan the next tasks with the owner.

- **Open tasks** (the owner postponed the first two, and waves B and C after them, on 2026-12-01, in this order, until further notice): the rest of T49, wave A's phone session with the owner (its full phone test run and owed red runs were done on 2026-12-01, the four faulty tests the run found were fixed and pass, and 2.10.0 went on the phone that day; the speed tests, the visual checks of three icons, the manual checks and a lock-screen check at twice the font size that missed by one pixel on the evening of 2026-12-01 are still to do, then the owner's sign-off of wave A); T23, the manual QA checklist on the phone with the owner (its full automatic phone test run, with the tests of T32 to T40, passed on 2026-11-28; the manual checks, the fingerprint tests at the sensor and the speed sign-off are still to do); and T27, the owner's own release key, whenever the owner makes it.
- **New features:** picked with the owner from [docs/future-features.md](docs/future-features.md), then designed into SPEC.md rows before they are built.
- **Two laptops, one repository:** work on one at a time; `git pull` before starting and push when done.

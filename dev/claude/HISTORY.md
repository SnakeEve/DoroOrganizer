# History

What happened while Doro Organizer was built: sessions, runs, builds, reviews, installs, phone sittings, diagnoses and the stories behind decisions. The current docs say what is; this file keeps what was ([DEC-121](../../docs/decisions.md)).

- Text arrives here in one of two ways. Moved verbatim out of a current doc: under `## Moved YYYY-MM-DD from <file>`, with one `### <title> (<file>, line N)` per passage, where N is the passage's line in the file as committed before the move; inside a moved block, headings are demoted three levels (never below level 6) and relative links are rebased to this folder, and nothing else is changed. Or as a new record of a run, sitting or install, under `## YYYY-MM-DD: <what>` ([DEC-121](../../docs/decisions.md) (4)). Each new `##` heading gets a line in Contents.
- Headings marked "(second pass)" come from the second pass of the clean-up of 2026-12-02: their line numbers, and their text, are those after its first pass.
- Append only: new records go at the end, newest last, and a record is never rewritten; a correction is a new dated note.
- Never read this file whole, and never at start-up ([HANDOFF § 0](HANDOFF.md#0-start-up-checklist-every-main-session-every-machine)). Search it: a task (`T49`), a date (`2026-11-28`), a decision (`DEC-110`), a run id, a file name. Many lines are whole paragraphs, so bound the output: `grep -n -o '.\{0,200\}2026-11-28.\{0,200\}' dev/claude/HISTORY.md`, then Read the lines it names with `offset` and `limit`. Inside a moved block, "section n", "above", "below" and "Next" refer to the source file as it was on the move date.
- Timeline, to search by: 2026-11-18 to 11-22, T1 to T22 and T22's phone runs ("Final runs (2026-11-22)"); 2026-11-22, the release app's first install; 2026-11-24 to 11-26, the backlog BL-1 to BL-11, the owner's request list and the R builds T28 to T31; 2026-11-28, T32 to T40 and "Device session of 2026-11-28"; 2026-11-29, 2.7.0 installed and wave A's design answered; 2026-12-01, wave A (T41 to T48), "Device session of 2026-12-01 (SPEC T49, part 1)", T50, T51, and the installs of 2.10.0 and 2.10.2; 2026-12-02, this clean-up (DEC-121).
- Finding things: the phone sittings are bold labels inside the moved HANDOFF section 1 (`grep -n 'Device session of' dev/claude/HISTORY.md`; the first ones are T22's "Final runs (2026-11-22)"); every install of the release app is told in one paragraph (`grep -n 'The release app is on the owner' dev/claude/HISTORY.md`); the backlog BL-1 to BL-11 (`grep -n '\*\*BL-' dev/claude/HISTORY.md`); the owner's old request list (`grep -n 'the whole file REQUEST_AND_SUGGESTION' dev/claude/HISTORY.md`, or `node dev/claude/show-id.js R-3 --history`); what moved out of one doc (`grep -n '^## Moved' dev/claude/HISTORY.md`).
- Git-derived state (pushes, HEAD, the commit that built a task) is not written here either: ask git (`git log --grep '^T49:'`).
- Commit hashes from before 2026-11-21 name the history as it was before that day's rewrite (the author addresses were changed and the commits rebased): they are on no branch, so a clone lacks them, and the same commit subjects carry new hashes; for example the old `1924027` is `c21307c` today, and `e830358` is `3f50d90`.

## Contents

- [Moved 2026-12-02 from dev/claude/HANDOFF.md](#moved-2026-12-02-from-devclaudehandoffmd)
- [Moved 2026-12-02 from SPEC.md](#moved-2026-12-02-from-specmd)
- [Moved 2026-12-02 from docs/decisions.md](#moved-2026-12-02-from-docsdecisionsmd)
- [Moved 2026-12-02 from docs/testing.md](#moved-2026-12-02-from-docstestingmd)
- [Moved 2026-12-02 from docs/future-features.md](#moved-2026-12-02-from-docsfuture-featuresmd)
- [Moved 2026-12-02 from docs/ui.md](#moved-2026-12-02-from-docsuimd)
- [Moved 2026-12-02 from docs/architecture.md](#moved-2026-12-02-from-docsarchitecturemd)
- [Moved 2026-12-02 from docs/security.md](#moved-2026-12-02-from-docssecuritymd)
- [Moved 2026-12-02 from docs/db-lifecycle.md](#moved-2026-12-02-from-docsdb-lifecyclemd)
- [Moved 2026-12-02 from docs/data-layer.md](#moved-2026-12-02-from-docsdata-layermd)
- [Moved 2026-12-02 from README.md](#moved-2026-12-02-from-readmemd)
- [Moved 2026-12-02: the whole file REQUEST_AND_SUGGESTION.md](#moved-2026-12-02-the-whole-file-request_and_suggestionmd)
- [Moved 2026-12-02 from docs/security.md and docs/db-lifecycle.md (review pass)](#moved-2026-12-02-from-docssecuritymd-and-docsdb-lifecyclemd-review-pass)

## Moved 2026-12-02 from dev/claude/HANDOFF.md

### HANDOFF § 0 step 5, the current plan as it stood on 2026-12-02 (dev/claude/HANDOFF.md, line 11)

**Current plan (2026-12-01):** every task up to T48 except T23 and T27 is built, and so are T51 (`2f05192`, X-11's wider Doro icon crop, the last sentence of this step) and T50 (`c22cbc4`), the owner's fix of T47-CR-2 (DEC-120 (11)), whose device tests and device red run the main session ran on the phone on the evening of 2026-12-01 with the owner's go, outside T49 (section 1, the SPEC T50 bullet of "Next"); its M-39 (c) step stays in the rest of T49. T41 to T48, wave A of the future features (FF-17, FF-18, FF-08 stage 1; DEC-118 to DEC-120), were built on 2026-12-01 without the phone, one task per run on the owner's go of 2026-11-29 (section 1, "T41 to T48, wave A"), and T49, wave A's phone sitting, began the same day (section 1, "Device session of 2026-12-01 (SPEC T49, part 1)"): the full `device-tests` run at `da43729` (1,473 tests) failed four wave-A tests on test defects, which `24b70a0` fixed and which then passed on the phone; the 14 owed red runs failed as their `red.expected` says; `release-smoke` passed; M-37 (a0) to (c) ran and (d) and (e) were skipped, and M-38 could not run (the phone refuses `adb shell pm enable` and `pm disable`); and 2.10.0 was installed over the owner's release app after an in-app backup. The owner ended that sitting at about 14:46 with the rest of T49 open; the evening's phone work (T50's device part, T51's look and the 2.10.2 install) was outside T49. T32 to T35 (the owner's go of 2026-11-27) and T36 to T40, FF-16's themes (DEC-117, the owner's go of 2026-11-28), were built on 2026-11-28 without the phone, and their device tests, owed red runs, `release-smoke` and `perf` ran on the owner's phone the same evening (section 1, "Device session of 2026-11-28"): the five owed red runs failed as expected, the full `device-tests` run at `a7bedc5` passed (1,360 tests, 0 failures) and so did `release-smoke`; `perf` failed P-1, which an A/B and its analysis put on the phone's state as the likely cause (medium confidence), not on the code (high confidence; the owner kept DEC-108 as it is on 2026-11-29). The owner's release app has been 2.10.2 (versionCode 5, DEC-115), with T50 and T51, since the evening of 2026-12-01; from that afternoon until then it was 2.10.0, with wave A. Next, each on the owner's word (section 1, "Next"): on the evening of 2026-12-01 the owner postponed, as one block and in this order, the rest of T49, T23, wave B and wave C; nothing of them is cancelled, nothing of them is designed or built meanwhile, and they resume only when the owner says so. Then, in that order: the rest of T49 with the owner at the phone (the perf cases, the visual checks of three icons, the diagnosis of `AccessibilityTest$Gates#atTwiceTheFontScale_theGatePanel_keepsTheGateScreensWholeAndReachable`, which missed by one pixel at T50's commit that evening, the manual checks with M-39 (c)'s T50 step, and M-37 (f) to (h), then the owner's sign-off of wave A); T23, whose guide, the git-ignored build/t23/MANUAL-GUIDE.md, is updated first, only after T49, and whose rest (its manual checks, those of T32 to T40 among them, the `real-biometric` job and a diagnostic P-1 run) is one guided sitting when the owner says "start T23"; wave B, only after T23's sign-off; then wave C. T27 when the owner has made the release key. On the evening of 2026-12-01, on the owner's word and outside that block, X-11, the wider Doro icon crop, was built as SPEC T51 (`2f05192`; crop B, DEC-119 (12)), and 2.10.2 (versionCode 5; T50 = 2.10.1, T51 = 2.10.2 by DEC-115) was installed over the release app after the owner's look at the new icon on the debug app and an in-app backup (section 1, the SPEC T51 bullet of "Next").

### HANDOFF § 1 “Where things stand”, as it stood on 2026-12-02 (dev/claude/HANDOFF.md, line 22)

- **Done:** T1–T22, T24–T26, T28–T48, T50 and T51, built and committed; the device tests, owed red runs, `release-smoke` and `perf` that T32–T40 owed ran on 2026-11-28 ("Device session of 2026-11-28" below), and their manual checks wait for T23; T41–T48 (wave A, built 2026-12-01 without the phone, "T41 to T48, wave A" below): in T49, which began the same day ("Device session of 2026-12-01 (SPEC T49, part 1)" below), their device tests passed (four of them after the fix of their test defects, `24b70a0`), their 14 owed red runs failed as expected and `release-smoke` passed; their perf cases, visual checks and manual checks wait for the rest of T49. T50, the owner's fix of T47-CR-2 (DEC-120 (11)), was built on 2026-12-01 without the phone (`c22cbc4`), and its device tests and device red run were done on the phone the same evening (the SPEC T50 bullet of "Next"). T51, X-11's wider Doro icon crop (DEC-119 (12)), was built the same evening without the phone (`2f05192`), and the owner looked at the new icon on the debug app before the install of 2.10.2, with T50 and T51, over the release app (the SPEC T51 bullet of "Next"). `main` is pushed to github.com/SnakeEve/DoroOrganizer at the owner's request, last on 2026-12-01 (`e5cc45f`); the commits since (T50's spec commit `2195604`, T50 `c22cbc4` and its record, T51's spec commit `fb14617`, T51 `2f05192` and its records, and the 2.10.2 version commit `aa55db5`) are local only until the owner's next push (`git status -sb` shows them); T51's commit holds new layers of the Doro icon, which DEC-119 (7) builds in for the owner's phone only. T23, T27 and T49 are open: T23 and the rest of T49 need the owner at the phone and are postponed by the owner, with waves B and C ("Next"), T27 the owner's key.
  - T1–T14: the whole non-UI core: data layer, KeyVault, fingerprint slot, DbMaintenance (backup, key changes, restore), the crash matrix and SessionGate.
  - T15–T21: the UI shell and gate screens, the note list with its five perspectives, selection mode, the editor and picker, Settings, keyboard privacy with `SecureDialogWindow` on every dialog, and release hardening.
  - T24: the CS-29 fix (DEC-98).
  - T22 (2026-11-19 to 2026-11-22, the owner's Poco F7; evidence in the git-ignored `build/t22-*` folders): every instrumented test ran on the phone, every failure was fixed at its root cause, and every open "Verify at setup" item of the T22 row has a recorded outcome or moved to T23 with a reason. What it found and decided: DEC-103 (the release-like test APKs and their derived keep rules), DEC-104 (undo right after opening a note), DEC-105 (very tall notes), DEC-106 (the stored preview and id-only links for P-1, Q15), DEC-107 (Room's `close()`, the missing T9 flow drain in `DatabaseHolder.close()`, two setup-probe corrections, the leftover KEK) and DEC-108 (perf runs on a cool phone, approved by the owner).
- **Final runs (2026-11-22):**
  - `device-tests`: build/t22-full-4 on `1aee456` (T22's final code without the later content-capture check): 1,197 testcases in 154 classes, 0 failures, 1 skipped by assumption (DEC-107 (4)); every `CrashSafetyTest` row (260 + 2 + 2, L-15). Earlier passes: build/t22-full-2 (1,144/0) and build/t22-full-3 (1,158/0).
  - `release-smoke` on `qa`: build/t22-smoke-final2, 2/2, rules `21b4062e…`.
  - `perf` on `benchmark`: build/t22-perf-final3 on the final benchmark build, from a cool phone (40.4 °C), 7/7, rules `bb89cbdd…`, six JSON files and `seed-10k.db`. P-1 All p90 83.7 ms, search 76.9 ms. A run on a warm phone failed P-1 (build/t22-perf-final2); interleaved, cool-gated runs (build/t22-p1ab) showed the code was not the cause, hence DEC-108.
  - `real-biometric`: 3/3 with the owner at the sensor (build/t22-realbio).
  - The content-capture check of `WindowSecurityTest` (security.md § 8): not observable on this phone. On the Poco F7 (API 36) the system gives the debug app's `MainActivity` no `ContentCaptureManager`, with or without the opt-out, so the check skips by assumption (build/t22-cc-red without the opt-out, build/t22-cc-1, -2 and -3 with it; every other test of those runs passed). On a device that offers content capture it asserts the opt-out, after starting the session with `FLAG_SECURE` already cleared and waiting for the session's answer.
  - Green on `d8c8f2f` (T22's final production code: the rest of T22 changed only test code, docs and a dev script; T25, T26 and the release signing changed code after it, and the checks after T25 and T26 are recorded below): 662 JVM tests, `:app:lintRelease`, `:app:verificationGates` with build-logic 99/0, `config/check-schemas.sh`, `dev/claude/check-docs.js`, and the debug, `qa` and `benchmark` test APKs build.
- **The owner's answers of 2026-11-22 are recorded:** sign-off item 11 approves DEC-103, DEC-104, DEC-105 and DEC-107; Q13 to Q16 are answered (decisions.md § Answered, no question is open); DEC-108 (perf on a cool phone) and DEC-109 (the release key's custody) are decided. The SPEC tidy-up of T22 is applied under the owner's one-time exception (B rows for T22's device-found bugs, V updates, rows T25 to T27).
- **Done after the owner's answers (2026-11-22):** T25 (Q14: a note holds at most 100,000 lines, cut on input and on load with the notice `content_lines_truncated`) and T26 (Q16: the key-state stream is synced before `AtomicFile.finishWrite()`, and a failed sync stops the commit, which rolls back). Four of their new device tests fail without the changes (build/owner-red: the two Q16 tests, the line-limit paste test of `ContentCapUiTest`, and the probe-note test of `LongContentLayoutTest`, whose fixture is sized by the limit and could not be built without it, testing.md I-56); the other new tests have no red run on record. The selected tests pass with the changes on the phone (build/owner-green-a, 75 tests; build/owner-green-b, 51 tests). Release smoke on the final code: 2/2 (build/owner-smoke). Final checks: 676 JVM tests, lint, `:app:verificationGates`, schemas, docs, test names, all three test APKs.
- **The release app is on the owner's phone (installed 2026-11-22, updated twice on 2026-11-26, once on 2026-11-29 and twice on 2026-12-01):** `com.doro.organizer` 2.10.2 (versionCode 5 since the evening of 2026-12-01; 2.10.0 with versionCode 4 from that afternoon; 2.7.0 with versionCode 3 from 2026-11-29; 2.6.0 with versionCode 2 from 2026-11-26, DEC-115; labelled 0.1.0 / versionCode 1 before), R8-minified, not debuggable, no internet permission, signed by the owner's choice with the other laptop's debug key (SHA-256 `0eb603b5…`), with which the main laptop also signs release builds, through the four `DORO_RELEASE_*` lines (section 5); it starts cleanly. Updated on 2026-11-26, after the owner's in-app backup, to the build of `08e495b` (T28 to T31; BL-10 and BL-11 changed tests only) with `adb install -r`: same key, still versionCode 1 and 0.1.0, no internet permission, `lintRelease` and `verificationGates` green; the owner found the notes and the new features in place, and the crash buffer showed nothing. The same evening, after a fresh in-app backup, the build was versioned 2.6.0 with versionCode 2 by the owner's rules (`a3d1561`, DEC-115) and installed with `adb install -r` as an upgrade: Settings shows 2.6.0, the notes are kept, and the crash buffer showed nothing. On 2026-11-29, after the owner's in-app backup, 2.7.0 with versionCode 3 (`b1bbe9a`: T32 to T34 and FF-16's themes; the DEC-115 count by two classifiers and a judge was unanimous, build/versioning-2.7.0) was installed at 09:54 with `adb install -r`: versionCode 2 → 3, `firstInstallTime` 2026-11-22 22:01:55 unchanged (an update; the notes are kept); the owner checked the notes, the version and the themes ("All good"), and the crash buffer was empty. Before it, the standard verification (866 JVM tests, `lintDebug`, `verificationGates`, `benchmark-keeps`, the `qa` test compile, schemas, docs checker), `assembleRelease` and `lintRelease` were green (build/release-2.7.0/verify-*.txt); the APK, build/release-2.7.0/app-release-2.7.0.apk (SHA-256 `2c4ec98c5c5e61e2c31ef6da3018747ed27102f098f8a446cea2bf64c60ff6a4`), is `com.doro.organizer`, signed with `0eb603b5…`, without the INTERNET permission. On 2026-12-01, after the owner's in-app backup, 2.10.0 with versionCode 4 (wave A, T41 to T48; the DEC-115 count by two classifiers and a judge was unanimous, build/versioning-2.10.0) was installed at 14:40:26 with `adb install -r`, an update without a popup: versionCode 3 → 4, 2.7.0 → 2.10.0, `firstInstallTime` 2026-11-22 22:01:55 unchanged (the notes are kept). With it the launcher entry moved from `MainActivity` to the alias `LauncherDefault` (T45): the app's launcher entry became `com.doro.organizer/.LauncherDefault` (the owner later switched it to `LauncherDoro`, below), and the owner found the home-screen icon in its usual place, the notes all there and Settings showing 2.10.0 with the new Appearance rows; the crash buffer and the events log showed no crash or ANR ("Device session of 2026-12-01 (SPEC T49, part 1)" below). The APK is the release build of `24b70a0` (between `da43729`, which T49's full run tested, and `24b70a0` only the version, tests and docs changed), built in the worktree `C:/claude/doro-release-2100` (since removed) with `assembleRelease`, `lintRelease` and `verificationGates` green (build/wave-a-t49/release-build.txt): build/release-2.10.0/app-release-2.10.0.apk (SHA-256 `0da778816a1c0bd9c3310b9a701a398391c789f1e5bf98db1a4e3587f3d879ee`); apksigner shows APK Signature Scheme v2 and one signer, certificate SHA-256 `0eb603b5…` (the installed app's key), and aapt2 shows `com.doro.organizer`, versionCode 4, versionName 2.10.0, no INTERNET permission, not debuggable. On the evening of 2026-12-01, after the owner's look at the new Doro icon on the debug app and an in-app backup, 2.10.2 with versionCode 5 (SPEC T50 and T51; DEC-115, the main session's count, which the owner chose over 2.10.1) was installed at 23:50 with `adb install -r`, an update without a popup: versionCode 4 → 5, 2.10.0 → 2.10.2, `firstInstallTime` 2026-11-22 22:01:55 unchanged (the notes are kept), and the launcher entry stayed `com.doro.organizer/.LauncherDoro`, the Doro icon to which the owner had switched the release app after 2.10.0's install; the owner found the home-screen icon with the new crop, the notes all there and Settings showing 2.10.2 ("all good, everything is great"), and right after the install the crash buffer and the events log showed no crash or ANR (build/release-2.10.2/install-before.txt, install.txt and install-after.txt, whose first block, 23:50:12, is that check; its recheck at 23:55 ran after the owner had unplugged the phone and read nothing). The APK is the release build of `aa55db5`, the version commit, after the standard verification at that commit (996 JVM tests with 0 failures, `lintDebug`, `verificationGates`, `benchmark-keeps`, the `qa` test compile, schemas, docs checker; build/release-2.10.2/verify-*.txt), built in the worktree `C:/claude/doro-release-2102` (since removed) with `assembleRelease`, `lintRelease` and `verificationGates` green (build/release-2.10.2/release-build.txt), and `release-smoke` passed on `qa` at the same commit (3 of 3, build/release-2.10.2/smoke-1): build/release-2.10.2/app-release-2.10.2.apk (SHA-256 `3ab62cc92055f1bc858c396fc744f44dd6753dd3c1402f4e83f0a01f28e793fd`); apksigner shows APK Signature Scheme v2 and one signer, certificate SHA-256 `0eb603b5…` (the installed app's key), and aapt2 shows `com.doro.organizer`, versionCode 5, versionName 2.10.2, no INTERNET permission, not debuggable. The APKs are kept in build/release-update, build/release-2.7.0, build/release-2.10.0 and build/release-2.10.2 (git-ignored), but an older versionCode no longer installs over the app, so the way back is the backup. Every later build installed on the phone takes the next versionCode and a version by DEC-115; the next one takes versionCode 6 and a version counted from 2.10.2. Every later update: an in-app backup first, then `adb install -r` of a release build signed with that key (`0eb603b5…`; section 5 sets a machine up for it); a release build signed with any other key fails to install on the signature: stop and ask the owner, never uninstall. The release build signs with that debug key until T27 configures the owner's key (DEC-109). At the owner's request every test package was removed from the phone (the debug, `qa` and `benchmark` apps, their test APKs, `androidx.test.orchestrator` and `androidx.test.services`) together with `/sdcard/googletest`; the device runs of 2026-11-25 and 2026-11-26 installed the debug app, its test app and the two androidx.test helpers again. Since the evening of 2026-12-01 the phone holds, besides the release app, the debug app (a build of `aa55db5`: 2.10.2, versionCode 5; installed for the owner's look at the new Doro icon, so it holds the owner's first-run setup and has the Doro icon chosen) with its test app (a build of `c22cbc4`, from T50's device part), the `qa` app with its test app, builds of `aa55db5` (2.10.2, versionCode 5; `release-smoke` of 2.10.2), the `benchmark` app with its test app, builds of `a7bedc5` (2.6.0, versionCode 2; installed by the last A/B run of 2026-11-28, A-5), and the two androidx.test helpers; they stay installed (section 4.3), so later runs from the same machine need no popups; HyperOS asks to confirm only a first install. Test runs never touch `com.doro.organizer` (DEC-15).
  - **Test apps moved to the owner's main laptop (2026-11-27, owner's request).** The debug, debug-test, `benchmark` and benchmark-test apps on the phone were all signed with the other laptop's debug key (`0eb603b5…`, checked with apksigner), so builds from the main laptop could not update them. They were uninstalled. That deleted test data only, and with it the benchmark seed. The debug app (2.6.0) and its test app were then reinstalled from the main laptop, whose own debug key is `fa385e7d…` (two first-install popups, both accepted; cold start 0.5 s, empty crash buffer). `com.doro.organizer` (2.6.0, `0eb603b5…`) was not touched, and the two androidx.test helpers stay (Google-signed). Whichever laptop runs the next device tests: if its debug key differs from the installed test apps', uninstall the debug and test apps first (test data only; ask the owner) and reinstall. A perf run reinstalls the `benchmark` app and its seed. The `qa` and `benchmark` apps and their test apps that the device session of 2026-11-28 installed come from the main laptop too, signed with its key `fa385e7d…`.
- **Waiting for the owner:** T27, a real release key, whenever the owner wants it: generate it yourself (keytool; the passwords never pass through a session), keep the file and its two passwords in the password manager plus one offline copy, never in the repo, on the phone or in the backup folder (DEC-109), and name it in `~/.gradle/gradle.properties` (the four `DORO_RELEASE_*` lines; the build already reads them). Switching the installed release app from the debug key to it takes one backup, uninstall, install and restore; until then, losing every copy of that debug key (`0eb603b5…`, section 5) costs the same steps.
- **Backlog (owner, 2026-11-22: nothing is fixed before Tuesday 2026-11-24, the weekly usage reset; then this list first, then T23):**
  - **BL-1 (major, T26): done 2026-11-25.** Every production file sync goes through `core.io.syncFile`: it calls `Os.fsync` and, when that fails, throws a `SyncFailedException` whose cause is the `ErrnoException`, so a failed key-state sync on a full storage is `StorageFull` again, and `FaultyStateSync` calls it too, so the `ENOSPC` case of `MaintenanceFailureTest` asserts a class production produces. `DefaultKeyVault`, `GenerationCommit`, `SafDocuments` and the biometric slot commits use it; `ArchitectureTest` rule 10 keeps `FileDescriptor.sync()`, `FileChannel.force` and `MappedByteBuffer.force` out of production code (`95d6337`, `930cb1e`, merge `5ca2750`). Phone, 2026-11-25 (build/chain/bl1): 206 class tests green (one known assumption skip, as in T22) and all 260 `CrashSafetyTest` rows; with build/bl1-red/red.patch exactly the two failure cases of `SyncFileTest` fail; `FileDescriptorSyncLosesErrnoTest` recorded a `SyncFailedException` without a cause for a closed descriptor and for a pipe. **Records released by the owner on 2026-11-26** (held since 2026-11-24): SPEC V18 and T26 name `syncFile`, §B B8 records the bug, and DEC-107 (4) and the Q16 row describe `syncFile` (build/bl1-held/decisions-dec107-q16.patch, merged with BL-10's phrase in DEC-107).
  - **BL-2 (minor, T25): done 2026-11-25.** `DbInvariantsTest` has a violation of INV-1's line check (100,000 line feeds) and a boundary note (`d55bdd8`); red and green on the phone (build/chain/blmain).
  - **BL-3 (phone, T25 and T26): done 2026-11-22.** Four new device tests fail without the changes (build/owner-red) and the selected tests pass with them (build/owner-green-a and -b); T25 and T26 are `x`.
  - **BL-4 (perf): done 2026-11-25.** Perf on the `benchmark` build from a cool phone, out of its case (DEC-108, CPU maximum 36.4 °C): 7 of 7 within budget (build/bl4-perf, `b700f62`): P-1 All p90 83.6 ms (T22: 83.7 ms), search 79.0 ms; P-2 medians 92 and 100 ms; P-6 medians 109 and 237 ms; batch actions 30 to 63 ms. The `benchmark` keep-rules hash is recorded with the run in DEC-103: `5f919245…` (742 rules; BL-1 added `SyncFileKt.syncFile` to the `813b5a46…` of the T25 and T26 follow-up); `qa` unchanged at `21b4062e…`. The `benchmark` app and its 10,000-note seed stayed on the phone for T29's P-8 (the owner, 2026-11-25), so that run needed no install popups; they were uninstalled on 2026-11-27 (the release app's paragraph above).
  - **BL-5 (docs): done 2026-11-24.** The follow-up's docs-and-records review (`6377653..39518f0`) was rerun and finished (`c761b2a`). Besides the rows it names, it aligned two more sentences of DEC-24 (Q14) with ui.md § 6.9 and the T25 fix: the line-break definition (U+000A alone; CR LF is one line break) and the load sentence (`EditorViewModel.applyLoaded` calls `ContentCap.cut`, which applies both limits). The owner approved them as recorded on 2026-11-25 (decisions.md sign-off item 13).
  - **BL-6 (SPEC): done 2026-11-24.** The T25 row and §B B6 no longer claim that the line cap ends every crash of DEC-105 (`c761b2a`).
  - **BL-7 (owner): accepted 2026-11-24,** with DEC-109's rewording, DEC-24's line-cap sentence and the SPEC record fixes of T22, T25 and T27 (decisions.md sign-off item 12).
  - **BL-8 (minor): done 2026-11-25.** `close()` logs its own constant `close: flow drain timeout` (`d55bdd8`; `DrainTimeoutLogTest` reads it from logcat); red and green on the phone (build/chain/blmain).
  - **BL-9: done 2026-11-24, the owner chose option A (keep the call, suppress its deprecation warning with a stated reason, no targetSdk move).** `ContentCaptureManager.setContentCaptureEnabled` is deprecated in API 37, and Android 17 lists it as no longer disabling content capture for apps that target 37 or higher; for targetSdk 35 it is expected to keep working (inferred, not yet observed). The call stays, in `MainActivity.disableContentCapture()` with a `@Suppress("DEPRECATION")` on that one statement and the reason in the helper's KDoc, so the build has no deprecation warning for it; DEC-66 and DEC-01 record that the protection rests on targetSdk staying below 37 and that moving targetSdk to 37 needs the owner's decision first (security.md § 8). No new DEC number and no new owner question; `WindowSecurityTest` is unchanged. Follow-up: after the phone first runs API 37, run `WindowSecurityTest` and record its `DoroSetupProbe` line in security.md § 8.
  - **BL-10 (minor, test flake): done 2026-11-26.** Two `DatabaseHolderTest` cases fail on the same timing precondition, the 200 ms minimum overlap in `LongStatement.assertPreconditions` (`DatabaseHolderTest.kt:717` at `b24a2c5`). In T29's implementation run both `exclusive_aFlowWhoseStatementIsRunningInSqlite_drainsOnlyAfterTheStatementReturns_andLeavesNoWal` (overlap about 145 ms) and `close_aFlowWhoseStatementIsRunningInSqlite_drainsOnlyAfterTheStatementReturns_andLeavesNoWal` (about 184 ms) failed (build/chain/n26/T29/green-data); in its verification the `close_` case failed again (about 110 ms; build/chain/n26/T29/final/data). The class passed 24/0 when run alone (build/chain/n26/T29/final/data-dbholder) and in green-listpos. The tests predate the R builds; T29 only changed an `observeOptions()` signature in that file. Root cause found on 2026-11-26 (build/bl10/investigation-wf_3beee1e5-b30.json): `LongQuery.boundFor` sizes the long statement from the last of two ~110 ms calibration samples, and in all three failures that sample was stalled by about 120–170 ms, so the statement ran about half as long as planned; the product behaved correctly every time. Round 1 (uncommitted): the fastest of five samples, the samples printed in the failure messages, and a pure `LongQueryCalibrationTest` that fails on the old rule. On the phone (build/bl10) RED-1 and RED-2 failed as predicted on the old rule and G1, G2 and G4 passed, but G3 (40 rounds of both cases, each a fresh `am instrument`) had 3 of 80 failures on the other side: a fast last sample (about 85 ms) sized about 4.71 million rows, the statement then ran 2.5–2.9× slower per row than the samples and ended 1.8–2.1 s after the drain began, over the 1,500 ms maximum. Round 1's premise, that a disturbance only adds time to a sample, is false on this phone. Round 2 (DEC-114, uncommitted, test only, every limit unchanged): the scene's long statement no longer comes from a calibration; it runs as counts of 100,000 rows, each its own query, until 800 ms after its start (`DeadlineCount`, `DeadlineCountTest`), and each of the two cases logs its timeline as one `DoroTimeline` line, passing or failing. A database closed under the run makes the next count throw, so a drain that did not wait cuts the run short, which fails as a product assertion (`the long run did not reach its deadline after the drain began`) before the 200 ms minimum. `RoomCloseDuringQueryTest` and `CancellationSignalStopsStatementTest`, with generous upper limits, keep round 1's fastest-of-five rule. Its phone sitting passed on 2026-11-26 (build/bl10/round2, harness `build/bl10/g3b-loop.sh`, which stops at the first unexpected result; DEC-114 (6)): RED-B, round 1's sizing with each statement made 3× as long, 6/6 fail on the 1,500 ms maximum; RED-A, the deadline scene with the drain short-circuited, 4/4 fail on `the long run did not reach its deadline after the drain began` (`IllegalStateException` on the closed database); every count 3× as long, 6/6 pass (overlap 609–710 ms); 40 rounds of both cases in alternating order with `pm clear` before each, 80/80 pass with overlaps of 594–641 ms (median 604) for runs of 16 to 49 counts; `DatabaseHolderTest` 24/0; `LongQueryCalibrationTest`, `DeadlineCountTest`, `RoomCloseDuringQueryTest` and `CancellationSignalStopsStatementTest` 22/0. Never lower the minimum to get green.
  - **BL-11 (minor, DEC-103): done 2026-11-26.** With T28 to T31 the `benchmark` keep rules grew from 742 to 754 (build/p8-perf/rules). Nine new rules keep app classes that the test hooks use. Three kept library members that no app source calls: `WindowCompat.getInsetsController` and `WindowInsetsControllerCompat.hide`, from `hideDialogKeyboard` in `testing/Keyboard.kt` (T31), and `kotlin.collections.LongIterator.nextLong`, from `(1L..800L).map` in `PerspectiveQueryPerfTest.pickerOptions_emitFirstWithinBudget` (T29, P-8). DEC-103 asks that code the `benchmark` test APK compiles call only library members the app already keeps, or inline-only functions, so that it does not change the measured build. Fix, test code only: `hideDialogKeyboard` hides the IME through `hideIme`, which makes the framework calls of androidx.core 1.19.1's `SoftwareKeyboardControllerCompat.Impl30`/`Impl20` (the root view's insets controller on API 30+, `InputMethodManager.hideSoftInputFromWindow` below); the P-8 test builds the same 800 ids with `List(800) { MISSING_ID + 1 + it }`. The regenerated rules (build/bl11/rules) have 751 blocks, only the three library blocks removed and nothing added, SHA-256 3c44dd5529cb1a93ae2f2cc897b8fd63e3234735fb6ca681949d6e9c4794bd54. On the phone: `AccessibilityTest` and `InputPolicyTest` 18/0 (build/bl11/device), which hold the only users of `hideDialogKeyboard` (`AccessibilityTest$Lists` `rowsCalendarEditorAndTheirDialogsSheetsAndMenus_everyClickable_hasA48dpTouchTarget` and `atTwiceTheFontScale_theEntityMenuAndTheRenameDialog_stayWholeAndReachable`, `InputPolicyTest$ListAndEditorWindows#everyDialogSheetAndMenuWindow_excludesAutofill`); P-8 on the `benchmark` build with these rules, from a cool phone (CPU maximum 31.3 °C), 1 of 1 within budget, p90 10.7 ms and 11.2 ms against 100 ms (build/bl11/perf; DEC-103, testing.md § 9). The build check this suggested was built as T35, the `benchmark-keeps` gate (`ab8cb66`, DEC-103 (6)).
  - **The backlog on `main` (2026-11-25):** merges `5ca2750` (BL-1) and `9aac9a6` (BL-9). On the merged tree the standard verification is green (678 JVM tests, lint, gates, schemas, docs checker; build/chain/verify), and so are 501 device tests on the phone (two known assumption skips: the content-capture case of `WindowSecurityTest` and the fsync case of `AtomicFileSyncAndStaleNewTest`): `WindowSecurityTest`, `DbInvariantsTest`, `DrainTimeoutLogTest`, `DatabaseHolderTest`, the 15 BL-1 classes and all 260 `CrashSafetyTest` rows (build/chain/merged). Before the push, three read-only reviewers checked the commits (hygiene and held items, merge correctness, record accuracy); their fixes are in.
  - **Full device regression on the backlog (2026-11-25, `b700f62`):** 1,211 tests, 0 failures, the same two known assumption skips, in 13 chunks by package (PerfTest and RealBiometric excluded, as for T22's 1,197), every chunk on its first attempt (build/chain/regression). It is the baseline for the R builds: a later failure that this run passed points to the R work first, except a known flake recorded with its own analysis (BL-10).
- **Schema version 1 is released (2026-11-22):** the owner keeps real notes in the release app, so `config/released-schema-versions.txt` lists 1 and the `schema` gate freezes `app/schemas/.../1.json`. Any change to the database layout now needs `AppDatabase.VERSION` 2 with a migration and its test (CLAUDE.md rule 11); never again change version 1 in place as DEC-106 did before the release. Updates install over the app (`adb install -r`, same key) and keep the notes; ask the owner for a backup in the app before each one. Its M-20 fixture files (v1-plain.db, v1-password.db, manifest) are still to make, in T23.
- **The owner uses the release app until Tuesday (2026-11-22 on) and notes the bugs met in real use** (steps, expected, seen, time, repeatable). Done 2026-11-24: the list is REQUEST_AND_SUGGESTION.md; the owner approved R-1 to R-4 and deferred or dropped the rest (build/r-design/owner-answers-2026-11-24.md, not in git). The rule stays for later lists: the session starts by asking for that list and triaging it with the backlog: a bug the backlog work or T23 touches is fixed, others join the backlog, and notes that settle a T23 item (for example M-12, M-21) are recorded there. For a crash, read the system crash buffer (`adb logcat -d -b crash`) once the phone is connected.
- **The owner's requests of 2026-11-24 (REQUEST_AND_SUGGESTION.md):** the owner approved R-1 to R-4 and answered Q17 to Q31 (decisions.md § Owner questions; no question is open). Their docs and SPEC rows are applied (`docs: R-1 to R-4 records`; on 2026-11-26 the owner approved those rows and the DEC texts the builds amended, with the record wording fixes of that review, sign-off item 14), and they were built overnight on 2026-11-26 in this order, all before T23 (Q26), each through the section 3 pipeline with the phone on USB (evidence in the git-ignored build/chain/n26/<task>/):
  - **T28 = R-3** (DEC-110; Q17, Q27, Q28): a list at its very top stays there, the list an editor returns to shows the note just created, and a scrolled list keeps its place, also for edits. **Built** (`c7fc81a`, `fb6be94`): I-58's 31 cases (30 in `ListPositionUiTest`, (n2) in `ListPositionFontScaleTest`) pass on the phone except (n), which skips by its precondition: on the Poco F7 at font scale 1 the single-column Calendar's first row never fits below the month grid (it ends at 2159 px, the limit is 2073 px), so a revealed note's row comes to the top and the grid scrolls off; the keep-grid decision is tested on the JVM, DEC-110 (2) records it and M-28 has the owner judge it. The stop rule did not apply: `requestScrollToItem` in the composition works on this phone. Red: with the reveal, top and keep moves removed, the 17 cases the docs name fail by their position assertions.
  - **T29 = R-4 with R-4b** (DEC-111; Q19, Q20, Q29, Q30, Q31): Add person lists the people of the note's projects first; a person or project created earlier in the same edit shows checked (R-4b, R-4's finding F1, inside T29 by the owner's choice). **Built** (`d226b9d`, `b24a2c5`): `PickerGroupsUiTest` 13/0 on the phone. Red: with the picker opened at once, without the save first, its two R-4b cases fail on the phone and exactly the ten new `requestLinks` cases fail on the JVM. DEC-111 (7) now has the screen take the request through `takeLinksRequest(isTop)`, and a request whose save ends while the editor is off screen (a tab switch, Home or a lock during the save) opens its picker when the editor is next composed (no M-item checks this yet; approved by the owner with sign-off item 14). P-8 passed on 2026-11-26 from a cool phone (build/p8-perf, `39e9585`, CPU maximum 35.2 °C): p90 5.3 ms and 6.5 ms against its 100 ms budget, with the `benchmark` rules `074b27c0…`, and again with BL-11's rules `3c44dd55…` (build/bl11/perf; DEC-103).
  - **T30 = R-2** (DEC-112, DEC-110 (4); Q18, Q27): "All people" / "All projects" in the title's picker returns the tab to its list of everyone and forgets the choice; a newly chosen person, project or day opens its list at the top. **Built** (`9a4b858`, `0aece01`): the review found that a real day tap moved the single-column Calendar's grid by about 229 px, against Q27 and V41; the fix makes the loading and empty items fill the viewport below the header, with red runs. DEC-110 (4) records what remains for the owner to judge in M-30: when a day's rows end above the viewport's bottom the list settles and the grid can move down by up to the missing height, and an empty or loading day's list can scroll by the grid-plus-header height. `TopAnchor.positionForPicker` stays as a guard although I-63 (i) passes without it on this phone (DEC-112). Red: with rule 4's effect removed, I-64 (p1), (p2), (p3), (p6), (p8), (p9), (t), (w) and `NoteListBodyRulesUiTest` (c1) to (c3) fail.
  - **T31 = R-1** (DEC-113; Q21, Q22, Q23): a ⋮ menu in the People and Projects top bar renames or deletes the person or project shown. **Built** (`c5875b8`, `48a4746`): `EntityRenameTest` 12/0 and `EntityMenuUiTest` 13/0 on the phone; no red run, as a new feature. DEC-113 (4) and (6) gained three rules: a rename with a blank field does nothing; one "Delete…" impact read at a time, cancelled by any change of the open dialog; a Rename or Delete dialog restored in All, Calendar or Orphans is dropped. The new dialogs' titles were plain text, like the other confirmation dialogs, until T33 (R-1 F4, `9b11f71`) made every dialog and sheet title a heading (DEC-116).
  - Each task builds on the one before (build/r-design/PLAN.md, section 7, lists the seams). The design records (the drafts, the plan, the owner summary and runs/) are in build/r-design, not in git.
  - **Q31, answered 2026-11-25 ("yes, keep it"):** R-4b's fix keeps its recorded form: the editor saves the note first, then opens the picker with the entity checked, by name in the first group; a failed save keeps the picker closed. The owner still judges the wait on the phone in M-29 (b). No question is open, so no test name ends in a question id, and the `test-names` check covers every id (testing.md § 1, § 9).
  - **Deferred by the owner:** R-5 (import and templates; Q25), R-6 (REA Notion, owner note 61), and DeepSeek's suggestions S-1 except the rename (details, status, a directory screen, merging; Q22), S-2, S-3, S-5, S-6, S-7 and S-11. **Dropped:** S-4 (people × projects matrix), S-8 (saved teams), S-9 (date shortcuts, reminders and notifications) and S-10 (share into the app, home-screen widget). **The duplicate project** is the owner's to fix by hand (Q24): batch Associate its notes to the kept project, then delete the other one from the Projects tab's ⋮, which the owner's release app has had since its update of 2026-11-26.
- **T32 to T40: built on 2026-11-28 without the phone; their device tests, owed red runs, `release-smoke` and `perf` ran the same evening** ("Device session of 2026-11-28" below), and their manual checks follow in T23's sitting ("Next"); they ship in 2.7.0 (DEC-115).
  - **T32 to T35: built and committed on 2026-11-28.** They were built on the owner's go of 2026-11-27 ("do #1 #2 #3 #4": #2 the small-fixes build, #3 BL-11-gate). Each was built in a run of its own with `phone: false`, runTag `n27`, because the phone was with another session until the weekend; the evidence of each (red patch and hashes, expected failures, red run and compile folders, `red_evidence.json`) is in the git-ignored build/chain/n27/<task>/.
    - T32 = R-4b F-b1, the delete picker lists an entity created earlier in the same edit under "Linked to this note": `69577d7` (docs record `417aa27`).
    - T33 = R-1 F4, dialog and sheet titles are TalkBack headings (DEC-116): `9b11f71` (docs record `7569348`; `8680c7f` fixed the SPEC T33 row's text).
    - T34 = X-5, a confirmation before batch "Remove date" (DEC-36): `a4c7cdf` (docs record `2b10033`).
    - T35 = BL-11-gate, the `benchmark-keeps` build gate `:app:checkBenchmarkLibraryKeeps` (DEC-103 (6)): `ab8cb66` (docs record `0482776`). Its design sized it M, not the S that was listed; the owner chose M on 2026-11-28 (`d490f0f`). The standard verification (section 3 and the script's `VERIFY_CMDS`) runs the gate, and section 6 has its stale-output pitfall (the main session's share of the T35 row, with README.md's test commands).

    **Done on 2026-11-28,** with T23's full `device-tests` run on the final code: the owed device red runs, by the worktree procedure of section 3 (Owed red runs), oldest task first and before the device tests at HEAD; each failed as its `red.expected` says. The device classes of each task passed in the full run at `a7bedc5`.
    - T32 at `69577d7` (build/chain/n27/T32/main-red-device-1): `PickerGroupsUiTest`'s two owed cases failed, 2 of 2: `deletePerson_afterAPersonCreatedInAnEarlierVisit_savesFirst_listsHerLinkedToThisNote_andDeletesHerAlone` on the `editor_content` `assertExists`, one of the two failures its `red.expected` allows, and `deleteProject_afterAProjectCreatedInAnEarlierVisit_listsItLinkedToThisNote_andBackKeepsItsChip` on the missing "Linked to this note" heading. The red run used T32's committed test version (`red.tests.sha256`); the full run checked `c5f4b9b`'s version at HEAD, whose I-62 (a) and I-67 (a) create Dora and Zoe so that they prove name order inside the first group (testing.md). Its device classes: `PickerGroupsUiTest`, `EditorViewModelTest`, `OrphanFlowTest`, `EntityMenuUiTest`, `InputPolicyTest`, `EntityPickerUiTest`, `EditorReopenTest` and `NavigationTest`.
    - T33 at `9b11f71`: `AccessibilityTest$Gates#dialogs_everyTitle_isAHeading` (main-red-device-1) failed with the titles of 26 of 26 windows not headings, and `$Lists#listAndEditorDialogsAndSheets_everyTitle_isAHeading` (main-red-device-2) with 9 of 12: every window but the three sheet windows (the date filter sheet, alone and under its end picker, and the unlink sheet), which stay headings. Its device classes: `AccessibilityTest`, `ShellDialogsTest`, `InputPolicyTest`, `SpecStringsUiTest`, `WindowOverlayPolicyTest`, `BatchUiTest`, `ListInputUiTest`, `NoteDeleteTest`, `EntityMenuUiTest`, `GateUiTest`, `ForgotPasswordUiTest`, `FingerprintUiTest`, `MaintenanceStatusHostTest`, `RestoreUiTest`, `BackupUiTest`, `KeyChangeUiTest`, `SettingsLockUiTest` and `ListPositionUiTest`.
    - T34 at `a4c7cdf` (main-red-device-1): `RemoveDateUiTest` failed 2 of 2 on "nothing is written before the confirmation" (expected `[]`, but was `[SetDateCall(noteIds=[1, 2], date=null)]`). Its device classes: `RemoveDateUiTest`, `BatchUiTest`, `AccessibilityTest$Lists`, `InputPolicyTest$ListAndEditorWindows` and `SpecStringsUiTest#dialogStrings_areTheTextsOfTheStringsTable`.
    - T35: the dependency of V44 is observed: the `perf` run's Gradle output (build/t23/perf/perf-1/gradle.txt) runs `:app:checkBenchmarkLibraryKeeps` (line 82) before `:app:connectedBenchmarkAndroidTest` (line 132), as DEC-103 (6) records.
    - Two lessons of these runs are in section 4.3 (a nested class's method as `tests_regex`) and section 6 (`git worktree remove` on Windows).
  - **T36 to T40, FF-16 themes (DEC-117): built and committed on 2026-11-28.** The owner chose FF-16 as the first future feature to design and answered its three choices on 2026-11-28, then gave the go the same day with the recommended answers to the design's two questions (DEC-117 (10), `ed2c235`). Each task was built in a run of its own, in the order T36 to T40, with `phone: false`, runTag `n28`, and the `stopRules` of the SPEC rows' `stop:` clauses; none was tested on a phone during its build. The evidence of each is in the git-ignored build/chain/n28/<task>/ (T36 to T38: red patch and hashes, expected failures, red run folders, `red_evidence.json`; T39 and T40: `red_evidence.json`, red not applicable to new behaviour, and T40's verification logs); the design package (summary, review fixes, defaults, colors and contrast) is in the git-ignored build/ff16-design/. No device red run was owed (every `owed_red_runs` is empty; T37's ordering race cannot be reproduced on demand). docs/future-features.md no longer lists FF-16. In 2.7.0 the five tasks are one medium unit, which raised MINOR (DEC-115).
    - T36 = the schemes: `AppTheme`, the 48-role Ark and Doro color schemes, `colorSchemeOf`, I-70 and I-71: `d834f35` (docs record `c4a5711`).
    - T37 = the theme setting, the live theme and the splash hold (DEC-117 (1), (4)): `2a79871` (docs record `a425601`).
    - T38 = the window background and the API 31+ splash (DEC-117 (5)): `c2f2162` (docs record `b1ba3a2`); then the main session's `d5967c6` added the `qa` test compile to the standard verification (section 3) and `4702733` made the SPEC T38 row name `ActivityAppearance` as built.
    - T39 = the accents, the gate logo's tint and the today marks (DEC-117 (6)): `d30010e` (docs record `82dc73e`).
    - T40 = Settings › Appearance › Theme with its dialog (DEC-117 (7)): `8e6a735` (docs record `c322add`); `config/benchmark-library-keeps.txt` gained two `Intrinsics` entries (DEC-103 (6)). After these builds the `benchmark` test APK's keep-rules hash is `062440e4c26aafe4792df861465180658d65226238430235b831d845efd5c171` (DEC-103 (5)), which the `perf` run of 2026-11-28 recorded.

    **Done on 2026-11-28,** with T23's full `device-tests` run on the final code, after T40; T23's manual checks follow in its sitting ("Next"):
    - The device classes the five runs could not run (each run's `phone_tests_not_run`, checked against `app/src/androidTest*` on 2026-11-28) passed in the full run at `a7bedc5`; all 45 device classes that T32 to T40 owed ran in its group A (418 tests). By package: `ui.theme`: `ThemeUiTest` (all eight methods of `$RealGate` and `$ScriptedGate`, none skipped: I-72 (a)–(c) and (e)–(h); (d) is `WindowSecurityTest$SettingsNeverRead`); `ui.settings`: `ThemeSettingsUiTest`, `SettingsRowsUiTest`, `KeyChangeUiTest`, `BackupUiTest`, `RestoreUiTest` and `SettingsLockUiTest`; `settings`: `SettingsStoreTest`; `data.maintenance`: `ForgotPasswordTest`; `ui`: `WindowSecurityTest`, `WindowOverlayPolicyTest`, `SpecStringsUiTest`, `AccessibilityTest`, `GateUiTest` and `InputPolicyTest`; `ui.gate`: `KeyStoreLineUiTest`, `FingerprintStringsTest`, `FingerprintUiTest`, `ForgotFlagTest`, `ForgotPasswordUiTest` and `PasswordScreenTest`; `ui.notes`: `CalendarTest`, `BatchUiTest`, `RemoveDateUiTest`, `EmptyStateUiTest`, `EntityMenuUiTest`, `ListInputUiTest`, `ListPositionUiTest`, `ListPositionFontScaleTest` and `SavedStateBudgetTest`; `ui.common`: `PickerGroupsUiTest` and `MaintenanceStatusHostTest`; and, because the gate screens changed (T39's verifier), `session`: `FingerprintUnlockTest`, `KeyStoreRecheckTest`, `KeyUnavailableLockTest`, `PasswordModeReturnTest`, `ReturnRouteMatrixTest` and `UsePasswordTest`. (T38's run listed `WindowSecurityTest` as `ui.security.WindowSecurityTest`; the class is `ui.WindowSecurityTest`.)
    - The `release-smoke` job on the `qa` build (testing.md § 9): build/t23/smoke/smoke-1, 3 of 3, `ReleaseSmokeTest` (package `smoke`, in `src/androidTestQa`) with L-57 `theSplashStyles_resolveByName_toTheirBackground`.
    - Perf: the `perf` run recorded the new `benchmark` keep-rules hash above (build/t23/perf/rules; DEC-103 (5), testing.md § 9). P-5's cold start for M-18 is manual and was not run.
    - On the phone the full run passed I-72 (e) and (h): (e) found a `ColorDrawable` of `doro_background` under the decor view's wrappers, but the test does not record which wrappers it unwrapped, so it does not show that a `LayerDrawable` was there (testing.md I-72); (h) found Material 3's today description and passed with the real clock. Still manual: whether HyperOS honours `setSplashScreenTheme` (M-34) and the 3-button navigation bar's color on Android 15+ (M-33 (b)).
    - For T23's sitting: M-33 and M-34 (the owner judges the colors and DEC-117 (9)'s defaults), M-07 and M-08 in each theme, the visual check of `ic_palette` (path data written offline in T40; SPEC T23 row) and P-5 for M-18.
- **Device session of 2026-11-28** (T23's full `device-tests` run, `release-smoke` and `perf`, and the owed red runs of T32 to T34; evidence in the git-ignored build/t23/ and, for the red runs, build/chain/n27/<task>/). At 20:09 the owner plugged in the phone (POCO F7, Android 16, HyperOS 3, up 8 days 11 h) and gave the go for the owed red runs and the new device tests, the full `device-tests` run, `release-smoke` and `perf`, not the manual checks. At the start the release app (2.6.0, versionCode 2) was untouched; the debug app and its test app (the main laptop's key `fa385e7d…`, installed 2026-11-27) and the two androidx.test helpers were installed, the `qa` and `benchmark` apps were not; the crash buffer was empty. `stay_on_while_plugged_in` was set to 7 for the runs and back to 0 at 22:39. The main session drove the runs with git-ignored scripts: build/t23/devrun.sh (one connected run, up to three attempts, retried only on a USB loss or a missed install popup, a folder per attempt), build/t23/red-runs.sh (the owed red runs' worktrees, prepared, then run), build/t23/full-run.sh, build/t23/p1ab.sh (the A/B), build/t23/coverage.js (failures, skips, duplicates and source classes without a result) and build/t23/perfcmp.js (perf JSON side by side). No run lost the USB link.
  - `release-smoke` on `qa` (two first-install popups, tapped by the owner): build/t23/smoke/smoke-1, 3 of 3 with L-57; the `qa` test-APK keep rules are `21b4062e…`, unchanged.
  - `perf` on `benchmark` at `a7bedc5` (two first-install popups): build/t23/perf/perf-1, from a CPU maximum of 36.4 °C (build/t23/perf/cooldown.txt), 7 of 8: P-1 failed (All p90 127.6 ms, common-term search p90 115.3 ms, budget 100 ms). The rules `062440e4…` (2,801 lines) are archived with their `.sha256` in build/t23/perf/rules, the seven JSON files and `seed-10k.db` in build/t23/perf/output; `benchmark-keeps` ran first (T35 above). P-5 was not run (M-18, manual).
  - Perf A/B (build/t23/p1ab: summary.txt, settle.txt): A = `a7bedc5` in the main tree; B = `b700f62` (BL-4's code, which passed on 2026-11-25 with All p90 83.6 ms), built in the worktree `C:/claude/doro-perf-b700f62` (removed on 2026-11-29) with only versionCode 1 → 2 changed, so that it installs as an update; B's rules `5f919245…`. Each run is the whole `@PerfTest` set after a cooldown to at most 40 °C (A-1 has no cooldown line). Before a restart (20:27 to 20:46) P-1's All p90 was A-1 135.1, B-1 156.1, A-2 128.9, B-2 230.7 and A-3 128.6 ms. The owner approved a phone restart (`adb reboot` at 20:46:50, PIN at 20:47:41); after about 11 minutes to settle: A-4 102.5 ms (fail), B-3 82.3 ms (pass), A-5 99.5 ms (pass), the common-term search about 75 ms in all three. Every other P-n stayed within budget in every run.
  - P-1 analysis (workflow `wf_bf310245-7a7`: three analysts, a synthesis, two refuters and a final pass; build/t23/p1ab/analysis/P1-ANALYSIS.md): no code regression, with high confidence (on P-1's path A and B do the same work except one extra static call in A, `FlowKt.flow`, which A's keep rules pin; R8's other differences there are call shapes of equal cost; `libsqlcipher.so` is identical); the phone's state is the likely cause, with medium confidence (Room's query worker threads ran 1.2 to 3 times slower for seconds in both builds; the restart is confounded with a new ART module, libart `7087b2f2…` → `042395bb…`, plain → generational CMC GC). After the restart `a7bedc5` sits at the budget line.
  - The owed red runs of T32 to T34 followed (21:08 to 21:12; records above), then the full `device-tests` run at `a7bedc5` in the main tree (build/t23/full, 21:12 to 22:38): 12 chunks by package, group A (`ui.*`, `settings`, `session` and `ForgotPasswordTest`: every class T32 to T40 owed) before group B (the rest), each chunk passing on its first attempt. 1,360 testcases, 0 failures, 3 skipped by assumption (`WindowSecurityTest$SettingsRead#contentCapture_isDisabledForMainActivity_onceReady`, no `ContentCaptureManager`; `ListPositionUiTest#n_calendarAtItsVeryTop_whoseFirstRowFits_showsANewNoteOfTheDayAsItsFirstRow_withTheGridInPlace`, the precondition DEC-110 (2) records; `AtomicFileSyncAndStaleNewTest#finishWrite_fsyncsTheNewFile_beforeItRenamesItOverTheBase`, the known fsync skip), no testcase twice; every source test class outside the `perf` package has results except `BiometricSlotDeviceTest` (`@RealBiometric`, the owner's finger) and three private helper classes. That is 149 more than the 1,211 tests of 2026-11-25 on `b700f62` (testing.md § 9 `device-tests`).
  - The owner's decisions of 2026-11-29: DEC-108 stays as it is (the owner was offered an amendment, a phone restart and a recorded settle before every perf run, and declined it); one diagnostic P-1 run under a Perfetto system trace during T23's session; M-18, the perf sign-off, stays open for T23.
- **T41 to T48, wave A (FF-17, FF-18, FF-08 stage 1; DEC-118 to DEC-120): built on 2026-12-01 without the phone; their device tests, owed red runs and `release-smoke` ran in T49 the same day** ("Device session of 2026-12-01 (SPEC T49, part 1)" below), and their perf cases, visual checks and manual checks follow in the rest of T49 ("Next"); they ship in 2.10.0 (DEC-115). Each task was built in a run of its own, in the order T41 to T48, on the owner's go of 2026-11-29, with `phone: false`, runTag `wA` and, as `stopRules`, the text of DESIGN.md § 7 for that task; no stop rule held. Each run committed the recorder's docs record before the task's own commit. The evidence of each is in the git-ignored build/chain/wA/<task>/ (T41 to T43 and T45 to T47: red patch and hashes, expected failures, red run folders and `red_evidence.json`, with compile folders for the five that owe device red runs; T44 and T48: `red_evidence.json`, red not applicable to new behaviour, and their verification logs).
  - T41 = FF-17's picture store and picking, no UI (the `pictures` package, the two picture launchers, the data reset, the import rules): `825f886` (docs record `09f330a`).
  - T42 = FF-17's after-unlock picture, the veil, the Settings picture row and the Erase text: `6c5f13e` (docs record `f023f7a`); the main session's `de649b0` followed (Lessons from wave A, below).
  - T43 = FF-17's before-unlock picture, the gate panel and its Settings row: `bfd598d` (docs record `e7fecb2`).
  - T44 = FF-18's Doro icon art (the generator, the adaptive icon XML, the background color, ten PNG layers, the I-80 oracle): `859439f` (docs record `6b0bc27`).
  - T45 = FF-18's app icon setting, the launcher aliases, `LauncherIcons` with its start check, and the manifest gate: `cb87a07` (docs record `e8cd77c`). The launcher entry moves from `MainActivity` to the alias `LauncherDefault` with the same icon and label (M-37 (a0)).
  - T46 = FF-18's Settings › Appearance › App icon row, its dialogs, the switch and the Erase text's icon clause: `023d053` (docs record `8719bf2`).
  - T47 = FF-08 stage 1's templates: the table, the outline, the dialog and the save rule: `0d9185b` (docs record `a1ad6f3`). An API outage cut its reviews, and the run was resumed (section 6).
  - T48 = FF-08 stage 1's entry, "Use template…" in a new note's ⋮ menu, and the focus after a pick: `da43729` (docs record `ed284a8`).

  **Owed to T49.** The device red runs each task owes, and its concerns, are collected in the git-ignored build/wave-a-t49/owed.md: 14 owed device red runs (seven of T41, one each of T42 and T43, two of T45, three of T46; T44, T47 and T48 owe none), to be run in T49 with the worktree procedure (section 3, Owed red runs), and the device test classes that each run added, changed or could not run, which T49's full `device-tests` run is to cover. Both were done on 2026-12-01 ("Device session of 2026-12-01 (SPEC T49, part 1)" below).

  **The version: 2.10.0 with versionCode 4, counted on 2026-12-01 and installed the same day** (DEC-115, build/versioning-2.10.0). Two independent classifiers and a judge counted from 2.7.0 (`b1bbe9a`) and agreed on every class and on the result (apart from presentation, they differed only on whether FF-17's unit applies at T42 or at T43, which changes no number): wave A's three features are one medium unit each, applied at the first commit a user can reach: FF-17 at T42 (2.8.0), FF-18 at T46 (2.9.0) and FF-08 stage 1 at T48 (2.10.0); §B gained no row, so there is no fix unit, and the 11 docs, spec and pipeline commits ship no behaviour. The closest call: FF-08 stage 1 as a patch would give 2.9.1. The 2.10.0 version commit `04ab734` sets `versionCode` 4 and `versionName` "2.10.0" in `app/build.gradle.kts` and extends DEC-115; it is also the main session's first docs commit after T43, T46 and T48, so docs/future-features.md no longer lists FF-17 and FF-18, and its FF-08 row keeps only stage 2 (that file's Precedence rule). Nothing that T49 did before the install changed what ships, so the count stood: T49's only commit so far, `24b70a0`, changed tests and docs/testing.md, §B gained no row, and at M-37 (c) the owner accepted the Doro icon for 2.10.0 (a wider crop was then listed for later as X-11 in docs/future-features.md § 3, and was built that evening as SPEC T51). On 2026-12-01, after the owner's in-app backup, 2.10.0 was installed over the release app (the release app's paragraph above). A change that the rest of T49 brings to what ships goes into the next version, counted by DEC-115 from 2.10.2 (which took versionCode 5 that evening, with SPEC T50 and T51), with versionCode 6.
- **Device session of 2026-12-01 (SPEC T49, part 1)** (T49's full `device-tests` run and the fix of its four failing tests, the 14 owed red runs of T41 to T46, `release-smoke`, M-37 (a0) to (e), the attempt at M-38 and the install of 2.10.0; evidence in the git-ignored build/wave-a-t49/ and, for the red runs, build/chain/wA/<task>/). The phone: the owner's POCO F7, Android 16, HyperOS 3, in night mode ("yes"), as found. With the owner's OK `stay_on_while_plugged_in` was set to 7 at 10:30, back to 0 at 12:19 when the owner took the phone away, to 7 again at 13:00 and back to 0 at about 14:46 at the end. The main session drove the runs with git-ignored scripts, each device run through build/t23/devrun.sh: build/wave-a-t49/full-run.sh (the full run's chunks), build/wave-a-t49/red-runs.sh (the owed red runs' worktrees, prepared, then run), build/wave-a-t49/fix-rerun.sh and build/wave-a-t49/smoke-f6.sh; its plan is build/wave-a-t49/RUNBOOK.md. The owner stopped for the day with the rest of T49 open ("Next").
  - M-37 (a0), before the first install of a build with the launcher aliases: on page 2 of the home screen the icons are, in reading order, the `benchmark`, debug and `qa` copies (found with a read-only watcher of the foreground app while the owner tapped each). At 10:35:58 the prebuilt debug APK of `da43729` was installed alone (an update, no popup); the debug app's only launcher entry became `com.doro.organizer.debug/com.doro.organizer.LauncherDefault`, and the owner saw the debug icon stay in the same place.
  - The full `device-tests` run (SPEC T49 (1)) at `da43729` in the worktree `C:/claude/doro-t49-full` (build/wave-a-t49/full, 10:37 to 12:19; the worktree was removed at the end of the day, because its builds, versionCode 3, no longer install over the debug app): 13 chunks by package, group A (A0 `pictures`, `core.external` and `core.launcher`; A1 `ui.theme`, `ui.settings` and `settings`; A2 `ui.gate` and `session`; A3 `ui` without its sub-packages; A4 `ui.notes`; A5 `ui.common`, `ui.editor` and `ui.navigation`; A6 `ForgotPasswordTest`) before group B (B1 to B6: the rest), each chunk on its first attempt. 1,473 distinct tests, 4 failures (one in A2, one in A3 and two in A5), 3 skipped by assumption, the known ones (`WindowSecurityTest$SettingsRead#contentCapture_isDisabledForMainActivity_onceReady`, `ListPositionUiTest#n_calendarAtItsVeryTop_whoseFirstRowFits_showsANewNoteOfTheDayAsItsFirstRow_withTheGridInPlace`, `AtomicFileSyncAndStaleNewTest#finishWrite_fsyncsTheNewFile_beforeItRenamesItOverTheBase`), no testcase twice; build/t23/coverage.js found results for every instrumented test source class outside the `perf` package except the helpers `MainActivityProbe`, `WindowRecorder` and `RecordingCallback` and `BiometricSlotDeviceTest` (`@RealBiometric`, the owner's finger). That is 113 more than the 1,360 testcases of 2026-11-28. `GateUiTest$TaskSwitch`, the regression check of SPEC T49 (3), passed.
  - The four failures, each a wave-A test on its first phone run, were diagnosed read-only by two workflows (`wf_01f14db4-c5d`, `wf_bc1c6a50-eb5`; build/wave-a-t49/diagnosis), and an independent verifier checked each diagnosis: all four are test defects, and the app meets its spec. (1) `GatePictureUiTest#aPicturePublishedWhileTheForgotPasswordScreenShows_keepsTheButtonsFocus`: in touch mode a Material 3 button takes no focus (clickables are `Focusability.SystemDefined`). (2) `AccessibilityTest$Gates#atTwiceTheFontScale_thePictureRows_stayWholeAndReachable`: an unscoped lookup found "Choose" twice (T43 added the second picture row). (3) `TemplateDialogTest#cancel_dismisses_andChoosesNothing`: `performScrollTo` on the fixed Cancel button. (4) `TemplateLifecycleTest#aLockWithTheDialogOpen_keepsNothing_andAfterTheUnlockTheDialogIsBack`: the fake process stopped under a RESUMED activity, a state the phone never produces. Besides, `GateUiTest$States` sent system keys that left the whole device outside touch mode for every later test. `24b70a0` fixes the four tests and that leak (the fix-round workflow `wf_806da1bf-d04`: an implementer, three reviewers and a fixer; the main session added the touch-mode rule of testing.md § 1). On the phone, from the main tree with those changes just before their commit (14:12 to 14:16, build/wave-a-t49/fix-rerun): the three fixed classes 19/19, `AccessibilityTest$Gates` 8/8 and `GateUiTest` 6/6, so the Forgot password button keeping its focus when the picture arrives (DEC-118 (6)) and the template dialog coming back after a lock (DEC-120) passed on the phone for the first time.
  - The 2.10.0 version commit `04ab734` was made at 13:11, after the standard verification (980 JVM tests and the rest; build/wave-a-t49/close-out-verify).
  - The 14 owed device red runs (SPEC T49 (2)), 13:11 to 13:17 in seven Gradle runs, each in a worktree at its task's commit (build/wave-a-t49/red-runs.sh, summary build/wave-a-t49/red-summary.txt, evidence build/chain/wA/<task>/main-red-device-<n>/), all failed because of their `red.patch`, as `red.expected` says: T41 at `825f886` in two runs, the 12 failures its `red.expected` predicts, each with its message, while the other 6 cases of those runs passed; T42 at `6c5f13e`, the 3 predicted `ListPictureUiTest` failures (the phone was in dark mode, and `red.expected` quotes the light-mode colors of the same assertion); T43 at `bfd598d`, exactly as predicted; T45 at `cb87a07`, run 1 (`LauncherIconsDeviceTest#switchTo_doro_leavesOnlyItsEntry_andKeepsTheProcessAndTheActivity`) with the instrumentation process killed at the first switch, as predicted; T46 at `023d053`, the 3 predicted failures, exactly. T45's run 2 (`LauncherIconsDeviceTest#reconcile_oneOtherAliasOn_adoptsIt_andChangesNoAlias`) failed one step earlier than predicted: system_server killed the process about 70 ms into the test instead of the assertion "writes expected [Default] but was []", because the same `red.patch` removes `DONT_KILL_APP` (part 5), so the alias call of part 2 (a switch instead of the adoption) kills it; the test's own `LauncherAliasReset` is not patched and passes `DONT_KILL_APP`, so the kill proves part 2's alias call: a valid red, and `red.expected` now carries a note saying so. Each red worktree's `git worktree remove` failed on `Filename too long` again, and the fallback of section 3 (Owed red runs, step 6) removed them.
  - M-37 with the owner, on the debug app (the clean `da43729` build reinstalled at 13:23 over the red-patched one): (a) "Change and close" closed the app at once and removed its task from Recents (events at 13:24:07); the process stayed (`DONT_KILL_APP`); the Doro icon took the old icon's place (page 2, second icon) with no dead icon left, and the launcher query showed only `LauncherDoro`. (b) It opened normally from the Doro icon (13:30), and Settings › Apps shows the Default icon. The owner said that the start shows Doro's face, but screen recordings of a cold start through `LauncherDoro` and of a real launcher tap (60 fps; build/wave-a-t49/splash/sheet.png and sheet-tap.png) show the usual glyph on the start screen in every frame and Doro's face in none, so the start screen keeps the logo as designed (the owner most likely saw the icon itself). (c) The owner finds the Doro icon "too zoomed in" (its 72 dp visible square was then (56, 100)–(616, 660) of the 768 × 768 picture, SPEC T44's crop of DEC-119 (7), so the picture's edges stayed outside it; SPEC T51's wider crop replaced it that evening, DEC-119 (12)): accepted for 2.10.0, and the owner wants a wider crop later ("we can change this later one day"; docs/future-features.md § 3, X-11). (d) and (e) were skipped: the owner uses no themed icons and no icon pack. (f), (g) and (h) are open.
  - M-38 was not run: `adb shell pm enable` and `pm disable` of the debug app's aliases are refused on Android 16 / HyperOS 3 (`java.lang.SecurityException: Shell cannot change component state`), the case testing.md M-38 says to skip and report. The start check's logic passed on the phone in `LauncherIconsDeviceTest` (the full run, chunk A0).
  - `release-smoke` on `qa` at `24b70a0`: 3 of 3 (build/wave-a-t49/smoke-f6/smoke-1). `ListPictureUiTest` in light mode (`cmd uimode night no`, then back to `yes`): 5 of 5 (build/wave-a-t49/smoke-f6/listpicture-other-mode-1); it passed in dark mode in the full run.
  - The install: the owner made an in-app backup in the release app, and at 14:40:26 2.10.0 was installed over it (the release app's paragraph above has the build, its checks and what the owner found).
  - At the end the phone was left with `stay_on_while_plugged_in` 0, night mode as found and nothing in `/sdcard/Download`; it holds the release app, the debug and `qa` apps at 2.10.0 (versionCode 4) and the `benchmark` app at 2.6.0 (versionCode 2).
  - Its lessons are in section 6: touch mode is device state; a JUnit XML read with a regex; `pm enable` and `pm disable` refused; `adb pull` with `MSYS_NO_PATHCONV=1`; screen recordings for a start-screen check.
- **Next (each on the owner's word):**
  - **Postponed by the owner on 2026-12-01 (evening), as one block, in this order:** the rest of T49, then T23 (its guide updates first), then wave B, then wave C. Nothing of them is cancelled, and nothing of them is designed or built meanwhile; they resume when the owner says so. The bullets below keep what each holds.
  - **SPEC T51 and 2.10.2: done on the evening of 2026-12-01, on the owner's word, outside the postponed block.** X-11, the wider Doro icon crop (until then future-features.md § 3): the owner picked crop B, 1.2 times wider and centred on the face, from build/x11-design/doro-icon-crop-options.png; it was built as SPEC T51 with its visible square 32 px to the right of the preview's, so that every density stays opaque across it (DEC-119 (12); build/x11-design/doro-icon-crop-final.png; the main session simulated the generator with the new crop and checked every I-80 point and the opacity at all five densities). One pipeline run from the spec commit `fb14617` (`phone: false`, runTag `wA`, args in build/x11-design/build-args.json) committed the recorder's `c4c8f56` and T51 `2f05192`; its two JVM red runs failed as their `red.expected` say, T44's oracle on T51's layers and T51's oracle on T44's layers (build/chain/wA/T51/ and T51-red2/). Then the version commit `aa55db5`, 2.10.2 with versionCode 5 by DEC-115 (the owner's choice of the rule's count: T50's fix is 2.10.1, T51 2.10.2), and at that commit: the standard verification and the release build (the release app's paragraph above); `release-smoke` on `qa`, 3 of 3 (23:42 to 23:47, build/release-2.10.2/smoke-1); the debug app, installed with `adb install -r` at 23:48 (versionCode 4 → 5), in which the owner did the first-run setup, chose the Doro icon and looked at it on the home screen beside the release app's Doro icon, still the old crop; then the owner's in-app backup in the release app and the install of 2.10.2 at 23:50, after which the owner found the new icon, the notes and the version in place (the release app's paragraph above). Afterwards the main session found that I-80 does not tell T51's crop from some crops moved by up to 16 source px along one axis or 20 px diagonally (future-features.md X-12). The phone was left with `stay_on_while_plugged_in` 0, night mode as found and nothing of the session in `/sdcard/Download`.
  - **SPEC T50: done 2026-12-01**, the fix of T47-CR-2 by the owner's answer "b" (the T47-CR-2 bullet below). Its design run `wf_b8fde3c2-98e` (two readers, a designer, four reviewers with 15 findings, 1 of them major, a fixer that applied all of them, and a verifier: ok, with two minor notes that the main session applied; its result is in the git-ignored build/cr2-design/) amended DEC-37, DEC-57, DEC-104 and DEC-120 (3) to (5), (7), (9) (v) and (11), ui.md § 6.2, 6.7, 6.8, 6.14, 6.15, 8.21 and 12.2, data-layer.md § Note save, testing.md I-85, I-86 (b), § 9 and M-39 (c), and future-features.md FF-08, and added SPEC T50, the T50 amendment of V51, B11 and edits of the T49 row (`2195604`). The pipeline run `wf_fd2bbec4-b52` (`phone: false`, runTag `wA`, args in build/cr2-design/build-args.json, whose stop rule reads the code with `git show HEAD:`; 7 agents, 45 minutes) committed `c22cbc4`: 9 review findings, none major, 5 applied, T50-SEC-1 rejected (the SPEC row requires the `emptyList()` default of `savesOnLeave`'s `earlierOutlines`), and the red patch failed exactly the 9 JVM tests of `red.expected`. Its device part was done the same evening by the main session with the owner's go, instead of in the rest of T49 (build/cr2-design/t50-phone.sh; results in build/cr2-design/phone/ and build/chain/wA/T50/main-red-device-1/; 21:22 to 21:41, stay-awake 7 and back to 0). The device red run, in a worktree at `c22cbc4`, failed both cases as `red.expected` says: `EditorViewModelTest#recreatedFromStateCapturedAfterUndoBackToTheFirstOfTwoPicks_insertsNothingOnBack` with "expected:<0> but was:<1>" at the count after the restore, and `TemplateUiTest#ctrlZBackToTheFirstOfTwoPicks_offersTheItemAgain_andBackKeepsNothing` at `assertIsEnabled`, after Ctrl+Z had brought Decision's outline back, so the repo's first injected key chord works on this phone. Then, in the main tree at `c22cbc4`: chunk A5 (`ui.common`, `ui.editor`, `ui.navigation`) 94 of 94; `SavedStateBudgetTest` and `ThemeUiTest` 9 of 9; chunk A3 (package `ui` alone) 58 of 60 passed, and 1 was skipped by assumption (the usual content-capture case). Its one failure, `AccessibilityTest$Gates#atTwiceTheFontScale_theGatePanel_keepsTheGateScreensWholeAndReachable`, is not T50's and went to the rest of T49 (next bullet). The debug app on the phone holds T50 since then; M-39 (c)'s T50 step stays in the rest of T49. Two notes for wave B, which changes the same code: `applyTemplate`'s KDoc and comment say that a pick records "the outline it replaces", where it records the outline of the template picked before it (`templateText`; the two differ whenever that outline is no longer on screen at the pick: erased, or replaced by an earlier outline that undo or redo brought back; the behaviour is right and tested); and wave B's design must bound the new `earlierTemplateTexts` record, or lower its own templates' length cap, before own templates join it (DEC-120 (7), DEC-57).
  - **The rest of T49, wave A's phone session: postponed, first of the block above** (SPEC T49; what it holds: the wave-A bullet below). T49 began on 2026-12-01 ("Device session of 2026-12-01 (SPEC T49, part 1)" above): the full `device-tests` run with the fix of its four failing tests, the 14 owed red runs, `release-smoke`, M-37 (a0) to (e) ((d) and (e) skipped) and the install of 2.10.0 are done, and M-38 was not run (`pm` refused). Its full run used T48's commit `da43729` in a worktree, not the 2.10.0 version commit, so that the owed red runs' builds of T41 to T46 (versionCode 3) could still install over the debug app (section 3, Owed red runs). The owner ended that sitting at about 14:46 and postponed the rest that evening; it follows when the owner resumes the postponed block, before T23 and wave B, with the owner at the phone (each task's remaining concerns stay in the git-ignored build/wave-a-t49/owed.md): the perf run on a cool phone (`sh dev/claude/phone-cooldown.sh`, DEC-108): P-2 with an after-unlock picture, P-5 with both pictures set in the `benchmark` app, and the record of the `benchmark` keep-rules hash it ran with (DEC-103); the visual checks of `ic_wallpaper`, `ic_screen_lock_portrait` and `ic_apps`; the manual M-35, M-36, M-39 and the amended M-04, M-06, M-07, M-08, M-09, M-17 and M-18 (testing.md § 10; push the test files, the git-ignored build/wave-a-t49/doro-qa/, to `/sdcard/Download/doro-qa/` first); M-37 (f), (g) and (h), with (f), the switch back to Default, at the very end; optionally, a rerun of chunk A2, to confirm its order independence after the touch-mode fix (A3 and A5, the other two chunks with a failure in the full run, ran again on 2026-12-01 in the evening at T50's commit: the SPEC T50 bullet above), in the main tree at `aa55db5` or later (the debug app on the phone is a build of `aa55db5`, versionCode 5, since 2026-12-01 23:48, and a build of an earlier commit, versionCode 4 or lower, would not install over it: section 3, Owed red runs); and, optionally, the device red check that testing.md L-63 advises in T49 (owed.md, T48: in a scratch worktree at `aa55db5` or later (a build of an earlier commit, versionCode 4 or lower, would not install over the debug app, versionCode 5 since 2026-12-01 23:48), never in the main tree, without the `vm.onContentFocused()` call of `EditorScreen`'s `ON_STOP` effect, `TemplateLifecycleTest#aPickWhoseFocusIsStillPendingAtTheStop_raisesNoKeyboardAfterTheReturn` must fail on `assertIsNotFocused`); the diagnosis of `AccessibilityTest$Gates#atTwiceTheFontScale_theGatePanel_keepsTheGateScreensWholeAndReachable`, which failed at T50's commit on 2026-12-01 at 21:31 in chunk A3 and again at 21:39 in a rerun of `AccessibilityTest$Gates` alone (its other 7 tests passed), both times with "cut off: line 0 is 820.0 px, the node 819 px" (`assertNotCutOff` at `GateUi.kt:248`, from `assertWholeOnThePanel`), after it had passed at 14:14 with the fix that `24b70a0` committed at 14:16 (build/wave-a-t49/fix-rerun/r2-a11y-gates-1/), with the same gate code (only editor files changed in between), so a phone state is the first suspect: at 21:40 the phone used 3-button navigation (`navigation_mode` 0), Gboard and a system `font_scale` of 0.9, which the test overrides with its own 2.0 (these three in build/cr2-design/phone/env-2140.txt), and night mode (`cmd uimode night`: "Night mode: yes" at 21:22, 21:38 and 21:41, not saved in that file); the navigation bar (153 px) and Gboard were the same when the test passed at 10:57 and 14:14 (the logcats of build/wave-a-t49/full/A3-ui-root-1/ and build/wave-a-t49/fix-rerun/r2-a11y-gates-1/), so neither of them is what changed; fix it at its root, in the test or the app, never by loosening the check; and M-39 (c)'s T50 step, where the owner says whether "Use template…" should stay enabled on an earlier outline (DEC-120 (9) (v)), on the debug app, which holds T50 since the evening of 2026-12-01. Then the results go into this section and testing.md, and the owner signs off wave A; then T23's guide updates (held until T49 is done).
  - **T23** with the owner and the phone, covering the backlog fixes and the R features (Q26): open (`.`); its full `device-tests` run, `release-smoke` and `perf` ran on 2026-11-28 (above). Postponed by the owner on 2026-12-01 with the rest of T49 before it and waves B and C after it (the first bullet); before that, the owner's schedule of the same day held it: T23's manual part waits, and its guide, the git-ignored build/t23/MANUAL-GUIDE.md (written 2026-11-29 at `abe2a3e`), is updated only after T49; wave B starts only after T23's sign-off. The rest is one guided sitting when the owner says "start T23": the 34 manual items M-01 to M-34 of testing.md § 10 (M-35 to M-39 belong to T49; with M-28 to M-31 for T28 to T31, M-29 (b)'s delete-picker step for T32, M-07's heading navigation for T33, M-32 for T34, M-33, M-34, M-07 and M-08 in each theme for T36 to T40, and the setup checks T22 moved into the M-items: M-01, M-10, M-11, M-18 with P-5's cold start, the one-word 200,000-character note and P-8, M-21, M-22), among them M-20's fixtures with L-10 over them and M-27 on the `qa` build; with them the `real-biometric` job (the owner's finger), the diagnostic P-1 run under a Perfetto system trace (the owner, 2026-11-29; what it should record: build/t23/p1ab/analysis/P1-ANALYSIS.md section 9 (c)), and the visual check of the icons drawn offline in T16–T19 and of `ic_palette` (T40). Every perf run starts with `sh dev/claude/phone-cooldown.sh` (DEC-108) and records the `benchmark` keep-rules hash it ran with (DEC-103, testing.md § 9).
  - **T27** when the owner has made the release key.
  - **Wave A, on the owner's go of 2026-11-29: T41 to T48 built on 2026-12-01 (above), T49 begun the same day, its rest postponed by the owner (the first bullet); T50, the owner's fix of T47-CR-2, built the same day.** The design package (build/wave-a-design/DESIGN.md, git-ignored) was applied in one docs commit (`ac3f15d`): DEC-118 (FF-17, background pictures before and after unlock), DEC-119 (FF-18, the app icon Default or Doro), DEC-120 (FF-08 stage 1, the six built-in templates), the amendments of DEC-09, DEC-37, DEC-58, DEC-63, DEC-66, DEC-68, DEC-70, DEC-84, DEC-104 and DEC-117, two spec errata rows, SPEC §I (three lines), V1, V28 and V46 amended, V47 to V51, T41 to T49 (after T27, so the table order is the build order), and the tests I-75 to I-86, L-58 to L-63 and M-35 to M-39. The owner answered the design's 14 questions on 2026-11-29 with the recommended answers, except question 3, which the owner changed ("restrict the image to jpg, jpeg and png. no animated"): only JPEG and PNG pictures are accepted; the picker asks for `image/jpeg` and `image/png` only; the app checks the copied file's bytes, never its name or the provider's type (a JPEG starts `FF D8 FF`, a PNG `89 50 4E 47 0D 0A 1A 0A`), refuses an animated PNG (an `acTL` chunk before the first `IDAT`) and every other format with `picture_error_format`; the 64 MB and 100-megapixel limits and the copy sized for the phone held upright stay (DEC-118 (12), DEC-119 (11), DEC-120 (10); the byte check's JVM tests are in I-75 and the picker's MIME list in I-78 (b)). With the answers came the go: build T41 to T48 in that order, one task per workflow run (section 3), each with `phone: false`, its own runTag (for example `wA`) and, as `stopRules`, the text of DESIGN.md § 7 for that task, starting after the weekly usage reset on Tuesday 2026-12-01 (the owner's choice of 2026-11-29: the go stood, only the start moved), and each commit checked by the main session before the next run. DESIGN.md predates the owner's answers and is not changed: where it differs from SPEC.md and the docs (question 3's formats, which it still describes as "first frame" and `image/*`; T41's red patch, which has five defects in SPEC T41, not four), SPEC.md and the docs win; its § 7 stopRules texts are unaffected. T49 is not a pipeline run: it is the main session's guided phone sitting with the owner (the full `device-tests` run at T48's commit `da43729` in a worktree (the T49 bullet above), the owed device red runs oldest task first, the perf cases with pictures set, the visual checks of `ic_wallpaper`, `ic_screen_lock_portrait` and `ic_apps`, and M-37 and M-38 first, then M-35, M-36, M-39 and the amended M-items), and it waits for the owner, like T23; wave B starts only after T49 and T23's sign-off. The main session's first docs commit after the features' last tasks (T43, T46, T48), the 2.10.0 version commit, removed FF-17's and FF-18's rows from docs/future-features.md § 1, left FF-08's row with stage 2 only, and named their SPEC rows (that file's Precedence rule, section 3). The version follows DEC-115 at the first install after the wave: the count of 2026-12-01 judged all three features medium, so 2.10.0 with versionCode 4 ("T41 to T48, wave A" above; 2.9.1 had the templates counted as small).
  - **SPEC T46's row text: done 2026-12-01** (`e5cc45f`, the `spec` skill, with the owner's OK of the same day; pushed that evening): its red section now names the two JVM tests that T46 split `confirmAppIcon_whileMaintenanceRunsOrAPictureCopyRuns_doesNothing` into, `red.patch` parts (3) (the release-logs gate) and (4) (the switch in `applicationScope`), and I-82 with I-83, as build/chain/wA/T46/red.expected says.
  - **T47-CR-2, answered by the owner on 2026-12-01: "b", fix it** (chosen over the recommendation "(a) now, and (b), if wanted, in wave B"; DEC-120 (11), §B B11): type and erase, pick one template, pick another, then undo: the content is the first template's untouched outline while the saved template text is the second's, so leaving inserted that outline (the release app did until 2.10.2, which carries SPEC T50 and was installed on the evening of 2026-12-01). After that sequence a leave keeps nothing, because the outline on screen is untouched. How the outlines are kept (every outline picked in the visit, in `earlierTemplateTexts`) and "Use template…" staying enabled on such an outline are the design's default DEC-120 (9) (v), easy to change, which the owner can veto at M-39 (c); the undo rule (DEC-104, DEC-120 (4)) is unchanged. Built as SPEC T50 (`c22cbc4`; the SPEC T50 bullet above).
  - **Held, on the owner's release:** nothing. PIPE, folding the overnight pipeline changes into `workflows/doro-build-tasks.js` ("Lessons from the R builds" below), was released by the owner on 2026-11-27 ("do #1 #2 #3 #4") and is folded in (section 3). Two read-only reviews (mechanics; safety and fidelity) followed the same day, and their verified findings are fixed: among them, a task counts as done only with a commit hash; owed device red runs reach the result and stop the run; only `:app:connectedDebugAndroidTest` and read-only adb commands reach the phone, after a check that the APKs are the `.debug` ones; the secrets rule holds in every mode; and a red patch is made without touching the working files. A third review on 2026-11-28 added: the verifier commits only when SPEC.md holds no other session's change, and `protectedPaths` cannot name SPEC.md or code; owed device red runs are done in a worktree at the task's commit, so they may wait until later tasks are committed; a "Before any run" check list; and an interrupted red run of any task is undone first, never by copying `red-backup/` onto a tree that changed since (section 3). The script passes `node --check` and a dry run with stub agents (19 scenario groups: the three phone modes, a stop rule, a repair round, `verifyOnly`, failed agents, bad args and the reviews' cases), which catches each of 76 mutations of the script (harness in the git-ignored build/pipe/; `node build/pipe/dry-run.mjs`, `node build/pipe/mutate.mjs`). The mutation score shows that the dry run guards each fixed rule: most mutations change a rule's wording, which the dry run checks word for word, and the rest change control flow, which its scenarios check by behaviour. It does not show that agents follow the rules, and no harness runs the prompts' shell recipes, which were tried once by hand. Its first real runs built T32 to T35 on 2026-11-28 (`phone: false`). A second independent check on 2026-11-28 found it ready for T32: no critical or major finding; it ran the red-evidence recipes, the verifier's commit steps and the owed-run worktree steps for real in throwaway repos.
  - **PIPE follow-ups (the second check's six minor findings): fixed 2026-11-28** in section 3 and the script (the dry run and its mutants cover the fixes to the prompts and the arguments); the one about T35's launch was settled by the owner's choice of scope M (`d490f0f`) before T35 ran.
  - **Listed for later by the owner:** R-1 F1 (the log-privacy test the test plan names was never written) and R-4b F-b2 (a person created twice if Android ends the app in the background exactly while a stored note is saved together with a newly created person).
  - **Future features:** [docs/future-features.md](../../docs/future-features.md) (2026-11-26, extended 2026-11-28). Section 1 holds the owner's wanted items of 2026-11-27, each with a plain explainer and recommended answers to its choices (FF-16, the themes Default, Ark and Doro, was built as SPEC T36 to T40 on 2026-11-28 and its row removed, DEC-117; FF-17, the background pictures, and FF-18, the app icon, were built as SPEC T41 to T43 and T44 to T46 on 2026-12-01 and their rows removed, DEC-118 and DEC-119; FF-08's stage 1, the six built-in templates, was built as SPEC T47 and T48 the same day, DEC-120, and its row keeps stage 2, your own templates, for wave B; the others are not yet designed): FF-19 Shorthand (short secrets, only while the database is encrypted), FF-08 templates (stage 2), FF-20 smart search, FF-21 activity chart, FF-22 link graph. The other sections hold every deferred and dropped request, the small items listed for later and new ideas not yet discussed with the owner, each with its source, the owner's decision and a size. The next build is picked from it with the owner and versioned by DEC-115 from 2.10.2 (versionCode 6).
    **The owner wants all seven (2026-11-29),** built in three waves in the order A → B → C: wave A = FF-17, FF-18 and FF-08 stage 1 (the built-in templates; no database change); wave B = FF-19 Shorthand and FF-08 stage 2 (your own templates) in one database upgrade, the first VERSION 2, after T23's sign-off; wave C = FF-20, FF-21 and FF-22. The owner answered all 32 choices of the seven explainers on 2026-11-29: the recommended answer everywhere except five choices, in four points (FF-18's choices 3 and 4 together in (2)). (1) FF-17 choice 4: "Erase all data" keeps both pictures. (2) FF-18 choice 3: two icons only, Default and Doro, and the Doro icon is made from the owner's picture docs/images/doro.png, built in for the owner's phone only and never published (the repository stays private); its themed-icon layer is a one-color outline taken from that picture (choice 4). (3) FF-08 choice 2: a template is picked from a new note's top-bar menu, not by a long-press on +. (4) FF-08 choice 5: your own templates are built, in wave B with Shorthand's upgrade. Each wave's design run records the answers in its DECs and in the rows of docs/future-features.md when its SPEC rows are added (that file's Precedence rule); wave A's design package is written to the git-ignored build/wave-a-design/. It was applied on 2026-11-29 with the owner's answers to its 14 questions and the go to build (the wave-A bullet above), and wave A was built on 2026-12-01 ("T41 to T48, wave A" above). On 2026-12-01 the owner first planned waves B and C for that weekend (2026-12-05/06), wave B only after T23's sign-off; that evening the owner postponed them, with the rest of T49 and T23 before them, until the owner says so ("Next").
- **Lessons from T22's session** (also in section 6 where they recur):
  - A killed VS Code (exit 143 at 08:53 on 2026-11-22, cause unknown) ends `run_in_background` jobs; long phone jobs ran detached (`nohup … & disown`) and survived.
  - `dumpsys thermalservice` prints a stale "Cached temperatures" section before the live "Current temperatures from HAL"; read only the live one (`phone-cooldown.sh` does).
  - T22's phone helpers (a device-run script with a machine-wide phone lock, a Gradle-busy check, logcat capture and result copying) lived in the session's scratchpad, not in the repo; section 4.3 has the commands they wrapped.
- **Lessons from the R builds (2026-11-26):**
  - A failing cable looks like the USB link resets of 2026-11-25, only more often: three drops within five minutes in the middle of a run, then the phone gone for adb and Windows alike. A new cable ended them (section 4.3).
  - The overnight run used a session copy of the pipeline for an absent owner (build/chain/n26/doro-build-tasks-n26.js, not in git). Its phone text: the four test packages are installed, so no taps; stay-awake stays 7 and only the main session changes it; `adb devices` before every run; up to three attempts, only on USB-loss messages; a `phone_tests_not_run` list when the phone is lost; results copied to build/chain/n26/<task>/. It also added red evidence for a task that fixes a behaviour the app has today (a `red.patch` that removes only the fix: applied, the covering cases run and fail, reversed, every file checked against its recorded sha256), the task's device tests rerun by the fixers and the verifier after code changes, and T28's stop rule as a `stop_rule` field (now `stop_rule_triggered`) that ends the run. The owner released them on 2026-11-27; they are now in `workflows/doro-build-tasks.js` (section 3).
  - One task per workflow run let the main session check each commit, and T28's stop rule, before starting the next.
- **Lessons from wave A (2026-12-01):**
  - A secrets slip in T42's run: its recorder ran a recursive grep over `~/.gradle` for two color literals, which opened `~/.gradle/gradle.properties` too (DEC-109); its output went to `head -0`. The main session checked the transcript and the background output by their shape only: nothing was printed, and no grep was left running. `de649b0` clarified the rule (section 3, Secrets, and the script's secrets text): a recursive search over `~/.gradle` or any folder above it reads that file too, so library sources are searched only under `~/.gradle/caches/`.
  - An API outage cut T47's reviews; the resumed run kept the finished implementation and committed the task (section 6, "A resume keeps a finished stage").

### HANDOFF section 2 Phone windows (dev/claude/HANDOFF.md, line 157)

T22's device-run script made a waiting run wait on a machine-wide phone lock, but that script lived in its session's scratchpad, section 1

### HANDOFF section 3 Secrets (DEC-109) (dev/claude/HANDOFF.md, line 203)

T42's recorder grepped all of `~/.gradle` for two color literals on 2026-12-01; its output went to `head -0`, nothing was printed

### HANDOFF section 3 Owed red runs step 6 (dev/claude/HANDOFF.md, line 233)

On Windows the removal failed on `Filename too long` for each of the three red worktrees of 2026-11-28, and this fallback removed them cleanly (section 6).

### HANDOFF section 3 how T15-T21 and T28-T31 ran (dev/claude/HANDOFF.md, line 254)

- **T15–T21** ran with `phone: false`. T28–T31 ran overnight on 2026-11-26 with the owner away, in a session copy whose changes the script now has (section 1, "Lessons from the R builds").

### HANDOFF section 3 Planning numbers, T15-T21 estimate (dev/claude/HANDOFF.md, line 261)

- T15–T21: expect about 1.3–1.5× that.

### HANDOFF section 3 Planning numbers, T28-T31 (dev/claude/HANDOFF.md, line 263)

T28–T31 with the phone (2026-11-26)

### HANDOFF section 4.2 install popups, this repo (dev/claude/HANDOFF.md, line 304)

This repo (2026-11-19/20)

### HANDOFF section 4.2 install popups, cumbuckets (dev/claude/HANDOFF.md, line 305)

cumbuckets (2026-11-10/15)

### HANDOFF section 4.2 updates pass without a popup (dev/claude/HANDOFF.md, line 306)

verified 2026-11-21

### HANDOFF section 4.3 keeping the four packages installed (dev/claude/HANDOFF.md, line 314)

verified 2026-11-21

### HANDOFF section 4.3 keeping the four packages installed, verification run (dev/claude/HANDOFF.md, line 314)

a second `NoteRowTest` run passed hands-off

### HANDOFF section 4.3 full suite run records (dev/claude/HANDOFF.md, line 316)

build/wave-a-t49/full, 2026-12-01: 1,473 testcases in 13 chunks chosen with the runner arguments `package`, `notPackage`, `class` and `notClass`, run one after another by build/wave-a-t49/full-run.sh from 10:37 to 12:19; build/t23/full, 2026-11-28: 1,360 testcases in 12 chunks, 21:12 to 22:38; build/t22-full-4, 2026-11-22: 1,197 testcases, 1 h 10 min of Gradle time

### HANDOFF section 4.3 nested-class tests_regex (dev/claude/HANDOFF.md, line 326)

the owed red runs of T33, 2026-11-28

### HANDOFF section 4.3 USB link resets (dev/claude/HANDOFF.md, line 340)

**USB link resets (2026-11-25).** Twice in one night the phone left USB

### HANDOFF section 4.3 USB link resets, chain retry wrapper (dev/claude/HANDOFF.md, line 340)

 The chain wrapped each device run in a retry of up to three attempts on exactly those messages, never on a test failure (build/chain/devrun.sh, not in git).

### HANDOFF section 4.3 USB link resets, cable incident (dev/claude/HANDOFF.md, line 340)

 On 2026-11-26 three drops came within five minutes in the middle of a run, and then neither adb nor Windows saw the phone; a new cable ended them for the rest of the night (no drop in seven and a half hours).

### HANDOFF section 5 Doro-only signing alternative (dev/claude/HANDOFF.md, line 388)

since 2026-11-27

### HANDOFF section 6 adb pull with MSYS_NO_PATHCONV (dev/claude/HANDOFF.md, line 401)

`adb pull` with `MSYS_NO_PATHCONV=1` (2026-12-01)

### HANDOFF section 6 git worktree remove and long paths (dev/claude/HANDOFF.md, line 405)

on each of the three red worktrees of 2026-11-28, which had been built

### HANDOFF section 6 a resume keeps a finished stage (T47 outage) (dev/claude/HANDOFF.md, line 410)

**A resume keeps a finished stage (2026-12-01).** T47's three reviewers failed in an API outage (about 08:33 to 09:15 JKT: refused connections and timeouts), so the task stopped with nothing committed (section 3, step 2). The main session checked the working tree against build/chain/wA/T47/red.sha256 (that file holds the sha256 of the fix's files only, here `EditorDraft.kt`, and the fixer's redo of the red run has replaced it since) and resumed the run with `resumeFromRunId` (section 3, After a usage-limit cut): the implementation came from the journal's cache, and only the reviews and the later stages ran again.

### HANDOFF section 6 moved test sources, T21 incident (dev/claude/HANDOFF.md, line 411)

in T21 only `ArchitectureTest`'s `CrashSafetyTest` check caught it

### HANDOFF section 6 reading JUnit XML (dev/claude/HANDOFF.md, line 412)

Reading JUnit XML (2026-12-01)

### HANDOFF section 6 touch mode is device state (dev/claude/HANDOFF.md, line 419)

Touch mode is device state (2026-12-01)

### HANDOFF section 6 touch mode, T49 full run (dev/claude/HANDOFF.md, line 419)

 In T49's full run `GateUiTest$States` left the device outside touch mode for every later test.

### HANDOFF section 6 pm enable/disable refused (dev/claude/HANDOFF.md, line 422)

`pm enable` and `pm disable` are refused (2026-12-01)

### HANDOFF section 6 start-screen check needs a screen recording (dev/claude/HANDOFF.md, line 423)

A start-screen check needs a screen recording (2026-12-01)

### HANDOFF section 6 start-screen check, T49 M-37 (b) (dev/claude/HANDOFF.md, line 423)

M-37 (b)'s start screen was checked that way, from 60 fps recordings (build/wave-a-t49/splash)

### HANDOFF section 6: pm enable refused (second pass) (dev/claude/HANDOFF.md, line 350)

it did so for the debug app's launcher aliases, so M-38's adb steps could not run

### HANDOFF section 6: screen recordings (second pass) (dev/claude/HANDOFF.md, line 351)

installed on the laptop that ran T49

## Moved 2026-12-02 from SPEC.md

### SPEC header verification note (T5–T21) (SPEC.md, line 4)

Verification note: no phone overnight → tasks T5–T21 verify by build + lint + JVM tests + compiled instrumented tests; device runs ∈ T22.

### SPEC T24 row: schedule (SPEC.md, line 113)

do before T15

### SPEC T19 row: L-15 phone runs (SPEC.md, line 118)

phone 873/875 pre-T24 (2 fails = CS-29, §B B3) + post-T24 re-run CS-29 ×4, CS-30, CS-31, CS-38, FingerprintReset 32/32; full L-15 pass after T24: build/t19-l15 (2026-11-21, base `8b91fc7`) `CrashSafetyTest` 260/260, `CrashSafetyCoverageTest` 2/2, `CrashSafetyMoreCasesTest` 2/2, again in every T22 full run (testing.md L-15)

### SPEC T22 row: device-test runs and fix round (SPEC.md, line 121)

Run 2026-11-19/20: 861 tests, failures root-caused & fixed (§B B1, B2; test techniques in testing.md §1, §2, §5, §9), outcomes recorded in docs. Full `device-tests` runs (testing.md §9): build/t22-full-1 (`a61649f`, 2026-11-21: 1,128 tests, 25 ✗) → fix round 1 (`b7cdacd`: 22 test bugs fixed test-side w/o loosening any assert, 2 hangs (`ActivityLaunchGuard`), `ContentStateSaver` §B B4 (DEC-37, DEC-57), undo after load §B B5 (DEC-104), bounded content field §B B6 (DEC-105)) → build/t22-full-2 (1,144/0) → build/t22-full-3 (`95f03de`, 1,158/0) → build/t22-full-4 (`1aee456`, 2026-11-22: 1,197 tests in 154 classes, 0 ✗, 1 skipped by assumption per DEC-107 (4)); L-15 ∀ `CrashSafetyTest` rows ✓ (260/260 + 2/2 + 2/2 in build/t19-l15 & each full run; T19 precondition met).

### SPEC T22 row: benchmark keep-rules hash at T22 (SPEC.md, line 121)

keeps `benchmark` rules `bb89cbdd…`

### SPEC T22 row: perf output evidence folders (SPEC.md, line 121)

build/t22-perf, t22-perf-1 vs t22-perf-ts

### SPEC T22 row: content-capture evidence folders (SPEC.md, line 121)

build/t22-cc-red, t22-cc-1..3

### SPEC T22 row: release-smoke, perf and real-biometric runs (SPEC.md, line 121)

`release-smoke` on `qa` 2/2 (build/t22-smoke-final2, rules `21b4062e…`); `perf` on `benchmark` 7/7 (build/t22-perf-final3, rules `bb89cbdd…`, P-1 All p90 83.7 ms); `real-biometric` 3/3 (build/t22-realbio); opened Q13–Q16;

### SPEC T28 row: build order (SPEC.md, line 122)

owner 2026-11-24: T28–T31 before T23

### SPEC T28 row: build date (SPEC.md, line 122)

built 2026-11-26

### SPEC T29 row: build order (SPEC.md, line 123)

owner 2026-11-24: T28–T31 before T23

### SPEC T29 row: design review chain (SPEC.md, line 123)

chain D4: F1 of T29 design fixed inside T29

### SPEC T30 row: build order (SPEC.md, line 124)

owner 2026-11-24: T28–T31 before T23

### SPEC T30 row: build date (SPEC.md, line 124)

built 2026-11-26

### SPEC T31 row: build order (SPEC.md, line 125)

owner 2026-11-24: T28–T31 before T23

### SPEC T32 row: owner's go and future-features stamp (SPEC.md, line 126)

owner 2026-11-27 "do #1 #2 #3 #4", #2 = small-fixes build R-4b-F-b1, R-1-F4, X-5; docs/future-features.md R-4b-F-b1 as of 2026-11-27

### SPEC T32 row: built without the phone (SPEC.md, line 126)

built w/ `phone: false`, phone ∈ other session until weekend → device tests & device red run w/ T23

### SPEC T33 row: owner's go and future-features stamp (SPEC.md, line 127)

owner 2026-11-27 "do #1 #2 #3 #4": #2 = small-fixes build R-4b-F-b1, R-1-F4, X-5; docs/future-features.md R-1-F4 as of 2026-11-27

### SPEC T33 row: inspection date (SPEC.md, line 127)

2026-11-27

### SPEC T33 row: red-run counts (SPEC.md, line 127)

(26/26; ∀ `$Lists` windows but 2 sheets)

### SPEC T33 row: built without the phone (SPEC.md, line 127)

built w/ `phone: false`, phone ∈ other session until weekend → device tests & device red run w/ T23

### SPEC T34 row: owner's go and future-features stamp (SPEC.md, line 128)

owner 2026-11-27 "do #1 #2 #3 #4": #2 = small-fixes build R-4b-F-b1, R-1-F4, X-5; X-5 = confirmation before batch "Remove date", docs/future-features.md as of 2026-11-27

### SPEC T34 row: built without the phone (SPEC.md, line 128)

built w/ `phone: false`, phone ∈ other session until weekend → device tests & device red run w/ T23

### SPEC T35 row: scope M choice (SPEC.md, line 129)

scope M (today's items listed, own Gradle invocation, `perf` depends on it) ≠ S inside `verificationGates` that owner was told → scope M = owner's choice 2026-11-28 (over alternatives: entries of repo's own test code cleaned up 1st, or narrower gate over repo's own test code only)

### SPEC T35 row: doc edits split between agents (SPEC.md, line 129)

→ main session after T35's commit (⊥ T35 agents: PIPE's uncommitted edits there)

### SPEC T36 row: javap check date (SPEC.md, line 130)

javap 2026-11-28

### SPEC T36 row: I-71 design-run result (SPEC.md, line 130)

104/104 ✓ ∀ 6, build/ff16-design 2026-11-28

### SPEC T36 row: future-features FF-16 as-of cite (SPEC.md, line 130)

docs/future-features.md FF-16 as of 2026-11-28

### SPEC T37 row: built without phone, device tests with T23 (SPEC.md, line 131)

built w/ `phone: false` → device tests w/ T23

### SPEC T38 row: resource-name evidence (SPEC.md, line 132)

class file 2026-11-28; release APK of 2026-11-28 lists `style/Theme.Doro.Starting` by name

### SPEC T38 row: qa rules hash at T22 (SPEC.md, line 132)

`21b4062e…` at T22

### SPEC T38 row: verification edit split between agents (SPEC.md, line 132)

after T38's commit (main session, ⊥ T38 agents)

### SPEC T38 row: built without phone, device tests with T23 (SPEC.md, line 132)

built w/ `phone: false` → device tests w/ T23

### SPEC T39 row: built without phone, device tests with T23 (SPEC.md, line 133)

built w/ `phone: false` → device tests w/ T23

### SPEC T40 row: FF-16 version count at next install (SPEC.md, line 134)

FF-16 = 1 medium unit → MINOR at next install

### SPEC T40 row: no order check before T40 (SPEC.md, line 134)

⊥ order check at HEAD

### SPEC T40 row: benchmark rules hash change (SPEC.md, line 134)

`05fba6a6…` 2,797 → `062440e4…` 2,801 lines

### SPEC T40 row: built without phone, device tests with T23 (SPEC.md, line 134)

built w/ `phone: false` → device tests w/ T23

### SPEC T23 row: M-11 injected Back result (SPEC.md, line 135)

injected `KEYCODE_BACK` ✓ build/t22-full-2, -3

### SPEC T23 row: M-18 P-1 T22 perf results (SPEC.md, line 135)

✗ on warm phone build/t22-perf-final2 → DEC-108; ✓ from cool start build/t22-perf-final3

### SPEC T23 row: animation scales item (SPEC.md, line 135)

animation scales read during next `device-tests` run (`animationsDisabled`, testing.md §2)

### SPEC T23 row: T32–T35 device tests and red runs (SPEC.md, line 135)

built w/ `phone: false`, phone ∈ other session until weekend): their device tests & owed device red runs (each run's `phone_tests_not_run`)

### SPEC T23 row: full device-tests and perf runs (SPEC.md, line 135)

+ full `device-tests` run (owner 2026-11-25; testing.md §9; PerfTest & RealBiometric excluded) on final code after last built task (T40) (owner 2026-11-25 named T31, then last task), baseline = regression 2026-11-25 on `b700f62` (1,211 tests, 0 ✗; build/chain/regression) + `perf` on cool phone out of its case w/ owner (DEC-108; ⊥ inside build pipeline) on final code after last built task (T40) (owner 2026-11-25 named T31, then last task: T28–T31 built overnight 2026-11-26 ⊥ owner at phone, new P-8 budget; T32–T34 change app code, T35 `perf` job) & for M-18; after T35 `connectedBenchmarkAndroidTest` also runs `benchmark-keeps` (DEC-103 (6))

### SPEC T23 row: T36–T40 device tests (SPEC.md, line 135)

built 2026-11-28 w/ `phone: false`): device tests I-44 (theme), L-24 (theme kept), `WindowSecurityTest` (L-22, T37's splash term), I-72 (a)–(h), I-73, I-34, I-35, I-68, L-29 & L-25 autofill (theme dialog, `WindowOverlayPolicyTest`), `SpecStringsUiTest` (I-34 theme strings), `SettingsRowsUiTest` (new order test), `release-smoke` L-57 (`qa`)

### SPEC T41 row: run mode of wave A (SPEC.md, line 139)

1 task per run, `phone: false`

### SPEC T41 row: FF-17 version count at next install (SPEC.md, line 139)

FF-17 = 1 medium unit at next install

### SPEC T41 row: owed device red (SPEC.md, line 139)

device: owed → T49; compile run w/ patch

### SPEC T41 row: built without phone, device work to T49 (SPEC.md, line 139)

built w/ `phone: false` → device tests & device red → T49

### SPEC T42 row: owed device red (SPEC.md, line 140)

device: owed → T49

### SPEC T42 row: built without phone, device work to T49 (SPEC.md, line 140)

built w/ `phone: false` → device tests & device red → T49

### SPEC T50 row (SPEC.md, line 147)

built before rest of T49 (main session's schedule, ⊥ owner's; easy to move)

### SPEC T50 row, device red (SPEC.md, line 147)

owed at build → run 2026-12-01 by main session, ⊥ T49; compile run w/ patch

### SPEC T50 row, red.expected (SPEC.md, line 147)

2 device owed at build → run 2026-12-01 by main session, ⊥ T49

### SPEC T50 row, device run 2026-12-01 (SPEC.md, line 147)

 2026-12-01 21:22–21:41 by main session at `c22cbc4` (owner's go, ⊥ T49): red 2 ✗ as `red.expected` (Ctrl+Z case ✗ at `assertIsEnabled` after outline back ∴ injected key chord works on phone), A5 94/94, `SavedStateBudgetTest` & `ThemeUiTest` 9/9, A3 58/60 + 1 known skip (content capture) (1 ✗ ⊥ T50: gate panel 1 px → T49)

### SPEC T51 row, version commit (SPEC.md, line 148)

separate version commit 2.10.2 after

### SPEC T51 row, oracle sim (SPEC.md, line 148)

 (main session's sim: ∀ ✓, central 72 dp opaque ∀ density)

### SPEC T51 row, owner's look and 2.10.2 install (SPEC.md, line 148)

 2026-12-01: debug app of `aa55db5` installed 23:48, owner chose Doro & looked at it on home screen beside release app's Doro icon (old crop); `release-smoke` on `qa` 3/3 ✓ (build/release-2.10.2/smoke-1); 2.10.2 installed 23:50 after owner's in-app backup, owner ✓ "all good, everything is great" (HANDOFF §1)

### SPEC T49 row (1), T50 device cases (SPEC.md, line 149)

 2026-12-01 at T50's commit (owner's go; HANDOFF §1), debug app ⊇ T50 since, for M-39

### SPEC T35 row (second pass) (SPEC.md, line 128)

owner 2026-11-27 "do #1 #2 #3 #4", #3

after T32–T34 committed, list generated from committed start tree

### SPEC T49 row as it stood before part 1 was marked done (second pass) (SPEC.md, line 148)

T49|.|wave A phone session (needs phone: owner's Poco F7; `.debug` & `.benchmark` builds only, ⊥ `com.doro.organizer` (DEC-15); ← T41–T48 & T50 committed; main session's guided sitting w/ owner, ⊥ pipeline run; wave B ⊥ starts before T49 done & T23 signed off): (1) full `device-tests` at last wave-A commit (chunks by package, HANDOFF §4.3; stay-awake 7, back to 0 after); T50's device cases & device red ⊥ here: done; diagnose `AccessibilityTest$Gates#atTwiceTheFontScale_theGatePanel_keepsTheGateScreensWholeAndReachable` ✗ "cut off: line 0 is 820.0 px, the node 819 px" (2026-12-01 21:31 & 21:39 at T50's commit; ✓ 14:14 w/ fix `24b70a0` committed 14:16, gate code same ∴ phone state 1st suspect; nav bar 153 px & Gboard same in passing runs' logcats ∴ ⊥ them) → fix at root (test \| app), ⊥ loosen check; (2) owed device reds, oldest task 1st, worktree procedure (HANDOFF §3 Owed red runs): T41 (I-76 previous file, L-60 leftover, L-59 Erase cases), T42 (I-78 (a) veil & row pixels), T43 (I-79 `GatePictureUiTest` recovery & progress screens), T45 (L-62 ⊥ `DONT_KILL_APP`: process killed; adopt case), T46 (I-83 ⊥ `finishAndRemoveTask`: still RESUMED); each fails as its `red.expected` says, else record in HANDOFF §1 & plan the test's repair w/ owner; (3) regression `GateUiTest$TaskSwitch` (launch intent resolves `LauncherDefault`); (4) perf on cool phone (DEC-108, `sh dev/claude/phone-cooldown.sh`): P-2 w/ after-unlock picture, P-5 w/ both pictures set in benchmark app (M-18); record benchmark keep-rules hash (DEC-103); (5) visual checks `ic_wallpaper`, `ic_screen_lock_portrait`, `ic_apps` (paths written offline); (6) manual, owner at phone: M-37 & M-38 1st (FF-18 = only feature phone can veto), then M-35, M-36, M-39 (w/ T50's undo step in (c), on debug app ⊇ T50; owner says whether item on earlier outline stays enabled, DEC-120 (9) (v)) & amended M-04, M-06, M-07, M-08, M-09, M-17, M-18 (testing.md §10); debug app on Doro icon from M-37 (a) until M-37 (f) at end ∴ the 2 apps look different only while release app on Default icon (owner switched release app to Doro after 2.10.0's install, dev/claude/HISTORY.md; both on Doro → how to tell apart, e.g. App info as in M-37 (a0) or release app back on Default for sitting, agreed w/ owner before sitting); before every erase, restore, reset \| settings step Claude brings debug app to front (`adb shell am start -n com.doro.organizer.debug/com.doro.organizer.MainActivity`) & says so; Prep (Claude) files under `/sdcard/Download/doro-qa/`, deleted after; stop & redesign (⊥ patch tests) when: L-62 \| I-83 instrumentation process killed despite `DONT_KILL_APP` \| launcher query ≠ exactly 1 entry after a switch \| `setComponentEnabledSettings` → `SecurityException` for own components (\| for `SYNCHRONOUS`: drop `SYNCHRONOUS` only after recording it) \| `LocalActivity.current` null in `SettingsScreen` \| M-37: HyperOS launcher ⊥ updates icon \| dead icon persists after launcher restart → owner decides on FF-18 (DEC-119 amended); results → HANDOFF §1 & testing.md, then owner's sign-off of wave A|V36,V47,V48,V49,V50,V51

## Moved 2026-12-02 from docs/decisions.md

### Owner questions status (docs/decisions.md, line 11)

2026-11-25: the owner answered Q17 to Q31 on 2026-11-24 and 2026-11-25

### Q16 answer, BL-1 (docs/decisions.md, line 36)

As applied since 2026-11-24 (BL-1)

### Q16 answer, behaviour before BL-1 (docs/decisions.md, line 36)

until then they reported an unexpected error, except setting up fingerprint unlock, which reported a failed authentication

### Q30 answer, how it was reached (docs/decisions.md, line 50)

The main session had recommended a later change, because the picker learns such an entity's id only from the editor's save.

### DEC-103 (3) setup check (docs/decisions.md, line 113)

Checked at setup (SPEC T22, 2026-11-22): it did not. The runner failed in `AndroidJUnitRunner.onCreate` with `NoClassDefFoundError androidx/tracing/Trace`; with broad library keeps it failed with `NoSuchFieldError LifecycleRegistry.Companion` (`TestProcessLifecycle`). R8 had also rewritten the coroutines `ServiceLoader` calls, which breaks `runTest`. (5) is the fix; verified on the device in T22's `perf` run (below).

### DEC-103 (4) setup check (docs/decisions.md, line 113)

Checked at setup (SPEC T22, 2026-11-22): it did not. The runner failed with `NoClassDefFoundError androidx/tracing/Trace`, then with `ClassNotFoundException kotlin.LazyKt`. With `-keep,allowoptimization` library keeps it failed with a `LinkageError`: `TestScopeImpl.toString()` overrides the `JobSupport.toString()` that R8 had made final. (5) is the fix; verified on the device in T22's `release-smoke` run (below).

### DEC-103 (5) T22 cost (docs/decisions.md, line 113)

Cost (2026-11-22): `qa` keeps of the app only the name of `MainActivity`; its 476 rules are 383 class rules in section 1, 71 library types kept whole, 2 service types and 20 subtype rules in section 4, which keep the names of 2 more Kotlin stdlib classes (dex +176 bytes); app +5.5 %. `benchmark` has 736 rules: 637 class rules with 1,350 member lines in section 1 (1,349 since `PerfRecorder` writes through TestStorage: `kotlin.io.FilesKt__FileReadWriteKt.writeText$default` is no longer referenced), among them 15 `ui` classes with 26 members that the test APK calls (`Announcer`, dialog composables, `KeyFlow`, `SettingsDialog` and its states, `DoroTheme`); 97 types kept whole in section 2 (74 library types, 20 app types outside `ui`, and the `ui` interfaces `GateGraph`, `UiGraph` and `Announcer`, which `TestAppContainer` implements); 2 service types. App +6.9 %, measured with the 692 rules of the sources before T22's first fix round; that round's new tests in package `testing` (`ActivityLaunchGuardTest`, `SavedInstanceStateTest`, `TextCutOffTest`, `TouchTargetSweepTest`) added the rest.

### DEC-103 (5) T22 verification (docs/decisions.md, line 113)

Verify at setup (SPEC T22): offline checks pass (2026-11-22, no device): `:build-logic:test` (99 tests; `ClassHeaderTest` 7, `TestApkKeepRulesTest` 18, `SubtypeRuleR8Test` 3 and `R8OutputsTest` 3 among them; `render` is pinned byte for byte without section 4, and with it only for an obfuscating variant), `:app:verificationGates`, and a one-off offline checker over the built `qa` and `benchmark` APKs (not part of the repository) ends `RESULT qa: PASS` and `RESULT benchmark: PASS`. It found every source class in the test APK and none in the app; no member missing or finalized in the 97 whole-kept `benchmark` types; none of the 801 overriding test-APK methods of the class files and 1,275 of the dex gone or final in the minified app; no unimplemented abstract app method and no dropped app interface (149 named); `androidx.tracing.Trace`, `kotlin.LazyKt`, `LifecycleRegistry.Companion` with `createUnsafe` present and `JobSupport.toString()` not final; both coroutines `ServiceLoader` calls intact; `AndroidComposeView` still implementing `RootForTest` and `ViewRootForTest`; and 19 test-APK references that resolve nowhere, all covered by the allowlist or `dalvik.annotation.*`. Since the `qa` crash it also checks access legality under the runtime class loaders (the platform jars; one `PathClassLoader` holding the test APK and the app): in both dexes, every superclass and interface, and every type, field and method reference in code, is accessible from the class that names it by ART's rules, both the reference's class on its own and the resolved member; same-signature methods over a package-private method of another package are only reported. The JVMS receiver-type rule for protected instance members is not modeled: R8 rebinds a reference to the member's declaring class, so the reference class is no stand-in for the receiver type (a heuristic report flags rebound `this` accesses such as `AbstractList.modCount` in `release` too). A self-test on a hand-built dex flags each planted violation, including a member reached through an inaccessible class whose declaring class is public, and no legal access. On the `qa` APK of b709295 its first version, which checked a reference's class only together with the member's declaring class, reported exactly `h10` extending the package-private `CollectionsKt__IterablesKt`, the `release-smoke` crash. With section 4 it reports nothing in `qa` (376,147 references), `benchmark` (398,009) or `release` (291,162, app only), and the release R8 `configuration.txt` is unchanged. The same checker fails on the `benchmark` APK built without the rules. SHA-256 of the rules: `qa` `21b4062e03cbd6da2cf39a9cf622b9642be213f182531cf5d1658f457a929635`, `benchmark` `343cd9abab9f3fe34054ff7fd8ea44ca31f9bc952165771f0687ae97f289c1d1`; `missing-references.txt` (15 lines, both) `a5dc3574fe7d223bb37461799eda46ec31c95c8603fd2ffaab5b9a98e1f1c4d5`. `perf` verified on the device (SPEC T22, 2026-11-22, Poco F7, `b709295` plus the TestStorage change of testing.md § 8): the `benchmark` test APK ran all 7 `@PerfTest` tests with no `NoSuchMethodError`, `NoSuchFieldError` or `NoClassDefFoundError`; 6 passed, and P-1 failed on its budget only (All p90 112.3 ms, common-term search p90 100.6 ms, build/t22-perf-ts; a separate issue, not caused by the rules: removing the broad keep of (2) did not change it). The `perf` output now goes through TestStorage, because the Orchestrator's `clearPackageData` deletes the instrumentation's `additionalTestOutputDir` after every test: only the last test's JSON file reached the host in build/t22-perf and build/t22-perf-1, and all six with `seed-10k.db` through TestStorage in build/t22-perf-ts (testing.md § 7, § 8). That change removed one member line from the `benchmark` rules; their SHA-256 is now `b65cb39d9321939fc96b8cc0d13878a3c7756e829b50cf8c73c7c72a2eeaa1a7` (archived in build/t22-perf-ts), so P-2 and P-6 results from before it are not comparable (testing.md § 9 `perf`); `qa` and `missing-references.txt` are unchanged. DEC-106 changed the `benchmark` rules again (`1efc40c`): the test APK now calls the name lookups, so the rules also keep `PersonDao` and `ProjectDao` with `observeNames()`, `AppDatabase.personDao()` and `projectDao()`, the constructor of `EntityRef`, the link lists of `NoteRow` and one more `SupportSQLiteDatabase.execSQL` overload (740 rules); their SHA-256 is `bb89cbdd1d7316b4ec69015b50d791207930a84c887b35ed747ff8695bd785b4`, so P-2 and P-6 results from before `1efc40c` are not comparable either; the `qa` rules and `missing-references.txt` are unchanged. The final T22 code keeps that hash (build/t22-perf-final3, `1aee456`). Merge `7130ebf` had made it `ce039e70…` (build/t22-perf-final2): `testing/LongQuery.kt` called `RangesKt.coerceAtLeast` and `coerceIn` on `Long`, which the derived rules then kept in the `benchmark` app; `1aee456` clamps with the inline-only `maxOf` and `minOf`.

### DEC-103 (5) rules hash history, T23 perf-1 and T22 release-smoke (docs/decisions.md, line 113)

After T22 the rules changed twice more: the follow-up of T25 and T26 (`DefaultKeyVault`'s constructor with `syncStream`, and `AbstractMutableList.size()`) made them 741 rules with SHA-256 `813b5a46…` (build/bl-red/baseline), and BL-1 (`95d6337`) added `SyncFileKt.syncFile`: 742 rules, SHA-256 `5f9192453d39d0738dedaf6223c48deff81d7606df52a13de2144f996c54f672`, on which perf passed 7 of 7 from a cool phone (BL-4, build/bl4-perf, `b700f62`, CPU maximum 36.4 °C, 2026-11-25); T28 to T31 (`fb6be94` to `48a4746`) made them 754 rules, SHA-256 `074b27c0a716cceb8c21f276a2753a33b2b3415d13429fa33443467ffcf3bb4b`, on which P-8 passed from a cool phone (build/p8-perf, `39e9585`, CPU maximum 35.2 °C, 2026-11-26): nine of the twelve new rules keep app classes that their test hooks use, and three keep library members that no app source calls (`WindowCompat.getInsetsController` and `WindowInsetsControllerCompat.hide`, called by `testing/Keyboard.kt`, and `kotlin.collections.LongIterator.nextLong`), which the rule above does not allow (the `release` mapping removes them); BL-11 (2026-11-26) removed them by test-code changes (`testing/Keyboard.kt` hides the IME through framework calls, the P-8 test builds its ids without a `Long` range): 751 rules, SHA-256 `3c44dd5529cb1a93ae2f2cc897b8fd63e3234735fb6ca681949d6e9c4794bd54`, on which P-8 passed from a cool phone (build/bl11/perf, on `af96bfa` with BL-10 and BL-11, CPU maximum 31.3 °C, 2026-11-26); the `qa` rules are unchanged (`21b4062e…`). SPEC T37 (the theme setting, 2026-11-28) changed the `benchmark` rules from that hash (2,796 lines) to SHA-256 `05fba6a63fdd396c221be65d885934db629d1eeb3f8586c273476247a630f94e` (2,797 lines): `testing/Contents.kt`'s `DoroTheme { … }` compiles to the new `DoroTheme(AppTheme, Function2, Composer, int, int)`, `testing/GateUi.themeScheme` calls `colorSchemeOf(AppTheme, boolean, Function0)`, `sharedTest` `FakeSettingsStore.setTheme` overrides the new `SettingsStore` member, the `Settings` constructor and `copy$default` descriptors gained the `AppTheme` property, and a new `-keep enum com.doro.organizer.model.AppTheme` keeps the enum; `config/benchmark-library-keeps.txt` is unchanged and `benchmark-keeps` stays green; no `perf` run is recorded on these rules yet, so P-2 and P-6 results from before T37 are not comparable with later ones. SPEC T40 (the Settings theme row and dialog, 2026-11-28) changed them from `05fba6a6…` (2,797 lines) to SHA-256 `062440e4c26aafe4792df861465180658d65226238430235b831d845efd5c171` (2,801 lines): `testing/DialogCatalog.kt` shows `ThemeDialog(AppTheme.Ark, …)`, which adds `AppTheme Ark;` to the `AppTheme` keep and a new `-keep class com.doro.organizer.ui.settings.ThemeDialogKt { ThemeDialog(AppTheme, Function1, Function0, Composer, int) }`, only app and ui-test calls; T40's app change also made `benchmark-keeps` name two library members that these rules kept before, now listed after the T35 block ((6)). SPEC T41 (the background-picture store, 2026-12-01) changed them from `062440e4…` (2,801 lines) to SHA-256 `ee23c5ad399622d3b83a4903fa8b190fd16898d5139d19314c3697836ba8262f` (2,822 lines): T41's changes to the `sharedTest` and `testing` sources, which the `benchmark` test APK compiles: the new `FakeBackgroundPictures` (implementing the new `BackgroundPictures`), `PictureFixtures` and `PlantedInbox` (an `ExternalActivities` wrapper), `GateScene.wrapExternalActivities`, `DoroAppRule` starting the store before the gate, `TestAppContainer`'s `backgroundPictures` override and `DoroAppRuleTest`; no new `benchmark-library-keeps` entry, because `PictureFixtures` builds its bytes through `java.io` and `java.util` only (the release app keeps neither Kotlin's `ByteArray.plus` nor `copyOfRange`); no `perf` run is recorded on these rules yet (SPEC T49). T42 (the after-unlock picture and its Settings row, 2026-12-01) changed them from `ee23c5ad…` (2,822 lines) to SHA-256 `3da60eec73a0fe01bb4f224a19130b62bcc31d8f0796ca04d5cefda8fc348ecf` (2,825 lines): T42's changes to the `perf` and `testing` sources, which the `benchmark` test APK compiles: `PerspectiveSwitchPerfTest`'s picture case, which chooses `PictureFixtures`' JPEG through the container's real store (testing.md P-2), `ScriptedGateScene`'s `FakeBackgroundPictures` and `wrapExternalActivities`, and `GateScene.backgroundPictures` (testing.md § 7); and three new `benchmark-library-keeps` entries, each with its `#` reason ((6)): `CoroutineContext$Element$DefaultImpls.minusKey`, `plus` and `get`, which the test code's `CoroutineExceptionHandler` (`ApplicationScopeRule`) calls and which the release app, from T42's app code on, keeps in no class of its own but inlines at every call (`825f886` passes the gate; T42's tree with its test changes reverted fails it); the `qa` rules (`21b4062e…`) and `missing-references.txt` (`a5dc3574…`, 15 lines) are unchanged; no `perf` run is recorded on these rules yet (SPEC T49). T45 (the launcher aliases and the start check, 2026-12-01) changed them from `3da60eec…` (2,825 lines) to SHA-256 `df6b87eee39cabd4ff9339b290f2ce2233e39041cce3c04d5ced1edf1055bdb5` (2,836 lines): T45's changes to the `sharedTest` and `testing` sources, which the `benchmark` test APK compiles: `FakeSettingsStore.setAppIcon` and the `Settings` constructor and `copy` with `appIcon`, `TestAppContainer`'s `launcherIcons` override (`TestOverrides.launcherIcons`) and `LauncherAliasReset` (`aliasOf`, `AppIcon`), which keep `AppContainer.getLauncherIcons`, `LauncherIcons`, `LauncherPlanKt.aliasOf`, `AppIcon`, `Settings.<init>` and `copy$default` and `SettingsStore.setAppIcon`, all app classes, so no new `benchmark-library-keeps` entry; the `qa` rules (`21b4062e…`) are unchanged; no `perf` run is recorded on these rules yet (SPEC T49). T46 (the App icon row and its dialogs, 2026-12-01) changed them from `df6b87ee…` to SHA-256 `c0b2846f09917543e61733d652bd226fe6db017a9c6ea25964ff268047956796` (2,849 lines): `testing/DialogCatalog.kt` references `AppIconDialog` and `AppIconConfirmDialog` (`AppIconDialogsKt` kept) and `AppIcon`; the `sharedTest` `FakeLauncherIcons` (`LauncherIcons.switchTo`, `SwitchOutcome`, `CompletableDeferred`); `ScriptedGateScene`'s `launcherIcons` hook; `benchmark-keeps` green without a new entry; the `qa` rules (`21b4062e…`) are unchanged; no `perf` run is recorded on these rules yet (SPEC T49). The first `perf` run on the T40 rules, build/t23/perf/perf-1 (`a7bedc5`, 2026-11-28, from a CPU maximum of 36.4 °C), passed 7 of its 8 tests and failed P-1 on its budget, which the A/B of build/t23/p1ab and its analysis put on the phone's state as the likely cause (medium confidence), not on the code (high confidence; DEC-108); the rules are archived with their `.sha256` in build/t23/perf/rules. `release-smoke` verified on the device (SPEC T22, 2026-11-22, Poco F7, `b3ee055` plus the test fix below): with section 4 the `qa` app starts past `InitializationProvider`, both `@ReleaseSmoke` tests pass, and logcat shows no `IllegalAccessError`, `VerifyError`, rejected class, `NoSuchMethodError`, `NoSuchFieldError` or `NoClassDefFoundError`; `qa` rules SHA-256 `21b4062e03cbd6da2cf39a9cf622b9642be213f182531cf5d1658f457a929635`, archived with the run (build/t22-smoke3). The first run after the fix (build/t22-smoke2) found a test bug, not an R8 one: `ReleaseSmokeTest` looked for the saved note's title as a text node, but a list row is one node that exposes only its content description (ui.md § 12.1, "Row (merged)"), so the test now finds the row by the description, which starts with the title.

### DEC-103 (6) T40 entries, gate run (docs/decisions.md, line 113)

the same gate passed on `d30010e`

### DEC-103 (6) edge observation and T35 runs (docs/decisions.md, line 113)

the one to `connectedBenchmarkAndroidTest` was not observed in T35, which ran without the phone (no device task, not even `--dry-run`); the next `perf` run observed it (2026-11-28, SPEC T23's device session): build/t23/perf/perf-1/gradle.txt, which requested only `:app:connectedBenchmarkAndroidTest` (line 1), runs `:app:checkBenchmarkLibraryKeeps` (line 82) before it (line 132), and a dry run (`-m`) lists the same order (build/t23/perf/dry-run-task-graph-b1bbe9a.txt, lines 82 and 131, archived on 2026-11-29 at `b1bbe9a`, whose build files differ from `a7bedc5` only in the version). T35's runs (2026-11-28): after `./gradlew :app:clean`, `./gradlew :app:assembleBenchmark :app:checkBenchmarkLibraryKeeps -PtestBuildType=benchmark --no-build-cache` ran both R8 passes in one invocation in 3 min 19 s without running out of memory; without `--no-build-cache` the first such run took `minifyReleaseWithR8` from the local build cache. After T35 (2026-11-28, `ab8cb66`), the standard verification's order, `./gradlew :app:verificationGates` and then `./gradlew :app:checkBenchmarkLibraryKeeps -PtestBuildType=benchmark`, found `minifyReleaseWithR8` UP-TO-DATE in both invocations (the second took 8 s, the gate green)

### DEC-103 (6) scope decision (docs/decisions.md, line 113)

and asked for T35 to be built the same night

### DEC-108 T22 A/B evidence (docs/decisions.md, line 114)

Interleaved runs of the T22 base `95f03de`, the merged `d8c8f2f` and `d8c8f2f` with the `LongQuery` change (build/t22-p1ab) then gave, started at a CPU maximum of 38–44 °C, All p90 72.0–82.4 ms and search p90 72.3–84.5 ms in 14 runs, the builds equal within noise, and started at 42–47 °C, up to 90.6 and 96.6 ms. The builds' R8 outputs differ nowhere on the query path (one coroutine event-loop call site), and the slower first tries that the merged build showed in the warmer rounds did not recur on a cool phone. The final code passed from 40.4 °C with All p90 83.7 ms (build/t22-perf-final3).

### DEC-108 T23 device session perf runs (docs/decisions.md, line 114)

2026-11-28 (SPEC T23's device session; build/t23/perf/perf-1, build/t23/p1ab): the first `perf` run after SPEC T40, on `a7bedc5`, started at 36.4 °C on a phone up 8 days 11 h and failed P-1 (All p90 127.6 ms, common-term search p90 115.3 ms). In an interleaved A/B with BL-4's `b700f62`, each run after a cooldown to at most 40 °C (no line recorded for the first run), both builds failed P-1 in all five runs before a phone restart (All p90 128.6–230.7 ms); after the restart and about 11 minutes to settle, `b700f62` passed at 82.3 ms and `a7bedc5` gave 102.5 ms (fail) and 99.5 ms (pass). The analysis (build/t23/p1ab/analysis/P1-ANALYSIS.md) found no code regression (high confidence) and the phone's state the likely cause (medium confidence: Room's query worker threads ran 1.2 to 3 times slower for seconds in both builds, and the restart is confounded with a new ART module and GC mode), so that evening a cool start alone did not keep P-1 within its budget.

### DEC-109 release app install (docs/decisions.md, line 115)

`com.doro.organizer` 0.1.0, installed on 2026-11-22

### DEC-106 (c) measurements on the implementation (docs/decisions.md, line 142)

Measured on the implementation (both halves, a70614c; 2026-11-22, one session, six runs of P-1, three of them alternated with three runs of the code before DEC-106, 944fc2a, whose copy of P-1 had the repository measurement added for the comparison): All p90 71.3–77.0 ms in five runs (medians 66.5–71.9), against 89.6–100.0 ms (medians 87.8–94.3; one of the three failed P-1 at p90 100.0 ms); the remaining run (p1ab-meas-4) failed P-1 at p90 115.0 ms (median 74.9 ms) with two stray slow runs (115 and 238 ms) while every other list kept its usual time (build/t22-p1-evidence/doro-p1meas/p1ab-meas-1 to -6; the code before DEC-106 in doro-p1base/p1ab-base-4 to -6). Common-term search p90 67.0–70.5 ms against 84.7–90.3 ms.

### DEC-106 (c) final-branch runs (docs/decisions.md, line 142)

On the final branch (`a2b6e75`, merged into main as `1efc40c`), interleaved with the code before DEC-106 (`b709295`) in two more sessions (2026-11-22, 08:49–08:58 and 10:54–11:04; build/t22-p1-evidence/doro-p1fix/p1m-fix-1 to -3 and p1r-fix-1 to -3, the old code in doro-p1/p1m-base-1 to -3 and p1r-base-1 to -3): P-1 passed all six runs (All p90 68.5–84.7 ms, common-term search p90 64.1–79.3 ms), while the old code failed all three runs of the slower session (All p90 106.3–128.4 ms) and passed all three of the faster one (90.5–91.5 ms); `Repository rows: All` had a median of 94.5–98.2 ms against 117.7–122.3 ms in the faster session (104.4–108.7 ms in the slower one, which recorded no baseline for it); and the whole perf suite passed (7 tests, six JSON files and `seed-10k.db`; build/t22-p1-evidence/doro-p1fix/p1m-full).

### DEC-106 (d) release date (docs/decisions.md, line 142)

 has been released since 2026-11-22 (

### DEC-106 main-branch perf runs (T22) (docs/decisions.md, line 142)

Main-branch runs (T22, 2026-11-22): build/t22-perf-final (`95f03de`, after the 68-minute full suite) passed 7/7 with All p90 92.4 ms; build/t22-perf-final2 (`c2e56ed`) failed P-1 on a phone of unrecorded temperature (All p90 117.3 ms, search 102.5 ms), which DEC-108 answers; cool-gated runs of `95f03de`, `d8c8f2f` and the final code gave All p90 72.0–83.7 ms (build/t22-p1ab, build/t22-perf-final3), so the margin of Q15 (A) holds on a cool phone

### DEC-106 why: runs of 2026-11-28 (docs/decisions.md, line 142)

On 2026-11-28, on a phone up 8.5 days, cool-started runs of `a7bedc5` and of `b700f62` failed P-1; after a restart `b700f62` passed at 82.3 ms and `a7bedc5` sat at the budget line, 102.5 and 99.5 ms (DEC-108)

### DEC-56 amended by DEC-117 (docs/decisions.md, line 155)

DEC-117 (designed 2026-11-28 and, on the owner's go of the same day, built by SPEC T36–T40 on 2026-11-28)

### DEC-57 saved-state budget, T22 outcome (docs/decisions.md, line 156)

outcome on the owner's phone in T22: with the content saved through `TextFieldState.Saver`, a 200,000-unit editor draft made the activity state 814,568 bytes (transaction 814,712) in the first full device run, and `ON_STOP` crashed with `TransactionTooLargeException`; with `ContentStateSaver` (DEC-37) the same scenario is 414,432 bytes (transaction 414,576) in device run B (2026-11-22), and the test passes.

### DEC-110 (4) build sequencing (docs/decisions.md, line 163)

so T28 leaves a primary change as before

### DEC-117 status: build, device run and install (docs/decisions.md, line 167)

 on 2026-11-28, without the phone; its device tests passed on the phone the same evening (SPEC T23's full `device-tests` run, build/t23/full, and `release-smoke` with L-57, build/t23/smoke/smoke-1), and the owner's release app carries it since 2026-11-29 (2.7.0, DEC-115)

### DEC-118 status, build, device run and install (docs/decisions.md, line 168)

 on 2026-12-01, without the phone; its device tests passed on the phone the same day (SPEC T49's full `device-tests` run, build/wave-a-t49/full, where two of them failed on test defects, fixed in `24b70a0` and passed in the rerun, build/wave-a-t49/fix-rerun; `ListPictureUiTest` also in light mode, build/wave-a-t49/smoke-f6), its owed device red runs failed as their `red.expected` says, and the owner's release app carries it since 2026-12-01 (2.10.0, DEC-115);

### DEC-119 status, build, device run, install, M-37 and M-38 results (docs/decisions.md, line 169)

 on 2026-12-01, without the phone; its device tests passed on the phone the same day (SPEC T49's full `device-tests` run, build/wave-a-t49/full, among them the regression check `GateUiTest$TaskSwitch` of SPEC T49 (3)), its owed device red runs failed because of their patches (T45's second one step earlier than its `red.expected` predicted, still a valid red, as its note says), and the owner's release app carries it since 2026-12-01 (2.10.0, DEC-115; its launcher entry became `LauncherDefault` at that install, and the home-screen icon kept its place; later that day the owner switched the release app to the Doro icon, `LauncherDoro`, which 2.10.2 kept). M-37 on the debug app on 2026-12-01: (a0) the first build with the aliases left the icon in its place; (a) "Change and close" closed the app at once and removed its task from Recents, the process stayed, the Doro icon took the old icon's place with no dead icon, and only `LauncherDoro` remained; (b) it opened normally from the Doro icon, Settings › Apps shows the Default icon, and screen recordings show that the start screen keeps the logo; (c) the owner finds the Doro icon "too zoomed in", accepted it for 2.10.0 and wants a wider crop later (future-features.md § 3, X-11); (d) and (e) skipped (no themed icons, no icon pack). M-38 was not run: `adb shell pm enable` and `pm disable` are refused on Android 16 / HyperOS 3, the case M-38 says to skip and report; the start check's logic passed on the phone in `LauncherIconsDeviceTest`.

### DEC-119 status, T51 build and 2.10.2 install (docs/decisions.md, line 169)

 (`2f05192`) that evening without the phone; the owner looked at the new icon on the debug app beside the release app's icon, still the old crop, and the release app has carried the new crop since that evening (2.10.2, DEC-115)

### DEC-120 (11), T50 build order (docs/decisions.md, line 170)

It was built as SPEC T50 (§B B11, `c22cbc4`) on 2026-12-01, before the rest of SPEC T49, and its device tests ran on the phone the same evening (the owner's go): that order was the main session's schedule, not part of the answer

### DEC-120 status, build, device run and install (docs/decisions.md, line 170)

 on 2026-12-01, without the phone; its device tests passed on the phone the same day (SPEC T49's full `device-tests` run, build/wave-a-t49/full, where two of them failed on test defects, fixed in `24b70a0` and passed in the rerun, build/wave-a-t49/fix-rerun), and the owner's release app carries it since 2026-12-01 (2.10.0, DEC-115);

### DEC-120 status, T50 build and device run (docs/decisions.md, line 170)

 (`c22cbc4`) without the phone on 2026-12-01, its device tests and its device red run done on the phone the same evening (the owner's go, outside SPEC T49),

### DEC-120 status, 2.10.2 install (docs/decisions.md, line 170)

the owner's release app has carried the amendment since 2.10.2, installed on the evening of 2026-12-01 (DEC-115)

### DEC-98 T24 schedule and pre-T24 device failures (docs/decisions.md, line 197)

SPEC T24 does it before T15. Before T24 the two CS-29 rows of `CrashSafetyTest` (`PasswordWithDeadSlot`, killed at `PREPARE_BIO_SLOT` and at `COMMIT_BIO_SLOT`) failed on the device

### DEC-107 (1) probe measurements (docs/decisions.md, line 220)

With a cancelled query's statement still running on Room's reader connection, `close()` returned 2–5 ms after it began while the statement ran on for 1.8–2.4 s and completed with its full count, and the `-wal` was still present when `close()` returned (`RoomCloseDuringQueryTest`, build/t22-probes-1/-2, which ran the probe under its earlier method names `…_returnsOnlyAfterTheStatementEnded` and `…_leavesNoWal`).

### DEC-107 (1) close-fix run results (docs/decisions.md, line 220)

pass on the phone (build/t22-closefix-1a/-2a; their long statement ends at a deadline since BL-10, DEC-114); with the T9 `close()` put back, the close test's flow still ended only after its statement, 2 ms later (build/t22-closefix-red)

### DEC-107 (1) six-scene timings (docs/decisions.md, line 220)

in all six scenes of build/t22-closefix-1a/-2a, `close()` returned 1–3 ms after it began, the `-wal` was present then, and it was seen gone 2–3 ms after the abandoned statement ended (`RoomCloseDuringQueryTest`'s `DoroSetupProbe` records)

### DEC-107 (2) the T9 close-drain gap and its T22 runs (docs/decisions.md, line 220)

(2) Since T9 (8f9f25b) `DefaultDatabaseHolder.close()` drained only the `withDb` calls: the flow drain that DEC-81 and db-lifecycle.md § Close step 3 require was missing, and so were the two close tests of testing.md L-17. T22 adds the drain and the tests (`DatabaseHolderTest#close_waitsForAFlowThatEndsItsCancellationLate_andZeroesTheKeyAfterIt`, `#close_flowThatIgnoresCancellation_isAbandonedAfterTheDrainTimeout`, which also checks that Room is closed after the timeout, and the close test of (1)). They fail without the drain (build/t22-closefix-red: `DatabaseHolderTest` with the T9 `close()` put back, 24 tests, exactly these 3 failed) and pass with it, in two passes over `DatabaseHolderTest`, the two setup probes of (1) and (4) and 63 more instrumented classes that reach `DatabaseHolder.close()` (build/t22-closefix-1a to -1f and -2a to -2g, 354 testcases each, 0 failures; selection in testing.md L-17).

### DEC-107 (3) AndroidMetadataTest control run (docs/decisions.md, line 220)

on the phone `AndroidMetadataTest`'s control left 0 `android_metadata` objects without the flag, build/t22-probes-1/-2

### DEC-107 (4) probe run folders (docs/decisions.md, line 220)

 (build/t22-probes-3, build/t22-closefix-1a/-2a)

### DEC-107 (4) T26 sync errno bug before BL-1 (docs/decisions.md, line 220)

T26 used it, so until the backlog fix BL-1 (2026-11-24) a key-state sync that failed on a full storage would have been classified `Err(Unexpected)` (`Err(AuthFailed)` for a biometric slot creation) instead of `Err(StorageFull)`, and the staged-file sync of `commitGeneration` lost the errno the same way.

### DEC-107 (5) leftover-KEK run folders (docs/decisions.md, line 220)

, build/t22-kek-1/-2)

### DEC-107 why: T26 follow-up and BL-1 replacement (docs/decisions.md, line 220)

The T26 follow-up (2026-11-22) found that the explicit sync of (4) lost the errno of a failed sync; `syncFile` replaced it on 2026-11-24; no decision changed

### DEC-114 (1) sizing-rule evidence (RED-2, G3) (docs/decisions.md, line 221)

On the Poco F7 the statement's own cost per row varied 2.97× (0.164–0.186 µs in build/bl10/red2, 0.425–0.487 µs in the three failures of build/bl10/g3), and samples timed before the statement miss it in both directions: in RED-2 r1 `exclusive_` slow samples (202.0, 108.4, 242.8, 185.8 ms per 500,000 rows) came before a fast statement, and in G3 a fast fifth sample (about 85 ms against 115–127 ms) before a statement 2.5–2.9× slower. The old rule (`LongQuery.boundFor` on the last of two samples) ended the statement too early after a slow sample (overlaps of 110–184 ms, 2026-11-26). Round 1's rule (the fastest of five, on the premise that a disturbance only adds time) ran it too long after a fast one: in G3, 40 rounds of both cases, 3 of 80 runs failed the 1,500 ms maximum, each `close_`, the statement ending at +2,009 to +2,295 ms with bounds of about 4.71 million rows. A median of five fails the minimum on recorded data: RED-2 r1 `exclusive_`'s natural samples give a median of at least 185.8 ms, a bound of 2,152,852 rows, about 379 ms at that run's 0.176 µs per row and an overlap of about 175 ms. That only `close_` failed does not show that `close()` slows the statement: `close()` and `exclusive()` run the same steps until the drain timeout, r23's statement ended at +2,009 ms, before that timeout, and the G3 loop always ran `close_` first after the previous round's `pm clear` (by chance alone all three failures land in `close_` with p ≈ 0.12).

### DEC-114 (6) device outcome of BL-10 round 2 (docs/decisions.md, line 221)

(6) Device outcome, 2026-11-26 (build/bl10/round2, Poco F7): RED-B, round 1's sizing with each statement made 3× as long by a busy-wait, failed 6 of 6 on the 1,500 ms maximum; RED-A, the deadline scene with the product's flow drain short-circuited, failed 4 of 4 on `the long run did not reach its deadline after the drain began`, each next count throwing `IllegalStateException` on the closed database; with every count made 3× as long the deadline scene passed 6 of 6 (overlap 609 to 710 ms); 40 rounds of both cases on the fix, each a fresh `am instrument` with the debug app's data cleared before every round and the order alternating, passed 80 of 80 with overlaps of 594 to 641 ms (median 604) whether a run took 16 or 49 counts (fastest count 15.9 to 49.8 ms, slowest 18.8 to 58.7 ms), the drain beginning inside a count every time; `DatabaseHolderTest` 24/0, `LongQueryCalibrationTest` 9/0, `DeadlineCountTest` 9/0, `RoomCloseDuringQueryTest` 3/0, `CancellationSignalStopsStatementTest` 1/0

### DEC-114 why: round 2 device runs (docs/decisions.md, line 221)

its device runs passed;

### DEC-115 version count chain from T1 to 2.10.2 (docs/decisions.md, line 222)

Counted from T1 (build/versioning/history-wf_e6282a78-b40.json: two independent classifiers and a judge): 0.0.0, then 1.0.0 (the notepad: notes linked to people and projects, five perspectives, filters, search, the calendar and the editor), then 2.0.0 (the encrypted database with its startup password, lock screen, Forgot password and Erase), then 2.5.4 (the release app of 2026-11-22, which carried the label 0.1.0), then 2.6.0 with `versionCode` 2 (T28 to T31; T31's rename and delete from the ⋮ menu is the medium unit that sets it), then 2.7.0 with `versionCode` 3 (2026-11-28, build/versioning-2.7.0: two independent classifiers and a judge; the fixes T32 (§B B9) and T33 (§B B10) and the small feature T34 are patch units, 2.6.1 to 2.6.3, and FF-16's themes, T36 to T40, are one medium unit that sets it; T35, a build gate, and the test, docs and pipeline commits ship no behaviour), then 2.10.0 with `versionCode` 4 (2026-12-01, for the first install after wave A; counted from 2.7.0 (`b1bbe9a`), build/versioning-2.10.0: two independent classifiers and a judge; wave A's three features are one medium unit each, applied at the first commit a user can reach: FF-17's background pictures before and after unlock (SPEC T41 to T43, DEC-118) at T42, 2.8.0; FF-18's app icon, Default or Doro (T44 to T46, DEC-119) at T46, 2.9.0; FF-08 stage 1's six built-in note templates (T47 and T48, DEC-120) at T48, 2.10.0; §B gained no row, so there is no fix unit, and the spec, docs and pipeline commits ship no behaviour), then 2.10.2 with `versionCode` 5 (2026-12-01, for the install that carries SPEC T50 and T51; counted from 2.10.0 (`04ab734`) by the main session, and the owner chose the rule's count over 2.10.1: SPEC T50, the fix of T47-CR-2 (§B B11), is a patch unit, 2.10.1, and SPEC T51, X-11's wider Doro icon crop (DEC-119 (12)), is a patch unit, 2.10.2; the spec, docs and phone-test commits ship no behaviour). In all 2 major, 13 medium and 20 patch units.

### DEC-115 why: the judge's judgement calls (docs/decisions.md, line 222)

The count rests on judgement calls the judge listed: encryption as a medium unit would give 1.x, T31 as a patch 2.5.10, T20 or T25 as a medium 2.7.0, fingerprint unlock folded into the encryption unit 2.5.0

### DEC-103 (5): the T22 qa crash (second pass) (docs/decisions.md, line 113)

on the `qa` rules of b709295 the `qa` app crashed at start in `InitializationProvider.onCreate` with `IllegalAccessError` (`release-smoke`, 2026-11-22, build/t22-smoke, where no test ran)

## Moved 2026-12-02 from docs/testing.md

### testing.md section 1 hermetic tests (T1/T3 build order) (docs/testing.md, line 27)

 (from T3, when `DoroTestRunner`, the Orchestrator and `clearPackageData` are added; the T1 skeleton runs the plain `AndroidJUnitRunner`, [section 9](../../docs/testing.md#9-ci-pipeline))

### testing.md section 1 touch mode (T49 finding) (docs/testing.md, line 27)

SPEC T49 found the leak, 2026-12-01

### testing.md section 1 non-Unit @Test methods (T22 incident) (docs/testing.md, line 42)

Four classes (`ExternalActivitiesTest`, `session.CorruptionTest`, `session.SlotOpenRejectTest`, `StartupEventTest`, 10 tests) never ran until the T22 device run noticed it.

### testing.md section 2 Physical A (T22 real-biometric run) (docs/testing.md, line 51)

all 3 tests ran with no skip (`BiometricSlotDeviceTest`, build/t22-realbio)

### testing.md section 2 animation scales (T22/T23 evidence) (docs/testing.md, line 58)

Not checked in T22: no run read the three scales while it ran, and the full runs passed with whatever they were (build/t22-full-2, build/t22-full-3). Observed in SPEC T23's full `device-tests` run (2026-11-28, build/t23/full): before the first test of each of the 12 chunks the connected task read the three scales with `settings get global` and set each to 0 with `settings put global`, and after the chunk's last test it set them to 0 again (adbd's lines in each chunk's logcat.txt, for example A1-ui-theme-settings-1 at 21:13:22–26 and 21:17:37–38; adbd logged such lines only after the phone's restart that evening, so the earlier runs of that evening show none).

### testing.md section 2 animation scales (T23 log detail) (docs/testing.md, line 58)

The values the reads returned are not logged.

### testing.md section 2 launcher tap during a run (T22 failures) (docs/testing.md, line 60)

(two first-run failures had only that cause)

### testing.md section 2.1 Keystore namespace clear (T22 evidence) (docs/testing.md, line 79)

(logcat of build/t22-realbio; build/t22-full-2 logs one such clear of the app, and one of the test APK, for each of its 1,144 tests)

### testing.md I-08 ContentCapUiTest phone run (T25) (docs/testing.md, line 109)

on the phone, T25, 2026-11-22, the paste test fails without the line limit, build/owner-red, and both pass with it, build/owner-green-b

### testing.md I-38 saved-state sizes measured in T22 (docs/testing.md, line 139)

414,432 bytes on the owner's phone in T22 device run B; 814,568 bytes and the exception while the content was saved through `TextFieldState.Saver`, DEC-37, DEC-57

### testing.md I-56 LongContentLayoutTest phone run (T25) (docs/testing.md, line 157)

both pass on the phone, T25, 2026-11-22, build/owner-green-b; with the limit set unlimited the class could not even build its fixture, which is sized by the limit, so build/owner-red shows only that it depends on the limit

### testing.md I-57 (e) red run in T22 (docs/testing.md, line 158)

shown failing on the phone against a mapping that drops an unresolved id instead of waiting, T22

### testing.md I-58 (n) Physical A measurement (T28) (docs/testing.md, line 159)

on Physical A at font scale 1 it is not met: the first row ends at 2159 px, the limit is 2073 px, T28

### testing.md I-71 contrast computation of 2026-11-28 (docs/testing.md, line 172)

Computed on 2026-11-28 with two independent implementations (build/ff16-design/contrast.md, contrast_rules.py): 104/104 on all six schemes

### testing.md I-72 (e) phone run of 2026-11-28 (docs/testing.md, line 173)

(e) passed on the phone on 2026-11-28, build/t23/full

### testing.md L-03 key-state sync red/green runs (docs/testing.md, line 220)

, which fails without the explicit sync and passes with it on the phone, T26, 2026-11-22, build/owner-red and build/owner-green-a

### testing.md L-09 name maps red run (docs/testing.md, line 226)

; shown failing on the phone against a repository that keeps the person names across the swap, T22

### testing.md L-11 R-4/R-6 count red run (docs/testing.md, line 228)

; with R-4's `preview` term removed it fails, while the rejection alone still passed, T22

### testing.md L-14 key-state sync red/green runs (docs/testing.md, line 231)

; without the explicit sync the key change commits, with it the test passes, on the phone, T26, 2026-11-22, build/owner-red and build/owner-green-a

### testing.md L-15 crash-safety device runs (docs/testing.md, line 232)

Device runs on the Poco F7 (passed of run, counted in each result XML): build/t19-l15 (2026-11-21, the T19 working tree over base `8b91fc7`, after T24): `CrashSafetyTest` 260/260, `CrashSafetyCoverageTest` 2/2, `CrashSafetyMoreCasesTest` 2/2, which meets T19's precondition. T22's full `device-tests` runs repeat all three with the same counts, 260/260, 2/2 and 2/2: build/t22-full-1 (`a61649f`; its 25 failures are in other classes), build/t22-full-2 and build/t22-full-3 (`95f03de`). The final full run, build/t22-full-4 (`1aee456`), shows 260/260, 2/2 and 2/2 again

### testing.md L-17 first logcat check of the drain line (docs/testing.md, line 234)

Before it, the line was checked once in logcat on the phone: `D Doro: exclusive: flow drain timeout`, about 2 s into `exclusive_flowThatIgnoresCancellation_isAbandonedAfterTheDrainTimeout` (T22, 2026-11-20).

### testing.md L-17 close() drain fix and its device runs (docs/testing.md, line 234)

The drain in `close()` and these tests were missing from T9 on; T22 added both (DEC-107). Device runs (SPEC T22, 2026-11-22, Poco F7): with the T9 `close()` put back, `DatabaseHolderTest` ran 24 tests and exactly the three close tests failed, each on its timeline (`close()` returned at +14 ms while the late flow ended at +513 ms; it returned after 4 ms instead of after the 2 s drain; it returned at +217 ms while the statement ran until +951 ms and its flow until +953 ms, the `-wal` still present; build/t22-closefix-red). With the fix, two passes ran 66 classes: `DatabaseHolderTest`, the setup probes `RoomCloseDuringQueryTest` and `AtomicFileSyncAndStaleNewTest`, and 63 more instrumented classes that reach `DatabaseHolder.close()`: the holder's direct callers and the `MaintenanceSetup.restart` and `enterCorrupt` users in `data` and `data.maintenance`, the session gate tests, and every class on the real gate (`GateTest`, `GateComposeTest`, `ListComposeTest`, `DoroAppRule`), whose effect E3 (lock now, Erase, runtime corruption, restore) and teardown close the holder while the app's flows may be collected; each pass had 354 testcases, 0 failures and 1 skipped (`AtomicFileSyncAndStaleNewTest`'s sync case, by assumption) (build/t22-closefix-1a to -1f and -2a to -2g). Left out: `CrashSafetyTest`, whose screenless container never collects a holder flow, so the drain returns at once; `BiometricSlotDeviceTest` (`@RealBiometric`); the scripted-gate classes, whose holder never opens; and the classes that reach `close()` only in the `TestDatabases` teardown. In these runs `close()` still logged the exclusive line, `D Doro: exclusive: flow drain timeout`, about 2.1 s into `close_flowThatIgnoresCancellation_isAbandonedAfterTheDrainTimeout`, and no test but the two timeout tests logged it; `close()` now logs its own line, `close: flow drain timeout`

### testing.md L-22 verified at setup (date) (docs/testing.md, line 239)

Verified at setup (SPEC T22, 2026-11-22, Poco F7), API 36:

### testing.md L-22 verified at setup (evidence folders) (docs/testing.md, line 239)

, build/t22-probes-1/-2)

### testing.md L-25 verified at setup (date) (docs/testing.md, line 242)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): this returns

### testing.md L-25 verified at setup (evidence folder) (docs/testing.md, line 242)

, build/t22-full-2))

### testing.md L-29 verified at setup (date) (docs/testing.md, line 246)

(Verified at setup (SPEC T22, 2026-11-22, Poco F7, API 36):

### testing.md L-29 verified at setup (evidence folder) (docs/testing.md, line 246)

, build/t22-full-2). From SPEC T40

### testing.md L-63 first device run timeout (docs/testing.md, line 280)

 (T49, the case's first device run)

### testing.md section 5 Process death, first device run (docs/testing.md, line 312)

every plaintext-backup row failed that way in the first device run

### testing.md section 7 InterimDatabaseHolder (T7 to T9) (docs/testing.md, line 372)

Until `DatabaseHolder` was implemented (T9), the T7 and T8 repository tests ran on an androidTest-only `InterimDatabaseHolder` that ran each block directly on a `TestDatabases` instance; T9 moved every one of them to `holder()` and deleted it

### testing.md section 7 seed-10k.db (docs/testing.md, line 385)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): files in the instrumentation's `additionalTestOutputDir` do not survive the Orchestrator's per-test `pm clear` (it lies in the app's own data, and only the last test's file reached the host: build/t22-perf, build/t22-perf-1), so the perf output goes through `androidx.test.services` TestStorage, which AGP copies into the additional test output. `seed-10k.db` arrived as 35,389,440 bytes holding 10,000 notes, `PRAGMA integrity_check` ok (build/t22-perf-ts). That seed predates DEC-106: its Room identity hash is that of the earlier version-1 schema (`cd171d76…`), so the current build rejects it at restore check 11 as `InvalidBackup(Incompatible)` (DEC-106 (d)). Only seeds from runs at or after `1efc40c` (DEC-106; on its branch from `99dfa79`, such as build/t22-p1-evidence/doro-p1fix/p1m-full) can restore on the current build, because only they carry the current schema, which check 11 requires: 39,112,704 bytes, 10,000 notes, `integrity_check` ok and the identity hash of the committed version-1 schema JSON (`906cdd9b…`), read on the host from build/t22-perf-final (`95f03de`) and build/t22-perf-final2 (`c2e56ed`). The seed of build/t23/perf/perf-1 (`a7bedc5`, 2026-11-28), archived in build/t23/perf/output on the owner's main laptop, has the same size, count, `integrity_check` result and identity hash (read on the host on 2026-11-29); the main laptop has no `build/t22-*` folder.

### testing.md section 7 ListComposeTest assertTopPickerRow (docs/testing.md, line 402)

 (moved from `AllEntitiesUiTest`)

### testing.md section 7 wave A pictures in the scenes, T49 full run (docs/testing.md, line 416)

T49's full `device-tests` run confirms that no scripted test depended on the production store

### testing.md section 8 TestStorage setup verification (T22) (docs/testing.md, line 424)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): the instrumentation's `additionalTestOutputDir` lies in the app's data, which `clearPackageData` deletes after every test, so only the last test's file reached the host; through TestStorage all six JSON files and `seed-10k.db` arrived.

### testing.md section 8 P-1 repository measurement, T22 numbers (docs/testing.md, line 440)

T22: 113.5 ms median in the diagnosis before DEC-106; alternated in one session, median 119.8–128.2 ms and p90 127.8–130.9 ms for the code before DEC-106 against median 92.1–96.8 ms and p90 98.2–105.7 ms with it, DEC-106 (c)

### testing.md section 8 cool phone (docs/testing.md, line 442)

On a warm phone the All query's first tries exceeded the P-1 budget in T22 (up to 125.5 ms, build/t22-perf-final2), while cool-gated runs of the same code stayed at All p90 72.0–83.7 ms (build/t22-p1ab, build/t22-perf-final3). A cool start is not always enough: on 2026-11-28, on a phone up 8.5 days, every run before a restart failed P-1, in an old and in a new build alike, from recorded starts of 36.4–39.2 °C (build/t23/p1ab, [section 9](../../docs/testing.md#9-ci-pipeline) `perf`); the owner kept DEC-108 as it is.

### testing.md section 8 P-6 one-word case, T22 runs (docs/testing.md, line 447)

T22's performance runs did not reproduce it, because the seed has no such note: its 200,000-character notes are words separated by spaces and line breaks (`SeedGenerator.words`), and in each of the runs build/t22-perf-ts, build/t22-p1-evidence/doro-p1fix/p1m-full, build/t22-perf-final and build/t22-perf-final2, `EditorOpenPerfTest` opened one with a median far below P-6's 600 ms. These runs did not all use the same `benchmark` keep rules, so their medians are not compared ([section 9](../../docs/testing.md#9-ci-pipeline) `perf`).

### testing.md section 9 test-names row (docs/testing.md, line 479)

since 2026-11-25

### testing.md section 9 device-tests: setup verification stamp (docs/testing.md, line 480)

Verified at setup (SPEC T22, 2026-11-22, Poco F7)

### testing.md section 9 device-tests: run records (T22 runs to wave A full run) (docs/testing.md, line 480)

 The `device-tests` command as written here reported no testcase with `@PerfTest` or `@RealBiometric`, although both are compiled into the debug test APK and `DoroTestRunner` adds no filter: build/t22-full-1 reported 1,128 testcases (25 failures) and build/t22-full-2 1,144 testcases (0 failures), in each none with either annotation. The full runs after the fixes: build/t22-full-3 (`95f03de`) 1,158 testcases and build/t22-full-4 (`1aee456`, the final T22 code without the later content-capture check of `WindowSecurityTest`, which ran on its own, [security.md](../../docs/security.md) § 8) 1,197 testcases in 154 classes, both with 0 failures; build/t22-full-4 skipped 1 (`AtomicFileSyncAndStaleNewTest`'s sync case, by assumption, DEC-107 (4)), wrote one logcat file per testcase and no `initializationError` file, and its hang watchdog never acted. Latest record: build/wave-a-t49/full (`da43729`, after SPEC T48, 2026-12-01; SPEC T49's full run from a worktree, in 13 chunks by package, each on its first attempt): 1,473 testcases, 4 failures, each a wave-A test on its first phone run and each a test defect (fixed in `24b70a0`; the three fixed classes, `AccessibilityTest$Gates` and `GateUiTest` then passed on the phone, build/wave-a-t49/fix-rerun), 3 skipped by assumption (`WindowSecurityTest$SettingsRead#contentCapture_isDisabledForMainActivity_onceReady`, no `ContentCaptureManager`, [security.md](../../docs/security.md) § 8; I-58 (n) of `ListPositionUiTest`, whose precondition the phone does not meet, DEC-110 (2); `AtomicFileSyncAndStaleNewTest`'s sync case, DEC-107 (4)), no testcase twice, and results for every instrumented test class outside the `perf` package except `BiometricSlotDeviceTest` (`@RealBiometric`, the `real-biometric` job) and three private helper classes; 113 more than build/t23/full (`a7bedc5`, after SPEC T40, 2026-11-28: 1,360 testcases, 0 failures), which had 149 more than the regression of 2026-11-25 on `b700f62` (1,211 tests, build/chain/regression).

### testing.md section 9 device-tests: HyperOS install observations (docs/testing.md, line 480)

 (an `adb install -r` over the debug app on 2026-11-21; on 2026-11-28 only the first installs of the `qa` and `benchmark` apps and their test apps asked)

### testing.md section 9 device-tests: wave-A device test runs (docs/testing.md, line 480)

; SPEC T49 ran T41–T48's first (2026-12-01), and SPEC T50's ran at its commit the same evening

### testing.md section 9 release-logs: T2 setup verification stamp (docs/testing.md, line 486)

Verified at setup (T2 build, 2026-11-19), with a negative result

### testing.md section 9 release-logs: closed setup checks (docs/testing.md, line 486)

 This gate now checks the effect on `Log.wtf` and `Log.println` directly, which closes the former setup check. R8 accepting `-maximumremovedandroidloglevel 7` was verified by the T1 build (2026-11-19).

### testing.md section 9 benchmark-keeps: observation of 2026-11-28 (docs/testing.md, line 487)

as observed on 2026-11-28: build/t23/perf/perf-1/gradle.txt ran the gate at line 82, before the connected task at line 132

### testing.md section 9 benchmark-keeps: T40 list entries (docs/testing.md, line 487)

 (SPEC T40 added the first two, `Intrinsics.areEqual` and `Intrinsics.throwUninitializedPropertyAccessException`, after an app change, DEC-103 (6))

### testing.md section 9 perf: latest record and P-1 A/B of 2026-11-28 (docs/testing.md, line 488)

Latest record: build/t23/perf/perf-1 (the whole `@PerfTest` set on `a7bedc5`, after SPEC T40, 2026-11-28, started at a CPU maximum of 36.4 °C), 7 of 8: P-1 failed on its budget (All p90 127.6 ms, common-term search p90 115.3 ms, against 100 ms) and every other test passed (P-2 medians 99.5 and 124.2 ms, P-6 medians 150.0 and 380.0 ms, P-7 medians 86.1, 30.1 and 29.9 ms, P-8 p90 14.5 and 16.0 ms); seven JSON files and `seed-10k.db`, rules SHA-256 `062440e4…` (DEC-103 (5)). An interleaved A/B followed the same evening (build/t23/p1ab; each run the whole set after a cooldown to at most 40 °C, whose line is missing for the first run, A-1): A = `a7bedc5`, B = `b700f62`, BL-4's code with only its versionCode raised to 2 (rules `5f919245…`). Before a phone restart P-1 failed in all five runs, B's included (All p90: A 135.1, 128.9 and 128.6 ms; B 156.1 and 230.7 ms); after it A gave 102.5 ms (fail) and 99.5 ms (pass) and B 82.3 ms (pass), the common-term search about 75 ms in all three; every other P-n stayed within budget in every run. The analysis (build/t23/p1ab/analysis/P1-ANALYSIS.md) finds no code regression, with high confidence (on P-1's path the two builds do the same work but for one extra static call), and puts the failures on the phone's state, with medium confidence (Room's query threads ran 1.2 to 3 times slower for seconds in both builds; the restart also brought a new ART module); after the restart `a7bedc5` sits at the budget line.

### testing.md section 9 perf: earlier records (bl11, p8, bl4, T22) (docs/testing.md, line 488)

 Before it: build/bl11/perf (P-8 alone, filtered like build/p8-perf below, on `af96bfa` with BL-10 and BL-11, 2026-11-26, started at a CPU maximum of 31.3 °C), 1 of 1 within budget (p90 10.7 ms and 11.2 ms against 100 ms; the no-co-link and 900-id cases have no budget: p90 6.1 ms and 36.0 ms), one JSON file, rules SHA-256 `3c44dd55…` (DEC-103, BL-11). Before it: build/p8-perf (P-8 alone, filtered to `PerspectiveQueryPerfTest#pickerOptions_emitFirstWithinBudget`, after T28 to T31, `39e9585`, 2026-11-26, started at a CPU maximum of 35.2 °C), 1 of 1 within budget (p90 5.3 ms and 6.5 ms against 100 ms; the no-co-link and 900-id cases have no budget: p90 4.1 ms and 36.7 ms), one JSON file, rules SHA-256 `074b27c0…` (DEC-103). Before it: build/bl4-perf (BL-4, `b700f62`, 2026-11-25, started at a CPU maximum of 36.4 °C), 7 of 7, six JSON files and `seed-10k.db`, rules SHA-256 `5f919245…` (DEC-103). T22's final record: build/t22-perf-final3 (`1aee456`, started at a CPU maximum of 40.4 °C), 7 of 7, six JSON files and `seed-10k.db`, rules SHA-256 `bb89cbdd…`.

### testing.md section 9 perf: JSON count before T29 (docs/testing.md, line 488)

; six before SPEC T29 added P-8's method

### testing.md section 9 perf: seed size before DEC-106 (docs/testing.md, line 488)

35 MB before DEC-106

### testing.md section 9 release-smoke: IllegalAccessError incident (docs/testing.md, line 489)

 (the `IllegalAccessError` of 2026-11-22)

### testing.md section 9 release-smoke: L-57 since T38 (docs/testing.md, line 489)

From SPEC T38

### testing.md section 9 release-smoke: latest record (docs/testing.md, line 489)

 Latest record: build/release-2.10.2/smoke-1 (`aa55db5`, the 2.10.2 version commit, after SPEC T51, 2026-12-01, before the 2.10.2 install), 3 of 3 with L-57 `theSplashStyles_resolveByName_toTheirBackground`, `qa` rules SHA-256 `21b4062e…`, unchanged (DEC-103; read from the rules file that run generated in the main tree, which is not archived with it); before it, build/wave-a-t49/smoke-f6/smoke-1 (`24b70a0`, after SPEC T48, 2026-12-01, before the 2.10.0 install) and build/t23/smoke/smoke-1 (`a7bedc5`, 2026-11-28), each 3 of 3 with the same rules.

### testing.md section 9 build sketch: runner before T3 (docs/testing.md, line 563)

        // from T3; until then (T1, T2) the runner is androidx.test.runner.AndroidJUnitRunner, without Orchestrator and clearPackageData

### testing.md section 9 build sketch: clearPackageData from T3 (docs/testing.md, line 566)

from T3

### testing.md section 9 build sketch: built-in Kotlin finding (docs/testing.md, line 588)

 (T1 build, 2026-11-19)

### testing.md section 9 build sketch: sharedTest in test (T3, T22) (docs/testing.md, line 589)

// from T3

### testing.md section 9 build sketch: sharedTest in androidTest (T3, T22) (docs/testing.md, line 597)

// from T3

### testing.md section 9 build sketch: Orchestrator from T3 (docs/testing.md, line 607)

// from T3

### testing.md section 9 build sketch: orchestrator dependency from T3 (docs/testing.md, line 623)

   /* from T3, with the Orchestrator */

### testing.md section 9 build state of T1 (docs/testing.md, line 628)

Build state (T1, 2026-11-19): the skeleton build of T1 uses `androidx.test.runner.AndroidJUnitRunner` as `testInstrumentationRunner`, with neither `clearPackageData` nor the Orchestrator (`execution` and `androidTestUtil(libs.androidx.test.orchestrator)`); `DoroTestRunner`, the Orchestrator and `clearPackageData=true` arrive with T3, together with `src/sharedTest`, and from then on the sketch above applies as written.

### testing.md section 9 sharedTest verification (T22) (docs/testing.md, line 628)

 Verified at setup (SPEC T22, 2026-11-22, Poco F7): the first shared `.kt` file compiles into both the `test` and the `androidTest` source sets; `Pbkdf2KatTest`, whose only copy is in `src/sharedTest`, runs in the JVM unit tests and in the debug test APK on the phone (`Pbkdf2KatTest`, build/t22-full-2).

### testing.md section 9 initWith/applicationIdSuffix verification stamp (docs/testing.md, line 630)

Verified at setup (SPEC T22, 2026-11-22, Poco F7)

### testing.md section 9 initWith/applicationIdSuffix verification evidence (docs/testing.md, line 630)

(`ReleaseSmokeTest`, build/t22-smoke3; perf suite, build/t22-perf-ts)

### testing.md M-18 T22 debug runs (docs/testing.md, line 653)

as in T22's debug runs

### testing.md M-20 version 1 appended (docs/testing.md, line 655)

Version 1 was appended on 2026-11-22, when the owner began keeping real notes in the release app (`com.doro.organizer` 0.1.0)

### testing.md section 10 T23 full device-tests run of 2026-11-28 (docs/testing.md, line 667)

 (the owner's decision of 2026-11-25 named SPEC T31, the last task then; SPEC T32 to T40 were built without the phone, so their device tests and owed device red runs ran there too). That run passed on 2026-11-28 at `a7bedc5` (build/t23/full: 1,360 testcases, 0 failures, the three known assumption skips; section 9 `device-tests`), after the owed device red runs of SPEC T32 to T34, which failed as expected (the `main-red-device-<n>` folders of build/chain/n27/T32, T33 and T34). Its baseline was the regression of 2026-11-25 on `b700f62`: 1,211 tests, 0 failures, the two known assumption skips (build/chain/regression), to which SPEC T28 adds a third on Physical A: I-58 (n), whose precondition the phone does not meet at font scale 1 (build/chain/n26/T28/final-j-v); a test that passed there and failed in T23's run would have pointed at the work after it, and none did.

### testing.md section 10 M-33/M-34 built on 2026-11-28 (docs/testing.md, line 667)

built on 2026-11-28 on the owner's go of the same day

### testing.md M-37 (c) superseded T44 crop (docs/testing.md, line 681)

; SPEC T44's `build/wave-a-design/ff18/doro-icon-preview.png` showed the crop the owner found "too zoomed in" on 2026-12-01

### testing.md Physical A observed (date) (second pass) (docs/testing.md, line 51)

Observed at the T22 run (2026-11-19): the phone runs

### testing.md Physical A verified at setup (date) (second pass) (docs/testing.md, line 51)

Verified at setup (SPEC T22, 2026-11-21, Poco F7, API 36):

### testing.md section 2.1 Keystore namespace observed (date) (second pass) (docs/testing.md, line 79)

Observed on HyperOS (SPEC T22, 2026-11-21, Poco F7):

### testing.md I-72 (h) phone result (second pass) (docs/testing.md, line 173)

 On the phone, (h) found the node this way and passed with the real clock (2026-11-28, build/t23/full).

### testing.md I-85 phone and red-run result (second pass) (docs/testing.md, line 186)

; on the phone on 2026-12-01 it passed at SPEC T50's commit, and its device red run failed as `red.expected` says)

### testing.md I-86 phone and red-run result (second pass) (docs/testing.md, line 187)

; on the phone on 2026-12-01 it passed at SPEC T50's commit, and its device red run failed at `assertIsEnabled` after Ctrl+Z had brought the outline back, as `red.expected` says, so the injected key chord works on the Poco F7)

### testing.md section 10 M-28 intro: T23 full run plan (second pass) (docs/testing.md, line 666)

With them, SPEC T23 runs the `device-tests` job of [section 9](../../docs/testing.md#9-ci-pipeline) in full on the final code, after the last built task, SPEC T40.

## Moved 2026-12-02 from docs/future-features.md

### future-features.md section 1: Ark and Doro research verdicts (FF-16) (docs/future-features.md, line 18)

The research found Grok's Ark partly right: its cyan and navy match the Ark at night, but it was dark only though the Ark's projected day is bright (white panels, steel-blue shadows), it lost the Ark's gold light rings and steel blue, and it set 5 of the app's 48 color roles, so the rest would fall back to the default purple. It found Grok's Doro wrong: it drops Doro's pink hair and white body, its gold appears nowhere on Doro (gold only trims Dorothy's battle armor), its deep purple over-reads the light lavender eyes, and it too was dark only with 5 roles.

### future-features.md section 1: FF-16 built (docs/future-features.md, line 18)

 on 2026-11-28 (DEC-117; the owner chose it as the first to design, answered its three choices and gave the go the same day)

### future-features.md section 1: wave A built (docs/future-features.md, line 18)

Wave A was built on 2026-12-01

### FF-08 row: built-ins built date (docs/future-features.md, line 23)

built on 2026-12-01 as SPEC T47–T48

### FF-08 row Notes: stage 1 built (docs/future-features.md, line 23)

built on 2026-12-01 as SPEC T47–T48, one task per run without the phone

### FF-08 row Notes: T50 built (docs/future-features.md, line 23)

was built as SPEC T50 the same day.

### future-features.md section 1 Sources: Ark and Doro research records (FF-16), sources moved with built rows (docs/future-features.md, line 28)

The Ark and Doro color research of 2026-11-27 (session records in `build/ff-research/`: `ff-research.json` with the palettes, the 36-role light and dark schemes, the contrast checks, the visual-identity notes, the Grok verdicts, the copyright notes and the Android facts; `ark_scheme.json` and `scheme_final.json` (Doro) with their contrast tables; the mock screens `ark_mock.png`, `preview_final.png` (Doro) and `grok_mock.png`; the generators `scheme2.py` with `colorlib.py` (Ark) and `scheme.py` with `hct.py` and `analyze_image.py` (Doro); the downloaded game images were not copied), from these sources: for the Ark, the official site [nikke-en.com](https://nikke-en.com) (its World section), the NIKKE wiki's [Ark page](https://nikke-goddess-of-victory-international.fandom.com/wiki/Ark) (the sky projected on the "Dome of Eternity"), the official video ["The Story of Anis and the Ark PV"](https://www.youtube.com/watch?v=bAqd_lQjGM0) and the [App Store screenshots](https://apps.apple.com/us/app/goddess-of-victory-nikke/id1585915174) of the game's interface; for Doro, the owner's picture `docs/images/doro.png` (colors measured 2026-11-27), [Know Your Meme](https://knowyourmeme.com/memes/dororong) (Doro as the chibi of Dorothy, with her pink hair and purple eyes) and a licensed Dorothy figure's [listing](https://www.toy-people.com/en/?p=113868) (gold only on the armor edges and hair accessories). FF-16's sources went with its row when it was built (SPEC T36–T40, 2026-11-28); DEC-117 records its design. FF-17's and FF-18's sources went with their rows when they were built (SPEC T41–T43 and T44–T46, 2026-12-01); DEC-118 and DEC-119 record their designs.

### FF-08 explainer: stage 1 built date (docs/future-features.md, line 64)

Stage 1 built 2026-12-01

### FF-08 explainer: stage 1 run without the phone (docs/future-features.md, line 64)

were built as SPEC T47–T48 without the phone

### FF-08 explainer: T50 built (docs/future-features.md, line 64)

, built as SPEC T50 the same day)

### future-features.md section 3: PIPE folded (docs/future-features.md, line 173)

`dev/claude/workflows/doro-build-tasks.js` on 2026-11-28 (HANDOFF section 3)

### future-features.md section 3: T32 to T35 built and phone runs (docs/future-features.md, line 173)

 on 2026-11-28 (their device tests and owed red runs passed on the phone the same evening, HANDOFF section 1)

### future-features.md section 3: X-11 built and installed (docs/future-features.md, line 173)

 on 2026-12-01 with the crop the owner picked that evening (DEC-119 (12)) and installed with 2.10.2 the same evening

### X-12 row: when and by whom found (docs/future-features.md, line 185)

2026-12-01, found by the main session after SPEC T51

### X-12 row: T51 red runs (docs/future-features.md, line 185)

T51's two red runs: T44's oracle on T51's layers, T51's oracle on T44's layers

### How to pick the next build: wave A, T49 start and T50 run (docs/future-features.md, line 240)

Wave A (FF-17, FF-18, FF-08 stage 1; DEC-118 to DEC-120) was built on 2026-12-01 as SPEC T41 to T48, one task per run on the owner's go of 2026-11-29, and its phone session, SPEC T49, began the same day; SPEC T50, the owner's fix of T47-CR-2 (DEC-120 (11)), was built and tested on the phone the same day.

### How to pick the next build: X-11 built and 2.10.2 installed (docs/future-features.md, line 240)

Outside that block, on the owner's word the same evening, X-11 was built as SPEC T51, and 2.10.2, with SPEC T50 and T51, was installed on the owner's phone.

### future-features.md: how the Sources are cited (second pass) (docs/future-features.md, line 10)

- **Sources** under each table point to the records. R- and S- ids come from REQUEST_AND_SUGGESTION.md ([HISTORY.md](HISTORY.md)); paths under `build/` are local session records, not in git. Line numbers are as of 2026-11-26 (commit 21d2e34, so `git show 21d2e34:<file>` shows the lines cited); in section 1, as of 2026-11-27 (commit 36b8980).

### future-features.md Sources under "1. Wanted by the owner (2026-11-27)" (second pass) (docs/future-features.md, line 28)

**Sources:** the owner's words of 2026-11-27 (#1 to #3; this session, no file). Grok's handover of 2026-11-26 (a code sketch with seven suggestions, deleted by the owner, not in git; idea source only). FF-19: `docs/decisions.md:132` (DEC-32), `:135` (DEC-35), `:148-149` (DEC-50, DEC-51), `:164` (DEC-113), `:170-178` (DEC-60 to DEC-68), `:181-184` (DEC-71 to DEC-74), `:201-204` (DEC-83 to DEC-86), `:212-213` (DEC-95, DEC-97); `stakeholder-notepad-spec.md:329-334` (§11 Settings Controls); `docs/security.md:44` (§ 2), `:498` (§ 4), `:690` (§ 5.3), `:700` (§ 5.4), `:726` (§ 5.6), `:764` (§ 6.2), `:857` (§ 6.5), `:923` (§ 7.3, six AuthPurposes), `:1096` (§ 8), `:1208` (§ 9.4), `:1257` (§ 11), `:1299` (§ 12); `docs/architecture.md:371-389` (window policy); `docs/data-layer.md:148` (Restore checks), `:647` (Schema evolution); `docs/db-lifecycle.md:502` (Exclusive mode), `:1119` (Origins and target key), `:1183` (Restore validation), `:1253` (Key changes); `docs/ui.md:116` (§ 2.4), `:936` (§ 8.1), `:1021` (§ 8.7), `:1072` (§ 8.8), `:1112` (§ 8.9), `:1124` (§ 8.10), `:1387` (§ 9.3), `:1590` (§ 10.3); `docs/testing.md:207` (L-10), `:610` (M-20); developer.android.com "Copy and paste" and "Secure clipboard handling", androidx.biometric `setAllowedAuthenticators`, AOSP ClipboardService (clearing needs no focus, reading does). FF-08: `REQUEST_AND_SUGGESTION.md:38-39` (median 48 characters, 7 of 56 notes on several lines), `:146-171` (R-5's template files); `docs/decisions.md:45` (Q25), `:121` (DEC-21), `:124` (DEC-24), `:129` (DEC-29), `:137-139` (DEC-37 to DEC-39), `:140` (DEC-104), `:153` (DEC-55), `:155` (DEC-57), `:164` (DEC-113), `:177` (DEC-67), `:181` (DEC-71), `:192` (DEC-102); `docs/ui.md:109-114` (§ 2.3), `:274-317` (§ 3.7), `:663-670` (§ 6.3), `:698-733` (§ 6.7, § 6.8), `:777` (§ 6.14), `:1684-1692` (§ 11), `:2174` (§ 12.2); `docs/architecture.md:485`, `:491` (keys hold no text); `docs/security.md:70` (§ 2); `docs/data-layer.md:233-271` (§ Note save), `:647-660` (§ Schema evolution); `docs/testing.md:135-138` (I-34 to I-37), `:207` (L-10); `stakeholder-notepad-spec.md:55-68` (§3), `:108` (§4); `app/src/main/java/com/doro/organizer/ui/editor/EditorDraft.kt:127-134` and `EditorViewModel.kt:126` (a new draft starts from empty text); Material 3 1.4.0: `FloatingActionButton` has no long-press parameter. FF-20: FF-06's row (in the new-ideas section, now section 4, until 2026-11-27); `docs/decisions.md:35` (Q15), `:43` (Q23), `:106` (DEC-10), `:123-124` (DEC-23, DEC-24), `:127-129` (DEC-27 to DEC-29), `:132` (DEC-32), `:137` (DEC-37), `:141-142` (DEC-106, DEC-111), `:153` (DEC-55), `:159` (DEC-100), `:177` (DEC-67), `:180` (DEC-70), `:192` (DEC-102); `docs/data-layer.md:135` (INV-2), `:403-449` (pickers' count query; at most 900 ids per statement at `:448`), `:510-533` (§ Search), `:618-645` (§ Size and performance); `docs/ui.md:158` (§ 3.1), `:205-213` (§ 3.3), `:215-230` (§ 3.4; chips in selection mode at `:230`), `:652-659` (§ 6.2), `:704-733` (§ 6.8), `:843` (picker name search), `:2235-2249` (§ 12.6); `docs/architecture.md:217` (`model` imports), `:491` (keys hold no text); `docs/security.md:1204` (banned dependencies); `docs/testing.md:352` (seed), `:386` (P-1), `:393` (P-8); `stakeholder-notepad-spec.md:62-68` (§3 icon menu), `:181-186` (§8 Search); `REQUEST_AND_SUGGESTION.md:28-42` (usage figures); ML Kit: Google's Maven POM of `com.google.mlkit:common` 18.11.0, which depends on `play-services-base`, `-basement`, `-tasks` and `firebase-components`. FF-21: `docs/decisions.md:85` (erratum "§2 All timeline"), `:106` (DEC-10), `:112` (DEC-103), `:120-121` (DEC-20, DEC-21), `:123` (DEC-23), `:126` (DEC-26), `:128` (DEC-28), `:136` (DEC-36), `:148-149` (DEC-50, DEC-51), `:151` (DEC-53), `:153` (DEC-55), `:162` (DEC-110), `:164` (DEC-113), `:177` (DEC-67), `:192` (DEC-102); `docs/data-layer.md:81`, `:92` (link indexes), `:205-221` (updated_at matrix), `:393-400` (`observeMarkedDays`), `:607` (holders of a possibly stale id), `:625-635` (query plans); `docs/architecture.md:1021-1026` (AppTime), `:1059` (Overdue in ViewModels), `:1072-1089` (budgets); `docs/testing.md:386` (P-1), `:393` (P-8); `docs/ui.md:461` (the ⋮ menu), `:513` (first day of the week), `:2146-2158` (§ 11.14), `:2221-2249` (§ 12.4 to § 12.6); `REQUEST_AND_SUGGESTION.md:36`, `:241` (0 dated notes), `:352-355` (OQ-19, OQ-20); `dev/claude/HANDOFF.md:53` (real notes since 2026-11-22). FF-22: S-4: `REQUEST_AND_SUGGESTION.md:208-210` (OQ-19 at `:352-353`), `dev/claude/HANDOFF.md:62`; `stakeholder-notepad-spec.md:35-36` (§2), `:64` (§3); `SPEC.md:82` (V42); `docs/decisions.md:35` (Q15), `:98` (DEC-02), `:106` (DEC-10), `:125` (DEC-25), `:128` (DEC-28), `:132` (DEC-32), `:141` (DEC-106), `:148-150` (DEC-50 to DEC-52), `:153` (DEC-55), `:159` (DEC-100), `:162` (DEC-110), `:164` (DEC-113), `:176-177` (DEC-66, DEC-67); `docs/ui.md:17` (§ 1), `:93` (§ 2.2), `:441-467` (§ 4.2), `:860-880` (§ 7.4), `:902-918` (§ 7.7), `:2159-2258` (§ 12), `:2293-2311` (§ 13.1), `:2372-2376` (§ 13.7); `docs/data-layer.md:403-449`, `:625-637`; `docs/architecture.md:481-500`, `:951-969`, `:1072-1089`; `docs/testing.md:140` (I-39), `:144` (I-43), `:167` (I-66), `:351-353` (seed), `:386-393` (P-1, P-8); the contrast ratios computed 2026-11-27 with the WCAG formula on material3 1.4.0's baseline colors.

### future-features.md Sources under "2. Deferred by the owner (planned later)" (second pass) (docs/future-features.md, line 169)

**Sources:** R-5: owner note 56; `REQUEST_AND_SUGGESTION.md:65`, `:146-171`; `build/request-assessment/REQUEST_ASSESSMENT.md:215-243`, `:364-373`; `build/r-design/owner-answers-2026-11-24.md:11`, `:23`; `docs/decisions.md:45` (Q25). R-6: owner note 61 (not in REQUEST_AND_SUGGESTION.md); `REQUEST_ASSESSMENT.md:245-249`; `build/request-assessment/usage.md:97`; `owner-answers-2026-11-24.md:30`. S-1a: `REQUEST_AND_SUGGESTION.md:185-189` (OQ-1 at `:304-305`); `REQUEST_ASSESSMENT.md:118`, `:257`; `docs/decisions.md:42` (Q22), `:164`; `owner-answers-2026-11-24.md:21`, `:42`. S-1b: `REQUEST_AND_SUGGESTION.md:189-191` (OQ-5 at `:312-313`); `REQUEST_ASSESSMENT.md:257`, `:379`. S-1c: `REQUEST_AND_SUGGESTION.md:97`, `:181-183` (OQ-3 at `:308-309`); `REQUEST_ASSESSMENT.md:153-154`, `:257`; `docs/decisions.md:42`, `:164`. S-1d: `REQUEST_AND_SUGGESTION.md:193` (OQ-4 at `:310-311`); `REQUEST_ASSESSMENT.md:257`, `:290`, `:378`; `docs/decisions.md:44` (Q24), `:164`; `owner-answers-2026-11-24.md:22`. S-2: `REQUEST_AND_SUGGESTION.md:195-202` (OQ-18 at `:350-351`); `REQUEST_ASSESSMENT.md:95`, `:258`, `:380`. S-3: `REQUEST_AND_SUGGESTION.md:204-206`; `REQUEST_ASSESSMENT.md:259`, `:308`, `:382`. S-5a: `REQUEST_AND_SUGGESTION.md:212-219`; `REQUEST_ASSESSMENT.md:261`, `:374-376`, `:438`. S-5b: `REQUEST_AND_SUGGESTION.md:214-219` (OQ-21 and OQ-22 at `:356-359`); `REQUEST_ASSESSMENT.md:261`, `:306-307`, `:374-376`. S-6: `REQUEST_AND_SUGGESTION.md:221-223`; `REQUEST_ASSESSMENT.md:262`, `:300`, `:381`. S-7: `REQUEST_AND_SUGGESTION.md:225-231` (OQ-12 to OQ-17 at `:335-346`); `REQUEST_ASSESSMENT.md:225-226`, `:263`, `:301-302`. S-11: `REQUEST_AND_SUGGESTION.md:247-249`; `REQUEST_ASSESSMENT.md:267`, `:313`, `:377`. The S-code deferral: `owner-answers-2026-11-24.md:12`, `:31`; `dev/claude/HANDOFF.md:61`.

### future-features.md Sources under "3. Small items listed for later (fixes and quality)" (second pass) (docs/future-features.md, line 187)

**Sources:** R-1-F1: `build/r-design/R-1.md:1328` (and `:722`); `build/r-design/OWNER-SUMMARY.md:63` (choice 6); `docs/testing.md:141` (I-40). R-4b-F-b2: `build/r-design/R-4b.md:708` (and `:65`, `:615`); `OWNER-SUMMARY.md:61` (choice 4). Both: `dev/claude/HANDOFF.md:66`. X-2: `docs/decisions.md:48` (Q28); `owner-answers-2026-11-24.md:66`; `build/r-design/R-3.md:898` (risk 3). X-6: `dev/claude/HANDOFF.md:56`; `docs/decisions.md:72` (sign-off item 14). X-7: `OWNER-SUMMARY.md:65` (choice 8); `owner-answers-2026-11-24.md:93`. X-8: `dev/claude/HANDOFF.md:47` (BL-9). X-9: `docs/decisions.md:103` (DEC-07). X-10: `dev/claude/HANDOFF.md:209-235` (§ 4.4, "try it, not yet verified here"). X-12: `build/x11-design/i80-oracle-strength.py` and `build/x11-design/i80-oracle-strength.txt` (the main session's run of 2026-12-01 at `aa55db5`); `docs/testing.md:181` (I-80); `app/src/test/java/com/doro/organizer/ui/theme/DoroIconArtTest.kt`.

### future-features.md Sources under "4. New ideas, not yet discussed with the owner" (second pass) (docs/future-features.md, line 212)

**Sources:** X-1: `REQUEST_ASSESSMENT.md:189`; `REQUEST_AND_SUGGESTION.md:119-120` (OQ-7 at `:319-320`); `docs/decisions.md:37` (Q17); `owner-answers-2026-11-24.md:37`; `docs/ui.md:135`. X-4: `REQUEST_AND_SUGGESTION.md:321-322` (OQ-8); `REQUEST_ASSESSMENT.md:387`, `:400`. SP-1: `stakeholder-notepad-spec.md:179`; `docs/ui.md:1359`. FF-01 to FF-15 (FF-08 moved to section 1 and FF-06 merged into FF-20 on 2026-11-27): new in this list, 2026-11-26; the usage figures (median 4 people and 2 projects per note, 0 dated notes) come from the request assessment's usage data under `build/request-assessment/`, and the code facts from the docs cited in each row.

### future-features.md Sources under "5. Dropped by the owner (kept for the record, not planned)" (second pass) (docs/future-features.md, line 236)

**Sources:** S-4: `REQUEST_AND_SUGGESTION.md:208-210` (OQ-19 at `:352-353`); `REQUEST_ASSESSMENT.md:260`, `:309`, `:383`; `build/r-design/OWNER-SUMMARY.md:99`. S-8: `REQUEST_AND_SUGGESTION.md:235-237`; `REQUEST_ASSESSMENT.md:264`, `:310`, `:385`. S-9a: `REQUEST_AND_SUGGESTION.md:239-241` (OQ-20 at `:354-355`); `REQUEST_ASSESSMENT.md:265`, `:384`. S-9b: `REQUEST_AND_SUGGESTION.md:241`; `REQUEST_ASSESSMENT.md:265`, `:311`. S-10: `REQUEST_AND_SUGGESTION.md:243-245`; `REQUEST_ASSESSMENT.md:266`, `:312`. The drop: `owner-answers-2026-11-24.md:12`, `:31`; `dev/claude/HANDOFF.md:61`. X-3: `REQUEST_AND_SUGGESTION.md:136` (OQ-10 at `:328-329`); `REQUEST_ASSESSMENT.md:209`, `:339-341`; `docs/decisions.md:40` (Q20); `owner-answers-2026-11-24.md:19`, `:40`; `build/r-design/R-4.md:354`. NG-1 to NG-8: `REQUEST_AND_SUGGESTION.md:253-262`; NG-1, NG-2: `stakeholder-notepad-spec.md:347`, `REQUEST_ASSESSMENT.md:96`; NG-3: spec `:336-346`; NG-4: spec `:345`; NG-5: `REQUEST_ASSESSMENT.md:268`; NG-6: spec `:160`; NG-7: spec `:186`, `:348`; NG-8: `REQUEST_ASSESSMENT.md:268`, `:315`. NG-9: `stakeholder-notepad-spec.md:336-340`.

## Moved 2026-12-02 from docs/ui.md

### ui.md section 3.9 item 4 scroll-anchoring device tests (docs/ui.md, line 344)

T22's device tests assert only the order the rows end in (`ToggleUiTest#check_movesTheRowToTheBottom_andUncheck_backToTheTop`, build/t22-full-2, build/t22-full-3). Since SPEC T28,

### ui.md section 3.10 saved-state budget (docs/ui.md, line 409)

T22: 814,712 bytes failed

### ui.md section 5.2 Associate action before T18 (docs/ui.md, line 583)

- Until the batch associate picker exists (`PickerKey`, SPEC T18) the bar has no Associate action; `NoteListViewModel.associate` already takes the picker's result.

### ui.md section 6.3 content field state (docs/ui.md, line 681)

`TextFieldState.Saver` was replaced in T22 because it also saves the undo history.

### ui.md section 6.14 saved-state budget outcome (T22) (docs/ui.md, line 815)

Outcome on the owner's phone (T22, DEC-57): with `TextFieldState.Saver` the activity state was 814,568 bytes (transaction 814,712) and `ON_STOP` crashed with `TransactionTooLargeException`, which raised the DEC-37 amendment; with `ContentStateSaver` it is 414,432 bytes (transaction 414,576, device run B, 2026-11-22).

### ui.md section 8.18 BatchConfirmDialog (docs/ui.md, line 1373)

so `BatchDeleteDialog` looks and acts as before

### ui.md section 9.1 Appearance rows build order (docs/ui.md, line 1483)

During the build the rows land in the order T42 (row 12), T43 (row 11), T46 (row 13); a row is always placed after Theme and before the rows that follow it here, so the order above holds at every step.

### ui.md section 13.6 window_background (docs/ui.md, line 2689)

this replaces the Verify at setup

### ui.md section 13.8 background pictures (FF-17) (docs/ui.md, line 2707)

FF-17, designed 2026-11-29 (DEC-118)

## Moved 2026-12-02 from docs/architecture.md

### architecture.md Stack and versions, Build row (docs/architecture.md, line 12)

Verified by the T1 build (2026-11-19)

### architecture.md Stack and versions, Database row (docs/architecture.md, line 21)

(T1 build, 2026-11-19)

### architecture.md Stack and versions, setup version check (docs/architecture.md, line 31)

Setup check, done: every DEC-02 version was re-checked against its release page (baseline 2026-11-18) and confirmed by the T1 build on 2026-11-19, which `libs.versions.toml` records as the check date.

### architecture.md AGP 9 build configuration, qa/benchmark Kotlin source dirs (docs/architecture.md, line 47)

(T1 build, 2026-11-19)

### architecture.md AGP 9 build configuration, Closed at setup (T1 build) (docs/architecture.md, line 95)

Closed at setup (T1 build, 2026-11-19, on the build machine):
- (c) Built-in Kotlin does **not** compile the `.kt` files of a directory added with `java.srcDir("src/release/java")` under AGP 9.5. The `qa` and `benchmark` source sets therefore use `kotlin.directories.add("src/release/java")` (testing.md § 9 sketch), and `src/release` holds only `.kt` files under `src/release/java`.
- Toolchain and SDK: Gradle 9.9.0 wrapper (sha256-pinned), JDK 21 running the build with Java 17 bytecode and `jvmTarget` 17, compileSdk through `release(37) { minorApiLevel = 2 }`, the explicit `androidx.sqlite:sqlite` 2.7.1 (DEC-01, DEC-02); lint disables no check (until 2026-11-25 this line and DEC-01 said that `OldTargetApi` was disabled, which no build ever did; BL-9, 2026-11-24).
- Native libraries, 16 KB alignment and log stripping: see [ABI and 16 KB pages](../../docs/architecture.md#abi-and-16-kb-pages) and [security.md § 10](../../docs/security.md#10-logging-and-leak-hygiene-dec-70) (R8 accepts `-maximumremovedandroidloglevel 7`; the release `SqlcipherLogging` silences the Java logger through `net.zetetic.database.Logger` and `NoopTarget`).

### architecture.md ABI and 16 KB pages, T1 release APK native libraries (docs/architecture.md, line 102)

Verified at setup (T1 release APK, 2026-11-19): the APK holds only `libsqlcipher.so` and `libandroidx.graphics.path.so` (through Compose), and every `LOAD` segment of both is aligned to `0x4000`. `libdatastore_shared_counter.so`, expected through DataStore (DEC-09), is not in the T1 APK; it was reviewed in advance and is already on the reviewed list, so when DataStore arrives it passes if its `LOAD` segments are aligned.

### architecture.md ABI and 16 KB pages, libsqlcipher sizes (docs/architecture.md, line 106)

Measured in the T1 release APK (2026-11-19)

### architecture.md Dependency injection, UiGraph arrival (T15) (docs/architecture.md, line 420)

They arrive with `DoroRoot` (SPEC T15); until then `MainActivity` composes an empty `Surface` inside `DoroTheme`.

### architecture.md Keys and stacks, T22 device checks of (a), (b), (e) (docs/architecture.md, line 532)

(a) Verified at setup (SPEC T22, 2026-11-22, Poco F7, b7cdacd): with no `SavedStateConfiguration` in the app, stacks holding `TabKey`, `EditorKey` and `PickerKey(…, PickerPurpose.BatchAssociate(selectionSaved = true), …)` came back after an activity recreation and after a simulated process death (activity stopped, its ViewModelStore cleared, recreated from its saved state) (`BatchUiTest#theAssociatePicker_restoredWithItsSavedSelection_staysOpen`, `EditorReopenTest#afterASavedStateRoundTrip_theEditorKeepsItsDraft_andTheNextOpeningIsFresh`, build/t22-full-2). The Bundle was not parcelled across a real process death, and `SettingsKey` and the other `PickerPurpose` cases were not restored on the device (M-10 closes both). (b) Verified at setup (SPEC T22, 2026-11-22, Poco F7, b7cdacd): with the decorator order above, `createSavedStateHandle()` in NavEntry-scoped ViewModels survives a simulated process death. The rebuilt `EntityPickerViewModel` finds `KEY_OPENED` and closes over an unsaved selection, and the rebuilt `NoteListViewModel` restores its saved `selection` (`BatchUiTest#theAssociatePicker_restoredWithoutItsSelection_closes_andLinksNothing`, `BatchUiTest#theAssociatePicker_restoredWithItsSavedSelection_staysOpen`, build/t22-full-2); the saved Bundle stayed in-process. (e) Partly verified at setup (SPEC T22, 2026-11-22, Poco F7): with a Back key event that the test injects (`KEYCODE_BACK`), the enabled `BackHandler`s of the list entry consumed Back before `NavDisplay` popped. Back ended selection mode before the search, then closed the search, and on the Date and Orphan perspectives it closed the search while the tab stayed selected, where `NavDisplay`'s Back would have switched to All (`BatchUiTest#back_endsSelectionModeBeforeTheSearch_andTheSearchReturnsWithoutFocus`, `NavigationTest#theSearchAction_isOnEveryPerspective`, build/t22-full-2, build/t22-full-3).

### architecture.md AppLockController and BiometricGateway: slot cipher Verify at setup (T22 run) (docs/architecture.md, line 829)

Verified at setup (SPEC T22, 2026-11-21, Poco F7, operator at the sensor): a slot cipher that a real BiometricPrompt authorized stayed usable for E2's `doFinal` on `dispatchers.io`. A `PASSWORD`-mode cold start reached Ready through the slot without the password screen or a PBKDF2 derivation, and an authorized arm cipher wrapped the DEK. Without a prompt, the same `doFinal` was refused by the Keystore (logcat: `KeyVault: biometric unwrap failed: IllegalBlockSizeException`) as a kept slot failure (`BiometricSlotDeviceTest#coldStart_inPasswordMode_opensThroughTheSlot_withATouch`, `#enableLock_withATouch_commitsASlotOnItsOwnAuthBoundKey`, `#doFinal_outsideAnAuthenticatedPrompt_isRefused_asAKeptSlotFailure`, build/t22-realbio).

### architecture.md Performance budgets, levers (DEC-106 measurement) (docs/architecture.md, line 1200)

T22, alternated with the previous code in one session: P-1 All p90 71–77 ms in five of six runs against 90–100 ms

### architecture.md Performance budgets, levers (observeRows measurement) (docs/architecture.md, line 1200)

 has no budget and measured 98–106 ms p90 against 128–131 ms, DEC-106 (c))

### Test-only Gradle configuration: Orchestrator and clearPackageData from T3 (second pass) (docs/architecture.md, line 48)

(from T3)

### Test-only Gradle configuration: DoroTestRunner from T3 (second pass) (docs/architecture.md, line 48)

from T3

## Moved 2026-12-02 from docs/security.md

### security.md 3.1 KEK reuse verification (T22 date) (docs/security.md, line 100)

SPEC T22, 2026-11-22, Poco F7

### security.md 3.1 KEK reuse verification (evidence folder) (docs/security.md, line 100)

build/t22-kek-1/-2

### security.md 3.1 KEK reuse verification (after-commit sweep evidence folder) (docs/security.md, line 100)

build/t22-full-2

### security.md 3.2 StrongBox KEK verification (T22 date) (docs/security.md, line 124)

SPEC T22, 2026-11-22, Poco F7

### security.md 3.2 StrongBox KEK verification (evidence folder) (docs/security.md, line 124)

build/t22-full-2

### security.md 3.4 SQLCipher pragma verification (T22 date) (docs/security.md, line 189)

SPEC T22, 2026-11-22, Poco F7

### security.md 3.4 SQLCipher pragma verification (evidence folder) (docs/security.md, line 189)

build/t22-full-2

### security.md 3.5 AtomicFile stale .new verification (T22 date) (docs/security.md, line 234)

SPEC T22, 2026-11-22, Poco F7

### security.md 3.5 AtomicFile stale .new verification (evidence folder) (docs/security.md, line 234)

build/t22-probes-1/-2

### security.md 3.7.1 slot key verification (a) (T22 date) (docs/security.md, line 398)

SPEC T22, 2026-11-21, Poco F7, API 36

### security.md 3.7.1 slot key verification (a) (run count and evidence folder) (docs/security.md, line 398)

3/3, build/t22-realbio

### security.md 3.7.3 step 2 cryptoObject identity verification (T22 date) (docs/security.md, line 445)

SPEC T22, 2026-11-21, Poco F7, API 36

### security.md 3.7.3 step 2 cryptoObject identity verification (evidence folder) (docs/security.md, line 445)

build/t22-realbio

### security.md 3.7.3 step 3 per-use Cipher.init verification (T22 date) (docs/security.md, line 452)

SPEC T22, 2026-11-21, Poco F7, API 36

### security.md 3.7.3 step 3 per-use Cipher.init verification (evidence folder) (docs/security.md, line 452)

build/t22-realbio

### security.md 3.7.3 updateAAD after the prompt verification (T22 date) (docs/security.md, line 457)

SPEC T22, 2026-11-21, Poco F7, API 36

### security.md 3.7.3 updateAAD after the prompt verification (evidence folder) (docs/security.md, line 457)

build/t22-realbio

### security.md section 8 content capture test (docs/security.md, line 1115)

added at the T22 close-out

### security.md section 8 content capture T22 runs (docs/security.md, line 1115)

The test was skipped at its assumption in every run, after its window checks had passed, and its `DoroSetupProbe` line read `no ContentCaptureManager, FLAG_SECURE=false` each time: without the opt-out (the `setContentCaptureEnabled(false)` call commented out, build/t22-cc-red; the class's other five tests passed) and with it (build/t22-cc-1 and build/t22-cc-2, each running `WindowSecurityTest`, `CandidatePragmasTest` and `SharedBackupDisplayNameTest`: 10 tests, 9 passed and this one skipped). After the review made the test wait, bounded, for the session's answer before it reads the manager, build/t22-cc-3 (`WindowSecurityTest`: 6 tests, 5 passed and this one skipped) showed the same.

### security.md section 10 T2 release-logs finding (docs/security.md, line 1266)

With only that rule, the `release-logs` gate ([testing.md § 9](../../docs/testing.md#9-ci-pipeline), `:app:checkReleaseLogs`) found 28 `Log.v`/`d`/`i`/`w`/`e`/`wtf` calls left in the release dex, in AndroidX core and Compose classes, Kotlin's `TypeIntrinsics` and SQLCipher's `LogcatTarget` and `CloseGuard`.

### security.md section 10 former testing.md open check (docs/security.md, line 1266)

This also answers testing.md's former open check whether the level rule removes `Log.wtf` and `Log.println`: the gate now proves the combined effect on every build instead.

### security.md section 10 T22 qa release-smoke logcat (docs/security.md, line 1267)

 in T23. The `qa` release-smoke logcat, build/t22-smoke3, shows `libsqlcipher.so` loaded and no SQLCipher or SQLiteLog line from the app's processes, but its flows open only a Plain database).

### security.md section 11 T22 evidence folder (docs/security.md, line 1296)

build/t22-full-2

### security.md section 8 content capture, not observable record (T22 date) (second pass) (docs/security.md, line 1115)

SPEC T22, 2026-11-22, Poco F7, API 36

### security.md section 10 permission allowlist verification (T2 build date) (second pass) (docs/security.md, line 1221)

T2 build, 2026-11-19

### security.md section 10 R8 level rule verification (T1 build date) (second pass) (docs/security.md, line 1265)

T1 build, 2026-11-19

### security.md section 10 negative R8 result (T2 build date) (second pass) (docs/security.md, line 1266)

T2 build, 2026-11-19

### security.md section 10 native SQLCipher log observation (T22 date) (second pass) (docs/security.md, line 1267)

T22, 2026-11-19

### security.md section 10 M-27 not run at T22 (second pass) (docs/security.md, line 1267)

not run at T22

## Moved 2026-12-02 from docs/db-lifecycle.md

### db-lifecycle.md Generation commit, syncFile device confirmation (docs/db-lifecycle.md, line 166)

both confirmed on the Poco F7 (API 36) on 2026-11-25: the probe recorded a `SyncFailedException` without a cause for a closed descriptor and for a pipe, and the two failure cases of `SyncFileTest` fail when `syncFile` is made to call `FileDescriptor.sync()`

### db-lifecycle.md Generation commit, AtomicFile verify at setup (docs/db-lifecycle.md, line 168)

2026-11-22, build/t22-full-2

### db-lifecycle.md Generation commit, AtomicFile stale .new (docs/db-lifecycle.md, line 168)

2026-11-22

### db-lifecycle.md Generation commit, AtomicFile stale .new evidence (docs/db-lifecycle.md, line 168)

build/t22-probes-1/-2

### db-lifecycle.md Generation commit, finishWrite StrictMode probe (docs/db-lifecycle.md, line 168)

build/t22-probes-1/-2

### db-lifecycle.md Generation commit, finishWrite test skip runs (docs/db-lifecycle.md, line 168)

build/t22-probes-3, and again in build/t22-closefix-1a/-2a

### db-lifecycle.md Generation commit, directory fsync verify at setup (docs/db-lifecycle.md, line 169)

2026-11-22

### db-lifecycle.md Generation commit, directory fsync evidence (docs/db-lifecycle.md, line 169)

build/t22-probes-1/-2

### db-lifecycle.md Open sequence, android_metadata control (docs/db-lifecycle.md, line 443)

2026-11-22

### db-lifecycle.md Open sequence, android_metadata control evidence (docs/db-lifecycle.md, line 443)

build/t22-probes-1/-2

### db-lifecycle.md Open sequence, sqlcipher verify at setup (2)(4)(5) (docs/db-lifecycle.md, line 446)

2026-11-19

### db-lifecycle.md Open sequence, sqlcipher verify at setup (1)(3)(5) (docs/db-lifecycle.md, line 446)

2026-11-22

### db-lifecycle.md Open sequence, journal mode evidence (docs/db-lifecycle.md, line 446)

build/t22-probes-1/-2

### db-lifecycle.md Open sequence, postKey evidence (docs/db-lifecycle.md, line 446)

build/t22-probes-1/-2

### db-lifecycle.md Open sequence, android_metadata evidence (docs/db-lifecycle.md, line 446)

build/t22-probes-1/-2

### db-lifecycle.md Room builder, identity check verify at setup (docs/db-lifecycle.md, line 467)

2026-11-22

### db-lifecycle.md Room builder, identity check evidence (docs/db-lifecycle.md, line 467)

build/t22-full-2

### db-lifecycle.md Room builder, temporary instance verify at setup (docs/db-lifecycle.md, line 467)

2026-11-22

### db-lifecycle.md Room builder, temporary journal evidence (docs/db-lifecycle.md, line 467)

build/t22-probes-1/-2

### db-lifecycle.md Room builder, single connection evidence (docs/db-lifecycle.md, line 467)

build/t22-probes-1/-2

### db-lifecycle.md Room builder, createEmptyDatabase android_metadata evidence (docs/db-lifecycle.md, line 467)

build/t22-probes-1/-2

### db-lifecycle.md Exclusive mode step 4, Room close() probe measurements (docs/db-lifecycle.md, line 512)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): with a cancelled query's statement still running in SQLite on Room's reader connection, `close()` returned 2 to 5 ms after it began while the statement ran on for 1.8 to 2.4 s, and the `-wal` was still present when `close()` returned (build/t22-probes-1/-2, where the probe ran under its earlier method names `…_returnsOnlyAfterTheStatementEnded` and `…_leavesNoWal`).

### db-lifecycle.md Exclusive mode step 4, closefix runs (docs/db-lifecycle.md, line 512)

In the six scenes of build/t22-closefix-1a/-2a (SPEC T22, 2026-11-22, Poco F7), all three tests passed: `close()` returned 1 to 3 ms after it began while the statement ran on for 2.1 to 2.4 s, the `-wal` was present when `close()` returned, and it was seen gone 2 to 3 ms after the abandoned statement had ended. `DatabaseHolderTest`'s two running-statement tests passed in the same runs; with the T9 `close()` put back, the close test's flow ended 2 ms after its statement, and `close()` had returned 734 ms before the statement ended (build/t22-closefix-red).

### db-lifecycle.md Exclusive mode step 4, statement completes evidence (docs/db-lifecycle.md, line 512)

build/t22-probes-1/-2/-3

### db-lifecycle.md Close, T22 found the missing flow drain (docs/db-lifecycle.md, line 534)

T22 found step 3 missing in the holder built in T9, whose `close()` drained only the `withDb` calls, and added it (DEC-107): `DatabaseHolderTest#close_waitsForAFlowThatEndsItsCancellationLate_andZeroesTheKeyAfterIt`, `DatabaseHolderTest#close_flowThatIgnoresCancellation_isAbandonedAfterTheDrainTimeout` (which also checks that Room is closed after the timeout) and `DatabaseHolderTest#close_aFlowWhoseStatementIsRunningInSqlite_drainsOnlyAfterTheStatementReturns_andLeavesNoWal` fail without it (build/t22-closefix-red, T22, 2026-11-22, Poco F7: with the T9 `close()` put back, these 3 of the class's 24 tests failed) and pass with it (build/t22-closefix-1a and -2a; [testing.md](../../docs/testing.md) L-17 records the two passes over the other classes that reach `close()`).

### db-lifecycle.md Maintenance connection, T22 setup verification of the export target journal mode (docs/db-lifecycle.md, line 940)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): `PRAGMA target.journal_mode` reports `delete` on the attached target, right after the `ATTACH` and after `sqlcipher_export('target')`, and the production `exportTo` leaves no `-journal` and no `-wal` next to the target, after it returns and after the connection closes, for each pair of live key and target key of a production export (`ExportTargetJournalModeTest#attachedTarget_reportsJournalModeDelete`, `ExportTargetJournalModeTest#productionExport_leavesNoTargetJournal`, build/t22-probes-1/-2).

### db-lifecycle.md For sharing, T22 setup verification of the shared backup display name (docs/db-lifecycle.md, line 1105)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): a `ContentResolver.query` on the Uri that `backupForShare` returns, with the default projection and with `DISPLAY_NAME` and `SIZE`, gives one row whose `DISPLAY_NAME` is the dated backup name, not the random on-disk name; the query ran in the app's own process, without the receiver's Uri grant (`SharedBackupDisplayNameTest#aReceiverQueryWithTheDefaultProjection_seesTheDatedDisplayName`, `SharedBackupDisplayNameTest#aReceiverQueryForDisplayNameAndSize_seesTheDatedDisplayName`, build/t22-probes-1/-2).

### db-lifecycle.md Restore step 3, T22 setup verification of descriptor close and CancellationSignal (docs/db-lifecycle.md, line 1159)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): closing the `ParcelFileDescriptor` of a pipe while a `read()` through `ParcelFileDescriptor.AutoCloseInputStream` is pending on it makes that `read()` return within 2 s, with the end of the stream or an `IOException`, never with data (`DescriptorCloseUnblocksReadTest#closingTheDescriptor_unblocksAReadPendingOnIt`, build/t22-probes-1/-2); `rawQuery` on a `QueryConnection` accepts the `CancellationSignal`: cancelled 500 ms into a statement calibrated to about 6 s, the statement stopped by throwing within 1 s of the cancel (`CancellationSignalStopsStatementTest#rawQuery_cancelledWhileItsStatementRuns_stopsPromptly`, build/t22-probes-1/-2).

### db-lifecycle.md Restore step 5, T22 setup verification of the candidate pragmas (docs/db-lifecycle.md, line 1164)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): on the connection `RestoreCandidates.open` returns, for a plaintext and a passphrase-keyed backup, `PRAGMA cell_size_check` reads 1 and `PRAGMA trusted_schema` reads 0, where a fresh connection to the same file that skips `openChecked` reads the defaults 0 and 1; setting the opposite values on the candidate connection reads back 0 and 1 (`CandidatePragmasTest#plaintextCandidate_readsCellSizeCheckOn_andTrustedSchemaOff`, `CandidatePragmasTest#encryptedCandidate_readsCellSizeCheckOn_andTrustedSchemaOff`, build/t22-probes-1/-2).

## Moved 2026-12-02 from docs/data-layer.md

### data-layer.md Entities, T22 onCreate verification (docs/data-layer.md, line 126)

- Verified at setup (SPEC T22, 2026-11-22, Poco F7): with `openHelperFactory`, Room 2.8.5 calls the `SupportSQLiteDatabase` overload of `Callback.onCreate`; a fresh database built by `buildRoom` reports `PRAGMA application_id` 0x444F524F (`SchemaTest#applicationId_isDoroOnCreate`, build/t22-full-2).

### data-layer.md Restore checks, version-1 list (docs/data-layer.md, line 176)

R-4's `preview` term and R-6 were added to the version-1 list itself, which the rule below forbids for a released version; it was allowed only because version 1 was still unreleased when its schema changed with them (DEC-14, DEC-106). Version 1 has been released since 2026-11-22 (`config/released-schema-versions.txt`), so its list is now frozen like that of any released version.

### data-layer.md Note save step 5, setup checks (docs/data-layer.md, line 262)

Checked at setup (2026-11-22, `room-compiler-2.8.5.jar`)

Verified at setup (SPEC T22, 2026-11-22, Poco F7): Room 2.8.5's

build/t22-p1-evidence/doro-p1fix/p1fix-fix-dev, which ran the second under its earlier name, with the suffix of the then open Q15

### data-layer.md Perspective query, build order (docs/data-layer.md, line 401)

 `observeRows` and `selectIds` exist since the batch code (Select all, the Orphan Flow of I-17); `observeMarkedDays` is added with the calendar (`MonthGrid`), its first caller, while the DAO query already exists.

### data-layer.md Reactivity, pre-DEC-106 design (docs/data-layer.md, line 601)

, and before DEC-106 the raw-row `distinctUntilChanged` after `observe` suppressed both

, as before DEC-106:

### data-layer.md Size and performance, T22 P-1 diagnosis (docs/data-layer.md, line 638)

- Measured (T22, Poco F7, `benchmark` build, 10,000-note seed; DEC-106 (c)). Before DEC-106 P-1 missed for All (p90 101.7–112.3 ms in the T22 sessions, 90.1–97.9 ms in others on the same commit) although the plan above was already the best one for the SQL. The time was per-row work: computing the preview read all 14 MB of `content` through overflow pages (about 18 ms), the two link subqueries with their JOIN to `persons`/`projects` and JSON building about 17 ms, the temp B-tree sort about 10 ms, and decoding the rows into Java strings about 30 ms. Levers that measured as no gain:
  1. A larger `PRAGMA cache_size`: the SQLCipher build has `DIRECT_OVERFLOW_READ`, so overflow pages bypass the page cache (64 MB: 71.4 ms against 70.3 ms median engine time).
  2. An expression index matching `CANONICAL_ORDER`: the plan uses it and drops the temp B-tree, but wall time did not improve, because reading rows in index order scatters the row and overflow reads; Room cannot declare it either (DEC-30).
  3. Per-perspective static queries (the former fallback step): they help only the filtered perspectives and do not cover All.
  4. JIT warm-up, the cursor window (one fill holds all 10,000 rows) and Flow against one-shot reads.

### data-layer.md Size and performance, DEC-106 measurements (docs/data-layer.md, line 643)

 Measured on the implementation, alternated with the code before it in one session (DEC-106 (c)): P-1 All p90 71.3–77.0 ms in five of six runs (one run failed at 115.0 ms with two stray slow runs) against 89.6–100.0 ms, common-term search 67.0–70.5 ms against 84.7–90.3 ms. The list screen's wait through `NoteRepository.observeRows`, which P-1 does not budget, fell from 127.8–130.9 ms p90 to 98.2–105.7 ms and is still over 100 ms in half the runs: mapping the rows after a fresh read takes 20–30 ms, while the combine and the dispatcher add nothing measurable. The diagnosis's prototype numbers (All 71.0 and 73.4 ms) are in DEC-106 (c).

### data-layer.md Schema evolution, version 1 before release (docs/data-layer.md, line 650)

Until version 1 was released (2026-11-22, `config/released-schema-versions.txt`), its exported JSON was regenerated with the entities during development (the app had no installed base whose files it would have to match)

### data-layer.md Schema evolution, DEC-106 change to version 1 (docs/data-layer.md, line 650)

 DEC-106 added `notes.preview` to version 1 this way (T22): a database file or backup made by an earlier build at version 1 fails Room's identity check and cannot be opened or restored, which was accepted only while version 1 was unreleased.

## Moved 2026-12-02 from README.md

### README status: installed versions 2.10.2, 2.10.0, 2.7.0 (README.md, line 7)

Version 2.10.2 has run with real notes on the owner's phone (Poco F7, Android 16) since the evening of 2026-12-01; it no longer keeps as a note a template's outline that undo brings back (T50) and gives the Doro app icon a wider crop (T51). 2.10.0, installed earlier that day, added wave A of the future features (T41 to T48; DEC-118 to DEC-120): background pictures before and after unlock, a choice of app icon (Default or Doro) and six built-in note templates. The version before it, 2.7.0 (2026-11-29), added the color themes Default, Ark and Doro (FF-16, DEC-117), two small fixes and a confirmation before removing the dates of selected notes (T32 to T34).

### README status: T50 and T51 built and tested on 2026-12-01 (README.md, line 7)

2026-12-01: T50 is the fix the owner chose for a finding of T47's review, and its phone tests passed the same evening; T51 is the wider Doro icon crop the owner asked for

### README status: T49 phone run of 2026-12-01 (1,473 tests, 14 red runs) (README.md, line 7)

Wave A's phone session, **T49**, began on 2026-12-01: its full phone test run (1,473 tests) failed four new tests, each on a fault in the test, not in the app, and once fixed they passed on the phone; its 14 owed red runs failed as expected.

### README status: date of the lock-screen check that missed by one pixel (README.md, line 7)

 on the evening of 2026-12-01) is still to do

### README status: full phone run and speed tests of 2026-11-28 (P-1) (README.md, line 7)

The full phone test run of 2026-11-28 passed (1,360 tests, 0 failures), and the speed-test run showed T35's build check running first. In those speed tests the list query (P-1) missed its budget until the phone was restarted, and then sat at the line; the analysis found no slowdown in the code, and the owner's speed sign-off waits for T23.

### README open tasks: T49 phone run and 2.10.0 install of 2026-12-01 (README.md, line 142)

its full phone test run and owed red runs were done on 2026-12-01, the four faulty tests the run found were fixed and pass, and 2.10.0 went on the phone that day

### README open tasks: date of the lock-screen check that missed by one pixel (README.md, line 142)

missed by one pixel on the evening of 2026-12-01 are still to do

### README open tasks: T23 automatic phone run of 2026-11-28 (README.md, line 142)

(its full automatic phone test run, with the tests of T32 to T40, passed on 2026-11-28; the manual checks

## Moved 2026-12-02: the whole file REQUEST_AND_SUGGESTION.md

#### Request and Suggestion Compilation

**Status:** working input for the next planning session — not a decision record, not a spec, not approved scope.
**Compiled:** 2026-11-22 (UTC), from `HEAD 2b9a95a` and the latest backup dated 2026-11-23 local (UTC+7).
**Owner:** SnakeEve
**Sources:**
- Five notes in `doro-organizer-backup-2026-11-23 (1).db`, all linked to the project `DoroOrganizer` and the person `Doro AI Dev`.
- Read-only code and design-doc review of this repository.

**Purpose:** collect the owner's requests and the reviewer's recommendations in one place, so that on Tuesday the assistant can finish the pending bug fix, then turn this into a decision-ready draft and a set of open questions for the owner.

**Precedence:** `docs/decisions.md` > `stakeholder-notepad-spec.md` > the other docs > `SPEC.md`. This document is input only. Every behaviour change needs a `DEC-nn` first; every new implementation task needs a SPEC row. Nothing here is approved until the owner says so.

**Privacy note:** only the five app-feedback notes are quoted below. No other note content, person names, project names, search text or passwords from the backup are reproduced here. The aggregate usage figures are counts only.

---

##### 1. Context

The v1 scope is complete on paper: notes, five perspectives, links, checklist, dates, search, backup/restore, encryption, fingerprint lock and release gates. The release app is in real use, and the database schema version 1 is released and frozen. Any new table or column needs `AppDatabase.VERSION` 2, a migration and a migration test.

The backup was a short first-use sample. It is useful as a signal of how the app is being used, not as a long-term usage study.

###### 1.1 Aggregate usage signals

| Signal | Latest backup | Interpretation |
|---|---:|---|
| Notes | 56 | small first-use sample |
| People / projects | 24 / 17 | both dimensions are actively used |
| Person links | 189 | 3.4 per note |
| Project links | 95 | 1.7 per note |
| Median people per note | 4 (range 1–6) | multi-person entry is the main friction |
| Median projects per note | 2 (range 1–3) | link sets repeat across notes |
| Notes with a person | 55 | one note is project-only |
| Orphans | 0 | orphan cleanup is not a current pain |
| Dated notes | 0 | calendar and reminders are unvalidated |
| Checked notes | 5 | checklist is secondary |
| Content length | median 48 chars, 8 words, max 154 | short notes |
| Multiline notes | 7 of 56 | mostly one-liners |
| Exact duplicate content | 0 | duplication should copy links, not text |
| Case-insensitive duplicate project names | 1 pair | entity hygiene matters |
| Non-ASCII / URLs / emails / money / tags / emoji | all ASCII; none of the others | rich text and attachments are not needed yet |

**Conclusion:** the observed workload is a *linking* workload, not a calendar or long-form writing workload. The highest-value near-term work is therefore:

1. making entities easier to manage and correct,
2. making repeated link entry faster,
3. making a note visible immediately after it is created,
4. eventually importing and exporting structured data.

The sample also shows that a full-text, rich-text or attachment feature is not justified by usage yet.

---

##### 2. Owner requests from the backup

These are the five notes, quoted verbatim, with the reviewer's reading and current-code status.

| ID | Backup note | Owner text | Type | Current code |
|---|---:|---|---|---|
| R-1 | 2 | "No menu to edit/delete People and project" | UX gap / feature | Delete exists only in the note editor's overflow; no edit or rename exists |
| R-2 | 3 | "When selecting people/project/date menu, there is no All selection to see all available People/Project" | UX gap / feature | `AnyEntity` exists only in the secondary-filter picker; the primary picker has no "All" |
| R-3 | 37 | "When adding new notes, it doesn't bump to most top" | Bug / UX | Sorting is correct; the list keeps its scroll position and has no scroll-to-top after a new note |
| R-4 | 55 | "When adding people from the perspective of known project, the names of people that involved in the very project is sorted on the top" | Feature / UX | Co-linked ordering exists only for secondary filters, not for the editor's Add-person picker |
| R-5 | 56 | "Import new data feature via csv or json" / "Download template menu for csv and json" | Feature (large) | No import or template path exists |

###### R-1 — Entity edit/delete menu

**Owner text:** "No menu to edit/delete People and project"

**What exists today:** deleting a person or project is possible from the note editor's overflow menu (`Delete person…` / `Delete project…`), and the delete-impact dialog already counts the affected notes and the notes that would become orphans. There is no rename or edit action anywhere. `EntityRepository` only observes and deletes (`app/src/main/java/com/doro/organizer/data/EntityRepository.kt:16`). The schema already has `persons.role`, `persons.notes`, `projects.description` and `projects.status`, but they are always NULL in v1 (`PersonEntity.kt:13`, `ProjectEntity.kt:13`, DEC-31).

**Why it matters:** the backup already contains one case-insensitive duplicate project name after a few hours. Today the only correction path is delete-and-recreate, which is a hard delete and can orphan notes. That is more destructive than the problem warrants.

**Recommendation:** treat this as an entity-lifecycle feature, not only a menu:
- an entity action sheet or directory entry with **Rename**, **Details**, **Delete**;
- reachable from the People/Projects title and from a picker row;
- existing delete-impact flow reused for Delete;
- zero-note entities reachable too.

**Scope:** no schema change for rename or for using the dormant columns. New repository update methods, validation, UI, tests. A merge-duplicates action is a later extension.

**Acceptance sketch:**
- Rename trims only through `model.TextWhitespace`, rejects blank, caps at 200 characters and allows duplicates (DEC-32).
- All open lists, chips, pickers and remembered selections reflect the new name without a restart.
- Rename does not change any note's `updated_at`.
- Details fields are capped, redacted in `toString()` and logs, and survive backup/restore.
- Delete still shows the impact dialog and remains a hard delete.
- Any typo fix no longer requires deleting the entity.

###### R-2 — “All” selection in the entity picker

**Owner text:** "When selecting people/project/date menu, there is no All selection to see all available People/Project"

**Interpretation:** the primary picker for Individual/Project (`PickerPurpose.PerspectivePrimary`) has no "Any/All" row. The secondary filter picker has one (`AnyEntity` in `PickerItems.kt`), but the primary picker only lists entities. The All tab is a note list, not a people/projects directory, so there is no single place that answers "show me all people" or "show me all projects" after a primary entity has been chosen.

**Recommendation:** add a browseable **People / Projects directory** and put an "All people" / "All projects" entry at the top of the primary picker. Tapping it opens the directory (or resets to the full picker, depending on the owner's answer). The All tab remains "all notes"; the directory is about entities, not notes.

**Scope:** mostly UI and read-only queries; no schema change. Needs a product decision because the current spec has no dedicated management screen.

**Acceptance sketch:**
- From the title picker, one tap reaches every person/project, including zero-note entities.
- Each row keeps the existing "N notes · added date" metadata.
- The directory is searchable and has the same name order as other pickers.
- Returning from the directory preserves the chosen primary or clearly resets it.

**Open point:** "All" could mean "all entities" or "all notes for all people/projects". Those are different screens. The owner should choose.

###### R-3 — New notes do not appear at the top

**Owner text:** "When adding new notes, it doesn't bump to most top"

**What the code does:** the canonical order is correct; a new note receives `updated_at = now` and sorts first among unchecked notes (`NoteSql.kt:33`). The likely causes are:
1. The list keeps `rememberLazyListState()` and only scrolls to top when the current tab is tapped again (`NoteListScreen.kt:123`, `ReselectEffect`). If the owner was scrolled down, the new note is above the viewport, not missing.
2. If the list has a secondary person/project filter, a new note is prefilled only from the perspective's primary, never from secondary filters (DEC-38, `ListDestinations.kt`). Such a note may not match the active filter at all.

**Recommendation:**
- Return a "new note saved" result from the editor and scroll the list to the top for *new* notes.
- Do **not** jump on ordinary edits; preserving scroll there is better.
- If the new note is hidden by active filters, show a short message with a "Show" action that clears the conflicting filters, or explain why it is not visible.
- Reproduce both cases on the phone before choosing the final fix: scrolled list and filtered All.

**Scope:** small UI/navigation change plus tests. No schema change.

**Acceptance sketch:**
- Create a note from a scrolled list in any perspective; after save, the new note is visible at the top.
- Create a note under a secondary filter; the app either shows it and explains the filter, or offers a one-tap way to see it.
- Editing an existing note does not forcibly scroll the list.

###### R-4 — Prioritize people already involved in the project

**Owner text:** "When adding people from the perspective of known project, the names of people that involved in the very project is sorted on the top"

**What exists today:** co-linked ordering is implemented for the *filter chip* picker: `SecondaryFilter` carries `coLinkedTo`, and the picker puts co-linked entities first (DEC-28). The editor's Add-person picker uses `EditorLinks(selectedIds)` and has no `coLinkedTo`; therefore it does not prioritize project members (`PickerPurpose.kt`).

**Recommendation:** pass the draft's project id (or the union of its projects) to `EditorLinks` as `coLinkedTo`, extend `EntityPickerViewModel` and `PickerItems` to use it, and reuse the existing "People on this project's notes" section. Apply the symmetric rule when adding projects from a person's perspective if the owner wants it.

**Scope:** small/medium. No schema change. Needs a rule for multiple projects and for a note that has both people and projects already.

**Acceptance sketch:**
- A note created from a project perspective opens Add person with that project's people first.
- People outside the project remain reachable in the second section; nothing is hidden.
- Within each section, the existing `Collator` order applies.
- The behaviour is covered by a UI test and a picker-order unit test.

###### R-5 — CSV/JSON import and templates

**Owner text:** "Import new data feature via csv or json" / "Download template menu for csv and json"

**What exists today:** no import path. Settings has backup, restore, share-backup, encryption, password, biometric, screenshot, encrypted-backup and About. The backup is a whole-database file for restore, not a data-entry format.

**Recommendation:** treat this as a separate, larger feature:
- **JSON first**, CSV second. JSON can represent structured links; CSV needs an explicit encoding for people/projects and careful RFC 4180 handling.
- **Append-only** by default. "Replace all" is already Restore's job; import should not silently delete.
- Preview before writing: N notes, P people, R projects, orphan notes, invalid rows.
- One transaction through `AppDatabase.transaction`; all-or-nothing.
- Enforce existing limits: 200,000 characters, 100,000 lines, 200-character names, date range 1900-01-01 to 2100-12-31, `TextWhitespace` rules, checked/checked_at consistency.
- Do not import database IDs; refer to entities by name and define the matching rule.
- Report invalid rows by row number only; never log field content.
- Generate a template through SAF with no user data in it.
- Consider an export counterpart using the same format, so the feature round-trips.

**Scope:** large. No schema change, but a new file parser, a validation layer, a preview UI, a transactional writer, tests and docs. This needs its own DEC and SPEC task.

**Acceptance sketch:**
- A valid JSON file creates notes, new people/projects and links in one transaction.
- An invalid file produces no partial writes and names only the row numbers that failed.
- Imported content obeys the same caps and whitespace rules as typed content.
- The template downloads and opens without exposing any existing notes.
- The feature has no network access and works with encryption on.
- A backup is offered or required before a large import.

---

##### 3. Recommended features

These are suggestions from the code and usage review. They are not all owner requests, and none is approved. Priority is relative, not a schedule.

###### Near-term, no schema change

###### S-1 — Entity directory and lifecycle (covers R-1 and R-2)

Rename, details, delete and an "All" directory in one coherent feature. This is the highest-leverage near-term change: it fixes typos without hard deletes, makes zero-note entities manageable and gives People/Projects a real home.

Dormant schema fields:
- `persons.role` (free text)
- `persons.notes` (free text; column `notes`)
- `projects.description` (free text)
- `projects.status` (define whether this is a free-text label or a small enum; do not leave it ambiguous)

If status becomes "Active/Archived", hide archived entities from ordinary pickers and show them in the directory. That is a product decision, not a schema change.

Later extension: **merge duplicate entities**. Move all links to a target, delete the source in one transaction, show the impact, keep hard-delete semantics. Only if the owner actually creates duplicates.

###### S-2 — Reuse link sets

The median note has 4 people and 2 projects, while note content is unique. Add:
- "Copy people/projects from another note"
- "New note with the same links"
- optionally "Duplicate note" for full copies

This attacks the real data-entry cost without duplicating text. No schema change. Needs decisions: does copying links bump `updated_at`; does a duplicated note start unchecked; is the date copied?

###### S-3 — Batch unlink

Batch mode can add associations, set dates and delete, but cannot remove a person/project from several notes. Add "Remove person/project…" with the existing impact wording, one transaction and an `updated_at` rule. This is the natural counterpart to batch associate. No schema change; destructive, so it needs confirmation and orphan-impact counts.

###### S-4 — People × Projects matrix

A read-only grid of people against projects with note counts. Tapping a cell opens the notes already filtered by that person and project. It fits the analyst/team-lead use case and needs no schema change. Put it behind Settings or an overflow action rather than adding a sixth tab, so the five-perspective model stays intact.

###### S-5 — Share/export a note or dossier

Backups are for restore; they are not readable handoff material. Add:
- "Share note as text" (plain text or Markdown)
- "Export notes for this person/project"
- optionally CSV/JSON export, sharing the import format

Use SAF or the share sheet; warn that the exported file is no longer protected by the app; keep content out of logs. No schema change.

###### S-6 — Recent and contextual entity suggestions

With 24 people and 17 projects, the fixed alphabetical picker already requires search. Add a "Recent" section based on the latest linked note, and/or suggestions derived from co-occurrence. This is an exception to the current picker order (DEC-32), so it needs a decision. R-4 is the first, narrow version of this idea and should be implemented first.

###### S-7 — Import/export formats (covers R-5)

See R-5. Split implementation:
1. JSON model + parser + template + append-only import.
2. CSV parser (RFC 4180, quoted fields, CRLF, BOM) + template.
3. Export using the same model.
4. Optional round-trip tests and a "backup before import" offer.

###### Conditional or later

###### S-8 — Teams / saved groups of people

A saved set ("my team") would collapse repeated 4–6 person selection into one tap. High potential value, but it needs a new table, `VERSION 2`, a migration and tests. Do not pay that cost until the owner confirms recurring groups.

###### S-9 — Date quick actions and reminders

The sample has zero dated notes. Before building notifications, confirm that dates are intended for deadlines. If yes, start with editor chips (Today / Tomorrow / Next week) and an overdue count/badge. Local notifications would add `POST_NOTIFICATIONS` and scheduling; still fully offline, but a new permission and manifest surface.

###### S-10 — Share-in and home-screen capture

Receiving text from another app or a quick-capture widget is attractive for an analyst. Both add exported components or new manifest surface and need a security review. Later.

###### S-11 — Backup hygiene

Possible small improvements: show the last backup time, prompt for an encrypted backup when the database is plaintext, and explain what a backup file contains. The latest backup is plaintext SQLite in Downloads; that is a deliberate setting, not a bug, but it is worth making the consequence visible. No schema change.

###### Explicit non-goals for now

Do not build these without a new owner decision:
- rich text or Markdown rendering;
- attachments;
- cloud sync, accounts or network anything;
- note history, undo, trash or soft delete (`V31`);
- manual sort or pinning (conflicts with the canonical order);
- batch check/uncheck (excluded by the stakeholder spec);
- full-text search / FTS (deferred by the spec);
- automatic backup (excluded by DEC-69).

---

##### 4. Mapping and suggested order

| Item | Owner request | Suggested feature | Size | Schema |
|---|---|---|---|---|
| R-3 | New note not at top | immediate bug/UX fix | S | none |
| R-4 | Project members first | first slice of S-6 | S–M | none |
| R-2 | No “All” selection | part of S-1 directory | M | none |
| R-1 | No edit/delete menu | S-1 entity lifecycle | M–L | none |
| R-5 | CSV/JSON import | S-7 | L | none |
| S-2 | — | reuse link sets | M | none |
| S-3 | — | batch unlink | M | none |
| S-5 | — | share/export | M | none |
| S-4 | — | people × projects matrix | M–L | none |
| S-8 | — | teams/groups | L | v2 |
| S-9 | — | date actions/reminders | M–L | none, new manifest surface |
| S-10 | — | share-in/widget | L | none, new components |
| S-11 | — | backup hygiene | S–M | none |

Suggested sequence after Tuesday's bug fix:

1. **Fix and verify the pending bug first.** Do not mix it with feature work.
2. **Draft the decisions and SPEC rows from this document.** Resolve the open questions with the owner before writing code.
3. **R-3** (new-note visibility) and **R-4** (project members first): small, immediate, low risk.
4. **S-1** including R-1 and R-2: entity lifecycle and directory.
5. **S-2** and **S-3**: link reuse and bulk unlink.
6. **S-5** and **S-4**: export and analyst overview.
7. **S-7 / R-5**: import, JSON first, as a separate project.
8. Conditional: S-8, S-9, S-10, S-11.

This order is a suggestion, not a commitment. The owner's priority wins.

---

##### 5. Open questions to resolve before implementation

These are candidate questions for the Tuesday drafting session. Each has a proposed default so the work can start even if the owner does not answer immediately. The owner may replace any default.

###### Entity lifecycle (R-1, R-2, S-1)

- **OQ-1:** Should entity editing be rename only, or rename plus `role` / `remarks` / `description` / `status`?  
  *Default:* rename plus details, with the fields as free text and strict caps.
- **OQ-2:** Where should entity actions live?  
  *Default:* title action sheet, picker-row action, and the existing editor overflow for delete.
- **OQ-3:** Does “All” mean an entity directory, or leaving the Individual/Project perspective?  
  *Default:* an entity directory; the All tab stays “all notes”.
- **OQ-4:** Should a merge-duplicates action be part of the first version?  
  *Default:* no; rename and delete first, merge only if duplicates keep appearing.
- **OQ-5:** Is `projects.status` a free-text label or a small set such as Active/Archived?  
  *Default:* start with a free-text label; add archive semantics only after an owner decision.

###### New-note visibility (R-3)

- **OQ-6:** After saving a new note, should the list always scroll to it?  
  *Default:* yes, for new notes only; edits keep the current position.
- **OQ-7:** If a secondary filter hides the new note, should the app clear the filter, offer a snackbar action, or do nothing?  
  *Default:* keep the filter and show a short “Not shown by the current filter — Show” action.
- **OQ-8:** Should a new note created in All inherit secondary filters as links?  
  *Default:* no, because DEC-38 says prefill only from the primary. Revisit only if the owner wants it.

###### Picker priority (R-4)

- **OQ-9:** When a note has several projects, which people are “involved”?  
  *Default:* the union of people linked to any of the note's projects, then the normal name order.
- **OQ-10:** Should the symmetric rule apply when adding projects from a person's perspective?  
  *Default:* yes.
- **OQ-11:** Should the priority section be a separate header or just a sort order?  
  *Default:* a separate “People on this project's notes” header, as the filter picker already does.

###### Import/export (R-5, S-7)

- **OQ-12:** JSON first or CSV first?  
  *Default:* JSON first; CSV next.
- **OQ-13:** Append-only, or also “replace all”?  
  *Default:* append-only; replacement remains Restore's job.
- **OQ-14:** Should an imported name reuse an existing person/project?  
  *Default:* exact case-insensitive match reuses it; otherwise create a new entity. If several entities match, show a choice or import as a new entity.
- **OQ-15:** Should imported `created_at` / `updated_at` / `checked_at` be honored?  
  *Default:* no; use import time and the current AppTime, so the canonical order and invariants stay simple. Historical timestamps would need their own validation and decision.
- **OQ-16:** Should export use the same format as import?  
  *Default:* yes, after import works.
- **OQ-17:** Which spreadsheet format does the owner actually use?  
  *Default:* CSV with one row per note and `;`-separated links; JSON for structured backups.

###### Other suggestions

- **OQ-18:** Should copying links or duplicating a note bump `updated_at`?  
  *Default:* the new note gets `now`; existing notes are untouched. A batch unlink bumps affected notes according to the DEC-21 matrix.
- **OQ-19:** Should the people × projects matrix be a screen behind Settings or an overflow action?  
  *Default:* an overflow action in People/Projects; no sixth tab.
- **OQ-20:** Are dates intended for real use?  
  *Default:* no reminders until the owner says dates matter.
- **OQ-21:** Is a share/export warning enough, or should every export be encrypted?  
  *Default:* warn when plaintext; offer encrypted export when the database is encrypted.
- **OQ-22:** Should imported/exported files be deleted automatically after use?  
  *Default:* follow the existing share-file sweep policy; do not leave copies longer than necessary.

---

##### 6. Implementation guardrails

These are not negotiable without a decision record:

- **Decision first.** Add or amend `DEC-nn` before implementing any user-visible behaviour change.
- **Schema v1 is frozen.** Near-term features must use existing tables and columns. Teams or any new table need version 2, a migration and a migration test.
- **Hard deletes only.** No undo, trash, history or soft delete. Destructive bulk actions need explicit confirmation and impact counts.
- **Canonical order.** Every note list uses the one `ORDER BY`; new ordering ideas need a decision. This includes any “recent” picker order, which is a separate concern from note order.
- **Transactions.** Multi-row writes run through `AppDatabase.transaction`.
- **No user data in logs or exceptions.** Import/export errors name row numbers, not field values. Entities and UI models keep redacted `toString()`.
- **No network.** No internet permission, no analytics, no cloud. Import/export is local file I/O.
- **All text in `strings.xml`.** New UI needs strings, content descriptions and 200% font checks.
- **Tests.** A bug fix ships with a test that fails without it. New SQLCipher paths need instrumented tests on the owner's phone. Pure parsers and formatters can use JVM tests.
- **No phone action without the owner.** Tuesday's bug fix and any device test runs follow `dev/claude/HANDOFF.md` § 4.

---

##### 7. Tuesday drafting checklist

1. Finish the pending bug fix and run the standard verification; do not start features before it is green.
2. Read this document with `docs/decisions.md` and `SPEC.md` §T open.
3. Classify every R item as bug, UX gap or feature; check whether the bug fix has already changed the answer (especially R-3).
4. Turn the confirmed owner answers into `DEC-nn` entries. Do not implement while a question is open; use the default above only to keep work unblocked.
5. Produce a decision-ready draft with:
   - one row per accepted request/suggestion,
   - the user-visible behaviour,
   - schema/migration impact,
   - affected docs and invariants,
   - test plan and device-test needs.
6. Add SPEC tasks only for approved work; keep the source-of-truth precedence.
7. Re-read the five owner notes before closing the draft, so no wording is lost in translation.

---

##### 8. Traceability

| Source | Location |
|---|---|
| Five owner notes | Backup `doro-organizer-backup-2026-11-23 (1).db`, note ids 2, 3, 37, 55, 56 |
| Code baseline | `2b9a95a` |
| Entity repository | `app/src/main/java/com/doro/organizer/data/EntityRepository.kt` |
| Dormant entity columns | `PersonEntity.kt:13`, `ProjectEntity.kt:13`, DEC-31 |
| Picker purposes | `app/src/main/java/com/doro/organizer/ui/navigation/PickerPurpose.kt` |
| Picker “Any” row | `app/src/main/java/com/doro/organizer/ui/common/PickerItems.kt` |
| New-note prefill | `app/src/main/java/com/doro/organizer/ui/notes/ListDestinations.kt`, DEC-38 |
| List scroll state | `app/src/main/java/com/doro/organizer/ui/notes/NoteListScreen.kt:123` |
| Canonical note order | `app/src/main/java/com/doro/organizer/data/db/NoteSql.kt:33`, DEC-23 |
| Existing delete impact | `app/src/main/java/com/doro/organizer/ui/editor/EditorDialogs.kt`, DEC-34 |
| Backups | `docs/db-lifecycle.md`, DEC-83 |
| Test rules | `docs/testing.md`, `dev/claude/HANDOFF.md` § 3, § 4 |

## Moved 2026-12-02 from docs/security.md and docs/db-lifecycle.md (review pass)

### security.md section 9.3, Exported components: the FileProvider gate before T12 (docs/security.md, line 1222 at HEAD)

Until the T12 FileProvider exists no provider names the resource and this part passes trivially; it is enforced from then on.

### db-lifecycle.md Rules, rule 6: note on DEC-90 and CLAUDE.md rule 5 (docs/db-lifecycle.md, line 1467 at HEAD)

DEC-90 and CLAUDE.md rule 5 say "Room is built only in `Opening`" without this qualification; they mean the live instance, and the temporary instances above are the intended exception.

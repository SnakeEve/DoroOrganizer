# Handoff: continuing the Doro Organizer build

For Claude Code on any machine that continues this build, and for the owner. [CLAUDE.md](../../CLAUDE.md) holds the rules; this file holds the current state (section 1), the owner's working preferences, how the build is run, phone testing, machine setup and the pitfalls already solved, and [HISTORY.md](HISTORY.md) what happened before (DEC-121).

## 0. Start-up checklist (every main session, every machine)

1. **Sync.** Run `git pull`; the owner may have worked on another laptop. Then check that `git status` is clean, and read `git log --oneline -5`.
2. **Read.** Find the line where section 3 starts (`node dev/claude/show-id.js --toc dev/claude/HANDOFF.md 2`), Read this file from the top with `limit` set to the line before it (sections 0 to 2), and read the open SPEC §T rows (`grep -E '^T[0-9]+\|[.~]\|' SPEC.md`); CLAUDE.md and Claude's MEMORY.md are already loaded. Read the rest when the work needs it, a part at a time (CLAUDE.md, "Reading the docs"): section 3 before a build or verification run, section 4 before any phone action, section 5 on a new machine, sections 6 and 7 when something breaks or before writing a workflow; for a task, its SPEC row with the §V invariants, DEC entries and doc sections it cites (`node dev/claude/show-id.js DEC-120 11` prints one clause of a decision); [HISTORY.md](HISTORY.md) only with grep, never whole (DEC-121).
3. **New machine?** Do the setup in section 5. Set this repo's `git config user.name` and `user.email` to match the existing commits: `git log -1 --format='%an <%ae>'`.
4. **Check before changing anything.** Run the standard verification (section 3) and tell the owner the result.
5. **Plan with the owner.** Ask what the owner wants this session, with an estimate for each candidate. The postponed block of section 1 resumes only on the owner's word: name it once, do not press it. Then follow the owner's go and stopping point.
6. **Ground rules for the whole session:**
   - Ask the owner before any phone action.
   - Commit locally after each task, and push to GitHub only when the owner asks.
   - When asked for progress, answer with a percentage, a per-step table and an ETA.
   - Quality first: root cause before fixes, multi-lens review, never weaken or skip a test.
   - Every current doc (CLAUDE.md, README.md, FORMAT.md, SPEC.md, `docs/`, this file) says what is (DEC-121): no commit hash, push state, HEAD or last-changed stamp, and no result of a run, sitting or install. Results and other records go to the end of [HISTORY.md](HISTORY.md); a doc names a task or a DEC, never a commit.
7. **Multi-agent runs.** The `Workflow` tool needs the owner's opt-in (the word "ultracode" in a message, ultracode switched on for the session, or the owner's own words asking for one, such as "use a workflow"). Without it, run the section 3 steps with subagents, one task at a time.
8. **Before the session ends:** overwrite section 1 so that it states the current state (it is never appended to); move what is now only a record, verbatim, to the end of [HISTORY.md](HISTORY.md) under `## Moved YYYY-MM-DD from <file>` with one `### <title> (<file>, line N)` per passage, write a new record of a run, sitting or install there under `## YYYY-MM-DD: <what>`, and add each new `##` heading to its Contents; write no git state (pushes, HEAD, the commits of a task: git knows them); keep the size budgets of DEC-121 (`node dev/claude/check-docs.js <repo>` checks them); commit, and push only if the owner asks.

## 1. Now

The current state. Overwrite this section at the end of every session (section 0 step 8); never append to it, and write no git state here (DEC-121). What happened before is in [HISTORY.md](HISTORY.md): grep it, never read it whole.

**Plan, in the owner's order** (the owner, 2026-12-01, evening):
- Postponed as one block, in this order: the rest of T49 (first, with the owner at the phone), then T23 (its guide is updated first), then wave B, then wave C. Nothing of them is cancelled, and nothing of them is designed or built meanwhile; they resume only when the owner says so, and no dates are planned.
- Wave B: FF-19 Shorthand and FF-08 stage 2 (your own templates) in one database upgrade, the first `AppDatabase.VERSION` 2; it starts only after T49 is done and T23 is signed off. Wave C: FF-20 smart search, FF-21 activity chart and FF-22 link graph. The owner wants all seven items asked for on 2026-11-29, built in waves A → B → C: wave A (FF-17, FF-18, FF-08 stage 1) is built (T41–T48, T50, T51), and the rest are the five rows of [future-features.md](../../docs/future-features.md) § 1.
- T27 when the owner has made the release key.
- The next release build installed over the owner's app (`com.doro.organizer`) takes versionCode 6 and a version counted by DEC-115 from 2.10.2. The test builds of T49 and T23 (debug, `qa`, `benchmark`) keep the versionCode of the commit they are built from (5 since the 2.10.2 version commit) and need no bump.

**Waiting for the owner:**
- **The repository is public** (GitHub `SnakeEve/DoroOrganizer`, last checked 2026-12-02), while README, DEC-109, DEC-119 (7), V49 and T44 need it private. It holds `release key.zip`, the key that signs the installed release app, and the Doro picture: treat that key as exposed until T27's new key replaces it. Making the repository private is the owner's step in GitHub's settings (Settings › General › Danger Zone); its Insights › Traffic page shows whether anyone cloned it meanwhile. Push only on the owner's word, after the visibility check of section 2.
- The word to resume the postponed block.
- T27's key: generate it yourself with keytool, so that the passwords never pass through a session; keep the file and its two passwords in the password manager plus one offline copy, never in the repository, on the phone or in the backup folder; name it in `~/.gradle/gradle.properties` with the four `DORO_RELEASE_*` lines, which the build already reads (DEC-109). Moving the installed app to it takes one backup, uninstall, install and restore, and picking both pictures and the icon again (SPEC T27); losing every copy of the current signing key (`0eb603b5…`) costs the same steps. Worth weighing when T27 is designed: APK Signature Scheme v3 key rotation (Android 9 and later) can move the installed app to a new key without uninstalling it.
- In the rest of T49, at M-39 (c), whether "Use template…" stays enabled on an earlier outline that undo brings back: the design's default DEC-120 (9) (v), easy to change.

**To tell or ask the owner:**
- Before the rest of T49: how to tell the debug app from the release app, now that both wear the Doro icon (App info, as in M-37 (a0), or the release app back on Default for the sitting).
- Is "tell me when the phone is needed" (a push notification, asked for on 2026-12-01) a standing wish?
- May the git-ignored files that the open work needs be committed? They exist only on the main laptop, so T49 and T23 can run only there until then: build/t23/MANUAL-GUIDE.md (T23's guide, with the questions Q-A1 to Q-A18), build/t23/devrun.sh, build/t23/p1ab/analysis/P1-ANALYSIS.md, build/wave-a-t49/ (RUNBOOK.md, owed.md, doro-qa/ and the run scripts), build/wave-a-design/DESIGN.md, build/ff-research/ (which DEC-117 and HISTORY.md cite) and the release APKs in build/release-*.
- DEC-114 (BL-10's deadline scene, test code only): no sign-off item names it. Sign it off?
- The test catalog: testing.md names about 16 test classes that exist under no such name (for example `UnlockTest`, `KekClearTest`, `PrefillTest` and the helper `fileFingerprint`). Some cases are covered by tests with other names; no test cites L-35, L-45, L-49 or L-54 (c) and (d), so those may be missing. A reconciliation task (map each entry to its real test, or write the test) needs the owner's go. I-40's `LogPrivacyTest` is R-1-F1, listed for later.
- ui.md has two "verify at setup" items with no recorded outcome and no M-item: TalkBack reading a snackbar without moving focus (ui.md § 12.3) and the display-cutout insets of `ScaffoldDefaults.contentWindowInsets` (ui.md § 13.3). Add them to T23?

**Phone and installs** (as last seen, 2026-12-01 23:50):
- The release app `com.doro.organizer` 2.10.2 (versionCode 5), with T50 and T51: R8-minified, not debuggable, no INTERNET permission; its notes are kept since its first install (`firstInstallTime` 2026-11-22 22:01:55); launcher entry `LauncherDoro`, the Doro icon. By the owner's choice it is signed with the other laptop's debug key (certificate SHA-256 `0eb603b5…`), with which the main laptop also signs release builds through the four `DORO_RELEASE_*` lines (section 5), until T27.
- Every update: an in-app backup first, then `adb install -r` of a release build signed with that key. A build signed with any other key fails to install on the signature: stop and ask the owner, never uninstall. An older versionCode does not install over the app, so the way back is the backup. The release APKs are kept, git-ignored, in build/release-2.7.0, build/release-2.10.0 and build/release-2.10.2 on the main laptop. Test runs never touch `com.doro.organizer` (DEC-15).
- The test packages, which stay installed so that later runs need no install popups (section 4.3): the debug app at 2.10.2 (versionCode 5; it holds T50 and T51, the owner's first-run setup and the Doro icon) with its test app; the `qa` app and its test app at 2.10.2; the `benchmark` app and its test app at 2.6.0 (versionCode 2); the two androidx.test helpers. They are signed with the main laptop's debug key (`fa385e7d…`): another laptop with a different debug key uninstalls and reinstalls them first (test data only; ask the owner). A build older than the 2.10.2 version commit (versionCode 4 or lower) does not install over the debug app, so device work, worktrees included, runs at that commit or later.
- Left as found: `stay_on_while_plugged_in` 0, night mode on, nothing of a session in `/sdcard/Download`.
- Schema version 1 is released, with the owner's real notes: a change to the database layout needs `AppDatabase.VERSION` 2 with a migration and its test (CLAUDE.md rule 11).

**Open SPEC rows** (each row holds its work; `node dev/claude/show-id.js T49` prints one):
- **T49**, the rest of wave A's phone sitting, first in the block, with the owner at the phone: the perf cases with pictures set, the visual checks of `ic_wallpaper`, `ic_screen_lock_portrait` and `ic_apps`, the manual items (push the git-ignored build/wave-a-t49/doro-qa/ to `/sdcard/Download/doro-qa/` first, and delete it afterwards), M-37 (f) to (h) with (f), the switch back to Default, at the very end, M-39 (c)'s T50 step, and the diagnosis of `AccessibilityTest$Gates#atTwiceTheFontScale_theGatePanel_keepsTheGateScreensWholeAndReachable` ("cut off: line 0 is 820.0 px, the node 819 px" at T50's commit, after it had passed with the same gate code; the phone's state is the first suspect, and what was seen is in HISTORY.md, "The rest of T49, wave A's phone session"; fix it at its root, in the test or the app, never by loosening the check); optionally, a rerun of chunk A2 (order independence after the touch-mode fix) and the device red check of testing.md L-63, in a scratch worktree at the 2.10.2 version commit or later, never in the main tree. Each task's remaining concerns are in the git-ignored build/wave-a-t49/owed.md, and the sitting's plan in build/wave-a-t49/RUNBOOK.md, whose rule R1b says: after red runs, reinstall the final debug APK and switch the debug app back to Doro before any erase or restore step, because `pm clear` resets the launcher aliases. Afterwards the results go to HISTORY.md, the owner signs off wave A, and T23's guide is updated.
- **T23**, guided sittings when the owner says "start T23", after T49 (the guide plans five, about 12.5 h at the phone, and asks the owner about the split first, Q-A1): M-01 to M-34 with their amendments, M-20's fixtures with L-10, M-27 on `qa`, the `real-biometric` job (the owner's finger), the visual checks of the icons drawn offline in T16 to T19 and of `ic_palette`, one diagnostic P-1 run under a Perfetto system trace (the owner, 2026-11-29; what it records is in the git-ignored build/t23/p1ab/analysis/P1-ANALYSIS.md § 9 (c)), and the owner's perf sign-off M-18 (DEC-108 unchanged). Every perf run starts with `sh dev/claude/phone-cooldown.sh` (DEC-108) and records the `benchmark` keep-rules hash it ran with (DEC-103). The guide, the git-ignored build/t23/MANUAL-GUIDE.md (main laptop only), asks the owner Q-A1 to Q-A18 when T23 starts, and is updated first, only after T49. Before the sitting: M-20's v1 fixtures (v1-plain.db, v1-password.db and a manifest), a fixture maker and `RestoreVersionTest` (L-10) do not exist yet (Q-A13; wave B's VERSION 2 needs them too); the `DebugWallClockOffset` hook that testing.md § 7 and M-24 describe is not in the code, so it needs a DEC and a build first, or M-24 runs on the phone's clock (Q-A12); Q-A5, with Q-A4, is a hard gate before sitting 5, whose fingerprint changes can turn off fingerprint unlock in the real app, so a real backup and "Use password" come first; Q-A16 asks for a separate launcher label for test builds.
- **T27** (`~`): the build already reads the key; the owner's key and the one switch remain (above).

**Listed for later:** the items of [future-features.md](../../docs/future-features.md) § 3 (among them R-1-F1, R-4b-F-b2, X-8, X-10 and X-12) and its deferred requests (§ 2); the dropped ones (§ 5) are not planned. Not yet in that list:
- architecture.md § Threading says `NonCancellable` appears only in `DatabaseHolder` and `DbMaintenance`, but `DefaultKeyVault.locked` runs every public KeyVault member in it, as security.md § 3.5 states (found in T46's run): amend architecture.md.
- lint's `AndroidGradlePluginVersion` and `GradleDependency` warnings: newer versions exist, but DEC-02 pins the toolchain, so a version bump is a task of its own.

**Notes for wave B's design:**
- `applyTemplate`'s KDoc and comment say that a pick records "the outline it replaces"; it records the outline of the template picked before it (`templateText`). The two differ when that outline is no longer on screen at the pick. The behaviour is right and tested; fix the wording when wave B changes that code.
- Bound the `earlierTemplateTexts` record, or lower the length cap of your own templates, before your own templates join it, and check DEC-57's saved-state budget against every outline one visit keeps (DEC-120 (7)).
- Wave B brings the first `AppDatabase.VERSION` 2: a migration and its test, and before it T23's tested v1 backup fixtures and `RestoreVersionTest`.
- The wave-A design package (the git-ignored build/wave-a-design/DESIGN.md) predates the owner's answers; where it differs from SPEC.md and the docs, they win.

## 2. The owner's working preferences

- **Quality first.** The owner's words: "when reviewing code, I expect quality".
  - Find the root cause before changing anything.
  - Review every task through several lenses and verify each fix.
  - Every commit is green.
  - Never weaken, skip or delete a test to get green.
  - Design docs have no length caps; CLAUDE.md stays small.
  - Doc work runs like code: a draft, an independent review through several lenses, verified fixes, then a cross-doc audit. Never trim content to save space, and say plainly what was not verified.
- **Phone only.** All device testing happens on the owner's own phone over USB, from the command line. No emulator, no Android Studio.
- **Phone windows.** The owner uses the phone between runs. Say when it is needed and when it is free; when they take it, start no device run until they give it back, and ask for it back as soon as a run needs it. Perf runs want it out of its case (DEC-108). A Claude session of another of the owner's projects may use the same phone: keep it off the phone during device runs here.
- **Progress reports.** The owner often asks to "check progress with detailed progress percentage and estimation". Answer with a percentage, a step-by-step table with status and an ETA.
- **Usage budget.** The account has 5-hour and weekly usage limits, and the owner may name a stopping point ("until T14, then stop"). Honor it, keep runs resumable, and save state in notes after each stage. Other sessions on the account, other projects' too, draw on the same limits; count them in estimates.
- **VS Code stays open.** The main session runs inside it, so never suggest closing it.
- **Git.**
  - Agents commit locally and never push. Push to GitHub (`SnakeEve/DoroOrganizer`, which README's signing note, DEC-109 and DEC-119 (7) need private) only when the owner asks, and only after checking that it is private: the unauthenticated GitHub API (`https://api.github.com/repos/SnakeEve/DoroOrganizer`) answers 404 for a private repository and 200 for a public one; if it is public, tell the owner and push only on the owner's explicit word.
  - Before the first commit on a new machine, set this repo's `git config user.name` and `user.email` to match the existing commits (`git log -1 --format='%an <%ae>'`), never a work address.
  - One laptop at a time: `git pull` before working; commit after, and push only on the owner's word (above).
- **Decisions.** If the docs are unclear or conflict, add or amend a `DEC-nn` in docs/decisions.md first (CLAUDE.md). Product behavior choices belong to the owner. Example: for CS-29 the owner chose "each slot records its key" over "accept one extra fingerprint prompt". Ask when a choice changes what the user sees or the security model. When the owner postpones or decides something, record it as said; do not offer the options again or treat it as a broken plan.
- **Bugs from real use.** At the start of a session, ask whether the owner has a list of bugs met in the release app (steps, expected, seen, time, repeatable). When there is one, triage it first, against section 1 (Listed for later) and future-features.md § 3: a bug that the current work touches is fixed, others are listed for later, and notes that settle a T23 item are recorded with its M-item. For a crash, read the system crash buffer (`adb logcat -d -b crash`) once the phone is connected.

## 3. Build pipeline (one SPEC task at a time)

Each task runs through `dev/claude/workflows/doro-build-tasks.js`:

1. **Implement** (Opus, high effort).
   - **Stop rule first.** When `stopRules` names the task, check that condition before changing anything (after undoing an interrupted red run, which does not count as a change). If it holds, or cannot be checked (for example it needs the phone and there is none), change nothing and return `stop_rule_triggered` with the reason. If the work shows later that it holds after all, the implementer undoes its own changes and returns the same way. The run then stops and commits nothing. A `stop_rule_triggered` text from a task without a stop rule (such as "n/a") stops nothing; it goes into the task's `concerns`.
   - Read the SPEC row, its cited §V invariants and doc sections, and decisions.md. Implement the task with the tests testing.md assigns to it, and get the standard verification green; in a phone mode, the task's device tests too. Do not commit and do not edit docs. List **every** departure from the docs in `spec_issues`, and the task's device tests in `device_tests`: the instrumented tests it adds or changes, plus the existing ones that cover the production code it changes.
   - Then the **red evidence** (below), for a bug fix or a new check.
2. **Review**, three lenses in parallel: fidelity and completeness; correctness and robustness; security, data safety and code quality. Reviewers also judge the red evidence and the `device_tests` list. They do not edit files, run Gradle or use adb. If every reviewer fails, the task stops uncommitted; if one or two fail, `reviews_missing` names their lenses, and the verifier looks at those areas itself.
3. **Fix.** Verify each finding, apply the correct ones and reject the wrong ones with a reason. Verification green again. After any code change, rerun the task's device tests (phone modes) and check the red evidence against the code: when `sha256sum -c` of `red.sha256` and `red.tests.sha256` or `git apply --check` of `red.patch` fails, the change touched the fix or a covering test, so the fixer redoes the red run and reports `red_redone`.
4. **Record.** Triage each departure:
   - Sound departures go into the docs or decisions.md. Scope moved to a later task goes into both SPEC rows. Commit these with a pathspec that names each changed file: `git commit -m "docs: record Tn implementation details" -- <the changed files among docs/, SPEC.md, CLAUDE.md>`. Never a folder such as `docs/`: `git commit` with a folder commits every changed file in it, a protected path's too. A named file is committed whole, so first `git diff HEAD -- <file>` must show only this task's record edits; a file that also holds another session's change is not committed and goes into `concerns`. A docs-checker failure caused only by a protected path does not stop this commit; it goes into the recorder's `concerns`, which reach the task's result.
   - Shortcuts go back to a code fixer, who reruns the device tests and checks the red evidence after a code change, like the fixer. If the code fixer fails, the verifier is told that those items were not applied, and the task's `concerns` say so.
   - Never lower the bar.
5. **Verify** (Sonnet).
   - Run the full verification from scratch and, in a phone mode, rerun the task's device tests from scratch. A docs-checker failure that names only protected paths (another session's work in progress) does not block the commit; it goes into `concerns`. Any other failing check blocks it, even one that a protected path causes.
   - Check hygiene: no `local.properties`, build outputs, IDE files or protected paths are staged.
   - Check fidelity, confirm every major finding is fixed, and check that the red evidence exists and is consistent, without rerunning it (below).
   - Then commit, in this order. `git diff --cached --name-only` over docs/ and the protected paths, each an `:(icase)` pathspec, must print nothing: such a file was staged by another session, and a plain `git commit` takes everything staged. `git status --porcelain -- SPEC.md` must print nothing: every stage commits its own SPEC.md edits by name, so a change there is another session's, or a record edit that a failed recorder or code fixer of this task left uncommitted (the stage history shows which), and the commit of the status cell would take it along (the one exception: a cut earlier attempt of this step left only the task's own status cell at `x`). If either check fails, the verifier refuses and says which: it sets back a status cell that a cut earlier attempt left at `x`, unstages what that attempt staged (`git reset -q -- .` without docs/ and the protected paths, which changes only the index), and changes nothing else. Then it flips the SPEC §T status to `x`, stages every change except docs/ and the protected paths (and gives each shell script the task adds or changes its executable bit), runs the staged-file check again, checks that the staged SPEC.md changes only the task's status cell, and commits `Tn: <task text>` with the line `§V: <cites>` and the `Co-Authored-By` trailer. If a check fails at that point, it sets the cell back, unstages what it staged (`git reset -q -- .` with the same excludes, which changes only the index, so that no unverified status cell or task file waits in the shared index for another session's commit), names what is still staged, and refuses. Device tests that a lost phone kept from running, and owed device red runs, do not block the commit.
   - The verifier reports `passed` only once the commit exists, and the script counts a task as done only when `commit` holds a commit hash.
   - If it refuses: one repair round (code fixes with device reruns, records, a redone red run), then verify again. The repairer gets the verifier's report and the stage history. It commits by name, as the recorder would, a record edit of the task that a failed recorder or code fixer left uncommitted, and it leaves another session's work alone (SPEC.md or doc changes that record nothing of the task, a file another session staged, a protected path, a `red.applied` marker it could not undo) and lists it under `rejected`: only the main session resolves it. If that second verifier fails, the result keeps the first refusal (`first_refusal`, and its reasons after "verify2 agent failed …"). A verifier that failed may have committed just before (a usage-limit cut between its commit and its report), so its failure line says to check `git log -1`.

**Standard verification:** `./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest :app:verificationGates`, plus `./gradlew :app:checkBenchmarkLibraryKeeps -PtestBuildType=benchmark` in a Gradle invocation of its own (the `benchmark-keeps` gate, DEC-103 (6): that task exists only with this property, testing.md § 9), plus `./gradlew :app:compileQaAndroidTestKotlin -PtestBuildType=qa` in a Gradle invocation of its own (the `qa` test APK's sources: `ReleaseSmokeTest` with L-57, DEC-117; since SPEC T38), plus `sh config/check-schemas.sh`, plus `node dev/claude/check-docs.js <repo>`, which must print `ALL CHECKS PASSED`.

**Arguments.** Pass real JSON values, not strings. The script checks them before any agent starts, and stops with a message that names every bad one.

| Arg | Meaning |
|---|---|
| `root` | Required. The absolute repo path with forward slashes and no trailing slash, for example `C:/claude/DoroOrganizer`; its folder names may use only letters, digits, `.`, `_` and `-`, because it goes into shell commands |
| `tasks` | A non-empty list of SPEC §T ids in build order. **One task per run** is the recommended use: the main session checks each commit, and any stop rule, before it starts the next |
| `phone` | `false` (default), `"attended"` or `"unattended"` (Phone modes, below). `true` still means `"attended"` |
| `runTag` | Required. Names the run's evidence folder `build/chain/<runTag>/` (git-ignored), with one folder per task. For `verifyOnly`, pass the tag of the run that built the task, so the verifier finds its red evidence |
| `stopRules` | Optional. Maps a task to a condition, for example `{ "T32": "the platform cannot do X" }`; the implementer checks it first (step 1). Not for a `verifyOnly` task, which has no implementer |
| `protectedPaths` | Optional, default `[]`. Repo-relative files or folders, without wildcards (one trailing `/` of a folder is dropped), that no agent edits, stages or commits, for example a doc another session is editing; every prompt names them. The verifier's staged-file check lists them with `:(icase)`, and its `git add` and `git reset` exclude them with `:(exclude,icase)`: git matches pathspecs by case even on NTFS, where an agent takes a miscased path such as `readme.md` for the real file. Only a docs-checker failure they cause is waived (step 5). The script refuses `SPEC.md` (the verifier flips its status cell: start the run with SPEC.md committed), code and build files (`app/`, `build-logic/`, `config/`, `gradle/`, the root Gradle files) and `build/` (the evidence): excluding any of them would drop the task's work from its commit |
| `verifyOnly` | Optional. Ids, each also in `tasks`, whose work from an earlier run is in the working tree: only the verification and the commit |
| `prior` | Optional. `{ "T24": ["finding", …] }`: the earlier run's critical and major findings, for a `verifyOnly` task |

**Secrets, in every mode (DEC-109):** no agent reads, prints, copies or edits `~/.gradle/gradle.properties`, a keystore or a key archive, or runs `./gradlew properties` (which prints every property, that file's too) or a build with `--debug`: the file may hold the release key's passwords, which never pass through an agent. The only touch is the count-only `grep -c` of the unattended check below. A recursive search (`grep -r`, `rg`, `find`) over `~/.gradle` or any folder above it reads that file too, so library sources are searched only under `~/.gradle/caches/`.

**Phone modes:**
- `false`: no phone. Agents never use adb and never run a Gradle task that reaches a device (`install*`, `uninstall*`, `connected*`, `device*`): the phone may be on USB anyway, with the owner's release app. Instrumented tests only compile, and every stage lists the device tests it would have run in `phone_tests_not_run` with the reason "no phone".
- `"attended"`: the owner is at the phone and may tap a first-install popup (section 4.2).
- `"unattended"`: the owner is away. The four test packages (the debug app, its test app, `androidx.test.orchestrator` and `androidx.test.services`) are installed, and `~/.gradle/gradle.properties` sets `android.injected.androidTest.leaveApksInstalledAfterRun=true` (section 4.3), so Gradle only updates them and no popup is expected. Agents never install a new package. Before its first device run, an agent checks both, read-only: the packages with `pm list packages`, and the property with a count-only `grep -c`, never by reading the file (Secrets, above). If a package or the property is missing, it runs no device test.
- In both phone modes:
  - The main session sets `stay_on_while_plugged_in` to 7 before the run and back to 0 after it, and leaves the phone unlocked. No agent changes a setting.
  - Only the implementer, the fixers, the repairer and the verifier run device tests, one Gradle run at a time. Gradle reaches the phone only through `:app:connectedDebugAndroidTest`, with the test filter and the `notAnnotation` argument and no other `-P` argument: never an `install*`, `uninstall*` or other `connected*` or `device*` task (`uninstallAll` would remove `com.doro.organizer` with its notes), and never an `android.injected.*` or `android.experimental.*` property (`android.experimental.testOptions.uninstallIncompatibleApks` uninstalls on a signature clash). adb serves only `devices -l`, `wait-for-device`, `logcat` and read-only shell checks. Agents touch only the four test packages, never `com.doro.organizer` (DEC-15), never uninstall anything, and never run the perf job (DEC-108). Every run leaves out the `PerfTest` and `RealBiometric` annotations (the `notAnnotation` filter of CLAUDE.md's commands); a `RealBiometric` test of the task is listed as not run, with the reason "needs the owner's finger".
  - Before every device run, the agent builds the APKs of the tree as it is (for a red run, with the patch applied) and checks that their `output-metadata.json` files name `com.doro.organizer.debug` and `com.doro.organizer.debug.test`; otherwise the run could install over `com.doro.organizer` and clear its notes. The `verificationGates` manifest gate pins these ids too, but it does not run before each device run, for example with a red patch applied. `adb devices -l` must then show exactly one device, the phone, whose serial goes into `ANDROID_SERIAL` for the run (adb and AGP's connected test task both honour it); with another device attached, no device test runs. A missing phone gets 90 seconds to come back, and one that stays missing counts as a USB loss. Each run is sized to about 8 minutes (agent commands time out at 10), with big classes split by `tests_regex`.
  - A run gets at most three attempts, and a new attempt only after a USB loss: `device offline`, `no devices/emulators found`, `device unauthorized`, `device '…' not found`, or a phone that stays missing. "Test run failed to complete", `ShellCommandUnresponsiveException`, and an `InstallException` or `DeviceException` that names the connection count only when `adb devices -l` then shows the phone gone, offline or with a new transport id; otherwise they are a real failure (a hung test looks the same). In attended mode a missed install popup (`INSTALL_FAILED_USER_RESTRICTED`) may also be retried. A real test failure is never retried, and a test that failed before a cut stays a failure whatever a later attempt shows: before a retry the agent reads the cut attempt's output, and only a test without a result in any attempt counts as not run.
  - When the phone is lost (the third attempt of a run fails on a USB loss), or the phone itself blocks the run (a package or the property missing in unattended mode; an install the phone refuses, either a popup nobody tapped or test packages signed with another machine's key, section 5; the screen off or locked), the agent starts no more device runs, finishes the JVM checks, and lists what it did not run in `phone_tests_not_run`. That alone never fails the task. A task whose final verification lists anything there ends the run after its commit, so that the main session restores the link if it was lost (a cable that drops again within minutes is swapped first, section 4.3) and reruns those tests before the next task.
  - Each device run goes to its own new folder `build/chain/<runTag>/<task>/<stage>-<n>/`, where `n` is one more than the highest already there, retries included, so that a resumed or repeated stage never overwrites an earlier attempt. The folder holds the run's results folder (`app/build/outputs/androidTest-results/connected/`), its Gradle output, and a logcat stream of the main, system and crash buffers, which `timeout 590` ends before the 10-minute command limit even if the call is killed. The stages are `impl`, `fix`, `codefix`, `repair`, `verify`, `verify2` and `reverify`; red runs go to `<stage>-red-<kind>-<n>/`, with the kind `jvm`, `device`, `gate`, `lint` or `compile` (for an owed device red run: the instrumented tests compiled with the patch applied), and the main session's owed red runs to `main-red-device-<n>/` (Owed red runs, below). Agents clear only the main and system buffers before a run, never the crash buffer, which keeps the release app's crash records.

**Red evidence.** For a task that fixes behaviour the app already has, or adds a check that must catch something, the implementer proves that the covering tests fail without the fix. Its files are in `build/chain/<runTag>/<task>/`:
1. It creates that folder (`mkdir -p`: `build/chain` may not exist yet). Before it touches any other file, it names the files of the fix and the covering tests, records the sha256 of the fix files that exist in `red.sha256` and of the covering tests in `red.tests.sha256` (for a check, the check's own sources too), and copies the fix files to `red-backup/`.
2. It writes `red.patch` without editing the working files: from edited copies in `red-work/`, with `diff -u` and repo-relative `a/` and `b/` labels, a format `git apply` takes. The patch removes only the fix (for a check, it adds only the defect the check must catch) and leaves the covering tests alone; `git apply --check` must pass, and the patch touches only backed-up files and files it creates.
3. It writes the failures it expects to `red.expected`, before any run.
4. It applies the patch. The marker `red.applied` stays in place while the patch is applied, so that the next agent of any task, in this run or a later one under any runTag, deals with an interrupted red run first, before a stop-rule check. That agent reverses the patch only when `git apply -R --check` passes and `git apply --check` fails (the patch is applied), and when it is the other way round (the patch is not applied) it only deletes the marker. In any other case the files have changed since that red run: it changes nothing, keeps the marker and reports it, because copying `red-backup/` back would silently undo every later change to those files.
5. It runs the covering tests (JVM, device, or the check's own Gradle task), each run in its own `<stage>-red-<kind>-<n>/` folder with its Gradle output and its report (result XML, lint report, or device results and logcat), and confirms that they fail as `red.expected` says, never on a compile error or an unrelated crash. A device red run that cannot run (no phone, or the phone was lost) is owed: instead, it compiles the instrumented tests with the patch applied, in a `<stage>-red-compile-<n>/` folder.
6. It reverses the patch (from `red-backup/` if `git apply -R` fails right after its own run, when nothing else has changed those files, deleting any file the patch created; never with `git checkout`, `git restore` or `git stash`, which bring back the last commit without the task's uncommitted work), confirms that every file's sha256 matches again (saved in `red.sha256.check`), and writes its `red_evidence` to `red_evidence.json`.

The result is the `red_evidence` field: its kind, the files, the failing tests and their messages, the sha256 check, and `owed_red_runs`, the device red runs still owed ("red: <test>: <reason>") because the phone was absent or lost. A task that only adds new behaviour says `not applicable: new behaviour` and names the tests that cover it; a red run of only device tests without a phone stays `pending: device red run not done`. Owed red runs reach the verifier, which lists them in its own `phone_tests_not_run`, and the script adds them to the task's result (for a `verifyOnly` task, only those the verifier lists as `red:`). A task that owes one ends the run after its commit, in every mode, so that the main session sees it before the next task. The main session does it with the worktree procedure below (Owed red runs), which leaves the main tree alone, so an owed run may wait until later tasks are committed, for example until the next day with the phone. A fixer, code fixer or repairer whose change touched a fix file or a covering test (`sha256sum -c` or `git apply --check` shows it) redoes the red run and reports `red_redone`; only such a redone run replaces the implementer's evidence. The verifier checks that the evidence exists and is consistent, without rerunning it: no `red.applied` under `build/chain/*/*/` (any task, any runTag), the patch still applies and every sha256 matches the final tree (otherwise the evidence is stale), every red run folder shows the failures that `red.expected` names (an owed device red run has no run folder yet, only a `<stage>-red-compile-<n>/` folder whose build succeeded), and `red.sha256.check` is OK.

**Owed red runs** (main session, with the owner's go for the phone). Each `red:` entry is a device red run that a committed task still owes. The main session runs it in a separate worktree at that task's commit, so the main tree is never touched: no marker, no reverse and no `red-backup/` there, and commits made since do not matter. Never copy a task's `red-backup/` onto a tree with later commits: `sha256sum -c` would still say OK while every later change to those files was silently undone. Do the owed runs oldest task first, and before the device tests at HEAD, so that the debug app's versionCode never goes down (an older build does not install over a newer one; if one fails on the version, stop and ask the owner, never uninstall). From Git Bash at the repo root, for each task `Tn` (`<runTag>` is the run that built it):
1. `C=$(git log -1 --format=%h --grep='^Tn:')` (or the task result's `commit`), `E="$PWD/build/chain/<runTag>/Tn"`, `W="$(dirname "$PWD")/doro-red-Tn"`.
2. `git worktree add --detach "$W" "$C"`, then `cp local.properties "$W/"`: it is untracked, and `ANDROID_HOME` is not set.
3. Steps 3 to 5 work in `$W` only inside subshells, `(cd "$W" && …)`, so that the shell stays at the repo root for step 6. `(cd "$W" && sha256sum -c "$E/red.sha256" "$E/red.tests.sha256" && git apply --check "$E/red.patch" && git apply "$E/red.patch")`: `sha256sum` must say OK for every file.
4. `(cd "$W" && ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest)`, then the two `output-metadata.json` greps of Phone modes under `$W/app/build/outputs/apk/`: they must name `com.doro.organizer.debug` and `com.doro.organizer.debug.test`.
5. The device run as in Phone modes, with `"$adb"` set as in section 4.1 (adb is not on PATH): exactly one device in `"$adb" devices -l`, its serial exported in `ANDROID_SERIAL`, a new folder `d="$E/main-red-device-<n>"`, `"$adb" logcat -b main -b system -c` and the stream into `$d/logcat.txt`; `(cd "$W" && ./gradlew :app:connectedDebugAndroidTest …)` with the owed test as the class filter (a method of a nested class as `tests_regex` instead, with `.` for `$`, one per run: section 4.3) and the `notAnnotation` argument, its output in `$d/gradle.txt`; then copy `$W/app/build/outputs/androidTest-results/connected` to `$d/results`. Compare with `red.expected`: the test must fail as it says. A test that passes there does not prove the fix: record it at the end of [HISTORY.md](HISTORY.md), list the open repair in section 1, and plan the test's repair with the owner.
6. From the repo root, never from inside `$W` (there the removal deletes the files but fails on the folder itself, leaves it empty and unregisters the worktree): `git worktree remove --force "$W"`. If `$W` is still there afterwards, delete it (`rm -rf "$W"`) and run `git worktree prune`. On Windows the removal can fail on `Filename too long` (section 6). A run that was cut is undone the same way (`git worktree prune` if the folder is already gone).

Afterwards run all the device tests listed as "no phone" together at HEAD, in the main tree; record each outcome at the end of [HISTORY.md](HISTORY.md) (DEC-121 (4)), and keep in section 1 only what stays open because of it (a failure, a test still not run).

**What the run returns:** `{ tasks, phone, runTag, evidence, done, stopped, results }`. Every task's result has the same fields, whatever the path: `passed` (true only when the verifier reported a commit hash; `done` lists these tasks), `commit`, `failures`, `concerns` (the verifier's, the recorder's, an ignored `stop_rule_triggered`, and a code fixer that failed), `red_evidence` (the newest: the implementer's or a redone run's; null for a `verifyOnly` task, whose `red_evidence_check` says what the verifier read in the evidence folder), `red_evidence_check`, `phone_tests_not_run` (from the final verification, plus every owed device red run), `stop_rule_triggered` (set only when the rule held or could not be checked) with `stop_rule_check`, and the task's `device_tests` (empty for a `verifyOnly` task, whose verifier derives them from the diff). A task that went through the stages also has the stage counts, `reviews_missing` and `first_refusal`; a task that stopped early names its `stage`. `stopped` names a stop rule that held; a task that owes a device red run; or, in a phone mode, a task whose final verification left device tests not run.

**Running it with the Workflow tool** (ultracode):

```
Workflow({ scriptPath: "<repo>/dev/claude/workflows/doro-build-tasks.js",
           args: { root: "<absolute repo path>", tasks: ["T32"], phone: "unattended", runTag: "n27",
                   stopRules: { T32: "<condition>" }, protectedPaths: ["docs/future-features.md"] } })
```

- **Before any run** (main session):
  - `git status --porcelain` shows nothing but files named in `protectedPaths` and, for a `verifyOnly` run, that task's own uncommitted work. Commit finished work first, the pipeline's own changes too, and name in `protectedPaths` every doc another session is still editing, as the launch example does with `docs/future-features.md`. Otherwise the verifier's `git add` takes another session's changes into the task's commit, or the recorder commits a doc with that session's hunks, and agents may take that work for the task's own.
  - SPEC.md is clean and holds the task's committed §T row: the verifier refuses to flip a status cell while SPEC.md has uncommitted changes, and `protectedPaths` cannot name it.
  - `ls build/chain/*/*/red.applied` lists nothing. Otherwise a red run was cut: when `git apply -R --check` of that folder's `red.patch` passes and `git apply --check` fails, reverse it with `git apply -R` and check its `red.sha256`; when it is the other way round, only delete the marker; in any other case sort it out by hand, never by copying `red-backup/` onto the tree.
  - No other session stages, commits or edits SPEC.md in this repo while a run is in progress or waits for its resume: all sessions share one index, so a commit takes whatever is staged, and the verifier refuses to flip the status cell while SPEC.md holds another change.
- **Before a phone run** (main session, with the owner's go): `adb devices` shows the phone and no other device; `stay_on_while_plugged_in` is 7 and the phone is unlocked. For `"unattended"`, the four test packages are installed and signed with this machine's debug key (section 5: an update from another machine's key fails on the signature), and `~/.gradle/gradle.properties` has the `leaveApksInstalledAfterRun` line (check it with a count-only `grep -c`, never by reading the file: DEC-109). After the run, set `stay_on_while_plugged_in` back to 0 and rerun whatever `phone_tests_not_run` lists; a `red:` entry is an owed device red run, done with the worktree procedure (Owed red runs, above).
- **After a task's commit** (main session): when the task built an item of `docs/future-features.md`, remove its row there and name its SPEC row, in the first docs commit after the task's commit (that file's Precedence rule): the task's commit takes no `docs/` change, and the recorder records only departures from the docs.
- **After a usage-limit cut,** resume with the same `scriptPath`, the same `args` and `resumeFromRunId`; finished agents replay from cache, and an agent that runs again numbers its evidence folders after the ones already there. `ls build/chain/*/*/red.applied` shows whether a red run was cut with its patch applied. The next agent of any task and any run deals with it first (step 4 of Red evidence); until then nobody builds, tests or commits on that tree, unless the main session deals with it itself (Before any run). A verifier cut between its commit and its report fails with a hint to check `git log -1`; a cut between the status flip and the commit leaves only the task's own status cell changed in SPEC.md, which the resumed verifier accepts. A resumed verifier that refuses (another session's change in SPEC.md or in the index) sets that cell back and unstages what the cut attempt staged, so nothing of the task stays staged.
- **To stop at a task boundary,** pass only the tasks wanted; with one task per run, every run ends at one. In a run of several tasks the script starts the next task right after a commit, so a stop request in the middle needs a watch for the `Tn:` commit followed by `TaskStop`.
- **Without the Workflow tool,** follow the same five steps with subagents or the `/build` skill, one task at a time.

**Planning numbers:**
- T10–T14: 38 agents, about 6.3 h, 2.4M output tokens, 320M cache-read tokens.
- The device-fix run after the first phone test: 7 agents, 0.4M output tokens, 60M cache reads.
- T28–T31 with the phone: 7 agents per task, 1.3–1.5M subagent tokens per task, 1 h 28 min to 2 h 23 min per task including the device runs.
- Usage, calibrated on eight hits of the 5-hour limit: the cap is about 67M cost-equivalent units (54–77M), weighting input 1, cache writes 1.25 (5 min) and 2 (1 h), cache reads 0.1 and output 5. One build run of T32–T40 cost 2.0–4.7M (about 5% of a window), plus 0.3–1M for the main session's checks; wave A (T41–T48) took about 55% of a window over about 6 h. `dev/claude/usage-sum.js` sums a run's tokens.
- The week to 2026-11-29: about 26 runs, 172 agents and 13.5M output tokens; waves B and C were estimated at about 60% of that.
- Builds stay sequential: the owner declined parallel build lanes (2026-12-01), because red checks put broken code in the tree, lanes that touch the same screens clash, and parallel runs add usage-limit risk.

## 4. Phone testing (the owner's POCO F7)

**The phone:** a POCO F7 (model 25053PC47G), Android 16 (API 36), HyperOS 3.0, arm64-v8a, 4 KB pages. It has a secure lock screen and an enrolled fingerprint. Since its restart of 2026-11-28 (20:47) it runs a different ART module (libart `042395bb…`, generational CMC GC; before it `7087b2f2…`, plain CMC; most likely a staged mainline update), so every perf number of the previous boot (since about 2026-11-20: BL-4, the P-8 runs and T22's runs of 2026-11-22 among them) ran on the old runtime (build/t23/p1ab/analysis/P1-ANALYSIS.md section 6). In Developer options, three switches are on: **USB debugging**, **Install via USB** (needs a Mi account) and **USB debugging (Security settings)**.

**Ask the owner before any phone action.** That covers installing, running tests and changing settings. In an attended run the owner is at the phone to tap any first-install popup. An unattended run (section 3, Phone modes) needs no tap, because the four test packages stay installed (section 4.3), but it still needs the owner's go.

### 4.1 Build, install, run and debug the app (the cumbuckets loop)

This is the same loop as the owner's puja_android ("cumbuckets") project. adb is not on PATH; from Git Bash:

```bash
adb="${ANDROID_HOME:-$LOCALAPPDATA/Android/Sdk}/platform-tools/adb.exe"   # ANDROID_HOME if set, else the Windows default SDK location
"$adb" devices                                             # the phone must show as "device"
./gradlew :app:assembleDebug
"$adb" install -r app/build/outputs/apk/debug/app-debug.apk   # owner taps Install; retry if cancelled (below)
"$adb" shell am start -n com.doro.organizer.debug/com.doro.organizer.MainActivity
"$adb" logcat -b main -b system -c                         # keeps the crash buffer; then use the app, then:
"$adb" logcat -d --pid=$("$adb" shell pidof com.doro.organizer.debug)   # this app's log only
```

**Looking at the screen:**
- Screenshot protection is off by default, so `"$adb" exec-out screencap -p > build/phone-screen.png` works. With protection on, screenshots come out black (`FLAG_SECURE`, DEC-67).
- The UI tree works either way:
  ```bash
  MSYS_NO_PATHCONV=1 "$adb" shell uiautomator dump /sdcard/window_dump.xml && MSYS_NO_PATHCONV=1 "$adb" pull /sdcard/window_dump.xml build/window_dump.xml
  ```
  Its `bounds` give the coordinates to tap.
- Use `build/` for these files, because it is git-ignored. Delete the dump on the phone afterwards: `MSYS_NO_PATHCONV=1 "$adb" shell rm /sdcard/window_dump.xml`.

**Driving the app:**
- `"$adb" shell input tap X Y`, `input text`, `input swipe` and `input keyevent KEYCODE_BACK` work, because "USB debugging (Security settings)" is on. HyperOS blocks injected taps only on its own install popup.
- Check the effect of each tap. In cumbuckets, the first tap after a dump was sometimes lost.
- A fingerprint prompt needs the owner's real finger.

**Release checks without the phone:** `./gradlew :app:verificationGates` covers the merged-manifest permissions, 16 KB alignment, release log stripping and banned dependencies.

### 4.2 Install popups and retries

There are two HyperOS behaviors on this phone, and both end in `INSTALL_FAILED_USER_RESTRICTED`:
- **This repo:** a confirmation popup with about a 12 s countdown appears for every first install. The owner taps *Install*.
- **cumbuckets:** the Security app sometimes cancelled an install within about 45 ms. Retrying `adb install -r` worked, after up to five tries. An *update* of an installed app once went through while the phone was locked, but a *new* package needed the phone unlocked.
- **Updates pass without a popup (HyperOS OS3.0.303.0):** the fresh install of the debug app asked; an `adb install -r` over it went through in 3 s with nobody touching the phone.

So: ask the owner to unlock the phone and watch it, then retry up to about five times. Never try to automate the popup: the system ignores injected taps on it, by design.

### 4.3 Instrumented tests through Gradle (verified here)

**Install popups:** each Gradle connected run installs four packages (the app, the test app, the Orchestrator, test services), so it shows **four popups** (section 4.2). Tell the owner before each run. Gradle uninstalls all four at the end, so the next run asks again; section 4.4 avoids that.

**Keeping the four packages installed (AGP 9.5.1):** put `android.injected.androidTest.leaveApksInstalledAfterRun=true` in the machine's user-level `~/.gradle/gradle.properties`, never in the repo. Gradle then leaves all four packages on the phone after a run, and later runs only update them, so they need no taps. The owner taps the four popups once per phone. After that, never uninstall the packages while the owner is away: the next fresh install would wait for a tap.

**Full suite:** about 1,470 tests in about 100 minutes (in chunks chosen with the runner arguments `package`, `notPackage`, `class` and `notClass`). The Orchestrator runs each test in its own process with `clearPackageData`.

**Splitting runs (agent commands time out at 10 minutes):**
- Size each run to about 8 minutes.
- `CrashSafetyTest` has about 260 rows at 3–8 s each; key-change rows take about 7.5 s. Split it by flow with `tests_regex`.
- Targeted runs:
  ```
  ./gradlew :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.doro.organizer.data.FooTest,com.doro.organizer.session.BarTest#method"
  ./gradlew :app:connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.tests_regex=<regex over class#method>"
  ```
- A method of a nested class (an `Enclosed` suite's `$Gates` or `$Lists`) goes as `tests_regex` with `.` for `$`, one method per run, for example `"-Pandroid.testInstrumentationRunnerArguments.tests_regex=AccessibilityTest.Gates#dialogs_everyTitle_isAHeading"`: the instrumentation arguments reach a device shell, where `$` would expand and `|` would split the command.

**Long runs:**
- Run them in the background.
- The phone's log buffer is only 2 MiB, so stream logcat to a file: run `adb logcat -b main -b system -c` (a plain `-c` would also clear the crash buffer, losing an earlier crash), then `adb logcat -v threadtime -b main,system,crash > file &`.
- To track progress, count `TestRunner: run started: 1 tests`. The first line, `run started: N tests`, is the Orchestrator's listing pass.

**Results:**
- Results go to `app/build/outputs/androidTest-results/connected/debug/` and each run overwrites them, so copy them aside.
- Look for `*initializationError*` files. JUnit rejects a whole class if a `@Test` returns a value, for example `fun x() = runBlocking { … }`. AGP then leaves the class out of the XML and Gradle still exits 0. Write `runBlocking<Unit>`. T24 adds guards for this.

**Don't interfere:**
- Nobody opens the debug app during a run: it starts `MainActivity` inside the test process and fails the running test.
- Activity tests need the screen on: `adb shell settings put global stay_on_while_plugged_in 7`. Set it back to `0` afterwards, the owner's default.
- **USB link resets.** The phone left USB for about two seconds while a run was installing its four packages (adbd: "UsbFfs: connection terminated", then "Charging this device via USB" and a new adb transport id). The run then reports "device '…' not found" or "Test run failed to complete" with no results. It is the link, not the tests: run it again. The pipeline now counts "Test run failed to complete" as the link only when `adb devices -l` then shows the phone gone, offline or with a new transport id; otherwise it is a hung test to investigate (section 3, Phone modes). The laptop's USB selective suspend is on. Drops that repeat within minutes point to the cable: swap it first.
- Touch only `com.doro.organizer.debug`, its test app, the two androidx.test helpers, for perf runs the `benchmark` app (`com.doro.organizer.benchmark`) and its test app, and for `release-smoke` the `qa` app (`com.doro.organizer.qa`) and its test app; never `com.doro.organizer` (DEC-15). `/data/local/tmp` holds the owner's own files (Shizuku, scripts); leave them alone.

### 4.4 Instrumented tests without reinstalling (cumbuckets flow; try it, not yet verified here)

`connectedDebugAndroidTest` installs four packages and uninstalls them at the end, so **every** run costs four popups. cumbuckets avoids that by keeping the packages installed and running tests with `am instrument`.

This app needs two adaptations:
- Its runner is `com.doro.organizer.testing.DoroTestRunner`.
- Its tests expect the Orchestrator to clear the app's data after every test (`clearPackageData`). So run them through the Orchestrator, not straight through the runner.

```bash
adb="$LOCALAPPDATA/Android/Sdk/platform-tools/adb.exe"
./gradlew :app:assembleDebug :app:assembleDebugAndroidTest
"$adb" install -r app/build/outputs/apk/debug/app-debug.apk
"$adb" install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
# once per phone: the Orchestrator and its shell service (versions in gradle/libs.versions.toml and AGP's test-services)
"$adb" install -r ~/.gradle/caches/modules-2/files-2.1/androidx.test/orchestrator/1.6.1/*/orchestrator-1.6.1.apk
"$adb" install -r ~/.gradle/caches/modules-2/files-2.1/androidx.test.services/test-services/1.6.0/*/test-services-1.6.0.apk
# run classes or Class#method, comma-separated; each test gets a fresh process and cleared data
"$adb" shell 'CLASSPATH=$(pm path androidx.test.services) app_process / androidx.test.services.shellexecutor.ShellMain am instrument -r -w -e targetInstrumentation com.doro.organizer.debug.test/com.doro.organizer.testing.DoroTestRunner -e clearPackageData true -e class com.doro.organizer.data.db.NoteRowTest androidx.test.orchestrator/.AndroidTestOrchestrator'
```

**Perf tests this way (`benchmark` app and test APK):** `PerfRecorder.openOutput` writes through TestStorage and fails every JSON write and `exportSeedBackup` without the runner argument, so add `-e useTestStorageService true`. Gradle then does not copy the output either: pull it by hand with `MSYS_NO_PATHCONV=1 "$adb" pull /sdcard/googletest/test_outputfiles <dir>` (testing.md § 8, § 9 `perf`). The test services app also needs the all-files grant that Gradle gives it on each run (`appops set androidx.test.services MANAGE_EXTERNAL_STORAGE allow`; it stays while the app is installed).

**Verifying it before relying on it:**
- Run one small class this way and through Gradle, and compare the results. The raw output (`-r`) ends with the test counts. Failures print in full, and `println` lines go to logcat (`-s System.out:I`).
- An `install -r` update of an installed package passes without a popup on this phone (section 4.2), so in this loop a code change costs at most two popups and a test-only change one.
- Afterwards, uninstall what the owner doesn't want left on the phone: `"$adb" uninstall com.doro.organizer.debug.test`. Keep the app if the owner agrees.
- Record the outcome here.

## 5. Machine setup

**Install:**
- JDK 21
- Git for Windows; its Git Bash runs `config/*.sh`
- Node.js, for the docs checker
- Claude Code
- The Android command-line tools, then:
  ```
  sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;36.0.0"
  sdkmanager --licenses
  ```

**Configure:**
- `local.properties` holds `sdk.dir=…`. It is machine-specific and never committed.
- adb is `<sdk>/platform-tools/adb(.exe)` and is usually not on PATH.
- The signing key: unzip `release key.zip` (repository root), copy its `release key/debug.keystore` to `~/.android/debug.keystore` (rename the machine's own first) and check its SHA-256 is `0EB603B5…` (its `README.txt`). Every build then signs with the key of the owner's installed app, so a release build installs over it as an update (DEC-109, the owner's choice of 2026-11-27). Without it a release build fails to install over the app on the signature: stop and ask the owner, never uninstall.
  - **Doro-only alternative (the owner's main laptop):** use it when other projects on the machine sign with its own debug key and have apps on the phone, for example puja_android (cumbuckets) and morse_trainer. Replacing that key would make their installed apps impossible to update without an uninstall. Instead, keep the machine's `~/.android/debug.keystore` and copy the zip's keystore to `~/.android/doro-release.keystore`. Then add four lines to `~/.gradle/gradle.properties`: `DORO_RELEASE_STORE_FILE=<that path, forward slashes>`, `DORO_RELEASE_STORE_PASSWORD=android`, `DORO_RELEASE_KEY_ALIAS=androiddebugkey`, `DORO_RELEASE_KEY_PASSWORD=android`. Release builds then sign with `0EB603B5…`; check with `apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk`. Debug, `qa` and `benchmark` builds keep the machine's own key, so the debug test app installed from another machine has to be uninstalled once (test data only; ask the owner first).

**If `adb devices` lists nothing:**
- Check Windows Device Manager. A Xiaomi phone showing as USB ID `VID_2717&PID_FF40` is in file-transfer mode only, meaning USB debugging is off. `PID_FF48` means file transfer plus ADB.
- If the ADB interface has no driver, install `sdkmanager "extras;google;usb_driver"`.
- Accept the "Allow USB debugging?" prompt on the phone for each new computer.

**First build:** `./gradlew :app:assembleDebug` downloads Gradle 9.9.0 and the libraries, so it needs internet. The app itself never does.

**The main laptop:**
- RAM is tight (about 0.7 GB free with the Gradle daemon at 3.3 GB, Kotlin at 1.5 GB and VS Code at 2 GB), so never start a phone run that spawns a second Gradle daemon (about 3 GB) while a build run is going.
- `gh` is not installed; pushes go through Git Credential Manager. Claude Code's permission check may block a push that the owner did not ask for in that turn.

## 6. Pitfalls already solved

**Windows and shell:**
- **Git Bash path rewriting.** A bare argument like `/data/local/tmp/x` becomes a Windows path before adb sees it. Either pass the remote command as one quoted string (`adb shell "cat /data/local/tmp/x"`) or prefix the call with `MSYS_NO_PATHCONV=1`, which you need for `adb pull /sdcard/...` anyway.
- **`adb pull` with `MSYS_NO_PATHCONV=1`.** With it Git Bash converts no argument, the local path included, so `adb pull` needs a Windows-style local path (`C:/...`); a `/c/...` path fails silently.
- **CRLF.** Python on Windows writes CRLF unless you open files with `newline=''`. The repo is LF (`.gitattributes`); check with `git ls-files --eol`.
- **Lost backslashes.** Shell heredocs sent through the tool layer can lose backslashes. Write files with the file-writing tool instead.
- **Local time in Git Bash.** `TZ=Asia/Jakarta date` prints UTC, because Git Bash has no time-zone data; use `date -u -d '+7 hours'` for the owner's time (JKT, UTC+7).
- **A killed VS Code ends background jobs.** When VS Code dies, every `run_in_background` job of its session ends too; run long phone jobs detached (`nohup … & disown`), which survives it.
- **TaskStop and MSYS loops.** `TaskStop` on a background Bash task may leave an MSYS `sh` loop running. Check `ps -ef` and kill it.
- **`git worktree remove` and long paths.** On Windows `git worktree remove --force` failed with `Filename too long` on red worktrees that had been built. `rm -rf` of the folder, then `git worktree prune`, removed them cleanly, and `git worktree list` showed only the trees still in use (section 3, Owed red runs, step 6).

**Agents and verification:**
- **Workflow runs and the usage limit.** Never rewrite a workflow script with a regex: it changes the prompts, so a resume replays nothing from cache. Make a resumable run one `parallel()` call or a linear chain, or one workflow per chain: on replay, cached calls return at once, so a pipeline's later stages ask in a different order and break the positional cache. Retries do not help against a usage limit. Before relaunching a cut run, take the finished agents' results from its `journal.jsonl` and check what a cut agent already wrote (its Edit and Write calls). Use high effort, not max, for review and fix stages, and consider Sonnet for mechanical fixes.
- **Command time limit.** Agent commands time out at 10 minutes. Size device runs, and run long builds in the background.
- **Verifier refusals.** Verifiers refuse when code departs from the docs without a record. That is why the Record stage exists. Scope splits go into the SPEC rows.
- **A resume keeps a finished stage.** A resume keeps a finished stage when the tree is unchanged, so check the whole tree first, not only the red hashes (`git status --porcelain` and `git diff --stat` against the files the finished stage reported): a stage replayed from the cache does not redo work that changed or was lost since.
- **Moved test sources and stale Kotlin output.** After test files move between `src/androidTest` and `src/androidTestDebug` (or another variant source set), the incremental `compileDebugAndroidTestKotlin` output can stay stale and drop the moved classes from the test APK. Before a phone run after such a move, run `./gradlew :app:compileDebugAndroidTestKotlin --rerun` or a clean build. The `benchmark-keeps` gate needs the same care: classes left over in the `benchmark` test output keep their references in the traced rules, so after moving or deleting test sources run `./gradlew :app:compileBenchmarkAndroidTestKotlin --rerun -PtestBuildType=benchmark` before trusting its result (testing.md § 9). The standard verification compiles the `benchmark` test sources in the gate's invocation (only the `perf` and `testing` packages, `src/sharedTest` and `src/androidTestRelease`, DEC-103 (5)), so a debug-only reference there fails it; since SPEC T38 it also compiles the `qa` test sources (only `src/androidTestQa`) in an invocation of their own; it runs R8 on neither release-like test APK. After a change to those sources or to their keep rules, also run `./gradlew :app:assembleQaAndroidTest -PtestBuildType=qa` and `./gradlew :app:assembleBenchmarkAndroidTest -PtestBuildType=benchmark`, each in its own Gradle invocation (one invocation cannot select two test build types).
- **Reading JUnit XML.** A regex over the result XML that does not handle a self-closing `<testcase .../>` (a passed test) attaches the failure of the next case to the case before it; the XML itself is right. Read failures from logcat's `TestRunner: failed: <method>(<class>)` lines or with a real XML parser.

**App and test rules:**
- **Lazy settings.** `SettingsStore.settings` is shared `Lazily`. A caller outside the UI awaits `keyMode` and `settings` before deciding on a backup (DEC-94 (8)); the crash fixture uses `awaitBackupInputs`.
- **Transactions.** Open them only through `AppDatabase.transaction` (DEC-97, V37). Normalize whitespace only through `model.TextWhitespace` (DEC-24, V38), because ART's `Char.isWhitespace` counts U+180E and the JVM's does not.
- **Database handles.** Never keep a database or DAO handle across maintenance. A backup closes and reopens Room in exclusive mode, so a kept handle is closed.
- **Disk-full rollback.** On `SQLITE_FULL`, SQLite rolls the transaction back by itself, and the failing `ROLLBACK` used to hide the real error. That case is handled now; keep its tests.
- **Touch mode is device state.** Neither the Orchestrator's new process per test nor `pm clear` resets it: a key sent through the system or `Instrumentation.setInTouchMode(false)` takes the whole device out of touch mode, and compose-ui-test's touches and keys never bring it back. In touch mode a Material 3 button takes no focus, so a test that needs a focused button leaves touch mode itself. A test that leaves touch mode restores it in its own body and checks the restore (testing.md § 1; `outsideTouchMode` and `restoringTouchMode` in the instrumented tests' `ui/TouchMode.kt`).

**The phone:**
- **`pm enable` and `pm disable` are refused.** On Android 16 / HyperOS 3, `adb shell pm enable` or `pm disable` of an app's components fails with `java.lang.SecurityException: Shell cannot change component state`; testing.md M-38 says to skip and report such a step.
- **A start-screen check needs a screen recording.** `adb shell screenrecord` with its frames read by OpenCV (Python's `cv2`) catches what `screencap`, at about 0.4 s per frame, misses.

## 7. Tools in this folder

| File | Use |
|---|---|
| `workflows/doro-build-tasks.js` | The per-task pipeline of section 3. Args: `root`, `tasks`, `phone`, `runTag`, `stopRules`, `protectedPaths`, `verifyOnly`, `prior` |
| `workflows/doro-device-fix-template.js` | Fixing a phone run's failures, area by area: sequential fixers on the one phone, then two review lenses, review fixes, and the Record stage. Replace its `AREAS` with the current failure groups. Args: `root`, `evidenceDir` |
| `check-docs.js` | `node dev/claude/check-docs.js <repo>`: every Markdown file git tracks: links, anchors, DEC and Q references, leftover "pending decision" notes, and DEC-121's rules (no git-state phrase or commit hash outside HISTORY.md, the start-up budgets). Exits 1 on any problem |
| `show-id.js` | `node dev/claude/show-id.js <id> [clause] [--history]`: where an id is defined (DEC-n, Qn, Tn, Vn, Bn, I-n, L-n, M-n, P-n, FF-n, X-n, CS-n, any table-row id) and its line, or one numbered clause of it (`DEC-120 11`); `--history` searches HISTORY.md too |
| `show-id.test.js` | `node dev/claude/show-id.test.js`: show-id.js's self-test (synthetic rows and the real docs) |
| `journal-report.js` | `node dev/claude/journal-report.js <run>/journal.jsonl`: one line per agent result of a workflow run |
| `phone-cooldown.sh` | `sh dev/claude/phone-cooldown.sh [limit_C=44] [max_wait_min=15]`: waits until the phone's hottest live CPU sensor is at or below the limit (DEC-108). Run it before every perf job and archive its line. Exit 0 cool, 1 still warm, 2 no reading |
| `usage-sum.js` | `node dev/claude/usage-sum.js <transcript workflows dir> [main transcript]`: token use per workflow run |

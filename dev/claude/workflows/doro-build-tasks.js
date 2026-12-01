export const meta = {
  name: 'doro-build-tasks',
  description: 'Build SPEC.md tasks in order: stop-rule check, implement with red evidence, 3-lens review, verified fixes with device reruns, docs record of departures, fresh verification + local commit, one repair round on refusal',
  phases: [
    { title: 'Implement', detail: 'one implementer per task: stop rule, code and tests, device runs, red evidence' },
    { title: 'Review', detail: 'fidelity, correctness, security/quality lenses' },
    { title: 'Fix', detail: 'verified fixes, verification green, device tests rerun after code changes' },
    { title: 'Record', detail: 'triage departures from the docs: record legitimate ones, send shortcuts back to code' },
    { title: 'Verify', detail: 'fresh verification and device reruns, red evidence check, SPEC status flip, local commit; one repair round on refusal' },
  ],
}

// The per-task build pipeline. How to launch, resume and recover a run: dev/claude/HANDOFF.md section 3 (Build pipeline).
//
// Recommended use: ONE task per run, so the main session checks each commit (and any stop rule) before it starts the next.
// Before any run, the main session makes the checks of HANDOFF section 3 ("Before any run"): nothing uncommitted but the
// protected paths (and, for a verifyOnly run, that task's own work), SPEC.md committed with the task's row, no red.applied
// marker under build/chain, and no other session that stages, commits or edits SPEC.md while the run is in progress or waits
// for its resume (the verifier refuses to flip the status cell while SPEC.md holds another change).
//
// args (pass real JSON values, not strings):
//   root            Required. Absolute repo path with forward slashes and no trailing slash, e.g. 'C:/claude/DoroOrganizer',
//                   whose folder names use only letters, digits, '.', '_' and '-' (it goes into shell commands).
//   tasks           A non-empty list of SPEC.md §T ids in build order, e.g. ['T32']; one per run is the recommended use (above).
//   phone           false (default): no phone. Agents never use adb and never run a Gradle task that reaches a device,
//                     instrumented tests only compile, and the device tests (and any device red run) wait for a later phone run.
//                   'attended': the owner is at the phone and may tap a first-install popup.
//                   'unattended': the owner is away. The four test packages (com.doro.organizer.debug, its .test app,
//                     androidx.test.orchestrator, androidx.test.services) are installed and ~/.gradle/gradle.properties sets
//                     android.injected.androidTest.leaveApksInstalledAfterRun=true, so no popup is expected; agents never
//                     install a new package.
//                   true is read as 'attended', its meaning before the modes existed.
//                   In both phone modes the main session sets stay_on_while_plugged_in to 7 before the run and back to 0 after
//                   it (no agent changes it). Agents reach the phone only through :app:connectedDebugAndroidTest and read-only
//                   adb commands, touch only the four test packages, never com.doro.organizer (DEC-15), and never uninstall
//                   anything. Before every device run they check that the APKs are the .debug ones and that the phone is the
//                   only device; they size each Gradle device run to about 8 minutes, give a run at most three attempts and
//                   retry only after a USB loss (attended: or a missed install popup; never a real test failure, and a failure
//                   before a cut stays a failure), copy every run's results and logcat into a new evidence folder, and list the
//                   tests a lost phone kept from running in phone_tests_not_run instead of failing the task on that alone.
//   runTag          Required. Folder name of this run's evidence, build/chain/<runTag>/<task>/ (build/ is git-ignored): red.patch,
//                   red.sha256, red.tests.sha256, red.expected, red-backup/, red_evidence.json, one folder per device run,
//                   <stage>-<n>/, with its results, Gradle output and logcat, and one per red run, <stage>-red-<kind>-<n>/.
//                   For verifyOnly, pass the runTag of the run that built the task, so the verifier finds its red evidence.
//   stopRules       Optional, e.g. { T32: 'the platform cannot do X' }, not for a verifyOnly task. The implementer checks the
//                   condition before it changes anything; when it holds (or cannot be checked), the implementer changes
//                   nothing, and the run stops, commits nothing and reports stop_rule_triggered.
//   protectedPaths  Optional, default []. Repo-relative files or folders, without wildcards (one trailing '/' is dropped), that
//                   no agent edits, stages or commits (for example a doc another session is editing); every prompt names them,
//                   and the verifier's staged-file check, git add and git reset match them ignoring case. Only a docs-checker
//                   failure they cause is waived. Never SPEC.md (the verifier flips its status cell: start the run with SPEC.md
//                   committed), code or build files (app/, build-logic/, config/, gradle/, the root Gradle files) or build/.
//   verifyOnly      Optional task ids, each also in tasks, whose work from an earlier run is in the working tree: only a fresh
//                   verification and the commit.
//   prior           Optional { T24: ['major finding text', ...] }: the earlier run's critical and major findings, for a
//                   verifyOnly task.
//
// Returns { tasks, phone, runTag, evidence, done, stopped, results }. Every result has task, passed (true only with a commit
// hash), commit, failures, concerns, red_evidence (null for a verifyOnly task), red_evidence_check, phone_tests_not_run (with
// any device red run still owed), stop_rule_triggered, stop_rule_check and device_tests; a task that went through the
// stages also has the stage counts, reviews_missing and first_refusal. The run stops after a task that owes a device red
// run, and in a phone mode after a task whose verifier left device tests not run, so the main session sees them before the
// next task. It reruns the tests left unrun before the next task; an owed red run may wait, because the main session does it
// in a worktree at the task's commit (HANDOFF section 3, "Owed red runs").

const A = args || {}
const ROOT = A.root   // required: the absolute repo path, e.g. 'C:/claude/DoroOrganizer'
const TASKS = A.tasks || []
const PHONE = A.phone === true ? 'attended' : (A.phone || false)
const RUN_TAG = A.runTag
const STOP_RULES = A.stopRules || {}
// One trailing '/' of a protected folder ("docs/images/") is dropped: git excludes the folder with everything in it either way.
const PROTECTED = Array.isArray(A.protectedPaths) ? A.protectedPaths.map(x => typeof x === 'string' ? x.replace(/\/$/, '') : x) : (A.protectedPaths || [])
const VERIFY_ONLY = A.verifyOnly || []
const PRIOR = A.prior || {}
const own = (map, key) => Object.prototype.hasOwnProperty.call(map, key)   // a task id such as "constructor" must not read Object.prototype

function argProblems() {
  const isMap = v => typeof v === 'object' && v !== null && !Array.isArray(v)
  const isTextList = v => Array.isArray(v) && v.every(x => typeof x === 'string' && x.length > 0)
  const isFolderName = v => typeof v === 'string' && /^[A-Za-z0-9._-]+$/.test(v) && !/^\.+$/.test(v)   // task ids and runTag name folders
  const isRepoRoot = v => typeof v === 'string' && /^([A-Za-z]:)?(\/[A-Za-z0-9._-]+)+$/.test(v) && !v.split('/').some(s => /^\.+$/.test(s))   // goes into shell commands, some unquoted
  const inTasks = t => Array.isArray(TASKS) && TASKS.includes(t)
  const p = []
  if (!isRepoRoot(ROOT)) p.push('root is required: the absolute repo path with forward slashes and no trailing slash, e.g. "C:/claude/DoroOrganizer", whose folder names use only letters, digits, ".", "_" and "-"')
  if (!(Array.isArray(TASKS) && TASKS.length > 0 && TASKS.every(isFolderName) && new Set(TASKS).size === TASKS.length)) p.push('tasks must be a non-empty array of distinct SPEC.md task ids, e.g. ["T32"]')
  if (![false, 'attended', 'unattended'].includes(PHONE)) p.push('phone must be false, "attended" or "unattended" (true means "attended")')
  if (!isFolderName(RUN_TAG)) p.push('runTag is required: a folder name of letters, digits, ".", "_" or "-", e.g. "n27"')
  if (!(isTextList(VERIFY_ONLY) && VERIFY_ONLY.every(inTasks))) p.push('verifyOnly must be an array of ids that are also in tasks')
  if (!(isMap(STOP_RULES) && Object.keys(STOP_RULES).every(t => inTasks(t) && !(Array.isArray(VERIFY_ONLY) && VERIFY_ONLY.includes(t)) && typeof STOP_RULES[t] === 'string' && STOP_RULES[t].length > 0))) {
    p.push('stopRules must map ids in tasks, not in verifyOnly (only the implementer checks a stop rule), to condition texts')
  }
  // Each protected path goes into a double-quoted git pathspec, where * ? [ ] are wildcards and an empty, "." or ".." segment
  // widens it ("." alone excludes everything from the commit).
  const isRepoPath = x => !/["\\:$`*?[\]\n\r]/.test(x) && x.split('/').every(s => s !== '' && s !== '.' && s !== '..')
  // The verifier commits the task's code and flips SPEC.md's status cell, and agents write their evidence under build/:
  // excluding any of them would drop the task's work from its commit. The first segment is compared ignoring case, as NTFS
  // and the icase excludes of STAGE_EXCLUDES match it.
  const UNPROTECTABLE = ['spec.md', 'app', 'build-logic', 'config', 'gradle', 'build', 'build.gradle.kts', 'settings.gradle.kts', 'gradle.properties', 'gradlew', 'gradlew.bat']
  if (!(isTextList(PROTECTED) && PROTECTED.every(isRepoPath))) {
    p.push('protectedPaths must be an array of repo-relative paths with forward slashes and no wildcards, e.g. ["docs/future-features.md"]')
  } else if (PROTECTED.some(x => UNPROTECTABLE.includes(x.split('/')[0].toLowerCase()))) {
    p.push('SPEC.md and code cannot be protected; start the run with SPEC.md committed (protectedPaths may not name SPEC.md, app/, build-logic/, config/, gradle/, build/ or a root Gradle file: ' + PROTECTED.filter(x => UNPROTECTABLE.includes(x.split('/')[0].toLowerCase())).join(', ') + ')')
  }
  if (!(isMap(PRIOR) && Object.values(PRIOR).every(isTextList))) p.push('prior must map task ids to arrays of finding texts')
  return p
}
const BAD_ARGS = argProblems()
if (BAD_ARGS.length) throw new Error('doro-build-tasks: bad args: ' + BAD_ARGS.join('; '))

const EVID = ROOT + '/build/chain/' + RUN_TAG   // this run's evidence, one folder per task; build/ is git-ignored
const REVERIFY_NOTE = 'Implementation, review and fixes for this task were done in an earlier run and are in the working tree; the lead has since addressed the earlier refusal. Re-verify everything from scratch.'
const CHECKER = 'node "' + ROOT + '/dev/claude/check-docs.js" "' + ROOT + '" (must end with ALL CHECKS PASSED)'
// icase: git matches pathspecs by case even with core.ignorecase=true, while an agent on NTFS takes a miscased protected path
// ("readme.md") for the real file, so a case-sensitive exclude would let step 7c stage and commit README.md.
const STAGE_EXCLUDES = ['docs'].concat(PROTECTED).map(p => '":(exclude,icase)' + p + '"').join(' ')

const PHONE_TEXT = !PHONE
  ? 'NO PHONE (phone: false): never use adb, and never run a Gradle task that reaches a device (any install*, uninstall*, connected* or device* task): the phone may be on USB anyway, with the owner\'s release app and its real notes (DEC-15). Instrumented tests must compile (:app:assembleDebugAndroidTest) and will run on the owner\'s phone later: list the device tests your stage would have run in phone_tests_not_run, each with the reason "no phone".'
  : [
      PHONE === 'attended'
        ? 'PHONE (attended): the owner\'s phone is on USB, and the owner is at it and may tap a first-install popup (HyperOS asks only for a package that is not installed yet; dev/claude/HANDOFF.md sections 4.2 and 4.3).'
        : 'PHONE (unattended): the owner\'s phone is on USB and the owner is away, so nobody can tap a popup. The four test packages (com.doro.organizer.debug, com.doro.organizer.debug.test, androidx.test.orchestrator, androidx.test.services) are installed and ~/.gradle/gradle.properties sets android.injected.androidTest.leaveApksInstalledAfterRun=true, so Gradle only updates them and no popup is expected. Never install a new package. Before your first device run, check both, read-only: "$adb" shell "pm list packages com.doro.organizer.debug; pm list packages androidx.test" must list all four, and grep -c "^android.injected.androidTest.leaveApksInstalledAfterRun=true" ~/.gradle/gradle.properties must print 1 or more; never read that file in any other way (SECRETS above: it may hold the release key\'s passwords, DEC-109). If either check fails, run no device test, because a fresh install would wait for a tap.',
      'PHONE RULES: never touch com.doro.organizer, the owner\'s release app with real notes (DEC-15), nor any other app: device runs touch only the four test packages. Gradle reaches the phone only through :app:connectedDebugAndroidTest, with the test filter and the notAnnotation argument of DEVICE RUNS and no other -P argument: never run an install*, uninstall* or other connected* or device* task (uninstallAll would remove com.doro.organizer with its notes), and never pass an android.injected.* or android.experimental.* property (android.experimental.testOptions.uninstallIncompatibleApks uninstalls on a signature clash). Use adb only for devices -l, wait-for-device, logcat (clearing the main and system buffers, and the stream of DEVICE RUNS) and the read-only shell checks named here; never adb install, uninstall, push, pull, reboot or root, and no shell command that changes anything (pm clear, am start, rm, settings put). Never uninstall anything. Never change a setting: the main session sets stay_on_while_plugged_in to 7 before this run and back to 0 after it, never an agent. Only the implementer, the fixer, the code fixer, the repairer and the verifier run device tests, one Gradle run at a time; reviewers and the recorder never use adb. Never run the perf job (connectedBenchmarkAndroidTest with the PerfTest annotation): perf runs only on a cool phone out of its case, with the owner (DEC-108, testing.md section 8). A task that adds a perf test compiles it here, the debug run skips it (PerfRecorder), and its SPEC.md row says when it is measured. Every device run passes "-Pandroid.testInstrumentationRunnerArguments.notAnnotation=com.doro.organizer.testing.PerfTest,com.doro.organizer.testing.RealBiometric": a RealBiometric test waits 60 s for a finger and fails, so a RealBiometric test of the task goes to phone_tests_not_run with the reason "needs the owner\'s finger".',
      'DEVICE RUNS: only targeted subsets, the task\'s device tests, each Gradle run sized to finish within about 8 minutes (give the Bash call timeout 600000; agent commands time out at 10 minutes); split big classes with tests_regex (CrashSafetyTest by flow; HANDOFF section 4.3). Each device run, with "$adb" = <sdk.dir of local.properties>/platform-tools/adb.exe (shell variables do not survive between Bash calls: set adb, d and ANDROID_SERIAL in every call that uses them):',
      '  1. In a call of its own, build the APKs of the tree as it is now (for a red run: with red.patch applied): ./gradlew :app:assembleDebug :app:assembleDebugAndroidTest. Then grep -cF \'"applicationId": "com.doro.organizer.debug"\' app/build/outputs/apk/debug/output-metadata.json and grep -cF \'"applicationId": "com.doro.organizer.debug.test"\' app/build/outputs/apk/androidTest/debug/output-metadata.json must each print 1. Otherwise the run could install over com.doro.organizer and clear its notes: run no device test, and report that as a failure.',
      '  2. "$adb" devices -l must list exactly one device, the phone, as "device": note its serial and transport_id, and export ANDROID_SERIAL=<serial> in every later call of the run (adb and the connected test task both honour it). Another device attached (a second phone, a tablet, adb over Wi-Fi): run no device test and report it. The phone missing, offline or unauthorized: wait up to 90 s (timeout 90 "$adb" wait-for-device); if it does not come back, that is a failed attempt (RETRIES).',
      '  3. d="' + EVID + '/<task>/<stage>-<n>": your stage name is given in your instructions, and n is one more than the highest n of the task\'s "<stage>-<n>" folders already there (1 when there is none), retries included, so that no run writes into an existing folder (a resumed or repeated stage continues the count). mkdir -p "$(dirname "$d")", then mkdir "$d", which must succeed; rm -rf "' + ROOT + '/app/build/outputs/androidTest-results/connected" so that a run that fails early leaves no stale results.',
      '  4. In one Bash call, from the repo root (cd "' + ROOT + '"): "$adb" logcat -b main -b system -c (never clear the crash buffer: it keeps the owner\'s release-app crash records); stream timeout 590 "$adb" logcat -v threadtime -b main,system,crash > "$d/logcat.txt" in the background (the timeout ends the stream before the call\'s 10-minute limit, even if the call is killed); run ./gradlew :app:connectedDebugAndroidTest with the filter ("-Pandroid.testInstrumentationRunnerArguments.class=<Class,Class#method>" or "-Pandroid.testInstrumentationRunnerArguments.tests_regex=<regex>") and the notAnnotation argument, its output in "$d/gradle.txt"; stop the stream; cp -r app/build/outputs/androidTest-results/connected "$d/results".',
      '  5. Compare the counts in the result XML with the tests you meant to run: JUnit can reject a whole class (for example a @Test that returns a value), which leaves it out of the XML while Gradle exits 0 (HANDOFF section 4.3).',
      'RETRIES AND A LOST PHONE: at most three attempts per run, and a new attempt only after a USB loss: "device offline", "no devices/emulators found", "device unauthorized", "device \'<serial>\' not found", or a phone that stays missing through the wait of step 2. "Test run failed to complete", ShellCommandUnresponsiveException, and an InstallException or DeviceException that names the connection count as a USB loss only when "$adb" devices -l right afterwards shows the phone missing, offline or with a new transport_id; otherwise they are a real failure (a hung test looks the same): find the last "TestRunner: started:" in logcat.txt and its cause.' + (PHONE === 'attended' ? ' Attended only: INSTALL_FAILED_USER_RESTRICTED (an install popup the owner missed) may also be retried, within the same three attempts.' : '') + ' Before a retry, and before you list a test as not run, read the cut attempt\'s gradle.txt, logcat.txt ("TestRunner: failed:") and any result XML: a test that failed there with an assertion or an exception before the cut is a real failure whatever a later attempt shows, and you report it with its attempt folder. Only a test without a result in any attempt counts as not run. Never retry a real test failure: find its cause. The phone is lost when the third attempt of a run fails on a USB loss: start no more device runs in your stage, finish the rest (the JVM checks), and list every device test you did not run, and any red run left undone, in phone_tests_not_run with the reason. The same holds when the phone itself blocks the run: a package or the property missing in unattended mode; an install the phone refuses (INSTALL_FAILED_USER_RESTRICTED, a popup nobody tapped' + (PHONE === 'attended' ? ', on the third attempt' : '') + '; INSTALL_FAILED_UPDATE_INCOMPATIBLE, test packages signed with another machine\'s key: never uninstall); or the screen off or locked (check read-only: adb shell "dumpsys power | grep -i wakefulness" and adb shell "dumpsys window | grep -i keyguard"). None of these is a code defect, so change no code or test for them. A lost phone alone never fails the task.',
    ].join('\n')

const ENV = [
  'PROJECT: "Doro Organizer", a fully offline Android notepad. Repo: ' + ROOT + ' (git; agents commit locally and NEVER push; the owner decides when to push to GitHub). Build contract: SPEC.md (caveman encoding, FORMAT.md). Design: docs/*.md; docs/decisions.md wins over everything; CLAUDE.md rules apply. Tasks marked x in SPEC.md §T are built and committed; read their code instead of re-deriving it.',
  'MACHINE: see dev/claude/HANDOFF.md (Machine setup). JDK 21; the Android SDK path is in local.properties (never commit it); use ./gradlew (Gradle 9.9.0 wrapper). adb lives in <sdk>/platform-tools and may not be on PATH. On Windows use Git Bash and pass every adb shell command as ONE quoted string, because Git Bash rewrites bare /data/... arguments into Windows paths.',
  'CLAUDE.md: read it from disk under ' + ROOT + ' (an injected copy may be stale). dev/claude/HANDOFF.md: read only the sections your stage needs (3 the pipeline, 4 phone testing, 5 machine setup, 6 pitfalls), not the whole file, and never dev/claude/HISTORY.md, which holds history only (DEC-121). Package root is com.doro.organizer.',
  'SECRETS (DEC-109): never read, print, copy or edit ~/.gradle/gradle.properties, a keystore or a key archive, and never run ./gradlew properties (it prints every property, that file\'s too) or a build with --debug: the file may hold the release key\'s passwords, which never pass through an agent. The only allowed touch is the count-only grep -c of the unattended phone check. A recursive search (grep -r, rg, find) over ~/.gradle or any folder above it reads that file too: search library sources only under ~/.gradle/caches/.',
  PHONE_TEXT,
  PROTECTED.length
    ? 'PROTECTED PATHS: ' + PROTECTED.join(', ') + '. No agent edits, creates, deletes, stages or commits them; another session may be changing them. A docs-checker failure that names only them is not yours to fix: leave it and report it (concerns, or spec_issues where your report has no concerns). Any other check they make fail is a real failure.'
    : '',
  'QUALITY BAR (owner: "when reviewing code, I expect quality"): production-grade Kotlin; exact names from the decisions.md component table and the docs; small focused files; no dead code; no TODO stubs for behavior inside the task scope; comments only where a rule is not obvious, citing DEC-nn or SPEC V<n>; every test asserts real behavior, deterministic and hermetic (FakeAppTime, no sleeps).',
  'EFFICIENCY (hard account usage limit): read files in parallel, Grep docs for the sections you need instead of reading whole docs, batch edits. An interrupted earlier attempt may have left partial work in the tree: inspect git status and git diff first, and continue only from changes to this task\'s own files; leave every other change alone, it may be another session\'s.',
  'INTERRUPTED RED RUN: a red run that was cut may have left its red.patch applied. If any ' + ROOT + '/build/chain/*/*/red.applied exists (any task, any runTag), then before anything else (a stop-rule check too: this does not count as a change for it) the implementer, a fixer, the repairer or the verifier handles each such marker from the repo root, with the files of the marker\'s folder: if git apply -R --check its red.patch passes and git apply --check fails, the patch is applied: git apply -R it, then check its red.sha256 (sha256sum -c); if git apply --check passes and git apply -R --check fails, the patch is not applied (the cut came before the apply or after the reversal): change no file. In both cases delete the marker. If both checks pass or both fail, the files have changed since that red run: change nothing, keep the marker, never copy its red-backup/ onto the tree (that would silently undo every later change to those files), do no other work, and report it (in failures, or in spec_issues with green false). A reviewer or the recorder only reports a marker.',
  'GIT SAFETY: never run git stash, git reset --hard, git clean, or git checkout or git restore over files you did not change: the working tree holds this task\'s uncommitted work and may hold another session\'s.',
  'DOCS AHEAD OF CODE: the docs may already describe tasks whose SPEC.md rows are still open (T28 to T31 were recorded together before T28 was built). Build only what the SPEC.md row of this task names. A part of a cited section that a later open row owns (for T28 to T31: DEC-111 belongs to T29, DEC-112 and DEC-110 (4) to T30, DEC-113 to T31) is neither built before its task, nor reported missing, nor recorded as a departure: it stays in the docs as written.',
].filter(Boolean).join('\n')

const VERIFY_CMDS = 'Standard verification (all must pass): ./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug :app:assembleDebugAndroidTest :app:verificationGates, plus ./gradlew :app:checkBenchmarkLibraryKeeps -PtestBuildType=benchmark in a Gradle invocation of its own (the benchmark-keeps gate, DEC-103 (6): that task exists only with this property, testing.md section 9), plus ./gradlew :app:compileQaAndroidTestKotlin -PtestBuildType=qa in a Gradle invocation of its own (the qa test APK sources: ReleaseSmokeTest with L-57, DEC-117), plus sh config/check-schemas.sh, plus every check the task itself introduces.'

const RECORD_RULES = `HOW TO RECORD A DEPARTURE (docs must describe the code that ships):
- Amend the section that owns the topic (CLAUDE.md doc table: architecture, data-layer, ui, security, db-lifecycle, testing). If it changes a rule, a component name or a signature that decisions.md states, amend that DEC row or the component table in docs/decisions.md in place, in its existing table style; a genuinely new rule takes the next free DEC number of its block. Never renumber, never open owner questions.
- Scope moved to a later task: edit only the task text of the two SPEC.md §T rows (current row says what moved and where, e.g. "(X → T14)"; target row gains X), caveman encoding per FORMAT.md; never touch a status cell, §V or §B.
- The banned-dependency lists in security.md § 9.3 and testing.md must stay byte-identical (BannedDependenciesTest compares them).
- Run the docs checker: ${CHECKER}.${PROTECTED.length ? ' If it fails only on a protected path (another session\'s work in progress), that failure is not yours to fix: still commit your files, and report it (concerns, or spec_issues where your report has no concerns).' : ''} Before committing, git diff HEAD -- <each file you changed> must show only this task's record edits: git commit takes the whole file, so a file that also holds another change (another session's work in progress) is not committed; report it (concerns, or spec_issues where your report has no concerns) and leave it. Then commit ONLY the doc files you changed, named one by one in the pathspec so that code is never swept in (never a folder such as docs/: git commit with a folder commits every changed file in it, another session's too): git commit -m "docs: record <task> implementation details" -m "<one paragraph: what was recorded and why>" -m "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>" -- <the changed files among docs/, SPEC.md, CLAUDE.md>. Never push.`

// Red evidence: a patch that removes only the fix must make the covering tests fail (HANDOFF section 3).
function redRules(t, stage) {
  const dir = EVID + '/' + t
  const device = PHONE
    ? `device ones follow DEVICE RUNS with the stage name "${stage}-red-device"`
    : 'device ones cannot run without the phone'
  return `RED EVIDENCE for ${t}. Needed when ${t} fixes behaviour the app already has (a bug fix) or adds a check that must catch something (a gate, a guard, an architecture or lint rule): it proves that the covering tests fail without the fix. Do it once the work is green, running every command from the repo root (cd "${ROOT}"; red.patch and the sha256 files hold paths relative to it):
1. mkdir -p "${dir}". Before you touch any other file, name the files the fix lives in (for a check: the files the defect goes into) and the covering tests (for a check: also the check's own source files). Record their sha256: sha256sum <the fix files that exist> > "${dir}/red.sha256" and sha256sum <the covering test files> > "${dir}/red.tests.sha256". Copy the fix files into a fresh "${dir}/red-backup/" (rm -rf it first), keeping their paths.
2. Write "${dir}/red.patch" without editing the working files: edit copies in a fresh "${dir}/red-work/" and diff each against its backup, diff -u --label a/<path> --label b/<path> "${dir}/red-backup/<path>" "${dir}/red-work/<path>" (a file the patch creates: --label /dev/null --label b/<path> /dev/null <its copy>), or write the hunks by hand. It removes ONLY the fix; for a check, it adds only the defect the check must catch; the covering tests stay as they are. git apply --check "${dir}/red.patch" must pass, and git apply --numstat --summary "${dir}/red.patch" must list only backed-up files and files it creates.
3. Write "${dir}/red.expected": each covering test or check, and the failure it must show without the fix (an assertion about the fixed behaviour, or the check's own failure message).
4. Create the marker "${dir}/red.applied", then git apply "${dir}/red.patch".
5. Run the covering tests with the patch applied (JVM, device, or the check's own Gradle task), each run in a new folder "${dir}/${stage}-red-<kind>-<n>/" (kind jvm, gate or lint; n one more than the highest there, 1 when there is none) with its Gradle output in gradle.txt and its report: the JVM result XML (app/build/test-results/testDebugUnitTest), app/build/reports/lint-results-debug.xml, or the check's own output; ${device}. They must FAIL as red.expected says, never on a compile error or an unrelated crash. A device red run that cannot run (no phone, or the phone was lost) is owed (below): while the patch is applied, compile it instead, ./gradlew :app:assembleDebugAndroidTest with its output in gradle.txt of a new "${dir}/${stage}-red-compile-<n>/" folder, which must end in BUILD SUCCESSFUL.
6. git apply -R "${dir}/red.patch" (if that fails, copy the files back from red-backup/ and delete the files the patch created), then sha256sum -c "${dir}/red.sha256" > "${dir}/red.sha256.check": every file must say OK, and every file the patch created must be gone. Only then delete red.applied. Copy red.patch, red.sha256, red.tests.sha256, red.expected and red.sha256.check into each red run folder. Never undo a red state with git checkout, git restore or git stash: they bring back the last commit, which lacks this task's uncommitted work.
7. A covering test that passes with the patch applied does not prove the fix: strengthen the test and run red again from step 1.
8. Write the red_evidence you return, as JSON, to "${dir}/red_evidence.json".
red_evidence.kind: "red" when the covering tests that could run failed as expected; "pending: device red run not done" when every covering test is a device test and the phone is absent or lost (do every step anyway, with the compile of step 5 in place of the run, so the main session can run it later); "not applicable: new behaviour" when ${t} only adds behaviour the app does not have yet (name the tests that cover it); "not done" with the reason otherwise. red_evidence.owed_red_runs: every device red run still owed, as "red: <Class or Class#method>: <reason>", which you also list in phone_tests_not_run; empty when none.`
}

const NOT_RUN = { type: 'array', items: { type: 'string' }, description: 'every device test (Class or Class#method) your stage needed but did not run on the phone, and every device red run still owed ("red: <test>: <reason>"), each with the reason (no phone, phone lost, a package missing, another device attached, needs the owner\'s finger); empty when everything ran' }
const VERIFICATION = { type: 'array', items: { type: 'string' }, description: 'each command run and its final result; each device run with its filter, attempts, counts, the failing tests of every attempt and its evidence folder' }
const RED_SCHEMA = {
  type: 'object',
  properties: {
    kind: { type: 'string', enum: ['red', 'pending: device red run not done', 'not applicable: new behaviour', 'not done'] },
    reason: { type: 'string', description: 'what the fix fixes (or the check catches) and the failure expected without it; or why the task only adds new behaviour; or why the red run is pending or not done' },
    patch: { type: 'string', description: 'path of red.patch; empty when there is none' },
    files: { type: 'array', items: { type: 'string' }, description: 'every file red.patch touches, with its sha256 before the red run' },
    failing_tests: { type: 'array', items: { type: 'string' }, description: 'each covering test that failed with red.patch applied, with its failure message' },
    covering_tests: { type: 'array', items: { type: 'string' }, description: 'the tests that cover the fix, the check or the new behaviour' },
    sha256_check: { type: 'string', description: 'outcome of sha256sum -c after reversing red.patch: every file OK, or what differed' },
    evidence: { type: 'array', items: { type: 'string' }, description: 'the red run folders under build/chain (<stage>-red-<kind>-<n>)' },
    owed_red_runs: { type: 'array', items: { type: 'string' }, description: 'every device red run still owed, "red: <Class or Class#method>: <reason>" (also in phone_tests_not_run); empty when none' },
  },
  required: ['kind', 'reason', 'patch', 'files', 'failing_tests', 'covering_tests', 'sha256_check', 'evidence', 'owed_red_runs'],
}
const IMPL_SCHEMA = {
  type: 'object',
  properties: {
    stop_rule_triggered: { type: 'string', description: 'exactly "" (never "n/a", "none" or "no") unless the task\'s stop rule holds or cannot be checked; then the reason with its evidence, and nothing was changed' },
    stop_rule_check: { type: 'string', description: 'how the stop rule was checked and what was found; exactly "" when the task has none' },
    files_changed: { type: 'array', items: { type: 'string' } },
    tests_added: { type: 'array', items: { type: 'string' } },
    verification: VERIFICATION,
    green: { type: 'boolean' },
    device_tests: { type: 'array', items: { type: 'string' }, description: 'the task\'s device tests: instrumented test classes or Class#method that the task adds or changes, plus existing ones that cover the production code it changes' },
    phone_tests_not_run: NOT_RUN,
    red_evidence: RED_SCHEMA,
    spec_issues: { type: 'array', items: { type: 'string' }, description: 'every place the code departs from SPEC.md or the docs (names, signatures, behavior, file locations, test ids, scope), and docs defects, contradictions or infeasible points found, each with the choice made' },
    notes_for_reviewers: { type: 'string' },
  },
  required: ['stop_rule_triggered', 'stop_rule_check', 'files_changed', 'tests_added', 'verification', 'green', 'device_tests', 'phone_tests_not_run', 'red_evidence', 'spec_issues', 'notes_for_reviewers'],
}
const REVIEW_SCHEMA = {
  type: 'object',
  properties: {
    findings: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          id: { type: 'string' },
          severity: { type: 'string', enum: ['critical', 'major', 'minor'] },
          location: { type: 'string', description: 'file:line' },
          problem: { type: 'string', description: 'what is wrong and why (cite doc section, DEC-nn, SPEC V<n> or platform fact)' },
          fix: { type: 'string', description: 'concrete change' },
        },
        required: ['id', 'severity', 'location', 'problem', 'fix'],
      },
    },
    verdict: { type: 'string' },
  },
  required: ['findings', 'verdict'],
}
const FIX_SCHEMA = {
  type: 'object',
  properties: {
    applied: { type: 'array', items: { type: 'string' } },
    rejected: { type: 'array', items: { type: 'string' }, description: 'finding id with reason' },
    verification: VERIFICATION,
    green: { type: 'boolean' },
    spec_issues: { type: 'array', items: { type: 'string' } },
    device_tests: { type: 'array', items: { type: 'string' }, description: 'instrumented tests (Class or Class#method) you added or changed; they join the task\'s device tests' },
    phone_tests_not_run: NOT_RUN,
    red_redone: { type: 'boolean', description: 'true only when you redid the red run in this stage; red_evidence then holds its new evidence' },
    red_evidence: Object.assign({}, RED_SCHEMA, { description: 'only when red_redone is true; omit otherwise' }),
  },
  required: ['applied', 'rejected', 'verification', 'green', 'spec_issues', 'device_tests', 'phone_tests_not_run', 'red_redone'],
}
const RECORD_SCHEMA = {
  type: 'object',
  properties: {
    recorded: { type: 'array', items: { type: 'string' }, description: 'departure -> where it was recorded (file § and DEC-nn if any)' },
    scope_moves: { type: 'array', items: { type: 'string' }, description: 'part -> target task' },
    must_fix_in_code: {
      type: 'array',
      items: {
        type: 'object',
        properties: {
          location: { type: 'string' },
          change: { type: 'string', description: 'what the code must do, citing the doc section / DEC-nn / V<n>' },
          reason: { type: 'string', description: 'why the docs are right and feasible here' },
        },
        required: ['location', 'change', 'reason'],
      },
    },
    checker: { type: 'string', description: 'last line of the docs checker output' },
    commit: { type: 'string', description: 'short hash of the docs commit, empty if nothing recorded' },
    concerns: { type: 'array', items: { type: 'string' }, description: 'what the verifier and the main session should know, such as a docs-checker failure caused only by a protected path; empty when none' },
  },
  required: ['recorded', 'scope_moves', 'must_fix_in_code', 'checker', 'commit', 'concerns'],
}
const VERIFY_SCHEMA = {
  type: 'object',
  properties: {
    passed: { type: 'boolean', description: 'true only when every check passed and the commit was made (commit holds its short hash)' },
    verification: VERIFICATION,
    commit: { type: 'string', description: 'the short hash of the commit you made (git rev-parse --short HEAD), nothing else; empty if not committed' },
    unfixed_major_findings: { type: 'array', items: { type: 'string' } },
    failures: { type: 'array', items: { type: 'string' }, description: 'every reason for refusing, each concrete enough to act on (file:line, command output, missing record)' },
    concerns: { type: 'array', items: { type: 'string' } },
    phone_tests_not_run: NOT_RUN,
    red_evidence_check: { type: 'string', description: 'what you checked of the red evidence and what you found' },
  },
  required: ['passed', 'verification', 'commit', 'unfixed_major_findings', 'failures', 'concerns', 'phone_tests_not_run', 'red_evidence_check'],
}

const LENSES = [
  { key: 'fidelity', text: 'FIDELITY AND COMPLETENESS: does the code implement every requirement of this task exactly as SPEC.md (task row, cited V<n> and I.*), docs/decisions.md and the cited doc sections specify? Missing behavior, deviations, wrong names or signatures versus the docs, scope creep into later tasks, tests that testing.md assigns to this task missing or asserting the wrong thing.' },
  { key: 'correctness', text: 'CORRECTNESS AND ROBUSTNESS: bugs, edge cases (empty, null, limits, time zones, process death), coroutine and dispatcher misuse, transactions, error handling, resource leaks, Android lifecycle, API-level compatibility for minSdk 28 (NewApi), Gradle/AGP 9 configuration mistakes, R8/manifest correctness, performance pitfalls.' },
  { key: 'security-quality', text: 'SECURITY, DATA SAFETY AND CODE QUALITY: SPEC V1 (no user data in logs or exception messages, redacted toString), V2 (bound SQL only), V3/V16 (engine, keys and secrets handling, zeroing), V28/V29 (manifest, permissions, backup rules), V33 (layering), test quality (meaningful assertions, determinism, hermetic, no flakiness), maintainability, naming, dead code, duplication.' },
]

function implPrompt(t) {
  const rule = own(STOP_RULES, t) ? STOP_RULES[t] : ''
  return `ROLE: implementer of SPEC.md task ${t} for Doro Organizer.

${ENV}

${rule
    ? `STOP RULE for ${t} (from the main session): "${rule}". Check it FIRST, before you change any file (handling an interrupted red run under INTERRUPTED RED RUN comes before it and does not count as a change). If it holds, or you cannot check it now (for example it needs the phone and there is none), leave the tree as you found it after any such reversal (delete any probe you wrote; git status must show what it showed then) and return at once: stop_rule_triggered = the reason with its evidence, stop_rule_check = how you checked, files_changed, tests_added and device_tests empty, green false, red_evidence kind "not done". The run then stops and nothing is committed. If it does not hold, say in stop_rule_check how you checked it, return stop_rule_triggered as exactly "" and go on; if the work shows later that it holds after all, undo your own changes (only yours) and return the same way.`
    : `${t} has no stop rule: return stop_rule_triggered and stop_rule_check as exactly "".`}

READ: SPEC.md (§C, §I, §V, the §T row for ${t} and the rows before it, to know what exists), docs/decisions.md, and every doc section the ${t} row cites (Grep for the rest). Implement EXACTLY what they specify for this task's scope; later tasks build the rest, so leave clean seams but no stubs for in-scope behavior. Write the tests the docs assign to this task alongside the code.

${VERIFY_CMDS} Iterate until green.${PHONE ? ' Green also means that the task\'s device tests pass on the phone: run them (DEVICE RUNS, stage name "impl"); a test the phone kept from running goes to phone_tests_not_run, not into green.' : ''} Do NOT commit and do NOT edit SPEC.md or docs/. Follow the docs exactly; where they are wrong, contradictory, silent or infeasible on the real platform, follow decisions.md, make the least-surprising choice, and list EVERY departure in spec_issues (a later stage records them in the docs; an unlisted departure blocks the commit).

device_tests: the task's device tests, i.e. the instrumented test classes or Class#method that ${t} adds or changes, plus existing ones that cover the production code it changes. The fixers and the verifier rerun this set.

${redRules(t, 'impl')}

Return the structured report.`
}

function reviewPrompt(t, lens, impl) {
  return `ROLE: independent code reviewer of SPEC.md task ${t} for Doro Organizer. The implementer's uncommitted changes are in the working tree of ${ROOT} (git status, git diff, untracked files).

${ENV}

LENS: ${lens.text}

Read the SPEC.md row for ${t} and the invariants it cites, docs/decisions.md, the cited doc sections, and every changed file in full. Do NOT edit files, do NOT run Gradle and do NOT use adb (another agent owns the build and the phone). Assume defects exist. Each finding: file:line, severity, the problem with its justification (doc section, DEC-nn, V<n> or platform fact) and a concrete fix. No style nits unless they hurt clarity or maintainability.

Red evidence and device tests: the implementer's report names them (red_evidence, device_tests; red.patch, red.expected and the red run folders are under ${EVID}/${t}/). A red.patch that removes more than the fix, covering tests that failed for another reason than the fixed behaviour, a bug fix or new check without a red run, or an instrumented test of the task missing from device_tests is a finding.

Implementer report:
${JSON.stringify(impl, null, 1)}

Return the findings, most severe first.`
}

// What a fixer, the code fixer and the repairer do after they change code: device reruns and, when needed, a new red run.
function afterChange(t, stage, tests, red) {
  const list = tests.length ? tests.join(', ') : '(none listed: derive them from the diff)'
  const dir = EVID + '/' + t
  return `AFTER A CODE CHANGE: if you changed any code (production or test), ${PHONE ? `rerun the task's device tests on the phone (DEVICE RUNS, stage name "${stage}")` : 'the task\'s device tests must still compile (they run on the phone later)'}: ${list}, plus the instrumented tests you add or change, which you list in device_tests. Then, when "${dir}/red.patch" exists, check from the repo root that the red evidence still fits the code: sha256sum -c "${dir}/red.sha256" "${dir}/red.tests.sha256" must say OK for every file, and git apply --check "${dir}/red.patch" must pass. If either fails (you changed a file of the fix or a covering test)${PHONE ? ', or the red evidence owes a device red run only because the phone was lost and the phone is back now' : ''}, redo the red run (RED EVIDENCE below: the same removal, written against the current code). Do the same when a finding or a failure you resolve asks for red evidence that is missing. Then set red_redone true and return the new red_evidence; otherwise set red_redone false, leave the red evidence files as they are and omit red_evidence.
Current red evidence: ${JSON.stringify(red)}

${redRules(t, stage)}`
}

function fixPrompt(t, findings, impl) {
  return `ROLE: fixer for SPEC.md task ${t} for Doro Organizer. Independent reviewers reported the findings below on the uncommitted changes in ${ROOT}.

${ENV}

Verify each finding against the code, SPEC.md and the docs before acting. Apply every correct one; reject wrong ones with a reason (when you reject because the docs are wrong, say so: that becomes a recorded departure). Then run the full verification until green. ${VERIFY_CMDS} Do NOT commit and do NOT edit SPEC.md or docs/. List every remaining departure from the docs in spec_issues.

${afterChange(t, 'fix', deviceSet([impl]), impl.red_evidence)}

Implementer report:
${JSON.stringify(impl, null, 1)}

FINDINGS:
${JSON.stringify(findings, null, 1)}

Return the structured report.`
}

function recordPrompt(t, impl, fix, fidelity) {
  return `ROLE: departure recorder for SPEC.md task ${t} for Doro Organizer. Implementation, three-lens review and fixes are in the uncommitted working tree of ${ROOT}. The final verifier refuses to commit when the code departs from SPEC.md or the docs without a written record. Your job: make the docs true to sound code, and send unsound departures back to code. Never lower the bar to make a commit happen.

${ENV}

1. DEPARTURES: start from the reported ones below, then do your own pass: read git diff and the untracked files against the SPEC.md row ${t}, its cited V<n>, docs/decisions.md and the cited doc sections. Look for names, signatures, constructor shapes, file locations, behavior, test ids and test placement that differ from the docs, and for parts of the row the code does not deliver.
2. TRIAGE each departure:
   (a) RECORD: the docs are wrong, contradictory, silent or infeasible on the real platform or toolchain, and the code's choice is sound and consistent with every DEC and V<n>.
   (b) CODE: the docs are right and feasible here; the code took a shortcut or is wrong. Do not record it; put it in must_fix_in_code with the exact change.
   (c) SCOPE: a part of the row is not delivered. Allowed only when it truly needs a component a later task builds; record it as a scope move to that task. Anything doable now is (b).
3. Record every (a) and (c). ${RECORD_RULES}
4. Do NOT edit code, do NOT run Gradle.

Reported departures:
${JSON.stringify({ implementer_spec_issues: impl.spec_issues, fixer_spec_issues: fix.spec_issues || [], fixer_rejected: fix.rejected || [], fidelity_findings: fidelity }, null, 1)}

Return the structured report.`
}

function codeFixPrompt(t, items, tests, red) {
  return `ROLE: fixer for SPEC.md task ${t} for Doro Organizer. The departure recorder found places where the uncommitted code in ${ROOT} departs from docs that are right and feasible. Make the code follow the docs.

${ENV}

Verify each item against the docs first; if an item is itself wrong, leave the code, record the departure instead (${RECORD_RULES}) and list it under rejected. Then run the full verification until green. ${VERIFY_CMDS} Do NOT commit code.

${afterChange(t, 'codefix', tests, red)}

ITEMS:
${JSON.stringify(items, null, 1)}

Return the structured report.`
}

function verifyPrompt(t, stage, majors, history, tests, red, owed) {
  const reverify = stage === 'reverify'
  const dir = EVID + '/' + t
  const missing = history.reviews_missing || []
  // A pathspec command, not a rule to compare names by eye: icase finds a staged README.md under a protected "readme.md",
  // which step 7c's icase exclude no longer stages but which a plain commit would take along (see STAGE_EXCLUDES).
  const guard = 'git diff --cached --name-only -- ' + ['docs'].concat(PROTECTED).map(p => '":(icase)' + p + '"').join(' ') + ' must print nothing'
  const set = reverify
    ? 'derive it from the diff: the instrumented tests the task adds or changes, plus existing ones that cover the production code it changes'
    : (tests.length ? tests.join(', ') : '(none listed)') + ', plus any instrumented test the diff adds or changes that this list misses'
  return `ROLE: final verifier and committer of SPEC.md task ${t} for Doro Organizer, working tree ${ROOT}.

${ENV}

1. Run the full verification from scratch. ${VERIFY_CMDS} Also run the docs checker: ${CHECKER}.${PROTECTED.length ? ' A docs-checker failure whose every message names a protected path (another session\'s work in progress) does not block the commit: name it in concerns. Any other failing check blocks it, even one that a protected path causes.' : ''}
2. Device tests: ${PHONE ? `rerun the task's device tests from scratch on the phone (DEVICE RUNS, stage name "${stage}"), whatever earlier stages reported` : 'no phone: they must compile (step 1); list them in phone_tests_not_run with the reason "no phone"'}. The set: ${set}. A real failure is a reason to refuse; a lost phone is not: list the tests it kept from running in phone_tests_not_run.
3. Check scope and hygiene: every change belongs to ${t}; nothing that must stay local is staged (local.properties, build outputs, .gradle, .claude/, IDE files); .gitignore covers them; docs/ has no uncommitted changes (the recorder commits docs; if any remain, list them in concerns and leave them)${PROTECTED.length ? '; changes in the protected paths belong to another session: never stage them, list them in concerns and leave them' : ''}.
4. Check fidelity: the code matches SPEC.md row ${t}, its cited V<n>, docs/decisions.md and the cited doc sections, or every departure is recorded in them (git log -5 -- docs SPEC.md shows the recorder's commit). An unrecorded departure is a failure.
5. Red evidence: decide from the SPEC.md row and the diff whether ${t} fixes behaviour the app already has or adds a check that must catch something. If it does, the evidence must exist and be consistent; check it without rerunning it, from the repo root. In "${dir}": red.patch, red.sha256, red.tests.sha256, red.expected and red_evidence.json exist, and no red.applied exists under ${ROOT}/build/chain/*/*/ (any task, any runTag; if one did, you handled it under INTERRUPTED RED RUN first: an interrupted red run is a failure). red.patch removes only the fix (for a check: adds only the defect it must catch) and leaves the covering tests as they are. Against the final tree, git apply --check "${dir}/red.patch" passes and sha256sum -c "${dir}/red.sha256" "${dir}/red.tests.sha256" says OK for every file; otherwise a stage changed a file of the fix or a covering test after the last red run, and the evidence is stale. Each red run folder (<stage>-red-<kind>-<n>) holds that run's output; every covering test or check that red.expected names, except the owed device red runs (kind "pending" or owed_red_runs), which have no run folder yet, failed there as red.expected says (read gradle.txt, the result XML, the lint report or logcat.txt); for the owed ones, a <stage>-red-compile-<n> folder shows that the instrumented tests compiled with the patch applied (BUILD SUCCESSFUL at the end of its gradle.txt); and red.sha256.check says OK for every file. "not applicable: new behaviour" must be true of ${t}. A device red run may be owed only when the phone was absent or lost: list each owed one in your own phone_tests_not_run ("red: <test>: <reason>"), so that it reaches the main session. Missing, stale or inconsistent evidence is a failure. Write what you checked and found in red_evidence_check.
   ${reverify ? `No report of this run describes it: read "${dir}/red_evidence.json" and the files beside it (the run that built ${t} used this runTag).` : `Latest red evidence reported: ${JSON.stringify(red)}. Device red runs still owed: ${owed.length ? owed.join('; ') : 'none'}.`}
6. Confirm each critical or major finding below is really fixed in the code (or was rightly rejected, with the doc record where the rejection says the docs were wrong); list any that are not in unfixed_major_findings.${missing.length ? ` No review came from the ${missing.join(', ')} lens (its reviewer failed): look at that lens's area yourself as well.` : ''}
7. If and only if everything passes and unfixed_major_findings is empty, commit, in this order:
   a. Before you change anything, two checks. ${guard}: such a file was staged by another session, and a commit would take it along. And git status --porcelain -- SPEC.md must print nothing: every stage commits its own SPEC.md edits by name, so a change there is another session's work in progress, or a record edit of this task that a failed recorder or code fixer left uncommitted (the history below shows which), which a commit of the status cell would take along (the one exception: a cut earlier attempt of this step left only the status cell of row ${t} at x, as git diff HEAD -- SPEC.md shows; then go on). If either check fails: when a cut earlier attempt of this step left row ${t}'s status cell at x, first set that cell back and unstage what it staged (git reset -q -- . ${STAGE_EXCLUDES}, which changes only the index, never a file); then set passed false, give that as the reason in failures, and change nothing else (no SPEC.md flip, no staging, no commit). For SPEC.md, the reason says whether the change is another session's or a record edit of this task left uncommitted.
   b. Change the status cell of the SPEC.md §T row ${t} from . (or ~) to x and change nothing else in SPEC.md.
   c. Stage everything except docs/${PROTECTED.length ? ' and the protected paths' : ''} (git add -A -- . ${STAGE_EXCLUDES}), and give each shell script that ${t} adds or changes its executable bit (git add --chmod=+x <file>; NTFS does not record it), never one under docs/${PROTECTED.length ? ' or a protected path' : ''}.
   d. Right before committing, check again: ${guard}, and git diff --cached -- SPEC.md changes only the status cell of row ${t}. If either check fails, set the SPEC.md cell back, unstage what c staged (git reset -q -- . ${STAGE_EXCLUDES}: it changes only the index, never a file, so that no unverified status cell or task file stays staged for another session's commit), set passed false, give that as the reason in failures together with what is still staged (git diff --cached --name-only), and do not commit.
   e. Commit with the message "${t}: <the task text of its SPEC.md row, shortened to one line>", a blank line, "§V: <the cites of the row>", a blank line, and "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>". Never push. Only once the commit exists, set passed true and put its short hash (git rev-parse --short HEAD) in commit.
   Device tests listed in phone_tests_not_run (no phone, a lost phone, a phone that blocked the run) and owed device red runs do not block the commit: they stay there for the main session.
8. Otherwise do not commit: set passed false, leave the tree as it is, and list every reason in failures, each concrete enough for a fixer to act on.

Critical and major findings and the history of this task's fix stages:
${JSON.stringify({ majors, history }, null, 1)}

Return the structured report.`
}

function repairPrompt(t, ver, tests, red, history) {
  return `ROLE: repairer for SPEC.md task ${t} for Doro Organizer. The final verifier refused to commit the uncommitted work in ${ROOT}. Resolve every reason it gave, without lowering the bar.

${ENV}

For each failure: a code defect or unfixed finding → fix the code; a departure that is sound but unrecorded → record it (${RECORD_RULES}); a departure that is unsound → fix the code; a failing command or device test → find the root cause and fix it (never weaken a test, a gate or a lint rule to pass); missing, stale or inconsistent red evidence → redo the red run (RED EVIDENCE below); an uncommitted SPEC.md or doc edit that records ${t}'s own departures or scope moves (the HISTORY below shows what the recorder recorded and its commit, what the code fixer applied or rejected, and which of them failed; one that failed may have left its record edits uncommitted) → it is this task's: commit it by name as HOW TO RECORD says; another session's work in the way (SPEC.md or doc changes that record nothing of ${t}, a file another session staged${PROTECTED.length ? ', a protected path' : ''}, a red.applied marker that INTERRUPTED RED RUN could not handle) → leave it exactly as it is and list it under rejected: only the main session resolves it. Then run the full verification until green. ${VERIFY_CMDS} Do NOT commit code and do NOT touch the SPEC.md status cell.

${afterChange(t, 'repair', tests, red)}

VERIFIER REPORT:
${JSON.stringify(ver, null, 1)}

HISTORY OF THIS TASK'S FIX STAGES (what the fixer, the recorder and the code fixer reported, or that one of them failed):
${JSON.stringify(history, null, 1)}

Return the structured report.`
}

// Every entry of the lists, in order, without duplicates.
function merged(...lists) {
  const out = []
  for (const l of lists) for (const x of l || []) if (!out.includes(x)) out.push(x)
  return out
}
// The task's device tests: every list the stages reported.
const deviceSet = stages => merged(...stages.map(s => s && s.device_tests))
// The stage with the newest red evidence: the implementer, or a later stage that redid the red run (red_redone), never one
// that filled in a placeholder without redoing it.
function latestRedStage(newestFirst) {
  for (const s of newestFirst) if (s && s.red_evidence && (!('red_redone' in s) || s.red_redone === true)) return s
  return null
}
const latestRed = newestFirst => { const s = latestRedStage(newestFirst); return s ? s.red_evidence : null }
const owedIn = notRun => notRun.filter(x => /^red: /.test(x))   // a stage lists an owed device red run as "red: <test>: <reason>"
// The device red runs still owed: those of the stage's red evidence, and the "red: " entries it listed as not run.
const owedBy = s => s ? merged((s.red_evidence && s.red_evidence.owed_red_runs) || [], owedIn(s.phone_tests_not_run || [])) : []
// A task counts as done only with a commit: passed alone is not one.
const committed = v => !!(v && v.passed && /^[0-9a-f]{7,40}$/.test(v.commit || ''))
function failuresOf(v) {
  return v.passed && !committed(v)
    ? v.failures.concat(['the verifier reported passed without a commit hash (commit ' + JSON.stringify(v.commit) + '), so the task does not count as committed: check git status and git log'])
    : v.failures
}
// A verifier that failed may still have committed (a usage-limit cut between its commit and its report).
const verifierFailed = label => label + ' agent failed (it may have committed before failing: check git log -1)'
// Every result has the same fields, whatever the path.
function entry(t, fields) {
  return Object.assign({ task: t, passed: false, commit: '', failures: [], concerns: [], red_evidence: null, red_evidence_check: '', phone_tests_not_run: [], stop_rule_triggered: '', stop_rule_check: '', device_tests: [] }, fields)
}
// After a commit: an owed device red run (any mode), or in a phone mode a device test left unrun, ends the run, so that the
// main session sees it before the next task. An owed red run may wait: the main session does it in a worktree at the
// task's commit, which later commits do not disturb (HANDOFF section 3, "Owed red runs").
function leftForPhone(t, notRun, owed) {
  if (owed.length) {
    log(t + ': ' + owed.length + ' device red run(s) owed; the run stops here. The main session does them in a worktree at this commit (HANDOFF section 3, "Owed red runs"), so they may wait until later tasks are committed')
    return { task: t, why: 'device red runs owed', tests: notRun }
  }
  if (!PHONE || !notRun.length) return null
  log(t + ': ' + notRun.length + ' device test(s) not run on the phone (phone_tests_not_run); the run stops here so the main session reruns them before the next task')
  return { task: t, why: 'device tests not run on the phone', tests: notRun }
}

const results = []
let stopped = null
for (const t of TASKS) {
  if (VERIFY_ONLY.includes(t)) {
    phase('Verify')
    const rv = await agent(verifyPrompt(t, 'reverify', own(PRIOR, t) ? PRIOR[t] : [], { note: REVERIFY_NOTE }, [], null, []), { label: 'reverify:' + t, phase: 'Verify', schema: VERIFY_SCHEMA, model: 'sonnet', effort: 'high' })
    const notRun = rv ? rv.phone_tests_not_run : []
    results.push(entry(t, {
      reverify: true,
      passed: committed(rv),
      commit: rv ? rv.commit : '',
      failures: rv ? failuresOf(rv) : [verifierFailed('verify')],
      concerns: rv ? rv.concerns : [],
      red_evidence_check: rv ? rv.red_evidence_check : '',
      phone_tests_not_run: notRun,
    }))
    if (!committed(rv)) break
    log(t + ' re-verified and committed ' + rv.commit)
    stopped = leftForPhone(t, notRun, owedIn(notRun))
    if (stopped) break
    continue
  }
  phase('Implement')
  const impl = await agent(implPrompt(t), { label: 'impl:' + t, phase: 'Implement', schema: IMPL_SCHEMA, effort: 'high' })
  if (!impl) { results.push(entry(t, { stage: 'implement', failed: true, failures: ['implement agent failed'] })); break }
  if (own(STOP_RULES, t) && impl.stop_rule_triggered) {
    stopped = { task: t, why: 'stop rule', rule: STOP_RULES[t], reason: impl.stop_rule_triggered }
    results.push(entry(t, {
      stage: 'implement',
      stop_rule_triggered: impl.stop_rule_triggered,
      stop_rule_check: impl.stop_rule_check,
      files_changed: impl.files_changed,
      red_evidence: impl.red_evidence,
      phone_tests_not_run: impl.phone_tests_not_run,
      device_tests: impl.device_tests,
    }))
    log(t + ': stop rule triggered; the run stops and commits nothing (files reported changed: ' + impl.files_changed.length + '): ' + impl.stop_rule_triggered)
    break
  }
  // A task without a stop rule cannot trigger one: a stray text such as "n/a" is kept as a concern, not a stop.
  const implConcerns = impl.stop_rule_triggered ? ['stop_rule_triggered ignored, ' + t + ' has no stop rule: ' + impl.stop_rule_triggered] : []
  if (implConcerns.length) log(t + ': ' + implConcerns[0])
  log(t + ': implemented (green ' + impl.green + ', red evidence: ' + impl.red_evidence.kind + ', ' + impl.device_tests.length + ' device test(s), ' + impl.phone_tests_not_run.length + ' not run on the phone, ' + owedBy(impl).length + ' device red run(s) owed)')
  const implFields = { concerns: implConcerns, red_evidence: impl.red_evidence, phone_tests_not_run: merged(impl.phone_tests_not_run, owedBy(impl)), stop_rule_check: impl.stop_rule_check, device_tests: deviceSet([impl]) }

  phase('Review')
  const reviews = (await parallel(LENSES.map(l => () =>
    agent(reviewPrompt(t, l, impl), { label: 'review:' + t + ':' + l.key, phase: 'Review', schema: REVIEW_SCHEMA, effort: 'high' })
      .then(r => r && { lens: l.key, ...r })
  ))).filter(Boolean)
  const missing = LENSES.map(l => l.key).filter(k => !reviews.some(r => r.lens === k))
  if (missing.length === LENSES.length) {
    results.push(entry(t, { ...implFields, stage: 'review', failed: true, failures: ['all reviewers failed: nothing was reviewed or committed'], reviews_missing: missing }))
    log(t + ': all reviewers failed; the run stops and commits nothing')
    break
  }
  const findings = reviews.flatMap(r => r.findings)
  const fidelity = reviews.filter(r => r.lens === 'fidelity').flatMap(r => r.findings)
  const majors = findings.filter(f => f.severity !== 'minor').map(f => f.id + ' ' + f.location + ': ' + f.problem)
  log(t + ': ' + findings.length + ' findings (' + majors.length + ' critical/major) from ' + reviews.length + '/3 reviewers' + (missing.length ? '; no review from ' + missing.join(', ') + ', and the verifier is told' : ''))

  phase('Fix')
  const fix = findings.length
    ? await agent(fixPrompt(t, findings, impl), { label: 'fix:' + t, phase: 'Fix', schema: FIX_SCHEMA, effort: 'high' })
    : { applied: [], rejected: [], verification: impl.verification, green: impl.green, spec_issues: [], device_tests: [], phone_tests_not_run: impl.phone_tests_not_run, red_redone: false }
  if (!fix) {
    results.push(entry(t, { ...implFields, stage: 'fix', failed: true, failures: ['fix agent failed'], reviews_missing: missing }))
    break
  }

  phase('Record')
  const rec = await agent(recordPrompt(t, impl, fix, fidelity), { label: 'record:' + t, phase: 'Record', schema: RECORD_SCHEMA, effort: 'high' })
  let codeFix = null
  if (rec && rec.must_fix_in_code.length) {
    log(t + ': recorder sent ' + rec.must_fix_in_code.length + ' item(s) back to code')
    codeFix = await agent(codeFixPrompt(t, rec.must_fix_in_code, deviceSet([impl, fix]), latestRed([fix, impl])), { label: 'codefix:' + t, phase: 'Fix', schema: FIX_SCHEMA, effort: 'high' })
  }

  phase('Verify')
  const codeFixFailed = !codeFix && !!rec && rec.must_fix_in_code.length > 0
  const history = { fix, record: rec || 'recorder failed', codeFix: codeFixFailed ? 'code fixer failed: the must_fix_in_code items above were not applied' : codeFix, reviews_missing: missing }
  let deviceTests = deviceSet([impl, fix, codeFix])
  let redStage = latestRedStage([codeFix, fix, impl])
  let red = redStage ? redStage.red_evidence : null
  let ver = await agent(verifyPrompt(t, 'verify', majors, history, deviceTests, red, owedBy(redStage)), { label: 'verify:' + t, phase: 'Verify', schema: VERIFY_SCHEMA, model: 'sonnet', effort: 'high' })
  let repair = null
  let firstVer = null
  if (ver && !ver.passed) {
    firstVer = ver
    log(t + ': verifier refused (' + ver.failures.length + ' reason(s)); one repair round')
    repair = await agent(repairPrompt(t, ver, deviceTests, red, history), { label: 'repair:' + t, phase: 'Verify', schema: FIX_SCHEMA, effort: 'high' })
    if (repair) {
      deviceTests = deviceSet([impl, fix, codeFix, repair])
      redStage = latestRedStage([repair, codeFix, fix, impl])
      red = redStage ? redStage.red_evidence : null
      ver = await agent(verifyPrompt(t, 'verify2', majors.concat(firstVer.unfixed_major_findings), { ...history, firstRefusal: firstVer.failures, repair }, deviceTests, red, owedBy(redStage)), { label: 'verify2:' + t, phase: 'Verify', schema: VERIFY_SCHEMA, model: 'sonnet', effort: 'high' })
    }
  }
  const lastVer = ver || firstVer   // a second verifier that failed leaves the first one's report
  const redOwed = owedBy(redStage)
  const notRun = merged(lastVer ? lastVer.phone_tests_not_run : (codeFix || fix).phone_tests_not_run, redOwed)
  results.push(entry(t, {
    files: impl.files_changed.length,
    tests: impl.tests_added.length,
    findings: findings.length,
    majors: majors.length,
    applied: fix.applied.length,
    rejected: fix.rejected,
    recorded: rec ? rec.recorded : [],
    scope_moves: rec ? rec.scope_moves : [],
    docs_commit: rec ? rec.commit : '',
    sent_back_to_code: rec ? rec.must_fix_in_code.length : 0,
    repaired: !!repair,
    verdicts: reviews.map(r => r.lens + ': ' + r.verdict),
    reviews_missing: missing,
    passed: committed(ver),
    commit: ver ? ver.commit : '',
    failures: ver ? failuresOf(ver) : firstVer ? [verifierFailed('verify2')].concat(firstVer.failures) : [verifierFailed('verify')],
    first_refusal: firstVer ? firstVer.failures : [],
    concerns: (lastVer ? lastVer.concerns : []).concat(((rec && rec.concerns) || []).map(c => 'recorder: ' + c), implConcerns,
      codeFixFailed ? ['code fixer failed: the recorder\'s ' + rec.must_fix_in_code.length + ' must_fix_in_code item(s) were not applied'] : []),
    red_evidence: red,
    red_evidence_check: lastVer ? lastVer.red_evidence_check : '',
    phone_tests_not_run: notRun,
    stop_rule_triggered: '',
    stop_rule_check: impl.stop_rule_check,
    device_tests: deviceTests,
  }))
  if (!committed(ver)) break
  log(t + ' committed ' + ver.commit)
  stopped = leftForPhone(t, notRun, merged(redOwed, owedIn(notRun)))
  if (stopped) break
}
return { tasks: TASKS, phone: PHONE, runTag: RUN_TAG, evidence: EVID, done: results.filter(r => r.passed).map(r => r.task), stopped, results }

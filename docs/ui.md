# UI and interaction

Purpose: every screen, layout, interaction, dialog text, string resource and accessibility rule of Doro Organizer, including the UI of the gate screens and the Settings screen.

Related: [decisions.md](decisions.md) · [architecture.md](architecture.md) · [data-layer.md](data-layer.md) · [security.md](security.md) · [db-lifecycle.md](db-lifecycle.md) · [testing.md](testing.md) · [spec](../stakeholder-notepad-spec.md)

Conventions used in this document:
- "§n" always cites the [spec](../stakeholder-notepad-spec.md); "section n" cites this document.
- Every user-visible text has a resource key, written like `no_data`. [Section 11](#11-strings) is the only list of texts; other sections quote texts for readability, and section 11 wins if a quote ever differs. Texts marked "verbatim" there are fixed by the spec or by decisions.md and must not be reworded (DEC-55).
- Gate states (`Starting`, `NeedsPassword`, `Locked`, `Opening`, `Ready`, `Maintenance`, `Corrupt`, `KeyUnavailable`) and their transitions are defined in [architecture.md § SessionGate](architecture.md#sessiongate). This document defines only what each state looks like.
- The composable of the lock screen (section 10.4) is `LockedScreen`, never `LockScreen`: `LockScreen` is the reserved component name of the enum in package `security` that tells `AppLockController` what the gate shows (decisions.md § Component names, [architecture.md § Event wiring](architecture.md#event-wiring)).
- Navigation keys (`TabKey`, `EditorKey`, `SettingsKey`, `PickerKey`, `NotePrefill`) and stack mechanics are defined in [architecture.md § Navigation 3](architecture.md#navigation-3). This document defines `PickerPurpose` ([section 7.1](#71-purposes)), which architecture.md delegates here.
- "Blank", "non-blank", "trimmed" and "whitespace" on user text (note content and preview, names, search and typed confirmations) always mean the app's one rule `model.TextWhitespace` (DEC-24): `TextWhitespace.isBlank`, `TextWhitespace.trim`, `TextWhitespace.isWhitespace` as a predicate, never Kotlin's `isBlank()`, `isNotBlank()`, `trim()` or `Char.isWhitespace()` without one, whose whitespace differs between the JVM and ART (the boundary test's `WhitespaceRule`, [architecture.md § Boundary test](architecture.md#boundary-test)).
- Composables named here live in the packages given in [architecture.md § Package layout](architecture.md#package-layout): shared composables (`NoteRowItem`, `EntityPicker`, `MonthGrid`) in `ui/common`, gate screens in `ui/gate`, lists in `ui/notes`, the editor in `ui/editor`, Settings in `ui/settings`.
- Every `data class` in `ui` overrides `toString()` and prints ids, counts and enum names only (`ThemeAccents` its two colors, section 13.1), never names or text (DEC-70; [architecture.md § Boundary test](architecture.md#boundary-test), rule 4, testing.md I-39). The sketches in this document show the override only where it is not obvious. The exception is the key classes of `ui/navigation` (including the `PickerPurpose` cases), which keep the generated `toString()` ([architecture.md § Keys and stacks](architecture.md#keys-and-stacks)).

## 1. Screen map

```
MainActivity (FragmentActivity) -> DoroTheme(theme, DEC-117) -> DoroRoot: one screen per gate state (architecture.md § Rendering)
|
+-- Gate screens: no note-derived data (DEC-66); the lock, password and Forgot password screens and the opening moment after them may show the user's before-unlock picture (DEC-118, section 10.1), section 10
|   +-- Starting ............ held system splash, then a blank surface
|   +-- NeedsPassword ....... PasswordScreen (cold start, database closed; startup, reminder or fingerprint-changed variant; "Use fingerprint")
|   |                           --"Forgot password?"--> ForgotPasswordScreen
|   |                              --> PasswordResetDialog + fingerprint prompt (when fingerprint unlock is available)
|   |                              --> EraseDialog (typed confirmation)
|   +-- Locked .............. password == null: LockedScreen ("Unlock"; "Use password" while the unlock route is Slot) + BiometricPrompt
|   |                           or device-credential screen (system UI)
|   |                        password != null (PasswordEntry): the same PasswordScreen and ForgotPasswordScreen as NeedsPassword,
|   |                           after a return from background, the database open (or closed over Corrupt) behind it
|   |                        resume = a running fingerprint reset (Maintenance with resetFrom, T12): MaintenanceScreen
|   |                           "Updating encryption…", no prompt (the reset counts as the unlock, DEC-63)
|   +-- Opening ............. blank surface + delayed progress | PasswordScreen (busy) | OpenErrorScreen ("Try again")
|   +-- Corrupt ............. CorruptScreen --> Restore flow dialogs | StartFreshDialog
|   +-- KeyUnavailable ...... KeyUnavailableScreen --> Restore flow dialogs | StartFreshDialog
|   +-- Maintenance ......... origin Ready: MaintenanceOverlay over the shell, except an Erase (MaintenanceScreen, no shell);
|                            other origins: MaintenanceScreen
|
+-- Ready: app shell = NavigationSuiteScaffold (section 2)
    |      shell dialogs: maintenance outcomes, notices (including the kekBroken notice), fingerprint set-up offer (sections 2.4, 8.12, 8.13)
    |
    +-- Tab "All" ........ NoteListScreen(All)
    +-- Tab "People" ..... NoteListScreen(Individual): EntityPicker body while no person is chosen ("All people" returns to it, DEC-112)
    +-- Tab "Projects" ... NoteListScreen(Project):    EntityPicker body while no project is chosen ("All projects" returns to it, DEC-112)
    +-- Tab "Calendar" ... NoteListScreen(Date): MonthGrid + day or range list
    +-- Tab "Orphans" .... NoteListScreen(Orphan)
    |      every NoteListScreen: search bar, filter chips, date filter sheet, selection mode,
    |      batch dialogs, snackbars (sections 3-5)
    |      People and Projects with a person or project shown: ⋮ menu, rename dialog, delete impact dialog (sections 4.2, 8.4, 8.17)
    |
    +-- EditorKey ........ EditorScreen (section 6)
    |      date picker dialog, unlink sheet, delete-note dialog, entity delete impact dialog, template dialog (new notes only, section 8.21)
    +-- PickerKey ........ EntityPicker, full screen (section 7)
    +-- SettingsKey ...... SettingsScreen (section 9)
           backup and restore dialogs, encryption and password dialogs, the turn-off-with-password dialog,
           the password-first dialog before fingerprint set-up (section 8.16),
           open-source notices, the theme dialog (section 8.19), the app icon dialog and its confirmation (section 8.20); the two picture rows open the system file picker (section 9.9)
```

- The navigation bar or rail is shown only while the top entry is a `TabKey`; the editor, pickers and Settings cover the whole window (DEC-50).
- Editor, picker and Settings entries are pushed onto the stack of the tab they were opened from.
- Dialogs, sheets and menus are not navigation entries. They are composed by the screen that owns them, so they leave composition with it when the gate locks (DEC-66) and keep `SecureFlagPolicy.Inherit` (DEC-67).

## 2. App shell

The shell is what `DoroRoot` composes in `Ready` (and under the overlay in `Maintenance` with origin `Ready`, except an Erase, which shows the standalone progress screen and never the shell: [architecture.md § Rendering](architecture.md#rendering), section 10.6): `NavigationSuiteScaffold` around `NavDisplay` ([architecture.md § Navigation 3](architecture.md#navigation-3)).

### 2.1 Navigation suite and tabs

- `NavigationSuiteScaffold` from `material3-adaptive-navigation-suite` with an explicit `layoutType` (DEC-50): `NavigationSuiteType.NavigationBar` when the window width class is compact, `NavigationSuiteType.NavigationRail` otherwise, and `NavigationSuiteType.None` whenever the top entry is not a `TabKey` (architecture.md). The width class comes from `currentWindowAdaptiveInfoV2().windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)` (adaptive 1.3.0, where `currentWindowAdaptiveInfo()` is deprecated); compact means false. The library default `NavigationSuiteScaffoldDefaults.calculateFromAdaptiveInfo` is not used, because it also chooses the bar for compact height and tabletop posture, which DEC-50 does not (a phone in landscape shows the rail). Settled at setup (T15, library sources): `NavigationSuiteScaffold(layoutType = …)` exists in material3 1.4.0.
- Five items in §2 order. Start destination All (DEC-50). The labels are the owner's answer to Q10 (DEC-50); changing them is a string-only change.

| Order | `Perspective` | Label (key) | Icon, unselected / selected |
|---|---|---|---|
| 1 | `All` | "All" (`tab_all`) | `ic_notes` / `ic_notes` |
| 2 | `Individual` | "People" (`tab_people`) | `ic_group` / `ic_group_filled` |
| 3 | `Project` | "Projects" (`tab_projects`) | `ic_folder` / `ic_folder_filled` |
| 4 | `Date` | "Calendar" (`tab_calendar`) | `ic_calendar_month` / `ic_calendar_month_filled` |
| 5 | `Orphan` | "Orphans" (`tab_orphans`) | `ic_link_off` / `ic_link_off` |

- All uses `ic_notes` and Orphans `ic_link_off` in both states (DEC-50): the Material Symbols `notes` fill glyph is identical to its outline, and `link_off` has no distinct filled form. The selected state is still carried by the M3 indicator and the selected semantics. These are the only tabs without a filled variant, and no look-alike `ic_notes_filled` or `ic_link_off_filled` file is added.
- Labels are always shown (`alwaysShowLabel = true` on the bar), single line, with ellipsis at large font sizes. Icons are decorative (`contentDescription = null`); the label names the item.
- Tapping another tab calls `Navigator.selectTab(p)`. Each tab keeps its own stack, ViewModel, list scroll position, filters and search text (DEC-50). A tab switch alone never moves a list; how a list's position follows new rows, and the reveal of a note just created, are section 3.11 (DEC-110).
- Leaving a tab clears its selection (DEC-36, section 5.5). Tapping the tab that is already current scrolls its list to the top (animated) and changes nothing else. Neither event can be derived from composition or lifecycle: a tab that is not current is not passed to `NavDisplay`, and `onDispose` or `ON_STOP` also fire on rotation, on a lock and while a picker covers the list, all of which must keep the selection (section 5.5). Both are explicit counters:
  - `NavigationState` keeps two saveable `IntArray`s indexed by `Perspective`: `leaves` and `reselects`. `Navigator.selectTab(p)` increments `leaves[current]` when `p != current` and `reselects[p]` when `p == current`. Back from the root of a tab other than All increments `leaves[current]` ([architecture.md § Back behavior](architecture.md#back-behavior)).
  - The `TabKey` entry passes `leaveCount = leaves[p]` and `reselectCount = reselects[p]` to `NoteListScreen`.
  - `LaunchedEffect(leaveCount) { vm.onTabLeft(leaveCount) }`: the ViewModel keeps `handledLeaves` in its `SavedStateHandle` (section 3.10) and clears the selection only when `leaveCount > handledLeaves`. `handledLeaves` is also read-only snapshot state of the ViewModel, and `NoteListScreen` shows its state with `selection = null` while `leaveCount > vm.handledLeaves`: a tab that is not current is not composed, so its retained state still holds the old selection, and a returning tab never shows it, not even in the frames before `onTabLeft` runs.
  - `LaunchedEffect(reselectCount)`: when `reselectCount` exceeds a `rememberSaveable` handled value, the list (in Individual and Project without a chosen entity, the embedded picker list) animates to item 0.
  - Neither effect uses `onDispose` or `ON_STOP`. The counters are part of `NavigationState` ([architecture.md § Keys and stacks](architecture.md#keys-and-stacks)) and start again with it after a data reset.
- Icon assets: section 13.5.

### 2.2 Top app bar of a perspective

Every perspective screen has an M3 `TopAppBar` (small, pinned scroll behavior so the container tints while the list is scrolled) with a title, a Search action and a Settings action (DEC-51); in Individual and Project, while a person or project is shown, a third action follows: the overflow menu of section 4.2 (DEC-113).

| Element | Content | Behavior |
|---|---|---|
| Title | Per perspective, section 4: "All notes", "People" or the chosen person's name, "Projects" or the chosen project's name, "Calendar", "Orphans" | One line, ellipsis. In Individual and Project with an entity chosen, the title is a button (section 4.2) |
| Search action | `ic_search`, content description "Search" (`action_search`) | Turns the bar into the search bar (section 3.3). In Individual and Project while the picker body is shown, it moves focus to the picker's own name search field instead (section 4.2), so the action exists on every perspective (DEC-51, testing.md I-38) |
| Settings action | `ic_settings`, content description "Settings" (`action_settings`) | `Navigator.open(SettingsKey)` |
| Overflow (Individual and Project while a person or project is shown, DEC-113) | `ic_more_vert`, content description "More options" (`action_more`), test tag `entity_menu` | A `DropdownMenu` with "Rename…" (`menu_rename_entity`) and "Delete…" (`menu_delete_entity`), section 4.2; not shown while `Loading` or on the picker body, and never in All, Calendar and Orphans |

- No navigation icon on a tab root.
- The actions keep their 48 dp at every font scale; the title (one line, ellipsis) takes the width that is left. With three actions that is about 230 dp on the owner's phone (1,280 px at 3.25x, about 394 dp, less 144 dp of actions and the bar's 4 dp, 12 dp and 4 dp insets), the title's arrow included (DEC-51, testing.md I-66).
- In selection mode the bar is replaced by the contextual bar (section 5.2); in search mode by the search bar (section 3.3).
- The screen root sets `Modifier.semantics { paneTitle = <title text> }`, so TalkBack announces the screen when it changes. Every full-screen destination (editor, picker, Settings, gate screens) does the same with its own title.

### 2.3 Create button

- An M3 `FloatingActionButton` (56 dp) with icon `ic_add` ("+", §3) and content description "Create new note" (`fab_create_note`, verbatim §4), in the end-bottom position of the list screen's inner `Scaffold` (`FabPosition.End`). The Scaffold places it above the navigation bar and the system navigation bar.
- Shown on all five perspectives, including the picker body of Individual and Project (where it creates a note without prefill). Hidden in selection mode (DEC-36), and in Individual and Project while the primary is `Primary.Loading` (the body shows only the progress then, and the prefill is not known yet). The editor, pickers and Settings have no create button.
- Tap: `Navigator.open(EditorKey(noteId = null, prefill = <prefill>))` with a new `visit` (DEC-100), with the prefill rule of section 6.7 (DEC-38).
- Lists keep 88 dp of bottom content padding while the button is visible (56 dp button + 16 dp margin + 16 dp gap), so the last row can be scrolled clear of it. The embedded `EntityPicker` list of Individual and Project, where the button is shown, gets the same 88 dp.
- Templates are picked inside a new note's editor (section 6.15, DEC-120): the button has no long-press, and its tap and its content description "Create new note" are unchanged.

### 2.4 Snackbars and notices

- The shell owns one `SnackbarHostState` (`appSnackbar`) and provides it through `LocalAppSnackbar`. Only the screen of the top entry renders the host: `NavigationState` provides `LocalIsTopEntry` in the content of every `NavEntry`, true only for the entry whose key equals `currentStack.last()`, and every screen's `Scaffold` uses `snackbarHost = { if (LocalIsTopEntry.current) SnackbarHost(appSnackbar) }`. A popped entry is already off the stack during its exit animation, and during an uncommitted predictive-back gesture the top entry is unchanged, so a snackbar is never drawn twice. Gate screens never show snackbars; they use inline text and dialogs.
- A screen's own messages are UiState fields (`message: UserMessage?`) cleared through `onMessageShown()` after `showSnackbar` returns (architecture.md § Layering, rule 7). If the screen leaves composition before that, the message is shown again when the screen returns.
- `UserMessage` is the only message type of UiStates and of `AppMessages` (package `core.messages`, [architecture.md § Package layout](architecture.md#package-layout)). It can carry resource-derived text only, so user data cannot enter a message (DEC-70):

  ```kotlin
  sealed interface UiText {
      data class Res(@StringRes val id: Int, val args: List<UiText> = emptyList()) : UiText  // args fill %1$s, %2$s in order
      data class Plural(@PluralsRes val id: Int, val count: Int) : UiText                     // the count is the only argument
      data class Error(val error: AppError) : UiText                                          // AppError.messageRes(), section 11.13
  }
  data class UserMessage(val id: Long, val text: UiText, val isError: Boolean) {
      override fun toString() = "UserMessage(id=$id)"                                         // DEC-70; every UiText case prints ids and counts only
  }
  ```

  `id` comes from a process-wide `AtomicLong` through the factories `UserMessage.of(text, isError)` and `UserMessage.error(error)` (`UiText.Error`, `isError = true`). The snackbar duration is `Long` when `isError`, else `Short`. Arguments are only nested `UiText`, never raw strings. The text is resolved with `stringResource` or `pluralStringResource` when it is shown, in the current locale.
- Messages that must outlive the screen that caused them go to `AppMessages`, an application-scoped member of `AppContainer` exposed through `UiGraph` and `GateGraph` ([architecture.md § Dependency injection](architecture.md#dependency-injection)): `val pending: StateFlow<List<UserMessage>>`, `fun post(message: UserMessage)`, `fun consume(id: Long)`. The shell shows the head of `pending` in `appSnackbar` and consumes it after `showSnackbar` returns. Users: the editor after it closed itself ("1 note deleted", "This note no longer exists.", a failed save on leave, section 6.8), the outcomes of the fingerprint set-up offer (section 8.13), a share sheet that could not be opened (section 8.12) and the outcomes of Settings' background-picture rows ("Picture set", "Picture removed" and their errors, posted from `applicationScope`, so that they show wherever the user is, section 9.9). It is state, not a `Channel`, so a message survives configuration changes (architecture.md § Layering, rule 7). `AppMessages` also holds one in-memory flag, the fingerprint-reset marker (`fun markFingerprintReset()`, `fun clearFingerprintReset()`, `fun consumeFingerprintReset(): Boolean`). The Forgot password flow sets it before it calls `DbMaintenance.resetPasswordWithBiometric` (section 8.15), and the maintenance status host reads it to choose the snackbar text of `KeyChanged(PASSWORD, PASSWORD)`, which the result alone cannot tell apart from a password change made with the old password (section 9.6, DEC-63). It holds no data and is not persisted; a process death before the snackbar leaves the plain "Startup password changed" text. The host consumes it when the snackbar starts and marks it again when that snackbar is cancelled before the user has seen it (a rotation or a lock while it shows), so the next host shows the same text (DEC-101).
- Snackbars carry counts and fixed texts only, never note text, names, search text or file names ([security.md § 8](security.md#8-screen-protection-dec-66-dec-67)). They have no action button (no undo, §7, DEC-36). Success messages use `SnackbarDuration.Short`; error messages use `SnackbarDuration.Long`.
- Maintenance outcomes (backup, restore, key change, Start fresh) are published by `DbMaintenance.status` and rendered by the maintenance status host (section 8.12), not by the screen that started the operation, because a restore resets navigation (architecture.md § Threading). Outcome texts: section 9.6.
- Four notices need acknowledgement and therefore show as an `AlertDialog` on top of the shell, once, as soon as the shell is composed: the Start-fresh notice (section 10.7, DEC-85), the restore encryption-off notice (section 8.7, DEC-86), the biometric-lock auto-off notice (section 9.4, [security.md § 7.6](security.md#76-device-credential-fallback-q7)) and the kekBroken notice (`AppLockController.kekNotice`, title `kek_notice_title`, body `kek_notice_body`, buttons "Back up now" (`action_backup_now`: opens Settings as `SettingsKey(startBackup = true)`, whose ViewModel runs "Backup all data" of section 9.2 once (`startRequestedBackup`, saved key `requestedBackupStarted`, section 9.8), with the plaintext warning of section 8.5 when the backup will be unencrypted, since the notice can outlive a Start fresh into `PLAIN`; then calls `dismissKekNotice()`; DEC-101) and "OK" (`dismissKekNotice()`)). On the Start-fresh, restore encryption-off and kekBroken notices Back and a tap outside act like "OK"; the auto-off notice closes only with its "OK" (Back and a tap outside do nothing), so it is never dismissed unread (DEC-101). The first two are rendered by the maintenance status host (section 8.12) from `DbMaintenance.status`; the third by the shell from the settings flow that `MainContent` already reads for `dataEpoch` ([architecture.md § Data reset](architecture.md#data-reset)). In `PASSWORD` mode the auto-off happens after a verified password ([security.md § 7.6](security.md#76-device-credential-fallback-q7)), so its notice appears once the shell is composed after that unlock, never on the lock screen. The fourth is rendered by the shell from `AppLockController.kekNotice` (reached through `UiGraph`). It appears after the app found that this phone's secure storage lost the part of the key that the startup password needs: either a fingerprint unlock reported it ([security.md § 3.7](security.md#37-biometric-slot-dec-60-dec-65-q8)), or a password unlock failed in the Keystore layer while the biometric slot was live, and the gate sent the unlock to the fingerprint route instead of the KeyUnavailable screen (DEC-86, `AppLockController.reportPasswordKekFailure()`, [security.md § 7.3](security.md#73-applockcontroller-and-mainactivity), architecture.md T59, T60). The fingerprint still works, and the body tells the user to make a backup and then to choose "Forgot password?" the next time the password is asked. The notice starts no reset itself: DEC-63 lists where the fingerprint reset is offered. It is withdrawn without a tap when the key is known to work again (DEC-86): a successful password unlock (the password has just passed the key store) or a successful fingerprint reset (which replaced the broken key) calls `AppLockController.clearKekBroken()`, which sets `kekNotice` to false; if the dialog is showing at that moment it closes, and if it has not been shown yet it never appears. The password screen's own explanation, the key-store line of section 10.2 (DEC-86), does not read `kekNotice`: it is the reason `KeyStoreFailed`, shown when the password is asked while no strong biometric is usable after such a failure, whether or not this notice was dismissed.
- The fingerprint set-up offer (section 8.13, DEC-65) is a further shell dialog, rendered by the shell from `AppLockController.slotOffer` (reached through `UiGraph`). The shell shows at most one of these dialogs at a time, in this priority: a dialog of the maintenance status host (section 8.12), the auto-off notice, the kekBroken notice, then the set-up offer; a lower one waits until the one above it is closed. The shell's own dialogs (`ShellDialogs`, `ui`) wait while `DbMaintenance.status` is `Running` or the shell's host renders something for it (`hostViewOf(status, HostPlace.Shell, …)` is not `HostView.None`, section 8.12), not whenever the status is not `Idle`: a key change's inline `WrongPassword` or `Throttled`, which the host leaves to the key-change dialog, holds nothing back (DEC-101). A key change therefore shows its snackbar first and then the offer. None of them is composed while the gate is locked (DEC-66). The notices and the maintenance dialogs wait and appear after unlocking (the only maintenance dialogs shown over a lock are the failure dialogs of the lock mode of section 8.12); the set-up offer is dropped when the gate leaves `Ready` (section 8.13).

### 2.5 Back behavior

Stack-level Back (pop an entry, other tab to All, exit from the root of All) is defined in [architecture.md § Back behavior](architecture.md#back-behavior) (DEC-50). On a perspective screen, in-screen states take Back first, in this order; each uses `BackHandler(enabled = <only while that state is active>)`, so predictive back stays intact elsewhere (DEC-01, DEC-13):

| Priority | State | Back does |
|---|---|---|
| 1 | A dialog, sheet, menu or date picker is open | Closes it (Compose window default) |
| 2 | Selection mode (section 5) | Exits selection mode; nothing else changes |
| 3 | Search bar open (section 3.3) | Closes the search bar and clears the search text |
| 4 | none of the above | Stack-level behavior (architecture.md) |

- The Date perspective's range mode is not an in-screen Back state: Back from Calendar goes to All and the range stays selected (section 4.4).
- The editor closes on Back and saves, with no confirmation (section 6.8). A picker closes without returning a result. Settings closes. Gate screens: section 10.
- The maintenance overlay and the standalone maintenance screen consume Back (architecture.md § Rendering, section 10.6).
- While the soft keyboard is shown, the first Back only hides it, ahead of every state in the table (platform behavior: the keyboard registers its back callback after the screen's handlers, at the same priority); the next Back goes to the table.

## 3. Shared note list

All five perspectives are one composable, `NoteListScreen`, driven by one `NoteListViewModel` per tab and parameterized by a `PerspectiveSpec` (component names: decisions.md). Every list shows rows from the single perspective query in the canonical order (DEC-23, [data-layer.md § Perspective query](data-layer.md#perspective-query)); the UI never sorts, groups or reorders rows.

### 3.1 Layout

Top to bottom inside the list screen's `Scaffold`:

1. Top app bar (section 2.2), or the search bar (section 3.3), or the contextual selection bar (section 5.2).
2. Filter chip row (section 3.4).
3. Date only: `MonthGrid` and the selection header (section 4.4).
4. The list area: loading, empty or rows (sections 3.6 and 3.7). A `LazyColumn` with items keyed by note id; its position when the rows change: section 3.11.
5. The create button, floating at the bottom end (section 2.3), and the snackbar host (section 2.4).

In Individual and Project, items 2–4 are replaced by the `EntityPicker` body while no entity is chosen (section 4.2; "All people" / "All projects" returns to it, DEC-112).

- With an after-unlock picture (DEC-118 (7)), the Scaffold content draws `ListPicture` behind items 2 to 5 (filling the Scaffold, under the opaque top bar), at alpha 1 − `veilAlphaOf(colorScheme)` over the Scaffold's own `background`, which is the veil, and provides `LocalRowContainer` = `Color.Transparent` while it draws; the picker body of Individual and Project gets the same.

### 3.2 PerspectiveSpec

`PerspectiveSpec` is an immutable value in `ui/notes` that holds everything that differs between perspectives. It contains no state; `NoteListViewModel` combines it with the saved state.

```kotlin
enum class EntityKind { Person, Project }            // model package; also used by PickerKey (architecture.md)
enum class FilterDimension { Person, Project, Date } // chip order follows the list order in the spec

data class PerspectiveSpec(
    val perspective: Perspective,
    @StringRes val tabLabel: Int,
    @StringRes val title: Int,             // shown when no entity name replaces it
    val primaryKind: EntityKind?,          // Individual: Person; Project: Project; others: null
    val filters: List<FilterDimension>,    // allowed secondary dimensions (§2, DEC-28)
    val offersUndated: Boolean,            // "Undated" in the date filter sheet (§1, DEC-28)
    val showsMonthGrid: Boolean,           // Date only (DEC-53)
) {
    override fun toString() = "PerspectiveSpec($perspective)"
    companion object { fun of(p: Perspective): PerspectiveSpec }
}
```

| `Perspective` | Title (key) | `primaryKind` | `filters` | `offersUndated` | Prefill of a new note (DEC-38) | Summary omits |
|---|---|---|---|---|---|---|
| `All` | "All notes" (`title_all`) | null | Person, Project, Date | yes | nothing | nothing |
| `Individual` | "People" (`tab_people`), or the person's name | `Person` | Project, Date | yes | the chosen person | the chosen person |
| `Project` | "Projects" (`tab_projects`), or the project's name | `Project` | Person, Date | yes | the chosen project | the chosen project |
| `Date` | "Calendar" (`tab_calendar`) | null | Person, Project | no Date chip at all | the selected day; nothing in range mode | nothing |
| `Orphan` | "Orphans" (`tab_orphans`) | null | Date | yes | nothing | nothing (rows show "Orphaned") |

- The table is the §2 "Secondary Filters Allowed" column. Search is offered in all five perspectives (DEC-28) through the app bar, never as a chip.
- `NoteFilter` assembly: the primary (remembered entity id, or the Date selection) goes into `primaryId` / `primaryDays`; the chips and the search text fill the secondary fields. Fields a perspective does not offer stay at their defaults, and `toQuery()` drops them anyway ([data-layer.md § Perspective to NoteQuery mapping](data-layer.md#perspective-to-notequery-mapping)).

### 3.3 Search bar

- The Search action (section 2.2) replaces the top app bar with a search bar. It is its own composable, not the title slot of a `TopAppBar`, whose fixed 64 dp content height would clip the field at 200 % font: `Surface(color = <top app bar container color>) { Row(Modifier.windowInsetsPadding(TopAppBarDefaults.windowInsets).heightIn(min = 64.dp).padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) { <close button>; TextField(Modifier.weight(1f), <transparent container, no indicator>); <clear button> } }`. It is 64 dp high at 100 % font and grows with the font size. Content: navigation icon `ic_arrow_back` ("Close search", `action_close_search`), a single-line `TextField` with placeholder "Search notes" (`search_hint`), and a trailing `ic_close` icon button ("Clear search text", `action_clear_search`) while the text is not empty. The filter chips stay visible below.
- Opening the bar with the Search action focuses the field and shows the keyboard; the focus request is UI-local, not saved and used once (`SearchBar(focusOnStart, onFocusedOnStart)`: the screen drops its request when the bar reports that it took focus), so a bar that reappears after a rotation, a process death or selection mode (section 5.1) has neither focus nor keyboard. Keyboard options: `KeyboardType.Text`, `ImeAction.Search`, `autoCorrectEnabled = false`, `KeyboardCapitalization.None`. The field is always wrapped in `NoPersonalizedLearning` ([security.md § 11](security.md#11-keyboard-and-autofill-dec-71-q11)), which sets `EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING` on every input session of the field (DEC-71, Q11: the keyboard must never learn). The flag is unconditional: it depends on no setting, not on screenshot protection and not on the window policy, so there is no `CompositionLocal` for it and nothing reads `SettingsStore` for it. The wrapper is always present and never changes, so the field never moves in the composition and keeps its focus and state.
- The field shows what was typed, capped at `SearchText.MAX_TERM_CHARS` (1,000) characters, surrogate pairs kept whole and without a message (`model.capChars`; [data-layer.md § Search](data-layer.md#search); the cap keeps the saved state small, section 3.10). `NoteListViewModel` stores the raw text at once (`searchText`, Compose snapshot state written inside the field's `onValueChange` and mirrored to the `SavedStateHandle`, so the field never waits for a flow round trip, DEC-99) and copies it into `NoteFilter.search` after 300 ms without further input (debounce). Trimming, case folding and wildcard escaping happen in `SearchText.toLikeTerm` ([data-layer.md § Search](data-layer.md#search)); input that is blank after trimming means no search filter (DEC-29). The ImeAction, the clear button and closing the bar apply at once, without the debounce.
- The ImeAction hides the keyboard and keeps the bar open. The clear button empties the field and keeps focus.
- Closing the bar (navigation icon or Back, section 2.5) clears the text and the search filter. A search filter applies only while the bar is open, or while selection mode has temporarily replaced an open bar (section 5.1), so the user always sees or returns to the active query.
- Search text and the open state are saved per perspective (section 3.10). After a rotation or a process death the bar reopens with its text, without focus or keyboard.
- Matching covers note content only, never person or project names, and checked notes stay in the results in canonical order (§8, DEC-29).

### 3.4 Filter chip row

- A horizontally scrollable `Row` directly below the app bar, 16 dp side padding, 8 dp between chips, one M3 `FilterChip` per dimension in `PerspectiveSpec.filters` order. It is hidden while the `EntityPicker` body is shown.
- Chip content:

| State | Label | Leading icon | Trailing icon |
|---|---|---|---|
| Not set | "Person" / "Project" / "Date" (`filter_person`, `filter_project`, `filter_date`) | none | `ic_arrow_drop_down` |
| Set | The person or project name; or the date text: "Undated" (`filter_date_undated`), "17 Nov 2026 – 23 Nov 2026" (`date_range_both`), "From 17 Nov 2026" (`date_range_from`), "Until 23 Nov 2026" (`date_range_until`) | `ic_person` / `ic_folder` / `ic_event` | `ic_arrow_drop_down` |

- The ViewModel gives each chip as `FilterChipUi(dimension: FilterDimension, value: ChipValue)`, where `ChipValue` is `NotSet`, `Entity(id, name)` or `Date(filter: DateFilter)` (`Undated` or a `Range` with at least one end). A person or project chip stays `NotSet` until the existence probe has named its entity, so it never shows a stale or empty name.
- `selected = <set>`, so a set chip uses the selected chip colors (container plus leading icon, not color alone). Labels are one line with ellipsis.
- Semantics: the chip replaces its default checkbox semantics with `Modifier.clearAndSetSemantics { role = Role.DropdownList; contentDescription = …; onClick(label = …) { … } }`. The content description is "Person filter: %1$s" (`a11y_filter_person`; `a11y_filter_project` and `a11y_filter_date` for the other chips) with the displayed value, or with "Any" (`filter_any`) when not set. The click label is "Change filter" (`a11y_change_filter`).
- Tap: Person and Project open the single-select `EntityPicker` (`PickerKey(kind, PickerPurpose.SecondaryFilter(...))`, section 7). Its first row, "Any person" / "Any project", clears the dimension. Date opens the date filter sheet (section 3.5).
- A filter whose person or project is deleted is cleared automatically (DEC-34; existence probe in [data-layer.md § Reactivity](data-layer.md#reactivity)).
- At most one person and one project (DEC-28). Every change clears the selection (DEC-36); in selection mode the chips are disabled (section 5.1): `FilterChipRow(enabled = false)` passes `enabled` to each `FilterChip`, and a disabled chip's semantics carry `disabled()` and no click action.

### 3.5 Date filter sheet

A `ModalBottomSheet` (`skipPartiallyExpanded = true`) with the title "Filter by date" (`date_filter_title`, a heading through `Modifier.dialogTitle()`, section 8.1, DEC-116) and these rows:

| Row | Control | Shown |
|---|---|---|
| "Any date" (`date_filter_any`) | `RadioButton` row | always |
| "Undated" (`filter_date_undated`) | `RadioButton` row | when `offersUndated` |
| "Date range" (`date_filter_range`) | `RadioButton` row | always |
| "From" (`date_filter_from`) | Clickable row showing the date (MEDIUM) or "Any" (`filter_any`); trailing `ic_close` "Clear start date" (`action_clear_from`) when set | always, indented under "Date range" |
| "Until" (`date_filter_until`) | Same, with "Clear end date" (`action_clear_until`) | always, indented under "Date range" |
| "Done" (`action_done`) | `TextButton`, bottom end | always |

Layout and semantics:
- The title and the rows sit in a `Column(Modifier.verticalScroll(rememberScrollState()))` so the sheet stays usable at 200 % font and in landscape; "Done" stays below the scrolling column.
- The three radio rows sit in a `Column(Modifier.selectableGroup())`. Each is `Modifier.selectable(selected, role = Role.RadioButton, onClick).heightIn(min = 56.dp)` with `RadioButton(selected, onClick = null)` and the label `Text`, so the whole row is the touch target and TalkBack announces one node. The "From" and "Until" rows are `clickable(role = Role.Button)` nodes whose state description is the date or "Any" (`filter_any`).

Rules:
1. Every change applies at once; the list behind the sheet updates. "Done", a swipe down, a scrim tap or Back closes the sheet.
2. Selecting "Any date" or "Undated" clears both range ends.
3. Tapping "From" or "Until" opens a `DatePickerDialog` with a `DatePicker` (`showModeToggle = true`), initially showing that end's date, else today. Buttons: "Cancel" (`action_cancel`) and "OK" (`action_ok`, enabled only while a day is selected). OK sets that end and selects "Date range". The sheet stays composed under the picker (`ListDialog.DateEndPicker` implies the sheet), and OK, Cancel and Back return to it.
4. Tapping the "Date range" radio while both ends are empty opens the "From" picker. If it is cancelled, the previous choice stays selected.
5. Clearing one end keeps an open-ended range (DEC-28). Clearing the last remaining end returns to "Any date".
6. The "From" picker disables days after the current "Until", and the "Until" picker disables days before the current "From" (`SelectableDates`), so a reversed range cannot be entered.
7. A range is inclusive at both ends and never contains undated notes (DEC-28).
8. Every date picker in the app converts with `ZoneOffset.UTC` (DEC-26): read `getSelectedDate()` (or `selectedDateMillis` through `Instant.atZone(ZoneOffset.UTC).toLocalDate()`), store `toEpochDay()`; initialise from `LocalDate.ofEpochDay(day)`. Year range: `DatePickerDefaults.YearRange` (1900–2100).

### 3.6 Loading, empty and error states

| State | Condition | List area shows |
|---|---|---|
| Loading | No emission yet for the first `NoteQuery` of this entry (`loading = true`) | Nothing for 500 ms, then a centered indeterminate `CircularProgressIndicator` with content description "Loading" (`a11y_loading`) (`DelayedProgress(modifier, container)`, `ui/common`; the optional `container` wraps the indicator when it appears and defaults to the indicator alone; only the opening moment over the before-unlock picture passes one, its 96 dp panel, section 10.5). Never "(No data)" (architecture.md § Layering, rule 2) |
| Rows | The latest emission has ≥ 1 row | The rows (section 3.7) |
| Empty | The latest emission has 0 rows | "(No data)" (`no_data`, verbatim §5) in `bodyLarge`, `onSurfaceVariant`, centered in the list area. Below it, only while `filtersActive`, a `TextButton` "Clear filters" (`action_clear_filters`) |

- `loading` is true before the first emission of a query for the current primary. When the primary changes (the Individual or Project entity, the Calendar day or the range), `rows` is cleared and `loading` becomes true until the new query's first emission, so rows of another entity or day are never shown under the new title or header. The new primary's list then starts at its first row (section 3.11 rule 4, Q27; in the single-column Calendar a grid or header on screen stays where it is). Only secondary filter and search changes, and the re-read after a note was created (section 3.11), keep the previous rows until the new emission arrives, so nothing flashes.
- "(No data)" depends only on the row count of the fully filtered query (DEC-25, Q4). A note with blank content is a row, not an empty state (section 3.7).
- `filtersActive` = a secondary person or project filter is set, the date filter is not "Any", or the search text is not blank. The primary selection (person, project, Calendar day or range) never counts.
- "Clear filters" clears the person, project and date filters, empties the search text and closes the search bar. It never touches the primary selection.
- In Date, the empty state is placed under the `MonthGrid` and the selection header, top-aligned (section 4.4). In the single-column Calendar the loading and empty items fill the viewport below the header (`fillParentMaxHeight`), so a grid dragged partly off screen keeps its place when a day is tapped (section 3.11 rule 4, DEC-110 (4)).
- A failed write started from a list (done toggle, batch action) shows its `AppError` text (section 11.13) in a Long snackbar. The rows are untouched because the database is the only source of row state (architecture.md § Layering, rule 3).
- When an after-unlock picture is set, the loading indicator, "(No data)" and "Clear filters" lie on the veil; the veil keeps their roles at 4.5:1 (section 12.6, testing.md I-77).

### 3.7 Row anatomy (`NoteRowItem`)

```
+---------------------------------------------------------------------+
| [ ]  Title: first non-blank line of the preview            (o)/(v)  |
|      Body: next non-blank lines, at most 2 lines ...               |
|      17 Nov 2026   Overdue   (person) Alice, Bob  (folder) Alpha    |
+---------------------------------------------------------------------+
 checkbox                                         selection mark (selection mode only)
```

`NoteRowItem` is built on M3 `ListItem` (one-, two- or three-line layout chosen by its content) and receives a `NoteRowUi`:

```kotlin
data class NoteRowUi(
    val id: Long,
    val title: String?,          // null = blank content: render "(No data)" (DEC-25)
    val body: String?,           // null = no further lines
    val checked: Boolean,
    val date: LocalDate?,        // LocalDate.ofEpochDay(row.date)
    val overdue: Boolean,        // DEC-26, computed in the ViewModel with AppTime.todayFlow
    val people: List<String>,    // row.persons.filter { it.id != primaryPersonId }.map { it.name }, row order kept
    val projects: List<String>,  // row.projects.filter { it.id != primaryProjectId }.map { it.name }, row order kept
    val orphan: Boolean,         // row.orphan (DEC-27)
    val orderedAt: Long,         // the time DEC-23 sorts the row by: row.updatedAt when not done, row.checkedAt when done (row.updatedAt for a done row without checkedAt, a broken invariant, so the list never crashes); section 3.11 rule 3 (DEC-110)
) { override fun toString() = "NoteRowUi(id=$id)" }   // DEC-70
```

| Part | Rule | Style |
|---|---|---|
| Checkbox (leading) | M3 `Checkbox(checked = row.checked, onCheckedChange = { vm.setChecked(row.id, it) }, modifier = Modifier.semantics { contentDescription = <a11y_mark_not_done if checked, else a11y_mark_done>; stateDescription = <state_done if checked, else state_not_done> })` in a 48 × 48 dp box, always visible and enabled in every mode (§4, DEC-54); top-aligned with the title. It is not part of the row's merged text node and sits outside the row's `combinedClickable` semantics (section 12.1) | default colors |
| Title (headline) | The first line of `preview` that is not blank, trimmed (DEC-39). If `TextWhitespace.isBlank(preview)`: "(No data)" (`no_data`, DEC-25). The preview starts at the first non-whitespace character of the content ([data-layer.md § Rows](data-layer.md#rows)), so `TextWhitespace.isBlank(preview)` holds exactly when the content is blank | `titleMedium`, 1 line, ellipsis. "(No data)" in `onSurfaceVariant`, italic. Checked: `onSurfaceVariant` with `TextDecoration.LineThrough` |
| Body (supporting) | The non-blank lines after the title line, each trimmed, joined with `\n`; omitted when there are none. Markdown is shown as typed (DEC-39) | `bodyMedium`, `onSurfaceVariant`, at most 2 lines, ellipsis |
| Date | `date` formatted with `DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)` for the current configuration locale (DEC-26); omitted when undated | `labelLarge`, `onSurfaceVariant`; `error` color when overdue |
| Overdue | The text "Overdue" (`label_overdue`, verbatim §4) right after the date when `overdue`; never on checked or undated notes (DEC-26, Q5) | `labelLarge`, `error` color, preceded by `ic_error` (16 dp, decorative): text plus icon plus color, never color alone |
| Association summary | `people` joined with ", " (`names_separator`), then `projects` joined the same way, the two groups kept apart by a 0.75 em inline placeholder (layout, not text: no hard-coded separator between user data, section 11). Each group is preceded by an inline 16 dp icon (`ic_person`, `ic_folder`; decorative). Omitted when both lists are empty | `labelLarge`, `onSurfaceVariant`, 1 line, ellipsis. Built as one `AnnotatedString` with inline icons so it ellipsizes as one text |
| Orphaned | Replaces the summary when `orphan` (DEC-27): `ic_link_off` (16 dp, decorative) plus "Orphaned" (`label_orphaned`, verbatim §6). Shown in every perspective where an unlinked row can appear (All, Date, Orphan) | `labelLarge`, `onSurfaceVariant` |
| Selection mark (trailing) | Selection mode only: `ic_check_circle_filled` in `primary` when selected, `ic_radio_button_unchecked` in `outline` when not (decorative) | 24 dp |

- Date, Overdue and the summary sit in one `FlowRow` (12 dp horizontal and 4 dp vertical spacing). A summary that does not fit next to the date wraps to its own line and ellipsizes there. The `FlowRow` is omitted when it would be empty.
- Individual and Project rows always carry their primary entity, which the summary omits. If nothing else remains, the row shows no summary and no "Orphaned" (the note is linked).
- Names in the summary keep the row order from the query (`Collator`, then id, DEC-32), people before projects. Duplicate names are shown as they are.
- Selected rows (selection mode) use `ListItemDefaults.colors(containerColor = secondaryContainer)` plus the filled check mark (DEC-54).
- Minimum row height 72 dp; no dividers.
- The row's container is `rowContainerColor()`: `surface`, or transparent while an after-unlock picture is drawn (DEC-118 (7)); a selected row keeps `secondaryContainer`. Nothing else of the row changes: height, content, order and layout stay, with no cards.

### 3.8 Row interactions

The row container uses `Modifier.combinedClickable` (it merges the row's text into one accessibility node). The checkbox keeps its own node.

| Input | Normal mode | Selection mode |
|---|---|---|
| Tap on the row | Open the editor: `Navigator.open(EditorKey(noteId = row.id))` with a new `visit` (DEC-100). `onClickLabel` "Open note" (`a11y_open_note`) | Toggle this row's selection (DEC-54). `onClickLabel` "Select note" / "Deselect note" (`a11y_select_note`, `a11y_deselect_note`) |
| Long-press on the row | Enter selection mode with this row selected, with `HapticFeedbackType.LongPress`. `onLongClickLabel` "Select note" (DEC-36) | Same as a tap, with `onLongClickLabel` "Select note" / "Deselect note" (`a11y_select_note`, `a11y_deselect_note`) following the row's selection state |
| Tap on the checkbox | Mark done or not done (section 3.9) | Same; it never changes the selection (DEC-54) |
| Accessibility custom action on the row node, labelled "Mark note as done" / "Mark note as not done" (`a11y_mark_done`, `a11y_mark_not_done`) | Same as the checkbox | Same as the checkbox |

- `NoteRowItem(row, formats, onCheckedChange, onLongClick, onClick, modifier, selected: Boolean? = null)`: `selected` is null outside selection mode; `onClick` is the row tap of the table (open the editor, or in selection mode toggle the row); `onLongClick` enters selection mode or, in it, does what a tap does. Every row carries the one `combinedClickable` (T18).
- There is no swipe gesture on rows.
- A note that disappears while its row is being tapped (deleted elsewhere, a restore) is handled by the editor, which closes with "This note no longer exists." (`note_gone`, section 6.8).

### 3.9 Done toggle: write, move and announcement

1. The checkbox calls `NoteListViewModel.setChecked(row.id, checked = !row.checked)`, which calls `NoteRepository.setChecked(noteId, checked)` with the target state, never "toggle" (DEC-22, [data-layer.md § Check and uncheck](data-layer.md#check-and-uncheck-dec-22)). A double tap therefore sends the same target twice and changes the note once.
2. The UI does not change the row itself. Room re-emits the list and the checkbox, the styling and the position change from the new emission (architecture.md § Layering, rule 3).
3. Rows animate to their new place with `Modifier.animateItem()` (DEC-54): checking moves the note to the very bottom of the list (the last position of the checked group), unchecking moves it to the top of the list (§4, DEC-23).
4. Scroll anchoring: `LazyColumn` normally follows its first visible item by key, so toggling that item would scroll the viewport with it. When the toggled row is the first visible item, the screen records `firstVisibleItemIndex` and `firstVisibleItemScrollOffset` before the write (`ToggleAnchor`, `ui/notes`). When the first `rows` value that holds the toggled row in its new state arrives, it calls `listState.requestScrollToItem(index, offset)` in the same composition that hands the new rows to the `LazyColumn`: the call is non-suspending and overrides key anchoring for that one remeasure, so the data change and the restored position land in the same frame, with no jump. The viewport stays put and the row animates away. When the reveal of a note just created lands in the same composition, the reveal wins, and the anchor still ends with those rows (section 3.11, DEC-110). Rule 3 of section 3.11 keeps the viewport the same way when the first visible row moves for another reason: an edit, a check or an uncheck in the editor, or a batch action. A `rows` value without the toggled row ends the anchor, and a write that changed nothing (it failed, or the row already had that state, so no emission follows; item 5) drops it, so a later, unrelated rows change never jumps the list. Verify at setup: `LazyListState.requestScrollToItem` and `Modifier.animateItem` exist in the pinned foundation (settled from the library classes, T16); that `animateItem()` still animates the moved row and that the restored position does not jump are device checks. T22's device tests assert only the order the rows end in (`ToggleUiTest#check_movesTheRowToTheBottom_andUncheck_backToTheTop`, build/t22-full-2, build/t22-full-3). Since SPEC T28, `ListPositionUiTest` (testing.md I-58) asserts on the device that toggling the first visible row of a scrolled list keeps the viewport; the animation stays a T23 check (M-21).
5. `setChecked(noteId, checked, onDone)` runs in `viewModelScope` and reports through `onDone(changed)` whether the row changed (DEC-99). When `changed` is true, the screen announces "Marked as done" or "Marked as not done" (`announce_marked_done`, `announce_marked_not_done`) through the `Announcer` helper in `ui/common`, which wraps `View.announceForAccessibility`; a screen gets the current view's announcer with `rememberAnnouncer(graph)`, which asks `GateGraph.announcer(view)` ([architecture.md § Dependency injection](architecture.md#dependency-injection)), so the instrumented tests record every call. Verify at setup: `announceForAccessibility` is deprecated from API 36; on a targetSdk 36 build, switch the helper to a polite live region and keep the call sites unchanged (DEC-01).
6. There is no undo (§7, DEC-36). Unchecking always sets a fresh `updated_at` (DEC-21), so an undo could not restore the previous position.

### 3.10 List state and saved state

`NoteListViewModel` exposes one `StateFlow<NoteListUiState>` (architecture.md § Layering):

```kotlin
data class NoteListUiState(
    val spec: PerspectiveSpec,
    val loading: Boolean,
    val primary: Primary,                // Loading | None | Entity(id, name) | Day(epochDay) | Range(fromDay, toDay)
    val rows: List<NoteRowUi>,
    val rowsRead: Int,                   // the read that produced rows: 0, then the number of each re-read after a note was created (section 3.11, DEC-110)
    val newNoteMarked: Boolean,          // NewNoteMarker holds a mark, which the list that is the top entry takes (section 3.11)
    val today: LocalDate,                // AppTime.todayFlow: the date pickers' initial month
    val chips: List<FilterChipUi>,       // one per spec.filters entry, with its display value
    val filtersActive: Boolean,
    val searchOpen: Boolean,
    val dateFilter: DateFilter,          // the date chip's value, shown by the date filter sheet
    val selection: Set<Long>?,           // null = not in selection mode
    val batchRunning: Boolean,           // Select all or a batch action runs (section 5.3)
    val calendar: CalendarUi?,           // Date only: displayed month, marked days, today, selection
    val dialog: ListDialog?,             // the open sheet or dialog of this screen
    val message: UserMessage?,
) {
    override fun toString() = "NoteListUiState(${spec.perspective}, rows=${rows.size})"
    val selecting: Boolean get() = selection != null   // selection mode is on (section 5)
}

enum class RangeEnd { From, Until }
sealed interface ListDialog {            // saved as the String key listDialog, below
    data object DateFilterSheet : ListDialog        // section 3.5
    data class DateEndPicker(val end: RangeEnd) : ListDialog   // the From or Until DatePickerDialog of section 3.5
    data object RangePicker : ListDialog            // the Calendar DateRangePicker, section 4.4.2
    data object SetDate : ListDialog                // batch date picker, section 5.3
    data object RemoveDate : ListDialog             // "Remove date"'s confirmation, which replaces SetDate, section 8.18 (DEC-36)
    data object BatchDelete : ListDialog            // section 8.3
    data class Rename(val id: Long) : ListDialog    // ⋮ "Rename…" of Individual/Project, section 8.17 (DEC-113)
    data class DeleteEntity(val id: Long, val n: Int, val m: Int) : ListDialog   // ⋮ "Delete…": the impact counts, section 8.4
}
```

The search text is not a UiState field: the search field reads `NoteListViewModel.searchText`, snapshot state that changes in the frame of each edit (section 3.3, DEC-99).

Saved per perspective in the entry's `SavedStateHandle` (DEC-28): it survives rotation and process death and starts empty on a cold start. Each value is held in a `MutableStateFlow` written together with its keys, so a change of several keys (date kind and ends, day and range) applies as one; an unknown `listDialog` value restores as no dialog (DEC-99). `savedListDialogOf(key): SavedListDialog?` (`ListDialogKey.kt`, the pattern of the editor's `savedDialogOf`, section 6.14) reads the key back as `SavedListDialog.Shown(dialog)`, or, for `DeleteEntity:<id>`, as `SavedListDialog.DeleteEntity(id)`, whose counts are read again.

| Key | Type | Content |
|---|---|---|
| `personId`, `projectId` | `Long?` | Secondary person and project filters |
| `dateKind`, `dateFrom`, `dateTo` | `String`, `Long?`, `Long?` | Date filter: `"Any"`, `"Undated"` or `"Range"` with epoch days |
| `searchOpen`, `searchText` | `Boolean`, `String` | Search bar state and raw text |
| `selection` | `LongArray?` | Selected note ids; absent = not in selection mode, or a selection of more than 1,000 ids (budget below): a larger selection removes the key rather than leaving an older, smaller value, so absent always means no saved selection |
| `day`, `rangeFrom`, `rangeTo`, `month` | `Long?` | Date only: selected day, or range ends; first day of the displayed month (epoch days) |
| `listDialog` | `String?` | The open `ListDialog`: its simple name, with the end for `DateEndPicker` or the entity id for `Rename` and `DeleteEntity`, for example `"DateEndPicker:From"` or `"Rename:12"`; absent = none |
| `renameText` | `String?` | Individual and Project: the rename dialog's text (section 8.17, DEC-113), at most `MAX_NAME_CHARS` (200) UTF-16 units; present only while `Rename` is open |
| `handledLeaves` | `Int` | The last `leaveCount` of section 2.1 this ViewModel has handled |
| `unsavedChoice` | `Long?` | Individual and Project: a primary choice the settings could not save (section 4.2, DEC-99): the entity id, 0 once that entity was deleted or once "All people" / "All projects" could not be remembered (the picker body shows, DEC-112), absent or null for none |

- The Individual and Project primary is not in the `SavedStateHandle`: it is `SettingsStore.rememberedPersonId` / `rememberedProjectId` (DEC-28, architecture.md § Dependency injection), cleared by the existence probe when the entity disappears or by "All people" / "All projects" (DEC-112). The one exception is `unsavedChoice`, a choice (or an "All …") whose settings write failed (DEC-99, DEC-112 (3)): it is shown in place of the remembered id for the life of this saved state, so a process death keeps it and the next start does not.
- A restored `selection` is pruned to the ids of the first emission; if nothing remains, selection mode ends, and a restored `SetDate`, `RemoveDate` or `BatchDelete` dialog is dropped with it. A restored `SetDate`, `RemoveDate` or `BatchDelete` dialog without a restored `selection` (it held more than 1,000 ids) is dropped when the ViewModel starts, and its `listDialog` key is cleared.
- Every sheet and dialog of the list screen is a `ListDialog`, so each survives rotation and process death (section 8.1). `Rename` and `DeleteEntity` belong to the entity whose id they hold: they show only while Individual or Project shows that entity, and close (the rename text removed) when another entity or the picker body replaces it; a restored `DeleteEntity` keeps only its id and reads its counts again once the existence probe finds the entity, as the editor's impact dialog does (section 6.14). A delete dialog whose impact read returns after the tab shows another entity or its picker body is not opened (DEC-113 (6)). One impact read runs at a time: a "Delete…" tap while one runs does nothing, and every change of the open dialog cancels a read still running, so a read that returns after a Cancel opens nothing. A restored `Rename:<id>` or `DeleteEntity:<id>` in a perspective that shows no entity (All, Calendar, Orphans: a key no build of the app writes there) is dropped when the ViewModel starts and its key cleared. The selection inside an open `DatePicker` is UI-local (`rememberDatePickerState` is saveable) and not part of the ViewModel. Overflow `DropdownMenu`s are UI-local and are not restored after process death.
- `rowsRead`, `newNoteMarked`, the mark of a note just created, a reveal's wait and the row a list keeps across a return (`NoteListViewModel.keepRow`) are not saved: they live in memory only (section 3.11, DEC-110), so this table has no key for them.
- `NoteListScreen` saves, beside the list's scroll position (`rememberSaveable`), which primary that position belongs to (`PrimaryAnchor`: a short text of an entity id, an epoch day or a range, or the picker body; at most about 45 characters), so a primary chosen after a process death still starts its list at the top (section 3.11 rule 4, DEC-110 (4)). It is screen state, not a key of this table.
- Saved-state budget: the whole activity state stays below 500 KB (500,000 bytes, DEC-57), because it crosses Binder in `onStop`, in the oneway `activityStopped` call, whose limit is half of `system_server`'s Binder buffer (about 520 KB, shared with other pending oneway calls); above it `TransactionTooLargeException` (API 24+) crashes the app at `ON_STOP` and could lose the draft save (T22: 814,712 bytes failed). Hence the 1,000-id limit on `selection` (a larger selection survives rotation in the ViewModel but not process death) and the cap on the search text (section 3.3). The editor draft, the largest entry, is budgeted in section 6.14.

### 3.11 List position when rows change

`LazyColumn` follows its first visible item by key (section 3.1 item 4): when a new `rows` value arrives, the item that was first on screen stays first on screen. That keeps a scrolled list still while other rows move, but it goes wrong in three ways. At the very top it hides whatever arrives above the old first row. When the first visible row itself moves (an edit or an uncheck takes it to the top, a check to the end), the list scrolls along with it. And a list that comes back to the screen (from the editor, a picker, Settings or another tab, or after a rotation or a lock) gets a new `LazyListState` that holds only the index and offset: rows that changed while it was away shift it when they arrive before its first layout, and a list that returns from the editor first shows its last rows (section 3.6), so a note just created arrived above the screen even at the very top (owner note 37). Three rules decide the position instead (DEC-110, Q17), and a fourth starts the list of a newly chosen person, project, day or range at its top (Q27, rule 4). Rules 1 to 3 act in the composition that hands the new rows to the `LazyColumn`, through `listState.requestScrollToItem(index, offset)`, which overrides key anchoring for that one remeasure, so the rows and the position land in the same frame (the technique of section 3.9 item 4). None of rules 1 to 3 acts while a drag or fling is in progress (`isScrollInProgress`): `requestScrollToItem` would move the list under the finger. Rule 4 acts in the composition that first shows a new primary, also during a fling.

1. A list at its very top stays at its top.
   - At its very top means: in its last layout the first visible item had index 0 and offset 0. The rules read the last layout through `LastLayout` (`ui/notes/KeepAnchor.kt`): its first visible index, offset and key (`scrollPosition` gives the index and offset together), whether a scroll is in progress, and the last visible item that ends at or above `viewportEndOffset - afterContentPadding` (`lastWholeIndex`, -1 for none), read without observation (`Snapshot.withoutReadObservation`), so `NoteListBody` does not recompose on every scroll frame. `LastLayout.of(listState)` delegates to the pure `LastLayout.of(layoutInfo, index, offset, scrollInProgress)`.
   - When a new `rows` value arrives whose first row differs from the first row of the previous value, such a list asks for item 0 at offset 0 (`TopAnchor`, `ui/notes`). So a new note, a note edited or unchecked (it moves to the top, DEC-21, DEC-23) and rows that a cleared filter or search brings back above the old first row show at the top. In the single-column Calendar item 0 is the `MonthGrid`, which stays where it is.
2. The list an editor returns to reveals the note that editor created.
   - The mark. When the editor's entry is popped, `EditorViewModel.onCleared` waits for the save `Mutex`, which resumes waiters first in, first out, so the saves that leaving started have returned: the one the entry's `ON_STOP` starts at the pop and the one the end of its composition starts (section 6.8). Then it marks the note in `NewNoteMarker`, with its key's `visit` (DEC-100), if the editor was opened for a new note (`noteId = null`), its draft holds an inserted note id, the draft was not discarded (the note was deleted in the editor, or is gone) and the draft's `epoch` is the current `dataEpoch`. Whether that last save succeeded does not matter: a note inserted earlier, when a picker opened, is revealed as stored, next to the "could not be saved" snackbar. `NewNoteMarker` is an application-scoped member of `UiGraph` ([architecture.md § Dependency injection](architecture.md#dependency-injection)) that holds that id and nothing else, in memory only: never in a `SavedStateHandle`, a navigation key or the settings, and gone with the process. A newer mark replaces an older one.
   - Only the editor's return. The mark comes after the editor's exit animation, so it is bound to the pop: `Navigator.back()`, which Back, the predictive back gesture and Save all go through, tells `NewNoteMarker` the `visit` of a new note's editor it pops (`expect`), and the marker keeps a mark only with that `visit`. Every other navigation clears the expectation and the mark: `Navigator.open` (a row, the create button, a chip, the title, Associate, Settings; also when it does not push the key, a double tap, DEC-100) and every tab change. So a tab switch or another screen opened between Back and the mark drops the reveal, and an editor that is cleared without a pop (the task removed from Recents, the activity finishing with the editor in a tab's stack) marks nothing. A rotation, a lock or Home in that moment do not navigate: the mark still comes, and the list takes it when it shows again. Back at the root of All in that moment finishes the activity; a relaunch in the same process then reveals the note once.
   - Taking it. The `NoteListScreen` that is the top entry (`LocalIsTopEntry`, section 2.4) takes the mark as soon as `NoteListUiState.newNoteMarked` shows one, with `NoteListViewModel.takeNewNote()`, which clears it, so it is used once (`NewNoteMarker.take()` clears the mark only; the expectation stays until `clear()`, the next `expect` or a data reset). After the editor closes, the top entry is the root of the tab it was opened from (section 1). On the embedded picker body of Individual or Project there is no list: `takeNewNote()` drops the mark and returns null.
   - Fresh rows. The rows shown when the mark is taken can predate the note. So `takeNewNote()` reads the same `NoteQuery` once more: the rows flow restarts, and every `rows` value carries the number of the read that produced it (`NoteListUiState.rowsRead`, section 3.10). Rows of an earlier read can still arrive after the restart, but they carry a lower number and never count. `takeNewNote()` returns the wait (`NewNoteWait`: the note id and the new read's number). The screen keeps it (`NewNoteReveal`, `ui/notes`, plain fields; `NoteListScreen`'s private composable `NewNoteEffects` takes the mark, and drops the wait on the picker body and on a drag) and judges the first `rows` whose `rowsRead` is at least that number (`NewNoteReveal.positionFor(rows, rowsRead, layout, headerItems)`: the position, or null). Until then the list shows its previous rows, so nothing flashes.
   - The reveal. If those rows hold the note at row index i, the list moves at once, without animation, so that the note's row is at the top of the screen: to item i plus the items before the rows (2 in the single-column Calendar, the grid and the selection header; else 0) at offset 0. When i is 0 and the list is at its very top, it asks for item 0 at offset 0 instead, which in the single-column Calendar keeps the grid above the note; there it does so only when the last layout showed the first row's place (item 2) entirely above the bottom content padding (`LastLayout.lastWholeIndex` is at least the header items), and otherwise the note's row goes to the top. On the owner's Poco F7 (Physical A) at font scale 1 that place never fits: the `MonthGrid` always has six rows of up to 56 dp, and with the selection header the first row ends at 2159 px against a limit of 2073 px (T28), so there the note's row always goes to the top and the grid scrolls off, as at font scale 2; M-28 has the owner judge it. A not-done note is the first row (DEC-23), so it shows as the top row. A note saved as done is the last row, and the list stops at its end, so it shows as the last row, above the create button's clearance (section 2.3). A note found anywhere else, which only a clock set back can cause (DEC-20), moves to the top of the screen.
   - Hidden or interrupted. If those rows do not hold the note (a filter, the search or the perspective hides it, or a link the list needs was removed in the editor), nothing moves and the wait ends. A scrolled list then does not jump to the note when the filter is cleared later; a list at its very top shows the rows that come back (rule 1). A drag or fling in progress when those rows arrive, or a drag that started after the mark was taken (`DragInteraction.Start` on `listState.interactionSource`), also ends the wait without a move.
   - What never starts a reveal. Only a mark does. The screen drops a wait when it leaves composition (a rotation, a lock, a tab switch, a covering screen), shows the picker body or shows a new primary (rule 4). A data reset clears the mark ([architecture.md § Data reset](architecture.md#data-reset)). After a process death no mark is left, so a note whose editor finished before it is not revealed; rule 1 still applies.
3. A list that is not at its very top keeps its position, also for edits.
   - When a new `rows` value arrives and holds the row that was first on screen in the last layout, unmoved, key anchoring keeps that row first on screen at the same offset.
   - When that row moved, because its done state or the time the canonical order sorts it by changed (`NoteRowUi.orderedAt`, section 3.7: the `updated_at` of a not-done note, the `checked_at` of a done one, DEC-23), the list asks for the last layout's first visible index and offset (`KeepAnchor`, `ui/notes`), as the toggle anchor of section 3.9 item 4 does: the rows around it stay where they were, and the row next to it takes its place. This covers an edit, a check or an uncheck made in the list, in the editor or by a batch action.
   - Across a return the list keeps that row as well. When `NoteListBody` leaves composition, it hands the row that is first on screen in its last layout (its id, done state and `orderedAt`; null when a header item or no row is first, so an older kept row is overwritten; the kept row it started from while no rows used it, `KeepAnchor.unusedSeed()`) to `NoteListViewModel.keepRow(KeptRow?)`, in memory only; the next `NoteListBody` of that list starts `KeepAnchor(seed, restored)` with `NoteListViewModel.takeKeptRow()` and the restored index and offset, read in the composition that creates it, before the `LazyColumn`'s first layout, because a layout of rows that are still empty or loading clamps the list's own position. With the first `rows` value that holds rows, it asks for that row at the restored offset when the row is there and unmoved, and for the restored index and offset when it moved or is gone. At a restored very top, or while a scroll is in progress, it gives no position: rule 1 applies. After a process death nothing is kept, and the list starts from the restored index and offset, as before. A kept row belongs to the primary it was kept under: `NoteListBody` drops one it has not used yet in the composition that first shows a new primary (rule 4).
   - A row that leaves the list (deleted, or no longer matching) leaves the index and offset as they were, as `LazyColumn` does when it cannot find the key.
4. A newly chosen primary's list starts at its top (Q27; built in SPEC T30).
   - What counts. A decided primary (an entity, a day or a range) other than the one the list's position belongs to: another person or project chosen in the title's picker; any person or project chosen on the picker body, after "All people" / "All projects" (DEC-112), after a deletion or at first start; another day or range in the Calendar (a day tap, Today, a new range, Clear range). `Loading`, the first decided primary of a list with no record (a cold start, a tab's first visit, a data reset), the same primary chosen again and a rename (same id) do not count. After a process death the record comes back with the position: the same primary keeps the restored position, another one counts.
   - The record. `NoteListScreen` keeps the primary that `listState` belongs to in `PrimaryAnchor` (`ui/notes`, plain fields), saved with the list's position (`rememberSaveable` with its `Saver`), so a picker covering the list, a tab switch, a rotation, a lock or a process death keep it. While the picker body shows, `pickerBody()` records the body, so whatever entity comes next is new, the earlier one included. The `Saver` saves the text `e:<id>`, `d:<epochDay>`, `r:<from>:<to>` or `b` (the body). `NoteListBody` takes it as its parameter `primaryAnchor`, right after `position`.
   - What it ends. In the composition that first shows a new primary, `NoteListBody` ends a reveal's wait (rule 2) and drops a kept row (rule 3) it has not used yet (`KeepAnchor.drop()`), both without a move, so a note marked or a row kept under one primary never places another.
   - The move. In that composition `NoteListBody` asks for item 0 at offset 0 in a list without header items (Individual, Project, the end pane of the two-pane Calendar), whether the rows are still loading (the `LazyColumn` is not composed then, and the request sets the position it starts from), empty or present. It acts also while a fling of the old list runs: the old position means nothing on another primary's rows, and the change comes from a tap outside the list. `requestScrollToItem` then launches the fling's stop and snaps at once; a frame applies the fling's scroll before it recomposes, and the stop runs before the next frame, so the snap stands. The single-column Calendar does not move while the grid or the selection header (items 0 and 1) is on screen, as it is for every day, Today, range or Clear range tap there: they keep their place and the new rows start right below the header (`PrimaryAnchor.startOf(headerItems, firstVisibleIndex)` gives no position). Its loading and empty items fill the viewport below the header (section 3.6), so the list is never shorter than its header plus a screen and the `LazyColumn` does not clamp its offset while a day loads or when it has no notes. A day whose rows end above the viewport's bottom still lets the `LazyColumn` settle its offset, as any list that becomes shorter than its screen does, and the grid then moves down by at most the missing height (M-30 has the owner judge it). Only when a row is its first visible item (a range dialog left open across a turn from the two-pane layout, whose end pane shares `listState`, and confirmed in portrait) does it ask for item 0 at offset 0 too.
5. Precedence in one composition: rule 4 when the primary changed; else the reveal, else the toggle anchor of section 3.9 item 4, else rule 1 at the very top or rule 3 below it, else key anchoring. Each helper still ends or updates its own state, so no anchor applies to a later, unrelated rows value. Rule 4 does not end a pending toggle anchor: the new primary's loading state, whose rows are empty, ends it as any rows value without its row does, and rule 4 first in the chain covers a rows value reached with that state skipped. `NoteListBody` runs the rules in its private composable `ListPositionRules` and reaches the screen only through its parameters `position: ListPositionHooks(reveal, takeKeptRow, keepRow)` and `primaryAnchor` (rule 4); `NoteListScreen` builds `position` from its `NewNoteReveal`, `vm::takeKeptRow` and `vm::keepRow` (internal, as `takeNewNote()` is), so `NoteListBody` stays free of the ViewModel; its parameter `headerItems` counts the items before the rows (the single-column Calendar passes the count of its keyed header items).

There is no message, button or announcement for any rule (Q17; snackbars carry no action, section 2.4), and no string is added. The order of the rows (DEC-21, DEC-23) and the tab re-tap scroll of section 2.1 are unchanged.

## 4. Perspective specifics

### 4.1 All

- Title "All notes" (`title_all`). Every note, in canonical order. §2 calls this a "timeline": it is the recency order of DEC-23; there is no date-ordered mode (spec errata).
- Chips: Person, Project, Date (with "Undated"). New notes start empty (DEC-38).

### 4.2 Individual and Project

The primary entity is `SettingsStore.rememberedPersonId` (Individual) or `rememberedProjectId` (Project), so it survives a cold start (DEC-28).

Before anything can be decided the primary is `Primary.Loading`. It holds until `SettingsStore.settings` has emitted (it is null until the first read) and, when an id is remembered, until the existence probe's first emission. While `Loading` the title is the tab title without a dropdown, the chips are hidden, the Search action does nothing, and the body shows nothing for 500 ms and then the centered progress indicator (`a11y_loading`). The picker body below appears only when no id is remembered or the probe emitted null, so it never flashes before a remembered entity is known. `Loading` happens only before this first decision: afterwards a new choice, or a collection restarted after the tab was left, keeps the shown primary (the picker body or the old entity) until the probe answers, and then only the rows clear and load under the new title (section 3.6, DEC-99).

Nothing chosen (no remembered id, the existence probe found the entity gone ([data-layer.md § Reactivity](data-layer.md#reactivity)), or "All people" / "All projects" was chosen in the title's picker, DEC-112):
- The title is "People" or "Projects", with no dropdown.
- The body below the app bar is the `EntityPicker` in its embedded single-select form (DEC-52, section 7): name search field, every entity including those with zero notes (DEC-33), each with "N notes · added <date>", sorted by `Collator`, then id (DEC-32). No "Any" row and no create row: persons and projects are created only from a note (§3).
- No entities at all: "(No data)" (`no_data`) and below it the hint "People are created in a note: tap + and use Add person." (`picker_empty_people_hint`) or "Projects are created in a note: tap + and use Add project." (`picker_empty_projects_hint`). A name search that matches nothing shows "(No data)" alone.
- The Search action focuses the picker's name search field (section 2.2). The filter chips are hidden. The create button is shown and creates a note without prefill.
- Tapping an entity stores its id in `SettingsStore` and shows its notes. If that write fails (a DataStore `IOException`, a full disk), its notes open anyway, nothing is remembered for the next start, and an error-styled snackbar says "Not enough free storage to remember this choice for next time." (`primary_not_remembered`, DEC-99). The choice is kept in the list's saved state (`unsavedChoice`, section 3.10) until a later choice or "All people" / "All projects" is saved (DEC-112); if its entity is deleted, the picker body returns rather than an older remembered entity.
- When the picker body returns (the entity is gone, "All …" was chosen or nothing is remembered), an open list search bar is closed and its text dropped, because the Search action now belongs to the picker's field. (When "All …" is chosen the bar cannot be open: the search bar replaces the title.)

An entity chosen:
- The title is the entity name followed by `ic_arrow_drop_down`. The whole title is one button (`Modifier.clickable(role = Role.Button, onClickLabel = "Change person" / "Change project")`, keys `a11y_change_person`, `a11y_change_project`; at least 48 dp high) that opens `PickerKey(kind, PickerPurpose.PerspectivePrimary(selectedId))` (section 7). Its first row, "All people" / "All projects", returns the tab to the picker body (below, DEC-112); picking an entity replaces the remembered id; Back keeps the current one (DEC-52).
- The list holds every note linked to the entity, with the secondary chips (Individual: Project, Date; Project: Person, Date, §2). Row summaries omit the primary entity (section 3.7).
- The secondary picker puts co-linked entities first: the Project chip of Individual passes `coLinkedTo = personId`, the Person chip of Project passes `coLinkedTo = projectId` (section 7.4, [data-layer.md § Editor loads, pickers and existence probes](data-layer.md#editor-loads-pickers-and-existence-probes)). This is how the Project perspective shows "everyone" related to a project (§2) without a stored person–project relation. In Project, batch Associate also lists the project's people first on its People tab (section 7.4, DEC-111).
- Changing the entity keeps the secondary filters and search text and clears the selection (DEC-36). The new entity's list starts at its first row (section 3.11 rule 4, Q27); choosing the same entity again in the title's picker keeps the position.
- New notes are prefilled with the entity (DEC-38).
- While the entity is shown, the top app bar has a third action after Search and Settings: the overflow button (`ic_more_vert`, "More options", `action_more`, test tag `entity_menu`; DEC-113, Q21), whose `DropdownMenu` (items wrapped in `SecureDialogWindow`, DEC-102; UI-local like every overflow menu) holds "Rename…" (`menu_rename_entity`) and "Delete…" (`menu_delete_entity`). It is not there while `Loading` or on the picker body, and the search bar and the contextual bar of selection mode replace the app bar, so it is not there in those modes either. Neither item navigates.
- "Rename…" opens the rename dialog (section 8.17) with the entity's name. "Rename" writes the trimmed name through `EntityRepository.rename` (DEC-113): the title and the pane title show the new name; the list keeps its rows, their order and its position, because no note changes (DEC-21, DEC-110); every list, chip and picker shows the new name, and pickers sort it into its new place (DEC-32). A Short snackbar says "Person renamed" / "Project renamed" (`person_renamed`, `project_renamed`); a name that did not change writes nothing and shows nothing; a failure shows the `AppError` text (section 11.13) in a Long snackbar and keeps the old name. Duplicates are allowed: there is no hint when the new name equals another (Q23).
- "Delete…" reads the shown entity's impact and opens the impact dialog of section 8.4 (DEC-34), the editor's dialog. "Delete" deletes it in the transaction of DEC-34 and shows "Person deleted" / "Project deleted" (`person_deleted`, `project_deleted`); nothing shows when it was already gone, and a failure shows the `AppError` text and keeps it. Before the delete runs, the screen empties the picker body's name search and asks its list for the first row, as "All people" / "All projects" does (DEC-112 (4)), so the tab returns to its list of everyone from its first name; the existence probe forgets the remembered id (next bullet).
- When the entity is deleted, from an editor menu or from this tab's overflow menu (DEC-34, DEC-113), or replaced by a restore (DEC-84), the remembered id is cleared and the picker body returns.
- "All people" / "All projects" (DEC-112, Q18), the first row of the title's picker, returns `PickerResult.Primary(kind, null)`. The screen empties the body's name search and asks the body's list for its first row, then `NoteListViewModel.clearPrimary()` removes the remembered id of this kind (`SettingsStore.clearRemembered(kind)`, whatever id it holds, also one behind an unsaved choice) and resets `unsavedChoice`: the picker body shows, and every later start opens on it until an entity is chosen. The other perspective's remembered id stays. If that write fails (a full disk), the picker body shows anyway (`unsavedChoice` = 0, section 3.10), the error snackbar "Not enough free storage to remember this choice for next time." (`primary_not_remembered`) shows, and the next start opens on the remembered entity (DEC-99).
- "All …" changes nothing else: the secondary filters and the date filter stay (hidden while the body shows; they apply to the next entity, as for any change of entity); Back on the body or on an entity's list is the stack-level Back (to All) and never returns to the body, which only "All …", a deletion or a restore does; the create button on the body creates a note without prefill (DEC-38).
- The picker body at its very top stays at its top while its rows change (DEC-112 (4)): when its first row differs from the previous rows' first row and its last layout had the first visible item at index 0 and offset 0 with no scroll in progress, it asks for item 0 at offset 0 in that composition (`TopAnchor.positionForPicker(items, atTop)` with `LastLayout.atRestAtTop`, the rule 1 of section 3.11 for the body; the body has its own `TopAnchor`, which `NoteListScreen` passes to its private `PickerBody`). A body that comes back first shows the names it had when it was last shown (its ViewModel's last state; the upstream stops 5 s after the body leaves), then the names read again, which may include a person or project added in a note meanwhile; this rule keeps the first name on top. It also brings the first name back when a name search is cleared at the very top.
- While an after-unlock picture is drawn, the rows of the embedded picker body are transparent over it (section 7.2).

### 4.3 Orphan

- Title "Orphans" (`tab_orphans`). Every row shows "Orphaned" in place of the association summary (§6, DEC-27).
- Chips: Date (with "Undated"). Search through the app bar (§2 "content search").
- A note leaves the list on the next emission after any link is committed, from the editor or from batch associate (§6; §7 Batch Associate step 5). The selection is pruned to the remaining rows (section 5.5).
- New notes start empty (DEC-38). This is the main home of batch associate (§7), available as in every perspective (section 5).

### 4.4 Date (Calendar)

Title "Calendar" (`tab_calendar`). The primary filter is one day (day mode) or one closed range (range mode) (§2). Chips: Person, Project; no Date chip and no "Undated" (DEC-28).

Layout:
- Single column (the default): one `LazyColumn` whose first item is the `MonthGrid` (centered, at most 480 dp wide), second item the selection header, then the rows or the empty state. The grid scrolls away with the list.
- Two panes below the chip row when the window width is at least the expanded breakpoint (840 dp), or at least 600 dp while the window height is below 480 dp. The second case is a phone in landscape (DEC-01 forbids an orientation lock): there a single column puts the grid above the fold and the day list entirely below it, so every day tap would need a scroll (§2 Date UX 3). The start pane is 360 dp wide and holds the `MonthGrid` and the selection header in a vertically scrollable column; the end pane holds the list.
- Breakpoints come from `currentWindowAdaptiveInfoV2().windowSizeClass` (section 2.1; `currentWindowAdaptiveInfo()` is deprecated in adaptive 1.3.0), never from `Configuration` ([architecture.md](architecture.md)). Verify at setup: the breakpoint API of the pinned material3-adaptive (`isWidthAtLeastBreakpoint(WIDTH_DP_EXPANDED_LOWER_BOUND)`, `isWidthAtLeastBreakpoint(WIDTH_DP_MEDIUM_LOWER_BOUND)` and `!isHeightAtLeastBreakpoint(HEIGHT_DP_MEDIUM_LOWER_BOUND)`, or the `windowWidthSizeClass` and `windowHeightSizeClass` equivalents). Settled from the library classes (T16): the three `WindowSizeClass` calls exist in the pinned versions and are used.
- With an after-unlock picture, the MonthGrid, the selection header and the day list lie on the veil in both Calendar layouts; filled day circles and range bands stay opaque marks.

Initial and saved state:
- A fresh entry (cold start, DEC-28) opens on the current month in day mode with today selected (DEC-53); that list may be "(No data)".
- `day`, `rangeFrom`/`rangeTo` and `month` are saved (section 3.10), so rotation and process death keep the selection. When the date changes at midnight or with the time zone (`AppTime.todayFlow`), the today marker moves and the selection stays.

#### 4.4.1 MonthGrid

`MonthGrid` (`ui/common`, DEC-11) holds no state except its own `PagerState` (see Behavior); the displayed month, the selection and the marks are parameters:

```kotlin
@Composable
fun MonthGrid(
    month: YearMonth,               // displayed month
    today: LocalDate,               // from AppTime.todayFlow
    selection: DaySelection,        // Day(epochDay) | Range(fromDay, toDay)
    markedDays: Set<Long>,          // epoch days of the displayed month with matching notes
    firstDayOfWeek: DayOfWeek,
    onMonthChange: (YearMonth) -> Unit,
    onDayClick: (Long) -> Unit,
    onToday: () -> Unit,
    modifier: Modifier = Modifier,
    daysEnabled: Boolean = true,    // false in selection mode (section 5.1): day cells and "Today" disabled, months still change
)
```

| Part | Specification |
|---|---|
| Header | Month title from `DateFormat.getBestDateTimePattern(locale, "MMMMy")` (for example "November 2026"), `titleMedium`, a heading with `liveRegion = Polite` so a month change is announced. Then a "Today" `TextButton` (`action_today`), shown when the displayed month is not the current month or day mode does not have today selected. Then `IconButton`s `ic_chevron_left` "Previous month" and `ic_chevron_right` "Next month" (`a11y_previous_month`, `a11y_next_month`; auto-mirrored in RTL). The header is a `FlowRow`, so at large font sizes the buttons wrap below the title |
| Weekday row | Seven `DayOfWeek.getDisplayName(TextStyle.NARROW, locale)` labels starting at `firstDayOfWeek`, `labelMedium`, `onSurfaceVariant`. Hidden from accessibility (`clearAndSetSemantics {}`) because every day cell announces its weekday |
| First day of week | `androidx.core.text.util.LocalePreferences.getFirstDayOfWeek(locale, /* resolved = */ false)` with `locale = LocalConfiguration.current.locales[0]` (the locale every other formatter uses, section 11.14; it honors the Android 14 regional preference). It returns a String: `"sun"` → `SUNDAY`, `"mon"` → `MONDAY`, `"tue"`, `"wed"`, `"thu"`, `"fri"`, `"sat"`; an empty result (no preference) falls back to `WeekFields.of(locale).firstDayOfWeek`. Computed in `remember(locale)`, so it is re-read when the configuration changes. Computed by `DateFormats.firstDayOfWeek` (`rememberDateFormats()`, section 11.14). Settled from the androidx.core 1.19.1 classes (T16): the values are `"sun"` … `"sat"` and `""` (`DEFAULT`). Verify at setup on the device: the regional preference appears as the `fw` extension of the configuration locale |
| Grid | Always 6 rows × 7 columns, so the height does not jump between months. Only the displayed month's days have cells; the other positions are empty and not focusable. Column width = max(48 dp, available width / 7); 8 dp padding on each side while the available width is at least 352 dp, none below. Row height = max(48 dp, the day text height + 16 dp, min(column width, 56 dp)), so at 100 % font the grid is at most 6 × 56 dp tall. When the available width is below 336 dp (seven 48 dp columns) the grid scrolls horizontally inside its container instead of shrinking its cells below 48 dp (DEC-55) |
| Day cell | Day number (`DateTimeFormatter.ofPattern("d", locale)`), `bodyLarge`, centered in a 40 dp circle area. A 6 dp dot below the number when the day is in `markedDays` |
| Today | 1 dp ring around the 40 dp circle, drawn when the day is not a filled circle, and the number bold, both in the today accent (`todayAccent()`: `primary` in Default, `tertiary` in Ark and Doro, DEC-117 (6)); on the range band the number takes the band's `onPrimaryContainer`, on a filled circle `onPrimary` |
| Selected day (day mode) | Filled `primary` circle; number and dot in `onPrimary` |
| Range mode | Start and end days as filled `primary` circles; the days between them on a 40 dp high `primaryContainer` band that runs through their cells and joins the circles; numbers on the band in `onPrimaryContainer` |
| Marked day | The dot in `primary` (in `onPrimary` on a filled circle). A dot is a shape, so marks never rely on color alone (DEC-55) |

Behavior:
- Navigation between months: the arrows, and horizontal swipes through a `HorizontalPager` with one page per month from January 1900 to December 2100 (the `DatePickerDefaults.YearRange` used by every picker, section 3.5). `beyondViewportPageCount = 0`. The settled page is the displayed month; the arrows call `animateScrollToPage(page ± 1)`. Arrows are disabled at the ends of the range.
- Pager and `month` stay in sync without a loop: `MonthGrid` owns `rememberPagerState(initialPage = pageOf(month)) { 2412 }` with `pageOf(m) = (m.year − 1900) × 12 + m.monthValue − 1` (201 years × 12 months). `LaunchedEffect(month) { if (pagerState.settledPage != pageOf(month)) pagerState.animateScrollToPage(pageOf(month)) }` follows changes made by "Today", "Select range" or restored state. `LaunchedEffect(pagerState) { snapshotFlow { pagerState.settledPage }.drop(1).collect { if (it != pageOf(month)) onMonthChange(monthOf(it)) } }` reports swipes and arrows. Pages other than the one for `month` render with an empty `markedDays`, so a page that is only passing by during a swipe shows no marks until it settles.
- Marks: `NoteRepository` observes the marked days of the settled month with `fromDay`/`toDay` = its first and last day and the person, project and search values of the Date perspective's query ([data-layer.md § Perspective query](data-layer.md#perspective-query), DEC-53). A day is marked when at least one note dated that day matches those filters, checked notes included, so a marked day never opens an empty list.
- Tapping a day selects it in day mode (also from range mode). "Today" shows the current month and selects today in day mode.
- 200 % font: cells grow taller to fit the number; the grid never truncates its numbers. It scrolls horizontally only below 336 dp of available width (see Grid), the one place in the app where it does.

Accessibility of a day cell:
- `Modifier.clickable(onClickLabel = "Show notes for this day" (`a11y_day_click`), role = Role.Button, onClick = …)` plus `Modifier.semantics { selected = <selected day, or range start or end> }`. `Modifier.selectable` has no click-label parameter; the two modifiers give the same role, label and selected state.
- `contentDescription` = the date in `FormatStyle.FULL` (for example "Tuesday, 17 November 2026"), followed by the applicable parts in this order, each joined with ", " (`names_separator`): "today" (`a11y_day_today`), "has notes" (`a11y_day_has_notes`), "start of range" (`a11y_day_range_start`), "end of range" (`a11y_day_range_end`), "in range" (`a11y_day_in_range`). TalkBack adds "Selected" from the `selected` property.
- Grid semantics: `collectionInfo = CollectionInfo(rowCount = 6, columnCount = 7)` on the grid and `collectionItemInfo = CollectionItemInfo(rowIndex, 1, columnIndex, 1)` on each day cell.

#### 4.4.2 Selection header and range mode

The row below the grid labels the list (a heading):

| Mode | Text | Controls |
|---|---|---|
| Day | The selected day in `FormatStyle.FULL`; when it is today, followed by the label "Today" (`label_today`, `labelLarge`, in the today accent, DEC-117 (6)) | `TextButton` with `ic_date_range` "Select range" (`action_select_range`) |
| Range | "17 Nov 2026 – 23 Nov 2026" (`date_range_both`, MEDIUM dates) | "Select range" (reopens the picker with the current range) and an `IconButton` `ic_close` "Clear range" (`action_clear_range`) |

- "Select range" opens a `DatePickerDialog` that hosts a `DateRangePicker` (DEC-11, DEC-53) initialised with the current day as start and no end (day mode) or with the current range. Buttons "Cancel" and "OK"; OK is enabled only when both a start and an end are selected. Conversion follows section 3.5 rule 8. Verify at setup: `DateRangePicker` inside `DatePickerDialog` lays out at 200 % font on a compact phone.
- OK with start = end gives day mode on that day, otherwise range mode. Either way the displayed month becomes the month of the start, so the selection is never off screen (as "Today" does).
- "Clear range" returns to day mode with the range's first day selected; the displayed month stays.
- `CalendarSelectionHeader(…, enabled: Boolean = true)`: false in selection mode disables "Select range" and "Clear range" (section 5.1).
- The list shows every note dated inside the range, inclusive, in canonical order, never grouped by day (DEC-23, DEC-53); each row shows its date.
- New notes are prefilled with the selected day in day mode and with nothing in range mode (DEC-38).

## 5. Selection mode

Batch mode exists in all five perspectives with one action set (DEC-36). It is a state of `NoteListViewModel` (`selection: Set<Long>?`), not a navigation entry.

### 5.1 Entering and what changes

- A long-press on a row enters selection mode with that row selected (section 3.8). There is no other entry point. Entering first applies a pending search debounce at once (`searchText` → `NoteFilter.search`) and then selects the long-pressed row; if that row is missing from the next emission, pruning ends selection mode (section 5.5 rule 4). While selection mode is on no debounce can fire, because the search field is not shown, so the search filter cannot end the selection a moment after it began.
- While selection mode is on:
  - the contextual bar (section 5.2) replaces the app bar or the search bar; an active search text keeps filtering the list and reappears in the search bar afterwards;
  - the create button is hidden;
  - the filter chips are disabled, and in Date the day cells, "Today", "Select range" and "Clear range" are disabled (month navigation still works), so no accidental filter change can drop the selection;
  - a tap on a row toggles its selection, the done checkbox still only marks done or not done (DEC-54), and selected rows are highlighted with a trailing check mark (section 3.7);
  - the navigation bar stays usable; switching tabs ends selection mode (section 5.5).
- The selection holds note ids only and is saved (section 3.10).

### 5.2 Contextual top app bar

| Element | Content |
|---|---|
| Navigation icon | `ic_close`, "Exit selection" (`action_exit_selection`) |
| Title | "N selected" (`selected_count`, plurals), `titleLarge`, one line, with `liveRegion = Polite` so count changes are announced |
| Action 1 | `ic_select_all`, "Select all" (`action_select_all`) |
| Action 2 | `ic_add_link`, "Associate" (`action_associate`) |
| Action 3 | `ic_more_vert`, "More options" (`action_more`), a `DropdownMenu` with "Set date…" (`action_set_date`, leading `ic_edit_calendar`) and "Delete" (`action_delete`, leading `ic_delete`) |

- The composable is `SelectionTopBar` (`ui/notes`). Colors: `TopAppBarDefaults.topAppBarColors(containerColor = secondaryContainer, scrolledContainerColor = secondaryContainer)`, so the mode change is visible beyond the text whether the list is scrolled or not; the bar has no scroll behavior. While an action runs (section 5.3) its actions are disabled; "Exit selection" stays enabled.
- Until the batch associate picker exists (`PickerKey`, SPEC T18) the bar has no Associate action; `NoteListViewModel.associate` already takes the picker's result.
- There is no batch check or uncheck action (§7, DEC-36).

### 5.3 Actions

All actions work on the current selection pruned to the ids of the current query, read once with `NoteRepository.selectIds` when the action starts, after Individual or Project has decided its primary ([data-layer.md § Batch operations](data-layer.md#batch-operations)). The last list emission is not used: the list stops collecting 5 s after the screen stops observing it (`WhileSubscribed(5_000)`), so behind a full-screen picker it can be stale. If no selected id is left, selection mode ends with no repository call and no snackbar. N in every message is the number of selected notes, not the number of changed rows (DEC-36).

| Action | Flow | On success |
|---|---|---|
| Select all | `NoteRepository` returns the ids of the full current query (the same `NoteQuery`: primary, chips, search; checked and off-screen notes included; `selectIds` in [data-layer.md § Perspective query](data-layer.md#perspective-query)). They replace the selection | Selection mode stays; the title shows the new count |
| Associate | Opens `PickerKey(EntityKind.Person, PickerPurpose.BatchAssociate(selectionSaved, coLinkedTo))` with the purpose from `NoteListViewModel.associatePurpose()` (`selectionSaved`: the `selection` key of section 3.10 is present, DEC-57; `coLinkedTo`: the chosen project in Project, else null, so that the People tab lists that project's people first, section 7.4, DEC-111): the two-tab picker of section 7.6. Its "Associate" button returns the chosen persons and projects, including names created there (DEC-33). The ViewModel calls `NoteRepository.associate(noteIds, personIds, projectIds, newPersons, newProjects)`: one transaction, additive, existing links ignored (DEC-36). Back in the picker returns nothing and keeps the selection | Snackbar "N notes associated" (`batch_associated`); selection mode ends |
| Set date… | Opens a `DatePickerDialog` titled "Set date" (`dialog_set_date_title`; the `DatePicker`'s title slot holds that title as a `DialogTitle`, a heading (section 8.1, DEC-116), with the padding of the default title: start 24 dp, end 12 dp, top 16 dp, `DatePickerTitlePadding`), initially showing the date that every selected note shares, else no selection and the current month. Buttons, end-aligned: "Remove date" (`action_remove_date`), "Cancel", "OK" (enabled while a day is selected), mapped onto the two slots of `DatePickerDialog`: `confirmButton = { TextButton(onClick = ok, enabled = state.selectedDateMillis != null) { Text(action_ok) } }` and `dismissButton = { Row { TextButton(removeDate) { Text(action_remove_date) }; TextButton(cancel) { Text(action_cancel) } } }`. OK calls `NoteRepository.setDate(noteIds, day)`. "Remove date" asks first: the confirmation of section 8.18 replaces the picker, and only its "Remove date" calls `NoteRepository.setDate(noteIds, null)`; its "Cancel", Back or a tap outside writes nothing and keeps the selection, and the picker does not come back (DEC-36). Conversion as in section 3.5 rule 8 | "Date set on N notes" (`batch_date_set`) or, after the confirmation, "Date removed from N notes" (`batch_date_removed`); selection mode ends |
| Delete | Opens the batch delete dialog (section 8.3). Confirm calls `NoteRepository.deleteNotes(noteIds)`: one transaction (DEC-35, DEC-36) | "N notes deleted" (`batch_deleted`); selection mode ends |

- Every action is one repository call and one transaction (§9, DEC-36). The UI never loops over notes.
- ViewModel entry points: `enterSelection(noteId)`, `toggleSelection(noteId)`, `exitSelection()`, `onTabLeft(leaveCount)`, `selectAll()`, `openSetDate()`, `setDateOfSelection(epochDay: Long)` (OK), `openRemoveDate()` (the picker's "Remove date": opens `ListDialog.RemoveDate` in place of `SetDate`, only while `SetDate` is open, in selection mode and while no action runs; otherwise it does nothing), `removeDateOfSelection()` (the confirmation's "Remove date": acts only while `RemoveDate` is open, as the confirms of DEC-113 (4) do, so no date is removed without it), `openBatchDelete()`, `deleteSelection()` and `associate(personIds, projectIds, newPersons, newProjects)`.
- While Select all or an action runs, `NoteListUiState.batchRunning` is true: the contextual bar's actions and the buttons of the Set date, remove-date and batch delete dialogs are disabled, and a second call does nothing. "Exit selection", Back and a new long-press stay available. Select all is single-flight like the actions and shows no snackbar on success.
- The Set date, remove-date and batch delete dialogs stay open, with their buttons disabled, while their action runs. Success closes the dialog together with selection mode; a failure closes the dialog and keeps the selection.
- A failed action, a failed Select all or a failed read of the current ids shows its `AppError` text (section 11.13) in a Long snackbar and keeps the selection, so the user can retry.
- Select all and each action belong to the selection they started from. If that selection ended meanwhile (Exit, then a new long-press while it ran), the result never replaces, prunes or ends the later selection and never closes its dialog; the snackbar still shows.
- Snackbars are Short, without an action: there is no undo (§7, DEC-36).

### 5.4 Selection in the pickers and dialogs

- The picker and the dialogs do not change the selection. The list screen below them keeps it, and the result arrives in its ViewModel through the Result API (section 7.7).
- A selection of more than 1,000 ids is not saved (section 3.10), so Android closing the app loses it. The Set date, remove-date and Delete dialogs are then dropped (section 3.10), and an Associate picker opened over such a selection closes at once when it comes back, without a message, instead of linking nothing (`EntityPickerViewModel.selectionLost`, section 7.7, DEC-57).
- If the list changes while the picker is open (for example a save on leave from an editor closed just before, still running in `applicationScope`, unlinks or re-dates a selected note), the ViewModel prunes the selection to a fresh read of the current query's ids before calling the repository (section 5.3). A restore never reaches this point: it resets navigation and every ViewModel with it (DEC-84, section 5.5 rule 6).

### 5.5 Exit rules

Selection mode ends, and the selection is cleared, when:
1. the user taps "Exit selection" or presses Back (section 2.5);
2. an action succeeds (section 5.3);
3. the user deselects the last selected row;
4. pruning to a new list emission leaves no selected id (for example, every selected orphan received a link);
5. the user switches to another tab (DEC-36);
6. the list's filter changes in any other way: a filter cleared by an existence probe, the Individual or Project entity replaced or cleared, a restore (DEC-34, DEC-36, DEC-84).

Rule 6 is checked where each value changes, not by watching the query: `setEntityFilter` (also when the existence probe clears a vanished filter), the date filter, the Calendar's day or range and the applied search (the debounce, the ImeAction, clearing and closing the search bar) end selection mode only when the new value differs from the current one, so setting a filter to its current value keeps the selection. In Individual and Project another entity id ends it and a rename (same id) keeps it; a primary that resolves to `Primary.None` (the picker body, which has no rows to select) always ends it, also for a selection restored over a remembered entity that is gone (testing.md I-42 (g)), and a restored `SetDate`, `RemoveDate` or `BatchDelete` dialog closes with it.

A lock and unlock cycle, rotation and process death keep the selection (section 3.10).

## 6. Note editor

`EditorScreen` and `EditorViewModel` (`ui/editor`) create and edit one note. It is the only note screen: the §4 "note detail view" and the §3 "creation/editing screen" are the same destination, `EditorKey(noteId, prefill)`.

### 6.1 Layout

```
+-------------------------------------------------------------+
| <-  New note                                   (check) (:)  |  top app bar (6.2)
+-------------------------------------------------------------+
| Title / content                                             |  content field (6.3), grows with the text up to the viewport, then scrolls inside
|                                                             |
| People                                                      |  association area (6.4)
| (Alice  x) (Bob  x) (+ Add person)                          |
| Projects                                                    |
| (Alpha  x) (+ Add project)                                  |
|                                                             |
| (event) 17 Nov 2026   Overdue                         (x)   |  date field (6.5)
| [ ] Done                                                    |  done checkbox (6.6)
+-------------------------------------------------------------+
```

- The order is the §3 order: content, associations, date, checklist toggle; the icon menu is the top app bar's overflow.
- The body is one vertically scrolling column with 16 dp side padding, at most 720 dp wide and centered on wider windows. Sections are separated by 16 dp; the association area and the rows below it have a minimum height of 56 dp per row. The content field is at most the viewport high (section 6.3, DEC-105).
- The navigation bar is hidden (DEC-50).

### 6.2 Top app bar and overflow menu

| Element | Content | Behavior |
|---|---|---|
| Navigation icon | `ic_arrow_back`, "Back" (`action_back`) | Same as system Back: close the editor, which saves (section 6.8) |
| Title | "New note" (`editor_title_new`) when opened with `noteId = null`, else "Edit note" (`editor_title_edit`) | Stays the same for the whole visit, also after the first insert |
| Action | `ic_check`, "Save" (`action_save`) | Save now, even a blank new note, then close (section 6.8) |
| Overflow | `ic_more_vert`, "More options" (`action_more`) | `DropdownMenu`, items below |

Overflow items, in this order (§3 icon menu):

| Item (key) | Enabled | Opens |
|---|---|---|
| "Use template…" (`menu_use_template`) | Shown only in an editor opened for a new note (`noteId = null`); enabled while the content is blank by `TextWhitespace` or is still the untouched outline of a template picked in this editor (the last, or an earlier one that undo or redo brought back, section 6.15), shown disabled otherwise | Template dialog (section 8.21) |
| "Unlink person or project…" (`menu_unlink`) | the association area shows at least one chip (saved or created in this edit) | Unlink sheet (section 6.10) |
| "Delete person…" (`menu_delete_person`) | always | Delete picker for persons (section 6.11) |
| "Delete project…" (`menu_delete_project`) | always | Delete picker for projects (section 6.11) |
| "Delete note" (`menu_delete_note`) | always | Delete note dialog (section 6.12) |

A `HorizontalDivider` (8 dp vertical padding) follows "Use template…". A stored note's menu shows only the four §3 items. Adding the item to the §3 icon menu is DEC-120's erratum.

There is no "Discard changes" item: the editor saves on leave (DEC-37).

### 6.3 Content field

- One multiline M3 `TextField` for title and content (DEC-39): transparent container, no indicator line, `bodyLarge`, `TextFieldLineLimits.MultiLine(minHeightInLines = 6)`, `Modifier.heightIn(max = <viewport height>)` (section 6.13): it grows with the text up to the viewport's height, and a longer text scrolls inside the field, which keeps the caret in view and hands the rest of a drag or fling to the page (nested scrolling, DEC-105). Unbounded, the field crashed on a note taller than 262,142 px, the largest size a Compose `Constraints` holds (T22). The field still lays out its whole text, which Compose cannot do above 16,777,215 px, its layout limit: a note of 199,999 line breaks crashed the editor at 200 % font (T22). The line limit of section 6.9 keeps a note at 100,000 lines, about 13.7 M px at 200 % font on the owner's phone (Q14).
- Placeholder "Title / content" (`content_hint`, DEC-39) in `onSurfaceVariant`, shown while the field is empty. A blank existing note shows this placeholder, never "(No data)" (DEC-25).
- The text is plain and stored exactly as typed, Markdown included; nothing is rendered or trimmed (DEC-39, §12).
- Keyboard: `KeyboardType.Text`, `KeyboardCapitalization.Sentences`, autocorrect on, `ImeAction.Default` (Enter inserts a line break). The field is always wrapped in `NoPersonalizedLearning`, which always asks the keyboard not to learn (DEC-71, Q11), as in section 3.3 ([security.md § 11](security.md#11-keyboard-and-autofill-dec-71-q11)).
- Focus: a new note (opened with `noteId = null`) requests focus once, on the first composition after `loading` becomes false (section 6.14), and shows the keyboard, for low-friction capture (§10). A `focusRequested` flag in the `SavedStateHandle` prevents a second request after rotation or process death. An existing note opens without focus, so the keyboard does not cover it. It also takes focus, and the keyboard shows, once after a pick in the template dialog (section 6.15).
- State: `EditorViewModel` owns a `TextFieldState` saved through `SavedStateHandle.saveable(key = "content", saver = ContentStateSaver)`. That saver keeps the text and the selection only, never the undo history (DEC-37), so the history survives a rotation but not a process death. Opening a stored note starts with an empty undo history (DEC-104), so undo cannot empty the field and leaving cannot then save the empty text over the note. The field uses the `ContentCap` input transformation (section 6.9). Settled: `SavedStateHandle.saveable` works for `TextFieldState` in the pinned lifecycle-viewmodel-compose (T18). `TextFieldState.Saver` was replaced in T22 because it also saves the undo history. A pick clears the undo history when it held no step, like the load of a stored note (DEC-104, DEC-120).

### 6.4 Association area

The area that §3 calls "association area for Persons and Projects (multi-select, create-on-the-fly allowed)".

- Container: a `Column` with `Modifier.semantics { contentDescription = "Associate persons and projects"; isTraversalGroup = true }` (`a11y_associate`, verbatim §4), so TalkBack announces the area and then visits its chips.
- Two groups, people first. Each group has a label ("People", `assoc_people`; "Projects", `assoc_projects`; `labelLarge`, `onSurfaceVariant`) and a `FlowRow` (8 dp spacing) of chips:
  - One `InputChip` per linked entity: label = the name (one line, ellipsis, at most 240 dp wide), trailing `ic_close` (18 dp). A tap removes the link from the draft. Semantics: `Modifier.clearAndSetSemantics { role = Role.Button; contentDescription = …; onClick { … } }` with the content description "Remove %1$s" (`a11y_remove_link`), for example "Remove Alice".
  - Last in the row, an `AssistChip` "Add person" / "Add project" (`action_add_person`, `action_add_project`) with leading `ic_add`. It opens `PickerKey(kind, PickerPurpose.EditorLinks(selectedIds = <draft ids of that kind>, coLinkedTo, exceptNoteId, projectCount))` (section 7). For Add person, `coLinkedTo` holds the ids of the stored projects the draft links at that moment, sorted, `exceptNoteId` the draft's note id (null for a note never inserted, and when the draft links no stored project), and `projectCount` the number of projects the draft links, stored and created in this edit, so the picker lists the people of the note's projects first (section 7.4, DEC-111). For Add project the list is empty, the id null and the count 0 (Q20).
- Chip order: saved links by `Collator` on the name, then id (DEC-32, like row summaries), then entities created in the picker during this edit, in creation order. `EditorViewModel` sorts the chips itself, with a new `Collator` per pass (it is not thread-safe, and the locale may change). A created entity looks like any other chip; it is inserted only with the note save (DEC-33).
- Entities created in an earlier visit of this edit (DEC-111 (7), Q31). When the draft holds a person (for "Add person") or a project (for "Add project") that a picker of an earlier visit created and no save has inserted yet, the chip first saves the draft as leaving would (section 6.8; `EditorViewModel.requestLinks`), and the picker opens once that save is done, if the editor is then still the top entry (`EditorViewModel.takeLinksRequest { navigator.isTop(key) }`); otherwise the opening is cancelled. When that save ends while the editor is not composed, the request waits for its next composition. The save has inserted those entities and moved them into the draft's ids, so `selectedIds` holds them: the picker shows them checked, like every other link of the note, by name in the first group where it has groups (section 7.4). Unticking one and confirming removes it from the draft; it stays a stored entity, and the next save removes this note's link. Cancel or Back keeps it. A failed save shows the `AppError` text in the editor's Long snackbar and opens no picker, and a note that no longer exists closes the editor with "This note no longer exists.", as the save before the impact dialog does (section 6.11). Without such an entity the picker opens at once. From the tap until the picker opens, more taps on "Add person" or "Add project", and taps on "Delete person…" / "Delete project…" that would save first (section 6.11), are ignored, and so is such a tap while Save or Delete note runs; Save, Delete note, a dialog or sheet (the impact dialog of a delete pick too), a delete picker opened at once (`EditorViewModel.openDeletePicker`) or Back started after the tap cancels the opening. A chip of that kind removed during that save stays out of the draft: the save has already stored the entity, so the next save unlinks it and the picker lists it unchecked.
- The picker result replaces the ids the picker was opened with and appends the newly created names (section 7.7): the draft's ids of that kind become (draft ids − the ids passed as `selectedIds`) + the result's `ids`, so an id that joined the draft after the picker opened stays. Opening the picker covers the editor, and the save of this draft that this may start (section 6.8) inserts no entity of the picker's kind (the bullet above); it can insert the note, its links and entities of the other kind. `selectedIds` lists the draft's ids sorted, and the same ids are saved under `pickerBasePersonIds` / `pickerBaseProjectIds` until the result arrives (section 6.14). Removing a chip that stands for a created entity drops it; no later save inserts it (DEC-33), and only a save already running when the chip is removed can have inserted it (the bullet above).
- Link changes are draft changes, written by the next save (section 6.8); they bump `updated_at` (DEC-21).

### 6.5 Date field

- A row with leading `ic_event`, then the date in `FormatStyle.MEDIUM` or "No date" (`date_none`), then the "Overdue" label when the note is unchecked and its date is before today (DEC-26; same style as in rows, section 3.7), then, only while a date is set, a trailing `IconButton` `ic_close` "Remove date" (`action_remove_date`).
- The row except the remove button is one clickable node: `Modifier.clickable(role = Role.Button)` plus `Modifier.semantics { contentDescription = …; stateDescription = … }`. The content description is "Set or change date" (`a11y_set_date`, verbatim §4). The state description is the date text or "No date", followed by ", Overdue" when overdue.
- A tap opens a `DatePickerDialog` with a `DatePicker` (`showModeToggle = true`) showing the draft's date, else today. "Cancel" and "OK" (OK enabled while a day is selected). OK sets the draft date; conversion as in section 3.5 rule 8 (DEC-26).
- "Remove date" sets the draft date to none (the note becomes undated, §1). Future dates are allowed (§4).

### 6.6 Done checkbox

- A row with an M3 `Checkbox` and the text "Done" (`editor_done_label`). The row is one toggleable node: `Modifier.toggleable(value = checked, role = Role.Checkbox, onValueChange = …)` plus `Modifier.semantics { contentDescription = …; stateDescription = … }`. The content description is "Mark note as done" (`a11y_mark_done`) while unchecked and "Mark note as not done" (`a11y_mark_not_done`) while checked (verbatim §4); the state description is "Not done" (`state_not_done`) or "Done" (`state_done`) (DEC-55). The inner `Checkbox` has `onCheckedChange = null`.
- Saved note (`noteId != null` at the moment of the tap): writes at once through `NoteRepository.setChecked(noteId, target)` (DEC-22, DEC-37) and announces like a list toggle (section 3.9 step 5). It is not part of the draft and never makes the draft "changed". Editing a checked note keeps it checked (DEC-22).
- New note not yet inserted: changes the draft's `checked`. That counts as a change (section 6.8), and the note is inserted already checked with `checked_at = created_at` (DEC-22).

### 6.7 Prefill

- The create button passes `NotePrefill(personId, projectId, epochDay)` in the `EditorKey`, filled from the perspective's primary only (DEC-38, table in section 3.2): Individual → the chosen person; Project → the chosen project; Date in day mode → the selected day; Date in range mode, All, Orphan, and Individual or Project without a chosen entity → nothing. Secondary filters and the search text never prefill.
- A prefilled entity appears as a normal chip and a prefilled date as a normal date; the user can remove both. Chip names: stored links take theirs from `loadNote` (`NoteDetail.persons`, `NoteDetail.projects`); prefilled ids, the ids of a picker result and the links of a restored draft are resolved with the existence probe `EntityRepository.observe(kind, id).first()`; an entity created in this edit keeps its `NewEntity` name under its new id after the insert. An id that no longer exists is dropped from the draft without a message.
- Prefills are part of the draft's initial value, and so are the outlines of the templates picked in it (section 6.15, DEC-120), so a draft that holds only its prefill or an untouched outline is unchanged and is not saved on leave (DEC-37, section 6.8).

### 6.8 Saving, as the user experiences it

The draft lives in `EditorViewModel` and its `SavedStateHandle` (DEC-37). Persistence mechanics: [architecture.md § Threading](architecture.md#threading) (save on the entry's `ON_STOP`, in `applicationScope`) and [data-layer.md § Note save](data-layer.md#note-save).

When the editor writes:

| Trigger | New note (never inserted) | Existing note |
|---|---|---|
| Save action | Always inserts, even a completely blank note or one holding only its outline (§3 "prepare a note in advance"), then closes | Writes if content, date or links differ from the stored note, then closes |
| Back (system or toolbar), leaving by navigation, the app going to the background (`ON_STOP`) | Inserts only if the draft differs from its initial value (the prefill and the outlines of the templates picked in it are part of it, sections 6.7 and 6.15; while it was never inserted, empty content and each of those outlines count as its initial content) and is not blank | Writes if content, date or links differ from the stored note |
| "Add person" / "Add project" while the draft holds an entity of that kind created in an earlier visit of this edit (section 6.4, DEC-111 (7), Q31) | As on Back (the created entity makes the draft differ and not blank), then the picker opens | As on Back (the created entity is a change), then the picker opens |
| "Delete person…" / "Delete project…" while the draft holds an entity of that kind created in an earlier visit of this edit (section 6.11, DEC-111 (8)) | As on Back (the created entity makes the draft differ and not blank), then the delete picker opens | As on Back (the created entity is a change), then the delete picker opens |
| A pick in "Delete person…" / "Delete project…" (section 6.11, step 2) | As on Back, then the impact dialog opens | As on Back, then the impact dialog opens |
| Opening the note, scrolling, focusing | never | never (no `updated_at` change, DEC-21) |

- "Blank" means: content empty or equal to the outline of a template picked in this visit (section 6.15), no date, unchecked, no links and no created entities. This keeps "+ then Back", "remove the prefill, then Back" and "pick a template, then Back" (also once undo brought back an earlier template's outline) from creating empty notes, while the Save action still creates a deliberately blank note. The "not blank" condition is DEC-37's rule for a prefill that the user removed: such a draft differs from its initial value but holds nothing worth saving, so leaving inserts nothing (testing.md I-36 pins it; testing.md I-85 pins the template cases).
- Content compares by exact string equality, so whitespace edits count; a change that is reverted before leaving is no change (data-layer.md § Note save).
- Back is never intercepted: there is no "unsaved changes" prompt and no confirmation (DEC-37, architecture.md § Back behavior), so predictive back animates from the editor.
- `EditorScreen` calls `EditorViewModel.saveOnLeave()` on the entry's `ON_STOP` and when its composition ends ([architecture.md § Threading](architecture.md#threading)); a call that finds the draft equal to its baseline writes nothing.
- The editor leaves by itself through `EditorUiState.closed` (after Save, a delete, or a vanished note); the screen then calls `Navigator.back()` while it is the top entry.
- There is no "Saved" message on success.
- When the entry is popped, an editor opened for a new note whose draft was inserted and not discarded marks that note in `NewNoteMarker` once its last save has returned, also when that save failed, and the list it returns to reveals it (section 3.11, DEC-110). That is still no message.
- The Save action awaits the write before closing. If it fails, the editor stays open with the draft and shows the `AppError` text (section 11.13) in a Long snackbar. On an existing note whose content, date and links equal the stored note it writes nothing and closes; on a draft of an older data epoch it closes without writing ([architecture.md § Data reset](architecture.md#data-reset)).
- Other failures: a `loadNote` error closes the editor and posts the `AppError` text to `AppMessages`. A failed read of the draft-insert record (an `IOException` from `SettingsStore.draftInsert`) counts as no record, the residual risk accepted below; a failed `putDraftInsert` or `dropDraftInsert` is ignored, because the note is already saved and only the record is affected (a record left behind goes with the oldest-record limit of `SettingsStore` or the next data reset). Errors of the saved-note checkbox, of the save before the impact dialog or before a delete picker (section 6.11) or before a links picker (section 6.4), of an entity delete and of the note delete show in the editor's own Long snackbar (`EditorUiState.message`), not through `AppMessages`, because the editor stays open.
- A save on Back or `ON_STOP` runs after the editor has closed. If it fails, the save posts "The note could not be saved. %1$s" (`editor_save_failed`, the argument being the `AppError` text) to `AppMessages` (section 2.4), shown as a Long snackbar, because the editor's ViewModel is already gone.
- After the first insert the editor keeps the new `noteId`; later saves update that note and never insert it or its new entities twice (data-layer.md § Note save, caller rules).
- If the note no longer exists (`loadNote` returns null on open, or a save returns `NoteGone`), the editor closes without writing and posts "This note no longer exists." (`note_gone`) to `AppMessages`.
- After a restore, Start fresh or Erase, a draft opened before the data change is never written (architecture.md § Data reset).
- Entities created in a picker are inserted in the same transaction as the note save that uses them; a draft that is never saved creates none (DEC-33).
- Draft identity across process death. Android captures the saved state right after `onStop`, while the `ON_STOP` save in `applicationScope` may still be running, so a restored draft could insert the same note and its new entities a second time (no deduplication exists, §1). The draft therefore has a `draftKey`, a random UUID created with the draft and stored in the `SavedStateHandle` with the other `NoteDraft` fields (section 6.14). After the first `Saved` of an insert the editor first calls `SettingsStore.putDraftInsert(draftKey, DraftInsert(noteId, createdPersons, createdProjects))` ([architecture.md § SettingsStore](architecture.md#settingsstore)) and only afterwards updates its `SavedStateHandle` (the `noteId` is stored and the created entities move from the `new*` lists into the id sets), so the record exists whenever a restored state can predate the insert. A ViewModel restored with `noteId == null` calls `SettingsStore.draftInsert(draftKey)` before its first save and, on a hit, adopts the record exactly as after `Saved` ([data-layer.md § Note save](data-layer.md#note-save), caller rules). The record is dropped (`dropDraftInsert`) when the draft is finished: its last save has returned after the editor closed, the draft was discarded, or the note was deleted; a data reset drops every record. Accepted residual risk: the process dies between the database commit and the end of the DataStore write. In code, "finished" is `onCleared` (the entry was popped or its data epoch ended), which drops the record once the saves queued before it have returned (the same `Mutex`); a first insert that completes after `onCleared` writes no record, because the entry can no longer be restored, and drops any.
- After `deleteNotes` of the open note succeeds (section 6.12), the editor discards its draft: nothing is saved on leave and the draft-insert record is dropped. `NoteGone` stays the safety net for a save that races the delete.

### 6.9 Content limit

- The content holds at most 200,000 UTF-16 code units (DEC-24) and at most 100,000 lines, that is at most 99,999 line breaks (Q14); INV-1 in [data-layer.md § Invariants](data-layer.md#invariants).
- A line break is each character at which the editor's text layout starts a new line: U+000A (LINE FEED) and no other (`model.LINE_BREAK`, `MAX_CONTENT_LINES`). Established from the sources (Q14, 2026-11-22): Compose ui-text 1.12.1 lays out the field's text with Android's `StaticLayout`, which splits a text into paragraphs only after U+000A (`PrecomputedText.createMeasuredParagraphs` in the Android 16 sources); inside a paragraph, minikin's line breakers (`GreedyLineBreaker`, `OptimalLineBreaker`) break only where the line is full and treat no character as a forced break. Compose's own text code looks for U+000A only (`LayoutHelper` splits paragraphs there, `ParagraphIntrinsics` checks for it) and has no case for U+000D, U+2028 or U+2029 (its bytecode holds no such constant), and foundation 1.12.1 replaces U+000D (with U+FEFF) only in single-line fields, which the content field is not. So U+000D, U+2028 and U+2029 start no line and are not counted, nor are U+000B, U+000C and U+0085; a CR LF pair is one line break. `ContentCapUiTest` checks this in the field's layout on the device.
- `ContentCap`, an `InputTransformation` on the content field, cuts every change that would exceed a limit (typing, paste, IME commit). The character limit keeps the first 200,000 units; if unit 200,000 would split a surrogate pair (the unit at index 199,999 is a high surrogate), it cuts at 199,999 instead. The line limit keeps the first 100,000 lines: it cuts just before the 100,000th line break, which goes with everything after it. When one change exceeds both limits, the shorter kept text wins; when both keep the same text, the character limit is the one that cut (testing.md I-08).
- Each truncating change shows the notice of the limit that cut it, once, as a Long snackbar: "Notes are limited to 200,000 characters. The text was cut at that limit." (`content_truncated`) or "Notes are limited to 100,000 lines. The text was cut at that limit." (`content_lines_truncated`). The notice is posted with `isError = true`, which is what selects the Long duration (section 2.4).
- A stored note over either limit can only come from a backup written outside this app (restore check R-2 measures bytes, data-layer.md). The editor cuts it on load the same way and shows the notice of the limit that cut it. The cut text becomes the draft's initial value, so leaving without editing writes nothing; any edit saves the cut text.
- Why lines are capped: the content field lays out its whole text, and Compose cannot lay out anything taller than 16,777,215 px (section 6.3); a stored note of 199,999 line breaks and "x" crashed the editor at 200 % font (T22). At 200 % font a line is about 42 dp high, 137 px on the owner's Poco F7 (3.25x), so 100,000 lines lay out at about 13.7 M px there (`LongContentLayoutTest`, testing.md I-56). The cap counts line breaks, not laid-out lines, so two cases stay outside it. The margin is in pixels and shrinks on a denser screen: 100,000 lines of about 42 dp stay below the limit up to about 3.9x, and a larger "Display size" setting raises the density. And a line wider than the field wraps into more laid-out lines: at 200 % font on the owner's phone the limit is about 122,000 laid-out lines, so a note of 100,000 lines has room for about 22,000 wrapped ones, and only a long run of characters each wider than about a fifth of the field wraps into more.
- There is no visible character or line counter.

### 6.10 Unlink person or project

- "Unlink person or project…" opens a `ModalBottomSheet` titled "Unlink person or project" (`unlink_title`, a heading through `Modifier.dialogTitle()`, section 8.1, DEC-116). It lists every chip of the association area (section 6.4), saved and created in this edit, in chip order, in two sections, "People" and "Projects" (`assoc_people`, `assoc_projects`; empty sections are omitted). Each row shows the name and a trailing `TextButton` "Unlink" (`action_unlink`) whose content description is "Unlink %1$s" (`a11y_unlink_entity`).
- "Unlink" removes that link from the draft at once, exactly like the chip's remove action, and the row disappears. On an entity created in this edit it discards the entity: nothing is inserted for it (DEC-33). It removes only this note's association; the person or project itself stays (§3).
- When no link remains, the sheet shows "This note has no person or project left and will move to Orphans." (`unlink_now_orphan`) and a "Done" button (`action_done`) (§3, DEC-27).
- The change is written with the draft (section 6.8).

### 6.11 Delete person or project

1. "Delete person…" or "Delete project…" opens `PickerKey(kind, PickerPurpose.DeleteEntity(linkedIds = <draft ids of that kind>))`: every entity of that kind, this note's links first (DEC-34, section 7.5). When the draft holds an entity of that kind that a picker of an earlier visit of this edit created and no save has inserted yet, the editor first saves the draft as leaving would (section 6.8; `EditorViewModel.requestDeletePicker`) and opens the picker once that save is done, if the editor is then still the top entry (`EditorViewModel.takeDeleteRequest { navigator.isTop(key) }`, DEC-111 (8)); otherwise the opening is cancelled, and when that save ends while the editor is not composed, the request waits for its next composition. That save has inserted the entity and moved it into the draft's ids, so `linkedIds` holds it: the picker lists it in the "Linked to this note" group, by name among the note's other links of that kind (DEC-32), under that header when the other group has rows too (section 7.4). The wait follows section 6.4: a failed save shows the `AppError` text in the editor's Long snackbar and opens no picker, and a new tap tries again; a note that no longer exists closes the editor with "This note no longer exists."; Save, Delete note, a dialog or sheet, a delete picker opened at once or Back started after the tap cancels the opening; from the tap until the picker opens, taps on "Add person" and "Add project" and Delete… taps that would save first are ignored, as such a Delete… tap is while an Add request waits or while Save or Delete note runs; a chip of that kind removed during that save stays out of the draft, so the picker lists that stored entity among the other entities (under "Other people" / "Other projects" when the note keeps another link of that kind) and the next save unlinks it. Without such an entity the picker opens at once.
2. When the picker returns an id, the editor first saves its draft if section 6.8 would save it on leave, so the counts include this note's link edits ([data-layer.md § Deletes](data-layer.md#deletes)).
3. It reads `EntityRepository.personDeleteImpact(id)` or `projectDeleteImpact(id)` and shows the impact dialog (section 8.4).
4. "Delete" calls `deletePerson(id)` or `deleteProject(id)`: one transaction that recomputes the counts, removes the links and the entity, and changes no `updated_at` (DEC-34). The editor removes the entity from its draft. Snackbar "Person deleted" or "Project deleted" (`person_deleted`, `project_deleted`); no message when the result says the entity was already gone.
5. "Cancel" changes nothing.
6. Perspectives and filters that referenced the entity reset by themselves (sections 3.4 and 4.2; DEC-34).

An entity of that kind created in an earlier visit of this edit is saved before this picker opens (step 1), so it is listed and deleted like any stored entity, and its impact counts this note. An entity of the other kind created in this edit never shows in this picker; the save that opening the picker starts may insert it.

### 6.12 Delete note

- "Delete note" opens the delete note dialog (section 8.2, DEC-35).
- "Delete" on a note that has been inserted calls `NoteRepository.deleteNotes(listOf(noteId))`, discards the draft (no save on leave, draft-insert record dropped, section 6.8), closes the editor, and posts "1 note deleted" (`batch_deleted` with count 1) to `AppMessages`, so it shows on the list. When the delete changed no row (the note was deleted elsewhere meanwhile), it closes with "This note no longer exists." (`note_gone`, section 6.8) instead. A failure keeps the editor and its draft and shows the `AppError` text in a Long snackbar.
- "Delete" closes the dialog at once, and further calls are ignored while the delete runs, so one tap deletes once and posts one message; the impact dialog of section 6.11 also closes at once. This replaces the disabled buttons of section 8.1 for these two dialogs.
- "Delete" on a draft that was never inserted discards it and closes the editor; nothing is written and no message is shown.
- "Cancel" changes nothing.

### 6.13 Keyboard and insets

- The body is `BoxWithConstraints(Modifier.fillMaxSize().padding(innerPadding).consumeWindowInsets(innerPadding).imePadding()) { Column(Modifier.fillMaxSize().verticalScroll(scrollState), horizontalAlignment = Alignment.CenterHorizontally) { Column(Modifier.widthIn(max = 720.dp).fillMaxWidth().padding(horizontal = 16.dp)) { /* sections of section 6.1; the content field gets heightIn(max = maxHeight) */ } } }`: the scrolling viewport ends above the keyboard, its height bounds the content field (DEC-105) and follows the keyboard in the same frame, the content is at most 720 dp wide and centered, the system-bar insets already applied by the `Scaffold` are not added twice, and the focused text field brings its caret into view while typing.
- `MainActivity` needs `android:windowSoftInputMode="adjustResize"` so IME insets reach Compose on every API level. The manifest itself is in [security.md § 9.1](security.md#91-manifest).
- Opening a dialog, sheet or picker from the editor hides the keyboard; returning does not reopen it, except after a pick in the template dialog, which focuses the content field and shows the keyboard once the window has focus again (section 6.15, DEC-120); a request not yet taken when the editor stops or leaves composition is dropped. Cancel, Back and a tap outside the template dialog leave the keyboard down.

### 6.14 Editor state

```kotlin
data class EditorUiState(
    val loading: Boolean,                  // true until loadNote (existing note) and the name probes finish; ends once, never returns
    val isNew: Boolean,                    // opened with noteId == null; drives the title and the template item (section 6.15)
    val noteId: Long?,                     // set after the first insert
    val date: LocalDate?, val overdue: Boolean,
    val checked: Boolean,
    val people: List<LinkChip>, val projects: List<LinkChip>,
    val dialog: EditorDialog?,             // DeleteNote | Unlink | DatePicker | DeleteImpact(kind, id, name, n, m) | Template
    val message: UserMessage?,
    val closed: Boolean,                   // the editor asks to leave: Save finished, the note was deleted or is gone
    val openLinks: EntityKind?,            // "Add person"/"Add project" after the save before its picker: take it (takeLinksRequest { navigator.isTop(key) }) and open that picker while on top (DEC-111 (7)); not saved
    val openDelete: EntityKind?,           // "Delete person…"/"Delete project…" after the save before its picker: take it (takeDeleteRequest { navigator.isTop(key) }) and open that picker while on top (DEC-111 (8)); not saved
    val focusContent: Boolean,             // a template pick asks for the field's focus once (DEC-120); not saved
) { override fun toString() = "EditorUiState(noteId=$noteId)" }   // DEC-70
data class LinkChip(val id: Long?, val newKey: String?, val name: String) {   // id for saved entities, newKey for created ones
    override fun toString() = "LinkChip(id=$id)"
}
```

- The content text is not in `EditorUiState`; it lives in the `TextFieldState` (section 6.3).
- While `loading` is true the body shows nothing for 500 ms and then a centered `CircularProgressIndicator` (`a11y_loading`). The content field, the chips, the date row and the checkbox are not composed, and Save and the overflow menu are disabled, so nothing typed can be overwritten by the loaded content and no action can run on a draft that is not loaded. Back still closes the editor, and nothing is saved because the draft equals its initial value.
- `EditorDialog` is saved as the String key `editorDialog` (its simple name). A restored `DeleteImpact` keeps only its kind and entity id and re-reads the name and counts with `personDeleteImpact` / `projectDeleteImpact`, so a restored dialog never shows stale counts. The selection inside an open `DatePicker` is UI-local, and the overflow menu is not restored after process death. A restored Template dialog opens once the draft has loaded.
- Saved in the `SavedStateHandle`: the `NoteDraft` fields except `content` ([data-layer.md § Note save](data-layer.md#note-save)) as `draftKey` (section 6.8), `noteId`, `date`, `checked`, `personIds`, `projectIds` (`LongArray`), `newPersonKeys` / `newPersonNames` and `newProjectKeys` / `newProjectNames`; the `epoch` of [architecture.md § Data reset](architecture.md#data-reset); the initial values `initialDate`, `initialChecked`, `initialPersonIds`, `initialProjectIds`; `templateText` (the outline the last template put in; the content of a never-inserted note's initial value, DEC-120); `earlierTemplateTexts` (an `ArrayList<String>` of the outlines that the earlier templates of this visit put in, distinct, oldest first, without the last: undo or redo can bring one back, and it then counts as untouched, section 6.15, DEC-120 (5); written only by a pick; absent in a state saved before SPEC T50, which then restores with none; in stage 1, together with `templateText`, at most the six built-in outlines per language used in the visit, about 0.6 KB, DEC-57); `loaded` (the draft holds the stored note's values, so a restore that died while loading loads again); `discarded` (a deleted or vanished draft is never saved, also after process death); `pickerBasePersonIds` / `pickerBaseProjectIds` (section 6.4); the content (`"content"`: text and selection only, section 6.3), `focusRequested` (section 6.3) and `editorDialog`. The initial content of an existing note is not saved: after process death it is reloaded with `loadNote`, which also tells whether an `ON_STOP` save already stored the draft.
- Verify at setup: an editor holding 200,000 characters (about 400,000 bytes when parcelled: one UTF-16 copy of the text; the undo history is not saved, DEC-37) plus five tabs, each with Select all over the 10,000-note fixture (at most 1,000 saved ids each, section 3.10), must keep the whole saved state below 500 KB and must not raise `TransactionTooLargeException` when the activity saves its state on the test phone, and on API 28 when an optional managed-device or emulator job runs (DEC-15, testing.md I-38). If it does, raise a DEC-37 amendment before changing where the draft is kept. The editor opens only at a tab root outside selection mode, so the test reaches this scenario with four tabs and the editor on All (testing.md I-38). Outcome on the owner's phone (T22, DEC-57): with `TextFieldState.Saver` the activity state was 814,568 bytes (transaction 814,712) and `ON_STOP` crashed with `TransactionTooLargeException`, which raised the DEC-37 amendment; with `ContentStateSaver` it is 414,432 bytes (transaction 414,576, device run B, 2026-11-22).

### 6.15 Templates (DEC-120)

A new note can start from one of six built-in outlines (FF-08 stage 1). The dialog is section 8.21; the save rule is section 6.8 with DEC-37 as amended.

- **Where.** Only in an editor opened for a new note (`EditorKey.noteId == null`): "Use template…" is the first item of its ⋮ menu, with a divider below it (section 6.2). A stored note's menu has neither, even when the note is blank.
- **When.** The item is enabled while the content is blank by `TextWhitespace` (empty, spaces, line breaks) or exactly equals the outline that a template picked in this editor put there: the last (`templateText`), or an earlier one that undo or redo brought back (`earlierTemplateTexts`, Saving below). Otherwise it is shown disabled (TalkBack says "disabled"). A template never inserts at the cursor and never replaces typed text other than spaces and line breaks; clearing the field offers the item again; a second template replaces an untouched first one. An editor that has asked to leave (`closed`) offers nothing.
- **The outline.** Line 1 is the name, a space, U+2013 and a space (`template_title_line`, `"%1$s – "`); each label follows on its own line as `"<Label>: "` (`template_label_line`), joined by `LINE_BREAK`, with no line break after the last. The six English outlines (`\n` is a line break; trailing spaces are text): `1:1 – \nAgreed: \nFollow-up: \nTopics: ` (cursor 6, 36 characters), `Meeting – \nOutcomes: \nActions: \nPurpose: ` (10, 41), `Interview – \nKey points: \nActions: \nQuestions: ` (12, 47), `Analysis – \nRecommendation: \nSummary: \nEvidence: ` (11, 49), `Decision – \nDecided: \nContext: \nOptions: ` (11, 41), `Risk – \nMitigation: \nImpact: \nLikelihood: ` (7, 42).
- **A pick** replaces the whole content in one `TextFieldState.edit` and puts the cursor at the end of line 1, so the topic typed next joins the name in the row title (DEC-39). When the undo history held no step before the pick (a new note before anything was typed, or right after a pick that itself found no step), it is cleared, so undo never removes the outline or brings back an earlier template; when it holds the user's own edits (anything typed in this visit, even a single space or a word erased again), it is kept, and undo first reverts the pick, then the earlier steps, an earlier template's outline among them; such an outline is untouched, so the item stays enabled on it (DEC-120 (9) (v)) and a leave keeps nothing (Saving, below; DEC-120 (11)). Every pick moves the outline of the template picked before it, if any, into the visit's earlier outlines (`earlierTemplateTexts`: each outline once, never the one now in `templateText`), whether the pick keeps the history or clears it. People, projects, date and done are untouched, the tab's prefill included (DEC-38). The placeholder "Title / content" disappears because the field is no longer empty.
- **Focus.** Once the activity window has focus again after the dialog, the content field takes focus and the keyboard shows, once (`EditorUiState.focusContent`, not saved). A request not yet taken when the editor stops or leaves composition (a rotation, a lock, Home) is dropped, so the keyboard never comes up after a return.
- **Saving.** For a never-inserted note, the outline of every template picked in this visit is part of its initial value (`templateText`, the last, and `earlierTemplateTexts`, the earlier ones, in the `SavedStateHandle`, so a rotation, a lock, Home and process death keep them): on any leave an untouched outline, an untouched outline with its prefill removed, an erased outline (the prefill kept or removed: empty content and each of those outlines count as the initial content), a second untouched template, and an earlier template's outline that undo or redo brought back, left as it is, the prefill kept or removed (type a word and erase it, pick Decision, pick Meeting, undo: Decision's outline is back; DEC-120 (11)), insert nothing; a link, date, tick or created entity added without typing inserts the note with its outline, or the empty note when the outline was erased; anything typed inserts it; Save always inserts it. Content compares by exact string equality with each of those outlines, so an outline with one more space is a change, and the same text typed or pasted again counts as untouched. After the first insert the stored note is the baseline, so a pick then is an ordinary edit that the next leave writes, and so is undo back to an earlier outline (section 6.8, DEC-37).
- **Language.** Names, labels and formats are strings.xml resources, resolved in the dialog in the current language; the outlines are kept as text, so a language change never makes an untouched note look changed.
- **Once saved** a template note is an ordinary note: the canonical order (DEC-23), the orphan rule, the row title (the first non-blank line trimmed by `TextWhitespace`, for example "Decision –" or "Decision – Budget") with the next two non-blank lines below it, the limits, and a search for "Decision" finds it together with any other note holding the word (DEC-29). Never "(No data)": an outline is not blank.
- **Later waves.** Wave B adds your own templates as a second group of the same dialog and, by default, "Save as template…" beside "Use template…"; wave C's "Related notes" forms its own menu group before the §3 items (DEC-120 (7)).

## 7. EntityPicker

`EntityPicker` (`ui/common`) is the only way to choose persons and projects. It is a full-screen destination (`PickerKey(kind, purpose)`, DEC-50) or, in Individual and Project without a chosen entity, the embedded body of the perspective (DEC-52). Its state holder is `EntityPickerViewModel`; options come from `EntityRepository` (`observeOptions`, [data-layer.md § Editor loads, pickers and existence probes](data-layer.md#editor-loads-pickers-and-existence-probes)).

### 7.1 Purposes

`PickerKey(kind: EntityKind, purpose: PickerPurpose)` is defined in architecture.md; `PickerPurpose` is defined here. Payloads hold ids, flags and counts only (`BatchAssociate.selectionSaved`, `EditorLinks.projectCount`), never names (architecture.md § Keys and stacks).

```kotlin
@Serializable
sealed interface PickerPurpose {
    @Serializable data class EditorLinks(val selectedIds: List<Long>, val coLinkedTo: List<Long>, val exceptNoteId: Long?, val projectCount: Int) : PickerPurpose  // editor "Add person/project"; coLinkedTo, exceptNoteId, projectCount: DEC-111 (empty, null and 0 for Add project, Q20)
    @Serializable data class BatchAssociate(val selectionSaved: Boolean, val coLinkedTo: Long?) : PickerPurpose   // selection bar "Associate"; selectionSaved: the list saved its selection (DEC-57); coLinkedTo: the chosen project in Project (DEC-111)
    @Serializable data class PerspectivePrimary(val selectedId: Long?) : PickerPurpose     // Individual/Project title
    @Serializable data class SecondaryFilter(val selectedId: Long?, val coLinkedTo: Long?) : PickerPurpose  // Person/Project chip
    @Serializable data class DeleteEntity(val linkedIds: List<Long>) : PickerPurpose       // editor "Delete person/project…"
}
```

| Purpose | Opened from | Mode | Title (Person / Project) | First rows | Confirm |
|---|---|---|---|---|---|
| `EditorLinks` | Editor "Add person" / "Add project" (section 6.4) | multi-select, one kind | "Add people" / "Add projects" (`picker_title_add_people`, `picker_title_add_projects`) | create row; entities created in this visit | "Done" (`action_done`) |
| `BatchAssociate` | Selection bar "Associate" (section 5.3) | multi-select, both kinds on two tabs; `kind` is the first tab (always `Person`) | "Associate" (`picker_title_associate`) | per tab: create row; entities created in this visit | "Associate" (`action_associate`) |
| `PerspectivePrimary` | Individual/Project title button (section 4.2) | single-select | "Choose a person" / "Choose a project" (`picker_title_choose_person`, `picker_title_choose_project`) | "All people" / "All projects" (`picker_all_people`, `picker_all_projects`; DEC-112) | a tap |
| `SecondaryFilter` | Person/Project chip (section 3.4) | single-select | "Filter by person" / "Filter by project" (`picker_title_filter_person`, `picker_title_filter_project`) | "Any person" / "Any project" (`picker_any_person`, `picker_any_project`) | a tap |
| `DeleteEntity` | Editor "Delete person…" / "Delete project…" (section 6.11) | single-select | "Delete person" / "Delete project" (`picker_title_delete_person`, `picker_title_delete_project`) | — | a tap |
| (embedded body) | Individual/Project with nothing chosen (section 4.2) | single-select | the perspective's title | — | a tap |

A create row exists only in `EditorLinks` and `BatchAssociate`: a person or project can be created only where it is linked to a note at once (§3, DEC-33).

### 7.2 Layout

Full-screen form, top to bottom:
1. `TopAppBar`. Multi-select: navigation icon `ic_close` "Cancel" (`action_cancel`), title, and the confirm `TextButton` as the action. Single-select: navigation icon `ic_arrow_back` "Back" (`action_back`) and the title.
2. `BatchAssociate` only: a `PrimaryTabRow` with the tabs "People" and "Projects" (`tab_people`, `tab_projects`); while a tab has chosen entities its label reads "People (2)" (`pluralStringResource(R.plurals.tab_with_count, n, label, n)`).
3. The name search field: a single-line `TextField` with leading `ic_search`, placeholder "Search people" / "Search projects" (`picker_search_people`, `picker_search_projects`), trailing `ic_close` "Clear search text" (`action_clear_search`) while not empty, `ImeAction.Done`, no autofocus (the keyboard would hide the list). Input longer than `MAX_NAME_CHARS` (200) characters is cut without a message, surrogate pairs kept whole, so the create row never produces a name that `EntityRepository` rejects (data-layer.md INV-9; names that arrive longer through a restore are not cut and are shown with ellipsis). The field is always wrapped in `NoPersonalizedLearning`, which always asks the keyboard not to learn (DEC-71, Q11), as in section 3.3 ([security.md § 11](security.md#11-keyboard-and-autofill-dec-71-q11)).
4. A `LazyColumn` with the rows of sections 7.3 and 7.4, keyed by `"any"`, `"all"`, `"create"`, `"new:<key>"`, `"header:<n>"` and the entity id. The two `BatchAssociate` tabs share one `LazyListState`, so a tab does not keep its own scroll position.

The embedded form has no app bar and no tabs: the search field and the list fill the perspective body under the perspective's own app bar.

The embedded body inside a tab root takes `rowContainerColor()` for its five row kinds (transparent over an after-unlock picture, DEC-118 (7)); the full-screen picker is its own NavEntry and always keeps `surface`.

Name search is a case-insensitive substring match on the name, done in memory with `SearchText.fold` (data-layer.md § Editor loads, pickers and existence probes). It filters every section; empty sections and their headers are hidden. Blank input shows everything.

### 7.3 Rows and duplicate display

| Row | Content | Interaction and semantics |
|---|---|---|
| Entity, multi-select | Leading `Checkbox` (`onCheckedChange = null`); the name (`bodyLarge`, up to 2 lines, ellipsis); supporting text "N notes · added <date>" (`picker_entity_meta`, plurals) | The row is `Modifier.toggleable(role = Role.Checkbox)`; min height 56 dp |
| Entity, single-select | The name and the same supporting text; a trailing `ic_check` on the currently chosen entity (`selectedId`) | `Modifier.selectable(selected = id == selectedId, role = Role.Button)`; a tap returns the entity at once. `DeleteEntity` rows use `onClickLabel` "Choose" (`a11y_choose`) and have no check mark |
| Created in this visit | Like a multi-select entity row, checked, with the supporting text "New" (`picker_entity_new`) instead of the counts | Unchecking it discards it; it is never inserted (DEC-33) |
| Create row | Leading `ic_add`; `Create "X"` (`picker_create`), or `Create another "X"` (`picker_create_another`) when a case-insensitive exact match exists (DEC-32) | Section 7.6 |
| "Any person" / "Any project" | The text; trailing `ic_check` while no filter is set | `SecondaryFilter` only; returns "no filter" |
| "All people" / "All projects" | The text; never a check mark | `PerspectivePrimary` only (DEC-112): `Modifier.clickable(role = Role.Button)`, test tag `picker_all`, min height 56 dp; returns no entity, so the list forgets its entity and shows its picker body (section 4.2) |
| Section header | Text (section 7.4), `titleSmall`, `primary`, 16 dp side padding | `Modifier.semantics { heading() }` |

- The supporting text is the duplicate display of DEC-32: `note_count` and the entity's `created_at` as a date (`AppTime.dateOf(createdAt)`, `FormatStyle.MEDIUM`), for example "3 notes · added 12 Nov 2026" or "0 notes · added 12 Nov 2026". Two entities with the same name stay two rows; nothing is merged (§1).
- Entities with zero notes are always listed (DEC-33).

### 7.4 Ordering and sections

`EntityRepository` delivers the options sorted by `Collator` on the name, then id (DEC-32), each with its `coLinked` flag when the picker asks for co-links ([data-layer.md § Editor loads, pickers and existence probes](data-layer.md#editor-loads-pickers-and-existence-probes)). The picker forms the groups itself, so each group keeps that order (DEC-111). The picker arranges them per purpose:

| Purpose | Arrangement, top to bottom |
|---|---|
| `EditorLinks` of people with `projectCount` above 0 (Add person on a note with a project) | Create row; entities created in this visit (creation order); header "People on this note's project" (`picker_section_note_project`, `projectCount` 1) or "People on this note's projects" (`picker_section_note_projects`, more) with the first group; header "Other people" (`picker_section_other_people`) with the rest. Checked and unchecked rows are not regrouped, so a row never jumps when it is ticked |
| `BatchAssociate` with `coLinkedTo` set (Project), People tab | Create row; entities created in this visit (creation order); header "People on this project's notes" (`picker_section_co_people`) with the first group; header "Other people" with the rest; not regrouped when ticked |
| `EditorLinks` and `BatchAssociate` otherwise (Add project, Q20; Add person on a note without any project; the Projects tab of `BatchAssociate`, Q20; `BatchAssociate` outside Project) | Create row; entities created in this visit (creation order); all entities in repository order. Checked and unchecked rows are not regrouped, so a row never jumps when it is ticked |
| `PerspectivePrimary` | "All people" / "All projects" (`picker_all_people`, `picker_all_projects`; DEC-112), shown whatever the name search holds; then all entities in repository order, the current one checked. No groups (DEC-111) |
| Embedded body | All entities in repository order |
| `SecondaryFilter` with `coLinkedTo = null` (All, Date) | "Any …"; all entities in repository order |
| `SecondaryFilter` with `coLinkedTo` set | "Any …"; header "People on this project's notes" (`picker_section_co_people`) or "Projects on this person's notes" (`picker_section_co_projects`) with the first group (the co-linked entities); header "Other people" / "Other projects" (`picker_section_other_people`, `picker_section_other_projects`) with the rest |
| `DeleteEntity` | Header "Linked to this note" (`picker_section_linked`) with the entities in `linkedIds` (an entity of that kind created earlier in the edit among them: it is saved before the picker opens, section 6.11); header "Other people" / "Other projects" with the rest (DEC-34) |

Headers appear only when both of their groups are non-empty; otherwise the single group is listed without a header.

The first group (DEC-28, DEC-111):
- What it holds. `SecondaryFilter`: the entities that share a note with `coLinkedTo`. `BatchAssociate`, People tab: the people who share a note with the chosen project. `EditorLinks` of people with `projectCount` above 0: the people linked to a note other than `exceptNoteId` that links any project of `coLinkedTo`, plus the people in `selectedIds`, that is, the people on the note's projects counted with this note as the editor holds it when the picker opens (a project created in this edit has no other note, so it adds only this note's people; with no stored project the group is `selectedIds` alone). The save that opening the picker may start (section 6.4, section 6.8) therefore cannot move anybody between the groups, whenever it lands. The picker forms no group on a project tab (Q20), whatever an `EditorLinks` key holds.
- Fixed while the picker is open. `EntityPickerViewModel` fixes each id's group when the id is first listed in this visit: the first group when the entity is flagged in that list or, for `EditorLinks`, is in `selectedIds`; the second otherwise. Later lists update the rows (counts, names, entities that appear or vanish) but move nobody, so a write that runs while the picker is open (an earlier editor's save on leave, section 5.4) moves nobody. An entity that first appears while the picker is open joins the group its flag gives it then. A person created in an earlier visit of the same edit is saved before the picker opens (section 6.4, DEC-111 (7)) and is in `selectedIds`, so it is in the first group from its first listing, by name among its people (it is a stored entity by then; only the people created in this visit stay above the header); the save of this draft that opening the picker starts inserts no person. A person that another write inserts while the picker is open (an earlier editor's save on leave) is grouped by its flag when first listed, as above. The groups live in the ViewModel, not in the shared flow: a rotation, a lock or a pause longer than the 5 s sharing timeout keeps them. They are not saved, so a picker rebuilt after Android closed the app forms them again from the data then, and a person whose links another write changed in between can be in the other group (DEC-111 (5)).
- Nothing is hidden: the two groups together list every entity of the kind, zero-note ones included (DEC-33), and the name search filters both.

### 7.5 Single-select variant

- A tap on an entity returns it and closes the picker (`PerspectivePrimary`, `SecondaryFilter`, `DeleteEntity`). In the embedded body, a tap stores the remembered id (section 4.2).
- `SecondaryFilter`: "Any person" / "Any project" returns "no filter" and clears that dimension.
- `PerspectivePrimary`: "All people" / "All projects" returns no entity (`PickerResult.Primary(kind, null)`); the list forgets its entity and shows its picker body (section 4.2, DEC-112).
- `DeleteEntity`: the editor receives the id and continues with the impact dialog (section 6.11).
- Back returns nothing; the opener keeps its current state.

### 7.6 Multi-select variant and the create row

- `EditorLinks` starts with the draft's saved links of that kind checked (`selectedIds`). Unchecking one and confirming removes it from the draft. Entities of that kind created in an earlier visit of the same edit are saved before the picker opens (section 6.4, DEC-111 (7), Q31), so they are among the draft's saved links in `selectedIds`: listed, checked, by name, in the first group where the picker has groups (section 7.4); unchecking one and confirming removes it from the draft, and Cancel or Back keeps it. Keys carry no names, so an entity is never passed before a save has inserted it.
- `BatchAssociate` starts with nothing checked: associating is additive and existing links are ignored (DEC-36). The confirm button is enabled once at least one entity is checked or created on either tab, and the result carries both kinds, so the list makes one `associate` call and one transaction (§7 step 2 "and/or", DEC-36).
- Create row (DEC-32, DEC-33):
  - Shown while the trimmed search text is not blank (blank names are rejected).
  - It reads `Create another "X"` when the folded trimmed text equals the folded name of any listed entity or of an entity created in this visit (`SearchText.fold`), else `Create "X"`. X is the trimmed text. Entities created in an earlier visit of the same edit are saved before a later visit of their kind opens (section 6.4, DEC-111 (7)), so they are listed and trigger "Create another" like any stored entity; duplicates stay allowed (§1).
  - A tap adds `NewEntity(key = <random UUID>, name = <trimmed text>)` to this visit's created list, checked, clears the search field and keeps focus in it. Nothing is written to the database (DEC-33).
  - Duplicates are allowed: the create row is offered even on an exact match (§1).
- `EditorLinks`: "Done" is enabled once the options have loaded, also with nothing checked (unchecking every link is a valid result). In every multi-select form the confirm button is disabled until the options have loaded.
- Confirm returns the result (section 7.7) and closes; a visit returns at most one result, so a double tap sends one. Cancel or Back discards the checks and the created entities.

### 7.7 Results and state

Results travel through the Navigation 3 Result API (architecture.md § Keys and stacks) under the one result key `PICKER_RESULT`: the picker calls `sendResult(PICKER_RESULT, result)` and then `Navigator.back()`; the opener receives it with `ResultEffect<PickerResult>(PICKER_RESULT)`. `PickerResult` and `PICKER_RESULT` are in `ui/common`.

```kotlin
sealed interface PickerResult {
    data class Links(val kind: EntityKind, val ids: Set<Long>, val created: List<NewEntity>) : PickerResult        // EditorLinks
    data class Associate(val personIds: Set<Long>, val projectIds: Set<Long>,
        val newPersons: List<NewEntity>, val newProjects: List<NewEntity>) : PickerResult                        // BatchAssociate
    data class Primary(val kind: EntityKind, val id: Long?) : PickerResult                                        // PerspectivePrimary, null = "All people" / "All projects" (DEC-112)
    data class Filter(val kind: EntityKind, val id: Long?) : PickerResult                                         // SecondaryFilter, null = any
    data class Delete(val kind: EntityKind, val id: Long) : PickerResult                                          // DeleteEntity
}
```

- Every result class overrides `toString()` to print kinds and counts only (DEC-70). `NewEntity` is the data-layer type (key plus name, [data-layer.md § Note save](data-layer.md#note-save)).
- The editor applies `Links` by replacing the ids it opened the picker with by `ids` and appending `created` to its created entities (section 6.4). The list screen applies `Associate` (section 5.3), `Primary` (section 4.2) and `Filter` (section 3.4). Results only ever reach the entry that opened the picker.
- Checked ids that no longer exist when the result is built are dropped; the repositories drop vanished ids again inside their transactions (data-layer.md § Note save, § Batch operations).
- `EntityPickerViewModel(kind, savedStateHandle, entityRepository, appTime, purpose: PickerPurpose? = null)`; a null `purpose` is the embedded body of Individual and Project (DEC-52). It saves in its `SavedStateHandle`: the search text (`search`), the checked ids (`checked`, `LongArray`), the created entities (`newKeys` / `newNames`, `ArrayList<String>`) and the current tab (`tab`); the second tab of `BatchAssociate` uses the same keys with the suffix `_Person` or `_Project`, so the embedded body saves only `search`. A `BatchAssociate(selectionSaved = false)` also writes the key `opened` (`KEY_OPENED`) when it is created; a ViewModel that finds it at creation was rebuilt after Android closed the app, the list's selection is gone, and `selectionLost` is true: `EntityPickerScreen` then calls `onBack()` at once, without a message and without a result (DEC-57). Initial values from the purpose (`selectedIds`) are applied only when the entry is first created, so rotation and process death keep the user's changes. The search text is the snapshot state `EntityPickerViewModel.search` of the current tab, written inside the field's `onValueChange` (DEC-99). Per kind it also holds the groups of section 7.4, each id's group fixed when the id is first listed, in memory only (a field of the ViewModel, so a restart of the shared flow keeps them): they are no saved key, so they cost nothing in the saved-state budget (DEC-57), and a picker rebuilt after Android closed the app forms them again (DEC-111 (5)).
- Its `uiState` is `EntityPickerUiState(loading, anyEntity, items: List<PickerItem>, tab: EntityKind, chosen: Map<EntityKind, Int>, canConfirm)`. `items` is the arrangement of section 7.4, built by the pure function `pickerItems(...)` as the sealed `PickerItem` (`AnyEntity`, `Create`, `New`, `Header`, `Entity`; `ui/common/PickerItems.kt`), whose `key` is the `LazyColumn` key of section 7.2. `chosen` counts the checked and created entities per kind for the tab labels; `canConfirm` enables the confirm button (section 7.6). The options flow restarts from the last list it had, so `loading` is true only before the first emission (section 7.8).
- The full-screen destination is `EntityPickerScreen(key, onResult, onBack)` (`ui/common`), which builds the ViewModel with the key's purpose and renders `EntityPicker`; `EntityPicker` takes its callbacks as one `PickerActions` holder.

### 7.8 Empty states

| Situation | Shows |
|---|---|
| No entity of this kind exists, purpose with a create row | "(No data)" (`no_data`) and "Type a name to create a person." / "Type a name to create a project." (`picker_create_hint_person`, `picker_create_hint_project`) |
| No entity exists, `PerspectivePrimary`, `SecondaryFilter` or the embedded body (no create row; reached from a list screen that has the + button) | "(No data)" and "People are created in a note: tap + and use Add person." / "Projects are created in a note: tap + and use Add project." (`picker_empty_people_hint`, `picker_empty_projects_hint`). `SecondaryFilter` still shows its "Any …" row above, and `PerspectivePrimary` its "All …" row (DEC-112) |
| No entity exists, `DeleteEntity` (opened from the editor, which has no + button and where Add person is right behind the picker) | "(No data)" alone; the user can only go Back |
| Entities exist but the name search matches none | "(No data)"; the create row, "Any …" and "All …" stay above it where offered |
| Options not loaded yet (no first emission) | Nothing for 500 ms, then the centered progress indicator (`DelayedProgress`, section 3.6) |

## 8. Dialogs

### 8.1 Common rules

- Every dialog is an M3 `AlertDialog` (Compose): title in `headlineSmall` and a heading (`DialogTitle`, next rule), the whole `text` slot (body, fields, acknowledgement checkbox and error texts) is one `Column(Modifier.verticalScroll(rememberScrollState()))`, so a dialog with three password fields stays reachable with the keyboard open at 200 % font; only the title and the buttons stay fixed. Buttons are at the bottom end with the dismiss button before the confirm button.
- Every dialog and sheet title is a heading, so TalkBack's heading navigation reaches it (DEC-116; testing.md I-68); material3 1.4.0 marks none by itself. `DialogTitle(text, modifier)` (`ui/common/DialogTitle.kt`) is a `Text` with `Modifier.dialogTitle()` (`semantics { heading() }`, the one definition) and takes its style and color from the slot it fills. Every `AlertDialog` passes `title = { DialogTitle(…) }`, and so do the Set date picker (section 5.3) and the notices dialog's top bar (section 9.7). The other date and range pickers keep M3's own title, its text and its padding, through `DatePickerDialogTitle(state)` and `DateRangePickerDialogTitle(state)`, which add the modifier: the picker-mode or input-mode title that the picker's display mode selects, for example "Select date" or "Select dates". The date filter and unlink sheets (sections 3.5, 6.10) put the modifier on their titles. A screen's top-bar title is plain text, unchanged by DEC-116: the screen root names the screen by `paneTitle` (section 2.2).
- A destructive confirm button ("Delete", "Replace", "Turn off", "Delete and start fresh", "Erase all data", and "Remove date" in the confirmation of section 8.18) uses `ButtonDefaults.textButtonColors(contentColor = colorScheme.error)`.
- Dialogs with password fields set `DialogProperties(dismissOnClickOutside = false)`, so a stray tap does not lose typed input; Back and "Cancel" still close them. Other dialogs keep the defaults.
- `securePolicy` stays `SecureFlagPolicy.Inherit` on every dialog, sheet, menu and date picker (DEC-67).
- Every dialog, bottom sheet and `DropdownMenu` wraps its content in `SecureDialogWindow` (`ui/common`, [security.md § 11](security.md#11-keyboard-and-autofill-dec-71-q11)), which keeps autofill out of that window. The wrapper goes inside the window, in its content lambda (for an `AlertDialog`, the `text` slot), never around the dialog (DEC-102). The security dialogs (the key-change dialogs of section 8.8, the turn-off-with-password dialog of section 8.14, the fingerprint password reset dialog of section 8.15, the password-first dialog of section 8.16, the backup and restore password dialogs, the restore confirmation, Start fresh and Erase) pass `hideOverlays = true` ([security.md § 9.4](security.md#94-task-hijacking-and-overlays)); no other window does, the Forgot screen's `key_change_failed` error dialog included (DEC-102).
- Which dialog is open is part of the owning ViewModel's UiState (`ListDialog`, section 3.10; `EditorDialog`, section 6.14; the Settings dialog, section 9.8), so it survives rotation and process death. Gate screens own no ViewModel except `ForgotPasswordViewModel`, whose state is limited to three fields, and the maintenance status host's `RestoreKeyViewModel`, which opens no dialog (DEC-90, DEC-101), so their dialogs (Erase, Start fresh, the fingerprint reset) are opened by a `rememberSaveable` flag of the screen instead (DEC-59). Password field contents never are: they live in `remember { TextFieldState() }` and are empty after recreation ([security.md § 6.2](security.md#62-fields-and-state), testing.md M-09).
- While an operation started by a dialog runs, its buttons are disabled; long operations continue under the maintenance overlay (section 10.6).

Password fields (`PasswordField`, `ui/common`): an `OutlinedSecureTextField` with its defaults ([security.md § 6.2](security.md#62-fields-and-state)) and a label, plus a trailing `IconButton` that switches `textObfuscationMode` between `TextObfuscationMode.Hidden` (the initial value) and `TextObfuscationMode.Visible`, with the content descriptions "Show password" / "Hide password" (`password_show`, `password_hide`). The component's default, `RevealLastTyped`, is never used: it shows each typed character briefly, which a screen recording captures even with screenshot protection off ([security.md § 6.2](security.md#62-fields-and-state)). Errors appear as supporting text in `error` color with `liveRegion = Polite`. On confirm, the dialog first runs the password policy of [security.md § 6.1](security.md#61-policy) on the field contents, in the policy's rule order; a violation keeps the text and shows the error under the offending field ("This password contains characters that cannot be used." `password_malformed`, for a lone surrogate; "Use at least 8 characters." `password_too_short`; "The passwords do not match." `password_mismatch`, under the repeat field). A current-password field is not checked against the policy: malformed or empty current input is answered as a wrong password (security.md § 6.1). Then it copies the text into `CharArray`s, clears every field and starts the operation (security.md § 6.2). A new password is always typed twice and needs the acknowledgement checkbox "I understand this cannot be recovered" (`password_ack`, verbatim DEC-64); the confirm button is enabled only when every field is non-empty and the checkbox is ticked.

### 8.2 Delete note (DEC-35, Q6)

| Part | Text |
|---|---|
| Title | "Delete this note?" (`dialog_delete_note_title`) |
| Body | "This cannot be undone." (`dialog_irreversible`) |
| Buttons | "Cancel" (`action_cancel`) · "Delete" (`action_delete`, destructive) |

Outcome: section 6.12.

### 8.3 Batch delete (DEC-35, DEC-36)

| Part | Text |
|---|---|
| Title | "Delete 1 note?" / "Delete %d notes?" (`dialog_batch_delete_title`, plurals on the number of selected notes) |
| Body | "This cannot be undone." (`dialog_irreversible`) |
| Buttons | "Cancel" · "Delete" (destructive) |

Outcome: section 5.3.

### 8.4 Delete person or project: impact (DEC-34)

Shown by the editor after the delete picker (section 6.11), and by "Delete…" in the overflow menu of People and Projects for the entity the tab shows (section 4.2, DEC-113), both through one composable, `EntityDeleteDialog` (`ui/common`): the editor from its `EditorDialog.DeleteImpact` (section 6.14), the list from its `ListDialog.DeleteEntity` (section 3.10), whose title takes the name of the entity the tab shows. N = notes linked to the entity and M = those of them that would be left with no person and no project (M ⊆ N, [data-layer.md § Deletes](data-layer.md#deletes)).

| Part | Text |
|---|---|
| Title | `Delete person "%1$s"?` (`dialog_delete_person_title`) / `Delete project "%1$s"?` (`dialog_delete_project_title`), with the entity name |
| Body | Sentence A, sentence B (only when N ≥ 1), then "This cannot be undone." (`dialog_irreversible`), joined with single spaces |
| Buttons | "Cancel" · "Delete" (destructive) |

Sentence A:

| Case | Text |
|---|---|
| N = 0 | "This person is not linked to any note." (`impact_person_not_linked`) / "This project is not linked to any note." (`impact_project_not_linked`) |
| N ≥ 1 | "This person is linked to 1 note." / "This person is linked to %d notes." (`impact_person_linked`, plurals on N); for projects `impact_project_linked` |

Sentence B (N ≥ 1 only):

| Case | Text |
|---|---|
| M = 0 | "That note keeps other links and stays out of Orphans." / "All of them keep other links and stay out of Orphans." (`impact_none_orphaned`, plurals on N) |
| M = N | "That note will have no person or project left and will move to Orphans." / "All of them will have no person or project left and will move to Orphans." (`impact_all_orphaned`, plurals on N) |
| 1 ≤ M < N | "1 of them will have no person or project left and will move to Orphans." / "%d of them will have no person or project left and will move to Orphans." (`impact_some_orphaned`, plurals on M) |

Example: `Delete person "Alice"?` — "This person is linked to 12 notes. 4 of them will have no person or project left and will move to Orphans. This cannot be undone."

The counts come from `personDeleteImpact` / `projectDeleteImpact`; the delete itself recomputes them (DEC-34), so a stale dialog never deletes the wrong thing.

### 8.5 Unencrypted backup warning (DEC-83)

Shown before every export that will be plaintext (database mode `PLAIN` and "Encrypt backups" off), before the location is chosen or the share sheet opens.

| Part | Text |
|---|---|
| Title | "Back up without encryption?" (`backup_plain_title`) |
| Body | "This backup will not be encrypted. Anyone who gets the file can read all your notes, people and projects. To protect backups with a password, turn on Encrypt backups in Settings." (`backup_plain_body`) |
| Buttons | "Cancel" · "Back up anyway" (`action_backup_anyway`) |

### 8.6 Backup password (DEC-83)

Shown for every encrypted backup ("Encrypt backups" on, or the database encrypted; [security.md § 2](security.md#2-security-settings)). Order with the SAF path: after the user chose the location, because a password is never kept across an external activity (DEC-64, architecture.md § Result launchers and process death). Order with the share path: before the share copy is written.

| Part | Text |
|---|---|
| Title | "Protect the backup" (`backup_password_title`) |
| Body | "The backup file will be encrypted with this password. You need it to restore the backup, and it cannot be recovered. A long passphrase of several words is safest." (`backup_password_body`) |
| Fields | "Backup password" (`backup_password_label`), "Repeat backup password" (`backup_password_repeat`), checkbox "I understand this cannot be recovered" (`password_ack`) |
| Buttons | "Cancel" · "Back up" (`action_backup`) on the SAF path, "Share" (`action_share`) on the share path |

- "Cancel" on the SAF path ends the backup and calls `DbMaintenance.discardDocument(uri)`, which deletes the document only when the picker created it (its size is known to be 0); a document that already holds data is left untouched ([db-lifecycle.md § To a document (SAF)](db-lifecycle.md#to-a-document-saf), step 4).
- The backup password is independent of the startup password and never becomes one (DEC-83, security.md § 4).

### 8.7 Restore (DEC-84)

The steps, the validation and the swap are in [db-lifecycle.md § Restore](db-lifecycle.md#restore). `DbMaintenance.restore(uri, origin)` (origin `Ready` from Settings, the screen's own state from the Corrupt and KeyUnavailable screens) drives the questions through `DbMaintenance.status`, and the maintenance status host (section 8.12) renders one dialog per status, on Settings and on the Corrupt and KeyUnavailable screens alike. The user answers through `answerPassword`, `answerBiometric`, `answerConfirmation` and `cancelRestore`.

| `status` | Dialog |
|---|---|
| `Running(Restore, step)` while the gate is not in `Maintenance` (before the confirmation) | Title "Checking the backup…" (`restore_checking`), an indeterminate `LinearProgressIndicator` (determinate while `fraction` is known), button "Cancel" → `cancelRestore()`. Back does the same; no other dismissal |
| `NeedsBackupPassword(retry)` | Title "Encrypted backup" (`restore_password_title`); body "Enter the password that was set when this backup was made." (`restore_password_body`); a `PasswordField` "Backup password" (`backup_password_label`), empty; buttons "Cancel" → `answerPassword(null)` · "Continue" (`action_continue`) → `answerPassword(chars)`. With `retry = true` the field shows "Wrong password, or the file is not a Doro Organizer backup." (`restore_password_retry`): SQLCipher cannot tell the two apart. Attempts are unlimited and not throttled ([security.md § 5.3](security.md#53-backoff-dec-62)) |
| `NeedsBiometricUnlock(afterKekFailure)` (restore from the Corrupt screen in `PASSWORD` mode with a biometric slot) | No dialog of its own: the host calls `AppLockController.slotPrompt(AuthPurpose.RestoreKey)` once per status value and passes the result to `DbMaintenance.answerBiometric(cipherOrNull)`, through the activity-scoped `RestoreKeyViewModel` (DEC-101), so a rotation while the prompt is up neither cancels it nor starts a second one. With `afterKekFailure = false` (the first question) the system prompt (section 8.11) appears only when fingerprint unlock is available and the reminder is not due, where the reminder counts as not due after a Keystore failure of the password with a live slot earlier in this process that no successful password unlock or fingerprint reset has cleared since (DEC-86); otherwise `slotPrompt` answers `Ok(null)` at once and the next status is `NeedsDatabasePassword`, and every failure of the fingerprint falls back to the password question. With `afterKekFailure = true` (the DEC-86 fallback, row below) the host first calls `AppLockController.reportPasswordKekFailure()`: when it returns true, `slotPrompt(RestoreKey)` prompts even with the reminder due; when it returns false, the host answers `answerBiometric(null)` without a prompt. In this case the password cannot work, so every answer that does not yield the key ends the restore with `Err(KeyUnavailable)` and the error dialog below, never a second password question ([db-lifecycle.md § Origins and target key](db-lifecycle.md#origins-and-target-key)) |
| `NeedsDatabasePassword(error)` (restore from the Corrupt screen in `PASSWORD` mode, when the fingerprint did not provide the key: no biometric slot, the fingerprint question answered with null, or the slot key rejected) | Title "Enter your startup password" (`restore_db_password_title`); body "The restored data will be protected by your startup password. Enter it to continue." (`restore_db_password_body`); a `PasswordField` "Password" (`password_label`); "Cancel" → `answerPassword(null)` · "Continue" → `answerPassword(chars)`. `error` = `WrongPassword` shows "Wrong password."; `StorageFull` (the attempt could not be counted, so the password was not checked, DEC-75) shows the storage line of the password screen, `gate_password_storage_full`, in its place; `Throttled` disables the field and "Continue" and shows the countdown text, as on the password screen (section 10.2). The line under the field is `currentPasswordMessage` (`ui/common`): the countdown, else the storage line, else "Wrong password." |
| `NeedsConfirmation(preview)` | The confirmation below |
| (DEC-86) A Keystore (KEK) failure while the startup password of `NeedsDatabasePassword` is checked, with a live biometric slot | Not the `KeyUnavailable` error: the status becomes `NeedsBiometricUnlock(afterKekFailure = true)` and the restore asks for the fingerprint instead, through the row above, at most once per restore, also when the reminder is due; the kekBroken notice (section 2.4) follows once the app reaches `Ready`. Without a live slot, or when the fallback was already used in this restore, the restore ends with `Err(KeyUnavailable)`. The status sequence is [db-lifecycle.md § Origins and target key](db-lifecycle.md#origins-and-target-key)'s (step 3) |
| `Running(Restore, step)` while the gate is in `Maintenance(Restore, origin)` (after the confirmation) | The gate shows the maintenance overlay or screen with "Restoring backup…" (section 10.6) |
| `Finished(Restore, result)` | `Ok(RestoreCancelled)`: nothing. `Ok(Restored)`: the success message below. `Err(…)`: the error dialog below |

Confirmation (DEC-84: counts, irreversible replacement, resulting encryption state; §11 "explicit user confirmation"):

| Part | Text |
|---|---|
| Title | "Restore this backup?" (`restore_confirm_title`) |
| Body, paragraph 1 | "The backup contains %1$s, %2$s and %3$s." (`restore_confirm_counts`) with `preview.notes`, `preview.persons`, `preview.projects` as "%d note(s)" (`count_notes`), "%d person / people" (`count_people`), "%d project(s)" (`count_projects`) |
| Body, paragraph 2 | "Everything now in the app will be replaced. This cannot be undone." (`restore_confirm_replace`) |
| Body, paragraph 3 | By `preview.resultingMode`: `PLAIN` "After the restore, your data will be stored unencrypted on this device." (`restore_result_plain`); `DEVICE` "After the restore, your data will be encrypted on this device." (`restore_result_device`); `PASSWORD` "After the restore, your data will be encrypted and the app will still ask for your current startup password." (`restore_result_password`). Then, when `preview.encryptionTurnsOff` is false, "Your security settings stay as they are." (`restore_settings_kept`); when it is true, instead "Database encryption will be turned off. You can turn it on again in Settings afterwards." (`restore_encryption_turns_off`). Both sentences form one paragraph, joined by one space |
| Buttons | "Cancel" → `answerConfirmation(false)` · "Restore" (`action_restore`, destructive) → `answerConfirmation(true)` |

From the KeyUnavailable screen `resultingMode` is always `PLAIN`, and `preview.encryptionTurnsOff` is true when the replaced database was encrypted (the same condition as `Restored.encryptionTurnedOff`, [db-lifecycle.md § Interface and status](db-lifecycle.md#interface-and-status)). The dialog then says that the data will be stored unencrypted and that encryption will be turned off, and never that the security settings stay as they are: DEC-84 ("Restore never changes security settings") and DEC-86 meet here, and the confirmation must state the resulting encryption state truthfully.

Errors (the live data and the key state are untouched in every case):

| Part | Text |
|---|---|
| Title | "This file cannot be restored" (`restore_error_title`) |
| Body | The message for the result (table below), then "Your current data was not changed." (`restore_error_unchanged`) |
| Button | "OK" (`action_ok`) |

| Result | Message |
|---|---|
| `InvalidBackup(NotABackup)` | "This file is not a Doro Organizer backup." (`restore_error_not_backup`) |
| `InvalidBackup(NewerVersion)` | "This backup was made by a newer version of Doro Organizer. Update the app, then try again." (`restore_error_newer`) |
| `InvalidBackup(Incompatible)` | "This backup does not match this version of Doro Organizer." (`restore_error_incompatible`) |
| `InvalidBackup(Damaged)` | "This backup is damaged or incomplete." (`restore_error_damaged`) |
| `FileAccess` | "The selected file could not be read." (`restore_error_file_access`) |
| `StorageFull`, `KeyUnavailable`, `Unexpected` | The `AppError` text (section 11.13) |
| `DatabaseUnavailable` | "The operation could not run right now. Nothing was changed. Try again." (`maintenance_unavailable`) |

`Err(OutcomeUnknown)` never uses this dialog: the claim "Your current data was not changed." would be false, because the commit may have happened. It is shown by the dialog of section 9.6 ("Please check your data") after the restart.

`BackupRejection` has exactly the four values `NotABackup`, `NewerVersion`, `Incompatible` and `Damaged`, one message each; which check yields which value is defined in [db-lifecycle.md § Restore validation](db-lifecycle.md#restore-validation). A wrong backup password is not a rejection: the password question repeats.

Success: the gate goes through `Maintenance` and back, navigation resets to All (DEC-84) and the shell shows "Backup restored" (`restore_done`) as a snackbar. When `Restored.encryptionTurnedOff` is true (a restore from the KeyUnavailable screen that replaced encrypted data), it shows instead a notice dialog titled "Backup restored" with the body "Database encryption is now off. You can turn it on again in Settings." (`restore_encryption_off_body`) and "OK".

### 8.8 Encryption and startup password (DEC-61, DEC-64)

The flows, checks and key handling are in [security.md § 4](security.md#4-key-change-flows-dec-61); every flow collects its input in one dialog. Fields and confirmation rules: section 8.1. After `WrongPassword` or `Throttled` every password field of the dialog is empty (cleared on confirm, section 8.1), the acknowledgement checkbox keeps its state, focus moves to the current-password field, and the error shows under it, so the user types the new password twice again. A wrong current password shows "Wrong password." (`password_wrong`) and counts toward the backoff; while the backoff runs, the current-password field and the confirm button are disabled and "Too many attempts. Try again in %1$s." (`password_throttled`, `m:ss` countdown, remaining time as in section 10.2) replaces the error ([security.md § 5.3](security.md#53-backoff-dec-62)). The countdown runs to the later of the stored backoff (`SettingsUiState.retryAtElapsedMs`, clamped by `UnlockBackoff.effectiveRetryAt` as every reader clamps it) and the `Throttled.retryAtElapsedMs` of the dialog's last attempt (`throttledUntil`, `ui/common`), so a dialog opened while a backoff runs starts with the field and the confirm button disabled (DEC-101); the same applies to the dialogs of sections 8.14 and 8.16.

| Flow (security.md § 4) | Title | Body | Fields | Confirm |
|---|---|---|---|---|
| Turn on encryption, `PLAIN` → `DEVICE` | "Encrypt the database?" (`enc_on_title`) | "Your notes, people and projects will be encrypted with a key kept in this device's secure hardware. Backups and shared copies made earlier are not changed. You can add a startup password later." (`enc_on_body`) | — | "Encrypt" (`action_encrypt`) |
| Set startup password, `PLAIN` → `PASSWORD` | "Set a startup password" (`pw_set_title`) | "You will enter this password when the app starts, unless fingerprint unlock is on. It cannot be recovered: if you forget it and cannot use your fingerprint, the only way back in is to erase all data." (`pw_set_body`), then "This also encrypts the database. Backups and shared copies made earlier are not changed." (`pw_set_body_plain`) | New password (`password_new`), Repeat new password (`password_repeat`), acknowledgement | "Set password" (`action_set_password`) |
| Set startup password, `DEVICE` → `PASSWORD` | as above | `pw_set_body` only | as above | as above |
| Change startup password, `PASSWORD` → `PASSWORD` | "Change the startup password" (`pw_change_title`) | `pw_set_body` | Current password (`password_current`), New password, Repeat new password, acknowledgement | "Change password" (`action_change_password`) |
| Remove startup password, `PASSWORD` → `DEVICE` | "Remove the startup password?" (`pw_remove_title`) | "The app will open without asking for a password. The database stays encrypted on this device." (`pw_remove_body`) | Current password | "Remove password" (`action_remove_password`) |
| Turn off encryption, `DEVICE` → `PLAIN` | "Turn off encryption?" (`enc_off_title`) | "Your notes, people and projects will be stored unencrypted on this device." (`enc_off_body`) | — | "Turn off" (`action_turn_off`, destructive) |
| Turn off encryption, `PASSWORD` → `PLAIN` | as above | `enc_off_body`, then "The startup password will be removed too." (`enc_off_body_password`) | Current password | as above |
| Set a new password with the fingerprint, `PASSWORD` → `PASSWORD` (DEC-63) | "Set a new password" (`pw_reset_title`) | Section 8.15 | New password, Repeat new password, acknowledgement | "Set password" (`action_set_password`) |

- All dialogs have "Cancel" as the dismiss button.
- Each sentence of the Body column, and each addition below, is its own paragraph.
- The last flow is started from the Forgot password screen (section 10.3), never from Settings, and has no current-password field: the fingerprint replaces the old password (DEC-61, DEC-63). Its dialog and steps are in section 8.15.
- Body additions while the biometric lock is on (DEC-65): the flows that end in `PASSWORD` ("Set startup password" from `PLAIN` or `DEVICE`, and "Change startup password") append "Afterwards, touch the fingerprint sensor once to keep fingerprint unlock." (`pw_body_fingerprint_again`); "Remove startup password" and "Turn off encryption" from `PASSWORD` append "The biometric lock stays on. Without a usable fingerprint, the phone's screen lock is asked instead." (`pw_remove_body_lock`). With the lock off neither sentence appears. "Turn on encryption" and "Turn off encryption" from `DEVICE` involve no biometric slot and get no addition.
- Confirm calls `DbMaintenance.changeKey(target, currentPassword, newPassword)` ([db-lifecycle.md § Key changes](db-lifecycle.md#key-changes)). The dialog stays open, with its buttons disabled, while the current password is checked. `Err(WrongPassword)` and `Err(Throttled)` come back before any change: the dialog shows them inline and calls `acknowledge()` itself. `Err(StorageFull)` from the current-password check (its attempt could not be counted, so the password was not checked and nothing was counted, DEC-75) also comes back before any change, but closes the dialog like the outcomes below: the status host shows "Encryption was not changed" with the `StorageFull` text (section 9.6).
- Any other outcome closes the dialog. The operation runs under the maintenance overlay with "Updating encryption…" (section 10.6). A dialog whose change reached `Maintenance` stays hidden until `changeKey` returns (a saveable flag of `SettingsDialogs`): the gate is `Ready` a moment before the call returns, and the dialog would come back with the texts of the new key mode (DEC-101). On success the maintenance status host shows the snackbar of the flow that ran, chosen from `KeyChanged(from, to)` (mapping in section 9.6).
- On failure the old database and key stay in force (security.md § 4 step 6) and the dialog "Encryption was not changed" (`key_change_failed_title`) shows the message of section 9.6.
- Outcomes for the biometric lock (DEC-61, DEC-65). Every key change makes a new DEK, which drops the biometric slot ([db-lifecycle.md § Key changes](db-lifecycle.md#key-changes)):
  - A change from Settings that ends in `PASSWORD` with the lock on (set or change) shows its snackbar and then the fingerprint set-up offer of section 8.13 (body `slot_offer_body_missing`). One fingerprint touch re-creates the slot. Until the user does that, the app asks for the startup password at the next unlock, and the offer returns after that password unlock. The fingerprint reset (section 8.15) counts as the unlock and ends in `Ready`, so its offer follows at once as well (DEC-63, architecture.md T16 after `Opening(viaReset)`, T57); only when the app was sent to the background while the reset ran does it end in `Locked(Ready)` (T53, T54), and the offer then follows the next password unlock.
  - A change that leaves `PASSWORD` with the lock on (remove the password, turn off encryption from `PASSWORD`) deletes the slot and its Keystore key with the commit. The lock stays on and from then on unlocks as in `PLAIN` and `DEVICE` mode: fingerprint, or the phone's screen lock (section 9.4). No offer appears.
  - With the lock off there is no slot and no offer.
- A correct current password in these dialogs is a successful startup-password entry, which restarts the 14-day reminder (DEC-74, [security.md § 7](security.md#7-biometric-app-lock-dec-65)).

Backup offer before a first startup password (DEC-73). The two "Set startup password" flows (`PLAIN` → `PASSWORD`, `DEVICE` → `PASSWORD`) start with this dialog when `NoteRepository.hasAnyData()` is true ([data-layer.md § Editor loads, pickers and existence probes](data-layer.md#editor-loads-pickers-and-existence-probes)); with an empty database they open "Set a startup password" directly. "Change startup password" and "Remove startup password" never show it.

| Part | Text |
|---|---|
| Title | "Back up first?" (`pw_backup_offer_title`) |
| Body | "If you ever forget the startup password and cannot use your fingerprint, a backup is the only way back to your notes. Make one now?" (`pw_backup_offer_body`) |
| Buttons | "Skip" (`action_skip`) · "Back up now" (`action_backup_now`) |

- "Back up now" runs the normal backup flow of section 9.2, including the unencrypted-backup warning (section 8.5) and the backup password (section 8.6) wherever DEC-83 requires them. When the backup finishes with `Ok`, "Set a startup password" opens at once. When it is cancelled or fails (after the failure message of section 9.6), this dialog appears again, so the user can retry, skip or leave.
- "Skip" opens "Set a startup password". Back or a tap outside closes the dialog, and nothing changes.
- `SettingsViewModel` keeps the pending step in `SavedStateHandle` (`backupBeforePassword`, section 9.8), so the flow survives the SAF picker, rotation and process death. No password exists yet at that point, so none crosses the external activity (DEC-64). A backup or share started from the rows clears the step, and a backup password dialog that has no document left (its picker result was lost) ends the flow as cancelled. The failure message comes before this dialog because Settings shows none of its dialogs while the status host shows one (section 9.8, DEC-101).

### 8.9 Start fresh (DEC-85, DEC-86)

Opened by "Start fresh" on the Corrupt and KeyUnavailable screens.

| Part | Text |
|---|---|
| Title | "Start fresh?" (`start_fresh_title`) |
| Body | "The current database and everything in it will be deleted from this device, and the app will start empty and unencrypted. This cannot be undone. If you have a backup, choose Restore from backup instead." (`start_fresh_body`) |
| Buttons | "Cancel" · "Delete and start fresh" (`action_start_fresh_confirm`, destructive) |

Afterwards the notice of section 10.7 appears once.

### 8.10 Erase all data (DEC-63)

Opened by "Erase all data and start over" on the Forgot password screen (section 10.3).

| Part | Text |
|---|---|
| Title | "Erase all data?" (`erase_title`) |
| Body | "All notes, people and projects, the encryption key and the security settings will be deleted from this device. The theme, the app icon and any background pictures stay; you can remove the pictures in Settings afterwards. This cannot be undone." (`erase_body`; SPEC T42 writes it without ", the app icon", which T46 adds; DEC-118 (8), DEC-119 (1)) |
| Field | Single-line `OutlinedTextField` labelled "Type ERASE to confirm" (`erase_prompt` "Type %1$s to confirm" with `erase_word` "ERASE"); `KeyboardCapitalization.Characters`, autocorrect off |
| Buttons | "Cancel" · "Erase all data" (`action_erase`, destructive), enabled only while the trimmed input equals `erase_word` ignoring case (`Locale.ROOT`) |

The erase itself: [security.md § 5.4](security.md#54-forgotten-password-erase-dec-63).

### 8.11 System authentication prompts (DEC-65)

`AppLockController` builds the prompts ([security.md § 7.2](security.md#72-promptinfo)) with these texts. Which prompt runs when, and which prompts carry a `CryptoObject` for the biometric slot (DEC-60), is defined in [security.md § 7](security.md#7-biometric-app-lock-dec-65).

| Prompt | Title | Negative button |
|---|---|---|
| Unlock in `PLAIN` or `DEVICE` mode (strong biometric, API 30+ device credential, API 28–29 confirm-credential intent) | "Unlock Doro Organizer" (`biometric_unlock_title`) | "Cancel" (`action_cancel`); none on the device-credential prompt |
| Unlock in `PASSWORD` mode (strong biometric through the biometric slot, at cold start and on return from background, DEC-65) | "Unlock Doro Organizer" (`biometric_unlock_title`) | "Use password" (`action_use_password`, DEC-65) |
| Turning the lock on (also the test prompt for `BIOMETRIC_STATUS_UNKNOWN`; in `PASSWORD` mode it follows the startup password of section 8.16 and creates the biometric slot) | "Turn on biometric lock" (`biometric_enable_title`) | "Cancel" |
| Turning the lock off | "Turn off biometric lock" (`biometric_disable_title`) | `PLAIN` and `DEVICE`: "Cancel"; none on the device-credential prompt. `PASSWORD` (the slot prompt with a `CryptoObject`, shown only while a usable strong biometric and a valid slot exist, [security.md § 7.1](security.md#71-availability-and-the-settings-row)): "Use password" (`action_use_password`), which leads to the password dialog of section 8.14. Without a usable biometric or a valid slot no system prompt runs: the dialog opens at once |
| Setting up fingerprint unlock again (section 8.13, and after the password of section 8.16 from the Settings row, section 9.4) | "Set up fingerprint unlock" (`biometric_slot_title`) | "Cancel" |
| Setting a new password with the fingerprint (sections 8.15 and 10.3, DEC-63) | "Confirm with your fingerprint" (`biometric_reset_title`) | "Cancel" (there is no "Use password" here) |
| Restore from the Corrupt screen in `PASSWORD` mode (`RestoreKey`, DEC-84, section 8.7) | "Unlock Doro Organizer" (`biometric_unlock_title`) | "Use password" (`action_use_password`): the restore continues with the startup password question; on the DEC-86 fallback prompt that follows a Keystore failure of that question (`NeedsBiometricUnlock(afterKekFailure = true)`, section 8.7) the password cannot work, so the button ends the restore with `Err(KeyUnavailable)` |
| Unlock over `Locked(KeyUnavailable)`, over a `Locked(Maintenance)` from `KeyUnavailable` or over an Erase in progress, in every mode (`PromptWithoutKey`, section 10.4) | "Unlock Doro Organizer" (`biometric_unlock_title`) | "Cancel"; none on the device-credential prompt |

- No subtitle or description is set on any prompt.
- No prompt runs while a fingerprint password reset runs, also not after a return from background: the reset counts as the unlock, and its `Locked(Maintenance)` is `LockScreen.Other` (DEC-63, architecture.md `lockScreenOf`, section 10.6).
- "Use password" is the negative button of the `PASSWORD`-mode unlock prompt, so pressing it ends the prompt with `ERROR_NEGATIVE_BUTTON` (13). There it is not a silent cancel: `AppLockController` raises `PasswordRequired`, and the password screen (section 10.2) replaces the lock screen (`NeedsPassword` at cold start, `Locked` with a `PasswordEntry` over an open database), exactly like the lock screen's "Use password" button (section 10.4). On the "Turn off biometric lock" prompt of `PASSWORD` mode the same button ends the prompt with `Ok(ToggleOutcome.PasswordRequired)` from `AppLockController.confirm(DisableLock)`, and Settings opens the dialog of section 8.14. A plain cancel (`Ok(ToggleOutcome.Cancelled)`) opens nothing. The event and the transition are in [architecture.md § SessionGate](architecture.md#sessiongate), the error mapping in [security.md § 7.4](security.md#74-unlock-route-and-error-mapping). In `PLAIN` and `DEVICE` mode "Cancel" keeps its meaning: stay locked, with the "Unlock" button for a retry.

### 8.12 Maintenance status host

`MaintenanceStatusHost` (`ui/common`) is the only composable that renders `DbMaintenance.status` ([db-lifecycle.md § Interface and status](db-lifecycle.md#interface-and-status)). It is composed in the shell and on the Password, Forgot password, Corrupt and KeyUnavailable screens: the places where operations start, and where a failed operation returns the gate (an Erase that fails before it changes anything returns to `NeedsPassword`, architecture.md T31d; a fingerprint reset that fails before its commit returns to the password screen it started from, T56, T58). A host composed on a gate screen has no snackbar: it shows the dialogs of the table below and leaves `Ok(KeyChanged)` pending for the shell's host, which shows its snackbar once the app is in `Ready`.

While the gate is `Locked`, the host is restricted (DEC-66):
- On the lock screen (`password == null`, section 10.4) it is not composed, and neither on the progress screen of a running fingerprint reset (a `Locked(Maintenance)` with `resetFrom` set, section 10.6; [architecture.md § Rendering](architecture.md#rendering)).
- On the password screen and the Forgot password screen of a `Locked` gate with a `PasswordEntry` it is composed in lock mode: it renders only `Finished(KeyChange, Err(…))` and `Finished(Erase, Err(…))`, the failure dialogs of section 9.6 (fixed texts, no note-derived data), with the same exceptions as below (`WrongPassword` and `Throttled` belong to a key-change dialog). These are the outcomes of a fingerprint reset or an Erase started from that screen that ended with the app still locked:
  - Any error before `MaintenanceStarted` (reset or Erase) leaves the same password screen and the Forgot password screen on top of it, where the dialog appears at once.
  - An Erase that ends `Reopened` or `Aborted` (nothing erased) returns a fresh lock (architecture.md T14a, T14e); the dialog appears on the next password screen of that lock, or in the shell after the unlock, whichever comes first.
  - A fingerprint reset that ends `Aborted` (failed before its commit) returns to the password screen it started from, with its saved `PasswordEntry` (T58), where the dialog appears at once. A reset that leaves no open database (`ReopenFailed`, corruption reported meanwhile, `Restart`: T14b–T14d, T15) brings a fresh lock or a restart instead, and the dialog waits for the next screen that composes a host.
  - A successful fingerprint reset is no failure: it reaches `Ready` (T57), or `Locked(Ready)` when the app was left while it ran (T54), and its `Ok(KeyChanged)` waits for the shell's host like every `Ok`.

  Without lock mode, a user who has forgotten the password and cannot use the fingerprint would never see why the Erase or the reset failed.
- Every other status waits, unacknowledged, until the gate is unlocked: the restore dialogs (they show counts and `NeedsBiometricUnlock` would start a prompt over the lock), every `Ok` outcome and the failures of other operations.

| `status` | Rendering |
|---|---|
| `Idle` | Nothing |
| `Running(op, step, fraction)` while the gate is in `Maintenance` | Nothing here: the gate shows the overlay or screen (section 10.6), which reads the same status |
| `Running(op, …)` with `op` other than `Restore` while the gate is not in `Maintenance` (the precheck and the current-password check run before `MaintenanceStarted`, db-lifecycle.md § Operation frame) | Nothing; the dialog that started the operation keeps its buttons disabled (section 8.1) |
| `Running(Restore, …)` while the gate is not in `Maintenance` (a restore raises `MaintenanceStarted` only after the confirmation), `NeedsBackupPassword`, `NeedsBiometricUnlock`, `NeedsDatabasePassword`, `NeedsConfirmation` | The restore dialogs and the fingerprint question of section 8.7 |
| `Finished(op, result)` | The outcome of section 9.6, then `acknowledge()` |

- `acknowledge()` is called after `showSnackbar` returns, or when the user closes the outcome dialog. `Finished` therefore survives rotation, a lock and a navigation reset until the user has seen it.
- Exceptions: `Finished(KeyChange, Err(WrongPassword))` and `Finished(KeyChange, Err(Throttled))` belong to the key-change dialog, which shows them inline (section 8.8) and acknowledges them itself; the host ignores them. `Ok(RestoreCancelled)` and `Err(Busy)` are acknowledged without any message. A cancelled fingerprint prompt of a password reset never reaches `DbMaintenance` and so has no status (section 8.15).
- `Finished(Backup, Ok(BackupShared(uri, displayName)))`: the host posts the share chooser as an `ExternalRequest` (chooser title "Share backup", `share_chooser_title`) and acknowledges; there is no message (section 9.2). A chooser that cannot be launched (`ExternalActivities.failures` emits `Share`) is posted by the shell's host to `AppMessages` as `UserMessage.error(AppError.FileAccess)`.
- The rendering is chosen by the pure `hostViewOf(status, place, gateInMaintenance, gateCorrupt): HostView` (`ui/common`, `MaintenanceHostView.kt`, JVM-tested). `HostPlace` is `Shell` (the shell, with its snackbar), `Screen` (a gate screen of a gate that is not `Locked`) or `Locked` (lock mode); the host reads the gate itself: `gateInMaintenance` is true while the gate shows the overlay or the maintenance screen, and `gateCorrupt` while it shows the Corrupt screen, which selects the damaged-database texts of section 9.6. `HostView.isDialog` tells the shell (section 2.4) and Settings (section 9.8) that a dialog of the host covers them. The snackbar texts of `KeyChanged` come from `keyChangedText(from, to, fingerprintReset)`.
- Cases the table leaves open (DEC-101): `Ok(Erased)` on a gate screen waits, and the shell's host acknowledges it without a message; in lock mode `Err(Busy)` of a key change or an Erase is acknowledged without a message, while `Ok(RestoreCancelled)` and the `Busy` of other operations wait for the unlock; `acknowledge()` is called only while the status shown is still the current one, so the status of a newer operation is never dropped.
- The fingerprint question (`NeedsBiometricUnlock`, section 8.7) is asked by `RestoreKeyViewModel` (`ui/common`, `restoreKeyFactory(graph: GateGraph)`, DEC-101): one `slotPrompt(RestoreKey)` per status value, also across a rotation; for `afterKekFailure = true` it calls `reportPasswordKekFailure()` first and, when that returns false, `answerBiometric(null)` without a prompt.

### 8.13 Fingerprint set-up offer (DEC-65)

In `PASSWORD` mode the fingerprint opens the app through the biometric slot, a second copy of the database key that only a `BIOMETRIC_STRONG` authentication can unwrap (DEC-60). Every new DEK drops the slot (DEC-61), and a change of the phone's enrolled fingerprints invalidates it. This dialog lets the user re-create it with one fingerprint touch.

When it appears. `AppLockController` decides and exposes the result as `slotOffer: StateFlow<SlotOffer?>` (`SlotOffer` = `Invalidated` or `Missing`); the rules are owned by [security.md § 7](security.md#7-biometric-app-lock-dec-65), the UI only renders the value:
1. The key mode is `PASSWORD`, the biometric lock is on, `canAuthenticate(BIOMETRIC_STRONG)` is `SUCCESS` or `STATUS_UNKNOWN`, and the slot is missing or invalidated.
2. One of these has just happened: a successful startup-password unlock (cold start or return from background, section 10.2); a key change of section 8.8 that ends in `PASSWORD` mode with the lock on; or a successful fingerprint reset of section 8.15, which counts as the unlock and committed a newly typed password, so the offer follows at once when it reaches `Ready` (DEC-63; architecture.md E5 at T16 after `Opening(viaReset)` and at T57). A reset that ends in `Locked(Ready)` because the app was left while it ran (T53, T54) runs no E5: its offer follows the next password unlock.
3. The offer is not persisted. "Not now", a cancelled prompt and a process death clear it; it returns after the next successful password unlock (DEC-65). The Settings row of section 9.4 offers the set-up at any time, after the startup password (section 8.16). The offer disappears when the app is locked (it belongs to the foreground session in which the password was entered).

Rendering: an `AlertDialog` composed by the shell in `Ready` (section 2.4, which also fixes its priority among the shell dialogs), so it never appears over a gate screen. When the gate leaves `Ready` for a lock, `AppLockController` clears `slotOffer` (it is notified through `onGateScreenChanged` as soon as the gate screen is no longer the content), so the offer does not wait for the unlock; it comes back after the next successful password unlock.

| Part | Text |
|---|---|
| Title | "Set up fingerprint unlock again?" (`slot_offer_title`) |
| Body, `SlotOffer.Invalidated` (the phone's fingerprints changed) | "The fingerprints on this phone changed, so fingerprint unlock was switched off to keep others out. Touch the sensor once to switch it on again." (`slot_offer_body_invalidated`) |
| Body, `SlotOffer.Missing` (a new key, or an earlier offer was declined) | "Fingerprint unlock is not set up for your current password. Touch the sensor once to set it up, so the app opens with your fingerprint again." (`slot_offer_body_missing`) |
| Buttons | "Not now" (`action_not_now`) · "Set up" (`action_slot_setup`) |

- "Set up" calls `AppLockController.createSlot(): AppResult<Boolean>` (no password: the offer follows a password entry in the same foreground session, DEC-65, or a fingerprint reset that committed a newly typed password, DEC-63; `createSlot()` does nothing once the offer is gone), which shows the "Set up fingerprint unlock" prompt (section 8.11) with a `CryptoObject` and commits the slot ([security.md § 7](security.md#7-biometric-app-lock-dec-65); the slot-only key-state commit is in [db-lifecycle.md](db-lifecycle.md)). While the prompt is shown, the dialog stays open with both buttons disabled and cannot be dismissed. This is not a key change: no maintenance overlay, and the database stays open.
- "Set up" runs in `SlotOfferViewModel` (`ui`, `slotOfferFactory(graph)`, DEC-101), so the prompt and its outcome survive a rotation; its `busy` flag keeps the dialog open and disabled. The outcomes below are posted to `AppMessages` (section 2.4) and shown by the shell; `slotErrorMessage(error)` maps the errors, shared with section 8.16.
- `Ok(true)`: the dialog closes and the shell shows "Fingerprint unlock is on" (`slot_created`) as a Short snackbar.
- `Ok(false)` (the prompt was cancelled, or the offer was already gone): the dialog closes without a message, and the offer is cleared until the next password unlock.
- `Err(Busy)`: the dialog closes without a message (another operation holds the maintenance lock); the offer returns after the next password unlock.
- `Err(OutcomeUnknown)`: the dialog closes and the shell shows "Fingerprint unlock could not be confirmed, so it was left off. Your data was not changed." (`slot_outcome_unknown`) in a Long snackbar. The slot-only commit never restarts the app or reloads data, so the generic `error_outcome_unknown` text would be false here.
- Any other `Err(error)`: the dialog closes and the shell shows the `AppError` text (section 11.13; typically `AuthFailed`, `StorageFull` or `KeyUnavailable`) in a Long snackbar. The lock stays on and the password keeps working.
- "Not now", Back and a tap outside call `AppLockController.dismissSlotOffer()`. Nothing else changes: the app keeps asking for the startup password until the slot exists.
- The dialog holds no secret. It survives rotation because the offer is controller state, not composition state.

### 8.14 Turn off the biometric lock with the startup password (DEC-65)

In `PASSWORD` mode the startup password is the unlock route whenever fingerprint unlock is not available (DEC-65), and in the same mode the biometric lock is turned off through the slot prompt, which needs a valid slot ([security.md § 7.1](security.md#71-availability-and-the-settings-row)). A prompt without a `CryptoObject` is not allowed in `PASSWORD` mode, so whenever the fingerprint cannot turn the lock off, the password does, and the owner is never stuck until the slot has been re-created. This dialog replaces the phone's screen lock as the fallback. Opened by the "Biometric lock" switch (section 9.4) when the key mode is `PASSWORD`, the lock is on and one of these holds:
- fingerprint unlock is not available: `canAuthenticate(BIOMETRIC_STRONG)` is neither `SUCCESS` nor `STATUS_UNKNOWN`, or `LockAvailability.slot` (section 9.8) is `Missing`, `Invalidated` or `Unknown` (DEC-77): `confirm(DisableLock)` returns `Ok(PasswordRequired)` without a prompt;
- `AppLockController.confirm(DisableLock)` returned `Ok(ToggleOutcome.PasswordRequired)`: "Use password" on the prompt of section 8.11, a slot that could not authorize, or no fingerprint route at all. A plain cancel of the prompt (`Ok(Cancelled)`) closes without a dialog.

The dialog's own "Cancel" button closes it with no change.

| Part | Text |
|---|---|
| Title | "Turn off biometric lock?" (`lock_off_password_title`) |
| Body | "Enter your startup password. Afterwards the app asks for it every time it starts, and no longer when it comes back from the background." (`lock_off_password_body`) |
| Field | `PasswordField` (section 8.1) "Password" (`password_label`) |
| Buttons | "Cancel" · "Turn off" (`action_turn_off`) |

- Confirm copies the field into a `CharArray`, clears the field and calls `AppLockController.confirmWithPassword(AuthPurpose.DisableLock, password)` (`AppResult<ToggleOutcome>`) from `SettingsViewModel`; `ui` never reaches `KeyVault` (the controller does). The controller verifies the password with the backoff of DEC-62 ([security.md § 5.3](security.md#53-backoff-dec-62)), refreshes the 14-day reminder, writes the lock flag off, and then removes the slot and its Keystore key (DEC-65; [security.md § 7.1](security.md#71-availability-and-the-settings-row)). The dialog stays open with its buttons disabled during the check.
- `Ok(Done)`: the lock is off and the slot and its Keystore key are deleted (DEC-65); the dialog closes and the switch follows the setting. Other `Ok` values are not produced for `DisableLock`; if one comes, the dialog closes and nothing changes.
- `Err(WrongPassword)` and `Err(Throttled)`: shown under the field exactly as in section 8.8 ("Wrong password.", or the disabled field with the `m:ss` countdown).
- Any other error: the dialog closes and the `AppError` text appears in a Long snackbar; the setting is unchanged. This includes `Err(StorageFull)` when the attempt could not be counted, so the password was not checked (DEC-75): "Not enough free storage, so nothing was changed. Free up some space and try again." (`error_storage_full`).
- A correct password here is a successful startup-password entry and restarts the 14-day reminder (DEC-74).

Test tag: `lock_off_password_dialog` (section 12.8).

### 8.15 Set a new password with the fingerprint (DEC-63)

Opened by "Set a new password with your fingerprint" on the Forgot password screen (section 10.3), which offers it while `AppLockController.fingerprintUnlockAvailable()` is `Available`. It is the `PASSWORD` → `PASSWORD` key change of DEC-61 without the old password: the fingerprint unwraps the DEK through the biometric slot instead (DEC-63).

One flow, the same in security.md, architecture.md and db-lifecycle.md: the UI collects the new password, `AppLockController.slotPrompt(AuthPurpose.ResetPassword)` obtains an authorized unwrap cipher, and `DbMaintenance.resetPasswordWithBiometric(origin, cipher, newPassword)` runs the change. `DbMaintenance` never calls `AppLockController` (architecture.md § Event wiring), so the prompt belongs to the UI step, not to the operation. The coordinating class is `ForgotPasswordViewModel` in `ui/gate`, obtained with `viewModel(factory = forgotPasswordFactory(graph))` in `GateScreen` (activity `ViewModelStore`; built from the `GateGraph` only: AppLockController, DbMaintenance, AppMessages), so the suspend calls `slotPrompt` and `resetPasswordWithBiometric` survive a rotation while the system prompt is shown. It is the one exception to "gate screens own no ViewModel" ([architecture.md § Invariants](architecture.md#invariants), invariant 2; DEC-90). It reads no repository, holds no note-derived data, has no `SavedStateHandle` and keeps no password in a property or flow (the new password is a local of the running call, security.md § 6.2). Its UiState holds exactly three things (DEC-90):

```kotlin
data class ForgotPasswordUiState(
    val fingerprintAvailable: FingerprintAvailability? = null,   // the answer of AppLockController.fingerprintUnlockAvailable() (Available, Unavailable, Unknown); null until it has answered
    val busy: Boolean = false,                    // true from Confirm until slotPrompt and, if called, resetPasswordWithBiometric have returned
    val error: AppError? = null,                  // the local Err(AuthFailed) of slotPrompt (step 3); every other error is DbMaintenance.status's
)   // toString() prints the flags and the error's class name only (DEC-70)
```

- `fingerprintAvailable` is set to `null` and asked again (`refreshAvailability()`) each time the Forgot password screen opens (through `onScreenOpened()`, once per opening, not after a rotation: a `rememberSaveable` flag of the screen, DEC-59), when the screen of the same opening comes back over a ViewModel that holds no answer and runs no question (`onScreenRestored()`: after Android closed the app, never after a rotation, DEC-59), and after every reset that did not end `Ok`: `Ok(null)` or `Err(AuthFailed)` of step 3, or an `Err` of `resetPasswordWithBiometric`. A call while `busy` is skipped, because the running reset asks again itself when it ends. A new question cancels a running one, so a stale answer never overwrites a newer one. `slotPrompt` re-checks availability itself before it prompts (security.md § 4.3). The screen combines it with the gate state: the fingerprint part is shown only while the gate is `NeedsPassword` or `Locked(Ready)` with a `PasswordEntry` (section 10.3).
- `busy` disables both actions of the Forgot password screen and the buttons of this dialog. The ViewModel is activity-scoped, so the flag survives rotation; it is false again once the calls have returned, whatever the gate did meanwhile.
- `error` is shown by the Forgot password screen as the dialog of step 3 and cleared when the user closes it.
- Outside the UiState (DEC-59): `resetStarted`, a conflated flow with one element each time the cipher is handed to `DbMaintenance` (step 4), on which the Forgot password screen closes (section 10.3); `onScreenOpened()` drops an element no screen received before it asks again. Which dialog is open and whether the reset was submitted are `rememberSaveable` of the screen; the dialog closes when it was submitted and `busy` is false (both values observed together, because `busy` can rise and fall within one frame).

| Part | Text |
|---|---|
| Title | "Set a new password" (`pw_reset_title`) |
| Body | "Choose a new startup password. It replaces the old one; your notes stay as they are. After you confirm, touch the fingerprint sensor." (`pw_reset_body`), then `pw_set_body` (section 8.8) |
| Fields | New password (`password_new`), Repeat new password (`password_repeat`), acknowledgement "I understand this cannot be recovered" (`password_ack`) |
| Buttons | "Cancel" · "Set password" (`action_set_password`) |

Steps:
1. Confirm runs the password policy of section 8.1 (a violation shows inline and nothing else happens), copies both fields into `CharArray`s and clears every field. The dialog stays open with its buttons disabled.
2. `ForgotPasswordViewModel` calls `AppLockController.slotPrompt(AuthPurpose.ResetPassword)`, which shows the "Confirm with your fingerprint" prompt (section 8.11) with an unwrap `CryptoObject` on the slot ([architecture.md § AppLockController and BiometricGateway](architecture.md#applockcontroller-and-biometricgateway)). The new password exists only in memory meanwhile, never in saved state (DEC-64). The order (password first, then the fingerprint) keeps the unwrapped DEK out of memory while the user types.
3. `Ok(null)` (the prompt was cancelled, or the slot or biometric is no longer usable; this prompt's negative button is "Cancel", there is no "Use password" here): the new password is zeroed and the dialog closes locally. `DbMaintenance` is never called, so there is no status, no gate event and no message. The user is back on the Forgot password screen; the ViewModel asks `fingerprintUnlockAvailable()` again, and the screen shows the "Not available" variant (section 10.3) if the answer is now false. `Err(AuthFailed)` (any other prompt error): the same, and the ViewModel's `error` makes the Forgot password screen itself show the dialog "Encryption was not changed" (`key_change_failed_title`) with the `AppError` text.
4. `Ok(cipher)`: the ViewModel calls `AppMessages.markFingerprintReset()` (section 2.4), then `DbMaintenance.resetPasswordWithBiometric(origin, cipher, newPassword)`, which owns the cipher and the password bytes from then on ([db-lifecycle.md § Fingerprint password reset](db-lifecycle.md#fingerprint-password-reset)). `origin` is `NeedsPassword` when the gate is `NeedsPassword` (database closed) and `Ready` when the gate is `Locked` with resume `Ready` (database open behind the lock). No other state offers the reset.
5. `DbMaintenance` raises `MaintenanceStarted(KeyChange, fingerprintReset = true)` only after the cipher has unwrapped the DEK. The reset counts as the unlock (DEC-63): while it runs, the gate shows the maintenance screen "Updating encryption…" (section 10.6) and never prompts for the fingerprint, because the slot is about to be dropped. From `NeedsPassword` the gate is `Maintenance(KeyChange, NeedsPassword, resetFrom)` (architecture.md T41). From the password screen of `Locked(Ready)` it is `Locked(Maintenance(KeyChange, Ready, resetFrom))` (T12), which carries no `PasswordEntry` and is rendered as the same progress screen, without "Unlock", "Use password" or "Forgot password?"; `lockScreenOf` returns `Other` for it, so `AppLockController` arms no prompt and raises no `PasswordRequired` (T10 and T46 do not apply; [architecture.md § Rendering](architecture.md#rendering)). Neither the lock screen nor a password screen appears while the reset runs. A return from background during it shows the same progress screen; the lock is recorded in `lockPending` (T53, T54) and takes effect at the end (step 6). The Forgot password screen and this dialog leave composition with the state change.
6. Success: the result is `Ok(KeyChanged(PASSWORD, PASSWORD))`, and the gate goes to `Ready`. From `NeedsPassword` the operation ends with `OpenWithNewKey`: the gate passes through `Opening(viaReset)` (T55; the blank `Opening` screen of section 10.5), which opens the new generation with the key the reset has just committed, and reaches `Ready` (T16). From `Locked(Ready)` it ends with `Reopened` and goes straight to `Ready` (T57). In `Ready` the shell's status host consumes the marker and shows "New startup password set" (`pw_reset_done`, section 9.6), and the fingerprint set-up offer of section 8.13 follows at once (E5; body `slot_offer_body_missing`, because the new DEK has no slot yet), after the snackbar as for every key change (section 2.4). Only when a lock arrived while the reset ran (`lockPending`, T53, T54) does the success end in `Locked(Ready)` instead (T16, T57): the next unlock asks for the new password, because the slot is gone ([architecture.md § Unlock routes](architecture.md#unlock-routes-q8)); the snackbar waits for the shell (section 8.12) and the offer follows that password unlock. An `Opening(viaReset)` whose open fails ends like any open: a corrupt database reaches the Corrupt screen, a transient failure the open error screen of section 10.5, whose "Try again" asks for the new password (architecture.md T19, T20, T22); no offer follows from it.
7. Failure. The marker is cleared by the host on every `Finished(KeyChange, Err(…))`, and the dialog "Encryption was not changed" (`key_change_failed_title`) shows the message of section 9.6 (for `Err(OutcomeUnknown)` the dialog "Please check your data" of section 9.6 instead). The old password and the data stay in force (DEC-61), except after an unknown commit outcome.
   - Errors before `MaintenanceStarted` (the frame and policy checks, `Err(AuthFailed)` or `Err(KeyUnavailable)` from the unwrap, `Err(Unexpected)` when the slot key differs from the live key of an open database, the precheck) leave the gate state untouched: the "Set a new password" dialog closes when `resetPasswordWithBiometric` returns, and the failure dialog appears over the Forgot password screen, which is still shown (in `NeedsPassword` through the normal host, over a `Locked` gate through lock mode).
   - A failure after `MaintenanceStarted` and before the commit ends with `Aborted` (for example `Err(AuthFailed)` when the database file rejects the slot-released key, or `Err(DatabaseUnavailable)`): the gate returns to the password screen the reset started from, with its reason line, "Use fingerprint" and backoff values as they were. From `NeedsPassword` that is `NeedsPassword` rebuilt from `resetFrom` (architecture.md T56; no restart); from `Locked(Ready)` it is `Locked(Ready)` with the saved `PasswordEntry` (T58). The failure dialog appears there at once (over `Locked(Ready)` in the lock mode of section 8.12). "Forgot password?" leads back to the Forgot password screen (section 10.3), now without the fingerprint option if the slot is no longer usable.
   - Outcomes that leave no open database end as for any operation (DEC-63): an unknown commit outcome (`Err(OutcomeUnknown)`, `Restart`: T30 from `NeedsPassword`, T15 from `Locked(Ready)`) restarts the gate; from `Locked(Ready)` a failed reopen or corruption reported meanwhile (`ReopenFailed`, T14b–T14d) brings a fresh lock over `Corrupt` or `Open`. The dialog appears on the next screen that composes a host.

- No backoff applies, because no password is checked. The acknowledgement is required as for every new password (DEC-64).
- `Err(AuthFailed)` never counts toward the backoff and never shows "Wrong password.".

### 8.16 Confirm with the startup password before fingerprint set-up (DEC-65)

In `PASSWORD` mode the biometric slot is armed only after a correct startup password, then the fingerprint. The only exception is the re-creation offer of section 8.13, which directly follows a password entry (DEC-65). The reason: a finger that someone enrolled knowing only the phone's PIN must never be able to arm fingerprint unlock. The flow (password check, `ENCRYPT` cipher, prompt, setting write, slot commit) is owned by [security.md § 7.1](security.md#71-availability-and-the-settings-row); this section defines the dialog.

Opened in `PASSWORD` mode by:
- the "Biometric lock" switch (section 9.4) when it is off, after `AppLockController.confirm(AuthPurpose.EnableLock)` returned `Ok(ToggleOutcome.PasswordRequired)` without showing a prompt: the EnableLock variant;
- the "Set up" button of the Settings biometric row (section 9.4, `LockAvailability.slot` is `Missing` or `Invalidated`): the SetUpSlot variant.

| Part | EnableLock | SetUpSlot |
|---|---|---|
| Title | "Turn on biometric lock?" (`lock_on_password_title`) | "Set up fingerprint unlock?" (`slot_setup_password_title`) |
| Body | "Enter your startup password. Then touch the fingerprint sensor once to open the app with your fingerprint." (`lock_on_password_body`) | "Enter your startup password. Then touch the fingerprint sensor once." (`slot_setup_password_body`) |
| Field | `PasswordField` (section 8.1) "Password" (`password_label`) | same |
| Buttons | "Cancel" (`action_cancel`) · "Continue" (`action_continue`) | same |
| Fingerprint prompt afterwards (section 8.11) | `biometric_enable_title` | `biometric_slot_title` |

Steps:
1. Confirm copies the field into a `CharArray`, clears the field and calls `AppLockController.confirmWithPassword(AuthPurpose.EnableLock | AuthPurpose.SetUpSlot, chars)` from `SettingsViewModel`; the controller owns and zeroes the array. `ui` never reaches `KeyVault`.
2. The dialog stays open with both buttons disabled while the password is checked and while the fingerprint prompt is shown. The dialog state (which variant is open) is part of the Settings UiState (section 9.8); the field is empty after recreation (section 8.1).
3. A correct password restarts the 14-day reminder (DEC-74); a wrong one counts toward the backoff of DEC-62 ([security.md § 5.3](security.md#53-backoff-dec-62)).

Outcomes of `confirmWithPassword` (`AppResult<ToggleOutcome>`):

| Result | Dialog and screen |
|---|---|
| `Err(WrongPassword)`, `Err(Throttled)` | Inline as in section 8.8 ("Wrong password.", or the disabled field with the `m:ss` countdown); the dialog stays open and the field is empty |
| `Ok(Done)` | The dialog closes. EnableLock: the switch turns on (it follows the setting). SetUpSlot: snackbar "Fingerprint unlock is on" (`slot_created`) |
| `Ok(Cancelled)` (the fingerprint prompt was cancelled) | The dialog closes, nothing changes, no message |
| `Err(Busy)` | The dialog closes, no message. For EnableLock the controller has already written the setting back to off |
| `Err(OutcomeUnknown)` | The dialog closes; Long snackbar `slot_outcome_unknown` (section 8.13). The lock setting is off again (EnableLock) or unchanged (SetUpSlot) |
| Any other `Err` (`AuthFailed`, `StorageFull`, `KeyUnavailable`, `DatabaseUnavailable`) | The dialog closes and the `AppError` text (section 11.13) shows in a Long snackbar. The switch stays off (EnableLock); the lock setting is unchanged (SetUpSlot). `KeyUnavailable` here is a message only: it never changes the gate (DEC-86) |

Test tag: `lock_password_dialog` (section 12.8).

### 8.17 Rename person or project (DEC-113)

Shown by "Rename…" in the overflow menu of People and Projects for the entity the tab shows (section 4.2, Q21). Rename only: role, remarks, description and status stay hidden and empty (DEC-31, Q22).

| Part | Text |
|---|---|
| Title | "Rename person" (`dialog_rename_person_title`) / "Rename project" (`dialog_rename_project_title`) |
| Field | `OutlinedTextField` labelled "Name" (`rename_name_label`), one line, holding the entity's name with the caret at its end; test tag `rename_field` |
| Buttons | "Cancel" (`action_cancel`) · "Rename" (`action_rename`), enabled while the field is not blank; not destructive |

- The field takes focus and shows the keyboard once, when "Rename…" opens the dialog (section 12.7), as the search bar does (section 3.3): the request is UI-local, not saved and used once (`RenameEntityDialog(focusOnStart, onFocusedOnStart)`: the screen drops it when the dialog reports that the field took focus), so a dialog that returns after a rotation, a process death or an unlock shows its text without focus or keyboard. A `LaunchedEffect` inside the dialog's `text` slot makes the request. It is a `TextFieldValue` field, because the `String` overload of foundation 1.12.1 starts its caret at 0, before the name. It keeps at most `MAX_NAME_CHARS` (200) UTF-16 units, its first value too (a longer stored name, possible only from a restored backup, starts cut there): longer input is cut there without a message, a surrogate pair is kept whole and the selection moves into the text (the rule of the picker's field, section 7.2). `KeyboardOptions(imeAction = ImeAction.Done)`, as the picker's field; Done acts as "Rename" while it is enabled, and so does Enter on a hardware keyboard (a single-line field runs its IME action on Enter).
- The field sits inside `NoPersonalizedLearning` (DEC-71) and the `text` slot inside `SecureDialogWindow`, without `hideOverlays` (DEC-102); `securePolicy` stays `Inherit` (DEC-67). The dialog keeps the default `DialogProperties`, as the Erase dialog's typed confirmation does: only password dialogs set `dismissOnClickOutside = false` (section 8.1).
- "Rename" is enabled while the field is not blank by `TextWhitespace` (DEC-24). There is no hint and no block when the name equals another person's or project's name, in any case (Q23, DEC-32).
- "Rename" closes the dialog at once and calls `EntityRepository.rename(kind, id, text)`, which trims (DEC-113); a second confirm that arrives before the dialog is gone (two taps in one frame, Done and a tap) does nothing. The outcome shows on the list: "Person renamed" / "Project renamed" (Short); nothing when the name did not change or the entity is gone; the `AppError` text in a Long snackbar on a failure, with the old name kept. "Cancel", a tap outside and Back close it and drop the text; while the keyboard is up, the first Back only hides it (section 2.5).
- State: `ListDialog.Rename(id)` and the field's text, `NoteListViewModel.renameText`, saved under `listDialog` and `renameText` (section 3.10), so the dialog and the typed text survive rotation and process death; the caret returns to the end, without focus. The dialog shows only while the tab shows that entity. `rename(id)` also does nothing while `renameText` is blank by `TextWhitespace`, so a confirm can never reach the repository's `BlankName` error.
- Composables (`ui/notes/EntityDialogs.kt`): `EntityMenu(EntityMenuActions(onRename, onDelete))`, called by `PerspectiveTopBar`; `ShownEntityDialog` composes `Rename` and `DeleteEntity` only while `Primary.Entity` holds the dialog's id (`ListDialogs` composes nothing for them); `RenameEntityDialog(kind, text, focusOnStart, onFocusedOnStart, onTextChange, onConfirm, onDismiss)` keeps a UI-local `TextFieldValue`, first `renameFieldValue(text)` (caret at the end, also after a restore), and passes each edit through `capName` before `onTextChange`; the ViewModel keeps the `String`.

### 8.18 Batch remove date (DEC-36)

"Remove date" of the batch date picker (section 5.3) replaces the picker with this confirmation: one dialog at a time, never one over the other. N is the number of selected notes (DEC-36); it asks whatever dates the selected notes hold, also when none has one, and for one selected note too.

| Part | Text |
|---|---|
| Title | "Remove the date from 1 note?" / "Remove the date from %d notes?" (`dialog_remove_date_title`, plurals on the number of selected notes), a `DialogTitle` (section 8.1) |
| Body | "This cannot be undone." (`dialog_irreversible`) |
| Buttons | "Cancel" (`action_cancel`) · "Remove date" (`action_remove_date`, destructive) |

- "Remove date" calls `NoteListViewModel.removeDateOfSelection()`, which acts only while this dialog (`ListDialog.RemoveDate`, section 3.10) is open, and runs `NoteRepository.setDate(noteIds, null)`: one call, one transaction (DEC-36). While it runs the dialog stays with both buttons disabled, and a second confirm does nothing; success ends selection mode with "Date removed from N notes"; a failure closes the dialog, keeps the selection and shows its `AppError` text in a Long snackbar.
- "Cancel", Back and a tap outside close it (`closeDialog()`): nothing is written, the selection stays and the picker does not come back; "Set date…" opens the picker again.
- The `text` slot is wrapped in `SecureDialogWindow` without `hideOverlays` (section 8.1, DEC-102); `DialogProperties` keep their defaults, and `securePolicy` stays `Inherit` (DEC-67).
- Composable: `RemoveDateDialog(count, running, onConfirm, onDismiss)` in `ui/notes/BatchDialogs.kt`, beside `BatchDeleteDialog`; both render the file's private `BatchConfirmDialog(title, confirm, running, onConfirm, onDismiss)` (title, `dialog_irreversible` in `SecureDialogWindow` without `hideOverlays`, "Cancel" and the destructive confirm), so `BatchDeleteDialog` looks and acts as before.

Outcome: section 5.3.

### 8.19 Theme (DEC-117)

Shown by the "Theme" row of Settings (section 9.1). A single-choice list: one tap chooses and closes.

| Part | Text |
|---|---|
| Title | "Theme" (`theme_title`), a `DialogTitle` (section 8.1) |
| Options | "Default" (`theme_default`), "Ark" (`theme_ark`), "Doro" (`theme_doro`), in this order; the stored theme is selected |
| Buttons | "Cancel" (`action_cancel`), alone, in the confirm slot; there is no OK |

- Each option is one `Modifier.selectable(selected, role = Role.RadioButton)` row, full width and at least 56 dp high, holding `RadioButton(selected, onClick = null)` and the name in `bodyLarge`, with the test tag `theme_option_<AppTheme name>` (`theme_option_Default`, `theme_option_Ark`, `theme_option_Doro`). The options sit in a `Column(Modifier.selectableGroup())` inside `DialogContent`.
- A tap on an option calls `SettingsViewModel.chooseTheme(theme)`, which acts only while this dialog is open, so a second tap before it is gone does nothing. It closes the dialog; a theme other than the one stored, or being written, is written by `SettingsStore.setTheme` (one edit), and every screen changes at once (DEC-117 (4)); the stored theme writes nothing, and neither does the theme of a theme write still in progress. The settings lag behind a write, so the ViewModel keeps the theme of its last theme write (`themeInFlight`) until the settings show it or the write fails, and compares a choice with it before the stored one: "Ark" tapped, the dialog reopened before the settings show Ark (it still selects Default) and "Default" tapped stores Default rather than leaving Ark. A failed write (full disk) shows the `StorageFull` text (section 11.13) in a Long snackbar, and the row keeps the stored theme.
- "Cancel", Back and a tap outside close it (`dismissDialog()`) and write nothing.
- The `text` slot is wrapped in `SecureDialogWindow` without `hideOverlays` (section 8.1, DEC-102); `DialogProperties` keep their defaults, and `securePolicy` stays `Inherit` (DEC-67).
- State: `SettingsDialog.Theme`, saved as `"Theme"` under `settingsDialog` (section 9.8), so it survives rotation and process death; it shows the stored theme and never saves a pending choice. Like the row, it is composed only once the settings are known, so a dialog restored before the first settings value waits for it rather than showing a wrong selection. Like every Settings dialog, it is not shown under the maintenance overlay or while the status host shows a dialog.
- Composable: `internal fun ThemeDialog(current, onChoose, onDismiss)` in `ui/settings/ThemeDialog.kt`, test tag `theme_dialog`, beside `@StringRes internal fun themeName(theme: AppTheme): Int` (Default → `theme_default`, Ark → `theme_ark`, Doro → `theme_doro`), which the row of section 9.1 also uses. It is in `dialogCatalog` (DEC-116; testing.md I-68, I-35, L-25, L-29).

### 8.20 App icon (DEC-119)

Shown by the "App icon" row of Settings (section 9.1). Two steps: a single-choice list, then a confirmation, because a switch closes the app.

**The list** (`SettingsDialog.AppIconList`, saved as `"AppIconList"`):

| Part | Text |
|---|---|
| Title | "App icon" (`app_icon_title`), a `DialogTitle` (section 8.1) |
| Options | "Default" (`app_icon_default`), "Doro" (`app_icon_doro`), in this order, each with a 40 dp preview; the stored icon is selected |
| Buttons | "Cancel" (`action_cancel`), alone, in the confirm slot; there is no OK |

- Each option is one `Modifier.selectable(selected, role = Role.RadioButton)` row, full width and at least 64 dp high, holding `RadioButton(selected, onClick = null)`, the preview and the name in `bodyLarge`, with the test tag `app_icon_option_<AppIcon name>`. The options sit in a `Column(Modifier.selectableGroup())` inside `DialogContent`.
- `AppIconPreview(icon, size)` is decorative (`contentDescription = null`): a circle in the icon's background color holding its foreground layer drawn at 1.5 × the size, so the visible 72 dp of the 108 dp layer fill the circle; the layers come from `appIconLayers(icon)` (Default: `@color/ic_launcher_background` and the vector `ic_launcher_foreground`; Doro: `@color/ic_launcher_doro_background` and `@mipmap/ic_launcher_doro_foreground`).
- A tap calls `SettingsViewModel.chooseAppIcon(icon)`, which acts only while the list is open, so a second tap before it is gone does nothing: the stored icon closes the list and writes nothing; the other icon opens the confirmation. "Cancel", Back and a tap outside close it and write nothing.

**The confirmation** (`SettingsDialog.AppIconConfirm(icon)`, saved as `"AppIconConfirm:<key>"`, for example `"AppIconConfirm:doro"`; test tag `app_icon_confirm_dialog`):

| Part | Text |
|---|---|
| Title | "Change the app icon?" (`app_icon_confirm_title`), a `DialogTitle` |
| Body | the icon's 48 dp preview and its name (`titleMedium`), then "The app closes to change its icon. Open it again from the new icon; it can take a few seconds to appear, and your home screen may put it in another place." (`app_icon_confirm_body`) |
| Buttons | "Cancel" (`action_cancel`) and "Change and close" (`app_icon_confirm`, tag `app_icon_confirm`, the default color: no data is lost) |

- Both buttons are disabled while it works (`busy`) and while a background-picture operation runs (`pictures.busySlot`, section 9.9); Back and a tap outside do nothing while `busy` (`dismissDialog`), but still close it while only a picture operation runs.
- In the list's options and in the confirmation's body row, the radio button, the preview and the name are spaced 16 dp apart (`Arrangement.spacedBy(16.dp)`, the theme dialog's gap).
- "Change and close" calls `confirmAppIcon()`, which acts only while this dialog is open, nothing is busy, `DbMaintenance.status` is `Idle` or `Finished` and no picture operation runs. A confirmation of the stored icon (restored after the switch happened) closes without a write. Otherwise it calls `LauncherIcons.switchTo(icon, previous = stored) { settingsStore.setAppIcon(it) }` (DEC-119 (4)): `WriteFailed` (full disk) closes the dialog and shows the `StorageFull` text (section 11.13) in a Long snackbar, and nothing is switched; `NotSwitched` closes it and shows "The app icon could not be changed." (`app_icon_failed`) in a Long snackbar, with the previous icon put back; `Switched` closes it and sets `closing` (`busy` stays set), and `SettingsScreen` calls `finishAndRemoveTask()`: the app closes at once and leaves Recents. The switch runs in `applicationScope` (architecture.md § Threading), so leaving Settings cannot cut it between its write and its aliases (DEC-119 (4)). `SettingsScreen` waits for `closing` on the ViewModel's `uiState` flow itself (`LaunchedEffect(vm, activity) { vm.uiState.first { it.closing }; activity?.finishAndRemoveTask() }`, `activity` = `LocalActivity.current`), not on the lifecycle-bound collected state, so a switch that ends while the app is stopped still closes it. The process lives on, so the next open follows the return-from-background rules until Android ends it.
- Drafts: an editor sits below Settings only when the kekBroken notice opened Settings over it (section 2.4); its draft was saved when Settings covered it, and if that save failed its message was shown; a confirmed switch drops that unsaved draft as removing the app from Recents would.

**Both dialogs.** The `text` slot is wrapped in `SecureDialogWindow` without `hideOverlays` (section 8.1, DEC-102); `DialogProperties` keep their defaults and `securePolicy` stays `Inherit` (DEC-67). They survive rotation and process death through `settingsDialog` (an unknown key restores as no dialog), are composed only once the settings are known, and, like every Settings dialog, are not shown under the maintenance overlay or while the status host shows a dialog. `busy` and `closing` are not saved. Composables: `internal fun AppIconDialog(current, onChoose, onDismiss)` (tag `app_icon_dialog`) and `internal fun AppIconConfirmDialog(icon, busy, onConfirm, onDismiss)` in `ui/settings/AppIconDialogs.kt`, beside `appIconName(icon)` (Default → `app_icon_default`, Doro → `app_icon_doro`), `appIconLayers(icon)` and `AppIconPreview`. Both are in `dialogCatalog` (DEC-116; testing.md I-68, I-35, L-25, L-29).

### 8.21 Template (DEC-120)

Shown by "Use template…" in a new note's ⋮ menu (section 6.2). One tap uses a template and closes the dialog.

| Part | Text |
|---|---|
| Title | "Choose a template" (`template_dialog_title`), a `DialogTitle` (section 8.1) |
| Options | 1:1, Meeting, Interview, Analysis, Decision, Risk (`template_name_*`), in this order, each with its three labels below it joined by `names_separator` (for example "Decided, Context, Options") |
| Buttons | "Cancel" (`action_cancel`), alone, in the confirm slot; there is no OK |

- Each option is one clickable `Column` with `Role.Button`, full width and at least 56 dp high, with no fixed height and no `maxLines`: the name in `bodyLarge` and `onSurface`, the labels in `bodyMedium` and `onSurfaceVariant`; test tag `template_option_<BuiltInTemplate name>` (`template_option_OneOnOne`, …, `template_option_Risk`). TalkBack reads one merged node, for example "Decision, Decided, Context, Options". The list scrolls inside `DialogContent`, while the title and the button stay.
- Each option resolves its name, labels and outline with `stringResource` in composition, in the current language, and hands a `TemplateOutline` to `EditorViewModel.applyTemplate` (`internal`, as `TemplateOutline` is: testing.md I-39; a public member cannot take an internal type), which acts only while this dialog is open (a second tap before it is gone does nothing): it closes the dialog, fills the outline, moves the outline of the template picked before it into the visit's earlier outlines (`earlierTemplateTexts`) and asks for the field's focus (section 6.15).
- "Cancel", Back and a tap outside close it (`closeDialog`): nothing changes, the keyboard stays down and the field stays unfocused. Opening the dialog hides the keyboard first (section 6.13) and is an editor action (DEC-111 (7)).
- The `text` slot is wrapped in `SecureDialogWindow` without `hideOverlays` (section 8.1, DEC-102); `DialogProperties` keep their defaults, `securePolicy` stays `Inherit` (DEC-67).
- State: `EditorDialog.Template`, saved as `"Template"` under `editorDialog` (section 6.14): it survives rotation, a lock and process death, and a restored dialog opens once the draft has loaded. The ⋮ menu itself is UI-local and is not restored.
- Composable: `internal fun TemplateDialog(onChoose, onDismiss)` in `ui/editor/TemplateDialog.kt`, test tag `template_dialog`. It is reached through `visitListWindows`, which opens it in its real editor window (testing.md I-68), not through `dialogCatalog`: DEC-116 lets a dialog join any visitor that opens it, and leaving `testing/DialogCatalog.kt` unchanged keeps the benchmark keep rules (DEC-103 (5)).
- Wave B adds your own templates as a second group under headings, through a parameter that defaults to none, so this dialog, its tags and its tests stay as they are.

## 9. Settings screen

`SettingsScreen` and `SettingsViewModel` (`ui/settings`), opened from the gear action of any perspective (`SettingsKey`, DEC-51). What each setting does is defined in [security.md § 2](security.md#2-security-settings); this section defines the screen.

### 9.1 Layout

- `Scaffold` with a `TopAppBar`: navigation icon `ic_arrow_back` "Back" (`action_back`), title "Settings" (`settings_title`). The body is a vertically scrolling column, at most 720 dp wide and centered.
- Section headers: `titleSmall` in `primary`, 16 dp side padding, `Modifier.semantics { heading() }`.
- Rows are M3 `ListItem`s with a leading 24 dp icon (decorative), a headline and a supporting text. A switch row is one `Modifier.toggleable(value, role = Role.Switch)` node whose `Switch` has `onCheckedChange = null`; its accessible name is the headline and its state comes from the switch. An action row is one `Modifier.clickable(role = Role.Button)` node. A picture row (rows 11 and 12) is a `ListItem` that is not itself clickable: its texts merge into one node, and its "Choose" and "Remove" buttons are their own nodes (section 9.9).

Order of sections and rows:

| # | Row | Kind | Visible | Icon |
|---|---|---|---|---|
| | **Backup and restore** (`settings_section_backup`) | header | always | |
| 1 | "Backup all data" (`backup_all_data`, verbatim §4) · "Save all notes, people and projects to a file" (`backup_all_data_summary`) | action | always | `ic_save` |
| 2 | "Share backup" (`share_backup`) · "Send a backup file to another app" (`share_backup_summary`) | action | always | `ic_share` |
| 3 | "Restore from backup" (`restore_from_backup`, verbatim §4) · "Replace all data with a backup file" (`restore_summary`) | action | always | `ic_restore` |
| | **Security** (`settings_section_security`) | header | always | |
| 4 | No-screen-lock hint (section 9.3) | info card | `KeyguardManager.isDeviceSecure()` is false (DEC-72) | `ic_warning` |
| 5 | "Database encryption" (`encryption_title`) | switch | always | `ic_lock` |
| 6 | "Startup password" (`startup_password_title`), or the two rows "Change startup password" and "Remove startup password" | action | section 9.3 | `ic_password` |
| 7 | "Biometric lock" (`biometric_title`) | switch | section 9.4 | `ic_fingerprint` |
| 8 | "Screenshot protection" (`screenshot_title`) | switch | always | `ic_screenshot_monitor` |
| 9 | "Encrypt backups" (`encrypt_backups_title`) | switch | always | `ic_enhanced_encryption` |
| | **Appearance** (`settings_section_appearance`) | header | always | |
| 10 | "Theme" (`theme_title`) · the stored theme's name: "Default", "Ark" or "Doro" (`theme_default`, `theme_ark`, `theme_doro`); opens the theme dialog (section 8.19, DEC-117) | action | once the settings are known | `ic_palette` |
| 11 | "Picture before unlock" (`picture_before_title`) · state line, where it shows, storage note, "Choose" and "Remove" (section 9.9, DEC-118) | picture row | once its slot is read | `ic_screen_lock_portrait` |
| 12 | "Picture after unlock" (`picture_after_title`) · as row 11 (section 9.9) | picture row | once its slot is read | `ic_wallpaper` |
| 13 | "App icon" (`app_icon_title`) · the stored icon's name: "Default" or "Doro" (`app_icon_default`, `app_icon_doro`); opens the app icon dialog (section 8.20, DEC-119) | action | once the settings are known | `ic_apps` |
| | **About** (`settings_section_about`) | header | always | |
| 14 | "Version" (`about_version_title`) · the app's `versionName`, read with `PackageManager.getPackageInfo(packageName, 0)` (no `BuildConfig` is generated) | info | always | `ic_info` |
| 15 | "Open-source notices" (`open_source_notices`) · "Licenses of the libraries in this app, including SQLCipher" (`open_source_notices_summary`) | action | always | `ic_description` |

- The visible labels of rows 1 and 3 are the §4 texts, so no separate content description is set and TalkBack reads the label (DEC-55).
- No "Clear all data" row in v1 (§8 lists it as "optional later").
- While `DbMaintenance` runs an operation, the maintenance overlay covers the screen (section 10.6), so no row can start a second one.
- `SettingsViewModel` re-reads the device-dependent inputs (biometric availability, `isDeviceSecure()`) in a `LifecycleResumeEffect`, so returning from system settings updates the screen.
- Rows 4 to 9 appear once the settings and the key mode are known (the mode is never null in `Ready`); rows 4 and 7 also wait for the first `availability()` answer, so no row shows a state it then corrects.
- Row 10 appears once the settings are known (always in `Ready`); its supporting text follows the stored theme.
- Rows 11 and 12 each appear once the store has read that row's slot (its status is no longer `Unknown`; `start()` probes both slots at process start, normally long before `Ready`, but neither E1 nor the gate waits for it); row 13 appears once the settings are known; its supporting text follows the stored icon. During the build the rows land in the order T42 (row 12), T43 (row 11), T46 (row 13); a row is always placed after Theme and before the rows that follow it here, so the order above holds at every step.

### 9.2 Backup and restore rows

The mechanics (export pipeline, share copies, validation, swap) are in [db-lifecycle.md](db-lifecycle.md); launchers are registered at activity level and every external activity runs under the re-lock exemption (architecture.md § Result launchers and process death; [security.md § 7.7](security.md#77-re-lock-rules)).

"Backup all data" (primary path, DEC-83; [db-lifecycle.md § Backup](db-lifecycle.md#backup)):
1. If `DbMaintenance.backupRequiresPassword()` is false, the backup will be plaintext: the warning of section 8.5 first. "Cancel" ends here.
2. Post the `CreateDocument("application/octet-stream")` request with the suggested name `doro-organizer-backup-YYYY-MM-DD.db`, the date being `AppTime.today()` in ISO form, never localized (§11, DEC-83). A cancelled picker (null Uri) ends here without a message.
3. If a password is required: the backup password dialog of section 8.6 with "Back up". Its "Cancel" calls `DbMaintenance.discardDocument(uri)`, which deletes the document only if the picker created it (known size 0) and leaves an existing file the user chose to overwrite untouched.
4. `DbMaintenance.backupToDocument(uri, password)`; the export runs under the maintenance overlay, "Creating backup…" (section 10.6).
5. Outcome: section 9.6.

"Share backup" (secondary path, DEC-83):
1. The plaintext warning, as above, when no password is required.
2. If a password is required: the backup password dialog with "Share".
3. `DbMaintenance.backupForShare(password)`; the share copy is written under the maintenance overlay.
4. On `Finished(Backup, Ok(BackupShared(uri, displayName)))` the maintenance status host posts the system share sheet (`Intent.createChooser`, title "Share backup", `share_chooser_title`; section 8.12). The app cannot know whether the receiving app finished, so success shows no message.

"Restore from backup" (DEC-84):
1. Post the `OpenDocument` request with `*/*`. A cancelled picker ends here without a message.
2. `DbMaintenance.restore(uri, MaintenanceOrigin.Ready)`; the dialogs of section 8.7 follow its status, then the swap runs under the maintenance overlay.

A picker of these rows that cannot be launched (`ExternalActivities.failures` emits `Backup` or `Restore`) shows the `AppError.FileAccess` text (`error_file_access`) as a Long snackbar of the screen; a failed `Backup` launch inside the backup offer's flow also brings the offer back (DEC-73).

### 9.3 Database encryption and startup password

| Committed key mode | "Database encryption" switch | Supporting text | Startup password row(s) |
|---|---|---|---|
| `PLAIN` | off | "Off. Notes are stored unencrypted on this device." (`encryption_summary_off`) | "Startup password" · "Off" (`startup_password_off`): opens the backup offer (only when the database holds data, DEC-73), then "Set a startup password" (`PLAIN` → `PASSWORD`, section 8.8) |
| `DEVICE` | on | "On. Notes are encrypted with a key kept on this device." (`encryption_summary_on`) | "Startup password" · "Off": opens the backup offer (only when the database holds data, DEC-73), then "Set a startup password" (`DEVICE` → `PASSWORD`, section 8.8) |
| `PASSWORD` | on | `encryption_summary_on` | "Change startup password" (`startup_password_change`) · "Asked every time the app starts" (`startup_password_on`) while the biometric lock is off, or "Asked when your fingerprint cannot be used, and every 14 days" (`startup_password_on_fingerprint`) while it is on (DEC-65, DEC-74), opening the change dialog; and "Remove startup password" (`startup_password_remove`), opening the remove dialog |

- Tapping the switch never flips it directly: off → the "Encrypt the database?" dialog; on → the "Turn off encryption?" dialog of the current mode (section 8.8). The switch shows the committed mode, so it changes only when the key change succeeds.
- The mode is `DbMaintenance.keyMode`, the mode of the committed key-state slot ([db-lifecycle.md § Interface and status](db-lifecycle.md#interface-and-status)); `ui` never reads `KeyVault` (architecture.md § Import rules). It is never null in `Ready`.
- Every dialog of section 8.8 calls `DbMaintenance.changeKey(target, currentPassword, newPassword)` with the `CharArray`s of its fields (null where a field does not exist).
- With the biometric lock on, the dialogs add the fingerprint sentences of section 8.8, and a change that ends in `PASSWORD` mode is followed by the fingerprint set-up offer (section 8.13). A change that leaves `PASSWORD` mode deletes the biometric slot; the lock row of section 9.4 then shows the `PLAIN`/`DEVICE` behavior.
- No-screen-lock hint (DEC-72): an outlined card at the top of the section with `ic_warning` and "This device has no screen lock, so anyone holding it can open its apps. Set a screen lock in system settings, or use a startup password." (`security_no_screen_lock`). Informational only: no button, nothing is blocked.
- Recents hint for encryption (API 28–32 only): when the database is encrypted (`DEVICE` or `PASSWORD`), the biometric lock is off and screenshot protection is off, the "Database encryption" row shows a second supporting line, "On this Android version the recent apps screen can still show the app's last screen, even though the database is encrypted. Turn on screenshot protection to hide it." (`encryption_recents_hint`). Below API 33 no API hides only the Recents thumbnail, and with the lock off the recents hint of section 9.4 is not shown ([security.md § 12](security.md#12-residual-risks-and-documented-limitations)); from API 33 the thumbnail is hidden whenever encryption is on (DEC-66).

### 9.4 Biometric lock

What the lock does depends on the committed key mode (DEC-65, fingerprint first; the unlock rules per mode are owned by [security.md § 7](security.md#7-biometric-app-lock-dec-65), the gate states by [architecture.md § SessionGate](architecture.md#sessiongate)). This table is what the screens of section 10 show:

| Key mode | Lock on, usable strong biometric | Lock on, no usable strong biometric (none enrolled, hardware unavailable, permanent lockout; in `PASSWORD` mode also an invalidated or missing slot) | Lock off |
|---|---|---|---|
| `PLAIN`, `DEVICE` | The fingerprint prompt at cold start and on every return from background (section 10.4) | The phone's screen lock (Q7; section 8.11) | Nothing is asked |
| `PASSWORD` | The fingerprint alone, at cold start and on return from background, through the biometric slot (section 10.4). "Use password" on the prompt and on the lock screen switches to the password. Once the startup password has not been typed for 14 days, the next unlock asks for the password instead (DEC-74, section 10.2) | The startup password, at cold start and also on return from background (section 10.2) | The startup password at cold start only; nothing on return from background (DEC-62) |

Availability comes from `BiometricManager.canAuthenticate(BIOMETRIC_STRONG)`, read through `AppLockController` on every resume ([security.md § 7.1](security.md#71-availability-and-the-settings-row)):

| Result | Lock off | Lock on |
|---|---|---|
| `BIOMETRIC_SUCCESS` | Row shown, switch enabled | Row shown, switch enabled |
| `BIOMETRIC_STATUS_UNKNOWN` | Row shown, switch enabled; the turn-on prompt doubles as the test prompt | Row shown, switch enabled |
| `BIOMETRIC_ERROR_NONE_ENROLLED` | Row shown, switch disabled; supporting text "No fingerprint or face is set up for unlocking." (`biometric_none_enrolled`) and, below it in the `supportingContent`, a `TextButton` "Set up" (`action_enroll`) that opens the enrollment screen. The row's `toggleable` is disabled, the Switch stays in the trailing slot, and the button is its own focusable node | Row shown, switch enabled (turning off uses the device credential; in `PASSWORD` mode the password dialog of section 8.14) |
| Any other code | Row hidden | Row shown, switch enabled (turning off as in the row above) |

Supporting text:
- `PLAIN` and `DEVICE` mode: "Ask for your fingerprint or face when the app opens or comes back from the background" (`biometric_summary`).
- `PASSWORD` mode: "Open the app with your fingerprint instead of the startup password. The password is still asked every 14 days and whenever the fingerprint cannot be used." (`biometric_summary_password`).
- `PASSWORD` mode, lock on, slot missing or invalidated (never `SlotState.Unknown`, a slot whose key could not be looked up: that may still be good, so the row adds no line and no button, DEC-77), and `canAuthenticate` = `SUCCESS` or `STATUS_UNKNOWN` (`LockAvailability.slot`, section 9.8): a second supporting line "Fingerprint unlock is not set up, so the app asks for your password." (`biometric_slot_missing`) and below it a `TextButton` "Set up" (`action_slot_setup`), its own focusable node like the enroll button. It opens the password dialog of section 8.16 (SetUpSlot variant), then the "Set up fingerprint unlock" prompt; outcome messages as in section 8.13.
- On API 28–32, while the lock is on and screenshot protection is off, a further supporting line reads "On this Android version the recent apps screen can still show the app's last screen. Turn on screenshot protection to hide it." (`biometric_recents_hint`) ([security.md § 12](security.md#12-residual-risks-and-documented-limitations)).

Turning on (one successful `BIOMETRIC_STRONG` prompt, never the fallback, DEC-65):
- `PLAIN` and `DEVICE` mode: the "Turn on biometric lock" prompt (section 8.11); success sets the switch.
- `PASSWORD` mode: the startup password first (section 8.16, DEC-65: a finger enrolled by someone who knows only the phone PIN must not arm fingerprint unlock), then the "Turn on biometric lock" prompt with a `CryptoObject`; the switch turns on only when the slot is committed ([security.md § 7.1](security.md#71-availability-and-the-settings-row)). The setting is written before the slot and written back to off if the slot cannot be committed. No maintenance overlay; the database stays open. `AppLockController.confirm(EnableLock)` returns `Ok(PasswordRequired)` at once in this mode, which is what opens the dialog.

Turning off:
- `PLAIN` and `DEVICE` mode: with a usable strong biometric the "Turn off biometric lock" prompt (section 8.11); without one the device-credential fallback (Q7).
- `PASSWORD` mode: with a usable strong biometric and a valid slot (`LockAvailability.slot` = `Ready`) the "Turn off biometric lock" prompt with the slot's `CryptoObject`, whose negative button is "Use password" (section 8.11). `AppLockController.confirm(DisableLock)` returning `Ok(PasswordRequired)` (that button, or a slot that cannot authorize) opens the password dialog of section 8.14; `Ok(Cancelled)` changes nothing. When there is no usable strong biometric, or the slot is missing, invalidated or its key could not be looked up (`Unknown`), no prompt can be shown: `confirm` returns `Ok(PasswordRequired)` at once and the dialog opens, so the lock can always be turned off.
- In `PASSWORD` mode, turning off writes the setting off and then deletes the slot and its Keystore key (DEC-65).

Results and other controls:
- For every switch action: a cancel leaves the switch unchanged without a message (in `PASSWORD` mode only "Use password" or an unusable slot opens the dialog of section 8.14; a cancel does not); an authentication failure (`Err(AuthFailed)` from `confirm`) shows "Authentication failed. The setting was not changed." (`error_auth_failed`) in a Long snackbar. Slot creation happens only inside the password-first dialog (section 8.16), which shows its own outcomes (including `slot_outcome_unknown`); slot removal never fails (`removeBiometricSlot()` always returns `Ok`, security.md § 7.3); the password dialogs of sections 8.14 and 8.16 show wrong-password and backoff errors inline.
- "Set up" calls `AppLockController.enroll()`, which launches the enrollment intent of security.md § 7.1 (`ui` never reaches `BiometricGateway`); returning re-reads the availability.
- Auto-off notice ([security.md § 7.6](security.md#76-device-credential-fallback-q7)): when `security.lock_auto_off_notice` is true, the shell (section 2.4) shows once: title "Biometric lock turned off" (`lock_auto_off_title`), body "This device no longer has a screen lock, so the biometric lock was turned off. Set a screen lock in system settings to use it again." (`lock_auto_off_body`), button "OK"; "OK" clears the flag. Only "OK" closes it: Back and a tap outside do nothing (DEC-101). In `PASSWORD` mode the lock turns itself off only after a verified password, so the notice appears in the shell after that unlock, never on the lock screen (section 2.4).

### 9.5 Screenshot protection and Encrypt backups

| Row | Supporting text | Behavior |
|---|---|---|
| "Screenshot protection" | "Blocks screenshots and screen recording, shows a blank screen when sharing the screen, and hides the app's content in recent apps" (`screenshot_summary`) | Toggles at once; the window flag changes live without recreating the activity (DEC-67, [security.md § 8](security.md#8-screen-protection-dec-66-dec-67)). It does not affect the keyboard: note, person, project and search fields always ask the keyboard not to learn, whatever this switch says (DEC-71, Q11; section 3.3) |
| "Encrypt backups", database `PLAIN` | "Protect backup files with a separate password" (`encrypt_backups_summary`) | Toggles at once (DEC-83) |
| "Encrypt backups", database encrypted | "Always on while the database is encrypted" (`encrypt_backups_forced`) | Shown on and disabled; the stored value is kept and applies again after encryption is turned off (security.md § 2) |

### 9.6 Outcome messages

The maintenance status host (section 8.12) renders every `Finished(op, result)`:

| `op` | `Ok(…)` | `Err(…)` |
|---|---|---|
| `Backup` | `BackupSaved`: snackbar "Backup saved" (`backup_done`). `BackupShared`: the share sheet opens, no message | Dialog "Backup failed" (`backup_failed_title`) with the message below and "OK"; with `previousContentLost` the message is `backup_error_overwritten` whatever the error |
| `Restore` | `Restored`: snackbar "Backup restored" (`restore_done`) on All, or the encryption-off notice (section 8.7). `RestoreCancelled`: nothing | The restore error dialog (section 8.7) |
| `KeyChange` | `KeyChanged(from, to)`: the snackbar of the mapping below; when the change ends in `PASSWORD` with the biometric lock on, the fingerprint set-up offer follows (section 8.13) | `WrongPassword`, `Throttled`: inline in the dialog (section 8.8). `OutcomeUnknown`: the dialog below. Others: dialog "Encryption was not changed" (`key_change_failed_title`) with the message below and "OK" |
| `StartFresh` | `StartedFresh`: the Start-fresh notice (section 10.7) | Dialog on the Corrupt or KeyUnavailable screen: title "Start fresh failed" (`start_fresh_failed_title`), the message below, "OK" |
| `Erase` | `Erased`: nothing; the app is in the first-run state | Dialog on the Password or Forgot password screen, whichever is shown: title "Erase failed" (`erase_failed_title`), the message below, "OK" |

Key-change snackbars, by `KeyChanged(from, to)` (the target alone cannot tell "set" from "changed", nor "turned on" from "password removed"):

| `from` → `to` | Snackbar |
|---|---|
| `PLAIN` → `DEVICE` | "Database encryption turned on" (`enc_on_done`) |
| `PLAIN` → `PASSWORD`, `DEVICE` → `PASSWORD` | "Startup password set" (`pw_set_done`) |
| `PASSWORD` → `PASSWORD` | "Startup password changed" (`pw_changed_done`); when `AppMessages.consumeFingerprintReset()` returns true (the marker set by the reset of section 8.15, section 2.4) "New startup password set" (`pw_reset_done`) |
| `PASSWORD` → `DEVICE` | "Startup password removed" (`pw_removed_done`) |
| `DEVICE` → `PLAIN`, `PASSWORD` → `PLAIN` | "Database encryption turned off" (`enc_off_done`) |

Message of a failure dialog:
- `FileAccess` from a backup: "The backup file could not be written. If an incomplete file remains at the chosen location, delete it." (`backup_error_file_access`); from a restore: section 8.7.
- `DatabaseUnavailable` while the gate shows the Corrupt screen (the live database failed `quick_check` before a backup or key change, so nothing was exported or changed; DEC-83, DEC-85): for a backup "The database is damaged, so no backup was made. Your earlier backups are not affected." (`backup_error_damaged`); for a key change "The database is damaged, so nothing was changed." (`key_change_error_damaged`).
- `previousContentLost` on a failed backup to a document (the chosen file already existed and the stream had been opened): "The backup could not be completed, and the previous content of the file you chose was lost. Delete the incomplete file if it remains, choose another location and try again." (`backup_error_overwritten`).
- `DatabaseUnavailable` of any other operation or screen (the frame could not clear its temporary files, an Erase aborted because a generation could not be deleted, the holder was no longer open): "The operation could not run right now. Nothing was changed. Try again." (`maintenance_unavailable`).
- `Err(OutcomeUnknown)` of any operation: the dialog "Please check your data" (`outcome_unknown_title`) with `error_outcome_unknown` and "OK". It replaces the dialogs above, so `restore_error_unchanged` and `key_change_failed_title` never appear with it. The status stays `Finished` through the `Restart` that follows (same process), so the host shows the dialog once the shell or the screen that follows is composed; the user must not be led to erase anything because of it (after a password change the app may ask for the new password or the old one; the text says to try the new one first).
- Anything else: the `AppError` text (section 11.13).

The fingerprint-reset marker (section 2.4) is consumed by the host when it renders `Ok(KeyChanged(PASSWORD, PASSWORD))` (and marked again when that snackbar is cancelled before it was seen, DEC-101) and cleared by the host on every `Finished(KeyChange, Err(…))`, so it cannot leak into a later password change.

Outcomes of operations started in `Ready` are shown by the host in the shell; outcomes of Start fresh, Erase, the fingerprint reset and of restores started on a gate screen are shown by the host on that screen, or by the shell's host when the operation ended in `Ready` (after a restart, or a successful fingerprint reset, which counts as the unlock and reaches `Ready` directly, DEC-63, section 8.15 step 6). While the gate is `Locked` only the lock mode of section 8.12 applies.

### 9.7 Open-source notices

- "Open-source notices" opens a full-screen `Dialog` (`DialogProperties(usePlatformDefaultWidth = false)`) with its own `TopAppBar` (`ic_close` "Close" `action_close`, title "Open-source notices", a `DialogTitle` and so a heading, section 8.1) and a scrolling text read from `res/raw/open_source_notices.txt` (UTF-8, `bodySmall`, selectable).
- The file lists, for every third-party component in the release APK, its name, copyright line and full license text. It must include SQLCipher for Android (Zetetic LLC, BSD-style license, the attribution SQLCipher requires), SQLite (public domain), the AndroidX, Jetpack Compose, Kotlin and kotlinx libraries (Apache License 2.0) and the Material Symbols icons (Apache License 2.0).
- Components under the same license may share one entry: the shipped file (T19, checked in T21) lists SQLCipher for Android 4.20.0 (BSD-style, copyright line "Copyright (c) 2008-2026, ZETETIC, LLC" and the license text verbatim from the community license that https://www.zetetic.net/sqlcipher/license/ links), SQLite (public domain), LibTomCrypt (built into SQLCipher's native library, public domain / Unlicense; with the attribution that page requires, verbatim: "This product includes software developed by the LibTomCrypt project", "Released to the Public Domain" with the LibTomCrypt LICENSE URL, "The author disclaims copyright to this source code.") and one Apache License 2.0 entry naming the AndroidX and Jetpack Compose libraries, the Kotlin standard library, kotlinx.coroutines, kotlinx.serialization, kotlinx atomicfu, the JetBrains Java annotations, Okio, Guava ListenableFuture, the JSpecify annotations and the Material Symbols icons, followed by the full license text.
- Verified (T21): `net.zetetic:sqlcipher-android` 4.20.0 ships no license file (its POM names only https://www.zetetic.net/sqlcipher/license/), so the SQLCipher entry and the LibTomCrypt attribution follow that page; every artifact of the full `releaseRuntimeClasspath` is covered: besides `androidx.*`, Kotlin and kotlinx, it holds `com.squareup.okio:okio` 3.17.0, `com.google.guava:listenablefuture` 1.0, `org.jetbrains.kotlinx:atomicfu` 0.28.0, `org.jetbrains:annotations` 13.0 and 23.0.0 and `org.jspecify:jspecify` 1.0.0, all Apache License 2.0 and named in the grouped entry. Regenerate the file whenever a dependency changes. There is no licenses plugin: Google's `oss-licenses` plugin depends on Play Services, which DEC-68 bans.

### 9.8 Settings state

`SettingsViewModel(handle: SavedStateHandle, requestedBackup: Boolean, maintenance: DbMaintenance, lock: AppLockController, settingsStore: SettingsStore, notes: NoteRepository, external: ExternalActivities, appTime: AppTime, pictures: BackgroundPictures, appMessages: AppMessages, applicationScope: CoroutineScope, dispatchers: AppDispatchers, launcherIcons: LauncherIcons)`, built by `settingsFactory(graph, requestedBackup)` in the `SettingsKey` entry (`requestedBackup` = `SettingsKey.startBackup`; `settingsFactory` passes the five new members from `UiGraph`, DEC-118, DEC-119), combines, with no database access except the one-shot `NoteRepository.hasAnyData()` of the backup offer (DEC-73):
- `SettingsStore.settings` (screenshot protection, biometric lock, encrypt backups, the lock auto-off notice, the unlock backoff values, the theme, the app icon);
- `BackgroundPictures.pictures` for the picture rows (statuses and the slot in work, never a bitmap; section 9.9);
- the committed key mode (section 9.3);
- biometric availability and `isDeviceSecure()` from `AppLockController`, refreshed on resume, including the biometric slot state `LockAvailability.slot: SlotState` (`NotUsed` outside `PASSWORD` mode or with the lock off, `Ready`, `Missing`, `Invalidated`, `Unknown` (DEC-77); [security.md § 7.1](security.md#71-availability-and-the-settings-row)) for the rows of section 9.4; `availability()` is a suspend call, made in `viewModelScope`.

Running operations, restore phases and outcomes are not part of it: the maintenance status host renders `DbMaintenance.status` (section 8.12), and `SettingsScreen` reads the status and the gate state only to hold its dialogs back (below).

`SettingsUiState(settings: Settings?, retryAtElapsedMs: Long, keyMode: KeyMode?, availability: LockAvailability?, dialog: SettingsDialog?, busy: Boolean, dialogError: AppError?, message: UserMessage?, pictures: PictureRows?, closing: Boolean)`: `retryAtElapsedMs` is the stored backoff clamped by `UnlockBackoff.effectiveRetryAt` (section 8.8); `busy` disables the open dialog's buttons and the switches while a call runs; `dialogError` is the `WrongPassword` or `Throttled` of the open password dialog; `message` is the screen's own snackbar (a picker that could not open: `error_file_access` Long; a failed toggle or `hasAnyData()`; the outcomes of sections 8.14 and 8.16); `pictures` is `PictureRows(before, after, busySlot)`: the statuses and the slot in work, never a bitmap (section 9.9); `closing` is set after a successful icon switch, the screen then calls `finishAndRemoveTask()` (section 8.20), and it is not saved. `toString()` prints the key mode, the dialog, the busy flag, `closing`, the picture statuses and `busySlot`, the error and the message id only (DEC-70).

`SettingsDialog` is `PlainBackupWarning(share)`, `BackupPassword(share)`, `BackupOffer`, `KeyChange(flow: KeyFlow)` (`KeyFlow`: `EncryptOn`, `SetPassword`, `ChangePassword`, `RemovePassword`, `EncryptOff`), the `LockPassword` dialogs `LockOnPassword`, `SlotSetupPassword` (section 8.16) and `LockOffPassword` (section 8.14), `Notices` (section 9.7), `Theme` (section 8.19), saved as `"Theme"`, and `AppIconList` and `AppIconConfirm(icon)` (section 8.20), saved as `"AppIconList"` and `"AppIconConfirm:<key>"`; `openTheme()` opens the theme dialog, and `chooseTheme(theme)` acts only while it is open. The picture rows call `choosePicture`, `onPictureDocument` and `removePicture` (section 9.9; their outcomes are posted to `AppMessages` from `applicationScope`), the App icon row `openAppIcon`, `chooseAppIcon` and `confirmAppIcon` (section 8.20); `onLaunchFailed` also covers the two picture kinds. The open dialog is part of the UiState, saved as a String key like `ListDialog` (section 3.10), for example `"KeyChange:SetPassword"` or `"BackupPassword:share"`; an unknown key restores as no dialog. Password texts never are saved (section 8.1). `SavedStateHandle` keys:
- `settingsDialog`: the dialog key;
- `backupTarget`: the document `Uri` the picker returned while its backup password is asked (a picker result, never a secret; DEC-64), removed when that dialog closes;
- `backupBeforePassword`: the pending step of the backup offer (DEC-73, section 8.8);
- `requestedBackupStarted`: the backup that `SettingsKey(startBackup = true)` asked for has been started, so a recreation does not start it again (section 2.4).

`SettingsScreen` consumes the `Backup`, `Restore`, `PictureBeforeUnlock` and `PictureAfterUnlock` results of `ExternalActivities` while it is the top entry, and maps their launch failures to its message. It shows none of its dialogs while the gate is `Maintenance` (a dialog window would draw over the overlay) or while the status host shows a dialog (`hostViewOf(…).isDialog`, section 8.12), so a failure message or a restore question comes first and DEC-73's "after the failure message, this dialog appears again" holds (DEC-101).

### 9.9 Background pictures (DEC-118)

Rows 11 "Picture before unlock" and 12 "Picture after unlock" of section 9.1 (FF-17). On screen: sections 3.1, 3.7 and 10.1; storage and rules: [architecture.md § Background pictures](architecture.md#background-pictures).

**Row anatomy.** Each row is an M3 `ListItem` that is not itself clickable: a decorative leading icon (`ic_screen_lock_portrait`, `ic_wallpaper`), the headline (`picture_before_title`, `picture_after_title`) and, as supporting content, top to bottom:
- the state line: "No picture" (`picture_none`), "Your picture" (`picture_chosen`) or "The picture could not be shown. Choose it again or remove it." (`picture_unreadable`); on the row of the slot in work (`busySlot`), "Copying the picture…" (`picture_copying`);
- where it shows: before: "Shows on the lock and password screens, which appear only with the biometric lock or a startup password. Anyone holding the phone sees it there." (`picture_before_summary`); after: "Shows faintly behind the lists of the five tabs." (`picture_after_summary`);
- the storage note: "Kept on this phone without the app's encryption, and not in backups." (`picture_storage_note`);
- the buttons: `TextButton` "Choose" (`action_choose_picture`; content description "Choose the picture before unlock" / "Choose the picture after unlock", `a11y_choose_picture_before` / `a11y_choose_picture_after`; tags `picture_choose_before` / `picture_choose_after`) and, only while a copy exists ("Your picture" or "could not be shown"), `TextButton` "Remove" (`action_remove_picture`; "Remove the picture before unlock" / "Remove the picture after unlock", `a11y_remove_picture_before` / `a11y_remove_picture_after`; tags `picture_remove_before` / `picture_remove_after`).

The texts merge into one TalkBack stop (`Modifier.semantics(mergeDescendants = true) {}`; tags `settings_picture_before`, `settings_picture_after`), and each button is its own stop with the M3 48 dp touch target. Every button of both rows is disabled while any picture operation runs. `SettingsViewModel` also ignores `choosePicture` and `removePicture` while a picture operation it started has not ended: the store marks no `busySlot` for a remove, so a second tap on Remove can land before the first remove ends, and it does nothing; a picked document (`onPictureDocument`) always goes to the store, which answers `Busy` if another operation holds it. The rows wrap at 200 % font.

**One composable.** Both rows are `PictureRow(spec: PictureRowSpec, rows: PictureRows, onChoose: (PictureSlot) -> Unit, onRemove: (PictureSlot) -> Unit)` in `SettingsRows.kt`. What differs between them (the slot, the icon, the headline, the summary, the two content descriptions and the tag suffix `before` or `after`) is a `PictureRowSpec` constant beside it: `AFTER_UNLOCK_ROW` (`ic_wallpaper`, `picture_after_*`, suffix `after`; SPEC T42) and `BEFORE_UNLOCK_ROW` (`ic_screen_lock_portrait`, `picture_before_*`, suffix `before`; SPEC T43, which adds the constant and no branch on the slot). `AppearanceSection` calls `PictureRow(AFTER_UNLOCK_ROW, rows, vm::choosePicture, vm::removePicture)` once that slot's status is not `Unknown`, independently of the Theme row, which waits for the settings.

**Choose** opens the system file picker (`ACTION_OPEN_DOCUMENT` asking for the MIME types `image/jpeg` and `image/png`, the same SAF picker as Restore, which hides or greys out other files) under the 10-minute re-lock exemption (security.md § 7.7).
- Backing out of the picker changes nothing and shows nothing. A picker that cannot be launched shows `error_file_access` (Long).
- A picked file is copied at once, off the main thread; the row shows "Copying the picture…", typically well under a second (a large photo can take a second or two).
- The outcome is a snackbar of the shell (`AppMessages`), posted from `applicationScope`, so it shows wherever the user is and also after Settings was left: "Picture set" (`picture_set`, Short); "This picture is too large. Choose one under 64 MB and 100 megapixels." (`picture_error_too_large`, Long); "This file cannot be used. Choose a JPEG or PNG picture that is not animated." (`picture_error_format`, Long) when the file is neither a JPEG nor a PNG, or is an animated PNG; "This file could not be read as a picture." (`picture_error_not_picture`, Long) when a JPEG or PNG does not decode (a damaged file); `error_file_access` (Long) when the provider fails in any way; `error_storage_full` (Long) when storage is full; `error_busy` (Long) when another picture operation runs (only a guard: the buttons are disabled).
- Every failure leaves that slot's previous picture (or none) exactly as it was.
- If the app locks while the picker stays open for more than 10 minutes, the picked file waits in the inbox and is copied after the unlock, when Settings shows again; a data reset meanwhile (Erase, Restore, Start fresh) drops it. After a process death while the picker is open, the result reaches the new process and is copied after the unlock, as Restore's is (testing.md M-10).

**Remove** deletes that slot's copy at once, with no confirmation, and shows "Picture removed" (`picture_removed`, Short); the lists or the lock screen lose the picture at once (crossfade). A rare delete failure shows `error_file_access` and keeps the picture.

**Picture rules.**
- Formats: JPEG and PNG only (the owner's answer of 2026-11-29, DEC-118 (12)(c)). The app decides by the file's bytes, never by its name or the type its provider reports: a JPEG starts with FF D8 FF and a PNG with 89 50 4E 47 0D 0A 1A 0A, so a PNG named .jpg is taken as a PNG and a JPEG named .png as a JPEG. An animated PNG (an `acTL` chunk before the first `IDAT`) is refused, and so is every other format, GIF, WebP, HEIC/HEIF, AVIF and BMP among them, with "This file cannot be used. Choose a JPEG or PNG picture that is not animated." (`picture_error_format`), before any decoding. A sideways photo shows upright (EXIF orientation). Transparency is kept: transparent parts show the theme's background, at full strength before unlock and under the veil after. Wide-gamut and HDR photos are stored as ordinary sRGB pictures.
- Limits: at most 64 MB, at most 16,384 px on a side and at most 100 megapixels: 108 MP and 200 MP photos are refused, the owner's 50 MP camera photos pass.
- The copy is screen-sized: never enlarged, scaled down to cover the screen held upright, and at most twice the screen's pixels (about 7.1 MP on the Poco F7), so a portrait photo is sharp in portrait. In landscape and split screen it is center-cropped and may show up to about 1.4 × enlarged (softer); a tiny picture is enlarged, and a panorama shows its middle.
- No location, camera data or original file name is kept.

**Data operations.** Erase, the first-run reset, Restore and Start fresh keep both pictures, and the Erase dialog says so (section 8.10). Backups never contain them, so after a restore on a new phone they must be chosen again. The system's Clear storage and an uninstall delete them.

**Edge cases.** The same picture in both slots makes two independent copies. Choosing again replaces the copy atomically. A copy cut by a crash or power loss leaves the old picture, and its leftovers are deleted at the next start. A damaged stored copy shows nowhere; its row says "could not be shown" and offers Remove. A cloud file in the picker is downloaded by its provider, not by the app, which has no network permission.

## 10. Gate screens

`GateScreen(gate, graph)` in `ui/gate` renders every gate state except `Ready` (architecture.md § Rendering). The logic behind them (when each state is entered, unlock, backoff, biometric routing, recovery) is in [architecture.md § SessionGate](architecture.md#sessiongate) and [security.md § 5 and § 7](security.md#5-unlock-errors-and-erase); this section defines only the screens.

### 10.1 Common rules

- No gate screen shows note-derived data: no previews, names, counts or dates (DEC-66). The lock, password and Forgot password screens and the opening moment after them may show the user's before-unlock picture (DEC-118, below), which is the user's decoration, not note data. The only dynamic texts are the app's own messages, system biometric error strings and the backoff countdown.
- Layout: a centered column, at most 400 dp wide, padded by the safe-drawing insets and scrollable, so it works at 200 % font and in landscape. Top to bottom: the app logo (`R.drawable.ic_app_logo`, a resource alias of the vector `ic_launcher_foreground`, 72 dp, or 96 dp on the lock screen (section 10.4), decorative; in Ark and Doro tinted with the theme's `primary` (`ThemeAccents.logoTint`, `ColorFilter.tint`), in Default drawn in its own `#6750A4` (DEC-117 (6)); test tag `gate_logo`; the box is the 108 dp adaptive foreground with its safe-zone padding, so the glyph looks smaller than the box), or on the Corrupt, KeyUnavailable and open-error screens their error icon instead (sections 10.5, 10.7: 48 dp, `error` color, decorative), the title (`headlineSmall`, a heading), the body (`bodyLarge`), controls, then secondary actions.
- The root sets `paneTitle` to the screen title.
- Messages are inline texts or dialogs; gate screens have no snackbar host.
- System Back on a gate screen is not intercepted, except on the Forgot password screen (section 10.3) and on the maintenance screen (section 10.6), which consume it with `BackHandler(enabled = true)` like the overlay. Uncaught, Back moves the task to the background on API 32+, and on API 31 when the task was started from `MainActivity` directly; it finishes `MainActivity` on API 28–30 and, on API 31, for a task started from a launcher alias (DEC-119; architecture.md § Back behavior) ([architecture.md § Back behavior](architecture.md#back-behavior)); `SessionGate` is application-scoped, so reopening the app shows the same gate state.
- Overlay hiding on API 31+ is not done by the gate screens: `MainActivity` applies it from the window policy, which hides overlays in every gate state except `Ready` and `Maintenance` with origin `Ready` ([security.md § 9.4](security.md#94-task-hijacking-and-overlays), [architecture.md § Dependency injection](architecture.md#dependency-injection)). Security dialogs also set it on their own windows (section 8.1).
- **Before-unlock picture** (DEC-118 (6)). `DoroRoot` draws it behind `GateScreen` while `showsBeforePicture(gate, previous)` is true and its bitmap is held; gate screens never read it, they only see `LocalGatePicture` (true while it is drawn).

  | Gate state | Picture |
  |---|---|
  | `NeedsPassword` (every password-screen variant) | yes |
  | `Locked`, any resume, with or without a password entry | yes, except over a running fingerprint reset (its progress screen) |
  | `Opening`, `viaPassword` (busy password screen) | yes |
  | `Opening`, plain, right after a screen that showed it (`previous`) | yes |
  | `Opening` after `Starting`, a progress or an error screen; `viaReset` (it follows the reset's progress screen, so `previous` is false; the formula has no `viaReset` term, DEC-118 (6)); `transientError` (the open error) | no |
  | `Starting`, `Maintenance`, `Corrupt`, `KeyUnavailable` | no |

  The picture fills the window inside the system-bar insets (`windowInsetsPadding(WindowInsets.systemBars)`), center-cropped, at full strength, with no semantics (tag `gate_picture`); behind the bars the theme's `background` stays. With the picture, the logo, title, body, field, buttons and messages sit on one opaque panel, `GatePanel` (an M3 `Surface` in `surface` with `shapes.extraLarge`, tag `gate_panel`), inside the same 400 dp column with a 16 dp margin, 16 dp padding, the 24 dp top spacer and 12 dp spacing; the root is transparent with `contentColor` `onSurface`. `GateColumn` places its column through one `PanelSurface(opaque, modifier, content)` call (`GateLayout.kt`; `GatePanel` is `PanelSurface(opaque = true)`): with the picture the panel, without it a transparent, untagged `RectangleShape` surface with the same margin and no inner padding. So the column keeps its place in the composition when the picture arrives or goes while the screen shows, and a focused field keeps its focus, text and keyboard (DEC-118 (6)). At 200 % font the panel scrolls over the fixed picture. A picture that arrives after its screen shows fades in over 200 ms (the lock screen of a cold start; a lock raised after the 10-minute exemption expired); a picture shown from the screen's first frame does not fade, and one that goes away goes at once. Without a picture every gate screen looks exactly as before (the same pixels and layout, and no `gate_panel`; the semantics tree has the transparent surface's traversal group in addition). Dialogs (Erase, fingerprint reset, failure dialogs) appear over it as before.

| Gate state | Screen |
|---|---|
| `Starting` | Section 10.8 |
| `NeedsPassword` (cold start only: the database is closed) | Password screen (section 10.2; startup, reminder and fingerprint-changed variants), Forgot password screen (section 10.3) |
| `Locked` with `password == null` (any `resume` except a running fingerprint reset; in `PASSWORD` mode also `Locked(Open)` at cold start, DEC-65) | Lock screen (section 10.4) |
| `Locked` with `password == null` whose `resume` is a `Maintenance` with `resetFrom` set (a fingerprint reset started from the password screen of `Locked(Ready)`, architecture.md T12) | Maintenance screen "Updating encryption…" (section 10.6), without "Unlock", "Use password" or "Forgot password?"; nothing prompts (`lockScreenOf` = `Other`): the reset counts as the unlock (DEC-63) |
| `Locked` with a `PasswordEntry` (after a return from background in `PASSWORD` mode: `resume` is `Ready`, `Corrupt` or a `Maintenance` that is not a fingerprint reset; never `Open` or `KeyUnavailable`) | The same password screen and Forgot password screen as for `NeedsPassword`, fed from the `PasswordEntry` (sections 10.2, 10.3) |
| `Opening` | Section 10.5 |
| `Maintenance` | Overlay or screen (section 10.6) |
| `Corrupt`, `KeyUnavailable` | Section 10.7 |

Gate inputs of the fingerprint-first unlock (DEC-65, DEC-74). The gate screens read only the gate state. The values below are this document's contract with [architecture.md § SessionGate](architecture.md#sessiongate), which owns the states, fields, events and transitions; if a name differs there, architecture.md wins and this table follows it:

| Field or event | Meaning for the UI |
|---|---|
| `Locked.password: PasswordEntry?` with `PasswordEntry(reason, fingerprintUsable, failures, retryAt, checking, checkFailed)` | Non-null: the password screen over a `Locked` gate (database open for `resume` `Ready`, closed for `Corrupt`; for a `Maintenance` resume the operation is running on it). `failures` and `retryAt` feed the wrong-password text and the countdown, `checking` the busy state, `checkFailed` the "could not be checked" line (section 10.2) |
| `Locked.authError: LockError?` (`code`, `message`) | The lock screen's error text (section 10.4). `LockError.SLOT_FAILED` (a fingerprint that the slot could not use, architecture.md T44) selects the fixed text `gate_slot_failed`, and `LockError.KEY_STATE_UNREADABLE` (the key-state could not be read at prompt time, DEC-96) the fixed text `gate_key_state_unreadable`; every other code shows the system's `errString` |
| `NeedsPassword.reason` and `PasswordEntry.reason: PasswordReason` (`None`, `Reminder`, `FingerprintChanged`, `KeyStoreFailed`) | Which reason line the password screen shows (section 10.2). `KeyStoreFailed` (DEC-86) selects the key-store line; `AppLockController` produces it only after a Keystore failure of the password with a live biometric slot in this process that no successful password unlock or fingerprint reset has cleared since, while no strong biometric is usable ([security.md § 5.1](security.md#51-cold-start-per-mode), key store line) |
| `NeedsPassword.fingerprintUsable` and `PasswordEntry.fingerprintUsable: Boolean` | Shows "Use fingerprint" on the password screen, and nothing else. It is true after the user chose "Use password" on a usable fingerprint route (button or prompt), so that the way back is offered, and in the key-store variant (`KeyStoreFailed`) after the re-check at a return to the app found fingerprint unlock usable again (`FingerprintRechecked`, row below, DEC-86); it is false in the reminder and fingerprint-changed variants and wherever no usable route existed. It does not decide the Forgot password screen (section 10.3) |
| `AppLockController.lockRoute: StateFlow<UnlockRoute?>` and `AppLockController.usePassword()` | The lock screen shows "Use password" while `lockRoute` is `Slot`; the button calls `usePassword()` (section 10.4) |
| `suspend fun AppLockController.fingerprintUnlockAvailable(): FingerprintAvailability` | Decides whether the Forgot password screen offers the fingerprint reset (`Available`), says to try again later (`Unknown`: the slot route, but the key of the slot could not be looked up, DEC-77) or offers only Erase (`Unavailable`) (section 10.3). It is a suspend call ([security.md § 7.3](security.md#73-applockcontroller-and-mainactivity)): `ForgotPasswordViewModel` calls it and keeps the answer as `ForgotPasswordUiState.fingerprintAvailable`, one of the three fields of its state (the busy flag, the local error and this answer; DEC-90, section 8.15). The screen shows nothing in the fingerprint part while the answer is `null` |
| `AppLockController.kekNotice: StateFlow<Boolean>` | Drives only the shell's kekBroken notice (section 2.4): true after a password unlock failed in the Keystore layer with a live biometric slot (`reportPasswordKekFailure()`) or after a fingerprint unlock reported `kekBroken`, until the notice's "OK" or "Back up now" calls `dismissKekNotice()`, or a successful password unlock or fingerprint reset clears it (`clearKekBroken()`, DEC-86, section 2.4). Gate screens do not read it: the password screen's key-store line comes from `reason = KeyStoreFailed` (row above), so it does not depend on whether the notice was dismissed |
| `KekFailedWithSlot` (E2 or E4, not the gate UI) | A password unlock hit a broken Keystore key while the biometric slot was live (DEC-86): `Opening(viaPassword)` → `Locked(Open)` (T59), a checking `PasswordEntry` → the same `Locked` without it (T60). The password screen gives way to the lock screen and the fingerprint prompt, also in the reminder variant; the KeyUnavailable screen and the `checkFailed` line do not appear |
| `UseFingerprintChosen` (gate UI, "Use fingerprint") | `NeedsPassword` → `Locked(Open)` (architecture.md T51); `Locked` with a `PasswordEntry` → the same `Locked` without it (T52). Either way the automatic fingerprint prompt starts again (section 10.4) |
| `FingerprintRechecked(usable)` (`AppLockController`, not the gate UI) | At every return to the app (process ON_START) while a password screen shows and a Keystore failure of the password is on record, the controller checks again whether the fingerprint route is usable (DEC-86). On the key-store variant (`reason = KeyStoreFailed`) it sets `fingerprintUsable` to `usable` (architecture.md T61 for `NeedsPassword`, T62 for a `Locked` password entry over `Ready` or `Corrupt` while no check runs), so "Use fingerprint" appears or disappears; the reason line stays. Every other password screen ignores it |
| `PasswordSubmitted` (gate UI) | `NeedsPassword` → `Opening(viaPassword)` (T7); `Locked` with a `PasswordEntry` → check without reopening (T47) |

### 10.2 Password screen

Shown in `NeedsPassword` (cold start, database closed), in `Locked` with a `PasswordEntry` (after a return from background, section 10.1) and, busy, in `Opening(viaPassword = true)` (DEC-62). The screen looks the same in all three; only the transition behind "Unlock" differs (section 10.1). In `PASSWORD` mode the gate asks for the startup password in these cases (rules: [security.md § 7](security.md#7-biometric-app-lock-dec-65); states and transitions: [architecture.md § Unlock routes](architecture.md#unlock-routes-q8)):
- at cold start (`NeedsPassword`, T2 or T45), when fingerprint unlock is not available: the biometric lock is off, no usable strong biometric exists, or the biometric slot is missing or invalidated (DEC-62, DEC-65);
- at cold start and on return from background, when the 14-day reminder is due (DEC-74; T2, T46);
- on return from background with the lock on (`Locked` with a `PasswordEntry`, T46), when no usable strong biometric exists or the slot is missing or invalidated (DEC-65); the database stays open meanwhile. With the lock off nothing is asked on return (DEC-62);
- whenever the user chooses "Use password" on the lock screen or on the fingerprint prompt (section 10.4): reason `None`, and "Use fingerprint" is offered so the user can go back;
- after a password unlock failed in the Keystore layer while the biometric slot was live (DEC-86): the gate first goes to the fingerprint route (T59, T60), and the password screen comes back only when the fingerprint cannot be used at that moment (no usable strong biometric, the slot found unusable when its prompt is prepared) or the user chooses "Use password". With no usable strong biometric while the slot is still live it carries the reason `KeyStoreFailed` and shows the key-store line (below, DEC-86); a slot found invalidated is no longer live and shows the `FingerprintChanged` line, and "Use password" gives reason `None` with "Use fingerprint" (security.md § 5.1).

In `PASSWORD` mode with the lock on, a usable fingerprint and a valid slot, the fingerprint alone unlocks and the password is not asked (DEC-65), except when the 14-day reminder is due and no Keystore failure of the password is on record in this process (one is on record from the failure until a successful password unlock or fingerprint reset clears it, DEC-86). A password entered at cold start does not stand in for the lock later: every return from background resolves the route again.

| Element | Content |
|---|---|
| Title | "Enter your password" (`gate_password_title`) |
| Body | "Doro Organizer is protected by a startup password." (`gate_password_body`) |
| Reason line | By `reason` (section 10.1), directly below the body, one line in `bodyMedium` and `onSurfaceVariant` (it wraps at large font sizes): `None` shows nothing; `Reminder` shows "Your regular password check: enter it so you keep remembering it." (`gate_password_reminder`, DEC-74); `FingerprintChanged` shows "The fingerprints on this phone changed, so your password is needed." (`gate_password_fingerprint_changed`, DEC-65); `KeyStoreFailed` shows the key-store line (next row) in place of the plain reason line |
| Key-store line (DEC-86) | The reason line for `reason = KeyStoreFailed` (section 10.1; produced by `AppLockController` as [security.md § 5.1](security.md#51-cold-start-per-mode), key store line, defines: the `kekBroken` flag set in this process, the slot `Live`, no usable strong biometric), so it is shown on the cold-start password screen and on the password entry of `Locked(Ready)` or `Locked(Corrupt)`, and never together with another reason line: "This phone's secure storage failed, so your password cannot open the app right now. Your fingerprint still can: as soon as fingerprint unlock works again, "Use fingerprint" appears here. If it does not come back, a backup is the way back: choose "Forgot password?", erase all data, then restore the backup from Settings." (`gate_password_kek_failed`, test tag `gate_kek_failed_text`). Directly below the body, above the field, `bodyMedium` in `error` color (instead of the reason line's `onSurfaceVariant`) with a leading `ic_error` (decorative), wrapping. While the resume is a `Maintenance` the operation text replaces it like any reason line (state table below). It is not a field error and does not disable anything: the field, "Unlock" and "Forgot password?" keep their rules ("Use fingerprint" is not shown when the screen appears, because `fingerprintUsable` is false at that moment; it appears once a return to the app finds fingerprint unlock usable again, next row and the re-check bullet below), because a later attempt may still work and Erase must stay reachable (DEC-63) |
| Field | `PasswordField` (section 8.1) labelled "Password" (`password_label`), with show/hide; focused with the keyboard open when the screen appears; `ImeAction.Done` submits |
| Primary button | Filled `Button` "Unlock" (`action_unlock`), full width, enabled while the field is not empty and no backoff runs |
| Secondary | `TextButton` "Use fingerprint" (`action_use_fingerprint`), shown only while `fingerprintUsable` (never in the reminder variant, DEC-74; in the key-store variant only after the re-check found fingerprint unlock usable again, DEC-86); then `TextButton` "Forgot password?" (`gate_forgot`), shown on every password screen except while the resume is a `Maintenance` (then hidden) |

| State (from `NeedsPassword(failures, retryAt, couldNotOpen, storageFull)` or `PasswordEntry(failures, retryAt, checking, checkFailed, storageFull)`) | Shows |
|---|---|
| First attempt | No message |
| After a wrong password | "Wrong password." (`password_wrong`) as the field's error text |
| `storageFull` (architecture.md T63, T64: the attempt could not be counted, so the password was not checked, DEC-75) | "Not enough free storage, so the password was not checked. Free up some space and try again." (`gate_password_storage_full`) as the field's error text, in place of "Wrong password." (a polite live region like every field error); the countdown replaces it while a backoff runs, and it is not shown while busy or while the resume is a `Maintenance`. The next submission clears it. The field stays enabled; "Use fingerprint" and "Forgot password?" stay |
| Backoff running (`retryAt` in the future) | Field and "Unlock" disabled; "Too many attempts. Try again in %1$s." (`password_throttled`) as the field's supporting text, with the remaining time as `m:ss`: `retryAt` minus the current `AppTime` reading, recomputed every second. `retryAt` and `AppTime.elapsedMillis()` share one clock base, which [security.md § 5.3](security.md#53-backoff-dec-62) and [architecture.md § Error model](architecture.md#error-model) fix; the screen never converts between bases. The text is plain supporting text (not error-styled) and not a live region; when the backoff starts, the screen announces it once through `Announcer`. While the backoff runs it replaces "Wrong password." (the field shows one supporting text). "Forgot password?" stays enabled ([security.md § 5.3](security.md#53-backoff-dec-62)) |
| `couldNotOpen` (`NeedsPassword` only, T18) | Above the field, in `error` color: "Your password was accepted, but the database could not be opened. Enter it again to try again." (`gate_could_not_open`) |
| Busy (`Opening(viaPassword)`, or `PasswordEntry.checking` while the database stays open after a return from background) | Field empty and disabled; in place of the button a 24 dp `CircularProgressIndicator` with "Unlocking…" (`gate_unlocking`); "Use fingerprint" and "Forgot password?" disabled. `Opening(viaPassword)` carries no failures or `retryAt`, so it shows neither the wrong-password text nor a countdown |
| `checkFailed` (`PasswordEntry` only, architecture.md T50: the password check itself could not run, for example a Keystore failure without a live biometric slot; nothing was closed. With a live slot the Keystore failure is `KekFailedWithSlot` instead: T60 drops the entry and the fingerprint prompt follows, DEC-86) | Below the field, not error-styled, `liveRegion = Polite`: "The password could not be checked. Try again." (`gate_password_check_failed`); the field stays enabled; "Use fingerprint" and "Forgot password?" stay |
| Resume is a `Maintenance` (`Locked` with a `PasswordEntry` during an operation that is not a fingerprint reset; a running reset shows the progress screen of section 10.6 instead, never this screen) | Field and "Unlock" disabled; the reason line shows the operation text of section 10.6 (`maintenance_*`) in place of the `reason` line; "Use fingerprint" stays while `fingerprintUsable`; "Forgot password?" is hidden (no erase or reset can start while another operation runs; architecture.md T47 also refuses a submission there) |

- Submit copies the text into a `CharArray`, clears the field and dispatches `PasswordSubmitted` (architecture.md T7 from `NeedsPassword`, T47 from `Locked` with a `PasswordEntry`; [security.md § 6.2](security.md#62-fields-and-state)).
- "Use fingerprint" dispatches `UseFingerprintChosen`: from `NeedsPassword` the gate returns to `Locked(Open)` (T51), from a `Locked` password screen to the lock screen over the same resume (T52), and `AppLockController` shows the fingerprint prompt automatically (section 10.4). The button stays enabled while the password backoff runs, because the backoff limits password guesses only; the fingerprint has the system's own lockout.
- In the reminder variant the fingerprint is deliberately not offered (DEC-74): `fingerprintUsable` is false there. "Forgot password?" on it leads to the Forgot password screen, which offers the fingerprint reset whenever `AppLockController.fingerprintUnlockAvailable()` is `Available`, whatever `fingerprintUsable` says (section 10.3).
- After a correct password the 14-day reminder restarts (DEC-74). When the lock is on and the slot is missing or invalidated, the shell then shows the fingerprint set-up offer (section 8.13). After a correct password with the lock on in `PASSWORD` mode on a device that has lost its screen lock, the lock turns itself off and the auto-off notice appears in the shell ([security.md § 7.6](security.md#76-device-credential-fallback-q7), section 2.4).
- Rotation and process death empty the field; the error, the storage line, the backoff and the busy state come back from the gate state (`NeedsPassword(failures, retryAt, couldNotOpen, storageFull)`, `PasswordEntry(failures, retryAt, checking, checkFailed, storageFull)`, `Opening(viaPassword)`), which `SessionGate` fills from the persisted values. The key-store line comes from `reason = KeyStoreFailed` in the gate state, so it survives rotation; after a process death the gate starts again and the `kekBroken` flag behind that reason is gone (in memory only) until the next Keystore failure sets it. The screen reads nothing else (architecture.md § SessionGate, invariant 2).
- Keystore failure with a live biometric slot (DEC-86): a submitted password that fails in the Keystore layer is not a wrong password (no backoff count, no "Wrong password.") and does not lead to the KeyUnavailable screen. The gate goes to the lock screen and the fingerprint prompt (`Locked(Open)` from `Opening(viaPassword)`, T59; the same `Locked` without the entry, T60), also in the reminder variant; a successful fingerprint opens or unlocks the app and the shell shows the kekBroken notice (section 2.4). When the fingerprint cannot be used at that moment, the password screen returns, with the key-store line when no strong biometric is usable and the slot is still live (`KeyStoreFailed`), and "Forgot password?" with Erase stays available. A further submitted password that fails in the Keystore layer again goes to the fingerprint route (T59, T60) and, while no strong biometric is usable, back to this screen; it never counts toward the backoff. Announcement of the line: section 12.3.
- Key-store variant, way back to the fingerprint (DEC-86): the user may make the fingerprint usable again outside the app (the sensor works again, a lockout ends, a fingerprint is enrolled). Whenever the screen is shown again after the app was in the background (process ON_START), `AppLockController` checks the fingerprint route again and the gate state carries the answer (`FingerprintRechecked`, section 10.1). As soon as fingerprint unlock is usable, "Use fingerprint" appears below "Unlock", announced once (section 12.3); it leads to the fingerprint prompt like any "Use fingerprint" (T51, T52), and a successful touch opens or unlocks the app with the kekBroken notice in the shell (section 2.4). If a later return finds it unusable again, the button disappears without an announcement. The key-store line stays as long as the screen is shown. "Forgot password?" then also offers the fingerprint reset, because the Forgot password screen asks `fingerprintUnlockAvailable()` when it opens (section 10.3).
- A correct password on this screen, or on any password screen after a Keystore failure, proves that the key store works again: the gate clears the kekBroken notice (section 2.4) and the reminder applies again from then on (DEC-86). A successful fingerprint reset does the same.
- In `NeedsPassword` the screen composes the maintenance status host (section 8.12): a failed erase returns the gate to `NeedsPassword`, and its "Erase failed" dialog appears here or on the Forgot password screen. Over a `Locked` gate the password screen composes the host in lock mode (section 8.12): it shows only the failure dialogs of a fingerprint reset or an Erase, and every other status waits for the unlock.
- With a before-unlock picture its content sits on the panel over the picture (section 10.1).

### 10.3 Forgot password screen (DEC-63)

- Reached from "Forgot password?" on every variant of the password screen (`NeedsPassword` and `Locked` with a `PasswordEntry`), the reminder variant included (DEC-74), except while the resume is a `Maintenance`, where the link is hidden (section 10.2). The flag that selects it is a `rememberSaveable` of `GateScreen`, outside the per-state branches, so it survives the round trip `NeedsPassword` → `Maintenance(Erase, NeedsPassword)` → `Starting` → `NeedsPassword` of a failed erase (architecture.md T8, T31d) and the user returns to this screen with the failure dialog. It holds no secret. It is cleared when the gate reaches `Opening`, `Ready`, `Corrupt`, `KeyUnavailable`, a `Locked` state without a `PasswordEntry`, or `Maintenance(KeyChange, …)`; `Maintenance(Erase, …)` and `Starting` keep it. A fingerprint reset that has started (T41 from `NeedsPassword`, T12 from `Locked(Ready)`: the `Locked(Maintenance)` of a running reset has no `PasswordEntry`) therefore never returns to this screen: on success the app lands in `Ready` (T55 and T16, or T57), or in `Locked(Ready)` when the app was left while the reset ran (T53, T54) (section 8.15 step 6); on failure the gate returns to the password screen the reset started from (T56, T58), where the failure dialog appears and whose "Forgot password?" leads back here (section 8.15 step 7). Back, or the navigation icon, returns to the password screen.
- The flag is also cleared by events, not only by observed states, because the states that clear it can pass between two frames (DEC-59): the screen closes when `ForgotPasswordViewModel.resetStarted` emits (the cipher was handed to `DbMaintenance`, so the reset has started) and when an Erase from a `Locked` origin is confirmed. An Erase confirmed from `NeedsPassword` keeps the flag, so its failure returns here.
- `TopAppBar`: `ic_arrow_back` "Back", title "Forgot password?" (`forgot_title`).
- The content depends on `AppLockController.fingerprintUnlockAvailable()`, evaluated when the screen opens and again before the fingerprint prompt ([architecture.md § Unlock routes](architecture.md#unlock-routes-q8)). The answer is `ForgotPasswordUiState.fingerprintAvailable` of the activity-scoped `ForgotPasswordViewModel` (section 8.15, DEC-90), reset to `null` and asked again each time the screen opens. While it is `null` the content below the top app bar stays empty (no progress indicator: the call reads settings and the key-state and never prompts), and the variant of the table below appears when the answer arrives; the erase path is therefore always shown once the answer is in, whichever it is. It is independent of `fingerprintUsable`, of `reason` and of the 14-day reminder: a user on the reminder screen has forgotten the password and the fingerprint reset is exactly what DEC-74 and DEC-63 offer there, although the password screen itself does not offer "Use fingerprint" in that variant. The fingerprint reset part is shown only while the gate is `NeedsPassword` or `Locked` with resume `Ready` (the two origins `resetPasswordWithBiometric` accepts, [db-lifecycle.md § Fingerprint password reset](db-lifecycle.md#fingerprint-password-reset)); over `Locked(Corrupt)` no reset is offered, because the database cannot be checked or exported there, and the screen shows the "Not available" variant whatever the answer (Erase stays available); a `Locked` whose resume is a `Maintenance` never reaches this screen. The fingerprint reset comes first whenever it is available; when the answer is `Unknown` (the key of the slot could not be looked up, DEC-77) the reset may work again later, so the screen says so instead of calling the password unrecoverable; the erase path is always available (DEC-63):

| Element | Fingerprint unlock available (`Available`) | Could not be checked (`Unknown`) | Not available (`Unavailable`, or over `Locked(Corrupt)`) |
|---|---|---|---|
| Body | "You can set a new startup password with your fingerprint. Your notes stay as they are." (`forgot_body_fingerprint`) | "Your fingerprint could not be checked right now, so it cannot set a new password at the moment. Try again later.\n\nIf you cannot wait, you can erase all data and start over. Afterwards you can restore a backup from Settings; an encrypted backup needs the password it was made with." (`forgot_body_fingerprint_unknown`) | "The password cannot be recovered or reset, and without it the data in this app cannot be opened.\n\nYou can erase all data and start over. Afterwards you can restore a backup from Settings; an encrypted backup needs the password it was made with." (`forgot_body`, §8) |
| First action | Filled `Button` "Set a new password with your fingerprint" (`action_reset_with_fingerprint`, verbatim DEC-63), full width: opens the dialog of section 8.15 | none | none |
| Erase part | A heading "Or start over" (`forgot_erase_heading`, `titleMedium`, `heading()` semantics), the text "If you cannot use your fingerprint, erase all data and start over. Afterwards you can restore a backup from Settings; an encrypted backup needs the password it was made with." (`forgot_erase_body`), then an `OutlinedButton` with `error` content color "Erase all data and start over" (`action_erase_start_over`) | A filled `Button` in `error` colors "Erase all data and start over" (`action_erase_start_over`) | A filled `Button` in `error` colors "Erase all data and start over" (`action_erase_start_over`) |

- "Erase all data and start over" opens the typed confirmation of section 8.10, whose confirm button calls `DbMaintenance.erase(origin)` with `NeedsPassword` in `NeedsPassword`, `Ready` in `Locked(Ready)` and `Corrupt` in `Locked(Corrupt)` (Room is closed first when it is open). No password or biometric is asked (security.md § 5.4). Both actions stay enabled while the password backoff runs; both are disabled while `ForgotPasswordUiState.busy` is true (a reset is being prepared, section 8.15).
- The fingerprint reset asks for the fingerprint only, never for the old password (DEC-61, DEC-63). If the slot becomes unusable while the screen is shown (for example the prompt returned `Ok(null)` or the reset failed because the slot was invalidated), the ViewModel asks `fingerprintUnlockAvailable()` again, the answer is `Unavailable` (or `Unknown`), and the screen switches to that variant. The gate states carry no flag for this; the ViewModel asks the controller.
- In `NeedsPassword` the screen composes the maintenance status host (section 8.12), which shows a failed erase and a failed fingerprint reset. Over a `Locked` gate it composes the host in lock mode (section 8.12), which shows the same two kinds of failure dialog and nothing else.
- While the erase runs: from `NeedsPassword` the app shows the maintenance screen "Erasing all data…" (section 10.6). From `Locked(Ready)` or `Locked(Corrupt)` the gate is a fresh `Locked(Maintenance(Erase, …))` (architecture.md T12): the lock screen of section 10.4 with the prompt without a key (section 8.11), and after an unlock the same maintenance screen; an Erase never shows the shell (section 10.6). Afterwards the app lands in the first-run state: an empty, unencrypted database on the All tab, with Restore available in Settings.
- While a fingerprint reset runs, from either origin, the app shows the maintenance screen "Updating encryption…" (section 10.6) and continues as section 8.15 steps 5 to 7 describe. From `Locked(Ready)` the gate is `Locked(Maintenance(KeyChange, Ready, resetFrom))` meanwhile (architecture.md T12), which renders that same progress screen: no lock screen, no password screen and no prompt, because the reset counts as the unlock (DEC-63; `lockScreenOf` = `Other`, T10 and T46 do not apply).
- With a before-unlock picture the Scaffold is transparent, the top bar stays opaque, and the content sits on the panel (section 10.1) with 16 dp inner padding; without it the Scaffold keeps `background`. The content goes through one `PanelSurface` call either way (section 10.1), so a focused button keeps its focus when the picture arrives or goes.

### 10.4 Lock screen

Shown in `Locked` with `password == null`, whatever the `resume` state (DEC-65, DEC-66), with one exception: a `Locked` whose resume is a running fingerprint reset (`Resume.Maintenance(m)` with `m.resetFrom != null`, architecture.md T12) shows the maintenance screen "Updating encryption…" of section 10.6 and never prompts, because the reset counts as the unlock (DEC-63; `lockScreenOf` = `Other`). A `Locked` with a `PasswordEntry` shows the password screen of section 10.2 instead.

| Element | Content |
|---|---|
| Logo | The app logo at 96 dp (the only exception to the 72 dp of section 10.1) |
| Title | "Doro Organizer" (`app_name`) |
| Body | "Doro Organizer is locked." (`gate_locked_body`) |
| Primary button | Filled `Button` "Unlock" (`action_unlock`): asks `AppLockController` to prompt now |
| Secondary | `TextButton` "Use password" (`action_use_password`), shown only while `AppLockController.lockRoute` is `Slot` (the screen collects the flow): never in `PLAIN` or `DEVICE` mode and never over `Locked(KeyUnavailable)` or over a `Locked(Maintenance)` of an Erase or of a `KeyUnavailable` origin, whose route is `Biometric` (over `Locked(Corrupt)` in `PASSWORD` mode the route can be `Slot`, so the button can appear there). It calls `AppLockController.usePassword()`, which raises `PasswordRequired` with reason `None` and `fingerprintUsable = true`: the password screen (section 10.2) replaces the lock screen without a prompt (`NeedsPassword` over `Locked(Open)`, T45; a `PasswordEntry` over `Locked(Ready)`, `Locked(Corrupt)` or a `Locked(Maintenance)` that is neither an Erase nor from `KeyUnavailable`, T46) |
| Error text | Below the buttons, in `error` color with `liveRegion = Polite`, for the codes that [security.md § 7.4](security.md#74-unlock-route-and-error-mapping) shows: the system's `errString` (already localized by the system); for `LockError.SLOT_FAILED` (a fingerprint that the slot could not use, architecture.md T44) "Fingerprint unlock did not work. Try again or use your password." (`gate_slot_failed`, test tag `gate_slot_failed_text`); for `LockError.KEY_STATE_UNREADABLE` (the key-state could not be read at prompt time, so no prompt ran; DEC-96) "The app's key file could not be read. Tap "Unlock" to try again." (`gate_key_state_unreadable`, test tag `gate_key_state_unreadable_text`) |

- The automatic prompt on entering `Locked` and on returning to the foreground is started by `AppLockController` from the activity's `ON_RESUME`, never from composition (security.md § 7.3). The screen only offers "Unlock" for a manual retry. After a `SLOT_FAILED` or `KEY_STATE_UNREADABLE` error no prompt starts on its own until the user taps "Unlock" or the app next returns to the foreground.
- Over `Locked(KeyUnavailable)`, over a `Locked(Maintenance)` whose origin is `KeyUnavailable` and over an Erase in progress (`Locked(Maintenance)` with an Erase), the lock screen is `PromptWithoutKey` (architecture.md `lockScreenOf`) and the prompt is the strong prompt without a `CryptoObject`, with the phone's screen lock as the fallback, in every mode, also in `PASSWORD` mode (DEC-65, DEC-86; [security.md § 7.4](security.md#74-unlock-route-and-error-mapping)): no data is readable there, and the key state may already be gone. "Use password" is not shown.
- In `PASSWORD` mode the lock screen also appears at cold start, before the database opens: the fingerprint unwraps the database key through the biometric slot, and a successful prompt goes on to `Opening` (DEC-60, DEC-65). The prompt's negative button "Use password" (section 8.11) does what the screen's "Use password" button does.
- In `PASSWORD` mode, when the fingerprint cannot be used at prompt time (the cases that start the device-credential fallback in `PLAIN` and `DEVICE` mode, a slot found invalidated or missing, or the 14-day reminder due), `AppLockController` raises `PasswordRequired` at once and the password screen replaces the lock screen ([architecture.md § AppLockController and BiometricGateway](architecture.md#applockcontroller-and-biometricgateway), [security.md § 7.4](security.md#74-unlock-route-and-error-mapping)), with the `FingerprintChanged` reason line when the slot was invalidated and the `Reminder` line when the reminder is due. The device credential is never offered in `PASSWORD` mode (DEC-65), except on the `PromptWithoutKey` lock screens of the previous bullet, where no data is readable (DEC-86, security.md § 7.5).
- In `PASSWORD` mode the lock screen also follows a password unlock that failed in the Keystore layer while the biometric slot was live (DEC-86; architecture.md T59 at cold start, T60 over an open database): the automatic prompt asks for the fingerprint through the slot, also when the 14-day reminder is due, because `AppLockController` ignores the reminder while the failure is on record (until a successful password unlock or fingerprint reset clears it, or the process ends, DEC-86). If the fingerprint cannot be used at that moment, the password screen returns: with the key-store line of section 10.2 (`reason = KeyStoreFailed`) when no strong biometric is usable while the slot is still live, with the `FingerprintChanged` line when the slot was found invalidated.
- The biometric prompt, the device-credential prompt and the API 28–29 confirm-credential screen are system UI with the titles of section 8.11.
- With a before-unlock picture its content sits on the panel over the picture (section 10.1).

### 10.5 Opening

| `Opening` variant | Screen |
|---|---|
| Plain, without error (also `viaSlot`, and `viaReset` after a fingerprint reset from `NeedsPassword`, architecture.md T55) | Blank `surface`; after 500 ms a centered `CircularProgressIndicator` with content description "Loading" (`a11y_loading`) |
| `viaPassword` | The password screen, busy (section 10.2) |
| `transientError` | Open error screen: `ic_error` in `error` color, title "The database could not be opened" (`gate_open_error_title`), body "Something prevented opening your data, for example full storage, or the app was replaced by an older version. Your data was not changed. Free up space or install the latest version, then try again." (`gate_open_error_body`; an app downgrade, `user_version` above the app's, lands here too, [db-lifecycle.md § Failure classification](db-lifecycle.md#failure-classification)), filled `Button` "Try again" (`action_try_again`), which dispatches `Retry` (architecture.md T20) |

The plain opening moment shows the before-unlock picture only right after a lock or password screen, with its delayed progress indicator on a centered 96 dp panel after 500 ms (the panel appears with the indicator: `OpeningScreen` passes it as `DelayedProgress`'s `container`, section 3.6); the open error (`transientError`) never shows it.

### 10.6 Maintenance overlay and screen

| `Maintenance` origin | Rendering |
|---|---|
| `Ready`, any operation except an Erase | The shell stays composed and the overlay covers the whole window (architecture.md § Rendering) |
| `Ready` with an Erase (started from the Forgot password screen over `Locked(Ready)`, section 10.3) | The standalone screen; the shell is not composed during an Erase, whatever its origin |
| `Corrupt` (Restore, Start fresh, or an Erase started from the Forgot password screen over `Locked(Corrupt)`), `KeyUnavailable` (Restore, Start fresh), `NeedsPassword` (an Erase, or the fingerprint password reset of section 8.15, started from the Forgot password screen) | The same content as a standalone screen |
| `Locked(Maintenance(KeyChange, Ready, resetFrom))`: the fingerprint password reset started from the password screen of `Locked(Ready)` (architecture.md T12) | The same content as a standalone screen ("Updating encryption…"), although the gate is `Locked`: the reset counts as the unlock (DEC-63), so there is no lock screen, no "Unlock", "Use password" or "Forgot password?", no maintenance status host and no prompt (`lockScreenOf` = `Other`) |

- An operation that starts while the gate is `Locked` (an Erase from a `Locked` password screen, T12), or that is overtaken by a lock (T32), runs behind `Locked(Maintenance(…))`: the gate shows the lock screen of section 10.4, or the password screen with its field disabled and the operation text in place of the reason line (section 10.2), never this overlay or screen; after an unlock (T10) the table above applies. The exception is a running fingerprint reset (last row of the table): it shows the standalone screen from its start to its end, also after a return from background, which only records the lock (`lockPending`, T53 from `NeedsPassword`, T54 from `Locked(Ready)`). It ends in `Ready` (T55 and T16, T57), in `Locked(Ready)` when the lock was recorded, or back on the password screen it started from (T56, T58); outcomes that leave no open database bring a fresh lock or a restart (T14b–T14d, T15, T30).

- The overlay is opaque (`surface` color), so no note is visible while an operation runs, also when the app is backgrounded during it ([security.md § 7.7](security.md#77-re-lock-rules)). It consumes all pointer input and Back (`BackHandler(enabled = true)`), and it has no cancel button: operations finish or roll back (DEC-87).
- Blocking pointer input is not enough: the shell stays composed under the overlay, and accessibility services and a hardware keyboard bypass pointer input, so TalkBack or Switch Access could still read note text and start a write while `DatabaseHolder` is in exclusive mode (`DatabaseUnavailable` errors under the overlay). While the gate is `Maintenance` with origin `Ready` and the operation is not an Erase, `DoroRoot` therefore applies `Modifier.clearAndSetSemantics {}` and `Modifier.focusProperties { canFocus = false }` to the container of `MainContent()` (a modifier on a container that is always present, never a wrapper that appears and disappears, so the single call site of [architecture.md § Rendering](architecture.md#rendering) keeps all state). The overlay root is `Modifier.fillMaxSize().focusRequester(r).focusable().onPreviewKeyEvent { true }` with `LaunchedEffect(Unit) { r.requestFocus() }`, and it sets `paneTitle` to the operation text. Verify at setup: that `focusProperties` on a container removes keyboard focus from every descendant in the pinned Compose, with TalkBack and a hardware keyboard (testing.md M-07).
- Content, centered: an indeterminate `CircularProgressIndicator` (or a determinate `LinearProgressIndicator` when `DbMaintenance.status` reports a fraction), the operation text in `titleMedium` with `liveRegion = Polite`, and "Keep the app open until this finishes." (`maintenance_keep_open`).

| Operation | Text |
|---|---|
| `Backup` (both paths) | "Creating backup…" (`maintenance_backup`) |
| `Restore` | "Restoring backup…" (`maintenance_restore`) |
| `KeyChange` | "Updating encryption…" (`maintenance_key_change`) |
| `StartFresh` | "Starting fresh…" (`maintenance_start_fresh`) |
| `Erase` | "Erasing all data…" (`maintenance_erase`) |

- Contract with [db-lifecycle.md](db-lifecycle.md): `MaintenanceStarted` is raised only after the user has answered every dialog of the operation (password, confirmation). A restore's staging, validation, password and confirmation phases run while the gate keeps its state, under the dialogs of section 8.7; only the swap runs under this overlay.

### 10.7 Corrupt and KeyUnavailable screens

| Element | `Corrupt` (DEC-85) | `KeyUnavailable` (DEC-86) |
|---|---|---|
| Icon | `ic_error`, `error` color | `ic_key_off`, `error` color |
| Title | "The database is damaged" (`gate_corrupt_title`) | "The database cannot be unlocked" (`gate_key_title`) |
| Body | "Doro Organizer cannot read its database. The file is kept until you choose what to do: restore a backup, or start fresh with an empty database." (`gate_corrupt_body`) | "The key that protects your data could not be read from this device's secure storage. This can happen after a system update or a security reset. Without the key the data cannot be opened. Restore a backup, or start fresh with an empty database." (`gate_key_body`) |
| Primary | Filled `Button` "Restore from backup" (`restore_from_backup`) | same |
| Secondary | `OutlinedButton` "Start fresh" (`action_start_fresh`), `error` content color | same |

- These screens appear only after the authentication the gate requires: the biometric lock when it is on (architecture.md T5, T13, and T17 and T23 with `lockPending`; T34 locks them again after a return from the background), and in `PASSWORD` mode the startup password or, with the lock on, the fingerprint through the biometric slot (DEC-65). The exception is `KeyUnavailable` reached at startup because the key state cannot be read (T5, T6): no password can be checked there, so only the biometric lock with the device-credential fallback guards it, in every mode (DEC-86; section 10.4) (DEC-85; [db-lifecycle.md § The two screens](db-lifecycle.md#the-two-screens)).
- In `PASSWORD` mode with the lock on and a live biometric slot, a password unlock that fails in the Keystore layer never leads to the `KeyUnavailable` screen: the gate falls back to the fingerprint route (DEC-86, architecture.md T59, T60; sections 10.2, 10.4). Only without a live slot does a cold-start Keystore failure reach it (T23).
- Both screens compose the maintenance status host (section 8.12), so restore dialogs and failure dialogs appear over them; the screen stays in place until the user confirms ([db-lifecycle.md § Corruption and KeyUnavailable recovery](db-lifecycle.md#corruption-and-keyunavailable-recovery)).
- "Restore from backup" (test tag `recovery_restore`) runs the restore of section 9.2 from this screen: the same picker (the screen consumes the `Restore` result of `ExternalActivities`), `DbMaintenance.restore(uri, origin)` with the screen's own state (`Corrupt` or `KeyUnavailable`) and the dialogs of section 8.7 (from Corrupt in `PASSWORD` mode including the key question: the fingerprint through the biometric slot first, then the startup password question when the fingerprint does not provide the key, DEC-84), then the maintenance screen, then a fresh start of the gate. The file is never deleted unless the user confirms a restore or "Start fresh" (DEC-85, DEC-86). A picker that cannot be launched (`ExternalActivities.failures` emits `Restore`) shows the restore error dialog of section 8.7 with `restore_error_file_access` and `restore_error_unchanged`, opened by a `rememberSaveable` flag of the screen, since gate screens have no snackbar (DEC-101).
- "Start fresh" opens the confirmation of section 8.9, whose confirm button calls `DbMaintenance.startFresh(origin)` with the screen's own state (`Corrupt` or `KeyUnavailable`); the maintenance screen then shows "Starting fresh…".
- Start-fresh notice: on `Finished(StartFresh, Ok(StartedFresh))`, once the app is back in `Ready`, the shell's maintenance status host shows once: title "Started fresh" (`start_fresh_done_title`), body "You are starting with an empty database. Database encryption is off; you can turn it on in Settings." (`start_fresh_done_body`), button "OK", which calls `acknowledge()` (DEC-85). The wording is true whatever the previous mode was. The notice lives in memory: a process death right after Start fresh loses it, while Settings shows encryption off anyway.

### 10.8 Starting

- At activity creation the system splash screen stays up until the window policy is applied, the gate has left `Starting` and, once the stored theme is known, a composition in that theme has been applied (`splashHeld`, [architecture.md § MainActivity startup order](architecture.md#mainactivity-startup-order), DEC-117 (4)). The splash shows the app logo on the theme background (section 13.6): on API 31+ in the theme chosen before this start (from the next start after a choice), on API 28–30 always in Default's colors.
- If `Starting` is shown after the splash has gone (a restart after a recovery operation), the screen is a blank `surface` without progress or text.

## 11. Strings

Every user-visible text of the app. Rules (DEC-55):
- All texts live in `res/values/strings.xml` (strings and `<plurals>`); English only in v1. Composables never contain literal text, and counts always use plurals (`pluralStringResource`). Separators that appear between user data (", ", " · ", " – ") are resources too, so a later translation is resource-only.
- "Source" says where a text is fixed: "verbatim §n" or "verbatim DEC-nn" texts must stay exactly as written (testing.md I-34 asserts them as literals; the two outline formats of section 11.6 are pinned on the JVM by testing.md I-84); "DEC-nn" texts implement a decision whose exact wording is set here; "design" texts are this document's choice. Tests copy literals from this table (testing.md § 1).
- XML escaping: write `\'` for an apostrophe and `\"` for a double quote; "…" is the single character U+2026, "–" is U+2013, "·" is U+00B7.
- In plurals, the `one` item also uses `%d` (or `%1$d`), never a hard-coded "1". The one exception is `impact_none_orphaned` and `impact_all_orphaned` (section 11.8), whose `one` items say "That note": they carry `tools:ignore="ImpliedQuantity"`, and a translation may use its `one` form only where the number is exactly 1.
- A text that starts or ends with a space is wrapped in double quotes in XML so the space is kept, for example `<string name="names_separator">", "</string>`.
- Texts provided by libraries or the system (M3 date picker labels, the system biometric prompt's own texts and `errString`) are not repeated here.

### 11.1 App, navigation and shared actions

| Key | Text | Used in | Source |
|---|---|---|---|
| `app_name` | Doro Organizer | Launcher label, lock screen title | spec title |
| `tab_all` | All | Navigation item | verbatim DEC-50 (Q10) |
| `tab_people` | People | Navigation item; Individual title; batch picker tab | verbatim DEC-50 (Q10) |
| `tab_projects` | Projects | Navigation item; Project title; batch picker tab | verbatim DEC-50 (Q10) |
| `tab_calendar` | Calendar | Navigation item; Date title | verbatim DEC-50 (Q10) |
| `tab_orphans` | Orphans | Navigation item; Orphan title | verbatim DEC-50 (Q10) |
| `tab_with_count` (plurals, on the count) | one: %1$s (%2$d) · other: %1$s (%2$d) | Batch picker tab with chosen entities | design |
| `title_all` | All notes | All title | design |
| `fab_create_note` | Create new note | Create button content description | verbatim §4 |
| `action_search` | Search | App bar action | DEC-51 |
| `action_settings` | Settings | App bar action | DEC-51 |
| `action_back` | Back | Navigation icons | design |
| `action_close` | Close | Open-source notices | design |
| `action_more` | More options | Overflow buttons | design |
| `action_cancel` | Cancel | Dialogs, pickers, biometric prompts | design |
| `action_ok` | OK | Dialogs, date pickers | design |
| `action_done` | Done | Pickers, sheets | design |
| `action_delete` | Delete | Selection menu, delete dialogs | design |
| `action_continue` | Continue | Restore password dialogs; password-first dialog (section 8.16) | design |
| `a11y_loading` | Loading | Progress indicators | design |
| `names_separator` | `, ` | Joining names; joining accessibility description parts | design |

### 11.2 Lists and rows

| Key | Text | Used in | Source |
|---|---|---|---|
| `no_data` | (No data) | Empty lists and pickers; blank-note row title | verbatim §5 |
| `action_clear_filters` | Clear filters | Empty state with active filters | design |
| `label_orphaned` | Orphaned | Row indicator | verbatim §6 |
| `label_overdue` | Overdue | Row and editor indicator | verbatim §4 |
| `a11y_mark_done` | Mark note as done | Checkbox content description while unchecked; row custom action | verbatim §4 |
| `a11y_mark_not_done` | Mark note as not done | Checkbox content description while checked; row custom action | verbatim §4 |
| `state_done` | Done | State description of a checked note | DEC-55 |
| `state_not_done` | Not done | State description of an unchecked note | DEC-55 |
| `state_selected` | Selected | Row state in selection mode | design |
| `state_not_selected` | Not selected | Row state in selection mode | design |
| `announce_marked_done` | Marked as done | Announcement after checking | DEC-54 |
| `announce_marked_not_done` | Marked as not done | Announcement after unchecking | DEC-54 |
| `a11y_open_note` | Open note | Row click label | design |
| `a11y_select_note` | Select note | Long-click label of an unselected row; click label of an unselected row in selection mode | DEC-36 |
| `a11y_deselect_note` | Deselect note | Click and long-click label of a selected row in selection mode | design |
| `a11y_row_people` | People: %1$s | Row accessibility text | design |
| `a11y_row_projects` | Projects: %1$s | Row accessibility text | design |

### 11.3 Search and filters

| Key | Text | Used in | Source |
|---|---|---|---|
| `search_hint` | Search notes | Search bar placeholder | design |
| `action_close_search` | Close search | Search bar navigation icon | design |
| `action_clear_search` | Clear search text | Search bar and picker clear buttons | design |
| `filter_person` | Person | Person chip, not set | §2 |
| `filter_project` | Project | Project chip, not set | §2 |
| `filter_date` | Date | Date chip, not set | §2 |
| `filter_date_undated` | Undated | Date chip; date filter sheet | verbatim §1 |
| `filter_any` | Any | Filter accessibility value; open range end | design |
| `date_range_both` | %1$s – %2$s | Date chip; Calendar range header | design |
| `date_range_from` | From %1$s | Date chip, open end | design |
| `date_range_until` | Until %1$s | Date chip, open start | design |
| `a11y_filter_person` | Person filter: %1$s | Person chip content description | design |
| `a11y_filter_project` | Project filter: %1$s | Project chip content description | design |
| `a11y_filter_date` | Date filter: %1$s | Date chip content description | design |
| `a11y_change_filter` | Change filter | Chip click label | design |
| `date_filter_title` | Filter by date | Date filter sheet | design |
| `date_filter_any` | Any date | Date filter sheet | DEC-28 |
| `date_filter_range` | Date range | Date filter sheet | DEC-28 |
| `date_filter_from` | From | Date filter sheet | design |
| `date_filter_until` | Until | Date filter sheet | design |
| `action_clear_from` | Clear start date | Date filter sheet | design |
| `action_clear_until` | Clear end date | Date filter sheet | design |

### 11.4 Perspectives and calendar

| Key | Text | Used in | Source |
|---|---|---|---|
| `a11y_change_person` | Change person | Individual title button | DEC-52 |
| `a11y_change_project` | Change project | Project title button | DEC-52 |
| `menu_rename_entity` | Rename… | Individual and Project overflow menu (section 4.2) | DEC-113 |
| `menu_delete_entity` | Delete… | Individual and Project overflow menu | DEC-113 |
| `dialog_rename_person_title` | Rename person | Rename dialog title (section 8.17) | DEC-113 |
| `dialog_rename_project_title` | Rename project | Rename dialog title | DEC-113 |
| `rename_name_label` | Name | Rename field label | DEC-113 |
| `action_rename` | Rename | Rename dialog confirm button | DEC-113 |
| `person_renamed` | Person renamed | Snackbar after a person was renamed | DEC-113 |
| `project_renamed` | Project renamed | Snackbar after a project was renamed | DEC-113 |
| `action_today` | Today | MonthGrid header | design |
| `label_today` | Today | Calendar selection header | design |
| `a11y_previous_month` | Previous month | MonthGrid arrow | design |
| `a11y_next_month` | Next month | MonthGrid arrow | design |
| `action_select_range` | Select range | Calendar selection header | DEC-53 |
| `action_clear_range` | Clear range | Calendar selection header | design |
| `a11y_day_click` | Show notes for this day | Day cell click label | design |
| `a11y_day_today` | today | Day cell description part | design |
| `a11y_day_has_notes` | has notes | Day cell description part | design |
| `a11y_day_range_start` | start of range | Day cell description part | design |
| `a11y_day_range_end` | end of range | Day cell description part | design |
| `a11y_day_in_range` | in range | Day cell description part | design |
| `primary_not_remembered` | Not enough free storage to remember this choice for next time. | Individual and Project: error-styled snackbar when the chosen person or project could not be saved, whose notes open anyway, or when "All people" / "All projects" could not be saved, whose picker body shows anyway (section 4.2) | DEC-99, DEC-112 |

### 11.5 Selection mode and batch actions

| Key | Text | Used in | Source |
|---|---|---|---|
| `selected_count` (plurals) | one: %d selected · other: %d selected | Contextual bar title | DEC-36 |
| `action_exit_selection` | Exit selection | Contextual bar navigation icon | design |
| `action_select_all` | Select all | Contextual bar | §7 |
| `action_associate` | Associate | Contextual bar; batch picker confirm | §7 |
| `action_set_date` | Set date… | Contextual bar menu | §7 |
| `dialog_set_date_title` | Set date | Batch date picker title | design |
| `action_remove_date` | Remove date | Batch date picker; remove-date confirmation (section 8.18); editor date field | DEC-36 |
| `dialog_remove_date_title` (plurals) | one: Remove the date from %d note? · other: Remove the date from %d notes? | Remove-date confirmation (section 8.18) | DEC-36 |
| `batch_associated` (plurals) | one: %d note associated · other: %d notes associated | Snackbar | DEC-36 |
| `batch_date_set` (plurals) | one: Date set on %d note · other: Date set on %d notes | Snackbar | DEC-36 |
| `batch_date_removed` (plurals) | one: Date removed from %d note · other: Date removed from %d notes | Snackbar | DEC-36 |
| `batch_deleted` (plurals) | one: %d note deleted · other: %d notes deleted | Snackbar after batch delete and editor delete | DEC-36 |
| `dialog_batch_delete_title` (plurals) | one: Delete %d note? · other: Delete %d notes? | Batch delete dialog | DEC-35 |
| `dialog_irreversible` | This cannot be undone. | Delete dialogs, impact dialog, remove-date confirmation | DEC-35 |

### 11.6 Editor

| Key | Text | Used in | Source |
|---|---|---|---|
| `editor_title_new` | New note | Editor title | design |
| `editor_title_edit` | Edit note | Editor title | design |
| `action_save` | Save | Editor action | DEC-37 |
| `content_hint` | Title / content | Content field placeholder | verbatim DEC-39 |
| `a11y_associate` | Associate persons and projects | Association area content description | verbatim §4 |
| `assoc_people` | People | Association group label; unlink sheet section | design |
| `assoc_projects` | Projects | Association group label; unlink sheet section | design |
| `action_add_person` | Add person | Association chip | design |
| `action_add_project` | Add project | Association chip | design |
| `a11y_remove_link` | Remove %1$s | Link chip content description | design |
| `a11y_set_date` | Set or change date | Date field content description | verbatim §4 |
| `date_none` | No date | Date field without a date | design |
| `editor_done_label` | Done | Label next to the editor checkbox | design |
| `menu_unlink` | Unlink person or project… | Overflow menu | §3 |
| `menu_delete_person` | Delete person… | Overflow menu | DEC-34 |
| `menu_delete_project` | Delete project… | Overflow menu | DEC-34 |
| `menu_delete_note` | Delete note | Overflow menu | DEC-35 |
| `unlink_title` | Unlink person or project | Unlink sheet title | §3 |
| `action_unlink` | Unlink | Unlink sheet rows | §3 |
| `a11y_unlink_entity` | Unlink %1$s | Unlink button content description | design |
| `unlink_now_orphan` | This note has no person or project left and will move to Orphans. | Unlink sheet | §3 |
| `dialog_delete_note_title` | Delete this note? | Delete note dialog | DEC-35 |
| `person_deleted` | Person deleted | Snackbar after a person delete | design |
| `project_deleted` | Project deleted | Snackbar after a project delete | design |
| `note_gone` | This note no longer exists. | Snackbar when the editor closes on a vanished note | design |
| `content_truncated` | Notes are limited to 200,000 characters. The text was cut at that limit. | Snackbar on truncation at the character limit | DEC-24 |
| `content_lines_truncated` | Notes are limited to 100,000 lines. The text was cut at that limit. | Snackbar on truncation at the line limit | DEC-24, Q14 |
| `editor_save_failed` | The note could not be saved. %1$s | Snackbar when a save on leave fails; argument: the `AppError` text | design |
| `menu_use_template` | Use template… | Editor ⋮ menu, new notes (section 6.2) | DEC-120 |
| `template_dialog_title` | Choose a template | Template dialog title (section 8.21) | DEC-120 |
| `template_title_line` | "%1$s – " (quoted for the edge space; U+2013) | Line 1 of a template's outline | verbatim DEC-120 (2)(c) |
| `template_label_line` | "%1$s: " (quoted for the edge space) | Each label line of an outline | DEC-120 |
| `template_name_one_on_one` | 1:1 | Template dialog option; outline line 1 | verbatim DEC-120 (2)(a) |
| `template_name_meeting` | Meeting | as above | verbatim DEC-120 (2)(a) |
| `template_name_interview` | Interview | as above | verbatim DEC-120 (2)(a) |
| `template_name_analysis` | Analysis | as above | verbatim DEC-120 (2)(a) |
| `template_name_decision` | Decision | as above | verbatim DEC-120 (2)(a) |
| `template_name_risk` | Risk | as above | verbatim DEC-120 (2)(a) |
| `template_label_agreed` | Agreed | Template dialog labels; outline lines | verbatim DEC-120 (2)(a) |
| `template_label_follow_up` | Follow-up | as above | verbatim DEC-120 (2)(a) |
| `template_label_topics` | Topics | as above | verbatim DEC-120 (2)(a) |
| `template_label_outcomes` | Outcomes | as above | verbatim DEC-120 (2)(a) |
| `template_label_actions` | Actions | as above (Meeting and Interview) | verbatim DEC-120 (2)(a) |
| `template_label_purpose` | Purpose | as above | verbatim DEC-120 (2)(a) |
| `template_label_key_points` | Key points | as above | verbatim DEC-120 (2)(a) |
| `template_label_questions` | Questions | as above | verbatim DEC-120 (2)(a) |
| `template_label_recommendation` | Recommendation | as above | verbatim DEC-120 (2)(a) |
| `template_label_summary` | Summary | as above | verbatim DEC-120 (2)(a) |
| `template_label_evidence` | Evidence | as above | verbatim DEC-120 (2)(a) |
| `template_label_decided` | Decided | as above | verbatim DEC-120 (2)(a) |
| `template_label_context` | Context | as above | verbatim DEC-120 (2)(a) |
| `template_label_options` | Options | as above | verbatim DEC-120 (2)(a) |
| `template_label_mitigation` | Mitigation | as above | verbatim DEC-120 (2)(a) |
| `template_label_impact` | Impact | as above | verbatim DEC-120 (2)(a) |
| `template_label_likelihood` | Likelihood | as above | verbatim DEC-120 (2)(a) |

### 11.7 EntityPicker

| Key | Text | Used in | Source |
|---|---|---|---|
| `picker_title_add_people` | Add people | `EditorLinks` for persons | design |
| `picker_title_add_projects` | Add projects | `EditorLinks` for projects | design |
| `picker_title_associate` | Associate | `BatchAssociate` | §7 |
| `picker_title_choose_person` | Choose a person | `PerspectivePrimary` for persons | §8 |
| `picker_title_choose_project` | Choose a project | `PerspectivePrimary` for projects | §8 |
| `picker_title_filter_person` | Filter by person | `SecondaryFilter` for persons | design |
| `picker_title_filter_project` | Filter by project | `SecondaryFilter` for projects | design |
| `picker_title_delete_person` | Delete person | `DeleteEntity` for persons | DEC-34 |
| `picker_title_delete_project` | Delete project | `DeleteEntity` for projects | DEC-34 |
| `picker_search_people` | Search people | Picker search placeholder | design |
| `picker_search_projects` | Search projects | Picker search placeholder | design |
| `picker_any_person` | Any person | `SecondaryFilter` first row | DEC-28 |
| `picker_any_project` | Any project | `SecondaryFilter` first row | DEC-28 |
| `picker_all_people` | All people | `PerspectivePrimary` first row (Individual) | DEC-112 |
| `picker_all_projects` | All projects | `PerspectivePrimary` first row (Project) | DEC-112 |
| `picker_create` | Create "%1$s" | Create row without an exact match | DEC-32 |
| `picker_create_another` | Create another "%1$s" | Create row with a case-insensitive exact match | verbatim DEC-32 |
| `picker_entity_meta` (plurals, on the count) | one: %1$d note · added %2$s · other: %1$d notes · added %2$s | Entity row supporting text | verbatim DEC-32 pattern "N notes · added <date>" |
| `picker_entity_new` | New | Supporting text of an entity created in this visit | design |
| `picker_section_co_people` | People on this project's notes | `SecondaryFilter` header (Project perspective); `BatchAssociate` People tab header in Project (DEC-111) | design |
| `picker_section_note_project` | People on this note's project | `EditorLinks` header, Add person with a `projectCount` of 1 (stored projects and those created in this edit, DEC-111 (4)) | design |
| `picker_section_note_projects` | People on this note's projects | `EditorLinks` header, Add person with a `projectCount` above 1 (stored projects and those created in this edit, DEC-111 (4)) | design |
| `picker_section_co_projects` | Projects on this person's notes | `SecondaryFilter` header (Individual perspective) | design |
| `picker_section_other_people` | Other people | `SecondaryFilter`, `DeleteEntity`, `EditorLinks` and `BatchAssociate` header | design |
| `picker_section_other_projects` | Other projects | `SecondaryFilter` and `DeleteEntity` header | design |
| `picker_section_linked` | Linked to this note | `DeleteEntity` header | DEC-34 |
| `picker_create_hint_person` | Type a name to create a person. | Empty picker with a create row | design |
| `picker_create_hint_project` | Type a name to create a project. | Empty picker with a create row | design |
| `picker_empty_people_hint` | People are created in a note: tap + and use Add person. | Empty picker without a create row (not `DeleteEntity`, section 7.8); People body | §3 |
| `picker_empty_projects_hint` | Projects are created in a note: tap + and use Add project. | Empty picker without a create row (not `DeleteEntity`, section 7.8); Projects body | §3 |
| `a11y_choose` | Choose | `DeleteEntity` row click label | design |

In `picker_entity_meta` the separator " · " is part of the resource; `%2$s` is the creation date in `FormatStyle.MEDIUM`. In XML, the plural items are `%1$d note · added %2$s` and `%1$d notes · added %2$s`.

### 11.8 Delete person or project

| Key | Text | Used in | Source |
|---|---|---|---|
| `dialog_delete_person_title` | Delete person "%1$s"? | Impact dialog title | DEC-34 |
| `dialog_delete_project_title` | Delete project "%1$s"? | Impact dialog title | DEC-34 |
| `impact_person_not_linked` | This person is not linked to any note. | Impact sentence A, N = 0 | DEC-34 |
| `impact_project_not_linked` | This project is not linked to any note. | Impact sentence A, N = 0 | DEC-34 |
| `impact_person_linked` (plurals on N) | one: This person is linked to %d note. · other: This person is linked to %d notes. | Impact sentence A | DEC-34 |
| `impact_project_linked` (plurals on N) | one: This project is linked to %d note. · other: This project is linked to %d notes. | Impact sentence A | DEC-34 |
| `impact_none_orphaned` (plurals on N) | one: That note keeps other links and stays out of Orphans. · other: All of them keep other links and stay out of Orphans. | Impact sentence B, M = 0 | DEC-34 |
| `impact_all_orphaned` (plurals on N) | one: That note will have no person or project left and will move to Orphans. · other: All of them will have no person or project left and will move to Orphans. | Impact sentence B, M = N | DEC-34 |
| `impact_some_orphaned` (plurals on M) | one: %d of them will have no person or project left and will move to Orphans. · other: %d of them will have no person or project left and will move to Orphans. | Impact sentence B, 1 ≤ M < N | DEC-34 |

### 11.9 Settings

| Key | Text | Used in | Source |
|---|---|---|---|
| `settings_title` | Settings | Settings title | §8 |
| `settings_section_backup` | Backup and restore | Section header | §8 |
| `settings_section_security` | Security | Section header | §8 |
| `settings_section_appearance` | Appearance | Section header | DEC-117 |
| `settings_section_about` | About | Section header | design |
| `backup_all_data` | Backup all data | Settings row; its accessible name | verbatim §4 |
| `backup_all_data_summary` | Save all notes, people and projects to a file | Settings row | design |
| `share_backup` | Share backup | Settings row | DEC-83 |
| `share_backup_summary` | Send a backup file to another app | Settings row | design |
| `restore_from_backup` | Restore from backup | Settings row and its accessible name; Corrupt and KeyUnavailable buttons | verbatim §4 |
| `restore_summary` | Replace all data with a backup file | Settings row | design |
| `security_no_screen_lock` | This device has no screen lock, so anyone holding it can open its apps. Set a screen lock in system settings, or use a startup password. | Security hint card | DEC-72 |
| `encryption_title` | Database encryption | Settings row | §8 |
| `encryption_summary_off` | Off. Notes are stored unencrypted on this device. | Settings row | design |
| `encryption_summary_on` | On. Notes are encrypted with a key kept on this device. | Settings row | design |
| `startup_password_title` | Startup password | Settings row | DEC-60 |
| `startup_password_off` | Off | Settings row | design |
| `startup_password_change` | Change startup password | Settings row | §8 |
| `startup_password_on` | Asked every time the app starts | Settings row, `PASSWORD` mode, biometric lock off | DEC-62 |
| `startup_password_on_fingerprint` | Asked when your fingerprint cannot be used, and every 14 days | Settings row, `PASSWORD` mode, biometric lock on | DEC-65, DEC-74 |
| `startup_password_remove` | Remove startup password | Settings row | DEC-61 |
| `biometric_title` | Biometric lock | Settings row | §8 |
| `biometric_summary` | Ask for your fingerprint or face when the app opens or comes back from the background | Settings row, `PLAIN` and `DEVICE` mode | §11 |
| `biometric_summary_password` | Open the app with your fingerprint instead of the startup password. The password is still asked every 14 days and whenever the fingerprint cannot be used. | Settings row, `PASSWORD` mode | DEC-65, DEC-74 |
| `biometric_slot_missing` | Fingerprint unlock is not set up, so the app asks for your password. | Settings row, `PASSWORD` mode, lock on, slot missing or invalidated | DEC-65 |
| `biometric_none_enrolled` | No fingerprint or face is set up for unlocking. | Settings row, `NONE_ENROLLED` | DEC-65 |
| `action_enroll` | Set up | Settings row, `NONE_ENROLLED` | DEC-65 |
| `biometric_recents_hint` | On this Android version the recent apps screen can still show the app's last screen. Turn on screenshot protection to hide it. | Settings row, API 28–32 | security.md § 12 |
| `encryption_recents_hint` | On this Android version the recent apps screen can still show the app's last screen, even though the database is encrypted. Turn on screenshot protection to hide it. | Settings encryption row, API 28–32, encrypted, lock off, screenshot protection off | security.md § 12 |
| `screenshot_title` | Screenshot protection | Settings row | §8 |
| `screenshot_summary` | Blocks screenshots and screen recording, shows a blank screen when sharing the screen, and hides the app's content in recent apps | Settings row | DEC-67 (keyboard learning is no longer part of it, DEC-71) |
| `encrypt_backups_title` | Encrypt backups | Settings row | §8 |
| `encrypt_backups_summary` | Protect backup files with a separate password | Settings row | DEC-83 |
| `encrypt_backups_forced` | Always on while the database is encrypted | Settings row | DEC-83 |
| `theme_title` | Theme | Settings row; theme dialog title | DEC-117 |
| `theme_default` | Default | Theme row and dialog | DEC-117 |
| `theme_ark` | Ark | Theme row and dialog | DEC-117 |
| `theme_doro` | Doro | Theme row and dialog | DEC-117 |
| `picture_before_title` | Picture before unlock | Settings row 11 | DEC-118 |
| `picture_after_title` | Picture after unlock | Settings row 12 | DEC-118 |
| `picture_none` | No picture | Picture rows, state line | DEC-118 |
| `picture_chosen` | Your picture | Picture rows, state line | DEC-118 |
| `picture_copying` | Copying the picture… | Picture row of the slot in work | DEC-118 |
| `picture_unreadable` | The picture could not be shown. Choose it again or remove it. | Picture rows, state line | DEC-118 |
| `picture_before_summary` | Shows on the lock and password screens, which appear only with the biometric lock or a startup password. Anyone holding the phone sees it there. | Row 11 | DEC-118 |
| `picture_after_summary` | Shows faintly behind the lists of the five tabs. | Row 12 | DEC-118 |
| `picture_storage_note` | Kept on this phone without the app's encryption, and not in backups. | Rows 11 and 12 | DEC-118 |
| `action_choose_picture` | Choose | Picture rows, button | DEC-118 |
| `action_remove_picture` | Remove | Picture rows, button | DEC-118 |
| `a11y_choose_picture_before` | Choose the picture before unlock | Content description, row 11 | DEC-118 |
| `a11y_remove_picture_before` | Remove the picture before unlock | Content description, row 11 | DEC-118 |
| `a11y_choose_picture_after` | Choose the picture after unlock | Content description, row 12 | DEC-118 |
| `a11y_remove_picture_after` | Remove the picture after unlock | Content description, row 12 | DEC-118 |
| `picture_set` | Picture set | Snackbar (Short) | DEC-118 |
| `picture_removed` | Picture removed | Snackbar (Short) | DEC-118 |
| `app_icon_title` | App icon | Settings row 13; app icon dialog title | DEC-119 |
| `app_icon_default` | Default | Row 13, app icon dialog, confirmation | DEC-119 |
| `app_icon_doro` | Doro | Row 13, app icon dialog, confirmation | DEC-119 |
| `app_icon_confirm_title` | Change the app icon? | Confirmation title | DEC-119 |
| `app_icon_confirm_body` | The app closes to change its icon. Open it again from the new icon; it can take a few seconds to appear, and your home screen may put it in another place. | Confirmation body | DEC-119 |
| `app_icon_confirm` | Change and close | Confirmation button | DEC-119 |
| `app_icon_failed` | The app icon could not be changed. | Snackbar (Long, error) | DEC-119 |
| `about_version_title` | Version | Settings row | design |
| `open_source_notices` | Open-source notices | Settings row; notices title | design |
| `open_source_notices_summary` | Licenses of the libraries in this app, including SQLCipher | Settings row | design |
| `lock_auto_off_title` | Biometric lock turned off | Auto-off notice | DEC-65 |
| `lock_auto_off_body` | This device no longer has a screen lock, so the biometric lock was turned off. Set a screen lock in system settings to use it again. | Auto-off notice | DEC-65 |

### 11.10 Backup and restore

| Key | Text | Used in | Source |
|---|---|---|---|
| `backup_plain_title` | Back up without encryption? | Plaintext warning | DEC-83 |
| `backup_plain_body` | This backup will not be encrypted. Anyone who gets the file can read all your notes, people and projects. To protect backups with a password, turn on Encrypt backups in Settings. | Plaintext warning | DEC-83 |
| `action_backup_anyway` | Back up anyway | Plaintext warning | DEC-83 |
| `backup_password_title` | Protect the backup | Backup password dialog | DEC-83 |
| `backup_password_body` | The backup file will be encrypted with this password. You need it to restore the backup, and it cannot be recovered. A long passphrase of several words is safest. | Backup password dialog | DEC-83, security.md § 12 |
| `backup_password_label` | Backup password | Backup and restore password fields | DEC-83 |
| `backup_password_repeat` | Repeat backup password | Backup password dialog | DEC-64 |
| `action_backup` | Back up | Backup password dialog (SAF path) | design |
| `action_share` | Share | Backup password dialog (share path) | design |
| `share_chooser_title` | Share backup | Share sheet title | design |
| `backup_done` | Backup saved | Snackbar | design |
| `backup_failed_title` | Backup failed | Backup error dialog | design |
| `backup_error_damaged` | The database is damaged, so no backup was made. Your earlier backups are not affected. | Backup error dialog | DEC-83 |
| `backup_error_file_access` | The backup file could not be written. If an incomplete file remains at the chosen location, delete it. | Backup error dialog, `FileAccess` | DEC-83 |
| `backup_error_overwritten` | The backup could not be completed, and the previous content of the file you chose was lost. Delete the incomplete file if it remains, choose another location and try again. | Backup error dialog when `previousContentLost` | DEC-83, db-lifecycle.md § Backup |
| `outcome_unknown_title` | Please check your data | `Err(OutcomeUnknown)` dialog, any operation | db-lifecycle.md § Generation commit |
| `maintenance_unavailable` | The operation could not run right now. Nothing was changed. Try again. | Error dialog, `DatabaseUnavailable` of a maintenance operation | db-lifecycle.md § User-facing messages |
| `restore_checking` | Checking the backup… | Restore progress dialog | DEC-84 |
| `restore_password_title` | Encrypted backup | Restore password dialog | §11 |
| `restore_password_body` | Enter the password that was set when this backup was made. | Restore password dialog | §11 |
| `restore_password_retry` | Wrong password, or the file is not a Doro Organizer backup. | Restore password dialog after a rejected password | DEC-84 |
| `restore_db_password_title` | Enter your startup password | Restore from the Corrupt screen in `PASSWORD` mode | DEC-84 |
| `restore_db_password_body` | The restored data will be protected by your startup password. Enter it to continue. | Restore from the Corrupt screen in `PASSWORD` mode | DEC-84 |
| `restore_confirm_title` | Restore this backup? | Restore confirmation | DEC-84 |
| `restore_confirm_counts` | The backup contains %1$s, %2$s and %3$s. | Restore confirmation | DEC-84 |
| `count_notes` (plurals) | one: %d note · other: %d notes | Restore confirmation | DEC-84 |
| `count_people` (plurals) | one: %d person · other: %d people | Restore confirmation | DEC-84 |
| `count_projects` (plurals) | one: %d project · other: %d projects | Restore confirmation | DEC-84 |
| `restore_confirm_replace` | Everything now in the app will be replaced. This cannot be undone. | Restore confirmation | DEC-84 |
| `restore_result_plain` | After the restore, your data will be stored unencrypted on this device. | Restore confirmation, mode `PLAIN` | DEC-84 |
| `restore_result_device` | After the restore, your data will be encrypted on this device. | Restore confirmation, mode `DEVICE` | DEC-84 |
| `restore_result_password` | After the restore, your data will be encrypted and the app will still ask for your current startup password. | Restore confirmation, mode `PASSWORD` | DEC-84 |
| `restore_settings_kept` | Your security settings stay as they are. | Restore confirmation, when `preview.encryptionTurnsOff` is false | DEC-84 |
| `restore_encryption_turns_off` | Database encryption will be turned off. You can turn it on again in Settings afterwards. | Restore confirmation, when `preview.encryptionTurnsOff` is true (restore from the KeyUnavailable screen over encrypted data) | DEC-84, DEC-86 |
| `action_restore` | Restore | Restore confirmation | DEC-84 |
| `restore_error_title` | This file cannot be restored | Restore error dialog | §11 |
| `restore_error_file_access` | The selected file could not be read. | Restore error, `FileAccess` | DEC-84 |
| `restore_error_not_backup` | This file is not a Doro Organizer backup. | Restore error, `NotABackup` | §11 |
| `restore_error_newer` | This backup was made by a newer version of Doro Organizer. Update the app, then try again. | Restore error, `NewerVersion` | DEC-84 |
| `restore_error_incompatible` | This backup does not match this version of Doro Organizer. | Restore error, `Incompatible` | DEC-84 |
| `restore_error_damaged` | This backup is damaged or incomplete. | Restore error, `Damaged` | DEC-84 |
| `restore_error_unchanged` | Your current data was not changed. | Restore error dialog | DEC-84 |
| `restore_done` | Backup restored | Snackbar on All; title of the encryption-off notice | design |
| `restore_encryption_off_body` | Database encryption is now off. You can turn it on again in Settings. | Notice after a restore from the KeyUnavailable screen that replaced encrypted data | DEC-84, DEC-86 |

### 11.11 Passwords, encryption and authentication prompts

| Key | Text | Used in | Source |
|---|---|---|---|
| `password_label` | Password | Password screen field; restore startup-password dialog (section 8.7); turn-off-with-password dialog (section 8.14); password-first dialog (section 8.16) | design |
| `password_current` | Current password | Key-change dialogs | security.md § 4 |
| `password_new` | New password | Key-change dialogs | DEC-64 |
| `password_repeat` | Repeat new password | Key-change dialogs | DEC-64 |
| `password_ack` | I understand this cannot be recovered | Acknowledgement checkbox | verbatim DEC-64 |
| `password_show` | Show password | Password field toggle | design |
| `password_hide` | Hide password | Password field toggle | design |
| `password_too_short` | Use at least 8 characters. | Password field error | DEC-64 |
| `password_mismatch` | The passwords do not match. | Repeat field error | DEC-64 |
| `password_malformed` | This password contains characters that cannot be used. | Password field error (a lone surrogate, security.md § 6.1) | security.md § 6.1 |
| `password_wrong` | Wrong password. | Password screen, key-change and restore dialogs, dialogs of sections 8.14 and 8.16 | DEC-62 |
| `password_throttled` | Too many attempts. Try again in %1$s. | Password screen, key-change dialogs, restore startup-password dialog, dialogs of sections 8.14 and 8.16; argument `m:ss` | DEC-62 |
| `enc_on_title` | Encrypt the database? | Key-change dialog | DEC-61 |
| `enc_on_body` | Your notes, people and projects will be encrypted with a key kept in this device's secure hardware. Backups and shared copies made earlier are not changed. You can add a startup password later. | Key-change dialog | security.md § 4 |
| `action_encrypt` | Encrypt | Key-change dialog | design |
| `pw_set_title` | Set a startup password | Key-change dialog | DEC-62 |
| `pw_set_body` | You will enter this password when the app starts, unless fingerprint unlock is on. It cannot be recovered: if you forget it and cannot use your fingerprint, the only way back in is to erase all data. | Key-change dialogs, fingerprint reset dialog | §8, DEC-63, DEC-65 |
| `pw_body_fingerprint_again` | Afterwards, touch the fingerprint sensor once to keep fingerprint unlock. | Key-change dialogs that end in `PASSWORD`, biometric lock on | DEC-61, DEC-65 |
| `pw_remove_body_lock` | The biometric lock stays on. Without a usable fingerprint, the phone's screen lock is asked instead. | Remove password and turn off encryption from `PASSWORD`, biometric lock on | DEC-65 (Q7) |
| `pw_reset_title` | Set a new password | Fingerprint password reset dialog | DEC-63 |
| `pw_reset_body` | Choose a new startup password. It replaces the old one; your notes stay as they are. After you confirm, touch the fingerprint sensor. | Fingerprint password reset dialog | DEC-63 |
| `pw_reset_done` | New startup password set | Snackbar after the fingerprint reset | DEC-63 |
| `pw_set_body_plain` | This also encrypts the database. Backups and shared copies made earlier are not changed. | Key-change dialog from `PLAIN` | security.md § 4 |
| `pw_backup_offer_title` | Back up first? | Backup offer before a first startup password | DEC-73 |
| `pw_backup_offer_body` | If you ever forget the startup password and cannot use your fingerprint, a backup is the only way back to your notes. Make one now? | Backup offer | DEC-73, DEC-63 |
| `action_backup_now` | Back up now | Backup offer; kekBroken notice | DEC-73 |
| `action_skip` | Skip | Backup offer | DEC-73 |
| `action_set_password` | Set password | Key-change dialog; fingerprint password reset dialog (section 8.15) | design |
| `pw_change_title` | Change the startup password | Key-change dialog | §8 |
| `action_change_password` | Change password | Key-change dialog | design |
| `pw_remove_title` | Remove the startup password? | Key-change dialog | DEC-61 |
| `pw_remove_body` | The app will open without asking for a password. The database stays encrypted on this device. | Key-change dialog | DEC-60 |
| `action_remove_password` | Remove password | Key-change dialog | design |
| `enc_off_title` | Turn off encryption? | Key-change dialog | DEC-61 |
| `enc_off_body` | Your notes, people and projects will be stored unencrypted on this device. | Key-change dialog | security.md § 4 |
| `enc_off_body_password` | The startup password will be removed too. | Key-change dialog from `PASSWORD` | DEC-60 |
| `action_turn_off` | Turn off | Key-change dialog; turn-off-with-password dialog (section 8.14) | design |
| `enc_on_done` | Database encryption turned on | Snackbar | design |
| `pw_set_done` | Startup password set | Snackbar | design |
| `pw_changed_done` | Startup password changed | Snackbar | design |
| `pw_removed_done` | Startup password removed | Snackbar | design |
| `enc_off_done` | Database encryption turned off | Snackbar | design |
| `key_change_failed_title` | Encryption was not changed | Key-change error dialog | security.md § 4 |
| `key_change_error_damaged` | The database is damaged, so nothing was changed. | Key-change error dialog on the Corrupt screen | DEC-85 |
| `biometric_unlock_title` | Unlock Doro Organizer | Unlock prompts, also the restore prompt (`RestoreKey`, section 8.7) | DEC-65 |
| `biometric_enable_title` | Turn on biometric lock | Prompt when turning the lock on (in `PASSWORD` mode after the password dialog of section 8.16) | DEC-65 |
| `biometric_disable_title` | Turn off biometric lock | Prompt when turning the lock off | DEC-65 |
| `biometric_slot_title` | Set up fingerprint unlock | Prompt that creates the biometric slot (set-up offer; Settings "Set up" after the password of section 8.16) | DEC-65 |
| `biometric_reset_title` | Confirm with your fingerprint | Prompt of the fingerprint password reset | DEC-63 |
| `action_use_password` | Use password | Negative button of the `PASSWORD`-mode unlock prompt, of the `PASSWORD`-mode turn-off prompt and of the restore prompt (`RestoreKey`); lock screen button | verbatim DEC-65 |
| `slot_offer_title` | Set up fingerprint unlock again? | Fingerprint set-up offer | DEC-65 |
| `slot_offer_body_invalidated` | The fingerprints on this phone changed, so fingerprint unlock was switched off to keep others out. Touch the sensor once to switch it on again. | Set-up offer, slot invalidated | DEC-65 |
| `slot_offer_body_missing` | Fingerprint unlock is not set up for your current password. Touch the sensor once to set it up, so the app opens with your fingerprint again. | Set-up offer, slot missing | DEC-65 |
| `action_not_now` | Not now | Set-up offer | design |
| `action_slot_setup` | Set up | Set-up offer; Settings biometric row, slot missing | DEC-65 |
| `slot_created` | Fingerprint unlock is on | Snackbar after the slot was created | design |
| `lock_off_password_title` | Turn off biometric lock? | Turn-off-with-password dialog | DEC-65 |
| `lock_off_password_body` | Enter your startup password. Afterwards the app asks for it every time it starts, and no longer when it comes back from the background. | Turn-off-with-password dialog | DEC-65, DEC-62 |
| `lock_on_password_title` | Turn on biometric lock? | Password-first dialog, EnableLock (section 8.16) | DEC-65 |
| `lock_on_password_body` | Enter your startup password. Then touch the fingerprint sensor once to open the app with your fingerprint. | Password-first dialog, EnableLock | DEC-65 |
| `slot_setup_password_title` | Set up fingerprint unlock? | Password-first dialog, SetUpSlot (section 8.16) | DEC-65 |
| `slot_setup_password_body` | Enter your startup password. Then touch the fingerprint sensor once. | Password-first dialog, SetUpSlot | DEC-65 |

### 11.12 Gate screens and notices

| Key | Text | Used in | Source |
|---|---|---|---|
| `gate_password_title` | Enter your password | Password screen | DEC-62 |
| `gate_password_body` | Doro Organizer is protected by a startup password. | Password screen | DEC-62 |
| `action_unlock` | Unlock | Password and lock screens | DEC-65 |
| `gate_forgot` | Forgot password? | Password screen, every variant | verbatim DEC-63 |
| `action_use_fingerprint` | Use fingerprint | Password screen, while `fingerprintUsable` (the user left a usable fingerprint route with "Use password", or the key-store variant after the re-check found fingerprint unlock usable again; never in the reminder variant) | DEC-65, DEC-86 |
| `gate_fingerprint_available` | Fingerprint unlock is available again. | Password screen, key-store variant: announced once when "Use fingerprint" appears through the re-check (section 12.3); never shown as text | DEC-86 |
| `gate_password_reminder` | Your regular password check: enter it so you keep remembering it. | Password screen, reminder variant | DEC-74 |
| `gate_password_fingerprint_changed` | The fingerprints on this phone changed, so your password is needed. | Password screen, slot invalidated | DEC-65 |
| `gate_password_check_failed` | The password could not be checked. Try again. | Password screen while `PasswordEntry.checkFailed`; not error-styled, polite live region | architecture.md T50 |
| `gate_password_storage_full` | Not enough free storage, so the password was not checked. Free up some space and try again. | Password screen while `storageFull` (`NeedsPassword` and `PasswordEntry`), and the restore's `NeedsDatabasePassword` dialog for `AppError.StorageFull`; field error text in place of "Wrong password." | DEC-75 |
| `gate_password_kek_failed` | This phone's secure storage failed, so your password cannot open the app right now. Your fingerprint still can: as soon as fingerprint unlock works again, "Use fingerprint" appears here. If it does not come back, a backup is the way back: choose "Forgot password?", erase all data, then restore the backup from Settings. | Password screen, key-store line: the reason line for `reason = KeyStoreFailed` (section 10.2); `error` color with a decorative `ic_error`; announced once when the screen appears with it (section 12.3) | DEC-86 |
| `gate_slot_failed` | Fingerprint unlock did not work. Try again or use your password. | Lock screen, `authError.code == LockError.SLOT_FAILED` | architecture.md T44 |
| `gate_key_state_unreadable` | The app's key file could not be read. Tap "Unlock" to try again. | Lock screen, `authError.code == LockError.KEY_STATE_UNREADABLE`; `error` color, polite live region | DEC-96 |
| `forgot_body_fingerprint` | You can set a new startup password with your fingerprint. Your notes stay as they are. | Forgot password screen, fingerprint unlock available | DEC-63 |
| `action_reset_with_fingerprint` | Set a new password with your fingerprint | Forgot password screen | verbatim DEC-63 |
| `forgot_erase_heading` | Or start over | Forgot password screen, fingerprint unlock available | design |
| `forgot_erase_body` | If you cannot use your fingerprint, erase all data and start over. Afterwards you can restore a backup from Settings; an encrypted backup needs the password it was made with. | Forgot password screen, fingerprint unlock available | §8, DEC-63 |
| `gate_could_not_open` | Your password was accepted, but the database could not be opened. Enter it again to try again. | Password screen, `couldNotOpen` | architecture.md T18 |
| `gate_unlocking` | Unlocking… | Password screen, busy | design |
| `forgot_title` | Forgot password? | Forgot password screen title | verbatim DEC-63 |
| `forgot_body_fingerprint_unknown` | Your fingerprint could not be checked right now, so it cannot set a new password at the moment. Try again later.\n\nIf you cannot wait, you can erase all data and start over. Afterwards you can restore a backup from Settings; an encrypted backup needs the password it was made with. | Forgot password screen, `fingerprintUnlockAvailable()` is `Unknown` where a reset origin exists | DEC-77 |
| `forgot_body` | The password cannot be recovered or reset, and without it the data in this app cannot be opened.\n\nYou can erase all data and start over. Afterwards you can restore a backup from Settings; an encrypted backup needs the password it was made with. | Forgot password screen, fingerprint unlock not available, and over `Locked(Corrupt)` | §8, DEC-63 |
| `action_erase_start_over` | Erase all data and start over | Forgot password screen, every variant | verbatim DEC-63 |
| `erase_title` | Erase all data? | Erase confirmation | DEC-63 |
| `erase_body` | All notes, people and projects, the encryption key and the security settings will be deleted from this device. The theme, the app icon and any background pictures stay; you can remove the pictures in Settings afterwards. This cannot be undone. | Erase confirmation | DEC-63, DEC-118, DEC-119 |
| `erase_prompt` | Type %1$s to confirm | Erase confirmation field label | DEC-63 |
| `erase_word` | ERASE | The word to type | DEC-63 |
| `action_erase` | Erase all data | Erase confirmation | DEC-63 |
| `gate_locked_body` | Doro Organizer is locked. | Lock screen | DEC-65 |
| `gate_open_error_title` | The database could not be opened | Open error screen | architecture.md T19 |
| `gate_open_error_body` | Something prevented opening your data, for example full storage, or the app was replaced by an older version. Your data was not changed. Free up space or install the latest version, then try again. | Open error screen | design |
| `action_try_again` | Try again | Open error screen | architecture.md T20 |
| `maintenance_backup` | Creating backup… | Maintenance overlay | design |
| `maintenance_restore` | Restoring backup… | Maintenance overlay | design |
| `maintenance_key_change` | Updating encryption… | Maintenance overlay | design |
| `maintenance_start_fresh` | Starting fresh… | Maintenance screen | design |
| `maintenance_erase` | Erasing all data… | Maintenance screen | design |
| `maintenance_keep_open` | Keep the app open until this finishes. | Maintenance overlay and screen | design |
| `gate_corrupt_title` | The database is damaged | Corrupt screen | §5 |
| `gate_corrupt_body` | Doro Organizer cannot read its database. The file is kept until you choose what to do: restore a backup, or start fresh with an empty database. | Corrupt screen | §5, DEC-85 |
| `gate_key_title` | The database cannot be unlocked | KeyUnavailable screen | DEC-86 |
| `gate_key_body` | The key that protects your data could not be read from this device's secure storage. This can happen after a system update or a security reset. Without the key the data cannot be opened. Restore a backup, or start fresh with an empty database. | KeyUnavailable screen | DEC-86 |
| `action_start_fresh` | Start fresh | Corrupt and KeyUnavailable screens | DEC-85 |
| `start_fresh_title` | Start fresh? | Start fresh confirmation | DEC-85 |
| `start_fresh_body` | The current database and everything in it will be deleted from this device, and the app will start empty and unencrypted. This cannot be undone. If you have a backup, choose Restore from backup instead. | Start fresh confirmation | DEC-85 |
| `action_start_fresh_confirm` | Delete and start fresh | Start fresh confirmation | DEC-85 |
| `start_fresh_failed_title` | Start fresh failed | Start fresh error dialog | DEC-85 |
| `erase_failed_title` | Erase failed | Erase error dialog | DEC-63 |
| `start_fresh_done_title` | Started fresh | Start-fresh notice | DEC-85 |
| `start_fresh_done_body` | You are starting with an empty database. Database encryption is off; you can turn it on in Settings. | Start-fresh notice | DEC-85 |
| `kek_notice_title` | Your startup password needs renewing | kekBroken notice (section 2.4) | DEC-63, security.md § 3.7 |
| `kek_notice_body` | This phone's secure storage lost part of the key that your startup password unlocks. Fingerprint unlock still works. Make a backup now. Then, the next time the password is asked while the app is open, choose "Forgot password?" and set a new password with your fingerprint. | kekBroken notice | DEC-63, security.md § 3.7 |
| `slot_outcome_unknown` | Fingerprint unlock could not be confirmed, so it was left off. Your data was not changed. | Long snackbar after `Err(OutcomeUnknown)` of a slot creation (sections 8.13 and 8.16) | design |

### 11.13 Errors

`ui/common` maps every `AppError` ([architecture.md § Error model](architecture.md#error-model)) to one string resource through `AppError.messageRes()`. Exception messages never reach the UI (DEC-70).

| `AppError` | Key | Text |
|---|---|---|
| `WrongPassword` | `password_wrong` | Wrong password. |
| `Throttled` | `password_throttled` | Too many attempts. Try again in %1$s. |
| `InvalidInput(rule)`: password shorter than 8 code points | `password_too_short` | Use at least 8 characters. |
| `InvalidInput(rule)`: the two new passwords differ | `password_mismatch` | The passwords do not match. |
| `InvalidInput(rule)`: malformed password | `password_malformed` | This password contains characters that cannot be used. |
| `InvalidInput(rule)`: acknowledgement missing | `error_ack_missing` | Confirm that you understand the password cannot be recovered. |
| `InvalidInput(rule)`: blank person or project name | `error_blank_name` | Enter a name. |
| `InvalidBackup(reason)` | per category | Section 8.7 |
| `InvalidPicture(TooLarge)` | `picture_error_too_large` | This picture is too large. Choose one under 64 MB and 100 megapixels. |
| `InvalidPicture(NotAPicture)` | `picture_error_not_picture` | This file could not be read as a picture. |
| `InvalidPicture(UnsupportedFormat)` | `picture_error_format` | This file cannot be used. Choose a JPEG or PNG picture that is not animated. |
| `StorageFull` | `error_storage_full` | Not enough free storage, so nothing was changed. Free up some space and try again. |
| `FileAccess` | `error_file_access` | The file could not be read or written. Try again, or choose another location. |
| `KeyUnavailable` | `error_key_unavailable` | The encryption key could not be accessed, so nothing was changed. Try again later. |
| `AuthFailed` | `error_auth_failed` | Authentication failed. The setting was not changed. |
| `Busy` | `error_busy` | Another operation is still running. Try again when it has finished. |
| `DatabaseUnavailable` | `error_database_unavailable` | Your data is not available right now. Try again. |
| `OutcomeUnknown` | `error_outcome_unknown` | The app could not confirm whether this change was applied, so it reloaded your data. Check that your notes are as you expect. If the app asks for a password after a password change, try the new password first, then the old one. |
| `Unexpected` | `error_unexpected` | Something went wrong. Your data was not changed. |

- Backup and restore use the more specific `backup_error_file_access` and `restore_error_file_access` for `FileAccess` (sections 9.6 and 8.7); `error_file_access` serves every other caller.
- The UI prevents the acknowledgement and blank-name cases (disabled confirm button, no create row for blank text); their strings exist so that the mapping is total.
- `InputRule` has one value per `InvalidInput` row above (`PasswordTooShort`, `PasswordMismatch`, `PasswordMalformed`, `AcknowledgementMissing`, `BlankName`); the enum and its declaration order are in [architecture.md § Error model](architecture.md#error-model).
- `AppError` has no `NotFound`: a vanished row is a success value, never an error ([architecture.md § Error model](architecture.md#error-model)).
- `Throttled(retryAtElapsedMs)` carries a time on the `AppTime.elapsedMillis()` base; the countdown text is the remaining time (`retryAtElapsedMs − AppTime.elapsedMillis()`) as `m:ss`, recomputed every second ([security.md § 5.3](security.md#53-backoff-dec-62)).

### 11.14 Formats

| Value | Format | Example (en-GB / en-US) |
|---|---|---|
| Note date in rows, editor, chips, picker meta | `DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM)` with the current configuration locale (DEC-26) | 17 Nov 2026 / Nov 17, 2026 |
| Calendar header date and day-cell descriptions | `FormatStyle.FULL` | Tuesday, 17 November 2026 / Tuesday, November 17, 2026 |
| Month title | `DateFormat.getBestDateTimePattern(locale, "MMMMy")` | November 2026 |
| Backup file name | `doro-organizer-backup-` + ISO `yyyy-MM-dd` of `AppTime.today()` + `.db`, never localized (DEC-83) | doro-organizer-backup-2026-11-17.db |
| Backoff countdown | `m:ss` (minutes without padding, seconds two digits) | 4:05 |
| Counts | `%d` through plurals | 12 notes |

Formatters are created per locale and cached keyed on `LocalConfiguration.current.locales[0]` (`DateFormats`, built by `rememberDateFormats()` in `ui/common`, which also gives `MonthGrid` its first day of week); they carry no zone (architecture.md § Cross-cutting conventions).

## 12. Accessibility

Targets: TalkBack, Switch Access and hardware keyboards work on every screen; text scales to 200 %; nothing is conveyed by color alone (DEC-54, DEC-55). Strings are in section 11.

### 12.1 Note row

| Node | Semantics |
|---|---|
| Row (merged) | The row container carries `combinedClickable(...)` and `Modifier.semantics { contentDescription = rowDescription; stateDescription = …; customActions = listOf(…) }`, so it is one node (testing.md I-35). The headline `Text`, the supporting `Text`, the metadata `FlowRow` and the trailing selection mark each carry `Modifier.clearAndSetSemantics {}`, so TalkBack reads `rowDescription` and not the merged texts and the alternate texts of the inline icons. The leading checkbox keeps its own toggleable semantics, which stay a separate node. Click and long-click labels as in section 3.8. `stateDescription`: "Done" (`state_done`) for a checked note; in selection mode "Selected" or "Not selected" (`state_selected`, `state_not_selected`), followed by ", Done" for a checked note, the parts joined with `names_separator` (for example "Not selected, Done"). One custom action: "Mark note as done" or "Mark note as not done" (`a11y_mark_done`, `a11y_mark_not_done`), doing what the checkbox does |
| Checkbox | A separate node (it merges its own descendants, so the row does not absorb it): `Role.Checkbox` and the toggle state from M3 `Checkbox`; `contentDescription` "Mark note as done" while unchecked and "Mark note as not done" while checked (verbatim §4); `stateDescription` "Not done" / "Done" (DEC-55) |

`rowDescription` joins these parts with ", " (`names_separator`), skipping absent ones: the title (or "(No data)"), the body text, the date (`FormatStyle.MEDIUM`), "Overdue", "People: …" (`a11y_row_people`, names joined with ", "), "Projects: …" (`a11y_row_projects`), or "Orphaned" instead of both. Example: "Weekly sync, Budget and hiring, 17 Nov 2026, Overdue, People: Alice, Bob, Projects: Alpha".

TalkBack visits the row node first and then its checkbox, so the checkbox is always heard right after the note it belongs to (testing.md M-07).

### 12.2 Other controls

| Control | Semantics |
|---|---|
| Create button | `contentDescription` "Create new note" (verbatim §4) |
| Navigation items | Label text; selected state from `NavigationSuiteScaffold` |
| App bar actions, icon buttons | `contentDescription` from section 11; decorative icons have `contentDescription = null` |
| Individual/Project title | `Role.Button`, click label "Change person" / "Change project" |
| Individual/Project overflow (DEC-113) | `IconButton` with `contentDescription` "More options", after Search and Settings; the menu items "Rename…" and "Delete…" are named by their visible text |
| Rename field (section 8.17) | The label "Name" names the field; "Rename" exposes the disabled state while the field is blank |
| Filter chips | Section 3.4: `Role.DropdownList`, "Person filter: Alice", click label "Change filter" |
| Association area | Group with `contentDescription` "Associate persons and projects" (verbatim §4) and `isTraversalGroup = true`; each link chip is a button "Remove Alice" |
| Date field | `Role.Button`, `contentDescription` "Set or change date" (verbatim §4), `stateDescription` = the date or "No date", plus ", Overdue" |
| Editor checkbox row | As the row checkbox (section 6.6) |
| Day cells | Section 4.4.1: full date plus "today", "has notes" and range parts; `selected`; collection item info |
| Picker rows | `Role.Checkbox` (multi-select) or `selectable` (single-select); the "All people" / "All projects" row is a `clickable` with `Role.Button` (DEC-112); section headers are headings |
| Settings switches | `Role.Switch` on the whole row; the headline is the name |
| Backup and restore rows | Accessible names "Backup all data" and "Restore from backup" (verbatim §4) |
| Theme row (section 9.1) | One `clickable(role = Button)` node: "Theme" and the stored theme's name |
| Theme dialog (section 8.19) | The title is a heading (`DialogTitle`); the three options are in a `selectableGroup`, each one `selectable` node with `Role.RadioButton`, named by its text, with its selected state; "Cancel" is a button |
| Settings picture rows (section 9.9) | The row's texts are one merged node; "Choose" and "Remove" are separate buttons named by `a11y_choose_picture_*` and `a11y_remove_picture_*`; both pictures (gate and lists) are silent, with no semantics |
| Settings "App icon" row and its dialogs (section 8.20) | The row is one Button node (headline and supporting text: "App icon, Default"); the options are RadioButton nodes with their name and state, the previews decorative; both titles are headings; the confirmation's buttons expose their disabled state while busy |
| Editor overflow "Use template…" (DEC-120) | The visible text is the name; the disabled state is exposed while the text is neither blank nor the untouched outline of a template picked in this editor (section 6.15) |
| Template dialog (section 8.21) | The title is a heading; each option is one merged clickable node with `Role.Button`, named by its name and labels; "Cancel" is a button |
| Password fields | `OutlinedSecureTextField` exposes `SemanticsProperties.Password` (testing.md L-25); the show/hide button has its own description |
| "Use password" (lock screen), "Use fingerprint" (password screen) | `TextButton`s whose visible label is the accessible name; at least 48 dp high. They follow the primary "Unlock" button in reading and focus order |
| Password screen reason line | Plain text in reading order between the body and the field; not a live region, because it is fixed while the screen is shown. The field takes input focus when the screen appears, so a TalkBack user might skip the line: the screen therefore announces it once through `Announcer` when it appears with a `reason` other than `None` (section 12.3) |
| Password screen key-store line (`gate_password_kek_failed`, DEC-86) | The reason line for `KeyStoreFailed` (section 10.2): plain text in reading order between the body and the field; its `ic_error` is decorative (`contentDescription = null`), so the meaning is carried by the words, not by the color or the icon (section 12.6). Not a live region: like every reason it is fixed while the screen is shown, because the screen is entered anew with the reason (T45, T46). The field takes input focus, so the screen announces it once through `Announcer` when it appears, as for every reason other than `None` (row above, section 12.3) |
| Forgot password screen | "Set a new password with your fingerprint" is a `Button` (label = name); "Or start over" is a heading, so TalkBack users can jump to the erase path |
| Settings biometric row, "Set up" (slot missing) | Its own focusable `TextButton` inside the row's `supportingContent`, like the enroll button; the switch keeps the row's `toggleable` node |
| Fingerprint set-up offer | `AlertDialog`: the title is a heading (`DialogTitle`, section 8.1), "Not now" and "Set up" are buttons; while the system prompt is open both are disabled and expose the disabled state |
| kekBroken notice | `AlertDialog`: the title is a heading (`DialogTitle`, section 8.1), "Back up now" and "OK" are buttons |
| Password-first dialog (section 8.16) | Like the key-change dialogs: the `PasswordField` exposes `SemanticsProperties.Password`, errors are polite live regions under the field, and both buttons expose the disabled state while the password check or the fingerprint prompt runs |
| Screens | Root `paneTitle` = screen title (section 2.2); the top-bar title is plain text, unchanged by DEC-116 |
| Dialog and sheet titles | Headings through `Modifier.dialogTitle()` (section 8.1, DEC-116): every `AlertDialog`, the date and range pickers, the notices dialog and the date filter and unlink sheets; material3 1.4.0 marks none by itself (testing.md I-68) |

### 12.3 Announcements

| Event | Mechanism |
|---|---|
| Done toggled in a list or the editor | `Announcer`: "Marked as done" / "Marked as not done" (section 3.9) |
| A list stays at its top, keeps its position, moves to a note just created, or starts a newly chosen primary at its top (section 3.11) | None (DEC-110, Q17: no message): the move is silent, like the tab re-tap scroll; the row is read when focus reaches it |
| Selection count changes | Contextual bar title with `liveRegion = Polite` |
| Displayed month changes | `MonthGrid` title with `liveRegion = Polite` |
| Field errors (passwords, wrong password) | Supporting text with `liveRegion = Polite` |
| Backoff starts | One `Announcer` call with the first countdown text; the per-second countdown is not a live region |
| Lock screen error | Error text with `liveRegion = Polite` |
| Password could not be checked, fingerprint unlock did not work, key file could not be read | The `gate_password_check_failed` line (password screen) and the `gate_slot_failed` and `gate_key_state_unreadable` lines (lock screen) are polite live regions, announced once when they appear |
| Password screen with a reason line (reminder, fingerprints changed, key store failed) | One `Announcer` call with the reason text when the screen appears; not repeated after rotation (`rememberSaveable` flag) |
| Password screen with the key-store line (DEC-86) | The reason line of `KeyStoreFailed` (row above): one `Announcer` call with `gate_password_kek_failed` when the screen appears with that reason; not repeated after rotation (the same `rememberSaveable` flag). It never joins another reason text, because a screen has one reason |
| "Use fingerprint" appears on the key-store screen (DEC-86) | One `Announcer` call with `gate_fingerprint_available` when `fingerprintUsable` changes from false to true while `reason = KeyStoreFailed` (the re-check at a return to the app, section 10.2); not repeated after rotation (a `rememberSaveable` flag keyed to that change); no announcement when the button disappears again, and none when the screen first appears with the button (the "Use password" variant) |
| Maintenance operation | Operation text with `liveRegion = Polite` |
| Snackbars | M3 `Snackbar` semantics. Verify at setup: TalkBack reads a snackbar without moving focus |

### 12.4 Touch targets

- Every interactive element has a touch target of at least 48 × 48 dp (DEC-55, Q13, testing.md I-35): its touch bounds (`touchBoundsInRoot`, the area a finger gets: Compose pads them to its 48 dp minimum touch target, and clipping ancestors cut them) reach 48 × 48 dp, while the element itself may be laid out smaller. M3 components keep `minimumInteractiveComponentSize()`; custom clickables need not add it. Rows are at least 56 dp (pickers, Settings) or 72 dp (notes) high.
- There is no exception (DEC-55): `MonthGrid` day columns never fall below 48 dp, so below 336 dp of available width the grid scrolls horizontally instead (section 4.4.1).
- No two touch targets overlap: the link chip as a whole is the remove target (no nested close button), and the row checkbox sits outside the row's text area.

### 12.5 Font scale

Layouts hold at 200 % font scale, including Android 14+ non-linear scaling (DEC-55, testing.md I-35, M-08):
- Text sizes come from the M3 type scale in `sp`; no code multiplies by `fontScale` or converts text to `px`, so the system's non-linear curve applies.
- Containers that hold text use minimum heights only (`heightIn(min = …)`), never fixed heights. The one exception is the editor content field, which is at most the viewport high and scrolls inside itself (section 6.3, DEC-105), so none of its text is ever cut off.
- One-line elements (titles, navigation labels, chip labels, the contextual title) ellipsize; body texts wrap.
- Row metadata wraps (`FlowRow`); the chip row scrolls horizontally; dialog bodies and gate screens scroll vertically; the `MonthGrid` header wraps and its cells grow.

### 12.6 Color independence and contrast

| Meaning | Non-color carrier |
|---|---|
| Overdue | The word "Overdue" plus `ic_error` (section 3.7) |
| Orphaned | The word "Orphaned" plus `ic_link_off` |
| Day has notes | A dot shape below the day number |
| Today | A ring around the day number, plus bold text |
| Selected day or range | A filled circle or band, plus `selected` semantics |
| Selected row | A trailing check mark, plus `stateDescription` |
| Checked note | Line-through title, plus the checkbox state |
| Active filter chip | The value replaces the dimension name and a leading icon appears |
| Errors | Error text, never only a red outline |

- Text uses M3 color roles on their matching surfaces (`onSurface`, `onSurfaceVariant`, `onPrimary`, `onPrimaryContainer`, `onSecondaryContainer`, `error`, and in Ark and Doro the today accent `tertiary`), which meet 4.5:1 in the baseline, dynamic, Ark and Doro schemes. For the four fixed schemes and the baseline, testing.md I-71 checks every text role on each of the ten surface roles and every on-role on its role at 4.5:1, outlines and the selection and today marks at 3:1, and the system bar icons at 4.5:1 against the colors behind the bars (DEC-117 (3)); the text-selection highlight and the state fills are exempt, as in the baseline, because the selection is transient and a non-color cue in the table above carries each state. Enabled text never gets an extra alpha.
- In Doro's dark scheme `primary` and `error` are both light pinks (dE2000 13.7): "Overdue" keeps its word and `ic_error`, and destructive buttons (section 8.1) their words, so no meaning rests on that hue (DEC-117 (3); testing.md M-33 (c)).
- Over the after-unlock picture, list text keeps 4.5:1 and outlines 3:1 through `veilAlphaOf` (DEC-118 (7), testing.md I-77); gate text sits on the opaque panel over the before-unlock picture.

### 12.7 Focus and keyboard

- Default Compose focus order (reading order). With a hardware keyboard, Tab and arrow keys reach every control; Enter activates rows and buttons; Space toggles checkboxes and switches.
- Automatic focus only in five places: the content field of a new note (section 6.3), the password field (section 10.2, every variant, also when the screen is reached through "Use password"), the search field when the search bar opens (section 3.3), the content field again after a pick in the template dialog (section 6.15), once, and never after its editor stopped or left composition, and the rename field when "Rename…" opens its dialog, once: not again after a rotation, a process death or an unlock (section 8.17).

### 12.8 Test tags

UI tests find nodes by these `Modifier.testTag` values; texts are asserted as literals from section 11 (testing.md § 1). Tags carry ids and enum names only, never user text (DEC-70).

| Tag | Node |
|---|---|
| `tab_All`, `tab_Individual`, `tab_Project`, `tab_Date`, `tab_Orphan` | Navigation items, by `Perspective` name |
| `note_list` | The note `LazyColumn` |
| `note_row_<id>`, `note_checkbox_<id>` | A note row and its checkbox |
| `fab_create` | Create button |
| `search_field` | Search bar text field |
| `chip_Person`, `chip_Project`, `chip_Date` | Filter chips, by `FilterDimension` name |
| `month_grid`, `day_<epochDay>` | `MonthGrid` and a day cell |
| `editor_content`, `editor_people`, `editor_projects`, `editor_date`, `editor_done` | Editor parts |
| `picker_search`, `picker_create`, `picker_all`, `picker_row_<id>`, `picker_new_<key>` | `EntityPicker` parts (`picker_all`: "All people" / "All projects", DEC-112) |
| `gate_password_field`, `gate_unlock`, `gate_forgot` | Password and lock screens |
| `gate_use_password`, `gate_use_fingerprint`, `gate_password_reason` | "Use password" on the lock screen, "Use fingerprint" and the reason line on the password screen |
| `forgot_reset_fingerprint`, `forgot_erase` | The two actions of the Forgot password screen |
| `erase_confirmation` | The typed-confirmation field of the Erase dialog (section 8.10) |
| `slot_offer_setup`, `slot_offer_dismiss`, `settings_slot_setup` | "Set up" and "Not now" of the set-up offer (section 8.13); "Set up" in the Settings biometric row (section 9.4) |
| `gate_slot_failed_text`, `gate_key_state_unreadable_text`, `gate_check_failed_text`, `gate_kek_failed_text` | The `gate_slot_failed` and `gate_key_state_unreadable` lines of the lock screen, and the `gate_password_check_failed` line and the key-store line (`gate_password_kek_failed`) of the password screen |
| `kek_notice` | The kekBroken notice dialog (section 2.4) |
| `lock_password_dialog` | The password-first dialog (section 8.16), both variants |
| `lock_off_password_dialog` | The turn-off-with-password dialog (section 8.14) |
| `slot_offer` | The fingerprint set-up offer dialog (section 8.13) |
| `action_settings` | The Settings action of a perspective's top app bar (section 2.2) |
| `entity_menu`, `rename_field` | The overflow button of Individual and Project while an entity is shown (section 4.2), and the field of the rename dialog (section 8.17) |
| `settings_list` | The scrolling column of the Settings screen |
| `settings_backup`, `settings_share`, `settings_restore`, `settings_encryption`, `settings_password_set`, `settings_password_change`, `settings_password_remove`, `settings_biometric`, `settings_screenshot`, `settings_encrypt_backups`, `settings_theme`, `settings_picture_before`, `settings_picture_after`, `settings_app_icon`, `settings_notices` | Settings rows 1–3, 5–13 and 15 (section 9.1) |
| `theme_dialog`, `theme_option_Default`, `theme_option_Ark`, `theme_option_Doro` | The theme dialog and its options (section 8.19) |
| `picture_choose_before`, `picture_remove_before`, `picture_choose_after`, `picture_remove_after` | The buttons of the picture rows (section 9.9) |
| `gate_picture`, `gate_panel` | The before-unlock picture and the gate panel over it (section 10.1) |
| `list_picture` | The after-unlock picture behind a tab's list (section 3.1) |
| `app_icon_dialog`, `app_icon_option_Default`, `app_icon_option_Doro`, `app_icon_confirm_dialog`, `app_icon_confirm` | The app icon dialog, its options, the confirmation and its "Change and close" (section 8.20) |
| `template_dialog`, `template_option_OneOnOne`, `template_option_Meeting`, `template_option_Interview`, `template_option_Analysis`, `template_option_Decision`, `template_option_Risk` | The template dialog and its options (section 8.21) |
| `gate_logo` | The gate screens' logo (section 10.1) |
| `settings_enroll`, `settings_no_screen_lock` | "Set up" of the enroll hint (section 9.4); the no-screen-lock card (section 9.3) |
| `backup_plain_warning`, `backup_password_dialog`, `key_change_dialog` | The dialogs of sections 8.5, 8.6 and 8.8 |
| `restore_password_field`, `restore_db_password_field` | The password fields of the restore's `NeedsBackupPassword` and `NeedsDatabasePassword` dialogs (section 8.7) |
| `recovery_restore` | "Restore from backup" on the Corrupt and KeyUnavailable screens (section 10.7) |
| `maintenance_overlay` | Maintenance overlay or screen |

## 13. Visual system

### 13.1 Theme and color (DEC-56, DEC-117)

```kotlin
@Composable
fun DoroTheme(theme: AppTheme = AppTheme.Default, content: @Composable () -> Unit) {   // ui/theme/DoroTheme.kt, with colorSchemeOf; MainActivity passes the theme
    val dark = isSystemInDarkTheme()
    val context = LocalContext.current
    val dynamic: (() -> ColorScheme)? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        { if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context) }
    } else null                                                                             // built inside the check: lint NewApi
    val colors = colorSchemeOf(theme, dark, dynamic)
    CompositionLocalProvider(LocalThemeAccents provides accentsOf(theme, colors)) {
        MaterialTheme(colorScheme = colors, typography = Typography(), shapes = Shapes(), content = content)
    }
}

/** The only production place that picks a scheme (DEC-117 (3)). */
fun colorSchemeOf(theme: AppTheme, dark: Boolean, dynamic: (() -> ColorScheme)?): ColorScheme = when (theme) {
    AppTheme.Default -> dynamic?.invoke() ?: if (dark) darkColorScheme() else lightColorScheme()   // DEC-56, as before
    AppTheme.Ark -> if (dark) ArkDark else ArkLight
    AppTheme.Doro -> if (dark) DoroDark else DoroLight
}
```

- Three themes, chosen in Settings (section 8.19) and passed in by `MainActivity` ([architecture.md § MainActivity startup order](architecture.md#mainactivity-startup-order)): Default (the first-run value), Ark and Doro. Every theme follows the system light or dark setting (DEC-117 (2)).
- Default: dynamic color on API 31+; below, the M3 baseline schemes with their library default values (DEC-56).
- Ark and Doro: fixed schemes in `ui/theme/ThemeSchemes.kt` (`ArkLight`, `ArkDark`, `DoroLight`, `DoroDark`), built with material3 1.4.0's 48-role `ColorScheme` constructor, every role named; `lightColorScheme` and `darkColorScheme` fill an omitted role with the baseline purple, and a `copy` of a baseline scheme keeps it, so neither is used. They never use dynamic color. Ark light is the Ark by day (deep azure on cool near-white, steel blue, gold), Ark dark the Ark by night (hologram cyan on the dome's navy, gold), Doro light hair pink, white and ink with mauve and lavender, Doro dark plum-black with hair-pink highlights and lavender. The owner chose (2026-11-28) Ark's `primary` `#006495` light and `#47D6FD` dark, and Doro's lavender `tertiary` `#685589` light and `#D2BCF7` dark (DEC-117 (2)).
- The table holds every role; testing.md I-70 copies its 192 values as literals, so changing a value here changes the test. The values come from the FF-16 design of 2026-11-28 (the research's palettes: Doro by HCT, Ark by OKLCH hue and chroma at CIE L* tones; the 12 fixed roles at tones 90, 80, 10 and 30, equal in light and dark; DEC-117 (3)), never from a tool run in the build.

| # | Role | `ArkLight` | `ArkDark` | `DoroLight` | `DoroDark` |
|---|---|---|---|---|---|
| 1 | `primary` | `#006495` | `#47D6FD` | `#96416B` | `#FEB1D1` |
| 2 | `onPrimary` | `#FFFFFF` | `#003543` | `#FFFFFF` | `#5C113B` |
| 3 | `primaryContainer` | `#C6E7FF` | `#004E5F` | `#FEB1D1` | `#792952` |
| 4 | `onPrimaryContainer` | `#004B71` | `#B0ECFF` | `#5C113B` | `#FFD8E6` |
| 5 | `inversePrimary` | `#47D6FD` | `#006495` | `#FEB1D1` | `#96416B` |
| 6 | `secondary` | `#455F86` | `#ABC8F4` | `#785668` | `#E5BBD0` |
| 7 | `onSecondary` | `#FFFFFF` | `#193054` | `#FFFFFF` | `#442738` |
| 8 | `secondaryContainer` | `#D2E4FF` | `#2E476C` | `#FFD8EA` | `#5D3D4E` |
| 9 | `onSecondaryContainer` | `#2E476C` | `#D2E4FF` | `#442738` | `#FFD8EA` |
| 10 | `tertiary` | `#745B00` | `#EAC24D` | `#685589` | `#D2BCF7` |
| 11 | `onTertiary` | `#FFFFFF` | `#3D2F00` | `#FFFFFF` | `#382757` |
| 12 | `tertiaryContainer` | `#FFE08B` | `#584400` | `#EBDCFF` | `#4F3E70` |
| 13 | `onTertiaryContainer` | `#584400` | `#FFE08B` | `#382757` | `#EBDCFF` |
| 14 | `background` | `#F7F9FE` | `#0D131F` | `#FFF8F8` | `#191114` |
| 15 | `onBackground` | `#1A1C1E` | `#E0E3E7` | `#21191C` | `#EEDFE2` |
| 16 | `surface` | `#F7F9FE` | `#0D131F` | `#FFF8F8` | `#191114` |
| 17 | `onSurface` | `#1A1C1E` | `#E0E3E7` | `#21191C` | `#EEDFE2` |
| 18 | `surfaceVariant` | `#DAE3F0` | `#3D4757` | `#F6DCE4` | `#544249` |
| 19 | `onSurfaceVariant` | `#404752` | `#BFC7D4` | `#544249` | `#D9C0C8` |
| 20 | `surfaceTint` | `#006495` | `#47D6FD` | `#96416B` | `#FEB1D1` |
| 21 | `inverseSurface` | `#2F3033` | `#E0E3E7` | `#372E31` | `#EEDFE2` |
| 22 | `inverseOnSurface` | `#EEF1F5` | `#29313E` | `#FDEDF1` | `#372E31` |
| 23 | `error` | `#BD0F18` | `#FFB4AA` | `#BA1A1A` | `#FFB4AB` |
| 24 | `onError` | `#FFFFFF` | `#690006` | `#FFFFFF` | `#690005` |
| 25 | `errorContainer` | `#FFDAD5` | `#93000C` | `#FFDAD6` | `#93000A` |
| 26 | `onErrorContainer` | `#93000C` | `#FFDAD5` | `#690005` | `#FFDAD6` |
| 27 | `outline` | `#707883` | `#8692A3` | `#867279` | `#A18B92` |
| 28 | `outlineVariant` | `#BFC7D4` | `#3D4757` | `#D9C0C8` | `#544249` |
| 29 | `scrim` | `#000000` | `#000000` | `#000000` | `#000000` |
| 30 | `surfaceBright` | `#F7F9FE` | `#323947` | `#FFF8F8` | `#40373A` |
| 31 | `surfaceContainer` | `#ECEEF2` | `#19202C` | `#FAEAEE` | `#251D20` |
| 32 | `surfaceContainerHigh` | `#E6E8EC` | `#232A37` | `#F4E4E8` | `#30282B` |
| 33 | `surfaceContainerHighest` | `#E0E3E7` | `#2E3542` | `#EEDFE2` | `#3B3235` |
| 34 | `surfaceContainerLow` | `#F1F4F8` | `#151C28` | `#FFF0F3` | `#21191C` |
| 35 | `surfaceContainerLowest` | `#FFFFFF` | `#080E19` | `#FFFFFF` | `#130C0F` |
| 36 | `surfaceDim` | `#D8DADE` | `#0D131F` | `#E6D7DA` | `#191114` |
| 37 | `primaryFixed` | `#B0ECFF` | `#B0ECFF` | `#FFD8E6` | `#FFD8E6` |
| 38 | `primaryFixedDim` | `#47D6FD` | `#47D6FD` | `#FEB1D1` | `#FEB1D1` |
| 39 | `onPrimaryFixed` | `#001F28` | `#001F28` | `#3D0024` | `#3D0024` |
| 40 | `onPrimaryFixedVariant` | `#004E5F` | `#004E5F` | `#792952` | `#792952` |
| 41 | `secondaryFixed` | `#D2E4FF` | `#D2E4FF` | `#FFD8EA` | `#FFD8EA` |
| 42 | `secondaryFixedDim` | `#ABC8F4` | `#ABC8F4` | `#E5BBD0` | `#E5BBD0` |
| 43 | `onSecondaryFixed` | `#051B3C` | `#051B3C` | `#2D1322` | `#2D1322` |
| 44 | `onSecondaryFixedVariant` | `#2E476C` | `#2E476C` | `#5D3D4E` | `#5D3D4E` |
| 45 | `tertiaryFixed` | `#FFE08B` | `#FFE08B` | `#EBDCFF` | `#EBDCFF` |
| 46 | `tertiaryFixedDim` | `#EAC24D` | `#EAC24D` | `#D2BCF7` | `#D2BCF7` |
| 47 | `onTertiaryFixed` | `#241A00` | `#241A00` | `#231141` | `#231141` |
| 48 | `onTertiaryFixedVariant` | `#584400` | `#584400` | `#4F3E70` | `#4F3E70` |

- Accents (`ui/theme/ThemeAccents.kt`, DEC-117 (6)): `DoroTheme` provides `ThemeAccents` from `accentsOf(theme, colors)`. `ThemeAccents` is `@Immutable data class ThemeAccents(val logoTint: Color, val today: Color)` with `toString()` = `"ThemeAccents(logoTint=…, today=…)"`: it holds colors only, no user data, and the override is what architecture.md § Boundary test rule 4 asks of every `data class` in `ui` (DEC-70). Default: `logoTint` = `Color.Unspecified` (the logo's own `#6750A4`, section 10.1) and `today` = `primary`, so Default looks as before. Ark and Doro: `logoTint` = `primary` and `today` = `tertiary`. `todayAccent()` reads `today` (`primary` outside `DoroTheme`); the Calendar's today ring and number and its "Today" label use it (sections 4.4.1, 4.4.2), and the four date pickers (sections 3.5, 4.4.2, 5.3, 6.5) pass `colors = todayAccentPickerColors()` (`DatePickerDefaults.colors(todayContentColor = todayAccent(), todayDateBorderColor = todayAccent())`), whose other colors stay M3's. No material3 component the app uses draws `tertiary`, so this is where Ark's gold and Doro's lavender show.
- Screens use color roles and these accents only, never hard-coded colors. Between themes only colors change: typography, shapes, layout and icons stay, and no game motifs, art, logos or fonts are drawn or bundled (DEC-117 (3)).
- Contrast: section 12.6 and testing.md I-71. Window, splash and launcher icon: section 13.6.

### 13.2 Typography, shapes and spacing

- M3 default `Typography()` and `Shapes()`; the system font. The type roles each element uses are named in its section.
- Spacing grid of 4 dp; standard values 4, 8, 12, 16 and 24 dp. Screen side padding 16 dp.

### 13.3 Edge-to-edge and insets

- `MainActivity` calls `enableEdgeToEdge()` before `setContent` (DEC-13, [architecture.md § MainActivity startup order](architecture.md#mainactivity-startup-order)), on every API level, so API 28–34 look like API 35 and later. `windowOptOutEdgeToEdgeEnforcement` is never used (DEC-01).
- Every theme follows the system's light or dark setting (DEC-117 (2)), so the automatic bar style of `enableEdgeToEdge()` keeps the bar icons readable in every theme (testing.md I-71's bar rule, the selection bar included); it is not called again on a theme change. The window background is a `ColorDrawable` of the theme's background (section 13.6); on Android 15+ the 3-button navigation bar is expected to follow it (developer documentation, not observed; testing.md M-33 (b)), and readability does not depend on it.
- Every screen is a `Scaffold`; its top app bar takes the status-bar and cutout insets, and its content padding covers the rest (`ScaffoldDefaults.contentWindowInsets`).
- In the shell, the navigation bar or rail takes the insets on its side. Inner screen Scaffolds must not add them a second time. Verify at setup: whether the pinned `NavigationSuiteScaffold` consumes the insets its bar or rail uses; if it does not, inner Scaffolds pass `contentWindowInsets = ScaffoldDefaults.contentWindowInsets.exclude(WindowInsets.navigationBars)` while the bar is shown, and exclude the start side while the rail is shown. Test with gesture and 3-button navigation on the test phone (DEC-15; testing.md M-11). Until M-11 settles it on the phone, no exclusion is applied (T15).
- The create button and snackbars stay above the navigation bar and the gesture area; lists add bottom content padding so the last row scrolls clear of the button (section 2.3).
- The keyboard: `adjustResize` plus `imePadding()` in the editor (section 6.13); note lists and picker lists both apply `Modifier.imePadding()` to the list area, after `consumeWindowInsets(innerPadding)`, so every row can be scrolled above the keyboard (with the search field focused, the last rows would otherwise sit behind it); Compose dialogs keep their default handling.
- Landscape and display cutouts: content stays inside the safe-drawing insets. Verify at setup: whether `ScaffoldDefaults.contentWindowInsets` and `TopAppBarDefaults.windowInsets` of the pinned material3 include `WindowInsets.displayCutout`. If they do not, every Scaffold passes `contentWindowInsets = WindowInsets.safeDrawing` (with the same navigation-bar exclusion as above) and every `TopAppBar` passes `windowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)`. Test in landscape on the test phone (DEC-15; an emulator with a corner or side cutout is optional).
- The before-unlock picture stays inside the system-bar insets, so the bars keep `background` and testing.md I-71's bar rule holds (DEC-118 (6)).

### 13.4 Adaptive layout

- No orientation lock and no `screenOrientation` (DEC-01); the activity is resizable and works in multi-window and on foldables.
- Navigation: bar on compact width, rail otherwise, in every window height and posture (section 2.1, DEC-50).
- Maximum content widths, centered in wider windows: note lists 840 dp, editor 720 dp, Settings 720 dp, gate screens 400 dp, the `MonthGrid` 480 dp in the single-column Calendar layout.
- The Calendar uses two panes at expanded width, and at medium width with compact height (section 4.4). Every other screen is single-pane in v1.
- Layout decisions read `currentWindowAdaptiveInfoV2()` (section 2.1), never `Configuration.screenWidthDp`.
- All screen state (drafts, filters, search, selection, Calendar selection, dialogs) survives configuration changes through ViewModels and `SavedStateHandle`.

### 13.5 Icons

- Icons are Material Symbols (Outlined, weight 400, grade 0, optical size 24) imported as vector drawables `res/drawable/ic_<name>.xml`; filled variants are named `ic_<name>_filled`. There is no icon-font or icon-library dependency. Material Symbols are Apache License 2.0 and listed in the notices (section 9.7).
- Each drawable keeps the Material Symbols 960 × 960 viewport and wraps its path in a `<group android:translateY="960">`, because the glyphs are drawn in the box from y −960 to 0 and a vector viewport cannot start below zero. It sets no `android:tint`: `Icon` tints it.
- Directional icons (`ic_arrow_back`, `ic_chevron_left`, `ic_chevron_right`) set `android:autoMirrored="true"` for right-to-left layouts.
- Decorative icons have `contentDescription = null`; icons that are the only content of a button take the description from section 11.

| Icon | Used for |
|---|---|
| `ic_notes`, `ic_group`, `ic_folder`, `ic_calendar_month`, `ic_link_off` (+ `_filled` where they exist) | Navigation items (section 2.1) |
| `ic_search`, `ic_settings`, `ic_arrow_back`, `ic_close`, `ic_more_vert`, `ic_check`, `ic_add` | App bars, search, pickers, create button |
| `ic_arrow_drop_down`, `ic_person`, `ic_folder`, `ic_event` | Filter chips, title button, row summaries, date field |
| `ic_error`, `ic_link_off` | Overdue and Orphaned indicators; error screens |
| `ic_check_circle_filled`, `ic_radio_button_unchecked` | Selection marks |
| `ic_select_all`, `ic_add_link`, `ic_edit_calendar`, `ic_delete` | Selection mode |
| `ic_chevron_left`, `ic_chevron_right`, `ic_date_range` | `MonthGrid` and Calendar header |
| `ic_save`, `ic_share`, `ic_restore`, `ic_warning`, `ic_lock`, `ic_password`, `ic_fingerprint`, `ic_screenshot_monitor`, `ic_enhanced_encryption`, `ic_info`, `ic_description`, `ic_palette`, `ic_screen_lock_portrait`, `ic_wallpaper`, `ic_apps` | Settings rows (`ic_palette`: the Theme row, DEC-117; `ic_screen_lock_portrait` and `ic_wallpaper`: the picture rows, DEC-118; `ic_apps`: the App icon row, DEC-119; path data written offline, visual checks in SPEC T23 for `ic_palette` and T49 for the other three) |
| `ic_key_off` | KeyUnavailable screen |
| `ic_visibility`, `ic_visibility_off` | Show / hide toggle of `PasswordField` (section 8.1) |

### 13.6 Launcher icon, label, splash and window theme

[security.md § 9.1](security.md#91-manifest) leaves these manifest attributes to this document:

| Where | Attribute | Value |
|---|---|---|
| `<application>` | `android:label` | `@string/app_name` |
| `<application>` | `android:icon`, `android:roundIcon` | `@mipmap/ic_launcher`, `@mipmap/ic_launcher_round` (Settings › Apps; unchanged by the App icon setting) |
| `<application>` | `android:resetEnabledSettingsOnAppDataCleared` | `true` (API 33; DEC-119 (3)) |
| `<activity .MainActivity>` | `android:theme` | `@style/Theme.Doro.Starting` |
| `<activity .MainActivity>` | `android:windowSoftInputMode` | `adjustResize` (section 6.13); no intent filter (DEC-119) |
| `<activity-alias .LauncherDefault>` | `android:icon`, `android:roundIcon`, `android:enabled` | `@mipmap/ic_launcher`, `@mipmap/ic_launcher_round`, `true` |
| `<activity-alias .LauncherDoro>` | `android:icon`, `android:roundIcon`, `android:enabled` | `@mipmap/ic_launcher_doro`, `@mipmap/ic_launcher_doro_round`, `false` |

- Launcher icon: an adaptive icon (`res/mipmap-anydpi/ic_launcher.xml` and `ic_launcher_round.xml`; minSdk 28 needs no bitmap fallbacks) with `@drawable/ic_launcher_foreground` (a vector), `@color/ic_launcher_background` and a `<monochrome>` layer `@drawable/ic_launcher_monochrome` for themed icons on API 33+. Until the owner supplies artwork, the foreground is the Material Symbols `sticky_note_2` glyph on the baseline primary color. `R.drawable.ic_app_logo` (gate screens, splash) is the same glyph. The themes leave the launcher icon unchanged; the App icon setting (DEC-119, section 8.20) chooses it: the launcher entries are the two aliases of DEC-119 (3), one enabled at a time. The Doro icon is an adaptive icon (`mipmap-anydpi/ic_launcher_doro.xml` and `_round`): background `@color/ic_launcher_doro_background` `#FFFFFF`, foreground and monochrome PNG layers at mdpi to xxxhdpi cut from `docs/images/doro.png` (the source square (−136, −124)–(872, 884), DEC-119 (12), SPEC T51; generator `dev/icons/make_doro_icon.py`), built in for the owner's phone only and never published (DEC-119 (7)). The gate screens tint the logo in Ark and Doro (section 10.1).
- `Theme.Doro.Starting`: parent `Theme.SplashScreen` (core-splashscreen), `windowSplashScreenBackground` = `@color/window_background`, `windowSplashScreenAnimatedIcon` = `@drawable/ic_launcher_foreground`, `postSplashScreenTheme` = `@style/Theme.Doro`. It stays the manifest's launch theme in every theme (DEC-117 (5)).
- `Theme.Doro.Starting.Ark` and `Theme.Doro.Starting.Doro` (DEC-117 (5)): parent `Theme.Doro.Starting`; `windowSplashScreenBackground` = `@color/ark_background` or `@color/doro_background`; `windowSplashScreenAnimatedIcon` = `@drawable/ic_splash_ark` or `@drawable/ic_splash_doro`. They are not in the manifest. On API 31+ `applyAppearance` passes the chosen one to `SplashScreen.setSplashScreenTheme` (0, `Resources.ID_NULL`, for Default: back to the manifest theme) for the first theme value of each process and on every change, and the system shows it from the next start; core-splashscreen 1.2.0 maps the platform's `android:windowSplashScreen*` attributes to these on v31. The system keeps the style by name, so the two names never change; testing.md L-57 checks them on the release-configured `qa` build.
- `ic_splash_ark` and `ic_splash_doro`: `ic_launcher_foreground` with `android:fillColor` `@color/ark_primary` or `@color/doro_primary` (testing.md I-74).
- `Theme.Doro`: parent `android:Theme.Material.Light.NoActionBar` in `values/` and `android:Theme.Material.NoActionBar` in `values-night/`; `android:windowBackground` = `@color/window_background`. No View-based Material Components dependency is added for this.
- `@color/window_background`: `#FEF7FF` in `values/`, `#141218` in `values-night/`, the `background` of the M3 baseline light and dark schemes, so the window behind the first frame matches the fallback theme. testing.md I-74 pins both values against `lightColorScheme().background` and `darkColorScheme().background` of the pinned material3 (DEC-117; this replaces the Verify at setup). `@color/ark_background`, `@color/ark_primary`, `@color/doro_background` and `@color/doro_primary` hold `ArkLight`'s and `DoroLight`'s `background` and `primary` in `values/` and `ArkDark`'s and `DoroDark`'s in `values-night/` (I-74).
- Runtime (DEC-117 (5)): for every theme value an activity receives, `applyAppearance` sets a `ColorDrawable` of the theme's background as the window background (`@color/window_background` for Default; `ActivityAppearance` builds it with core-ktx's `Int.toDrawable()`, the same `ColorDrawable`), so whatever shows of the window follows the theme without a recreation.

Cold start per API level (DEC-117 (4), (5)):

| API | Before the first app frame | First app frame |
|---|---|---|
| 28–30 | The start window of the manifest theme: Default's colors and glyph in every theme (no API chooses it per start) | In the stored theme (`splashHeld`) |
| 31+ | The system splash in the style the last `setSplashScreenTheme` persisted: the chosen theme from the next start after a choice, the manifest's at the first start after install; one start after DEC-09's reset may still show the earlier theme's. Not observed on API 31–32 (no device, DEC-15) nor yet on HyperOS (testing.md M-34) | In the stored theme |

### 13.7 Motion

- Navigation uses the default `NavDisplay` transitions and predictive back (DEC-01, DEC-13).
- List rows move with `Modifier.animateItem()` (section 3.9). A list that moves to a note just created jumps there without animation, and a newly chosen primary's list starts at its top without one (section 3.11); the tab re-tap scroll animates (section 2.1). Sheets, dialogs, menus and the snackbar use their M3 defaults.
- No custom animation is longer than 300 ms. The system "Remove animations" setting is honored automatically (animator duration scale 0).

### 13.8 Background pictures (DEC-118)

FF-17, designed 2026-11-29 (DEC-118) and built by SPEC T41–T43, replaces the spec's "Optional Visual Polish" plan (SP-2).
- Two pictures, each chosen or removed by the user in Settings (section 9.9); the app ships none (the owner's answer (e)). The before-unlock picture shows on the lock, password and Forgot password screens and the opening moment after them, at full strength behind an opaque panel (section 10.1); the after-unlock picture shows behind the lists of the five tabs (section 3.1).
- Both are decorative only, with no semantics, and never drawn behind the editor, Settings, the full-screen pickers or dialogs.
- The veil is the list Scaffold's own `background`, drawn over the picture at `veilAlphaOf(colorScheme)`: 0.88 in light and 0.85 in dark (the picture at 12 % and 15 %), rising in 0.01 steps only when a text role would fall below 4.5:1 or `outline` below 3:1 over the picture's black or white extremes (testing.md I-77). Unselected rows become transparent; everything else stays opaque.
- The copies live in `noBackupFilesDir/pictures/`, screen-sized and without metadata, outside the encrypted database; they never leave the device (DEC-69), and no URI or name is stored in `SettingsStore` ([security.md § 2](security.md#2-security-settings)). Screenshot protection covers them like everything else in the window (DEC-67).

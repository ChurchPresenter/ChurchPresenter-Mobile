# Agent Development Notes - ChurchPresenter Mobile
read CODING_STANDARDS.md

This document tracks coding standards, common patterns, and debugging notes for the ChurchPresenter Mobile (Kotlin Multiplatform Compose) project.

## Coding Standards

### 1. Import Statements
- ❌ **NEVER** use wildcard imports like `import com.church.presenter.churchpresentermobile.model.*`
- ✅ **ALWAYS** use explicit imports for each class/resource
- ❌ **NEVER** use fully-qualified class names in function signatures
- ✅ **ALWAYS** add an import at the top of the file and use the short name

### 2. API Configuration
- ✅ **ALWAYS** store API URLs in constants
- ✅ **ALWAYS** use `const val` for configuration that doesn't change at runtime
- 📍 **Location**: `network/ApiConstants.kt` in `:core-models`

### 3. Where UI comes from — **THEME FIRST, THEN `:composables`, THEN MATERIAL 3, THEN YOUR OWN**

Reach for each source in this order, and only move down when the one above genuinely
has nothing that fits:

1. 🎨 **The theme (`:theme`)** — every color, radius, type style, spacing, size and shadow is
   an `AppTheme` token (see 4a). Never `MaterialTheme.colorScheme`, `MaterialTheme.typography`
   or a literal.
2. 🧱 **The shared components (`:composables`)** — `StandardButton`, `IconButton`, `TextField`,
   `AlertDialog`, `FullScreenDialog`, `BottomSheet`, `DatePickerDialog`, `Card`, `ListRow`,
   `ScreenHeader`, `Toast`… (the folder table is in `composables/AGENT.md`). If one is
   *nearly* right, the fix is an option or a slot on the shared component — ask before
   changing `:composables` — not a copy beside it.
3. 📦 **Material 3 (`androidx.compose.material3.*`)** — for what neither of the above offers,
   styled from `AppTheme` tokens. **Plain text and icons are here**: `:composables` has no
   `Text` or `Icon`, so `material3.Text` and `material3.Icon` are the right ones, in every
   module. Never Material 2, and never a Material component that a shared one already wraps
   (`AlertDialog`, `ModalBottomSheet`, `DatePickerDialog`, `Card`, `Surface`, `TopAppBar`…).
4. 🛠️ **Your own, last** — a foundation-built composable (`Box`, `clickable`) only when nothing
   above fits. If more than one screen needs it, it belongs in `:composables`.

**Text and icons, exactly:**

```kotlin
// ✅ Pass the color as its own argument
Text(service.name, color = AppTheme.colors.text, style = AppTheme.typography.titleSmall)
Icon(vectorResource(IconsRes.drawable.ic_add), contentDescription = null, tint = AppTheme.colors.accent)

// ❌ Foundation calls in place of Text and Icon
BasicText(service.name, style = AppTheme.typography.titleSmall.copy(color = AppTheme.colors.text))
Image(vectorResource(IconsRes.drawable.ic_add), null, colorFilter = ColorFilter.tint(AppTheme.colors.accent))

// ❌ Copying a style only to set its color: wordier, and a new TextStyle for nothing
Text(service.name, style = AppTheme.typography.titleSmall.copy(color = AppTheme.colors.text))
```

**Before hand-building a piece, look for it in `:composables`.** The ones most often missed: a caps
label over a group is `SectionHeader`, an empty list is `EmptyState`, a problem line is
`InlineMessage`.

**Moving code into a module is a move, not a rewrite.** Keep working UI code as it is; change only
what the new module cannot see. If a lint rule seems to demand rewriting working calls, stop and
ask — the rule may be what is wrong.

- ✅ **Slots over strings** where a shared container holds arbitrary content: `BottomSheet`'s
  `body` and `AlertDialog`'s content slot take any composable, and the content arranges,
  pads and scrolls itself.
- ❌ **NEVER** keep a Material component "because it looks a little different": replacing
  means every instance (the shared default size or shadow may change; the kind of control
  does not).

### 4. Icons — **NEVER USE EMOJI OR TEXT AS ICONS**
- ❌ **NEVER** use emoji or Unicode characters as icons (e.g. `Text("⚙")`, `Text("←")`, `Text("🎵")`)
- ❌ **NEVER** use `Text` inside `IconButton` to simulate an icon
- ✅ **ALWAYS** use `Icon(imageVector = vectorResource(IconsRes.drawable.ic_*), contentDescription = "...")` with a real vector asset
- 📦 Icons are vector drawable XML in the `:icons` module, `icons/src/commonMain/composeResources/drawable/`, and it
  holds **only the icons the app uses** — there is no material-icons library. Names are `ic_<name>` for filled
  and `ic_<name>_outlined` for outlined; mirroring in right-to-left layouts is the XML's `android:autoMirrored`.
- ➕ **Adding an icon**: drop its vector XML into that folder (Android Studio *New → Vector Asset*, or a Material
  Symbols download), then `import com.church.presenter.churchpresentermobile.icons.IconsRes` and
  `...icons.ic_<name>`.
- 🗂️ Data that names an icon (`TabSpec`, `SettingsSection`, `CanvasToolSpec`…) holds a `DrawableResource`, like
  labels hold a `StringResource`; call `vectorResource(...)` where it is drawn, since only a composable can.

**Example - WRONG**:
```kotlin
IconButton(onClick = { ... }) {
    Text("⚙", fontSize = 20.sp)   // ❌ emoji as icon
}
IconButton(onClick = { ... }) {
    Text("←", fontSize = 20.sp)   // ❌ text character as icon
}
```

**Example - CORRECT**:
```kotlin
IconButton(onClick = { ... }) {
    Icon(
        imageVector = vectorResource(IconsRes.drawable.ic_settings),
        contentDescription = "Settings",
        tint = AppTheme.colors.text
    )
}
IconButton(onClick = { ... }) {
    Icon(
        imageVector = vectorResource(IconsRes.drawable.ic_arrow_back),   // auto-mirrored in RTL
        contentDescription = "Back",
        tint = AppTheme.colors.text
    )
}
```

### 4a. Design Tokens — **EVERY COLOR, RADIUS, TYPE STYLE, SPACING, SIZE AND SHADOW COMES FROM THE THEME**
- 📦 The tokens live in the `:theme` module (`theme/src/commonMain/.../ui/theme/`), from the
  "ChurchPresenter Mobile Components" design's Foundations page, and are read through the
  **`AppTheme` object** only:

  | Need | Read | Defined in |
  |---|---|---|
  | Color | `AppTheme.colors.text`, `.muted`, `.accent`, `.danger`… | `DesignTokens.kt` (light + dark) |
  | Corner radius | `AppTheme.shapes.radius12`, `.full`, `.radius24Top`; as `Dp`: `AppTheme.radius.radius12` | `Shapes.kt` |
  | Type style | `AppTheme.typography.titleLarge`, `.bodyMedium`, `.labelLarge`, `.caption`, `.overline`… | `AppTypography.kt` |
  | Spacing / padding / gap | `AppTheme.spacing.spacing08`, `.spacing16`… | `Spacing.kt` |
  | Component size | `AppTheme.sizes.size48`, `.size56`, `.size72`… (KDoc says what each is for) | `Spacing.kt` |
  | Shadow | `Modifier.shadow(AppTheme.elevation.level3, shape)`, plus a border in `AppTheme.elevation.hairline` when it isn't null (dark mode) | `AppElevation.kt` |

- 🔢 **Token names are their values**: `spacing08` is 8dp, `radius12` is 12dp, `size72` is 72dp.
- 📘 Adding or changing a token: follow `theme/AGENT.md` (naming, light + dark, contrast, tests).
- ❌ **NEVER** write a literal in a composable: no `Color(0x…)`, no `RoundedCornerShape(12.dp)`,
  no `fontSize = 14.sp` / `fontWeight = …` / `lineHeight = …`, no spacing or padding `n.dp`,
  no `Modifier.shadow(n.dp)`, no Material `tonalElevation`.
- ❌ **NEVER** keep a private copy of a token ("`private val CardRadius = 14.dp`") — that is a
  literal with a name.
- ➕ **The value you need is missing?** Add it to the theme first — both light and dark for a
  color — with a KDoc saying what uses it, then read it from there. Pick the nearest existing step
  before adding one: the scales are short on purpose.
- 🎨 Text color is not part of a type style: pair `AppTheme.typography.*` with
  `AppTheme.colors.text` / `.secondary` / `.muted`.
- 📏 Hairlines (`1.dp` borders/dividers) and one-off geometry inside a drawing (canvas paths,
  slide previews) are not tokens.
- 🖼️ **What keeps its own sizes** is what gets projected or drawn, not the app around it: the canvas
  page (`CanvasPageLooks.kt`), the slide (`StandaloneOutputScreen.kt`), the announcement preview and
  the TV's signage. Any other literal is left over from before the theme: move it when you touch it.

### 5. Type Annotations
- ❌ **AVOID**: `width: androidx.compose.ui.unit.Dp = 120.dp`
- ✅ **PREFER**: `width: Dp = 120.dp` (with proper import)

### 5. ViewModel Ownership — **CRITICAL RULE**
- ❌ **NEVER** pass a ViewModel as a parameter to another composable or class
- ❌ **NEVER** return or expose a ViewModel from a class/function
- ✅ **Each composable/screen owns and creates its own ViewModel(s)**
- ✅ **Pass data via StateFlow/Flow, not the ViewModel itself**
- ✅ **Use typed callbacks for actions** instead of passing the ViewModel

**Example - WRONG**:
```kotlin
// WRONG - ViewModel passed as parameter
@Composable
fun SongsScreen(viewModel: SongsViewModel) { ... }

// WRONG - Returning ViewModel
fun getViewModel(): SongsViewModel { ... }
```

**Example - CORRECT**:
```kotlin
// CORRECT - Each screen owns its ViewModel
@Composable
fun SongsScreen() {
    val viewModel: SongsViewModel = viewModel { SongsViewModel() }
    val songs by viewModel.songs.collectAsState()
    
    SongsTable(
        songs = songs,
        onSongSelect = { viewModel.selectSong(it) }
    )
}
```

### 6. Coroutines and Async Operations
- ✅ **ALWAYS** use `viewModelScope.launch` in ViewModels for background work
- ✅ **ALWAYS** use `LaunchedEffect` in Composables for one-time initialization
- ❌ **NEVER** use `GlobalScope.launch` — it leaks memory and ignores lifecycle
- ✅ **ALWAYS** set loading/error states to inform the user

### 7. Error Handling
- ✅ **ALWAYS** catch exceptions and convert to user-friendly error messages
- ✅ **ALWAYS** expose errors via StateFlow so UI can display them
- ❌ **NEVER** let exceptions crash silently
- ✅ **ALWAYS** call `.onFailure { }` on Result types

**Example**:
```kotlin
private val _error = MutableStateFlow<String?>(null)
val error: StateFlow<String?> = _error.asStateFlow()

try {
    val result = songService.getSongs()
    result.onSuccess { songs ->
        _songs.value = songs
    }.onFailure { exception ->
        _error.value = "Failed to load: ${exception.message}"
    }
} finally {
    _isLoading.value = false
}
```

### 8. Network Requests
- ✅ **ALWAYS** use Ktor HttpClient with proper configuration
- ✅ **ALWAYS** use `runCatching` to wrap network calls
- ✅ **ALWAYS** set loading state before making requests
- ✅ **ALWAYS** clear errors when new requests start
- ❌ **NEVER** make untracked network calls (no loading/error state)

### 9. StateFlow and State Management
- ✅ **ALWAYS** use `MutableStateFlow` for mutable state in ViewModels
- ✅ **ALWAYS** expose as `StateFlow` (read-only) via `.asStateFlow()` method
- ✅ **ALWAYS** use `collectAsState()` in Composables to consume StateFlow
- ✅ **ALWAYS** initialize with sensible defaults (empty lists, false, null, etc.)

**Example**:
```kotlin
// In ViewModel
private val _songs = MutableStateFlow<List<Song>>(emptyList())
val songs: StateFlow<List<Song>> = _songs.asStateFlow()

// In Composable
val songs by viewModel.songs.collectAsState()
```

## Project Structure

### Multiplatform Targets
- **Android**: Main platform
- **iOS**: Supported via CocoaPods bridge
- **Web**: JavaScript/WebAssembly support (browser)
- **Common**: Shared Kotlin code in `commonMain/`

### Modules
Each folder with a `build.gradle.kts` is a module, named for what it does. Its `AGENT.md` says what it is
for, how to enter it and what its rules are: **read it before working in that module**. Which module may
depend on which is in "Layers" below.

| Layer | Module | For |
|---|---|---|
| foundation | [`composables`](composables/AGENT.md) | the shared components |
| foundation | [`core-models`](core-models/AGENT.md) | the app's plain data and the logic over it |
| foundation | [`detekt-rules`](detekt-rules/AGENT.md) | the build's own lint rules |
| foundation | [`diagnostics`](diagnostics/AGENT.md) | logging, crash reporting and platform basics |
| foundation | [`icons`](icons/AGENT.md) | the app's icons |
| foundation | [`settings`](settings/AGENT.md) | what the operator chose, and where it is kept |
| foundation | [`shared-ui`](shared-ui/AGENT.md) | UI helpers that several screens share |
| foundation | [`signage-core`](signage-core/AGENT.md) | the signage players' protocol |
| foundation | [`song-chords`](song-chords/AGENT.md) | finding chords in lyrics |
| foundation | [`strings`](strings/AGENT.md) | every word the app shows, in every language |
| foundation | [`telemetry`](telemetry/AGENT.md) | analytics and remote config |
| foundation | [`theme`](theme/AGENT.md) | the design tokens |
| engine | [`bible-formats`](bible-formats/AGENT.md) | reading and writing Bible files |
| engine | [`calendar-core`](calendar-core/AGENT.md) | planned services, their timing and their sync |
| engine | [`desktop-link`](desktop-link/AGENT.md) | the live connection to the desktop |
| engine | [`file-store`](file-store/AGENT.md) | whole documents kept on the device |
| engine | [`http-client`](http-client/AGENT.md) | building HTTP clients |
| engine | [`local-content`](local-content/AGENT.md) | songs, notices, Bibles and the running order on this device |
| engine | [`media-engine`](media-engine/AGENT.md) | storing and reading this phone's photos, videos and music |
| engine | [`standalone-engine`](standalone-engine/AGENT.md) | what is being presented without a desktop |
| feature | [`announcements`](announcements/AGENT.md) | the Announcements tab |
| feature | [`bible`](bible/AGENT.md) | the Bible tab |
| feature | [`bible-library`](bible-library/AGENT.md) | getting and managing the Bibles on this device |
| feature | [`calendar`](calendar/AGENT.md) | the calendar tab |
| feature | [`canvas`](canvas/AGENT.md) | the drawing canvas |
| feature | [`contact`](contact/AGENT.md) | Contact us |
| feature | [`desktop-media`](desktop-media/AGENT.md) | the Media tab: playing on the desktop |
| feature | [`dictionary`](dictionary/AGENT.md) | the Strong's dictionary |
| feature | [`navigation`](navigation/AGENT.md) | the tabs, the More launcher and the mode badge |
| feature | [`qa`](qa/AGENT.md) | the Q&A tool |
| feature | [`qr-scanner`](qr-scanner/AGENT.md) | scanning a QR code |
| feature | [`schedule`](schedule/AGENT.md) | the schedule drawer |
| feature | [`setup`](setup/AGENT.md) | the splash, the mode picker and connecting |
| feature | [`slides`](slides/AGENT.md) | the Pictures and Presentation tabs |
| feature | [`song-library`](song-library/AGENT.md) | the Library tab |
| feature | [`songs`](songs/AGENT.md) | the Songs tab |
| feature | [`statistics`](statistics/AGENT.md) | the CCLI report |
| feature | [`tv`](tv/AGENT.md) | the app on a TV |
| feature | [`web`](web/AGENT.md) | the Web tool |
| output | [`live-output`](live-output/AGENT.md) | the slide the room sees, and how it gets to a screen |
| output | [`presentation-service`](presentation-service/AGENT.md) | keeping the phone serving while it presents |
| integration | [`live-controls`](live-controls/AGENT.md) | the live bar and display settings in standalone mode |
| integration | [`local-media`](local-media/AGENT.md) | the screens for this phone's photos, videos and music |
| integration | [`settings-pages`](settings-pages/AGENT.md) | the settings sheet |
| app | [`composeApp`](composeApp/AGENT.md) | the app: its entry points and shell |

Every module keeps its code under the same packages, `com.church.presenter.churchpresentermobile.` and then:

| Package | Holds |
|---|---|
| `model/` | plain data |
| `network/` | services that talk to the desktop or the web |
| `viewmodel/` | view models |
| `ui/` | composables |

A package is shared by several modules and says nothing about which one a file is in. Don't rename one to match.

### Module agent files
Every module has an `AGENT.md`, and a `CLAUDE.md` holding only `@AGENT.md`. They all have the same shape:

```markdown
# `:module-name`

What it does, in one to three sentences.

**Layer:** feature

## Entry points
| Name | Kind | What it is for |        <- the public composables, classes and functions others call

## What's inside
| Where | What it holds |                <- files or groups of files

## Rules
- **The rule.** Why, if it is not obvious.

## Tests
| Source set | What it covers |       <- screenshot tests get their own row, and the command that runs them
```

- ✅ **Describe this module only.** What another module does, who calls this one, and where the code used to
  live don't belong. Something handed in from outside is "a slot" or "passed in", without naming who fills it.
- ✅ **What is true of every module goes here, once**, not in each file: layers, coverage floors, CI, how to record
  screenshots.
- ✅ **A new module gets a row in the table above**: its link and a few words. Everything else stays in its own file.
- ✅ **Change it with the code.** A new or renamed entry point, file or rule updates the file in the same commit.

### File Naming Convention
- **Models**: `Song.kt` (singular, PascalCase)
- **Services**: `SongService.kt`, `BibleService.kt` (singular + "Service")
- **ViewModels**: `SongsViewModel.kt`, `ScheduleViewModel.kt` ("ViewModel" last)
- **UI**: `SongsScreen.kt`, `ScheduleDrawer.kt` (PascalCase, descriptive)
- **Constants**: `ApiConstants.kt`, `UiConstants.kt`

## Debugging Guidelines

### When Adding Debug Logs
1. ✅ **ALWAYS** keep logs until the fix is confirmed working
2. ✅ **ASK** before removing logs if uncertain whether they're needed
3. ✅ **DOCUMENT** what was learned from the logs in this file

### Common Issues and Solutions

**Issue**: Network requests time out or fail
- **Check**: Is the desktop's server on, and is the device on the same network?
- **Check**: Do Settings → Server's host and port match the desktop's?

**Issue**: Composable not updating when state changes
- **Check**: Is state exposed via `StateFlow`?
- **Check**: Are you using `.collectAsState()` to consume it in Composable?
- **Check**: Is the state being mutated correctly (e.g., `_songs.value = newList`)?
- **Fix**: Make sure every state change is assigned to `.value` property

## Dependencies

Every version is in `gradle/libs.versions.toml`; look there, never in a document. A module adds a library
through the catalog (`libs.…`).

## Platform-Specific Notes

### Android
- The SDK versions are in `gradle/libs.versions.toml`
- Ktor runs on OkHttp

### iOS
- Targets: ARM64 + Simulator ARM64
- Framework: `ComposeApp` (static)
- Ktor runs on Darwin

### Web
- JavaScript and WebAssembly, in the browser
- CORS applies: the desktop has to allow the page's origin

## Build conventions, layers and CI — the same as the desktop app

### Build conventions live in `build-logic/`
What every module's build file used to repeat is a convention plugin (`cp.*`),
applied in the module's own `plugins { }` block, named as the desktop's are:

| Plugin | Gives a module |
|---|---|
| `cp.detekt` | detekt on the shared `config/detekt/detekt.yml` and baseline, with ktlint formatting and `:detekt-rules` |
| `cp.coverage-floors` | the JaCoCo floor: **85% on all six counters**; every module meets it, the app included |
| `cp.kmp-coverage` | for a KMP module: `jacocoTestCoverageVerification` over the module's own `jacocoTestReport` |
| `cp.test` | for a JVM module: JUnit Platform, a 10-minute timeout, the JaCoCo report and floor |
| `cp.kmp-module` | a whole KMP library: the five targets, the Android library settings, `cp.detekt`, and the JVM + Android `jacocoTestReport` held to the floor. The namespace is `…churchpresentermobile.<module>` |

- ✅ A new KMP module applies `cp.kmp-module` (see `theme/` and `diagnostics/`);
  a JVM one applies `cp.detekt` and `cp.test`. Do not re-declare targets, a
  detekt block or a verification task in a module.
- 📊 `./gradlew coverageFloors` prints every module's floor as CSV; the
  pull-request coverage table reads it, so the number shown is the one enforced.

### Layers
Every module has a layer in `config/architecture/layers.properties` —
foundation, engine, feature, output, integration, app — and
`./gradlew checkModuleLayers` (a CI step) fails on a dependency the layers do not
allow: a foundation module depends only on foundation, a feature never on
another feature. `config/architecture/allowed-edges.txt` is empty and stays
empty; ask before adding a line. A new module gets its layer on purpose — one
missing from the file fails the check.

### CI: one required check, `test`
`.github/workflows/tests.yml`, shaped like the desktop's `test.yml`. Side by side:
`offline-assets`, `detekt` (with `checkModuleLayers`), `js-tests`, `app`
(`composeApp`'s suites and floor, on every change), `modules`, `changed-tests`
and `screenshots`. Then `test` posts the failing tests, each module's unit
and screenshot test counts (`.github/ci/test_table.py`) and the coverage table on
the pull request, lists every job's result, and
passes only if every job passed or was deliberately skipped. `test` is the check
main requires, so a job added to the workflow is gated without touching branch
protection — add it to `test`'s `needs`.

- 🎯 **Only affected modules run.** `prepare` reads `./gradlew moduleGraph` and
  the changed files (`.github/ci/affected_modules.py`): a module runs when a
  file in its folder changed, or in a module it depends on, transitively. The
  root build, the version catalog, `build-logic/` and the wrapper run everything.
- ➕ **A new module with tests is a row in `.github/ci/plan_ci.py`** — its
  directory, check name, CI minutes and tasks (its `jacocoTestCoverageVerification`).
  Until it has one, the run warns that its tests never run.
- 🔁 **Changed tests run three times in a row** (`changed-tests`,
  `.github/ci/changed_tests.py`): every test class a PR adds or edits, on the
  task that runs its source set on the JVM — `commonTest`/`jvmTest` → `jvmTest`,
  `androidUnitTest` → `testDebugUnitTest`, `test` → `test`. A flaky test fails
  here before it merges.
- 🧪 The CI scripts have their own tests: `python3 -m unittest discover -s .github/ci`
  (`prepare` runs them first).

`dependencies` (dependency review; needs the repository's dependency graph
enabled), `translations.yml` (advisory) and the Dependabot setup are the
desktop's, ported.

## Static analysis (detekt)

Every module runs the desktop app's ruleset: `./gradlew detekt`. Besides
detekt's own rules that is:
- **ktlint formatting** (`formatting:` in `detekt.yml`): whitespace, blank
  lines, unused imports. All auto-correctable: `./gradlew detekt --auto-correct`.
- **`:detekt-rules`**, the build's own rules, copied from the desktop:
  `HardcodedUserText` (a literal handed to `Text` or a `contentDescription`) and
  `BlockingCallOnEventThread` (disk, network, decode or sleep inside a
  composable). See `detekt-rules/AGENT.md`.

### NEVER add a detekt baseline entry — fix the finding

`config/detekt/baseline.xml` exempts findings that predate the gate. It is a
record of debt, not a place to put new debt.

- 🚫 **NEVER** add an entry to the baseline, and never run
  `./gradlew :composeApp:detektBaseline` to make a build green. A regenerated
  baseline silently absorbs every new finding along with the one you were
  looking at.
- ⚠️ **A baseline entry is keyed on the full function signature.** Adding a
  parameter to a baselined function therefore "un-baselines" it, and the old
  finding reappears as if it were new. That is not licence to re-baseline it:
  fix it, or leave the function at least no longer than you found it.
- ✅ **ALWAYS** fix the finding instead. `LongMethod` on a Compose coordinator
  is nearly always real — extract the layout into a private composable, the
  effects into a named one, and the screen reads better for it. See
  `BibleScreen`, whose two arrangements and four effects each became their own
  function.
- ✅ **A file over the `TooManyFunctions` threshold usually wants splitting**,
  not exempting — the Present layouts moved to a file of their own and
  the tab specs to `TabSpec.kt`, and both files are easier to find things in.
- 📉 **The number only ever goes down.** If a change removes entries, say so;
  if it cannot avoid adding one, that is a conversation, not a commit.

## Testing Notes

### Coverage: NEVER lower the bar to meet the code — **ASK FIRST**

Coverage is measured with **JaCoCo** in every module (`./gradlew jacocoTestCoverageVerification`).
The app's report: `composeApp/build/reports/jacoco/jacocoTestReport/html/index.html`.

- 🚫 **NEVER** lower a coverage floor — the 85% default in
  `build-logic/src/main/kotlin/cp.coverage-floors.gradle.kts`, or a module's
  `extra["coverageFloors"]` — without explicit permission. Not to make a build
  green, not "temporarily". Raising one is always fine.
- 🚫 **NEVER** add an `exclude(...)` to `jacocoTestReport`'s `classDirectories`
  without explicit permission — no packages, no class patterns.
- ✅ **ALWAYS** raise the number by adding tests. If coverage is below the floor,
  the answer is more tests or a conversation — never a wider exclusion.
- 📉 **Why**: the exclusion list once hid 64% of the source, and the reported figure
  was 91% over 3,292 hand-picked lines. Measured honestly over the whole module the
  same suite gives ~29% of 15,688 lines. An exclusion does not improve anything; it
  only stops the number describing the code.
- 💬 If a gate genuinely cannot be met, say so and let the owner decide. Do not
  quietly adjust the gate.

### Unit Testing
- Tests live in the module whose code they test; the table at the end of this section says which source set.
- Fake the service for a ViewModel test, through the `serviceFactory` it takes.
- Shared test helpers (`testutil/`, `ui/UiHarness.kt`, `screenshot/Screenshots.kt`) are copied into each module
  that needs them, because Kotlin Multiplatform has no test-fixtures source set. Change every copy together.

### Reach for a seam before declaring code untestable

If something cannot be tested as written, **change the code so it can be** —
widening visibility or extracting the logic is nearly always the right trade.

- ✅ **PREFER** `internal` over `private` when a test needs to reach it. `internal`
  is still invisible to the rest of the app, and the test source set already sees it.
- ✅ **PREFER** pulling the decision out of the plumbing: move the part that can be
  wrong into an `internal fun` that takes plain values and returns a plain value,
  and leave the untestable framework call as a one-line caller of it.
- ✅ **PREFER** injecting a collaborator with a default — the `serviceFactory` /
  `uploadClient` / `WsSender` seams already in this codebase — over reaching for a
  mocking framework.
- 📈 **Why**: covering thirty lines of real logic and leaving one framework call
  uncovered beats leaving all thirty-one uncovered because the last one needs an
  emulator. The line you cannot reach is usually `manager.notify(...)` or
  `Bitmap.createScaledBitmap(...)` — plumbing, not behaviour.
- 💬 Say so in a KDoc when visibility was widened purely for a test
  (see `FirebasePushService`), so the next reader does not "tidy" it back.
- ✅ **MockK is available** in `androidUnitTest` (`libs.mockk`) for what no seam can
  reach: the final, inert framework classes the stub `android.jar` leaves behind —
  `PowerManager`, `WifiManager`, `BitmapFactory`, `RemoteMessage`,
  `FirebaseRemoteConfig`, the Play Core `Task` API. `spyk(service,
  recordPrivateCalls = true)` also lets a real method run with only its one
  untestable call stubbed out. Unlike Robolectric it instruments **only** the
  classes it is asked to mock, so the code under test still reports real JaCoCo
  coverage. Not available in `commonTest` — it is JVM-only.
- ❌ **STILL NEVER** reach for Robolectric to make a test run, and never widen the
  coverage exclusions or lower the floor instead (see the section above).

**Example** — `android.jar` is stubbed in unit tests, so a `Notification.Builder`
chain cannot run. Extracting the choice it encodes still covers the behaviour:

```kotlin
// Untestable: needs a real Context and a real Builder.
private fun buildNotification(url: String?): Notification = ...

// Testable: the decision the notification actually encodes.
internal fun notificationText(url: String?, fallback: String): String =
    url?.takeIf { it.isNotBlank() } ?: fallback
```

### Compose UI tests: assert what the operator can see and do

A Compose test that only checks a screen renders is a coverage figure, not a
test. Assert the things a change can actually break:

- 📝 **Text** — the words on screen, including the ones derived from data
  (`song.displayTitle`, a notice's first line). `onNodeWithText`, `hasText`.
- 👁️ **Visibility** — that a row, hint or dialog is *there*, and equally that it
  is **not**: an empty-state hint with content behind it, a confirmation that
  never appeared, a chip shown for a feature the device does not have.
- 🔤 **Content description** — every `Icon` has one (see the icons rule above),
  and it is the only label a screen-reader user gets.
  `onNodeWithContentDescription`.
- 👆 **Click actions** — that tapping reaches the right callback *with the right
  argument*. Two rows on screen and the callback carrying the first one's id is
  a real bug that a "does it render" test never sees.
- 🎚️ **State** — enabled/disabled (`assertIsEnabled`, `assertIsNotEnabled`),
  selected, checked, expanded. A disabled `Modifier.clickable` **still publishes
  a click action**, so counting clickable nodes cannot tell you whether a button
  is pressable — read the node's state.
- 🔁 **The effect** — where a screen writes through to a repository or a sender,
  assert on *that*, not on the composable. "The song is gone from the
  repository" beats "a dialog closed".

❌ **Do NOT** assert on pixels, colour, spacing or font in these tests. Layout
and appearance belong to the screenshot suite (below), and a hand-written
assertion about a `dp` value is a test that fails on every design tweak while
catching nothing.

### Screenshot tests: Roborazzi, on the JVM target

Golden-image tests live in a module's `src/jvmTest/.../screenshot/`, and the images they are compared against in
its `screenshots/` folder, committed. The commands below are the app's; another module's name works the same.

```bash
./gradlew :composeApp:screenshotTest -Precord   # (re)write the goldens
./gradlew :composeApp:screenshotTest            # verify against them
```

- 📸 **Every capture goes through `screenshot(name) { … }`** (`screenshot/Screenshots.kt`),
  which frames the subject identically everywhere: the app theme, a fixed width,
  a real background — and takes the picture **once per theme**, writing
  `<name>__light.png` and `<name>__dark.png`. A test that called
  `captureRoboImage` directly would produce a golden nobody else's is comparable
  with.
- 🏷️ **The name is the subject AND the state** — `content-actions__held`, not
  `content-actions`. One file per state is the whole point, and a colliding name
  silently overwrites another test's golden.
- 📁 **The subject becomes the folder**: `pictures__empty-folder` is written to
  `screenshots/pictures/empty-folder__light.png`. Nothing to declare and nothing
  to keep in step — a state cannot end up filed away from its siblings, and the
  directory reads as one folder per thing instead of hundreds of loose PNGs.
  `screenshot()` rejects a name without `__` for that reason.
- 🏠 **A composable's screenshot tests live in the module it is in**, beside its other tests, with the images in
  that module's `screenshots/`. Moving a composable moves them too. `:composeApp` keeps only those of its own
  shell and of screens put together from several modules.
- 🎭 **Cover every state, not just the composable.** Loading, error, empty,
  populated, filtered, selected, standalone-vs-remote. A single "it renders"
  golden is a screenshot, not a test.
- ❌ **NEVER Robolectric** — the rule below still stands. Roborazzi's
  **`roborazzi-compose-desktop`** artifact captures the Skia surface that
  `runComposeUiTest` already renders on, so the goldens come from the same
  runtime as the behavioural UI tests and JaCoCo is untouched.
- 🚫 **`screenshotTest` is the only run that executes them.** They are filtered
  out of `jvmTest`, `testDebugUnitTest` and both browser runs — they assert
  nothing about behaviour and no gate should pay for them.
- ⚙️ **Roborazzi is driven by system properties read inside the test JVM.**
  `-Droborazzi.test.record=true` on the command line sets it on the Gradle
  *daemon*, where the runner never sees it and every capture silently does
  nothing; the task forwards them explicitly. For the same class of reason the
  goldens are declared as a task **input** in verify mode — without that, editing
  a PNG leaves the task `UP-TO-DATE` and the run that was supposed to catch the
  difference never happens.
- 🚦 **CI gates on them, so a branch with an unreviewed visual change cannot
  merge.** The `Screenshots (Roborazzi)` job in `.github/workflows/tests.yml`
  runs the verify, and uploads `<name>_actual.png` and a side-by-side
  `<name>_compare.png` for every failure as the `screenshot-diffs` artifact.
- 🖥️ **The committed goldens are LINUX images — record them on the runner, not
  on your machine.** Text does not rasterise identically across operating
  systems, so a macOS `-Precord` produces images that fail on CI even though
  nothing changed. When a change is *meant* to move pixels: run the Tests
  workflow from the Actions tab with **record** ticked, download the
  `screenshots-linux` artifact, unzip it over `composeApp/screenshots/`, and
  commit — which is also how the redesign reaches a reviewer as a diff.
  `-Precord` locally is still the right tool while *writing* a test; just don't
  commit what it draws.
- 🤖 **"Re-record the screenshots" means the CI recipe below, not a local
  `-Precord`.** When asked to re-record, refresh or update the goldens, do this
  from the terminal (the branch must be pushed first — the runner records
  whatever `--ref` points at):

  ```bash
  gh workflow run tests.yml --ref <branch> -f record=true
  gh run list --workflow=tests.yml --branch <branch> --limit 1 --json databaseId   # grab the id
  gh run watch <run-id> --exit-status --interval 30
  gh run download <run-id> -n screenshots-linux -D /tmp/goldens   # refuses to overwrite in place
  cp -R /tmp/goldens/. composeApp/screenshots/
  # modules with goldens of their own upload them separately: composables-screenshots-linux,
  # calendar-screenshots-linux, canvas-screenshots-linux, dictionary-screenshots-linux,
  # qa-screenshots-linux, web-screenshots-linux, announcements-screenshots-linux,
  # setup-screenshots-linux, song-library-screenshots-linux, bible-library-screenshots-linux,
  # statistics-screenshots-linux, slides-screenshots-linux, settings-pages-screenshots-linux,
  # desktop-media-screenshots-linux, schedule-screenshots-linux,
  # contact-screenshots-linux, songs-screenshots-linux, bible-screenshots-linux,
  # live-output-screenshots-linux, local-media-screenshots-linux,
  # live-controls-screenshots-linux, navigation-screenshots-linux
  # -> <module>/screenshots/
  git diff --stat <base-commit> -- composeApp/screenshots   # only the screens you changed should differ
  ```

  Then commit the PNGs. Sanity check before committing — diff against the last
  commit whose goldens came from Linux, not against a Mac-recorded HEAD: if
  screens the branch never touched show as modified, something other than the
  OS is moving pixels and the diff needs a look. **Symptom of getting this wrong**: a CI run where
  ~200 of ~220 screenshot tests fail with `AssertionError at
  RoborazziOptions.common.kt` right after a goldens commit — that is a
  Mac-recorded set, and the fix is to re-record on Linux, never to "fix" the
  screens.
- 🌓 **A screen that applies its own `AppTheme` ignores the harness's theme.**
  `App()` reads `appSettings.themeMode`, and a fresh install is `SYSTEM`, which
  is whatever the recording machine happens to be — so `app__*` came out light
  on Linux and dark on a Mac in dark mode, and both files were the same image.
  Capture each theme separately with the settings seeded to match
  (`AppScreenshotTest.settingsIn`). Cheap check after any record: a `__dark.png`
  whose mean brightness is over 50% is a light capture wearing the wrong name.
- ✅ **`stringResource` DOES resolve on this target**,
  so screens can be captured with their real labels.

### Sample Compose UI test

```kotlin
@OptIn(ExperimentalTestApi::class)
class SearchBoxTest {

    @Test
    fun clearingTheSearchReportsAnEmptyOne() = runComposeUiTest {
        var query = "grace"
        setContent { AppTheme { SearchBox(query, onChange = { query = it }) } }

        onNodeWithTag(SearchTags.CLEAR).performClick()

        assertEquals("", query)
    }
}
```

### Selecting nodes in a Compose test — tag it, don't count it

- ✅ **PREFER a test tag.** Add `Modifier.testTag(...)` to the production
  composable and select with `onNodeWithTag`. Tags are named in one place — see
  `ui/library/LibraryTags.kt`, an `internal object` referenced from both
  sides so a rename cannot drift. A tag is a semantics property; it costs
  nothing at runtime and ships in no view.
- ✅ **Tag per item, not per screen**: `LibraryTags.rowDelete(song.id)` lets a
  test name the row it means, which is how "the callback carried the wrong id"
  becomes catchable.
- ✅ **`performScrollToNode(hasTestTag(...))`** reaches a `LazyColumn` item that
  has not been composed yet. Indices into the semantics tree cannot.
- ✅ **Content the operator typed** — song titles, notice bodies — is matched by
  its **text**, since it is plain data and needs no tag.
- ⚠️ **A tag on a wrapper is not a tag on the text field.** `EditorField` and
  `SearchField` put the caller's modifier on their outer layout, so the
  focus/set-text actions live on a *descendant*. Match
  `hasSetTextAction() and hasAnyAncestor(hasTestTag(tag))` — `LibraryHarness.textField`
  does this.
- ❌ **NEVER select by index** (`onAllNodes(hasClickAction())[3]`). It turns any
  layout change into a failure somewhere unrelated, and it silently starts
  pointing at a different control.
- ✅ **Press with `click(tag)`** (`ui/UiHarness.kt`), which performs the semantics action. `performClick()` taps the
  centre of the node, and a node with no size, or under another, silently gets nothing.
- ⚠️ **The semantics action ignores `enabled`.** It invokes the handler
  directly, so it will "press" a disabled button. To assert something is *not*
  pressable, read the state — `assertIsNotEnabled()` — never try to press it and
  check nothing happened.

### A slow or flaky test is a broken test — fix it when you see it

- ⏱️ **NEVER** leave a test that takes tens of seconds. The suite is run on every
  change; a minute spent waiting is a minute nobody spends reading the failure.
  If a test is slow, find out why before writing another one.
- 🎲 **NEVER** leave a test that passes intermittently. A flaky test is worse than
  no test: it trains everyone to re-run the build instead of reading it.
- ✅ **PREFER** virtual time. `runTest` fakes `delay` and `withTimeout`, so a
  ten-second production timeout costs nothing — see `ServerEventServiceTest`,
  which exercises the three-attempt retry ladder in microseconds.
- ✅ **When a test genuinely needs real time** (a real socket, a real server —
  `runTest`'s clock would expire the timeout before the handshake), use
  `runBlocking` **and give every test a hard budget**, so a stall fails fast
  instead of blocking the suite. `ServerEventServiceLiveTest.liveTest` is the
  pattern:

  ```kotlin
  private fun liveTest(block: suspend CoroutineScope.() -> Unit) =
      runBlocking { withTimeout(TEST_BUDGET_MS) { block() } }
  ```

- ✅ **ALWAYS** await a condition rather than sleeping for one: `flow.first { … }`,
  not `delay(2_000)`. A sleep is either too short (flaky) or too long (slow), and
  usually both on different machines.
- 🔍 **Where to look**: `build/test-results/*/*.xml` carries a `time` per test.
  Sort by it after any change that adds real I/O.
- 📉 **Worked example**: two tests in `ServerEventServiceLiveTest` waited out the
  send path's three ten-second connection timeouts — 60 of the class's 70
  seconds, which read as a hang. Both were already covered on virtual time in
  `ServerEventServiceTest`, so they were deleted and every remaining test given a
  20-second budget: **70s → 6s**.
- ❌ **NEVER** paper over flakiness with a retry, a `Thread.sleep`, or a longer
  timeout. Find the race — it is usually a missing await on the *other* side, as
  with the fake desktop's connection counter, which the client's own "connected"
  flag can beat.

### Where each kind of test runs

| Kind | Source set | Task |
|---|---|---|
| Logic, ViewModels, services | `commonTest` | `:<module>:jvmTest` and `:<module>:testDebugUnitTest`; the app's also run in a browser (`:composeApp:jsBrowserTest`) |
| Compose UI (`runComposeUiTest`), real sockets | `jvmTest` | `:<module>:jvmTest` |
| Android's own code, with MockK | `androidUnitTest` | `:<module>:testDebugUnitTest` |
| Golden images | `jvmTest`, `screenshot` package | `:<module>:screenshotTest` (`-Precord` to rewrite) |
| Coverage | — | `:<module>:jacocoTestCoverageVerification`, over both unit-test runs |

- **Compose UI tests live in `jvmTest`, not `commonTest`.** They need a Skia surface, which the JVM target has
  and the Android and js test runs do not. They count towards coverage.
- ❌ **NEVER** add Robolectric to run Compose tests. Compose Multiplatform does not
  need it, and Robolectric's instrumenting classloader defeats JaCoCo — the tests
  pass while the code they exercise still reports 0% covered.
- ⚠️ A ViewModel test that creates a ViewModel inside `runVmTest` must
  `tearDown(vm)` in a `finally` (see `testutil/CoroutineTest.kt`). Without it a
  coroutine can resume after `resetMain()` and fail an unrelated later test with
  "Dispatchers.Main was accessed when the platform dispatcher was absent".

### Manual Testing on Android
1. Build: `./gradlew build`
2. Run: `./gradlew installDebug && adb shell am start -n com.church.presenter.churchpresentermobile/.MainActivity`
3. Check: Open Settings → Server on desktop app, verify IP and port
4. Verify: Navigate to Songs tab on mobile, should load and display table

### Manual Testing on iOS (via Xcode)
1. Open `iosApp/iosApp.xcworkspace` in Xcode  ← **always use .xcworkspace, not .xcodeproj** (CocoaPods requires it)
2. Select `iosApp` scheme and device/simulator
3. Build and run (⌘R)
4. Verify songs display in table format

## Performance Tips

- Use `LazyColumn` for large lists, with a stable `key` for each row
- Pass a composable only what it draws, so a change elsewhere does not redraw it

## Common Git Commands

```bash
# View recent changes
git log --oneline -10

# Check what changed
git status

# Add files
git add .

# Commit changes
git commit -m "Say what changed"

# Push to remote
git push

# Pull latest
git pull
```

## Resources

- **Ktor Documentation**: https://ktor.io/docs/client.html
- **Compose Multiplatform**: https://www.jetbrains.com/help/kotlin-multiplatform-dev/
- **Kotlinx Serialization**: https://github.com/Kotlin/kotlinx.serialization
- **Material3 Docs**: https://developer.android.com/develop/ui/compose/designsystems/material3
- **Android Docs**: https://developer.android.com/docs

## Document Purpose

This is an **AGENT-ONLY** document for AI agents working on ChurchPresenter Mobile. It helps:
- Remember coding standards across sessions
- Avoid repeating mistakes
- Document solutions for similar issues
- Track implementation progress and status

The user should not need to read this document, but it's available as a reference if needed.

## Related Projects

- **ChurchPresenter Desktop**: https://github.com/ChurchPresenter/ChurchPresenter
  - Contains backend server (`CompanionServer.kt`)
  - Hosts Songs, Bible, and Schedule APIs
  - Server runs on port 8765 by default

- **This Mobile App**: ChurchPresenterMobile
  - Kotlin Multiplatform Compose client
  - Connects to ChurchPresenter Desktop companion API
  - Supports Android, iOS, and Web platforms


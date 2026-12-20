# Agent Notes — `:settings`

What the operator chose, and where it is kept. Named after the desktop's `:settings` (its
settings *pages* are `:settings-pages`, as the desktop's are `:app-settings`). The
repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what
is particular to this module.

## What lives here

| File | Holds |
|---|---|
| `model/AppSettings.kt` | every persisted choice — server address and key, device id, app mode, theme, telemetry, saved blobs — and `expect fun createSettingsStorage()` / `resolveDefaultHost()` |
| `model/SettingsStorage.*.kt` | the store per platform: SharedPreferences (Android), NSUserDefaults (iOS), localStorage (js, wasmJs), memory (JVM test host); on Android also `initSettingsContext` / `getAppContext` and the emulator check |
| `model/AppModeHolder.kt` | the app mode as a `StateFlow`, written through `AppSettings` |
| `model/DesktopAddress.kt` | validating and saving the desktop's address |
| `model/PlatformCapabilities*.kt` | what this platform can do — standalone, an embedded server, an external display, which mirroring route — which `AppSettings` consults so a build never stores a mode it cannot run |
| `util/ReviewPrompt.kt` | when the in-app review prompt is due, counted in go-lives; Swift asks it at launch (`iOSApp.swift`), so the app's framework exports this module |
| `present/SlideshowTimes.kt` | the picture times on offer and the default one |

The packages are the ones these files had in `:composeApp` (`…churchpresentermobile.model`,
`.present` and `.util`), so moving them changed no call site. Keep them.

## Rules

- **Foundation layer.** It depends on `:core-models` (the types it stores — `AppMode`,
  `ThemeMode`, `TvSource`, `ApiConstants`' defaults) and `:diagnostics` (logging, the Android
  `Context`). Nothing above — not even `:theme`: that would pull Compose and Skia into a module
  with no UI, and into its browser tests.
- **Keys are forever.** A `KEY_*` string is what is already on every installed device. Renaming
  one silently resets that choice for every user; add a migration instead (see the host/port
  migration in `AppSettings`). `KEY_TELEMETRY_ENABLED` is also read by Swift (`iOSApp.swift`)
  before Kotlin starts — keep the two in step.
- **No screens here.** The settings UI is `:settings-pages`.
- **Test helpers are copied, not shared.** `InMemorySettingsStorage` (commonTest) and
  `RecordingContext` / `FakePreferences` (androidUnitTest) have twins in
  `composeApp/src/*Test/…/testutil` (Kotlin Multiplatform has no test-fixtures source set).
  Change both together.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | every setting's default and round trip, the migrations, the app-mode holder, desktop-address validation, when the review prompt is due |
| `androidUnitTest` | the SharedPreferences store over `FakePreferences` |

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Settings` row in `.github/ci/plan_ci.py`.

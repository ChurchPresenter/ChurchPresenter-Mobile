# `:settings`

What the operator chose, and where it is kept.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `AppSettings` | Class | every persisted choice |
| `AppModeHolder` | Object | the app mode as a flow; set the mode through it |
| `DesktopAddress` | Object | checks and saves the desktop's address |
| `DeepLinkHandler` | Object | an address from a link or a scanned code |
| `supportsStandalone` | Value | what this platform can do; the other capabilities are beside it |
| `ReviewPrompt` | Object | when the in-app review prompt is due |
| `initSettingsContext` | Function | Android: call once before the first `AppSettings` |

## What's inside

| Where | What it holds |
|---|---|
| `model/AppSettings.kt` | every persisted choice — server address and key, device id, app mode, theme, telemetry, saved blobs — and `expect fun createSettingsStorage()` / `resolveDefaultHost()` |
| `model/SettingsStorage.*.kt` | the store per platform: SharedPreferences (Android: one file that is backed up, one that is not), NSUserDefaults (iOS), localStorage (js, wasmJs), memory (JVM test host); on Android also `initSettingsContext` / `getAppContext` and the emulator check |
| `model/AppModeHolder.kt` | the app mode as a `StateFlow`, written through `AppSettings` |
| `model/DesktopAddress.kt` | validating and saving the desktop's address |
| `model/PlatformCapabilities*.kt` | what this platform can do — standalone, an embedded server, an external display, which mirroring route — which `AppSettings` consults so a build never stores a mode it cannot run |
| `util/ReviewPrompt.kt` | when the in-app review prompt is due, counted in go-lives; Swift asks it at launch |
| `present/SlideshowTimes.kt` | the picture times on offer and the default one |

## Rules

- **No UI and no Compose**, so that neither reaches this module's browser tests.
- **Keys are forever.** A `KEY_*` string is what is already on every installed device. Renaming one
  silently resets that choice for every user; add a migration instead (see the host/port migration
  in `AppSettings`). `KEY_TELEMETRY_ENABLED` is also read by Swift (`iOSApp.swift`) before Kotlin
  starts — keep the two in step.
- **A secret's key goes in `DEVICE_ONLY_KEYS`** (`AppSettings.kt`): keys, passwords, tokens, and anything
  that contains one. Android keeps those in a preference file of their own, which the app's backup rules
  exclude by name. iOS does not separate them yet.
- **Swift uses this module** (`ReviewPrompt`, at launch), so the app's iOS framework must export it.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | every setting's default and round trip, the migrations, the app-mode holder, desktop-address validation, when the review prompt is due |
| `androidUnitTest` | the SharedPreferences store over `FakePreferences`, and that no secret reaches the backed-up file |

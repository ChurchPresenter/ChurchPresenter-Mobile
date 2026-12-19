# Agent Notes — `:setup`

Everything between opening the app and its first tab: the splash, the mode picker, connecting to the
desktop, and the check of what the desktop allows. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

The desktop has no module of this name; its setup is a dialog in its own app.

## What lives here

| Where | Holds |
|---|---|
| `ui/SetupState.kt` | which step is on screen and what follows it. Start here |
| `ui/SetupScreens.kt` | draws the current step |
| `ui/SplashScreen.kt`, `ui/ModePicker*.kt`, `ui/ModePictures.kt` | the splash and the mode picker, phone and tablet |
| `ui/ConnectSetupScreen.kt`, `ui/CertSetupScreen.kt` | scanning or typing the desktop's address, and trusting its certificate |
| `ui/DesktopAddressFields.kt` | the address form Settings and the sync sheet also show |
| `ui/StatusScreen.kt`, `ui/StatusMetrics.kt` | what the desktop answered and what this device may do |
| `network/StatusService.kt`, `viewmodel/StatusViewModel.kt` | the check itself, which Settings and the Media tab read too |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature. A feature that needs the address form takes it as a slot from the app.
- **The order of the steps is decided in `SetupState` and nowhere else.** `App.kt` asks it for the
  current step; a new step is a `SetupStep` and a branch there, with a test in `SetupStateTest`.
- **The camera is the app's.** Screens use `LocalQrScanner` (`:shared-ui`), which the app provides.
- **This app's version is passed in** (`appVersion`): only the app's build knows it.
- **Nothing opens `CertSetupScreen` today.** It is kept, with its tests, until that is decided.
- **`LocalSplashShown` is for tests only.** The splash draws a few hundred frames, which is slow on
  CI. A test of what comes after it turns it off; one here and one in the app play it.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the order of the steps, the status service and the view models |
| `jvmTest` | the screens (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images, against `setup/screenshots/`; only `:setup:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `setup-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Setup` row in
`.github/ci/plan_ci.py`.

# `:setup`

Everything between opening the app and its first tab: the splash, the mode picker, connecting to the
desktop, and the check of what the desktop allows.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `SetupScreens` | Composable | draws the current step |
| `rememberSetupState` | Composable | which step that is. `SetupState.step` returns null once setup is out of the way |
| `DesktopAddressFields` | Composable | the address form, for other screens too |
| `StatusViewModel` | Class | the check of the desktop; `StatusUiState` is its answer |
| `icon` | Function | a mode's icon; `titleRes` for its name |

## What's inside

| Where | What it holds |
|---|---|
| `ui/SetupState.kt` | which step is on screen and what follows it. Start here |
| `ui/SetupScreens.kt` | draws the current step |
| `ui/SplashScreen.kt`, `ui/ModePicker*.kt`, `ui/ModePictures.kt` | the splash and the mode picker, phone and tablet |
| `ui/ConnectSetupScreen.kt`, `ui/CertSetupScreen.kt` | scanning or typing the desktop's address, and trusting its certificate |
| `ui/DesktopAddressFields.kt` | the address form |
| `ui/StatusScreen.kt`, `ui/StatusMetrics.kt` | what the desktop answered and what this device may do |
| `network/StatusService.kt`, `viewmodel/StatusViewModel.kt` | the check itself |

## Rules

- **The order of the steps is decided in `SetupState` and nowhere else.** A new step is a
  `SetupStep` and a branch there, with a test in `SetupStateTest`.
- **The camera is read from `LocalQrScanner`**, which may be empty.
- **The app's version is passed in** (`appVersion`).
- **Nothing opens `CertSetupScreen` today.** It is kept, with its tests, until that is decided.
- **`LocalSplashShown` is for tests only.** The splash draws a few hundred frames, which is slow on
  CI, so a test of what comes after it turns it off.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the order of the steps, the status service and the view models |
| `jvmTest` | the screens |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: one folder per screen or component |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :setup:screenshotTest` checks them. The committed images are recorded on
  CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

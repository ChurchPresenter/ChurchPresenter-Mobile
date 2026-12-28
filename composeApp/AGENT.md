# `:composeApp`

The app itself: the Android, iOS and web entry points, and the shell that builds the dependencies,
decides where the operator is and puts the screens together.

**Layer:** app

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `App` | Composable | the whole app on every platform |
| `MainActivity` | Class | Android's activity; `ChurchPresenterApp` is its application |
| `mainViewController` | Function | iOS's view controller, called from Swift |
| `main` | Function | the web page's start (`webMain`) |
| `FirebasePushService` | Class | Android: a push message |
| `TvBootReceiver` | Class | Android: opens the app when a TV starts |

## What's inside

| Where | What it holds |
|---|---|
| `App.kt` | puts the files below together, and nothing else |
| `shell/AppDependencies.kt` | what the app is built from: the desktop connection, the two catalogs, and the next two |
| `shell/LocalStores.kt` | everything kept on this device |
| `shell/Presentation.kt`, `PresentationLifecycle.kt` | the slide engine, its media and outputs; and what runs them |
| `shell/DesktopConnection.kt` | pings, pausing the WebSocket, demo mode, the desktop's status |
| `shell/AppNavigation.kt`, `NavigationEffects.kt` | where the operator is; and what keeps tabs, pager and shortcuts in step |
| `shell/DesktopScreens.kt`, `DesktopViewModels.kt` | the screens whose ViewModels must outlive a change of tab; and how each ViewModel is made |
| `shell/AppLayouts.kt`, `AppHeader.kt`, `AppTabs.kt`, `MoreTab.kt`, `AppOverlays.kt`, `AppDrawer.kt`, `LiveControls.kt` | drawing it |
| `AppNavigationRules.kt` | which page a tab is, and the name each screen reports |
| `present/CanvasOutput.kt`, `RemoteCanvasProjector.kt` | the canvas on this device's outputs, and on the desktop's |
| `network/PingReporter.kt` | the launch and connected pings |
| `util/BuildUtils.kt` + actuals | the app's version and build kind |
| `res/xml/backup_rules.xml`, `data_extraction_rules.xml` (Android) | the preference files kept out of backups: up to Android 11, and from 12 |
| `util/AppUpdate.kt`, `AppReview.kt` (Android) | in-app updates and the review prompt |

## Rules

- **Never add state, an effect or a constructor call to `App.kt`.** It goes in the shell file that
  owns it.
- **Dependencies are passed by hand**; there is no injection framework. A new store goes in
  `LocalStores`, a new output in `Presentation.registerOutputs`.
- **A new thing that can be open goes in `AppNavigation`**, so the screen report and Back see it
  too.
- **Never hand a screen `AppDependencies` or `ShellScope`.** Pass it the pieces it uses.
- **An effect's body is a function or a class** (`TabFollower`, `Presentation.run`) that a test can
  call; the `LaunchedEffect` is one line.
- **What only the app knows is passed down**: its version, its build kind and the camera.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | navigation, its rules, and the stores and services the shell joins |
| `jvmTest` | the shell and its parts, whole flows through `App()`, and pushes over a real socket (`PushingDesktop`) |
| `androidUnitTest` | the Android entry points, the backup rules, pushes, updates and the slide outputs |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: one folder per screen or component |

- The whole app is composed in `jvmTest`, where standalone mode is not offered: pass the mode in to
  reach it.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :composeApp:screenshotTest` checks them, and `-Precord`
  rewrites them; "Screenshot tests" in the root `AGENT.md` has the rules.

# Agent Notes — `:diagnostics`

How the app says what happened, and the few platform basics everything else leans on. Named
after the desktop's `:diagnostics`. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| File | Holds |
|---|---|
| `util/Logger.kt` | `Logger.d` / `Logger.e`: logcat on Android, `println` elsewhere |
| `util/CrashReporting.kt` | the crash-reporting facade: Sentry (+ inert Crashlytics) on Android, the Swift Crashlytics bridge on iOS, console stubs on web and JVM |
| `util/ConnectivityErrors.kt` | `isExpectedConnectivityError()`: the failures that are an unreachable server, not a defect, and are never reported |
| `util/SentryConfig.kt` | the Sentry DSN |
| `util/AppContext.kt` (Android) | the application `Context`, for the code with no other way to reach one |
| `util/IosCrashlyticsReporterBridge.kt` (iOS) | the interface Swift implements, and the unhandled-exception hook |
| `Platform.kt` | `getPlatform`, `generateUUID`, `deviceName`, `openUrl`, `storeReviewUrl` |

The packages are the ones these files had in `:composeApp`
(`com.church.presenter.churchpresentermobile` and `…churchpresentermobile.util`), so moving
them changed no call site. Keep them.

## Rules

- **Foundation layer: depends on nothing in this build.** Not on `:composeApp`, not on
  `:strings`. Anything here that needs an app fact takes it as a parameter — the version and
  build type reach Sentry through `CrashReporting.initSentry(context, release, debug)`, called
  by `ChurchPresenterApp`, because only the app's build generates them.
- **The app's build facts stay in the app.** `BuildUtils` (`isDebugBuild`, `appVersion`,
  provenance) reads the app's `BuildConfig` and the sources `:composeApp` generates; it moves
  only when those generators do.
- **`:composeApp` exports this module to the iOS framework** (`export(project(":diagnostics"))`),
  because Swift sets `IosCrashlyticsReporterBridge.shared.reporter`. Without the export the
  class would be renamed in the framework header and `iOSApp.swift` would stop compiling.
- **`initAppContext` is called once, through `initSettingsContext`** in `MainActivity`.
  `getAppContext()` in the app reads the same holder.
- **Nothing here may throw at a caller.** Logging and crash reporting are called from catch
  blocks and from every target, including ones with no backend; every backend call is wrapped
  in `runCatching`.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the connectivity classifier, the crash-reporting and logger stubs, the platform contract |
| `androidUnitTest` | Sentry's configuration and filter, the Crashlytics/Sentry calls, the device name and URL opening (MockK on `Settings.Global`, `SentryAndroid`, `FirebaseCrashlytics`) |

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Diagnostics` row in `.github/ci/plan_ci.py`.

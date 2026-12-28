# `:diagnostics`

How the app says what happened, and the few platform basics everything else leans on.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `Logger` | Object | `d` and `e`, in a debug build only; `enabled` is set by the app |
| `CrashReporting` | Object | reports a failure, and turns reporting on or off |
| `isExpectedConnectivityError` | Function | whether a failure is only an unreachable server |
| `getPlatform` | Function | which platform this is |
| `generateUUID` | Function | a new id |
| `deviceName` | Function | this device's name |
| `openUrl` | Function | opens a page outside the app |
| `initAppContext` | Function | Android: hands over the `Context` that `appContext` returns |

## What's inside

| Where | What it holds |
|---|---|
| `util/Logger.kt` | `Logger.d` / `Logger.e`, silent unless `enabled`: logcat on Android, `println` elsewhere (`Logger.*.kt`) |
| `util/CrashReporting.kt` | the crash-reporting facade: Sentry (+ inert Crashlytics) on Android, the Swift Crashlytics bridge on iOS, console stubs on web and JVM |
| `util/ConnectivityErrors.kt` | `isExpectedConnectivityError()`: the failures that are an unreachable server, not a defect, and are never reported |
| `util/SentryConfig.kt` | the Sentry DSN |
| `util/AppContext.kt` (Android) | the application `Context`, for the code with no other way to reach one |
| `util/IosCrashlyticsReporterBridge.kt` (iOS) | the interface Swift implements, and the unhandled-exception hook |
| `Platform.kt` | `getPlatform`, `generateUUID`, `deviceName`, `openUrl`, `storeReviewUrl` |

## Rules

- **An app fact is a parameter**: the version and build type reach Sentry through
  `CrashReporting.initSentry(context, release, debug)`.
- **Swift uses this module**: it sets `IosCrashlyticsReporterBridge.shared.reporter`, so the app's
  iOS framework must export it. Without that, `iOSApp.swift` stops compiling.
- **A release build logs nothing.** Everything goes through `Logger`, never `println`, `Log` or
  `printStackTrace`; each entry point sets `Logger.enabled` from the build type.
- **No secret in a message, in any build**: no key, password, token or device id, and no address that
  carries one. An exception's message can hold the whole address.
- **`initAppContext` is called once**, before anything reads the context.
- **Nothing here may throw at a caller.** Logging and crash reporting are called from catch blocks
  and from every target, including ones with no backend; every backend call is wrapped in
  `runCatching`.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the connectivity classifier, the crash-reporting and logger stubs, the platform contract |
| `jvmTest` | that the logger is silent until it is turned on |
| `androidUnitTest` | Sentry's configuration and filter, the Crashlytics/Sentry calls, the device name and URL opening (MockK on `Settings.Global`, `SentryAndroid`, `FirebaseCrashlytics`) |

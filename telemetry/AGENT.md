# Agent Notes — `:telemetry`

What the app reports about how it is used, and what it is told from outside. Named after the
desktop's `:telemetry`. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still
apply; this file adds what is particular to this module.

## What lives here

| File | Holds |
|---|---|
| `util/Analytics.kt` | the `Analytics` facade (`logEvent`, `logScreen`, `setEnabled`…), and the names it reports: `AnalyticsEvent`, `AnalyticsScreen`, `AnalyticsParam` |
| `util/Analytics.*.kt` | Firebase Analytics on Android, the Swift bridge on iOS, console stubs on web and JVM |
| `util/IosAnalyticsBridge.kt` (iOS) | the interface Swift implements (`SwiftAnalyticsReporter` in `iOSApp.swift`) |
| `util/RemoteConfig.kt` + actuals | the `RemoteConfig` facade: Firebase Remote Config on Android, the values Swift fetched on iOS, the defaults elsewhere |
| `util/RemoteConfigKeys.kt` | every key read and its default (`RemoteConfigDefaults`) |
| generated `BuildRelay` | the calendar relay's config route, from the `CALENDAR_RELAY_CONFIG_URL` secret (`generateRelayConfig` in this module's build file); empty without it |

The package is `com.church.presenter.churchpresentermobile.util`, the one these files had in
`:composeApp`, so moving them changed no call site. Keep it.

## Rules

- **Foundation layer.** It depends only on `:diagnostics` (the logger). Nothing here knows about
  songs, screens or settings: callers pass names and values in.
- **Names are a contract with the dashboards.** An event, screen or parameter name is what the
  analytics console groups by; renaming one breaks every chart built on it. Add, don't rename.
- **Remote Config keys are shared with Swift.** `iOSApp.swift` sets the same keys and defaults
  before Kotlin runs (`RemoteConfigKeys` / `RemoteConfigDefaults`); change both together.
- **`:composeApp` exports this module to the iOS framework** (`export(project(":telemetry"))`),
  because Swift sets `IosAnalyticsBridge.shared.reporter`. Without it the class is renamed in the
  framework header and `iOSApp.swift` stops compiling.
- **Telemetry never interrupts.** It is called from the middle of ordinary work on every target,
  including those with no backend; nothing here may throw at a caller.
- **The relay secret is read where it is used.** CI's release workflows pass
  `CALENDAR_RELAY_CONFIG_URL` in the environment; any Gradle project can read it, and this one does.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the stubs never throw (`TelemetryStubTest`), the Settings page names (`AnalyticsScreenTest`) |
| `jvmTest` | the JVM remote-config stub's defaults (`RemoteConfigStubTest`) |
| `androidUnitTest` | Firebase Analytics calls and Remote Config's fetch, defaults and fallbacks (MockK) |

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Telemetry` row in `.github/ci/plan_ci.py`.

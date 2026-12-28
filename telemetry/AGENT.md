# `:telemetry`

What the app reports about how it is used, and what it is told from outside.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `Analytics` | Object | logs an event or a screen. The names are `AnalyticsEvent`, `AnalyticsScreen` and `AnalyticsParam` |
| `RemoteConfig` | Object | a value set from outside. The keys are `RemoteConfigKeys`, their defaults `RemoteConfigDefaults` |

## What's inside

| Where | What it holds |
|---|---|
| `util/Analytics.kt` | the `Analytics` facade (`logEvent`, `logScreen`, `setEnabled`…), and the names it reports: `AnalyticsEvent`, `AnalyticsScreen`, `AnalyticsParam` |
| `util/Analytics.*.kt` | Firebase Analytics on Android, the Swift bridge on iOS, console stubs on web and JVM |
| `util/IosAnalyticsBridge.kt` (iOS) | the interface Swift implements (`SwiftAnalyticsReporter` in `iOSApp.swift`) |
| `util/RemoteConfig.kt` + actuals | the `RemoteConfig` facade: Firebase Remote Config on Android, the values Swift fetched on iOS, the defaults elsewhere |
| `util/RemoteConfigKeys.kt` | every key read and its default (`RemoteConfigDefaults`) |
| generated `BuildRelay` | the calendar relay's config route, from the `CALENDAR_RELAY_CONFIG_URL` secret (`generateRelayConfig` in this module's build file); empty without it |

## Rules

- **Names are a contract with the dashboards.** An event, screen or parameter name is what the
  analytics console groups by; renaming one breaks every chart built on it. Add, don't rename.
- **Remote Config keys are shared with Swift.** `iOSApp.swift` sets the same keys and defaults
  before Kotlin runs (`RemoteConfigKeys` / `RemoteConfigDefaults`); change both together.
- **Swift uses this module**: it sets `IosAnalyticsBridge.shared.reporter`, so the app's iOS
  framework must export it. Without that, `iOSApp.swift` stops compiling.
- **Telemetry never interrupts.** It is called from the middle of ordinary work on every target,
  including those with no backend; nothing here may throw at a caller.
- **The relay secret comes from the environment** (`CALENDAR_RELAY_CONFIG_URL`), which CI's release
  workflows set.
- **The privacy switch stops everything Firebase collects here**: `Analytics.setEnabled` turns in-app
  messaging off along with analytics, on Android here and on iOS in `iOSApp.swift`. A Firebase product
  added later that collects on its own goes there too.
- **Callers pass names and values in.** Nothing here knows about songs, screens or settings.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the stubs never throw (`TelemetryStubTest`), the Settings page names (`AnalyticsScreenTest`) |
| `jvmTest` | the JVM remote-config stub's defaults (`RemoteConfigStubTest`) |
| `androidUnitTest` | Firebase Analytics calls, the privacy switch reaching in-app messaging, and Remote Config's fetch, defaults and fallbacks (MockK) |

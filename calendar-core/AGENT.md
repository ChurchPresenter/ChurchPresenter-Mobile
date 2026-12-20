# Agent Notes — `:calendar-core`

The calendar without its screens: the services on the device, the clock a running order is timed
by, and the sealed sync through the relay. Named after the desktop's `:calendar-core`. The
repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is
particular to this module.

## What lives here

| File | Holds |
|---|---|
| `calendar/CalendarRepository.kt` | the calendar document on the device (through `:file-store`) |
| `calendar/CalendarDates.kt`, `DateText.kt`, `ClockText.kt`, `ReferenceText.kt` | dates, weeks and the text shown for them |
| `calendar/RunClock.kt` | when each row of a running order starts, and how long it runs |
| `calendar/ServiceCopy.kt` | copying a service, its rows re-keyed |
| `calendar/sync/CalendarSyncEngine.kt` | pull, merge and push against the relay |
| `calendar/sync/RelayClient.kt`, `RelayWire.kt` | the relay's HTTP API and its wire format |
| `calendar/sync/Sealing.kt` | AES-GCM sealing of what goes through the relay |
| `calendar/sync/RemoteMerge.kt`, `EditOrder.kt`, `Sanitize.kt` | merging remote edits, and cleaning what comes back |
| `calendar/sync/ClientKeySource.kt` | the relay key, from Remote Config |
| `calendar/sync/CalendarSyncTrigger.kt` | when a sync runs |
| `calendar/sync/SongCatalogStore.kt` | the song catalogue the calendar's rows refer to |
| `viewmodel/PlanningSources.kt` | `PlanningSongs` and `PlanningBible`, where the calendar's pickers read songs and passages from; the catalogs implement them |

The packages are the ones these files had in `:composeApp` (`…churchpresentermobile.calendar`,
`.calendar.sync` and `.viewmodel`), so moving them changed no call site. Keep them.

## Rules

- **Engine layer.** It depends on foundation modules (`:core-models`, `:diagnostics`, `:settings`,
  `:telemetry`) and on the engine modules `:file-store` and `:http-client`. Never on a screen or a
  view model: `CalendarViewModel` and `ui/calendar` stay in the app.
- **Crypto providers are the app's.** This module compiles against `cryptography-core`; the
  platform providers (JDK, CryptoKit and CommonCrypto, WebCrypto) are registered by the app, which
  also hashes Bible downloads. The tests add the JDK provider for themselves.
- **What comes back from the relay is untrusted.** Everything goes through `Sanitize` before it
  reaches the document.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the repository, dates and clock, copying, and the whole sync path against a mock relay |

`InMemoryFileStorage` and `InMemorySettingsStorage` in `commonTest/testutil` are copies of the
app's; change both together. Held to the 85% default floor on every counter (`cp.kmp-module`); CI
runs it as the `Calendar core` row in `.github/ci/plan_ci.py`.

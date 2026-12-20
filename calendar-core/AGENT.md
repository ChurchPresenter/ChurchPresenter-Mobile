# `:calendar-core`

The calendar without its screens: the planned services on the device, the clock a running order is
timed by, and the sealed sync through the relay.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `CalendarRepository` | Class | the calendar document: read, edit, save |
| `CalendarSyncEngine` | Class | one sync: pull, merge, push. `SyncStatus` says how it went |
| `CalendarSyncTrigger` | Object | asks for a sync, e.g. after a push message |
| `ClientKeySource` | Class | the relay's key |
| `SongCatalogStore` | Class | the desktop's songbooks as last received |
| `PlanningSongs` | Interface | implement it to offer songs to the planner |
| `PlanningBible` | Interface | implement it to offer passages to the planner |
| `clockedRows` | Function | when each row of a running order starts |
| `copyService` | Function | a service copied to another date; `repeatDates` for a series |
| `parseReference` | Function | a typed Bible reference |
| `monthGridDates` | Function | the dates of a month view; the other date and time helpers are beside it |

## What's inside

| Where | What it holds |
|---|---|
| `calendar/CalendarRepository.kt` | the calendar document on the device |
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

## Rules

- **Crypto providers are supplied from outside.** This module compiles against `cryptography-core`
  only; the tests add the JDK provider for themselves.
- **What comes back from the relay is untrusted.** Everything goes through `Sanitize` before it
  reaches the document.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the repository, dates and clock, copying, and the whole sync path against a mock relay |

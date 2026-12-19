# Agent Notes — `:calendar`

The calendar tab: planned services on a month grid, each with a run of show, and pairing this phone
with the church computer to keep them in sync. Named after the desktop's `:calendar` module. The
repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is
particular to this module.

The plan itself, its file, its dates and the relay sync are `:calendar-core`; this module is what
the operator sees and presses.

## What lives here

| Where | Holds |
|---|---|
| `ui/calendar/CalendarScreen.kt` | the tab, which owns its view model and picks the phone or two-pane arrangement |
| `ui/calendar/` | the month and day panes, the run of show and its rows, the row editor and pickers, the service, copy and sync sheets, the sync line, the test tags (`CalendarTags`, `SheetTags`) |
| `viewmodel/CalendarViewModel.kt` | the planner's state and every edit, grouped as `services`, `rows` and `pairing` |
| `viewmodel/PlanningSources.kt` | `PlanningSongs` and `PlanningBible`, where the pickers read songs and passages from |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **Songs and passages come through `PlanningSongs` and `PlanningBible`.** The app's `SongCatalog`
  and `BibleCatalog` implement them and stay in `:composeApp`, where they choose between the desktop
  and this device.
- **The camera is the app's.** The sync sheet takes a `ScanButton`; the app passes its
  `QrScanButton`, which needs CameraX or AVFoundation and is shared with the connect screens.
- **The wall clock is handed in.** `CalendarSyncView` carries `now`, so a test or golden of the sync
  line is not racing a real clock.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view model (planning, copying, pairing, timed syncs, the pickers' sources) and the plain decisions: dragging a row, timing drafts, the sync line |
| `jvmTest` | the panes, sheets and the whole screen (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images of every state, against `calendar/screenshots/`; only `:calendar:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `calendar-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Calendar` row
in `.github/ci/plan_ci.py`.

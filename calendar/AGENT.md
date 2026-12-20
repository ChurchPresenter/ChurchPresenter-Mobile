# `:calendar`

The calendar tab: planned services on a month grid, each with a run of show, and pairing this phone
with the church computer to keep them in sync.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `CalendarScreen` | Composable | the whole tab, phone or two panes |

## What's inside

| Where | What it holds |
|---|---|
| `ui/calendar/CalendarScreen.kt` | the tab, which owns its view model and picks the phone or two-pane arrangement |
| `ui/calendar/` | the month and day panes, the run of show and its rows, the row editor and pickers, the service, copy and sync sheets, the sync line, the test tags (`CalendarTags`, `SheetTags`) |
| `viewmodel/CalendarViewModel.kt` | the planner's state and every edit, grouped as `services`, `rows` and `pairing` |

## Rules

- **Songs and passages come through `PlanningSongs` and `PlanningBible`**, handed in, so this tab
  never knows where they are kept.
- **The camera is a slot.** The sync sheet takes a `ScanButton`.
- **The wall clock is handed in.** `CalendarSyncView` carries `now`, so a test or golden of the sync
  line is not racing a real clock.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view model (planning, copying, pairing, timed syncs, the pickers' sources) and the plain decisions: dragging a row, timing drafts, the sync line |
| `jvmTest` | the panes, sheets and the whole screen |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `calendar`, `calendar-copy`, `calendar-row`, `calendar-service`, `calendar-sync`, `calendar-timing` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :calendar:screenshotTest` checks them. The committed images are recorded
  on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

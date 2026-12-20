# `:schedule`

The side drawer: the desktop's schedule when there is a desktop, and the phone's own running order
when there is not.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `ScheduleDrawerContent` | Composable | the desktop's schedule |
| `ScheduleViewModel` | Class | its state, reloaded when the desktop says it changed |
| `ServiceOrderDrawerContent` | Composable | the phone's running order |
| `destinationFor` | Function | what a tapped row opens, as a `ScheduleDestination` |

## What's inside

| Where | What it holds |
|---|---|
| `ui/ScheduleDrawer.kt` | the desktop's schedule. Start here |
| `ui/ServiceOrderDrawer.kt` | the phone's running order: reorder, remove, clear |
| `ScheduleDestination.kt` | which tab a tapped row opens, and what it opens on |
| `viewmodel/ScheduleViewModel.kt` | loading, and reloading when the desktop says it changed |
| `network/ScheduleService.kt` | the desktop's `/api/schedule` |

## Rules

- **A row is named, not opened.** `ScheduleDestination` says which tab and what on it; the caller
  does the opening.
- **A row that cannot be opened does nothing.** `ScheduleDestination.NONE` leaves the operator where
  they are, which beats an empty tab.
- **Never throw on a row.** The desktop's rows come in several shapes, and people type the
  references; an unreadable part is skipped.
- **Items the phone cannot drive are not listed**: lower thirds, scenes and canvases.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the destinations, the view model and the service |
| `jvmTest` | the two drawers, and the desktop's pushes over a real socket |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `schedule-drawer`, `service-order` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :schedule:screenshotTest` checks them. The committed images are recorded
  on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

# Agent Notes — `:schedule`

The side drawer: the desktop's **schedule** when there is a desktop, and the phone's own **running
order** when there is not. Named after the desktop's `:schedule`. The repo-wide rules in `../AGENT.md`
and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

**The running order's data is not here.** `ServiceOrder` and the setlist it stores are
`:local-content`'s; the drawer is handed the entries and reports what was pressed.

## What lives here

| Where | Holds |
|---|---|
| `ui/ScheduleDrawer.kt` | the desktop's schedule. Start here |
| `ui/ServiceOrderDrawer.kt` | the phone's running order: reorder, remove, clear |
| `ScheduleDestination.kt` | which tab a tapped row opens, and what it opens on |
| `viewmodel/ScheduleViewModel.kt` | loading, and reloading when the desktop says it changed |
| `network/ScheduleService.kt` | the desktop's `/api/schedule` |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature: a row names a tab through `ScheduleDestination`, and the app does the opening.
- **A row that cannot be opened does nothing.** `ScheduleDestination.NONE` leaves the operator where
  they are, which beats an empty tab.
- **Never throw on a row.** The desktop's rows come in several shapes, and people type the references;
  an unreadable part is skipped.
- **Items the phone cannot drive are not listed**: lower thirds, scenes and canvases.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the destinations, the view model and the service |
| `jvmTest` | the two drawers (they compose, so they need Skia), and the desktop's pushes over a real socket |
| `jvmTest`, `screenshot` package | golden images, against `schedule/screenshots/`; only `:schedule:screenshotTest` runs them |

`AuthenticatedRequestsTest`, which checks every service's headers at once, stays in the app.

`testutil/` and `ui/UiHarness.kt` are copies of other modules'; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `schedule-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Schedule`
row in `.github/ci/plan_ci.py`.

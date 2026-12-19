# Agent Notes — `:statistics`

The CCLI report: what this device projected, when, and the file a church reports it with. The repo-wide
rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to
this module.

**Recording is not here.** The app's `PlayRecorder` decides when something counts as a play. The log is
stored and exported by `:local-content` (`PlayLogRepository`, `CcliExport`), and the sums are
`:core-models`' (`CcliReport`, `ReportActivity`).

## What lives here

| Where | Holds |
|---|---|
| `ui/standalone/CcliReportScreen.kt` | the screen the app opens, its export buttons and the clear question. Start here |
| `ui/standalone/CcliReportFilters.kt` | the range, year, songbook and translation filters |
| `ui/standalone/CcliReportParts.kt`, `CcliReportTable.kt`, `CcliReportChart.kt` | the lists, the tablet's table, the activity chart |
| `viewmodel/CcliReportViewModel.kt` | the filters, the report they give, and the export |

The packages are the ones these files had in `:composeApp`, so moving them changed no import.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **Standalone only.** As a remote, the desktop projects and keeps its own report.
- **Clearing deletes history for good**, so it always asks first.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the view model |
| `jvmTest` | the screen (it composes, so it needs Skia) |
| `jvmTest`, `screenshot` package | golden images, against `statistics/screenshots/`; only `:statistics:screenshotTest` runs them |

Tests fix "today" and the zone (`ReportFixtures`), so dates read the same on every machine.
`testutil/`, `ReportFixtures` and `ui/UiHarness.kt` are copies of other modules'; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `statistics-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Statistics`
row in `.github/ci/plan_ci.py`.

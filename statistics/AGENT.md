# `:statistics`

The CCLI report: what this device projected, when, and the file a church reports it with.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `CcliReportScreen` | Composable | the whole report |

## What's inside

| Where | What it holds |
|---|---|
| `ui/standalone/CcliReportScreen.kt` | the screen the app opens, its export buttons and the clear question. Start here |
| `ui/standalone/CcliReportFilters.kt` | the range, year, songbook and translation filters |
| `ui/standalone/CcliReportParts.kt`, `CcliReportTable.kt`, `CcliReportChart.kt` | the lists, the tablet's table, the activity chart |
| `viewmodel/CcliReportViewModel.kt` | the filters, the report they give, and the export |

## Rules

- **Standalone only.** As a remote, the desktop projects and keeps its own report.
- **Clearing deletes history for good**, so it always asks first.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the view model |
| `jvmTest` | the screen |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `ccli-report` |

- Tests fix "today" and the zone (`ReportFixtures`), so dates read the same on every machine.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :statistics:screenshotTest` checks them. The committed images are recorded
  on CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

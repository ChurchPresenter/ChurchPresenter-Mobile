# Agent Notes — `:core-models`

The app's plain data: what a song, a verse, a schedule item, a slide, a canvas, a calendar
entry or a play log *is*, how each is written on the wire to the desktop and on disk, and the
pure logic over them. Named after the desktop's `:core-models`. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to
this module.

## What lives here

In the packages these files had in `:composeApp` — `…churchpresentermobile.model`, and `.network`
and `.tv` for the two below — so moving them changed no call site. Keep them.

| Area | Files |
|---|---|
| Desktop API shapes (what `/api/*` returns and accepts) | `Song`, `Bible`, `Schedule`, `Presentation`, `Picture`, `Media`, `Website` (and `WebAddress`, a typed address made usable), `Announcement`, `QAModels`, `StrongsEntry`, `ServerStatus`, `ApiException` |
| Slides and how content becomes them | `Slide` (the slide wire protocol), `SlideDeckBuilder`, `SlideBreaks`, `SectionSplit`, `VerseSplit`, `SlideScale`, `SlideThemePresets` |
| The on-device library and its files | `LibraryModels`, `LibraryValidation`, `LibrarySyncState`, `LocalSongAdapter`, `BibleLibrary`, `LocalVideo`, `CpsetDocument` (`.cpset` import/export) |
| The canvas (whiteboard) | `Canvas` (the document), `CanvasTools`, `CanvasPalette`, and the pure geometry: `CanvasPlacing`, `CanvasArrange`, `CanvasEditing`, `CanvasHitTest`, `CanvasRotate`, `CanvasSnap` |
| Planner and reports | `Calendar` (`calendar.json`), `PlayLog`, `CcliReport`, `ReportActivity`, `ReportDates` |
| App-wide enums and events | `AppMode`, `AppTab`, `ToastEvent`, `LearnContent` (the website's blog and tutorials), and `ui/theme/ThemeMode` (light, dark or system — stored by `:settings`, applied by `:theme`) |
| The demo | `DemoData`, the canned songs, verses, decks, pictures and schedule demo mode shows |
| Where the desktop is | `network/ApiConstants` (default host and ports, endpoints, timeouts), `tv/TvSource` (a source a TV can show) |

## Rules

- **Foundation layer.** It depends on `:song-chords` (slides strip chords from lyrics) and on
  libraries only: kotlinx-serialization and kotlinx-datetime, both exposed as `api` because
  the types carry them.
- **Data and pure logic only.** Nothing here reads storage, opens a socket, or draws.
  `AppSettings` and what is persisted through it live in `:settings`, above this module.
- **Wire shapes are a contract with the desktop.** A `@SerialName`, a default or a field's type
  is what the desktop's companion API sends or expects (`CALLBACK_API.md`, `SONGS_API_FEATURE.md`).
  Change one only together with the desktop, and keep the wire tests (`*WireTest`,
  `WireContractTest`, `DesktopContractFieldsTest`) in step.
- **Public means the app uses it.** Declarations stay `internal` unless `:composeApp` calls them;
  the ones that became public in the move are the ones the app's screens and view models call.
- **Test fixtures are copied, not shared.** `CanvasLogicFixtures` and `ReportFixtures` have a twin
  in `composeApp/src/commonTest` (Kotlin Multiplatform has no test-fixtures source set). Change
  both together.

## Tests

`commonTest/model/`: the wire round-trips, the slide/verse splitting, the canvas geometry, the
planner and report maths, and what the defaults are. Held to the 85% default floor on every
counter (`cp.kmp-module`); CI runs it as the `Core models` row in `.github/ci/plan_ci.py`.

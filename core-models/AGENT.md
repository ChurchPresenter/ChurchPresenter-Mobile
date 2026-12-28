# `:core-models`

The app's plain data and the pure logic over it: what the desktop's API sends and takes, slides, the
library, the canvas, the calendar and the reports.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `Song` | Class | a song as the desktop sends it; each API type is in the file named after it |
| `Slide` | Class | what a screen shows: the slide wire protocol |
| `SlideDeckBuilder` | Object | songs, verses and notices as slides |
| `LocalSong` | Class | a song kept on this device |
| `CanvasDocument` | Class | a canvas; `CanvasPlacing`, `CanvasArrange` and the rest edit it |
| `CalendarDocument` | Class | the planned services |
| `CcliReport` | Object | the sums behind the CCLI report |
| `AppMode` | Class | remote, standalone or calendar |
| `AppTab` | Class | the tabs, and `forMode` for which a mode has; `MoreDestination` for the tools under More |
| `ApiConstants` | Object | ports, endpoints, headers and timeouts |
| `DemoData` | Object | what demo mode shows |

## What's inside

| Where | What it holds |
|---|---|
| Desktop API shapes (what `/api/*` returns and accepts) | `Song`, `Bible`, `Schedule`, `Presentation`, `Picture`, `Media`, `Website` (and `WebAddress`, a typed address made usable), `Announcement`, `QAModels`, `StrongsEntry`, `ServerStatus`, `ApiException` |
| Slides and how content becomes them | `Slide` (the slide wire protocol), `SlideDeckBuilder`, `SlideBreaks`, `SectionSplit`, `VerseSplit`, `LongVerses` (how a long verse is split, here or as the desktop does it), `SlideScale`, `SlideThemePresets` |
| The on-device library and its files | `LibraryModels`, `LibraryValidation`, `LibrarySyncState`, `LocalSongAdapter`, `BibleLibrary`, `LocalVideo`, `CpsetDocument` (`.cpset` import/export) |
| The canvas (whiteboard) | `Canvas` (the document), `CanvasTools`, `CanvasPalette`, and the pure geometry: `CanvasPlacing`, `CanvasArrange`, `CanvasEditing`, `CanvasHitTest`, `CanvasRotate`, `CanvasSnap` |
| Planner and reports | `Calendar` (`calendar.json`), `PlayLog`, `CcliReport`, `ReportActivity`, `ReportDates` |
| App-wide enums and events | `AppMode`, `AppTab`, `ToastEvent`, `LearnContent` (the website's blog and tutorials), and `ui/theme/ThemeMode` (light, dark or system) |
| The demo | `DemoData`, the canned songs, verses, decks, pictures and schedule demo mode shows |
| Where the desktop is | `network/ApiConstants` (default host and ports, endpoints, timeouts), `tv/TvSource` (a source a TV can show) |

## Rules

- **Data and pure logic only.** Nothing here reads storage, opens a socket, or draws.
- **Wire shapes are a contract with the desktop.** A `@SerialName`, a default or a field's type is
  what its API sends or expects. Change one only together with the desktop, and keep the wire tests
  (`*WireTest`, `WireContractTest`, `DesktopContractFieldsTest`) in step.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the wire round trips, slide and verse splitting, canvas geometry, the planner and report sums, and what the defaults are |

# `:canvas`

The canvas: a page the operator draws, writes and places pictures on, and can put on the screen.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `CanvasScreen` | Composable | the whole editor. `canProject` is whether Go Live has anywhere to go |
| `CanvasProjection` | Interface | implement it to put a page on a screen |
| `CanvasProjectionRouter` | Class | picks one of two projections by mode |

## What's inside

| Where | What it holds |
|---|---|
| `ui/canvas/` | `CanvasScreen` (the tab, which owns its view model) and `CanvasEditor` (stateless), the board, tool rail, options panels, dock, top bar, gestures and the test tags (`CanvasTags`) |
| `viewmodel/CanvasViewModel.kt` | the canvas's state: undo history, saving, pictures, Go Live |
| `viewmodel/CanvasReducer*.kt`, `CanvasState.kt` | every edit as a plain function of the document, and the UI state |
| `present/CanvasProjection.kt` | `CanvasProjection`, the one shape the canvas puts a page on screen through, and `CanvasProjectionRouter`, which picks the standalone or the remote one by mode |
| `present/CanvasFrameEncoder*.kt` | the board's picture as a PNG, per platform |

## Rules

- **The screen is reached through `CanvasProjection`**, never an output directly.
- **`CANVAS_FRAME_MAX_EDGE` must equal `PHOTO_MAX_EDGE`**; a test holds the two equal, so change
  both together.
- **What the page itself shows keeps its own sizes** (`CanvasPageLooks.kt`), not the theme's: it is
  projected as it is. The editor around it uses `AppTheme`.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the reducer, the view model (history, saving, pictures, Go Live and End Live), the projection router |
| `jvmTest` | the editor's UI tests and projecting captured frames, which needs Skia's PNG encoder |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `canvas` |

- `present/FakeCanvasProjection` stands in for a real projection.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :canvas:screenshotTest` checks them. The committed images are recorded on
  CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

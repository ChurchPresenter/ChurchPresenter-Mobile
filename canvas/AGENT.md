# Agent Notes — `:canvas`

The canvas tab: a page the operator draws, writes and places pictures on, and can put on the
screen. The editor, its view model and reducer, the board's gestures and the picture of the page
sent to the screen. Named after the desktop's `:canvas` module. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this
module.

## What lives here

| Where | Holds |
|---|---|
| `ui/canvas/` | `CanvasScreen` (the tab, which owns its view model) and `CanvasEditor` (stateless), the board, tool rail, options panels, dock, top bar, gestures and the test tags (`CanvasTags`) |
| `viewmodel/CanvasViewModel.kt` | the canvas's state: undo history, saving, pictures, Go Live |
| `viewmodel/CanvasReducer*.kt`, `CanvasState.kt` | every edit as a plain function of the document, and the UI state |
| `present/CanvasProjection.kt` | `CanvasProjection`, the one shape the canvas puts a page on screen through, and `CanvasProjectionRouter`, which picks the standalone or the remote one by mode |
| `present/CanvasFrameEncoder*.kt` | the board's picture as a PNG, per platform |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only** — `:core-models`,
  `:local-content` (where the canvas is saved), `:composables`, `:shared-ui`, `:theme`, `:icons`,
  `:strings`, `:diagnostics`. Never on the app or another feature.
- **The screen is reached through `CanvasProjection`, not the output engine.** The app's
  `CanvasProjector` (this device's outputs) and `RemoteCanvasProjector` (the desktop's) implement
  it and stay in `:composeApp`, with their tests; `App.kt` hands them to `CanvasProjectionRouter`.
- **`CANVAS_FRAME_MAX_EDGE` equals the app's `PHOTO_MAX_EDGE`.** The app's
  `ImageDownscaleAndroidTest` holds the two equal; change both together.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the reducer, the view model (history, saving, pictures, Go Live and End Live), the projection router |
| `jvmTest` | the editor's UI tests (they compose, so they need Skia) and projecting captured frames, which needs Skia's PNG encoder |
| `jvmTest`, `screenshot` package | golden images of the editor in every state, against `canvas/screenshots/`; only `:canvas:screenshotTest` runs them |

`present/FakeCanvasProjection` stands in for the app's projectors. `testutil/` (`runVmTest`,
`InMemoryFileStorage`) and `ui/UiHarness.kt` are copies of the app's, and `model/CanvasLogicFixtures`
has a copy in `:local-content`; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way, so the
goldens compare like the app's. They are Linux images: re-record them on CI as the root
`AGENT.md` describes, and take this module's set from the `canvas-screenshots-linux` artifact
(`gh run download <run-id> -n canvas-screenshots-linux -D /tmp/canvas-goldens`, then copy it over
`canvas/screenshots/`). Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Canvas` row
in `.github/ci/plan_ci.py`.

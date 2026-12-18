# Agent Notes — `:local-content`

What the church keeps on this device: its songs and notices, the Bibles it has downloaded, the
canvas, the record of what was projected, and the running order — with the ways that content gets
in and out (reading other formats, sharing a set, copying from the desktop, the CCLI report). The
repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is
particular to this module.

Most of it serves standalone mode (the Library tab, local songs, the running order, the play log),
but not all: the downloaded Bibles are also the fallback when the desktop drops mid-service, and
the canvas is kept here in both modes. Hence the name — it says where the content lives, which
holds in either mode. The desktop has no module like it; it reads its own folders directly.

## What lives here

| File | Holds |
|---|---|
| `LibraryRepository.kt` | the songs and notices: one JSON document, written through on every change, with a backup a corrupt read falls back to |
| `LibrarySearch.kt` | ranking songs and notices against what was typed |
| `LibraryMerge.kt` | merging a desktop catalogue into the library without touching what the operator wrote or edited |
| `LibrarySyncService.kt` | copying songs from the desktop, in batches, with progress |
| `ServiceOrder.kt` | the running order for the service in progress, a reserved setlist in the library |
| `ChordProParser.kt`, `SongBatchParser.kt`, `DocxText.kt` | reading one ChordPro song, a file of many hymns, the text of a Word file |
| `CpsetSerializer.kt` | reading and writing `.cpset`, how a library or a Sunday set moves between devices |
| `LocalBibleRepository.kt`, `BibleSyncService.kt` | the downloaded Bibles: an index plus one file per translation, and copying them from the desktop |
| `CanvasRepository.kt`, `CanvasPictures.kt` | the canvas document, and the pictures placed on it as separate files |
| `PlayLogRepository.kt` | the dated record of what this device projected |
| `CcliExport.kt`, `XlsxWriter.kt` | the CCLI report as CSV and as a spreadsheet |

The package is the one these files had in `:composeApp` (`…churchpresentermobile.library`), so
moving them changed no call site. Keep it.

## Rules

- **Engine layer: depends on `:core-models`, `:file-store`, `:bible-formats` and `:diagnostics`.**
  Not on the app, not on `:desktop-link` or any network code, and never on a feature.
- **No platform code and no Compose.** The module is `commonMain` only. What needs the platform is
  passed in: `CanvasPictures` takes `prepare` (shrink a photo) and `measure` (a picture's size),
  which the app supplies from its image pipeline (`downscaleImage`, `decodedImageSize`).
- **The desktop is reached through functions, not services.** `LibrarySyncService` and
  `BibleSyncService` take `fetchCatalogue`/`fetchDetail` and `listTranslations`/
  `downloadTranslation`; the app wires them to its network services. Keep it that way, so this
  module never learns the wire format.
- **Every store is its own file** (`library.json`, `bibles.json` plus one per translation,
  `canvas.json`, `play_log.json`), so a play never rewrites the library and a song edit never
  rewrites a Bible. Don't merge them.
- **A write keeps the previous good copy.** A phone killed mid-write during a service must not
  lose a hand-typed songbook; keep the backup-and-fallback when touching a repository.
- **Clocks are injected** (`now`), so tests are deterministic and the models stay free of clock
  access.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | every repository against `InMemoryFileStorage` (writes, backups, corrupt reads), search ranking, merging, both sync services against fake fetches, the parsers, `.cpset` round trips, the CCLI CSV and spreadsheet |

`testutil/InMemoryFileStorage` and `model/ReportFixtures`, `model/CanvasLogicFixtures` are copies
of the app's; the app keeps its own for its screens' tests, so change both together.
Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Local content` row in `.github/ci/plan_ci.py`.

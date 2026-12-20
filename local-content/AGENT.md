# `:local-content`

What the church keeps on this device: its songs and notices, downloaded Bibles, the canvas, the
running order and the record of what was projected, with the ways that content gets in and out.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `LibraryRepository` | Class | the songs and notices |
| `ServiceOrder` | Class | the running order of the service in progress |
| `LocalBibleRepository` | Class | the downloaded Bibles |
| `CanvasRepository` | Class | the canvas; `CanvasPictures` for the pictures on it |
| `PlayLogRepository` | Class | what this device has projected |
| `LibrarySearch` | Object | ranks songs and notices against what was typed |
| `LibrarySyncService` | Class | copies songs from the desktop; `BibleSyncService` copies Bibles |
| `SongBatchParser` | Object | songs out of a text file; `DocxText` gets the text out of a Word file |
| `CpsetSerializer` | Object | reads and writes a `.cpset` |
| `CcliExport` | Object | the CCLI report as a file |
| `BibleChoiceViewModel` | Class | which installed translation is in use |

## What's inside

| Where | What it holds |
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

## Rules

- **No network code.** The desktop is reached through functions handed in: `LibrarySyncService` and
  `BibleSyncService` take `fetchCatalogue`/`fetchDetail` and
  `listTranslations`/`downloadTranslation`, so this module never learns the wire format.
- **No platform code and no Compose.** What needs the platform is passed in: `CanvasPictures` takes
  `prepare` (shrink a photo) and `measure` (a picture's size).
- **Every store is its own file** (`library.json`, `bibles.json` plus one per translation,
  `canvas.json`, `play_log.json`), so a play never rewrites the library and a song edit never
  rewrites a Bible. Don't merge them.
- **A write keeps the previous good copy.** A phone killed mid-write during a service must not lose
  a hand-typed songbook; keep the backup-and-fallback when touching a repository.
- **Clocks are injected** (`now`), so tests are deterministic and the models stay free of clock
  access.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | every repository against `InMemoryFileStorage` (writes, backups, corrupt reads), search ranking, merging, both sync services against fake fetches, the parsers, `.cpset` round trips, the CCLI CSV and spreadsheet |

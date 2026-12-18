# Agent Notes — `:bible-formats`

Bible file formats: turning the Bibles people download into the app's own `.spb`, and reading
`.spb` back. Named after the desktop's `:bible-formats`. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| File | Holds |
|---|---|
| `bibleimport/BibleXmlReader.kt` | detects which XML format a file is and hands it to the right reader |
| `bibleimport/ZefaniaReader.kt`, `BebliaReader.kt`, `UsfxReader.kt` | one reader per source format, each producing a `SourceBible` |
| `bibleimport/SourceBible.kt` | a Bible as read, before it is written out |
| `bibleimport/SpbWriter.kt` | writes a `SourceBible` as `.spb` |
| `library/SpbParser.kt` | reads `.spb` into books and verses |
| `bibleimport/BookNames.kt`, `BibleNaming.kt` | book numbers and names, and what an imported Bible is called |
| `bibleimport/XmlPullReader.kt`, `XmlText.kt` | a small pull parser, entity decoding and text encoding detection |
| `bibleimport/ZipReader.kt`, `Inflater.kt`, `library/StoredZip.kt` | reading zipped downloads (deflate), and writing stored zips (also used by the XLSX export) |

The packages are the ones these files had in `:composeApp` (`...bibleimport` and `...library`),
so moving them changed no call site. Keep them.

## Rules

- **Engine layer.** It depends on `:core-models` (`BibleBook`, `BibleVerse`) and nothing else:
  no UI, no network, no file storage. Callers hand it bytes or text and get data back.
- **The catalog is not here.** Finding, downloading and installing Bibles
  (`bibleimport/catalog/` in `:composeApp`) needs the app's HTTP client and library storage; it
  belongs to the Bibles feature.
- **Common code only.** Every format is parsed in `commonMain`, so a Bible imports the same on
  every platform. Don't add a platform XML or zip library.
- **A malformed file is a result, not a crash.** Downloads are often slightly broken; readers
  skip what they cannot read and say so, and never throw at a caller.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | each reader against real-shaped files and their edge cases, format detection, encoding detection, the pull parser, zip reading, `.spb` written then read back (`SpbWriterTest`, `SpbParserTest`) |

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Bible formats` row in `.github/ci/plan_ci.py`.

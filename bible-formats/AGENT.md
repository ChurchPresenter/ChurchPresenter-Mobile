# `:bible-formats`

Bible file formats: turning the Bibles people download into the app's own `.spb`, and reading `.spb`
back.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `BibleXmlReader` | Object | a Bible from XML text, whichever supported format it is in |
| `UsfxReader` | Object | a Bible from USFX |
| `SpbWriter` | Object | a `SourceBible` as `.spb` |
| `SpbParser` | Object | `.spb` as books and verses |
| `BookNames` | Object | book numbers and names |
| `BibleNaming` | Object | what an imported Bible is called |
| `XmlText` | Object | a file's bytes as text, whatever its encoding |
| `ZipReader` | Class | the entries of a zip |
| `StoredZip` | Object | writes a zip without compression |

## What's inside

| Where | What it holds |
|---|---|
| `bibleimport/BibleXmlReader.kt` | detects which XML format a file is and hands it to the right reader |
| `bibleimport/ZefaniaReader.kt`, `BebliaReader.kt`, `UsfxReader.kt` | one reader per source format, each producing a `SourceBible` |
| `bibleimport/SourceBible.kt` | a Bible as read, before it is written out |
| `bibleimport/SpbWriter.kt` | writes a `SourceBible` as `.spb` |
| `library/SpbParser.kt` | reads `.spb` into books and verses |
| `bibleimport/BookNames.kt`, `BibleNaming.kt` | book numbers and names, and what an imported Bible is called |
| `bibleimport/XmlPullReader.kt`, `XmlText.kt` | a small pull parser, entity decoding and text encoding detection |
| `bibleimport/ZipReader.kt`, `Inflater.kt`, `library/StoredZip.kt` | reading zipped downloads (deflate), and writing stored zips |

## Rules

- **No UI, no network, no file storage.** Callers hand it bytes or text and get data back.
- **Common code only.** Every format is parsed in `commonMain`, so a Bible imports the same on every
  platform. Don't add a platform XML or zip library.
- **A malformed file is a result, not a crash.** Downloads are often slightly broken; readers skip
  what they cannot read and say so, and never throw at a caller.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | each reader against real-shaped files and their edge cases, format detection, encoding detection, the pull parser, zip reading, `.spb` written then read back (`SpbWriterTest`, `SpbParserTest`) |

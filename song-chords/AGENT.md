# `:song-chords`

What a chord is: which bracketed tokens in a lyric (`[G]Amazing grace`) are chords, and taking them
back out.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `Chords` | Object | `isChord`, `hasChords`, `stripChords` and `parseLine` |

## What's inside

| Where | What it holds |
|---|---|
| `library/Chords.kt` | `Chords`: `isChord`, `hasChords`, `stripChords`, `parseLine`; and `ChordSegment`, a chord and the words under it |

## Rules

- **The grammar is the desktop's.** A token is a chord only if the desktop would say so: `[Verse
  1]`, `[Bridge]` and `[Repeat]` are not chords and must survive stripping, or words the author
  wrote silently disappear. A change to the rule is a change in both repos.
- **It depends on nothing**, no module and no library. It is text in, text out.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | what counts as a chord, what stripping keeps, and how a line splits into segments |

# Agent Notes — `:song-chords`

What a chord is. Songs copied from the computer arrive with their chords still in the
lyrics (`[G]Amazing grace`); this module says which bracketed tokens are chords and takes
them back out. Named after the desktop's `:song-chords`, whose `ChordTransposer` the rule is
ported from. The repo-wide rules in `../AGENT.md` and `../CODING_STANDARDS.md` still apply;
this file adds what is particular to this module.

## What lives here

| File | Holds |
|---|---|
| `library/Chords.kt` | `Chords`: `isChord`, `hasChords`, `stripChords`, `parseLine`; and `ChordSegment`, a chord and the words under it |

The package is `com.church.presenter.churchpresentermobile.library`, the one the file had
in `:composeApp`, so moving it changed no call site. Keep it.

Used by the slide builder (`SlideDeckBuilder`, `SlideBreaks`: the projected words are
stripped, the chord sheet keeps them), the song detail sheet and the standalone output.

## Rules

- **Foundation layer, and it depends on nothing** — no other module, no library. It is text
  in, text out; keep it that way so anything can use it.
- **The grammar is the desktop's.** A token is a chord only if the desktop would say so:
  `[Verse 1]`, `[Bridge]` and `[Repeat]` are not chords and must survive stripping, or words
  the author wrote silently disappear. A change to the rule is a change in both repos.
- **`ChordProParser` is not here.** It builds a `LocalSong`, so it belongs with the models,
  above this module.

## Tests

`commonTest/library/ChordsTest.kt`: what counts as a chord, what stripping keeps, and how a
line splits into segments. Held to the 85% default floor on every counter
(`cp.kmp-module`); CI runs it as the `Song chords` row in `.github/ci/plan_ci.py`.

# Agent Notes — `:standalone-engine`

**What the phone is presenting** when it presents by itself, with no desktop: the loaded slides, where
the operator is in them, and whether the screens are live or blank. The repo-wide rules in
`../AGENT.md` and `../CODING_STANDARDS.md` still apply; this file adds what is particular to this
module.

**The screens themselves are not here.** An external display and the phone's web page are the app's: it
implements `OutputSink` and registers it. The photos and videos they show are kept by `:media-engine`.

## What lives here

Everything is in the package `present`, as it was in `:composeApp`. Keep it.

| File | Holds |
|---|---|
| `StandaloneEngine.kt` | the slides, the position, live and blank. Start here |
| `OutputSink.kt`, `SinkRegistry.kt` | what a screen has to do, and the list of them |
| `SlideBus.kt` | the slide showing now, for windows outside the app's own UI |
| `ProjectionRouter.kt` | sends an action to the desktop or to the engine, by mode |
| `VideoTransport.kt` | the one clock every screen's video follows |
| `Slideshow.kt` | turns photos over on a timer |
| `NowShowing.kt` | what is on the screen, in words, for the notification |
| `PlayRecorder.kt` | logs a song or verse for the CCLI report once it is really on a screen |

## Rules

- **Engine layer: depends on foundation and engine modules only.** The song, Bible and media screens
  all use it, so it knows none of them.
- **The engine does nothing outside standalone mode.** Every change checks the mode first, which is
  why the view models can call it without asking.
- **Opening is not presenting.** `loadDeck` leaves the screens alone; `setDeck` and `goLive` change them.
- **One broken screen never stops the others.** `SinkRegistry.broadcast` guards each one.
- **`render` never blocks**: it runs while the operator is tapping.
- **No platform code and no UI.** What needs either belongs with the screens, in the app.

## Tests

All in `commonTest`, on virtual time; they run on every target. The clock is passed in, so no test
waits. `testutil/` holds copies of other modules' fakes; change them together.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the
`Standalone engine` row in `.github/ci/plan_ci.py`.

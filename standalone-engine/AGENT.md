# `:standalone-engine`

What the phone is presenting when it presents by itself, with no desktop: the loaded slides, where
the operator is in them, and whether the screens are live or blank.

**Layer:** engine

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `StandaloneEngine` | Class | the slides, the position, live and blank |
| `OutputSink` | Interface | implement it to be a screen |
| `SinkRegistry` | Class | the screens, and telling them all what to show |
| `ProjectionRouter` | Class | sends an action to the desktop or to the engine, by mode |
| `VideoTransport` | Class | the one clock every screen's video follows; `runVideoClock` drives it |
| `Slideshow` | Class | turns photos over on a timer |
| `PlayRecorder` | Class | logs a song or verse once it is really on a screen |
| `reportNowShowing` | Function | what is on the screen, in words |
| `SlideBus` | Object | the slide showing now, for windows outside the app's own UI |

## What's inside

| Where | What it holds |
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

- **The engine does nothing outside standalone mode.** Every change checks the mode first, which is
  why the view models can call it without asking.
- **Opening is not presenting.** `loadDeck` leaves the screens alone; `setDeck` and `goLive` change
  them.
- **One broken screen never stops the others.** `SinkRegistry.broadcast` guards each one.
- **`render` never blocks**: it runs while the operator is tapping.
- **No platform code and no UI.**

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | all of it, on virtual time. The clock is passed in, so no test waits |

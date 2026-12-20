# `:signage-core`

The signage players' protocol: the manifest, the schedule, the messages, and the decision of what a
screen shows.

**Layer:** foundation

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `decide` | Function | what a screen shows now |
| `Manifest` | Class | what a player has been given to play |
| `PlayerMessage` | Interface | what a player says; `ServerMessage` is what it is told |
| `SignageJson` | Value | the JSON settings both sides use |
| `ScreenOverride` | Class | what an operator put up over the schedule |

## What's inside

| Where | What it holds |
|---|---|
| `Manifest.kt`, `ManifestVersion.kt` | playlists, their items and the version of the whole |
| `Schedule.kt`, `ClockTime.kt` | when something plays |
| `ScreenDecision.kt`, `ScreenOverride.kt` | `decide` and its result, `Show` |
| `Messages.kt`, `Protocol.kt` | the wire messages and the protocol version |
| `Release.kt`, `KioskPin.kt` | the player's own updates, and the PIN that leaves kiosk mode |

## Rules

- **This is a copy.** Change it in the `ChurchPresenter-Signage` repo first, then copy the files
  here; a change made only here is lost at the next copy. `README.md` names the commit it was taken
  from.
- **Plain Kotlin on the JVM**: no Android, no Compose, no network.

## Tests

| Source set | What it covers |
|---|---|
| `test` | every message and manifest on the wire, schedules and clock times, and `decide` |

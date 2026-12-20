# `:contact`

Contact us: a feature request, bug report, feedback or testimonial, sent to the ChurchPresenter
team.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `ContactScreen` | Composable | the form |
| `ContactOverlay` | Composable | the form over the whole app, where there is no tab to put it in |

## What's inside

| Where | What it holds |
|---|---|
| `ui/ContactScreen.kt` | the form. Start here |
| `ui/ContactOverlay.kt` | the form over the whole app, for a mode with no tab to put it in |
| `viewmodel/ContactViewModel.kt` | what was typed, when it may be sent, and what came back |
| `network/ContactReporter.kt` | the POST to the website, and what each answer means |

## Rules

- **The app's version is passed in** (`appVersion`).
- **It needs no desktop**, only the internet, so it works in every mode. Do not gate it on one.
- **`CLIENT_NATIVE` and `CLIENT_WEB` are the server's words.** Its `api/contact-app.ts` answers any
  other with a 403, and nothing in the app would show why.
- **A rate limit (429) sends people to the web form**, never to "try again".
- **No credentials.** The endpoint is public.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the reporter and the view model |
| `jvmTest` | the form and the overlay |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `contact` |

- **No test may reach churchpresenter.org**: hand the reporter a `MockEngine`, and the view model a
  `submit` of your own.
- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :contact:screenshotTest` checks them. The committed images are recorded on
  CI, never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

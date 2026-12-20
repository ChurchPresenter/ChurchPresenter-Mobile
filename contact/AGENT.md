# Agent Notes — `:contact`

**Contact us**: a feature request, bug report, feedback or testimonial, sent to the ChurchPresenter
team. The desktop has the same form, and both feed one inbox. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

## What lives here

| Where | Holds |
|---|---|
| `ui/ContactScreen.kt` | the form. Start here |
| `ui/ContactOverlay.kt` | the form over the whole app, for calendar mode, which has no More tab |
| `viewmodel/ContactViewModel.kt` | what was typed, when it may be sent, and what came back |
| `network/ContactReporter.kt` | the POST to the website, and what each answer means |

The packages are the ones these files had in `:composeApp`. Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** The app's version is the app's to
  know, so it is passed in as `appVersion`.
- **It needs no desktop**, only the internet, so it works in every mode. Do not gate it on one.
- **`CLIENT_NATIVE` and `CLIENT_WEB` are the server's words.** Its `api/contact-app.ts` answers any
  other with a 403, and nothing in the app would show why.
- **A rate limit (429) sends people to the web form**, never to "try again".
- **No credentials.** The endpoint is public.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the reporter and the view model |
| `jvmTest` | the form and the overlay (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images, against `contact/screenshots/`; only `:contact:screenshotTest` runs them |

**No test may reach churchpresenter.org**: hand the reporter a `MockEngine`, and the view model a
`submit` of your own.

`testutil/CoroutineTest.kt` and `ui/UiHarness.kt` are copies of other modules'; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `contact-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Contact`
row in `.github/ci/plan_ci.py`.

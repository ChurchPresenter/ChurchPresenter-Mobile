# Agent Notes — `:qa`

The Q&A tab: the questions the room sent in, what the host does with them and which one is on the
screen. Named after the desktop's `:qa` module. The repo-wide rules in `../AGENT.md` and
`../CODING_STANDARDS.md` still apply; this file adds what is particular to this module.

The session itself runs on the desktop; this module asks it for the questions and tells it what the
host pressed.

## What lives here

| Where | Holds |
|---|---|
| `network/QAService.kt` | the desktop's `/api/qa` endpoints |
| `viewmodel/QAViewModel.kt` | the board's state (`QAUiState`), every action on a question, and the author's name |
| `ui/QAAdminScreen.kt` | the tab, which owns its view model: loading, error, the two lists, the question editor and the add dialog |
| `ui/QAQuestionCard.kt` | one question, its badge and the actions its status earns it |
| `ui/ScrollingDialogBody.kt` | a dialog body that scrolls, with a visible thumb |

The packages are the ones these files had in `:composeApp`, so moving them changed no call site.
Keep them.

## Rules

- **Feature layer: depends on foundation and engine modules only.** Never on the app or another
  feature.
- **The question itself is `:core-models`' `QAModels`**, and the test tags are `:shared-ui`'s
  `UiTags`.
- **The admin endpoints want the API key twice**: as the API key and as the Q&A admin password.
  `QAService.applyApiKey` sends both.

## Tests

| Source set | Covers |
|---|---|
| `commonTest` | the service against a mock desktop, and the view model |
| `jvmTest` | the board, the editor, the add dialog and the whole tab (they compose, so they need Skia) |
| `jvmTest`, `screenshot` package | golden images of every state, against `qa/screenshots/`; only `:qa:screenshotTest` runs them |

`testutil/` and `ui/UiHarness.kt` are copies of the app's; change them together.

### Screenshots

`screenshot/Screenshots.kt` is a cut-down copy of the app's harness, framed the same way. The
goldens are Linux images: re-record them on CI as the root `AGENT.md` describes, and take this
module's set from the `qa-screenshots-linux` artifact. Never commit a Mac `-Precord`.

Held to the 85% default floor on every counter (`cp.kmp-module`); CI runs it as the `Q&A` row in
`.github/ci/plan_ci.py`.

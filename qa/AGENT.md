# `:qa`

The Q&A tool: the questions the room sent in, what the host does with them, and which one is on the
screen. The session itself runs on the desktop.

**Layer:** feature

## Entry points

| Name | Kind | What it is for |
|---|---|---|
| `QAAdminScreen` | Composable | the whole tool |

## What's inside

| Where | What it holds |
|---|---|
| `network/QAService.kt` | the desktop's `/api/qa` endpoints |
| `viewmodel/QAViewModel.kt` | the board's state (`QAUiState`), every action on a question, and the author's name |
| `ui/QAAdminScreen.kt` | the tab, which owns its view model: loading, error, the two lists, the question editor and the add dialog |
| `ui/QAPasswordForm.kt` | asks for the desktop's Q&A password when it refuses the board |
| `ui/QAQuestionCard.kt` | one question, its badge and the actions its status earns it |
| `ui/ScrollingDialogBody.kt` | a dialog body that scrolls, with a visible thumb |

## Rules

- **The admin endpoints check the desktop's Q&A password, or its API key when it has none.**
  `QAService.applyApiKey` sends the saved password, and the API key in its place when none is saved.
- **A 401 asks for the password; it is not an error.** A saved password the desktop refuses is
  forgotten and the API key tried before asking, since the password may have been removed there.

## Tests

| Source set | What it covers |
|---|---|
| `commonTest` | the service against a mock desktop, and the view model |
| `jvmTest` | the board, the editor, the add dialog and the whole tab |
| `jvmTest`, `screenshot` package | screenshot tests, light and dark, against the images in `screenshots/`: `qa-add`, `qa-board`, `qa-editor`, `qa-tab` |

- **Every composable here gets its screenshot tests in this module, one for each state it can be
  in:** loading, empty, error, populated, selected, disabled, phone and tablet, whichever apply.
- Screenshots: `./gradlew :qa:screenshotTest` checks them. The committed images are recorded on CI,
  never on a Mac; the steps are under "Screenshot tests" in the root `AGENT.md`.

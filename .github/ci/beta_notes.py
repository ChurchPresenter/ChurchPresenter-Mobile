"""What changed in the app since the last public beta: whether to ship one, and what to tell the testers.

Usage: beta_notes.py <output folder>

The last public beta is the newest store tag (1.0.42) whose message has the line `Public beta: yes`,
which store-release.yml writes when both stores were given the build. Everything merged to `main`
since then counts, unless it touched only files that are not in the app (documents, CI, tests).

Writes the "what to test" notes, made from the pull request titles, to the folder:
`play/whatsnew-en-US` (Google Play, 500 characters) and `testflight.txt` (TestFlight, 4000).
When the NOTES environment variable has text, its lines are used instead of the titles; `|` also ends a line,
because the Run workflow form has only one.

Sets the step output `changed` to true or false. Needs the full history and the tags.
"""
import os
import re
import subprocess
import sys

MARKER = "Public beta: yes"
STORE_TAG = re.compile(r"\d+\.\d+\.\d+")
NOT_IN_THE_APP = re.compile(
    r".*\.md|\.[^/]+|\.github/.*|config/.*|docs/.*|fastlane/.*|scripts/.*|detekt-rules/.*"
    r"|[^/]+/screenshots/.*|[^/]+/src/([a-zA-Z]+Test|test)/.*"
)
DEPENDENCY_BUMP = re.compile(r"(build\(deps[^)]*\): )?bump ", re.IGNORECASE)
PLAY_LIMIT = 500
TESTFLIGHT_LIMIT = 4000
FIRST_BETA_CHANGES = 10
HEADING = "New in this beta:"
NOTHING_TO_NAME = "Fixes and improvements."
FOOTER = "Found a problem? Tell us in Settings > Contact us."


def last_beta(tags):
    """The newest public beta among `(name, message)` pairs given newest first, or None."""
    return next((name for name, message in tags
                 if STORE_TAG.fullmatch(name) and MARKER in message.splitlines()), None)


def in_the_app(files):
    return any(not NOT_IN_THE_APP.fullmatch(path) for path in files)


def title(subject, body):
    """A merge commit's pull request title is the first line of its body; any other commit is its own title."""
    first = body.strip().splitlines()[:1]
    return first[0].strip() if subject.startswith("Merge pull request") and first else subject


def typed(text):
    """The lines of notes written by hand, without blank ones or a leading dash."""
    lines = (re.sub(r"^[-•*]\s+", "", line.strip()) for line in re.split(r"[|\n]", text))
    return [line for line in lines if line]


def notes(titles, limit):
    """As many titles as fit, newest first, always with the footer."""
    lines, room = [], limit - len(HEADING) - len(FOOTER) - 3
    for text in titles:
        if DEPENDENCY_BUMP.match(text):
            continue
        line = f"- {text}"
        if len(line) + 1 > room:
            break
        lines.append(line)
        room -= len(line) + 1
    body = "\n".join([HEADING, *lines]) if lines else NOTHING_TO_NAME
    return f"{body}\n\n{FOOTER}"


def git(*args):
    return subprocess.run(["git", *args], check=True, capture_output=True, text=True).stdout


def store_tags():
    for name in git("tag", "--sort=-creatordate").split():
        if STORE_TAG.fullmatch(name):
            yield name, git("tag", "-l", "--format=%(contents)", name)


def app_changes(base):
    """Titles of what was merged after `base` (or of the last few merges) and is in the app, newest first."""
    span = [f"{base}..HEAD"] if base else [f"-{FIRST_BETA_CHANGES}", "HEAD"]
    for commit in git("log", "--first-parent", "--format=%H", *span).split():
        files = git("diff", "--name-only", f"{commit}^1", commit).splitlines()
        if in_the_app(files):
            yield title(*git("log", "-1", "--format=%s%x00%b", commit).split("\0", 1))


def main(folder):
    base = last_beta(store_tags())
    titles = list(app_changes(base))
    changed = bool(titles) or base is None
    shown = typed(os.environ.get("NOTES", "")) or titles
    os.makedirs(os.path.join(folder, "play"), exist_ok=True)
    for path, limit in (("play/whatsnew-en-US", PLAY_LIMIT), ("testflight.txt", TESTFLIGHT_LIMIT)):
        with open(os.path.join(folder, path), "w", encoding="utf-8") as out:
            out.write(notes(shown, limit))
    print(f"Last public beta: {base or 'none'}. Changes in the app since: {len(titles)}")
    print(notes(shown, TESTFLIGHT_LIMIT))
    if "GITHUB_OUTPUT" in os.environ:
        with open(os.environ["GITHUB_OUTPUT"], "a", encoding="utf-8") as out:
            out.write(f"changed={'true' if changed else 'false'}\n")


if __name__ == "__main__":
    main(sys.argv[1])

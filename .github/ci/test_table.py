"""The tests comment on a pull request: how many unit and screenshot tests ran, what failed, what
detekt found, and what the screenshots look like now.

    RESULTS='${{ toJson(needs) }}' python3 .github/ci/test_table.py > tests.md

Run in a workspace holding the JUnit and detekt XML the jobs uploaded. What went wrong is shown; the
whole table is folded away. `RESULTS` says which modules were meant to run and how their jobs ended.
`screenshot-deltas.json` (publish_deltas.py) lists the screenshots that differ from their goldens, and
`golden-changes.tsv` the goldens the pull request itself changes; either may be missing. Shared tests
run on both the JVM and Android, so they count twice. Never gates: the suites already decided.
"""
import glob
import json
import os
import re
import sys
import xml.etree.ElementTree as ET
from urllib.parse import quote

from plan_ci import MODULES

REPORTS = "*/build/test-results/*/**/TEST-*.xml"
DETEKT_REPORTS = "*/build/reports/detekt/detekt.xml"
DELTAS = "screenshot-deltas.json"
GOLDEN_CHANGES = "golden-changes.tsv"
IMAGE_BRANCH = "screenshot-diffs"
SCREENSHOTS = "screenshotTest"
NAMES = {"composeApp": "App", **{directory: name for directory, name, _, _ in MODULES}}
HEADER = ["| Module | Unit | Screenshots | Passed | Skipped | Failed | Time |", "|---|---:|---:|---:|---:|---:|---:|"]
MAX_FAILURES = 20
MAX_MESSAGE = 1500
MAX_LISTED = 30
MAX_PICTURES = 20
MAX_UNFOLDED = 5
PICTURE_WIDTH = 480


def label(module):
    return NAMES.get(module, module)


def in_order(modules):
    """The app first, then by name."""
    return sorted(modules, key=lambda m: (m != "composeApp", label(m).lower()))


def folded(lines, summary="Show all modules"):
    return ["", f"<details><summary>{summary}</summary>", "", *lines, "", "</details>"]


def count(number, noun):
    return f"{number} {noun}" if number == 1 else f"{number} {noun}s"


def and_list(parts):
    return parts[0] if len(parts) == 1 else f"{', '.join(parts[:-1])} and {parts[-1]}"


def table_cell(text):
    return " ".join(text.split()).replace("|", "\\|")


def empty_row():
    """`unit` and `screenshots` are None until a test of that kind has run."""
    return {"unit": None, "screenshots": None, "failed": 0, "skipped": 0, "secs": 0.0}


def failures(root):
    """(test, message) of every failed test in one report."""
    found = []
    for case in root.iter("testcase"):
        problem = case.find("failure")
        if problem is None:
            problem = case.find("error")
        if problem is not None:
            test = f"{case.get('classname', '').rsplit('.', 1)[-1]} > {case.get('name', '')}"
            found.append((test, (problem.text or problem.get("message") or "").strip()))
    return found


def gather(pattern=REPORTS):
    """Per module directory its counts, and (module, task, test, message) of every failed test."""
    rows, failed = {}, []
    for path in sorted(glob.glob(pattern, recursive=True)):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        module, _, _, task = re.split(r"[/\\]", path)[:4]
        row = rows.setdefault(module, empty_row())
        kind = "screenshots" if task == SCREENSHOTS else "unit"
        row[kind] = (row[kind] or 0) + int(root.get("tests", 0))
        row["failed"] += int(root.get("failures", 0)) + int(root.get("errors", 0))
        row["skipped"] += int(root.get("skipped", 0))
        row["secs"] += float(root.get("time", 0))
        failed += [(module, task, test, message) for test, message in failures(root)]
    return rows, failed


def detekt_findings(pattern=DETEKT_REPORTS):
    """(module, where, rule, message) of everything detekt found."""
    found = []
    for path in sorted(glob.glob(pattern)):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        module = re.split(r"[/\\]", path)[0]
        for file in root.iter("file"):
            name = re.split(r"[/\\]", file.get("name", ""))[-1]
            for error in file.iter("error"):
                rule = error.get("source", "").removeprefix("detekt.")
                found.append((module, f"{name}:{error.get('line')}", rule, error.get("message", "")))
    return found


def read_deltas(path=DELTAS):
    if not os.path.exists(path):
        return []
    with open(path) as f:
        return json.load(f)


def golden_changes(path=GOLDEN_CHANGES):
    """(status, file, file before) of each golden the pull request adds, removes or changes."""
    if not os.path.exists(path):
        return []
    with open(path) as f:
        rows = [line.rstrip("\n").split("\t") for line in f]
    return [(status, file, before or file) for status, file, before in rows if re.match(r"[^/]+/screenshots/.*\.png$", file)]


def expected(needs):
    """The modules whose unit tests this run was meant to run: the app, and all `prepare` put in a group."""
    if not needs:
        return set()
    shards = json.loads(needs.get("prepare", {}).get("outputs", {}).get("shards") or "[]")
    return {"composeApp"}.union(*(shard["modules"].split() for shard in shards))


def explained(failed, missing, findings):
    """The jobs whose failure the comment already gives a reason for."""
    jobs = {"detekt"} if findings else set()
    for module, task in [(module, task) for module, task, _, _ in failed] + [(module, "") for module in missing]:
        if task == SCREENSHOTS:
            jobs.add("screenshots")
        elif task == "jsBrowserTest":
            jobs.add("js-tests")
        else:
            jobs.add("app" if module == "composeApp" else "modules")
    return jobs


def unexplained(needs, known):
    return [job for job, ended in needs.items() if ended.get("result") not in ("success", "skipped") and job not in known]


def duration(secs):
    minutes, rest = divmod(round(secs), 60)
    return f"{minutes}m {rest:02d}s" if minutes else f"{rest}s"


def ran(row):
    return (row["unit"] or 0) + (row["screenshots"] or 0)


def passed(row):
    return ran(row) - row["failed"] - row["skipped"]


def cells(row, missing=False):
    kinds = ["–" if row[kind] is None else str(row[kind]) for kind in ("unit", "screenshots")]
    if missing:
        kinds[0] = "no results"
    return kinds + [str(passed(row)), str(row["skipped"]), str(row["failed"]), duration(row["secs"])]


def line(module, row, missing):
    mark = " :x:" if missing or row["failed"] else ""
    return f"| {label(module)}{mark} | " + " | ".join(cells(row, missing)) + " |"


def trimmed(message):
    """The message with only this app's own frames of its stack trace."""
    kept = [text for text in message.splitlines()
            if not text.lstrip().startswith("at ") or "com.church.presenter." in text]
    return "\n".join(kept)[:MAX_MESSAGE]


def detekt_lines(findings):
    if not findings:
        return []
    out = ["", "**:x: Detekt**", "", "| Module | Where | Rule | Problem |", "|---|---|---|---|"]
    out += [f"| {label(module)} | `{where}` | {rule} | {table_cell(message)} |"
            for module, where, rule, message in findings[:MAX_LISTED]]
    if len(findings) > MAX_LISTED:
        out += ["", f"…and {len(findings) - MAX_LISTED} more: see the run's log."]
    return out


def delta_lines(deltas, repository, run):
    """The screenshots that failed because they differ from their goldens, each with its picture."""
    if not deltas:
        return []
    out = ["", "### Screenshots that differ from their goldens", ""]
    lines = ["| Module | Screenshot | Changed | Golden, difference, new |", "|---|---|---:|---|"]
    for delta in deltas[:MAX_PICTURES]:
        picture = f"in [the run's `screenshot-diffs` artifact]({run})"
        if delta["image"]:
            url = f"{repository}/blob/{IMAGE_BRANCH}/{quote(delta['image'])}"
            picture = f'<a href="{url}"><img src="{url}?raw=true" width="{PICTURE_WIDTH}" alt="golden, difference, new"></a>'
        lines.append(f"| {label(delta['module'])} | `{delta['name']}` | {delta['percent']}% | {picture} |")
    if len(deltas) > MAX_PICTURES:
        lines += ["", f"…and {len(deltas) - MAX_PICTURES} more: in [the run's `screenshot-diffs` artifact]({run})."]
    lines += ["", "If the change is meant, re-record the goldens (AGENT.md, \"Screenshot tests\")."]
    if len(deltas) > MAX_UNFOLDED:
        return out + folded(lines, f"Show {count(len(deltas), 'screenshot')}")[1:]
    return out + lines


def golden_lines(changes, repository, base, head):
    """The goldens the pull request itself changes: a reviewer's before and after."""
    if not changes:
        return []
    lines = ["| Module | Screenshot | Before | After |", "|---|---|---|---|"]
    for status, file, before_file in changes[:MAX_PICTURES]:
        module, _, name = file.split("/", 2)
        before = "new" if status == "added" else f"[before]({repository}/blob/{base}/{quote(before_file)})"
        after = "removed" if status == "removed" else f"[after]({repository}/blob/{head}/{quote(file)})"
        lines.append(f"| {label(module)} | `{name.removesuffix('.png')}` | {before} | {after} |")
    if len(changes) > MAX_PICTURES:
        lines += ["", f"…and {len(changes) - MAX_PICTURES} more: see the pull request's files."]
    title = f"### {count(len(changes), 'golden')} changed by this pull request"
    if len(changes) > MAX_UNFOLDED:
        return ["", title, *folded(lines, "Show the goldens")]
    return ["", title, "", *lines]


def headline(rows, total, failed, missing, findings, needs):
    problems = []
    if total["failed"]:
        problems.append(f"{count(total['failed'], 'test')} failed")
    if missing:
        problems.append(f"{count(len(missing), 'module')} left no unit test results")
    if findings:
        problems.append(f"detekt has {count(len(findings), 'finding')}")
    jobs = unexplained(needs, explained(failed, missing, findings))
    if jobs:
        names = ", ".join(f"`{job}`" for job in jobs)
        problems.append(f"{names} did not finish successfully (see the run's log)")
    if problems:
        return f":x: **{and_list(problems)}**"
    clean = ", detekt clean" if needs.get("detekt", {}).get("result") == "success" else ""
    return (f":white_check_mark: **{count(ran(total), 'test')} in {count(len(rows), 'module')}:** {passed(total)} passed, "
            f"{total['skipped']} skipped, 0 failed{clean} ({duration(total['secs'])})")


def table(rows, failed, needs=None, findings=(), screenshots=()):
    """The comment. [screenshots] is what [delta_lines] and [golden_lines] made."""
    needs = needs or {}
    missing = {module for module in expected(needs) if rows.get(module, empty_row())["unit"] is None}
    out = ["<!-- test-table -->", "## Tests", ""]
    if not rows and not missing and not findings:
        return "\n".join(out + ["No test results were gathered in this run.", *screenshots]) + "\n"
    total = empty_row()
    for row in rows.values():
        for column in total:
            if row[column] is not None:
                total[column] = (total[column] or 0) + row[column]
    total_line = "| **Total** | " + " | ".join(f"**{cell}**" for cell in cells(total)) + " |"
    lines = {module: line(module, rows.get(module, empty_row()), module in missing) for module in in_order(set(rows) | missing)}

    out.append(headline(rows, total, failed, missing, findings, needs))
    wrong = [text for module, text in lines.items() if module in missing or rows[module]["failed"]]
    if wrong:
        out += ["", *HEADER, *wrong, total_line]
    for module, task, test, message in failed[:MAX_FAILURES]:
        what = "Screenshot test" if task == SCREENSHOTS else f"Unit test ({task})"
        # Four backticks: a message may hold three of its own.
        out += ["", f"**:x: {what}, {label(module)}:** `{test}`", "", "````", trimmed(message), "````"]
    if len(failed) > MAX_FAILURES:
        out += ["", f"…and {len(failed) - MAX_FAILURES} more: see the run's log."]
    out += detekt_lines(findings)
    out += screenshots
    out += folded([*HEADER, *lines.values(), total_line, "",
                   "A dash under Unit: the change could not affect that module, so only its screenshots were checked.",
                   "A dash under Screenshots: the module has none.",
                   "Shared tests run on both the JVM and Android, and count once for each."])
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    REPOSITORY = f"{os.environ.get('GITHUB_SERVER_URL', 'https://github.com')}/{os.environ.get('GITHUB_REPOSITORY', '')}"
    RUN = f"{REPOSITORY}/actions/runs/{os.environ.get('GITHUB_RUN_ID', '')}"
    pictures = delta_lines(read_deltas(), REPOSITORY, RUN)
    pictures += golden_lines(golden_changes(), REPOSITORY, os.environ.get("BASE_SHA", ""), os.environ.get("HEAD_SHA", ""))
    sys.stdout.write(table(*gather(), json.loads(os.environ.get("RESULTS") or "{}"), detekt_findings(), pictures))

"""The tests comment on a pull request: per module, how many unit and how many screenshot tests ran.

Usage: test_table.py, in a workspace holding the JUnit XML the jobs uploaded. A module whose unit tests
no change could affect has a dash there: only its screenshots were checked. Shared tests run on both the
JVM and Android, so they count twice. Never gates: the suites already decided.
"""
import glob
import sys
import xml.etree.ElementTree as ET

from plan_ci import MODULES
from verdict import suites

SCREENSHOTS = "screenshotTest"
MAX_FAILURES = 20
MAX_MESSAGE = 1500


def by_module(counts):
    """Per module directory: unit and screenshot tests (None when that kind did not run), and the totals."""
    rows = {}
    for name, (tests, failed, skipped, secs) in counts.items():
        module, task = name.split(" ", 1)
        row = rows.setdefault(module, {"unit": None, "screenshots": None, "failed": 0, "skipped": 0, "secs": 0.0})
        kind = "screenshots" if task == SCREENSHOTS else "unit"
        row[kind] = (row[kind] or 0) + tests
        row["failed"] += failed
        row["skipped"] += skipped
        row["secs"] += secs
    return rows


def failures(pattern="*/build/test-results/*/**/TEST-*.xml"):
    """(module, task, test, message) of every failed test."""
    found = []
    for path in sorted(glob.glob(pattern, recursive=True)):
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        module, _, _, task = path.split("/")[:4]
        for case in root.iter("testcase"):
            problem = case.find("failure") if case.find("failure") is not None else case.find("error")
            if problem is not None:
                test = f"{case.get('classname', '').rsplit('.', 1)[-1]} > {case.get('name', '')}"
                found.append((module, task, test, (problem.text or problem.get("message") or "").strip()))
    return found


def duration(secs):
    minutes, rest = divmod(round(secs), 60)
    return f"{minutes}m {rest:02d}s" if minutes else f"{rest}s"


def cells(row):
    ran = (row["unit"] or 0) + (row["screenshots"] or 0)
    kinds = ["–" if row[k] is None else str(row[k]) for k in ("unit", "screenshots")]
    return kinds + [str(ran - row["failed"] - row["skipped"]), str(row["skipped"]), str(row["failed"]), duration(row["secs"])]


def table(rows, failed):
    out = ["<!-- test-table -->", "## Tests", ""]
    if not rows:
        return "\n".join(out + ["No test results were gathered in this run."]) + "\n"
    names = {"composeApp": "App", **{d: n for d, n, _, _ in MODULES}}
    out += ["| Module | Unit | Screenshots | Passed | Skipped | Failed | Time |", "|---|---:|---:|---:|---:|---:|---:|"]
    total = {"unit": 0, "screenshots": 0, "failed": 0, "skipped": 0, "secs": 0.0}
    for module in sorted(rows, key=lambda m: (m != "composeApp", names.get(m, m).lower())):
        row = rows[module]
        mark = " :x:" if row["failed"] else ""
        out.append(f"| {names.get(module, module)}{mark} | " + " | ".join(cells(row)) + " |")
        for k in total:
            total[k] += row[k] or 0
    out.append("| **Total** | " + " | ".join(f"**{c}**" for c in cells(total)) + " |")
    for module, task, test, message in failed[:MAX_FAILURES]:
        # Four backticks: a message may hold three of its own.
        out += ["", f"**:x: {names.get(module, module)}, {task}:** `{test}`", "", "````", message[:MAX_MESSAGE], "````"]
    if len(failed) > MAX_FAILURES:
        out += ["", f"…and {len(failed) - MAX_FAILURES} more: see the run's log."]
    out += ["", "A dash: the change could not affect that module, so only its screenshots were checked.",
            "Shared tests run on both the JVM and Android, and count once for each."]
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    sys.stdout.write(table(by_module(suites()), failures()))

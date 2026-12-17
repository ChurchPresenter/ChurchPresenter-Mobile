"""The verdict of the `test` job: what every job did, and how many tests each suite ran.

Reads the `needs` context as JSON from $RESULTS, and the JUnit XML the jobs uploaded (downloaded into
the workspace). Writes both tables to the log and, when $GITHUB_STEP_SUMMARY is set, to the run's
summary page. Exits 1 unless every job succeeded: a failure, a cancellation, a skip -- nothing in
tests.yml is skipped on purpose -- or a job that never ran all fail `test`.
"""
import glob
import json
import os
import re
import sys
from collections import defaultdict

ICONS = {"success": ":white_check_mark:", "failure": ":x:", "cancelled": ":no_entry_sign:", "skipped": ":fast_forward:"}


def suites(pattern="*/build/test-results/*/**/TEST-*.xml"):
    """Per `<module> <task>`: tests, failures (with errors), skipped, seconds."""
    totals = defaultdict(lambda: [0, 0, 0, 0.0])
    for path in glob.glob(pattern, recursive=True):
        module, _, _, task = path.split(os.sep)[:4]
        head = open(path, errors="replace").read(4000)
        m = re.search(r"<testsuite\b[^>]*>", head)
        if not m:
            continue
        attrs = dict(re.findall(r'(\w+)="([^"]*)"', m.group(0)))
        row = totals[f"{module} {task}"]
        row[0] += int(attrs.get("tests", 0))
        row[1] += int(attrs.get("failures", 0)) + int(attrs.get("errors", 0))
        row[2] += int(attrs.get("skipped", 0))
        row[3] += float(attrs.get("time", 0) or 0)
    return dict(totals)


def render(needs, counts):
    lines = ["## Checks", "", "| Job | Result |", "|---|---|"]
    for name, job in needs.items():
        result = job.get("result", "")
        lines.append(f"| {name} | {ICONS.get(result, '')} {result} |")
    lines += ["", "## Tests", ""]
    if not counts:
        lines.append("No test results were gathered in this run.")
    else:
        lines += ["| Suite | Tests | Passed | Failed | Skipped | Time |", "|---|---:|---:|---:|---:|---:|"]
        total = [0, 0, 0, 0.0]
        for name in sorted(counts):
            tests, failed, skipped, secs = counts[name]
            total = [total[0] + tests, total[1] + failed, total[2] + skipped, total[3] + secs]
            mark = " :x:" if failed else ""
            lines.append(f"| {name}{mark} | {tests} | {tests - failed - skipped} | {failed} | {skipped} | {secs:.0f}s |")
        tests, failed, skipped, secs = total
        lines.append(f"| **Total** | **{tests}** | **{tests - failed - skipped}** | **{failed}** | **{skipped}** | **{secs:.0f}s** |")
    return "\n".join(lines) + "\n"


def failing(needs):
    return {name: job.get("result") for name, job in needs.items() if job.get("result") != "success"}


def main():
    needs = json.loads(os.environ.get("RESULTS", "{}"))
    report = render(needs, suites())
    print(report)
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a") as f:
            f.write(report)
    bad = failing(needs)
    if bad or not needs:
        print(f"Not passing: {bad or 'no jobs reported'}")
        return 1
    return 0


if __name__ == "__main__":
    sys.exit(main())

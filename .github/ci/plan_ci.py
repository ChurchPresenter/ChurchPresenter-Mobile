"""What the Tests workflow's parallel jobs run, worked out once, in the `prepare` job.

    python3 .github/ci/plan_ci.py shards --affected affected.txt     # matrix for the `modules` job
    python3 .github/ci/plan_ci.py report-inputs                       # JUnit paths and check names

`--affected` is what `affected_modules.py` printed: one `<key>=true|false` line per module.

**The module list lives here** -- every module with a test suite, the name its JUnit check carries,
a weight (its suite's CI minutes, measured) and the tasks that run it. A new module is one row; until
it has one, `shards` names it in a workflow warning rather than leaving it untested in silence.

A module's tasks are its floor, `jacocoTestCoverageVerification`, which runs every suite its JaCoCo
report reads (cp.kmp-coverage, cp.test), or its suite alone while it has no floor. :composeApp is
not here: it runs on every change, in the `app` job.

The affected modules are packed greedily, heaviest first, into at most `MAX_SHARDS` groups of
roughly `SHARD_MINUTES` each. Every group is one runner. The same scheme as the desktop app's.
"""
import argparse
import glob
import json
import math
import sys

# (directory, JUnit check name, CI minutes of its suite, tasks)
MODULES = [
    ("announcements", "Announcements", 1.0, [":announcements:jacocoTestCoverageVerification"]),
    ("bible", "Bible", 1.5, [":bible:jacocoTestCoverageVerification"]),
    ("bible-formats", "Bible formats", 0.5, [":bible-formats:jacocoTestCoverageVerification"]),
    ("bible-library", "Bible library", 1.5, [":bible-library:jacocoTestCoverageVerification"]),
    ("calendar", "Calendar", 1.5, [":calendar:jacocoTestCoverageVerification"]),
    ("calendar-core", "Calendar core", 0.5, [":calendar-core:jacocoTestCoverageVerification"]),
    ("canvas", "Canvas", 1.5, [":canvas:jacocoTestCoverageVerification"]),
    ("composables", "Composables", 1.0, [":composables:jacocoTestCoverageVerification"]),
    ("contact", "Contact", 0.5, [":contact:jacocoTestCoverageVerification"]),
    ("core-models", "Core models", 1.5, [":core-models:jacocoTestCoverageVerification"]),
    ("desktop-link", "Desktop link", 0.5, [":desktop-link:jacocoTestCoverageVerification"]),
    ("desktop-media", "Desktop media", 1.0, [":desktop-media:jacocoTestCoverageVerification"]),
    ("detekt-rules", "Detekt rules", 0.2, [":detekt-rules:jacocoTestCoverageVerification"]),
    ("diagnostics", "Diagnostics", 0.5, [":diagnostics:jacocoTestCoverageVerification"]),
    ("dictionary", "Dictionary", 1.0, [":dictionary:jacocoTestCoverageVerification"]),
    ("file-store", "File store", 0.3, [":file-store:jacocoTestCoverageVerification"]),
    ("http-client", "HTTP client", 0.3, [":http-client:jacocoTestCoverageVerification"]),
    ("live-controls", "Live controls", 2, [":live-controls:jacocoTestCoverageVerification"]),
    ("live-output", "Live output", 1.5, [":live-output:jacocoTestCoverageVerification"]),
    ("local-content", "Local content", 1, [":local-content:jacocoTestCoverageVerification"]),
    ("local-media", "Local media", 1.5, [":local-media:jacocoTestCoverageVerification"]),
    ("media-engine", "Media engine", 0.5, [":media-engine:jacocoTestCoverageVerification"]),
    ("navigation", "Navigation", 1.0, [":navigation:jacocoTestCoverageVerification"]),
    ("presentation-service", "Presentation service", 0.5, [":presentation-service:jacocoTestCoverageVerification"]),
    ("qa", "Q&A", 1.0, [":qa:jacocoTestCoverageVerification"]),
    ("qr-scanner", "QR scanner", 0.5, [":qr-scanner:jacocoTestCoverageVerification"]),
    ("schedule", "Schedule", 1.0, [":schedule:jacocoTestCoverageVerification"]),
    ("screenshot-fonts", "Screenshot fonts", 0.3, [":screenshot-fonts:jacocoTestCoverageVerification"]),
    ("settings", "Settings", 0.5, [":settings:jacocoTestCoverageVerification"]),
    ("settings-pages", "Settings pages", 1.5, [":settings-pages:jacocoTestCoverageVerification"]),
    ("setup", "Setup", 1.5, [":setup:jacocoTestCoverageVerification"]),
    ("shared-ui", "Shared UI", 1, [":shared-ui:jacocoTestCoverageVerification"]),
    ("signage-core", "Signage core", 0.1, [":signage-core:jacocoTestCoverageVerification"]),
    ("slides", "Slides", 1.5, [":slides:jacocoTestCoverageVerification"]),
    ("song-chords", "Song chords", 0.5, [":song-chords:jacocoTestCoverageVerification"]),
    ("song-library", "Song library", 2.5, [":song-library:jacocoTestCoverageVerification"]),
    ("songs", "Songs", 1.5, [":songs:jacocoTestCoverageVerification"]),
    ("standalone-engine", "Standalone engine", 0.5, [":standalone-engine:jacocoTestCoverageVerification"]),
    ("statistics", "Statistics", 0.5, [":statistics:jacocoTestCoverageVerification"]),
    ("telemetry", "Telemetry", 0.5, [":telemetry:jacocoTestCoverageVerification"]),
    ("theme", "Theme", 0.5, [":theme:jacocoTestCoverageVerification"]),
    ("tv", "TV", 1.0, [":tv:jacocoTestCoverageVerification"]),
    ("web", "Web", 1.0, [":web:jacocoTestCoverageVerification"]),
]

# Modules in the graph that are not in MODULES on purpose: the app runs on every change, and the
# resource modules have no tests.
NO_SUITE = {"composeApp", "strings", "icons"}

MAX_SHARDS = 4
SHARD_MINUTES = 4.0


def key(directory):
    """The key affected_modules.py prints for a module directory."""
    return directory.replace("-", "").lower()


def read_affected(path):
    affected, known = set(), set()
    for line in open(path):
        name, _, value = line.strip().partition("=")
        if not name:
            continue
        known.add(name)
        if value == "true":
            affected.add(name)
    return affected, known


def shards(affected_keys):
    """The groups the affected modules run in, heaviest first, as the `modules` job's matrix."""
    chosen = [(d, w, t) for d, _, w, t in MODULES if key(d) in affected_keys]
    if not chosen:
        return []
    total = sum(w for _, w, _ in chosen)
    count = max(1, min(MAX_SHARDS, len(chosen), math.ceil(total / SHARD_MINUTES)))
    bins = [{"minutes": 0.0, "modules": []} for _ in range(count)]
    for directory, weight, tasks in sorted(chosen, key=lambda m: (-m[1], m[0])):
        lightest = min(bins, key=lambda b: b["minutes"])
        lightest["modules"].append((directory, tasks))
        lightest["minutes"] += weight
    result = []
    for index, group in enumerate(bins, start=1):
        modules = sorted(group["modules"])
        result.append({
            "name": f"{index} of {count}",
            "modules": " ".join(d for d, _ in modules),
            "tasks": " ".join(t for _, tasks in modules for t in tasks),
        })
    return result


def unlisted(known_keys):
    """Modules the graph knows that have no row here, so nothing would ever run their suite."""
    listed = {key(d) for d, _, _, _ in MODULES} | {key(d) for d in NO_SUITE}
    return sorted(known_keys - listed)


def report_inputs(root="."):
    """JUnit report paths and check names for the modules that produced results in this run."""
    rows = [("composeApp", "App")] + [(d, n) for d, n, _, _ in MODULES]
    ran = [(d, n) for d, n in rows if glob.glob(f"{root}/{d}/build/test-results/**/TEST-*.xml", recursive=True)]
    return (
        "\n".join(f"{d}/build/test-results/**/TEST-*.xml" for d, _ in ran),
        "\n".join(n for _, n in ran),
    )


def main():
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)
    plan = sub.add_parser("shards")
    plan.add_argument("--affected", required=True)
    sub.add_parser("report-inputs")
    args = parser.parse_args()

    if args.command == "shards":
        affected, known = read_affected(args.affected)
        for name in unlisted(known):
            print(f"::warning::Module key `{name}` has no row in .github/ci/plan_ci.py, so its tests never run.",
                  file=sys.stderr)
        groups = shards(affected)
        print(f"shards={json.dumps(groups)}")
        print(f"has_modules={'true' if groups else 'false'}")
        for group in groups:
            print(f"Group {group['name']}: {group['modules']}", file=sys.stderr)
    else:
        paths, names = report_inputs()
        print("paths<<EOF")
        print(paths)
        print("EOF")
        print("names<<EOF")
        print(names)
        print("EOF")


if __name__ == "__main__":
    main()

"""The coverage comment on a pull request: every module's six JaCoCo counters against its floor.

Usage: coverage_table.py <floors.csv>, where the CSV is `./gradlew coverageFloors` --
FLOOR,<module>,<counter>,<minimum> -- so the floor shown is the floor the verification task enforces.
Reads every `*/build/reports/jacoco/*/*.xml` this run produced. Never gates: the
`jacocoTestCoverageVerification` tasks do. The same table as the desktop app's.
"""
import glob
import os
import sys
import xml.etree.ElementTree as ET

COUNTERS = ["INSTRUCTION", "BRANCH", "LINE", "COMPLEXITY", "METHOD", "CLASS"]


def read_floors(path):
    floors = {}
    if path and os.path.exists(path):
        for line in open(path):
            parts = line.strip().split(",")
            if len(parts) == 4 and parts[0] == "FLOOR":
                floors.setdefault(parts[1], {})[parts[2]] = float(parts[3]) * 100
    return floors


def read_reports(pattern="*/build/reports/jacoco/*/*.xml"):
    found = {}
    for path in glob.glob(pattern):
        module = os.path.basename(path.split("/build/reports/jacoco/")[0])
        try:
            root = ET.parse(path).getroot()
        except ET.ParseError:
            continue
        ratios = {}
        for c in root.findall("counter"):
            missed, covered = int(c.get("missed")), int(c.get("covered"))
            if missed + covered:
                ratios[c.get("type")] = 100 * covered / (missed + covered)
        if ratios:
            found[module] = ratios
    return found


def table(floors, found):
    def under(module, counter):
        floor = floors.get(module, {}).get(counter)
        actual = found.get(module, {}).get(counter)
        if floor is None or actual is None:
            return None
        gap = floor - actual
        return gap if gap > 0 else None

    breached = {m: [c for c in COUNTERS if under(m, c) is not None] for m in found}
    total = sum(len(v) for v in breached.values())
    out = ["<!-- coverage-table -->", "## Coverage"]
    if not found:
        out += ["", "No JaCoCo reports were produced in this run."]
        return "\n".join(out) + "\n"
    if total:
        modules = ", ".join(f"`{m}`" for m in sorted(breached) if breached[m])
        out += ["", f":warning: **{total} counter(s) below floor** in {modules}."]
    for module in sorted(found, key=lambda m: (m != "composeApp", m)):
        out += ["", f"### {module}" + (" :warning:" if breached.get(module) else ""), ""]
        out += ["| Counter | Floor | Actual |", "|---|---|---|"]
        for counter in COUNTERS:
            if counter not in found[module]:
                continue
            floor = floors.get(module, {}).get(counter)
            cap = "" if floor is None else f"{floor:.0f}%"
            gap = under(module, counter)
            mark = "" if gap is None else f" :warning: -{gap:.2f}pt"
            out.append(f"| {counter.title()} | {cap} | {found[module][counter]:.2f}%{mark} |")
    out += [
        "",
        "Modules whose tests did not run in this build are not listed. The floors are",
        "enforced by the `jacocoTestCoverageVerification` tasks, not by this table.",
    ]
    return "\n".join(out) + "\n"


if __name__ == "__main__":
    sys.stdout.write(table(read_floors(sys.argv[1] if len(sys.argv) > 1 else None), read_reports()))

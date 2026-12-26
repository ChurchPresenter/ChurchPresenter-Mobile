"""Tests for test_table.py: python3 -m unittest discover -s .github/ci"""
import json
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from test_table import (  # noqa: E402
    delta_lines, detekt_findings, duration, gather, golden_changes, golden_lines, table, trimmed,
)

REPO = "https://github.com/o/r"
APP = "composeApp/build/test-results/jvmTest/TEST-a.xml"


def report(tests, failures=0, errors=0, skipped=0, time=1.0, cases=""):
    return (f'<testsuite name="a.T" tests="{tests}" skipped="{skipped}" failures="{failures}" '
            f'errors="{errors}" time="{time}">{cases}</testsuite>')


def needs(*shards, **results):
    """The `needs` context, with every job successful unless [results] says otherwise."""
    names = ("prepare", "detekt", "js-tests", "app", "modules", "changed-tests", "screenshots")
    jobs = {name: {"result": results.get(name.replace("-", "_"), "success"), "outputs": {}} for name in names}
    jobs["prepare"]["outputs"]["shards"] = json.dumps([{"modules": modules} for modules in shards])
    return jobs


def gathered(files, read=gather):
    """What [read] finds from `{path: text}`, laid out as the artifacts are."""
    before = os.getcwd()
    with tempfile.TemporaryDirectory() as root:
        for path, text in files.items():
            full = os.path.join(root, path)
            os.makedirs(os.path.dirname(full), exist_ok=True)
            with open(full, "w") as f:
                f.write(text)
        os.chdir(root)
        try:
            return read()
        finally:
            os.chdir(before)


def shown(text):
    return text.split("<details>")[0]


class TableTest(unittest.TestCase):

    def test_unit_and_screenshot_tests_are_counted_apart(self):
        text = table(*gathered({
            APP: report(818, time=100),
            "composeApp/build/test-results/testDebugUnitTest/TEST-a.xml": report(466, failures=1, skipped=2, time=60),
            "composeApp/build/test-results/screenshotTest/TEST-a.xml": report(71, time=8),
            "bible/build/test-results/screenshotTest/TEST-a.xml": report(15, time=17),
            "tv/build/test-results/jvmTest/TEST-a.xml": report(40, time=3),
        }))
        self.assertIn("| App :x: | 1284 | 71 | 1352 | 2 | 1 | 2m 48s |", text)
        self.assertIn("| Bible | – | 15 | 15 | 0 | 0 | 17s |", text)
        self.assertIn("| TV | 40 | – | 40 | 0 | 0 | 3s |", text)
        self.assertIn("| **Total** | **1324** | **86** | **1407** | **2** | **1** | **3m 08s** |", text)

    def test_the_app_comes_first_then_the_modules_by_name(self):
        text = table(*gathered({f"{m}/build/test-results/jvmTest/TEST-a.xml": report(1) for m in ("tv", "composeApp", "bible")}))
        rows = [line.split(" | ")[0] for line in text.split("<details>")[1].splitlines() if line.startswith("| ")]
        self.assertEqual(["| Module", "| App", "| Bible", "| TV", "| **Total**"], rows)

    def test_a_green_run_is_one_line_above_the_fold(self):
        text = shown(table(*gathered({APP: report(5, skipped=1)}), needs(modules="skipped")))
        self.assertIn(":white_check_mark: **5 tests in 1 module:** 4 passed, 1 skipped, 0 failed, detekt clean (1s)", text)
        self.assertNotIn("| Module |", text)

    def test_a_module_whose_unit_tests_left_nothing_is_shown_though_its_screenshots_ran(self):
        files = {APP: report(5), "bible/build/test-results/screenshotTest/TEST-a.xml": report(15)}
        text = shown(table(*gathered(files), needs("bible tv", modules="failure")))
        self.assertIn(":x: **2 modules left no unit test results**", text)
        self.assertIn("| Bible :x: | no results | 15 | 15 | 0 | 0 | 1s |", text)
        self.assertIn("| TV :x: | no results | – | 0 | 0 | 0 | 0s |", text)

    def test_a_module_the_change_could_not_affect_is_not_missing(self):
        files = {APP: report(5), "bible/build/test-results/screenshotTest/TEST-a.xml": report(15)}
        self.assertIn(":white_check_mark:", table(*gathered(files), needs(modules="skipped")))

    def test_a_failed_test_is_named_with_its_kind_and_message(self):
        cases = ('<testcase classname="a.b.FindTest" name="finds"/>'
                 '<testcase classname="a.b.FindTest" name="loses"><failure message="m">stack</failure></testcase>'
                 '<testcase classname="a.b.FindTest" name="breaks"><error message="boom"/></testcase>')
        shot = '<testcase classname="a.TabScreenshotTest" name="dark"><failure>changed</failure></testcase>'
        text = table(*gathered({
            "tv/build/test-results/testDebugUnitTest/TEST-a.xml": report(3, failures=1, errors=1, cases=cases),
            "tv/build/test-results/screenshotTest/TEST-a.xml": report(1, failures=1, cases=shot),
        }))
        self.assertIn(":x: **3 tests failed**", text)
        self.assertIn("**:x: Unit test (testDebugUnitTest), TV:** `FindTest > loses`\n\n````\nstack\n````", text)
        self.assertIn("**:x: Unit test (testDebugUnitTest), TV:** `FindTest > breaks`\n\n````\nboom\n````", text)
        self.assertIn("**:x: Screenshot test, TV:** `TabScreenshotTest > dark`", text)

    def test_a_long_list_of_failures_is_cut_to_what_a_comment_holds(self):
        rows, _ = gathered({APP: report(21, failures=21)})
        text = table(rows, [("composeApp", "jvmTest", "T > t", "x" * 5000)] * 21)
        self.assertIn("…and 1 more", text)
        self.assertLess(len(text), 65536)

    def test_a_job_failing_for_a_reason_not_shown_is_named(self):
        failed = '<testcase classname="a.T" name="t"><failure>m</failure></testcase>'
        files = {APP: report(5, failures=1, cases=failed)}
        text = table(*gathered(files), needs(app="failure", js_tests="failure", changed_tests="failure"))
        self.assertIn(":x: **1 test failed and `js-tests`, `changed-tests` did not finish successfully", text)

    def test_detekt_findings_are_listed(self):
        xml = ('<checkstyle><file name="/r/bible/src/commonMain/kotlin/BibleTab.kt">'
               '<error line="7" severity="error" message="a | b&#10;c" source="detekt.MaxLineLength"/></file></checkstyle>')
        findings = gathered({"bible/build/reports/detekt/detekt.xml": xml,
                             "tv/build/reports/detekt/detekt.xml": "<checkstyle>"}, detekt_findings)
        text = table(*gathered({APP: report(5)}), needs(detekt="failure"), findings)
        self.assertIn(":x: **detekt has 1 finding**", text)
        self.assertIn("| Bible | `BibleTab.kt:7` | MaxLineLength | a \\| b c |", text)
        self.assertIn("…and 1 more", table({}, [], findings=findings * 31))

    def test_a_stack_trace_keeps_only_our_own_frames(self):
        message = "changed\n\tat org.junit.Assert.fail(A.java:1)\n\tat com.church.presenter.T.t(T.kt:9)"
        self.assertEqual("changed\n\tat com.church.presenter.T.t(T.kt:9)", trimmed(message))

    def test_a_report_cut_short_is_left_out_and_no_results_says_so(self):
        self.assertEqual(({}, []), gathered({APP: "<testsuite>"}))
        self.assertIn("No test results", table({}, []))

    def test_durations(self):
        self.assertEqual(["0s", "59s", "1m 00s"], [duration(s) for s in (0.2, 59.4, 59.8)])


class ScreenshotSectionsTest(unittest.TestCase):

    def test_a_differing_screenshot_shows_its_picture(self):
        text = "\n".join(delta_lines([
            {"module": "setup", "name": "address/empty__light", "percent": 1.25, "image": "2026-01-01_1/setup/address/empty__light.png"},
            {"module": "setup", "name": "address/full__light", "percent": 3, "image": None},
        ], REPO, "RUN"))
        url = f"{REPO}/blob/screenshot-diffs/2026-01-01_1/setup/address/empty__light.png"
        self.assertIn(f'| Setup | `address/empty__light` | 1.25% | <a href="{url}"><img src="{url}?raw=true"', text)
        self.assertIn("| Setup | `address/full__light` | 3% | in [the run's `screenshot-diffs` artifact](RUN) |", text)
        self.assertNotIn("<details>", text)

    def test_many_differing_screenshots_are_folded_and_cut(self):
        text = "\n".join(delta_lines([{"module": "tv", "name": "a", "percent": 1, "image": None}] * 21, REPO, "RUN"))
        self.assertIn("Show 21 screenshots", text)
        self.assertEqual(20, text.count("| TV |"))
        self.assertIn("…and 1 more", text)

    def test_the_goldens_a_pull_request_changes_link_before_and_after(self):
        changes = gathered({"golden-changes.tsv": "modified\tbible/screenshots/books/a__dark.png\t\n"
                                                  "added\ttv/screenshots/x/b__dark.png\t\n"
                                                  "removed\ttv/screenshots/x/c__dark.png\t\n"
                                                  "renamed\ttv/screenshots/x/e__dark.png\ttv/screenshots/x/d__dark.png\n"
                                                  "modified\tdocs/logo.png\t\n"}, golden_changes)
        text = "\n".join(golden_lines(changes, REPO, "base", "head"))
        self.assertIn("### 4 goldens changed by this pull request", text)
        self.assertIn(f"| Bible | `books/a__dark` | [before]({REPO}/blob/base/bible/screenshots/books/a__dark.png) | "
                      f"[after]({REPO}/blob/head/bible/screenshots/books/a__dark.png) |", text)
        self.assertIn("| TV | `x/b__dark` | new |", text)
        self.assertIn("| removed |", text)
        self.assertIn(f"[before]({REPO}/blob/base/tv/screenshots/x/d__dark.png)", text)

    def test_nothing_to_show_adds_nothing(self):
        self.assertEqual([], delta_lines([], REPO, "RUN") + golden_lines([], REPO, "a", "b"))


if __name__ == "__main__":
    unittest.main()

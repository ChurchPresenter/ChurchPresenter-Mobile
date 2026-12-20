"""Tests for test_table.py: python3 -m unittest discover -s .github/ci"""
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from test_table import by_module, duration, failures, table  # noqa: E402

COUNTS = {
    "composeApp jvmTest": [818, 0, 0, 100.0],
    "composeApp testDebugUnitTest": [466, 1, 2, 60.0],
    "composeApp screenshotTest": [71, 0, 0, 8.0],
    "bible screenshotTest": [15, 0, 0, 17.0],
    "tv jvmTest": [40, 0, 0, 3.0],
}


class TableTest(unittest.TestCase):

    def test_unit_and_screenshot_tests_are_counted_apart(self):
        text = table(by_module(COUNTS), [])
        self.assertIn("| App :x: | 1284 | 71 | 1352 | 2 | 1 | 2m 48s |", text)
        self.assertIn("| **Total** | **1324** | **86** | **1407** | **2** | **1** | **3m 08s** |", text)

    def test_a_kind_that_did_not_run_is_a_dash_not_a_zero(self):
        text = table(by_module(COUNTS), [])
        self.assertIn("| Bible | – | 15 | 15 | 0 | 0 | 17s |", text)
        self.assertIn("| TV | 40 | – | 40 | 0 | 0 | 3s |", text)

    def test_the_app_comes_first_then_the_modules_by_name(self):
        rows = [line.split(" | ")[0] for line in table(by_module(COUNTS), []).splitlines() if line.startswith("| ")]
        self.assertEqual(["| Module", "| App :x:", "| Bible", "| TV", "| **Total**"], rows)

    def test_a_failed_test_is_named_with_its_message(self):
        text = table(by_module(COUNTS), [("tv", "jvmTest", "FindTest > finds", "expected 1")] * 21)
        self.assertIn("**:x: TV, jvmTest:** `FindTest > finds`\n\n````\nexpected 1\n````", text)
        self.assertIn("…and 1 more", text)

    def test_no_results_says_so(self):
        self.assertIn("No test results", table({}, []))

    def test_durations(self):
        self.assertEqual(["0s", "59s", "1m 00s"], [duration(s) for s in (0.2, 59.4, 59.8)])


class FailuresTest(unittest.TestCase):

    def test_failures_and_errors_are_read_from_the_reports(self):
        xml = ('<testsuite><testcase classname="a.b.FindTest" name="finds"/>'
               '<testcase classname="a.b.FindTest" name="loses"><failure message="m">stack</failure></testcase>'
               '<testcase classname="a.b.FindTest" name="breaks"><error message="boom"/></testcase></testsuite>')
        before = os.getcwd()
        with tempfile.TemporaryDirectory() as root:
            folder = os.path.join(root, "tv", "build", "test-results", "jvmTest")
            os.makedirs(folder)
            with open(os.path.join(folder, "TEST-a.xml"), "w") as f:
                f.write(xml)
            with open(os.path.join(folder, "TEST-cut-short.xml"), "w") as f:
                f.write("<testsuite>")
            os.chdir(root)
            try:
                found = failures()
            finally:
                os.chdir(before)
        self.assertEqual([("tv", "jvmTest", "FindTest > loses", "stack"), ("tv", "jvmTest", "FindTest > breaks", "boom")], found)


if __name__ == "__main__":
    unittest.main()

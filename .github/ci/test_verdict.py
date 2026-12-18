"""Tests for verdict.py: python3 -m unittest discover -s .github/ci"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from verdict import failing, render  # noqa: E402


class FailingTest(unittest.TestCase):

    def test_success_and_a_deliberate_skip_pass(self):
        self.assertEqual({}, failing({"prepare": {"result": "success"}, "modules": {"result": "skipped"}}))

    def test_a_failure_or_a_cancellation_fails(self):
        needs = {"prepare": {"result": "success"}, "app": {"result": "failure"}, "detekt": {"result": "cancelled"}}
        self.assertEqual({"app": "failure", "detekt": "cancelled"}, failing(needs))

    def test_a_skipped_prepare_fails_since_nothing_then_ran(self):
        self.assertEqual({"prepare": "skipped"}, failing({"prepare": {"result": "skipped"}}))


class RenderTest(unittest.TestCase):

    def test_every_job_and_the_test_totals_are_listed(self):
        text = render({"app": {"result": "success"}}, {"composeApp jvmTest": [10, 1, 2, 3.0]})
        self.assertIn("| app | :white_check_mark: success |", text)
        self.assertIn("| composeApp jvmTest :x: | 10 | 7 | 1 | 2 | 3s |", text)
        self.assertIn("| **Total** | **10** | **7** | **1** | **2** | **3s** |", text)


if __name__ == "__main__":
    unittest.main()

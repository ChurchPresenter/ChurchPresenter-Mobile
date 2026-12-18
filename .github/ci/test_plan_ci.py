"""Tests for plan_ci.py: python3 -m unittest discover -s .github/ci"""
import os
import sys
import tempfile
import unittest

sys.path.insert(0, os.path.dirname(__file__))
import plan_ci  # noqa: E402


class ShardsTest(unittest.TestCase):

    def test_nothing_affected_means_no_groups(self):
        self.assertEqual([], plan_ci.shards(set()))

    def test_one_module_is_one_group_running_its_floor(self):
        groups = plan_ci.shards({"theme"})
        self.assertEqual(1, len(groups))
        self.assertEqual("theme", groups[0]["modules"])
        self.assertEqual(":theme:jacocoTestCoverageVerification", groups[0]["tasks"])

    def test_every_module_is_held_to_its_floor(self):
        for directory, _, _, tasks in plan_ci.MODULES:
            self.assertEqual([f":{directory}:jacocoTestCoverageVerification"], tasks, directory)

    def test_every_module_runs_exactly_once(self):
        everything = {plan_ci.key(d) for d, _, _, _ in plan_ci.MODULES}
        groups = plan_ci.shards(everything)
        self.assertLessEqual(len(groups), plan_ci.MAX_SHARDS)
        ran = [m for g in groups for m in g["modules"].split()]
        self.assertEqual(sorted(d for d, _, _, _ in plan_ci.MODULES), sorted(ran))

    def test_a_module_with_no_row_is_named(self):
        known = {plan_ci.key(d) for d, _, _, _ in plan_ci.MODULES} | {"composeapp", "strings", "newthing"}
        self.assertEqual(["newthing"], plan_ci.unlisted(known))


class ReadAffectedTest(unittest.TestCase):

    def test_true_and_false_lines_are_told_apart(self):
        with tempfile.NamedTemporaryFile("w", suffix=".txt", delete=False) as f:
            f.write("theme=true\ncomposables=false\n\n")
        try:
            affected, known = plan_ci.read_affected(f.name)
        finally:
            os.unlink(f.name)
        self.assertEqual({"theme"}, affected)
        self.assertEqual({"theme", "composables"}, known)


class ReportInputsTest(unittest.TestCase):

    def test_only_modules_with_results_are_reported(self):
        with tempfile.TemporaryDirectory() as root:
            os.makedirs(f"{root}/theme/build/test-results/jvmTest")
            open(f"{root}/theme/build/test-results/jvmTest/TEST-x.xml", "w").close()
            os.makedirs(f"{root}/composables/build")
            paths, names = plan_ci.report_inputs(root)
        self.assertEqual("theme/build/test-results/**/TEST-*.xml", paths)
        self.assertEqual("Theme", names)


if __name__ == "__main__":
    unittest.main()

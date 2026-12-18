"""Tests for affected_modules.py: python3 -m unittest discover -s .github/ci"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from affected_modules import affected, key  # noqa: E402

GRAPH = {
    ":theme": set(),
    ":composables": {":theme"},
    ":composeApp": {":theme", ":composables", ":signage-core"},
    ":signage-core": set(),
}


class AffectedTest(unittest.TestCase):

    def test_a_change_runs_its_module_and_every_consumer(self):
        self.assertEqual({":theme", ":composables", ":composeApp"}, affected(["theme/src/x.kt"], GRAPH))

    def test_a_leaf_change_runs_only_what_uses_it(self):
        self.assertEqual({":signage-core", ":composeApp"}, affected(["signage-core/a.kt"], GRAPH))

    def test_a_shared_build_file_runs_everything(self):
        for path in ["build.gradle.kts", "gradle/libs.versions.toml", "build-logic/src/main/kotlin/cp.test.gradle.kts"]:
            self.assertEqual(set(GRAPH), affected([path], GRAPH), path)

    def test_no_base_runs_everything(self):
        self.assertEqual(set(GRAPH), affected(None, GRAPH))

    def test_files_outside_every_module_run_nothing(self):
        self.assertEqual(set(), affected(["README.md", ".github/workflows/tests.yml"], GRAPH))

    def test_the_key_drops_dashes_and_case(self):
        self.assertEqual("signagecore", key(":signage-core"))
        self.assertEqual("composeapp", key(":composeApp"))


if __name__ == "__main__":
    unittest.main()

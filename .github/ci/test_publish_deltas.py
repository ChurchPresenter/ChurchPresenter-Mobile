"""Tests for publish_deltas.py: python3 -m unittest discover -s .github/ci"""
import contextlib
import datetime
import io
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, os.path.dirname(__file__))
from publish_deltas import BRANCH, differing, publish  # noqa: E402

TODAY = datetime.date(2026, 1, 31)


class PublishDeltasTest(unittest.TestCase):

    def setUp(self):
        root = tempfile.TemporaryDirectory()
        self.addCleanup(root.cleanup)
        self.root = Path(root.name)
        self.addCleanup(os.chdir, os.getcwd())
        os.chdir(self.root)
        self.remote = str(self.root / "remote.git")
        subprocess.run(["git", "init", "-q", "--bare", self.remote], check=True)

    def capture(self, module, name, kind="changed", picture=None):
        """What Roborazzi leaves for one capture."""
        file = name.rsplit("/", 1)[-1]
        compare = self.root / module / "build/outputs/roborazzi" / f"{file}_compare.png"
        compare.parent.mkdir(parents=True, exist_ok=True)
        compare.write_text(picture or name)
        results = self.root / module / "build/test-results/roborazzi/results"
        results.mkdir(parents=True, exist_ok=True)
        (results / f"{len(list(results.iterdir()))}_{file}.json").write_text(json.dumps({
            "type": kind, "diff_percentage": 0.0125, "compare_file_path": str(compare),
            "golden_file_path": str(self.root / module / "screenshots" / f"{name}.png"),
        }))

    def branch(self, *args):
        return subprocess.run(["git", "-C", self.remote, *args], check=True, capture_output=True, text=True).stdout.split("\n")[:-1]

    def files(self):
        return self.branch("ls-tree", "-r", "--name-only", BRANCH)

    def test_only_what_differs_is_listed(self):
        self.capture("qa", "tab/a__light")
        self.capture("qa", "tab/b__light", kind="unchanged")
        self.assertEqual([("qa", "tab/a__light", 1.25)], [(r["module"], r["name"], r["percent"]) for r in differing()])

    def test_two_states_sharing_one_picture_show_neither(self):
        self.capture("qa", "one/same__light")
        self.capture("qa", "two/same__light")
        self.capture("tv", "two/same__light")
        self.assertEqual([False, False, True], [bool(r["compare"]) for r in differing()])

    def test_pictures_are_pushed_beside_another_runs_as_one_commit(self):
        self.capture("qa", "tab/a__light")
        first = publish(differing(), self.remote, "2026-01-30_1", TODAY)
        publish(differing(), self.remote, "2026-01-31_2", TODAY)
        self.assertEqual("2026-01-30_1/qa/tab/a__light.png", first[0]["image"])
        self.assertEqual(["2026-01-30_1/qa/tab/a__light.png", "2026-01-31_2/qa/tab/a__light.png"], self.files())
        self.assertEqual(1, len(self.branch("rev-list", BRANCH)))

    def test_old_folders_go_with_the_next_push(self):
        self.capture("qa", "tab/a__light")
        for folder in ("2026-01-16_1", "2026-01-17_2", "2026-01-31_3"):
            publish(differing(), self.remote, folder, TODAY if folder.endswith("3") else datetime.date(2026, 1, 17))
        self.assertEqual(["2026-01-17_2", "2026-01-31_3"], [f.split("/")[0] for f in self.files()])

    def test_only_so_many_pictures_are_pushed(self):
        for i in range(21):
            self.capture("qa", f"tab/{i:02d}__light")
        rows = publish(differing(), self.remote, "2026-01-31_1", TODAY)
        self.assertEqual((21, 20), (len(rows), len(self.files())))
        self.assertIsNone(rows[20]["image"])

    def test_a_push_that_fails_still_lists_the_screenshots(self):
        self.capture("qa", "tab/a__light")
        with contextlib.redirect_stdout(io.StringIO()) as said:
            rows = publish(differing(), str(self.root / "secret-token"), "2026-01-31_1", TODAY)
        self.assertEqual([("tab/a__light", None)], [(r["name"], r["image"]) for r in rows])
        self.assertNotIn("secret-token", said.getvalue())

    def test_nothing_differing_pushes_nothing(self):
        self.assertEqual([], publish(differing(), self.remote, "2026-01-31_1", TODAY))
        self.assertEqual([], self.branch("branch", "--list"))


if __name__ == "__main__":
    unittest.main()

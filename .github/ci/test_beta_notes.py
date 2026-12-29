"""Tests for beta_notes.py: python3 -m unittest discover -s .github/ci"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from beta_notes import FOOTER, NOTHING_TO_NAME, PLAY_LIMIT, in_the_app, last_beta, notes, title, typed  # noqa: E402


class LastBetaTest(unittest.TestCase):

    def test_the_newest_marked_store_tag_wins(self):
        tags = [("1.0.33", "Store release 1.0.33\n"), ("1.0.32", "Store release\n\nPublic beta: yes\n"),
                ("1.0.31", "Public beta: yes")]
        self.assertEqual("1.0.32", last_beta(tags))

    def test_a_tag_that_is_not_a_store_version_is_ignored(self):
        self.assertIsNone(last_beta([("debug-main-1a2b3c", "Public beta: yes")]))


class InTheAppTest(unittest.TestCase):

    def test_documents_ci_tests_and_goldens_are_not(self):
        self.assertFalse(in_the_app(["README.md", ".github/workflows/tests.yml", "songs/AGENT.md", ".gitignore",
                                     "songs/src/jvmTest/kotlin/A.kt", "songs/screenshots/songs/a__light.png"]))

    def test_code_resources_and_dependencies_are(self):
        for path in ("songs/src/commonMain/kotlin/A.kt", "iosApp/iosApp/Info.plist", "gradle/libs.versions.toml"):
            self.assertTrue(in_the_app(["README.md", path]), path)


class TitleTest(unittest.TestCase):

    def test_a_merge_is_named_by_its_pull_request(self):
        self.assertEqual("Add a canvas", title("Merge pull request #7 from ChurchPresenter/canvas", "Add a canvas\n"))

    def test_any_other_commit_or_an_untitled_merge_keeps_its_subject(self):
        self.assertEqual("Add a canvas (#7)", title("Add a canvas (#7)", "Details"))
        self.assertEqual("Merge pull request #7", title("Merge pull request #7", ""))


class NotesTest(unittest.TestCase):

    def test_titles_are_listed_without_dependency_bumps(self):
        text = notes(["Add a canvas", "Bump ktor from 1 to 2"], PLAY_LIMIT)
        self.assertIn("- Add a canvas\n", text)
        self.assertNotIn("Bump", text)

    def test_only_dependency_bumps_still_say_something(self):
        self.assertTrue(notes(["Bump ktor from 1 to 2"], PLAY_LIMIT).startswith(NOTHING_TO_NAME))

    def test_a_long_list_stops_at_the_limit_and_keeps_the_footer(self):
        text = notes(["x" * 60] * 50, PLAY_LIMIT)
        self.assertLessEqual(len(text), PLAY_LIMIT)
        self.assertGreater(len(text), PLAY_LIMIT - 65)
        self.assertTrue(text.endswith(FOOTER))


class TypedTest(unittest.TestCase):

    def test_a_bar_or_a_new_line_ends_a_line(self):
        self.assertEqual(["One", "Two", "Three"], typed("One | - Two\nThree |"))

    def test_nothing_written_is_nothing(self):
        self.assertEqual([], typed(" | \n"))


if __name__ == "__main__":
    unittest.main()

"""Tests for changed_tests.py: python3 -m unittest discover -s .github/ci"""
import os
import sys
import unittest

sys.path.insert(0, os.path.dirname(__file__))
from changed_tests import changed_paths, task_for, test_classes  # noqa: E402

PKG = "com.church.presenter.churchpresentermobile"
ROOT = "com/church/presenter/churchpresentermobile"


def reader(files):
    return lambda path: files[path]


class TestClassesTest(unittest.TestCase):

    def test_a_common_test_runs_on_the_jvm_target(self):
        path = f"composeApp/src/commonTest/kotlin/{ROOT}/viewmodel/SongsViewModelTest.kt"
        groups = test_classes([path], reader({path: f"package {PKG}.viewmodel\n\nclass X {{\n    @Test\n"}))
        self.assertEqual({":composeApp:jvmTest": [f"{PKG}.viewmodel.SongsViewModelTest"]}, groups)

    def test_each_source_set_maps_to_the_task_that_runs_it(self):
        self.assertEqual(":theme:jvmTest", task_for("theme", "jvmTest"))
        self.assertEqual(":composeApp:testDebugUnitTest", task_for("composeApp", "androidUnitTest"))
        self.assertEqual(":signage-core:test", task_for("signage-core", "test"))
        self.assertIsNone(task_for("composeApp", "iosTest"))

    def test_the_package_line_wins_over_the_directory(self):
        path = "signage-core/src/test/kotlin/org/elsewhere/DecideTest.kt"
        groups = test_classes([path], reader({path: "// header\npackage org.churchpresenter.signage.core\n@Test\n"}))
        self.assertEqual(["org.churchpresenter.signage.core.DecideTest"], groups[":signage-core:test"])

    def test_screenshot_suites_helpers_and_main_sources_are_left_out(self):
        paths = [
            f"composeApp/src/jvmTest/kotlin/{ROOT}/screenshot/SongsScreenshotTest.kt",
            f"composables/src/jvmTest/kotlin/{ROOT}/composables/screenshot/ListsTest.kt",
            f"composeApp/src/commonTest/kotlin/{ROOT}/LibraryTestSupport.kt",
            f"composeApp/src/commonMain/kotlin/{ROOT}/SongsTest.kt",
            "README.md",
        ]
        self.assertEqual({}, test_classes(paths, reader({p: "package a.b" for p in paths})))

    def test_every_test_class_a_file_declares_is_run(self):
        path = f"theme/src/commonTest/kotlin/{ROOT}/ui/theme/TokensTest.kt"
        text = "package a\nclass SpacingTest\ninternal class RadiusTest\nclass Fixture\n"
        groups = test_classes([path], reader({path: text}))
        self.assertEqual(["a.RadiusTest", "a.SpacingTest"], groups[":theme:jvmTest"])

    def test_a_helper_named_like_a_test_is_left_out(self):
        path = f"local-content/src/commonTest/kotlin/{ROOT}/testutil/CoroutineTest.kt"
        text = f"package {PKG}.testutil\n\nfun runVmTest(body: suspend () -> Unit) = Unit\n"
        self.assertEqual({}, test_classes([path], reader({path: text})))

    def test_a_file_that_cannot_be_read_is_skipped(self):
        def unreadable(_):
            raise OSError("gone")
        self.assertEqual({}, test_classes([f"theme/src/jvmTest/kotlin/{ROOT}/ATest.kt"], unreadable))

    def test_added_modified_and_edited_renames_count_but_an_unchanged_move_does_not(self):
        name_status = "\n".join([
            "A\ttheme/src/jvmTest/kotlin/a/NewTest.kt",
            "M\ttheme/src/jvmTest/kotlin/a/EditedTest.kt",
            "R100\tcomposeApp/src/commonTest/kotlin/a/MovedTest.kt\ttheme/src/commonTest/kotlin/a/MovedTest.kt",
            "R087\tcomposeApp/src/commonTest/kotlin/a/BothTest.kt\ttheme/src/commonTest/kotlin/a/BothTest.kt",
        ])
        self.assertEqual(
            [
                "theme/src/jvmTest/kotlin/a/NewTest.kt",
                "theme/src/jvmTest/kotlin/a/EditedTest.kt",
                "theme/src/commonTest/kotlin/a/BothTest.kt",
            ],
            changed_paths(name_status),
        )


if __name__ == "__main__":
    unittest.main()

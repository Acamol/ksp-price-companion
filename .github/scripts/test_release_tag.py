import os
from pathlib import Path
import shutil
import subprocess
import tempfile
import unittest


ROOT = Path(__file__).resolve().parents[2]
TAG_SCRIPT = ROOT / ".github/scripts/release-tag.sh"
CHANGELOG_SCRIPT = ROOT / "scripts/check-changelog.sh"


class ReleaseTagTest(unittest.TestCase):
    def setUp(self):
        self.tempdir = tempfile.TemporaryDirectory()
        self.addCleanup(self.tempdir.cleanup)
        self.repo = Path(self.tempdir.name)
        (self.repo / "app").mkdir()

    def write_version(self, name, code):
        (self.repo / "app/build.gradle.kts").write_text(
            f'android {{\n    versionCode = {code}\n    versionName = "{name}"\n}}\n'
        )

    def validate(self, tag):
        env = os.environ | {"GITHUB_REF_NAME": tag}
        return subprocess.run(
            ["bash", str(TAG_SCRIPT)], cwd=self.repo, env=env,
            text=True, capture_output=True,
        )

    def test_matching_version_is_published(self):
        self.write_version("1.2.3", 42)
        result = self.validate("v1.2.3")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(
            result.stdout.splitlines(),
            ["publish=true", "version_name=1.2.3", "version_code=42"],
        )

    def test_nonrelease_tags_are_ignored(self):
        for tag in ("v1.2.3-beta", "v01.2.3", "v1.2", "v1.2.3.4"):
            with self.subTest(tag=tag):
                result = self.validate(tag)
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertEqual(result.stdout, "publish=false\n")

    def test_mismatched_version_is_rejected(self):
        self.write_version("1.2.4", 42)
        result = self.validate("v1.2.3")
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("does not match", result.stderr)

    def test_invalid_version_codes_are_rejected(self):
        for code in ("0", "2100000001", "99999999999999999999", "invalid"):
            with self.subTest(code=code):
                self.write_version("1.2.3", code)
                result = self.validate("v1.2.3")
                self.assertNotEqual(result.returncode, 0)
                self.assertIn("valid Android version", result.stderr)


class ChangelogTest(unittest.TestCase):
    def setUp(self):
        self.tempdir = tempfile.TemporaryDirectory()
        self.addCleanup(self.tempdir.cleanup)
        self.repo = Path(self.tempdir.name)
        (self.repo / "scripts").mkdir()
        (self.repo / "app").mkdir()
        (self.repo / "app/build.gradle.kts").write_text("versionCode = 42\n")
        shutil.copyfile(CHANGELOG_SCRIPT, self.repo / "scripts/check-changelog.sh")
        self.changelogs = self.repo / "fastlane/metadata/android/en-US/changelogs"
        self.changelogs.mkdir(parents=True)

    def validate(self, *args):
        return subprocess.run(
            ["bash", "scripts/check-changelog.sh", *args], cwd=self.repo,
            text=True, capture_output=True,
        )

    def test_accepts_changelog_at_character_limit(self):
        (self.changelogs / "42.txt").write_text("a" * 500, encoding="utf-8")
        result = self.validate()
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertIn("500/500", result.stdout)

    def test_rejects_missing_empty_and_long_changelogs(self):
        path = self.changelogs / "42.txt"
        for content in (None, " \n", "a" * 501):
            with self.subTest(content=content):
                if content is not None:
                    path.write_text(content, encoding="utf-8")
                self.assertNotEqual(self.validate().returncode, 0)

    def test_accepts_explicit_version_and_rejects_invalid_input(self):
        (self.changelogs / "43.txt").write_text("Changes", encoding="utf-8")
        self.assertEqual(self.validate("43").returncode, 0)
        self.assertNotEqual(self.validate("../43").returncode, 0)


if __name__ == "__main__":
    unittest.main()

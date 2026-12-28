import os
from pathlib import Path
import subprocess
import tempfile
import unittest


SCRIPT = Path(__file__).resolve().with_name("release-tag.sh")


class ReleaseTagTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.tempdir = tempfile.TemporaryDirectory()
        cls.repo = cls.tempdir.name
        cls.env = os.environ.copy()
        cls.env.update(
            GIT_AUTHOR_NAME="Test",
            GIT_AUTHOR_EMAIL="test@example.invalid",
            GIT_COMMITTER_NAME="Test",
            GIT_COMMITTER_EMAIL="test@example.invalid",
        )
        cls.git("init", "--quiet")
        cls.git("commit", "--allow-empty", "--quiet", "-m", "initial")
        for tag in ("v0.0.0", "v1.2.3", "v2099.999.999"):
            cls.git("-c", "tag.gpgSign=false", "tag", "-a", tag, "-m", "Changes")
        cls.git("-c", "tag.gpgSign=false", "tag", "v1.0.0")
        commit = cls.git("rev-parse", "HEAD").strip()
        empty_tag = subprocess.run(
            ["git", "mktag"], cwd=cls.repo, env=cls.env, check=True,
            input=f"object {commit}\ntype commit\ntag v1.0.1\n"
                  "tagger Test <test@example.invalid> 1700000000 +0000\n\n   \n",
            text=True, capture_output=True,
        )
        cls.git("update-ref", "refs/tags/v1.0.1", empty_tag.stdout.strip())

    @classmethod
    def tearDownClass(cls):
        cls.tempdir.cleanup()

    @classmethod
    def git(cls, *args):
        result = subprocess.run(
            ["git", *args], cwd=cls.repo, env=cls.env,
            check=True, text=True, capture_output=True,
        )
        return result.stdout

    def validate(self, tag):
        env = self.env | {"GITHUB_REF_NAME": tag, "GITHUB_REF": f"refs/tags/{tag}"}
        return subprocess.run(
            ["bash", str(SCRIPT)], cwd=self.repo, env=env,
            text=True, capture_output=True,
        )

    def test_annotated_tags_produce_android_versions(self):
        for tag, name, code in (
            ("v0.0.0", "0.0.0", 1),
            ("v1.2.3", "1.2.3", 1002004),
            ("v2099.999.999", "2099.999.999", 2100000000),
        ):
            with self.subTest(tag=tag):
                result = self.validate(tag)
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertEqual(
                    result.stdout.splitlines(),
                    ["publish=true", f"version_name={name}", f"version_code={code}"],
                )

    def test_nonrelease_tags_are_ignored(self):
        for tag in ("v1.2.3-beta", "v01.2.3", "v1.2", "v1.2.3.4"):
            with self.subTest(tag=tag):
                result = self.validate(tag)
                self.assertEqual(result.returncode, 0, result.stderr)
                self.assertEqual(result.stdout, "publish=false\n")

    def test_out_of_range_versions_are_rejected(self):
        for tag in ("v2100.0.0", "v1.1000.0", "v1.0.1000", "v99999999999999999999.0.0"):
            with self.subTest(tag=tag):
                result = self.validate(tag)
                self.assertNotEqual(result.returncode, 0)
                self.assertIn("version-code range", result.stderr)

    def test_lightweight_and_empty_tags_are_rejected(self):
        for tag in ("v1.0.0", "v1.0.1"):
            with self.subTest(tag=tag):
                result = self.validate(tag)
                self.assertNotEqual(result.returncode, 0)
                self.assertIn("changelog", result.stderr)


if __name__ == "__main__":
    unittest.main()

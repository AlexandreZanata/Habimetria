"""The scheduled care of the account service, over a false machine."""
import os
from pathlib import Path
import subprocess
import tempfile
import time
import unittest

CARE = Path(__file__).resolve().parents[1] / "account" / "care.sh"
ONE = "123e4567-e89b-12d3-a456-426614170001 2026-01-02T03:04:05.123456Z\n"
TWO = "123e4567-e89b-12d3-a456-426614170002 2026-02-02T03:04:05Z\n"


class CareTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        for name in ("lib/habimetria-account", "backups/habimetria-account", "bin"):
            (self.root / name).mkdir(parents=True)
        self.list = self.root / "lib/habimetria-account/deleted.txt"
        script = CARE.read_text().replace("/var/", f"{self.root}/")
        (self.root / "care.sh").write_text(script)

    def care(self, task, output, code=0):
        """Runs one task while the cluster answers this."""
        (self.root / "output").write_text(output)
        cluster = self.root / "bin/k3s"
        cluster.write_text(f"#!/bin/sh\ncat '{self.root}/output'\nexit {code}\n")
        cluster.chmod(0o755)
        environment = {"PATH": f"{self.root}/bin:{os.environ['PATH']}"}
        return subprocess.run(["sh", self.root / "care.sh", task], env=environment, capture_output=True).returncode

    def test_the_list_of_deletions_only_grows(self):
        self.assertEqual(self.care("deleted", ""), 0)
        self.assertEqual(self.care("deleted", ONE + TWO), 0)
        self.assertEqual(self.care("deleted", ONE), 0)  # A restored copy knows less.
        self.assertEqual(self.list.read_text(), ONE + TWO)

    def test_a_failed_or_cut_answer_keeps_the_list(self):
        self.care("deleted", ONE)
        self.assertNotEqual(self.care("deleted", TWO, code=1), 0)
        self.assertNotEqual(self.care("deleted", TWO[:45]), 0)
        self.assertEqual(self.list.read_text(), ONE)

    def test_old_copies_end_while_new_ones_fail(self):
        copies = self.root / "backups/habimetria-account"
        old, recent = copies / "old.dump.cms", copies / "recent.dump.cms"
        for path, days in ((old, 29.1), (recent, 28.9)):
            path.touch()
            os.utime(path, (time.time() - days * 86400,) * 2)
        self.assertNotEqual(self.care("backup", "", code=1), 0)
        self.assertEqual([p.name for p in copies.iterdir()], ["recent.dump.cms"])


if __name__ == "__main__":
    unittest.main()

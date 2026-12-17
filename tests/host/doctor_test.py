# SPDX-License-Identifier: GPL-3.0-or-later

from __future__ import annotations

import os
from pathlib import Path
import subprocess
import tempfile
import unittest


DOCTOR = Path(__file__).resolve().parents[1] / "scripts" / "doctor.sh"


class DoctorTest(unittest.TestCase):
    def run_doctor(self, *, target: str = "shell", strict: bool = False):
        env = os.environ.copy()
        for key in ("ANDROID_NDK", "ANDROID_NDK_HOME", "ANDROID_HOME", "ANDROID_SDK_ROOT"):
            env.pop(key, None)
        env["IDROID_TARGET"] = target
        args = ["/bin/sh", str(DOCTOR)]
        if strict:
            args.append("--strict")
        return subprocess.run(
            args,
            env=env,
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            check=False,
        )

    def test_accepts_supported_targets(self):
        for target in ("shell", "app", "local"):
            with self.subTest(target=target):
                result = self.run_doctor(target=target)
                self.assertNotIn("IDROID_TARGET must be", result.stdout)

    def test_rejects_unknown_target(self):
        result = self.run_doctor(target="desktop")
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("IDROID_TARGET must be shell, app, or local", result.stdout)

    def test_strict_mode_turns_warnings_into_failure(self):
        result = self.run_doctor(strict=True)
        if "WARN  " in result.stdout:
            self.assertNotEqual(result.returncode, 0)

    def test_usage_rejects_unknown_arguments(self):
        result = subprocess.run(
            ["/bin/sh", str(DOCTOR), "--unknown"],
            text=True,
            stdout=subprocess.PIPE,
            stderr=subprocess.STDOUT,
            check=False,
        )
        self.assertEqual(result.returncode, 2)
        self.assertIn("Usage:", result.stdout)


if __name__ == "__main__":
    unittest.main()

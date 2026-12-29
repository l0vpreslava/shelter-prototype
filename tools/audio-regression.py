#!/usr/bin/env python3
"""Repeat pre-audio seeded runs; compare full output and result snapshots."""
import hashlib
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CLASSES = ROOT / "core/build/classes/java/main"
OUT = Path("/tmp/opencode/audio-regression")
OUT.mkdir(parents=True, exist_ok=True)
subprocess.run(
    ["javac", "-cp", str(CLASSES), "-d", str(OUT),
     str(ROOT / "tools/playtest/Playtest.java")],
    check=True,
)

outputs = []
for seed in range(1, 6):
    for strategy in ("minimal", "no-pulse", "normal"):
        command = [
            "java", "-cp", f"{CLASSES}:{OUT}", "org.l0vpre.shelter.Playtest", str(seed),
        ]
        if strategy != "normal":
            command.append(strategy)
        outputs.append(subprocess.run(
            command, check=True, capture_output=True, text=True,
        ).stdout)

raw = "".join(outputs)
actual = [line for line in raw.splitlines() if line.startswith("RESULT")]
baseline = (ROOT / "design/audio/baseline-results.txt").read_text()
expected = [line for line in baseline.splitlines() if line.startswith("RESULT")]
digest = hashlib.sha256(raw.encode()).hexdigest()
expected_digest = next(
    line.split(": ", 1)[1] for line in baseline.splitlines()
    if line.startswith("Raw SHA256:")
)
(OUT / "output.txt").write_text(raw)
assert actual == expected, "Seeded gameplay results changed from the pre-audio baseline"
assert digest == expected_digest, "Intermediate gameplay output changed from the pre-audio baseline"
print(f"PASS: all 15 results and full intermediate output match baseline; SHA256 {digest}")

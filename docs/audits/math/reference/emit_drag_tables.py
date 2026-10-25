"""Emit pinned JBM BRL Mach/Cd tables as Kotlin float arrays for source review."""

from __future__ import annotations

import hashlib
from pathlib import Path


HERE = Path(__file__).resolve().parent
EXPECTED = {
    "G1": "0e40f44240abc62427065d5bf2db67fe4522a093e8a9a6c839f2acc930074635",
    "G7": "7338f3bfa037b9c39c39894c269e1e7d46d81c27397caab43a9260ea3607fcd8",
}


for model, expected_hash in EXPECTED.items():
    source = HERE / f"jbm_mc{model.lower()}.txt"
    data = source.read_bytes()
    actual_hash = hashlib.sha256(data).hexdigest()
    if actual_hash != expected_hash:
        raise ValueError(f"{model}: source hash changed: {actual_hash}")
    rows = [tuple(map(float, line.split())) for line in data.decode("ascii").splitlines()]
    if any(len(row) != 2 for row in rows) or any(b[0] <= a[0] for a, b in zip(rows, rows[1:])):
        raise ValueError(f"{model}: malformed Mach/Cd pairs")
    print(f"// JBM BRL {model} Cd vs Mach, sha256 {expected_hash}")
    print(f"private val {model}_DRAG_TABLE = floatArrayOf(")
    for index, (mach, cd) in enumerate(rows):
        separator = "," if index < len(rows) - 1 else ""
        print(f"    {mach:g}f, {cd:.4f}f{separator}")
    print(")")
    print()

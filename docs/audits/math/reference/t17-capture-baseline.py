"""Create-only T17 source/user-diff snapshot; no application mutation."""
from pathlib import Path
import hashlib, json, subprocess

root = Path(__file__).resolve().parents[4]
ref = root / "docs/audits/math/reference"
paths = {
    "turret": "feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TurretDialTile.kt",
    "compact": "feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/TargetGroupStatsCard.kt",
    "sidebar": "feature/target/impl/src/main/java/com/eli/ballisticspec/ui/target/components/canvas/TargetCanvasActionSidebar.kt",
}
def create(name, data):
    with (ref / name).open("xb") as stream:
        stream.write(data)
records = []
for key, relative in paths.items():
    data = (root / relative).read_bytes()
    name = f"t17-{key}-before.kt.txt"
    create(name, data)
    records.append(dict(path=relative, sha256=hashlib.sha256(data).hexdigest().upper(), snapshot=name))
create("t17-baseline-status.txt", subprocess.check_output(["git", "status", "--short", "--untracked-files=all"], cwd=root))
create("t17-baseline-owned-files.diff", subprocess.check_output(["git", "diff", "--", *paths.values()], cwd=root))
create("t17-baseline-source-pins.json", (json.dumps(records, indent=2)+"\n").encode("utf-8"))
print(json.dumps(records))

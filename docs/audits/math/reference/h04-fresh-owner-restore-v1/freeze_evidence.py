"""Freeze H04 evidence/documentation pins; never runs tests or edits application source."""
from pathlib import Path
import hashlib
import json
import xml.etree.ElementTree as ET

LEAF = Path(__file__).resolve().parent
ROOT = LEAF.parents[4]
EXCLUDED = {"evidence-manifest.json", "evidence-manifest.sha256", "index.md"}
def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest().upper()
def main():
    outcome = json.loads((LEAF / "native-01/native-outcome.json").read_text(encoding="utf-8-sig"))
    xml = LEAF / "native-01/test-result.xml"
    assert outcome["nativeExitCode"] == 0 and outcome["freshTargetXml"] is True
    assert sha(xml) == outcome["xmlSha256"] == "BC456027C337A01572CDED05B81568D906FF63EE0D788F663CF2FE06E09373E6"
    assert sha(LEAF / "capture-direct.ps1") == "0EA089080AFD8762D0B44E2A5FAACD30DE92895F42580A5F8A1AAA0A72C2F194"
    suite = ET.parse(xml).getroot()
    assert {k:suite.get(k) for k in ["tests","failures","errors","skipped"]} == {"tests":"2","failures":"0","errors":"0","skipped":"0"}
    pre, post = [json.loads((LEAF / ("native-01/" + phase + "-pins.json")).read_text(encoding="utf-8-sig")) for phase in ["pre","post"]]
    assert pre == post and pre["inheritedChanges"] == []
    original = json.loads((LEAF / "documentation-baseline.json").read_text(encoding="utf-8"))
    for row in original["packetFiles"]:
        assert sha(ROOT / row["path"]) == row["sha256"], row["path"]
    source = json.loads((LEAF / "source-manifest.json").read_text(encoding="utf-8-sig"))
    for row in source["files"]:
        assert sha(ROOT / row["path"]) == row["sha256"], row["path"]
    def pin(p):
        return {"path":p.relative_to(ROOT).as_posix(),"bytes":p.stat().st_size,"sha256":sha(p)}
    record = {"scope":"H04 desktop fresh-owner Bundle/Nav restoration evidence and B13 documentation qualification; no OS process-death/full-App-DI/science claim", "excludedLogicalFiles":sorted(EXCLUDED), "nativeTests":2, "nativeExit":0, "documentationGates":"NOT_RUN, parent-owned", "files":[pin(p) for p in sorted(LEAF.rglob("*")) if p.is_file() and p.name not in EXCLUDED], "currentAuthorityDocuments":[pin(ROOT / row["path"]) for row in original["files"]]}
    dest = LEAF / "evidence-manifest.json"
    if dest.exists():
        raise RuntimeError("Manifest already exists; preserve frozen output rather than replace it.")
    dest.write_text(json.dumps(record,indent=2)+"\n",encoding="utf-8")
    (LEAF / "evidence-manifest.sha256").write_text(sha(dest)+"  evidence-manifest.json\n",encoding="utf-8")
    print("Evidence manifest captured; native tests were not rerun. Documentation gates remain NOT_RUN.")
if __name__ == "__main__":
    main()

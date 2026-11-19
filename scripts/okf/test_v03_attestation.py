"""Attestation fixtures with synthetic computations and a detached run authority."""
import hashlib
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class V03AttestationTests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.root = Path(temporary.name)
        self.bundle = self.root / "bundle"
        self.bundle.mkdir()
        self.write("index.md", b"---\nokf_version: '0.3'\n---\n\n# Fixture\n\n* [Example](example.md)\n")
        self.attester = self.write("reviewed.py", b"""def attest(computation, receipt, claimed, *, tolerance=0.0, context=None):
    if computation != receipt["executed"] or claimed != receipt["result"]:
        return {"ok": False, "reason": "fixture comparison differs"}
    if receipt.get("need_run") and (context or {}).get("run_record", {}).get("run_id") != receipt.get("run_id"):
        return {"ok": False, "reason": "fixture run record unavailable"}
    return {"ok": True, "reason": "fixture comparison matched"}
""")
        self.receipt = self.root / "receipt.json"
        self.receipt.write_text(json.dumps({"executed": "SELECT 7;\n", "result": 7, "claimed_value": 7}), encoding="utf-8")

    def write(self, name, body):
        path = self.bundle / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(body)
        return path

    def concept(self, *, authoring="runtime: example-sql\nattester: {resource: /reviewed.py}\n",
                body="## Computation\n\n~~~sql\nSELECT 7;\n~~~\n", name="example.md"):
        return self.write(name, f"---\ntype: Attested Computation\n{authoring}---\n\n{body}".encode("utf-8"))

    def digest(self):
        return hashlib.sha256(self.attester.read_bytes()).hexdigest()

    def attest(self, concept, *args, add_pin=True, add_bundle=True, expected_exit=1):
        cli = Path(__file__).with_name("okf.py").resolve()
        command = [sys.executable, "-B", str(cli), "attest", "--concept", str(concept),
                   "--receipt", str(self.receipt), "--format", "json"]
        if add_bundle:
            command += ["--bundle", str(self.bundle)]
        if add_pin:
            command += ["--attester-sha256", self.digest()]
        invocation = subprocess.run(command + list(args), text=True, capture_output=True)
        self.assertEqual(invocation.returncode, expected_exit, invocation.stdout + invocation.stderr)
        return json.loads(invocation.stdout)

    def test_matching_receipt_needs_runtime_and_attester_in_v03(self):
        doc = self.concept(authoring="")
        self.assertIn("runtime is required", self.attest(doc, add_pin=False)["reasons"][0])
        doc = self.concept(authoring="runtime: example-sql\n")
        self.assertIn("attester.resource must declare", self.attest(doc, add_pin=False)["reasons"][0])

    def test_audited_unversioned_false_positive_is_rejected(self):
        (self.bundle / "index.md").unlink()
        doc = self.concept(authoring="")
        self.receipt.write_text('{"executed_sql": "SELECT 7;", "result_value": 7}', encoding="utf-8")
        self.assertIn("requires runtime", self.attest(doc, add_pin=False)["reasons"][0])

    def test_pin_is_external_and_attester_must_be_local(self):
        doc = self.concept()
        receipt = json.loads(self.receipt.read_bytes())
        receipt["attester_sha256"] = self.digest()
        self.receipt.write_text(json.dumps(receipt), encoding="utf-8")
        self.assertIn("separately supplied SHA-256", self.attest(doc, add_pin=False)["reasons"][0])
        bad_pin = self.attest(doc, "--attester-sha256", "0" * 64, add_pin=False)
        self.assertIn("differs from", bad_pin["reasons"][0])
        (self.root / "escape.py").write_bytes(self.attester.read_bytes())
        escaping = self.concept(authoring="runtime: example-sql\nattester: {resource: ../escape.py}\n")
        self.assertIn("unavailable inside the bundle", self.attest(escaping)["reasons"][0])

    def test_explicit_computation_file_overrides_body_and_missing_file_fails(self):
        authoring = "runtime: example-sql\nattester: {resource: /reviewed.py}\ncomputation: /query%20file.sql\n"
        doc = self.concept(authoring=authoring, body="## Computation\n\n~~~sql\nSELECT 99;\n~~~\n")
        self.assertIn("computation is unavailable", self.attest(doc)["reasons"][0])
        self.write("query file.sql", b"SELECT 7;\n")
        result = self.attest(doc, expected_exit=0)
        self.assertTrue(result["attested"])
        self.assertEqual(result["computationSha256"], hashlib.sha256(b"SELECT 7;\n").hexdigest())

    def test_fence_is_scoped_to_computation_heading(self):
        doc = self.concept(
            name="computations/example.md",
            body="## Example\n\n~~~~\n## Computation\nSELECT 8;\n~~~~\n\n### Computation ###\n"
                 "#### Details\n\n~~~sql\nSELECT 7;\n~~~\n\n~~~sql\nSELECT 99;\n~~~\n",
        )
        result = self.attest(doc, add_bundle=False, expected_exit=0)
        self.assertEqual(result["reason"], "fixture comparison matched")
        doc = self.concept(body="### Computation\n\nNo code.\n\n## Elsewhere\n\n~~~sql\nSELECT 7;\n~~~\n")
        self.assertIn("no computation file or fence", self.attest(doc)["reasons"][0])

    def test_attester_boolean_and_reason_are_used_without_legacy_fallback(self):
        doc = self.concept()
        self.attester.write_bytes(b"def attest(*args, **kwargs):\n    return {'ok': False, 'reason': 'authoritative result differed'}\n")
        self.assertEqual(self.attest(doc)["reasons"], ["authoritative result differed"])
        self.attester.write_bytes(b"def attest(*args, **kwargs):\n    return {'ok': 'true'}\n")
        self.assertIn("boolean ok", self.attest(doc)["reasons"][0])

    def test_detached_run_record_and_external_pin(self):
        doc = self.concept()
        receipt = {"executed": "SELECT 7;\n", "result": 7, "claimed_value": 7, "need_run": True, "run_id": "run-one"}
        self.receipt.write_text(json.dumps(receipt), encoding="utf-8")
        self.assertIn("unavailable", self.attest(doc)["reasons"][0])
        run = self.root / "run.json"
        run.write_text('{"run_id": "run-one"}', encoding="utf-8")
        authority = hashlib.sha256(run.read_bytes()).hexdigest()
        args = ("--run-record", str(run), "--run-record-sha256", authority)
        self.assertEqual(self.attest(doc, *args, expected_exit=0)["runRecordSha256"], authority)
        run.write_text('{"run_id": "different"}', encoding="utf-8")
        self.assertIn("SHA-256 differs", self.attest(doc, *args)["reasons"][0])
        direct = self.attest(doc, "--run-record", str(self.receipt), "--run-record-sha256", authority)
        self.assertIn("must be detached", direct["reasons"][0])

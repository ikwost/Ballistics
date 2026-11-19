"""Exact citation coverage against actual files and a detached fixture record."""
import hashlib
import json
import unittest
from pathlib import Path

import coverage_attestation as coverage
import test_portable_bundle


class CoverageAttestationTests(unittest.TestCase):
    def setUp(self):
        fixture = test_portable_bundle.PortableBundleTests()
        fixture.setUp()
        self.addCleanup(fixture.doCleanups)
        self.fixture = fixture
        self.package = fixture.output
        fixture.build()
        self.bundle = fixture.repo / "measurement"
        self.bundle.mkdir()
        (self.bundle / "index.md").write_text(
            "---\nokf_version: '0.3'\n---\n\n# Coverage fixture\n\n* [Computation](measure.md)\n",
            encoding="utf-8",
        )
        for name in ("coverage_attestation.py", "coverage_computation.py"):
            (self.bundle / name).write_bytes(Path(__file__).with_name(name).read_bytes())
        self.concept = self.bundle / "measure.md"
        self.concept.write_text(
            """---
type: Attested Computation
runtime: python
computation: /coverage_computation.py
parameters:
  - {name: revision, type: string, required: true}
  - {name: tree, type: string, required: true}
  - {name: package_sha256, type: string, required: true}
  - {name: inventory_sha256, type: string, required: true}
  - {name: policy_sha256, type: string, required: true}
executor: {receipt: [run_id, attempt_id, parameters, result]}
attester: {resource: /coverage_attestation.py}
---

# Fixture measurement
""", encoding="utf-8",
        )
        self.attester_pin = hashlib.sha256((self.bundle / "coverage_attestation.py").read_bytes()).hexdigest()
        self.record_file = fixture.repo / "authority.json"
        self.receipt_file = fixture.repo / "receipt.json"
        self.establish_run()

    def establish_run(self):
        fixture = self.fixture
        observation = coverage.observe_coverage(fixture.repo, fixture.revision, fixture.policy(), self.package)
        self.record = coverage.record_coverage_run(observation, run_id="owner-fixture", attempt_id="attempt-one")
        self.write_record()
        self.receipt = {key: self.record[key] for key in ("run_id", "attempt_id", "parameters", "result")}
        self.write_receipt()

    def write_record(self):
        raw = json.dumps(self.record, sort_keys=True).encode()
        self.record_file.write_bytes(raw)
        self.record_pin = hashlib.sha256(raw).hexdigest()

    def write_receipt(self):
        self.receipt_file.write_text(json.dumps(self.receipt), encoding="utf-8")

    def verify(self, **overrides):
        fixture = self.fixture
        options = {
            "attester_sha256": self.attester_pin, "run_record": self.record_file,
            "run_record_sha256": self.record_pin,
        }
        options.update(overrides)
        return coverage.attest_coverage(
            fixture.repo, fixture.revision, fixture.policy(), self.package, self.bundle, self.concept,
            self.receipt_file, **options,
        )

    def test_counts_include_duplicate_checkout_occurrences(self):
        self.assertEqual(self.record["result"], {"numerator": 5, "denominator": 5})
        verdict = self.verify()
        self.assertTrue(verdict["attested"], verdict)
        self.assertEqual(verdict["reason"], "local fixture coverage 5/5")
        self.assertEqual(verdict["runRecordSha256"], self.record_pin)

    def test_release_requires_the_owner_pin_and_matching_scope(self):
        missing = self.verify(scope="OWNER_RELEASE", run_record_sha256=None)
        self.assertIn("owner's detached run record", missing["reasons"][0])
        mismatched = self.verify(scope="OWNER_RELEASE")
        self.assertIn("unsupported identity", mismatched["reasons"][0])

        fixture = self.fixture
        observation = coverage.observe_coverage(fixture.repo, fixture.revision, fixture.policy(), self.package)
        self.record = coverage.record_coverage_run(
            observation, run_id=self.receipt["run_id"], attempt_id=self.receipt["attempt_id"], scope="OWNER_RELEASE",
        )
        self.write_record()

        self.assertFalse(self.verify()["attested"])
        verdict = self.verify(scope="OWNER_RELEASE")
        self.assertTrue(verdict["attested"], verdict)
        self.assertEqual(verdict["reason"], "release coverage 5/5")

    def test_receipt_cannot_supply_or_rewrite_authoritative_run(self):
        self.receipt["run_record"] = self.record
        self.write_receipt()
        result = self.verify(run_record=None, run_record_sha256=None)
        self.assertIn("run record is unavailable", result["reasons"][0])
        pinned = self.record_pin
        self.record["attempt_id"] = "unrecorded"
        self.write_record()
        self.assertIn("SHA-256 differs", self.verify(run_record_sha256=pinned)["reasons"][0])
        self.assertIn("run or attempt differs", self.verify()["reasons"][0])

    def test_wrong_parameters_or_forged_integer_pair_fail(self):
        self.receipt["parameters"] = {**self.receipt["parameters"], "policy_sha256": "0" * 64}
        self.write_receipt()
        self.assertIn("parameters differ", self.verify()["reasons"][0])
        self.receipt["parameters"] = self.record["parameters"]
        self.receipt["result"] = {"numerator": 5.0, "denominator": 5}
        self.write_receipt()
        self.assertIn("integers differ", self.verify()["reasons"][0])
        self.receipt["result"] = self.record["result"]
        self.write_receipt()
        self.assertIn("integers differ", self.verify(claimed_value={"numerator": 4, "denominator": 5})["reasons"][0])
        self.record["result"] = {"numerator": 6, "denominator": 6}
        self.write_record()
        self.receipt["result"] = self.record["result"]
        self.write_receipt()
        self.assertIn("integers differ", self.verify()["reasons"][0])

    def test_substituted_payload_and_omitted_occurrence_fail_observation(self):
        asset = self.package / "evidence" / "image.bin"
        original = asset.read_bytes()
        asset.write_bytes(b"substituted")
        self.assertIn("payload does not match", self.verify()["reasons"][0])
        asset.write_bytes(original)
        concept = self.package / "contract.md"
        concept.write_bytes(concept.read_bytes().replace(b" and [again][record]", b"", 1))
        self.assertIn("reference multiplicity differs", self.verify()["reasons"][0])

    def test_zero_denominator_has_an_explicit_result(self):
        fixture = self.fixture
        fixture.revision, fixture.tree = "c" * 40, "d" * 40
        fixture.policy_data.update(revision=fixture.revision, copies=[])
        fixture.blobs["docs/contract.md"] = b"---\ntype: Reference\n---\n\n# Local\n\n[Remote](https://example.org)\n"
        self.package = fixture.repo / "zero"
        fixture.build(self.package)
        self.establish_run()
        self.assertEqual(self.record["result"], {"numerator": 0, "denominator": 0})
        verdict = self.verify()
        self.assertTrue(verdict["attested"], verdict)
        self.assertEqual(verdict["reason"], "no applicable occurrences")

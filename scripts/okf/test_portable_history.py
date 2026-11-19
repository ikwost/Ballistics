"""Frozen renditions and per-occurrence historical payload qualification."""
import hashlib
import json
import unittest

import portable_bundle as portable
import test_portable_bundle
from okf import inspect
from portable_references import parse_document


class PortableHistoryTests(unittest.TestCase):
    def setUp(self):
        fixture = test_portable_bundle.PortableBundleTests()
        fixture.setUp()
        self.addCleanup(fixture.doCleanups)
        self.fixture = fixture
        self.source = "evidence/Read Me.md"
        self.literal = "../evidence/Read%20Me.md?view=archive#verified-result"
        self.output = fixture.output
        self.view = self.output / "contract.md"
        self.raw_path = "historical/original-contract.txt"
        self.map_path = "historical/identity.json"
        self.history_assets = {
            "first": b"# Verified result\r\n\r\nOriginal archive A.\r\n",
            "second": b"# Verified result\n\nOriginal archive B.\n",
        }
        self.seal()

    @staticmethod
    def pins(raw):
        blob = hashlib.sha1(f"blob {len(raw)}\0".encode() + raw).hexdigest()
        return {"blob": blob, "sha256": portable.sha256(raw), "bytes": len(raw)}

    def seal(self, shared_destination=False):
        fixture = self.fixture
        key = "docs/contract.md"
        base = fixture.blobs[key].split(b"\n## Historical sample", 1)[0]
        if shared_destination:
            body = f"\n## Historical sample\n\n[Earlier][archive] and [Later][archive].\n\n[archive]: {self.literal}\n"
        else:
            body = f"\n## Historical sample\n\n[Earlier]({self.literal}) and [Later]({self.literal}).\n"
        self.authored = base + body.encode()
        fixture.blobs[key] = self.authored
        fixture.policy_data["frozen"] = ["contract.md"]
        original_identity = self.pins(self.authored)
        records = []
        reference_sites = parse_document(self.authored, "contract.md").references
        ordinals = [i for i, ref in enumerate(reference_sites, 1) if ref.value == self.literal]
        bindings = []
        for ordinal, (label, bytes_) in zip(ordinals, self.history_assets.items(), strict=True):
            storage = f"archive/{label}/raw.txt"
            fixture.blobs[storage] = bytes_
            records.append({
                "id": label, "registration": "fixture", "container": f"archives/{label}.zip",
                "member": "canonical/evidence.txt", "storagePath": storage,
                "destination": f"historical/{label}.txt", **self.pins(bytes_),
            })
            bindings.append({
                "document": "contract.md", "documentBlob": original_identity["blob"], "ordinal": ordinal,
                "field": "markdown.link", "literal": self.literal, "gitPath": self.source, "recordId": label,
            })
        self.registry = {
            "schema": 1, "revision": fixture.revision, "tree": fixture.tree, "mapping": self.map_path,
            "frozen": [{"document": "contract.md", "destination": self.raw_path, **original_identity}],
            "records": records, "bindings": bindings,
        }
        self.pin_registry()

    def pin_registry(self):
        self.detached = json.dumps(self.registry, sort_keys=True).encode("utf-8")
        self.fixture.policy_data["historicalRegistrySha256"] = portable.sha256(self.detached)

    def build(self):
        fixture = self.fixture
        return portable.build_candidate(fixture.repo, fixture.revision, fixture.policy(), self.output,
                                        lfs_root=fixture.lfs, historical_registry=self.detached)

    def verify(self, *, without_registry=False):
        fixture = self.fixture
        return portable.verify_candidate(fixture.repo, fixture.revision, fixture.policy(), self.output,
                                         historical_registry=None if without_registry else self.detached)

    def test_same_concept_id_retains_raw_bytes_and_two_historical_payloads(self):
        result = self.build()
        self.assertEqual(result, self.verify())
        self.assertEqual(result["conceptIds"], ["contract"])
        self.assertEqual((self.output / self.raw_path).read_bytes(), self.authored)
        uri = "?view=archive#verified-result"
        view = self.view.read_text(encoding="utf-8")
        self.assertIn(f"[Earlier](/historical/first.txt{uri})", view)
        self.assertIn(f"[Later](/historical/second.txt{uri})", view)
        self.assertNotEqual(self.view.read_bytes(), self.authored)
        records = [row for row in result["references"] if "historicalRecord" in row]
        self.assertEqual([row["gitPath"] for row in records], [self.source, self.source])
        self.assertEqual([row["gitBlob"] for row in records], [self.pins(self.fixture.evidence)["blob"]] * 2)
        self.assertEqual([row["historicalPayloadBlob"] for row in records],
                         [self.pins(data)["blob"] for data in self.history_assets.values()])
        for key, data in self.history_assets.items():
            self.assertEqual((self.output / "historical" / f"{key}.txt").read_bytes(), data)
        identity = json.loads((self.output / self.map_path).read_bytes())
        self.assertEqual(identity["registrySha256"], portable.sha256(self.detached))
        original_view, = identity["frozen"]
        self.assertEqual(original_view["document"], "contract.md")
        self.assertEqual(original_view["sha256"], portable.sha256(self.authored))
        self.assertEqual(original_view["viewSha256"], portable.sha256(self.view.read_bytes()))
        issues, discovered = inspect(self.output, self.fixture.repo / "missing-checkout", "spec")
        self.assertFalse(any(issues.values()), issues)
        self.assertEqual([path.name for path in discovered], ["contract.md"])

    def test_verifier_requires_the_frozen_original_and_exact_registration_map(self):
        self.build()
        raw = self.output / self.raw_path
        raw.unlink()
        with self.assertRaisesRegex(ValueError, "membership differs"):
            self.verify()
        raw.write_bytes(self.view.read_bytes())
        with self.assertRaisesRegex(ValueError, "payload does not match"):
            self.verify()
        raw.write_bytes(self.authored)
        identity_path = self.output / self.map_path
        identity = json.loads(identity_path.read_bytes())
        identity_path.unlink()
        with self.assertRaisesRegex(ValueError, "membership differs"):
            self.verify()
        identity["frozen"][0]["blob"] = "0" * 40
        identity_path.write_text(json.dumps(identity), encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "identity map differs"):
            self.verify()

    def test_swapped_archive_bytes_fail_even_with_forged_candidate_map(self):
        self.build()
        (self.output / "historical/first.txt").write_bytes(self.history_assets["second"])
        identity_path = self.output / self.map_path
        identity = json.loads(identity_path.read_bytes())
        identity["records"][0].update(self.pins(self.history_assets["second"]))
        identity_path.write_text(json.dumps(identity), encoding="utf-8")
        with self.assertRaisesRegex(ValueError, "payload does not match"):
            self.verify()

    def test_detached_registration_and_source_pins_are_required(self):
        self.build()
        with self.assertRaisesRegex(ValueError, "requires a detached"):
            self.verify(without_registry=True)
        self.registry["bindings"][0]["literal"] = "wrong"
        self.detached = json.dumps(self.registry, sort_keys=True).encode("utf-8")
        with self.assertRaisesRegex(ValueError, "SHA-256 differs"):
            self.verify()
        self.pin_registry()
        with self.assertRaisesRegex(ValueError, "occurrence pin differs"):
            self.verify()
        self.registry["bindings"][0]["literal"] = self.literal
        self.registry["records"][1]["blob"] = "0" * 40
        self.pin_registry()
        with self.assertRaisesRegex(ValueError, "historical bytes or blob differ"):
            self.verify()

    def test_distinct_records_cannot_rewrite_one_shared_markdown_definition(self):
        self.seal(shared_destination=True)
        with self.assertRaisesRegex(ValueError, "shared Markdown destination"):
            self.build()
        self.assertFalse(self.output.exists())

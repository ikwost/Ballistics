"""Raw H01 handoff fixtures independent of repository archive contents."""
import hashlib
import json
import stat
import tempfile
import unittest
import zipfile
from pathlib import Path

import portable_bundle as portable
import test_portable_bundle
from h01_archive import Qualification, open_member


def sha256(raw):
    return hashlib.sha256(raw).hexdigest()


class H01ArchiveTests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.archive = Path(temporary.name) / "archive.zip"
        self.revision, self.tree = "a" * 40, "b" * 40
        self.members = {
            "manifest.json": b"[]\n",
            "report.md": b"# Historical report\r\n",
            "runner.txt": b"\xff\xfe" + "earlier output\r\n".encode("utf-16-le"),
        }
        self.write_archive(self.members)
        archive = self.input("docs/archive.zip", self.archive.read_bytes())
        helpers = [self.input(f"scripts/agent/{name}", b"fixture") for name in ("common.ps1", "documentation.psd1")]
        parent = self.input("docs/manifest.json", b"parent")
        metadata = self.input("docs/metadata.json", b"metadata")
        records = []
        for name, raw in self.members.items():
            if name == "report.md":
                kind, live = "registered-metadata-view", b"---\n---\n" + raw
            elif name == "runner.txt":
                kind, live = "strict-utf8-conversion", raw[2:].decode("utf-16-le").encode("utf-8")
            else:
                kind, live = "byte-exact-live", raw
            item = self.input(f"docs/live/{name}", live)
            records.append({
                "member": name, "sha256": sha256(raw), "bytes": len(raw),
                "logicalGitPath": item["gitPath"], "liveView": kind, "live": item,
            })
        self.data = {
            "schema": 1, "family": "H01", "verdict": "PASS", "revision": self.revision, "tree": self.tree,
            "validators": ["Test-NativeMetadataRegistrations", "Test-NativeLogResolution"],
            "registration": {
                "parentManifest": parent, "metadataManifest": metadata,
                "sourceManifestMember": "manifest.json", "sourceManifestSha256": sha256(self.members["manifest.json"]),
            },
            "archive": archive, "inputs": [archive, *helpers, parent, metadata, *(row["live"] for row in records)],
            "records": records,
        }

    def write_archive(self, members, *, symlink=None):
        with zipfile.ZipFile(self.archive, "w") as bundle:
            for name, raw in members.items():
                entry = zipfile.ZipInfo(name)
                if name == symlink:
                    entry.create_system = 3
                    entry.external_attr = stat.S_IFLNK << 16
                bundle.writestr(entry, raw)

    @staticmethod
    def input(path, raw):
        return {"gitPath": path, "blob": hashlib.sha1(f"blob {len(raw)}\0".encode() + raw).hexdigest(),
                "sha256": sha256(raw), "bytes": len(raw), "storage": "git-blob"}

    def qualification(self, *, pin=None, revision=None):
        raw = json.dumps(self.data).encode("utf-8")
        return Qualification.read(raw, pin=pin or sha256(raw), revision=revision or self.revision, tree=self.tree)

    def repin_archive_for_fixture(self):
        self.data["archive"].update(self.input("docs/archive.zip", self.archive.read_bytes()))

    def test_raw_member_descriptor_keeps_live_view_identity_separate(self):
        proof = self.qualification()
        with open_member(proof, self.archive, "report.md") as (record, stream):
            raw = stream.read()
        self.assertEqual(raw, self.members["report.md"])
        self.assertEqual(record["sha256"], sha256(raw))
        self.assertNotEqual(record["live"]["sha256"], record["sha256"])
        self.assertEqual(record["liveView"], "registered-metadata-view")
        self.assertEqual(record["qualificationSha256"], proof.digest)

    def test_pin_candidate_validator_and_live_identity_are_required(self):
        with self.assertRaisesRegex(ValueError, "independent pin"):
            self.qualification(pin="0" * 64)
        with self.assertRaisesRegex(ValueError, "revision or tree"):
            self.qualification(revision="0" * 40)
        self.data["validators"].pop()
        with self.assertRaisesRegex(ValueError, "both required"):
            self.qualification()
        self.data["validators"].append("Test-NativeLogResolution")
        self.data["records"][1]["live"] = {**self.data["records"][1]["live"], "sha256": "0" * 64}
        with self.assertRaisesRegex(ValueError, "live identity differs"):
            self.qualification()

    def test_archive_pin_and_exact_member_case_are_required(self):
        proof = self.qualification()
        with self.assertRaisesRegex(ValueError, "member was not qualified"):
            with open_member(proof, self.archive, "Report.md"):
                self.fail("wrong-case member escaped qualification")
        self.archive.write_bytes(self.archive.read_bytes() + b"changed")
        with self.assertRaisesRegex(ValueError, "archive bytes differ"):
            with open_member(proof, self.archive, "report.md"):
                self.fail("substituted container escaped qualification")

    def test_full_zip_inventory_and_unselected_raw_members_are_checked(self):
        self.write_archive({**self.members, "extra.txt": b"unexpected"})
        self.repin_archive_for_fixture()
        with self.assertRaisesRegex(ValueError, "inventory differs"):
            with open_member(self.qualification(), self.archive, "report.md"):
                self.fail("incomplete qualification yielded an alias")
        self.write_archive(self.members)
        self.repin_archive_for_fixture()
        self.data["records"][2]["sha256"] = "0" * 64
        with self.assertRaisesRegex(ValueError, "raw member differs from its pin: runner.txt"):
            with open_member(self.qualification(), self.archive, "report.md"):
                self.fail("a bad sibling pin yielded an alias")

    def test_raw_member_length_is_required(self):
        self.data["records"][2]["bytes"] += 1
        with self.assertRaisesRegex(ValueError, "invalid H01 ZIP member shape: runner.txt"):
            with open_member(self.qualification(), self.archive, "report.md"):
                self.fail("a bad raw length yielded an alias")

    def test_zip_links_are_rejected_even_with_matching_container_pin(self):
        self.write_archive(self.members, symlink="runner.txt")
        self.repin_archive_for_fixture()
        with self.assertRaisesRegex(ValueError, "invalid H01 ZIP member shape"):
            with open_member(self.qualification(), self.archive, "report.md"):
                self.fail("a ZIP link escaped validation")


class PortableH01Tests(unittest.TestCase):
    def setUp(self):
        self.fixture = test_portable_bundle.PortableBundleTests()
        self.fixture.setUp()
        self.addCleanup(self.fixture.doCleanups)
        self.native = H01ArchiveTests()
        self.native.setUp()
        self.addCleanup(self.native.doCleanups)
        fixture, native = self.fixture, self.native
        archive = native.data["archive"]
        pointer = (f"version https://git-lfs.github.com/spec/v1\noid sha256:{archive['sha256']}\n"
                   f"size {archive['bytes']}\n").encode()
        self.hydrated = fixture.lfs / archive["sha256"]
        self.hydrated.write_bytes(native.archive.read_bytes())
        archive.update(blob=test_portable_bundle.blob_identity(pointer), storage="git-lfs-payload")

        self.raw = native.members["report.md"]
        self.live = b"---\n---\n" + self.raw
        git_path = "docs/live/report.md"
        literal = f"../{git_path}"
        document = (f"---\ntype: Reference\n---\n\n# Report captures\n\n"
                    f"[Raw native report]({literal}) and [Live metadata view]({literal}).\n").encode()
        fixture.blobs = {
            "fixture/index.md": b"---\nokf_version: '0.2'\n---\n\n# Fixture\n\n[Captures](report.md)\n",
            "fixture/report.md": document,
            "scripts/agent/common.ps1": b"fixture",
            "scripts/agent/documentation.psd1": b"fixture",
            "docs/manifest.json": b"parent",
            "docs/metadata.json": b"metadata",
            "docs/archive.zip": pointer,
            "docs/live/manifest.json": native.members["manifest.json"],
            git_path: self.live,
            "docs/live/runner.txt": native.members["runner.txt"][2:].decode("utf-16-le").encode("utf-8"),
        }
        self.record = {"id": "raw-h01", "provider": "H01", "registration": "H01", "container": archive["gitPath"],
                       "member": "report.md", "sha256": sha256(self.raw), "bytes": len(self.raw),
                       "destination": "history/original-report.txt"}
        self.binding = {"document": "report.md", "documentBlob": test_portable_bundle.blob_identity(document),
                        "ordinal": 1, "field": "markdown.link", "literal": literal, "gitPath": git_path,
                        "recordId": self.record["id"]}
        self.registry = {"schema": 1, "revision": fixture.revision, "tree": fixture.tree, "mapping": "history/identity.json",
                         "frozen": [], "records": [self.record], "bindings": [self.binding]}
        self.proof = json.dumps(native.data).encode()
        fixture.policy_data = {"schema": 1, "revision": fixture.revision, "bundle": "fixture", "audience": "fixture only",
                               "files": ["index.md", "report.md"], "h01QualificationSha256": sha256(self.proof),
                               "copies": [{"gitPath": git_path, "destination": "evidence/live-report.txt", "sha256": sha256(self.live)}]}

    def run_portable(self, command, **overrides):
        fixture = self.fixture
        registry = json.dumps(self.registry).encode()
        fixture.policy_data["historicalRegistrySha256"] = sha256(registry)
        options = {"lfs_root": fixture.lfs, "historical_registry": registry, "h01_qualification": self.proof}
        return command(fixture.repo, fixture.revision, fixture.policy(), fixture.output, **(options | overrides))

    def test_build_and_verify_keep_native_member_and_live_view_distinct(self):
        built = self.run_portable(portable.build_candidate)
        self.assertEqual(built, self.run_portable(portable.verify_candidate))
        output = self.fixture.output
        self.assertEqual((output / "history/original-report.txt").read_bytes(), self.raw)
        self.assertEqual((output / "evidence/live-report.txt").read_bytes(), self.live)
        self.assertFalse((output / "archive.zip").exists())
        identity = json.loads((output / "history/identity.json").read_bytes())["records"][0]["qualifiedArchive"]
        self.assertEqual(identity["containerBlob"], self.native.data["archive"]["blob"])
        self.assertEqual(identity["live"]["sha256"], sha256(self.live))
        self.assertEqual(identity["sha256"], sha256(self.raw))
        source = next(row for row in built["references"] if row.get("historicalRecord"))
        self.assertEqual(source["historicalArchive"], identity)
        self.assertEqual(source["gitBlob"], identity["live"]["blob"])
        self.assertNotIn("historicalPayloadBlob", source)
        with self.assertRaisesRegex(ValueError, "policy-pinned detached qualification"):
            self.run_portable(portable.verify_candidate, h01_qualification=None)
        with self.assertRaisesRegex(ValueError, "independent pin"):
            self.run_portable(portable.verify_candidate, h01_qualification=self.proof + b"\n")
        (output / "history/original-report.txt").write_bytes(self.live)
        with self.assertRaisesRegex(ValueError, "candidate H01 raw bytes differ"):
            self.run_portable(portable.verify_candidate)

    def test_archive_and_member_identity_are_checked_beyond_registry_pin(self):
        for key, substitute, error in (
            ("container", "docs/another.zip", "archive or raw member pin differs"),
            ("member", "Report.md", "member was not qualified"),
            ("sha256", "0" * 64, "archive or raw member pin differs"),
        ):
            with self.subTest(key=key):
                original = self.record[key]
                self.record[key] = substitute
                with self.assertRaisesRegex(ValueError, error):
                    self.run_portable(portable.build_candidate)
                self.record[key] = original
        self.binding["gitPath"] = "docs/live/runner.txt"
        with self.assertRaisesRegex(ValueError, "qualified logical Git path"):
            self.run_portable(portable.build_candidate)
        self.assertFalse(self.fixture.output.exists())

    def test_build_and_verification_require_the_separate_hydrated_archive(self):
        with self.assertRaisesRegex(ValueError, "LFS payload unavailable"):
            self.run_portable(portable.build_candidate, lfs_root=None)
        self.assertFalse(self.fixture.output.exists())
        self.run_portable(portable.build_candidate)
        with self.assertRaisesRegex(ValueError, "LFS payload unavailable"):
            self.run_portable(portable.verify_candidate, lfs_root=None)
        self.hydrated.write_bytes(b"other archive")
        with self.assertRaisesRegex(ValueError, "does not match expected SHA-256 and size"):
            self.run_portable(portable.verify_candidate)

    def test_qualification_requires_all_exact_candidate_inputs(self):
        self.fixture.blobs["docs/live/runner.txt"] = b"mismatched live view"
        with self.assertRaisesRegex(ValueError, "qualified H01 input differs.*docs/live/runner.txt"):
            self.run_portable(portable.build_candidate)

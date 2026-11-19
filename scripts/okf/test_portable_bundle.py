"""Preservation fixtures for the local producer and source-to-output verifier."""
import contextlib
import hashlib
import io
import json
import sys
import tempfile
import tracemalloc
import unittest
from pathlib import Path
from unittest.mock import patch

import check_change_selection
import portable_bundle as portable
from okf import inspect
from portable_io import BLOCK_BYTES


def blob_identity(raw):
    digest = hashlib.sha1(f"blob {len(raw)}\0".encode())
    digest.update(raw)
    return digest.hexdigest()


class FixtureBatch:
    def __init__(self, fixture, repo):
        fixture.assertEqual(repo, fixture.repo)
        self.fixture = fixture

    def __enter__(self):
        self.fixture.batch_count += 1
        self.inventory = {blob_identity(raw): raw for raw in self.fixture.blobs.values()}
        return self

    def __exit__(self, *exception):
        self.inventory.clear()

    def chunks(self, oid):
        raw = self.inventory[oid]
        for index in range(0, len(raw), BLOCK_BYTES):
            block = raw[index:index + BLOCK_BYTES]
            self.fixture.max_git_chunk = max(self.fixture.max_git_chunk, len(block))
            yield block


class PortableBundleTests(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.repo = Path(directory.name).resolve()
        self.revision = "a" * 40
        self.tree = "b" * 40
        self.evidence = b"---\ntype: Evidence\n---\n\n# Verified result\n\nThe fixture record.\n"
        self.lfs_bytes = b"\x00fixture asset\xff"
        self.lfs_oid = portable.sha256(self.lfs_bytes)
        self.pointer = f"version https://git-lfs.github.com/spec/v1\noid sha256:{self.lfs_oid}\nsize {len(self.lfs_bytes)}\n".encode()
        self.blobs = {
            "docs/index.md": b"---\nokf_version: '0.2'  # authored version\n---\n\n# Fixture\n\n* [Contract](contract.md)\n",
            "docs/contract.md": b"""---
type: Reference
status: stable
sources:
  - {id: proof, resource: "../evidence/Read%20Me.md?view=summary#verified-result"}
  - {resource: "all monthly records"}
generated: {by: tool/v1, at: "2026-11-18T00:00:00Z"}
verified: {by: "human:reviewer", at: "2026-11-18T00:00:00Z"}
x-owner: {flags: ['on', 'off']}
---

# Claim

The source supports this sentence.[^proof]

First [read][record] and [again][record].

[^proof]: Evidence includes [a line](../evidence/Read%20Me.md?view=raw#L7).

[record]: <../evidence/Read%20Me.md?view=summary#verified-result>

![Artifact](../evidence/payload.bin)

[Existing service](https://example.org/record?view=summary#history)

~~~markdown
[example](../evidence/Read%20Me.md?view=summary#verified-result)
~~~
""",
            "docs/log.md": b"# Milestones\n\n## 2026-11-18\n\n* Created.\n",
            "evidence/Read Me.md": self.evidence,
            "evidence/payload.bin": self.pointer,
        }
        self.policy_data = {
            "schema": 1, "revision": self.revision, "bundle": "docs", "audience": "local fixture readers",
            "files": ["index.md", "contract.md", "log.md"],
            "scopes": ["all monthly records"],
            "copies": [
                {"gitPath": "evidence/Read Me.md", "destination": "evidence/readable.txt",
                 "sha256": portable.sha256(self.evidence)},
                {"gitPath": "evidence/payload.bin", "destination": "evidence/image.bin",
                 "sha256": self.lfs_oid},
            ],
        }
        self.lfs = self.repo / "lfs"
        self.lfs.mkdir()
        (self.lfs / self.lfs_oid).write_bytes(self.lfs_bytes)
        self.output = self.repo / "candidate"
        self.batch_count = 0
        self.max_git_chunk = 0
        self.patch_git = patch.object(portable, "git", side_effect=self.git)
        self.patch_catalog_git = patch.object(check_change_selection, "git", side_effect=self.git)
        batch = patch.object(portable, "GitBatch", side_effect=lambda repo: FixtureBatch(self, repo))
        for fixture_patch in (self.patch_git, self.patch_catalog_git, batch):
            fixture_patch.start()
            self.addCleanup(fixture_patch.stop)

    def git(self, repo, *args):
        self.assertEqual(repo, self.repo)
        if args[:2] == ("rev-parse", "--verify"):
            return {self.revision + "^{commit}": self.revision, self.revision + "^{tree}": self.tree}[args[2]] + "\n"
        if args[0] == "ls-tree":
            self.assertEqual(args[-1], self.revision)
            return "".join(f"100644 blob {blob_identity(raw)}\t{name}\0" for name, raw in sorted(self.blobs.items()))
        raise AssertionError(args)

    def policy(self):
        return portable.Policy.read(json.dumps(self.policy_data).encode("utf-8"))

    def build(self, output=None):
        return portable.build_candidate(self.repo, self.revision, self.policy(), output or self.output, lfs_root=self.lfs)

    def test_package_member_beyond_legacy_windows_path_limit(self):
        with tempfile.TemporaryDirectory(dir=portable._extended_path(self.repo)) as scratch:
            output = Path(scratch) / "candidate"
            member = "/".join(("a" * 85, "b" * 85, "c" * 85, "asset.bin"))
            self.blobs["docs/" + member] = b"exact long-path payload"
            self.policy_data["files"].append(member)
            result = self.build(output)
            observed = portable.verify_candidate(self.repo, self.revision, self.policy(), output)
            self.assertIn(member, {row["path"] for row in observed["files"]})
            self.assertEqual(observed, result)

    def verify(self, output=None):
        return portable.verify_candidate(self.repo, self.revision, self.policy(), output or self.output)

    def test_two_clean_builds_have_equal_payloads_and_resolve_offline(self):
        first = self.build()
        second = self.build(self.repo / "second")
        self.assertEqual(first, second)
        self.assertEqual(first, self.verify())
        self.assertEqual(second, self.verify(self.repo / "second"))
        self.assertEqual(first["conceptIds"], ["contract"])
        self.assertEqual(first["reservedFiles"], ["index.md", "log.md"])
        self.assertEqual(first["counts"], {"offline": 6, "checkoutCopies": 5, "existingExternal": 1, "unresolved": 0})
        self.assertEqual((self.output / "evidence/readable.txt").read_bytes(), self.evidence)
        self.assertEqual((self.output / "evidence/image.bin").read_bytes(), self.lfs_bytes)
        contract = (self.output / "contract.md").read_text(encoding="utf-8")
        self.assertIn('okf_version: \'0.3\'  # authored version', (self.output / "index.md").read_text(encoding="utf-8"))
        self.assertIn("[example](../evidence/Read%20Me.md?view=summary#verified-result)", contract)
        self.assertIn("The source supports this sentence.[^proof]", contract)
        self.assertIn('verified: {by: "human:reviewer", at: "2026-11-18T00:00:00Z"}', contract)
        self.assertEqual(sum(ref["field"] == "markdown.link" and ref["access"] == "copy" and "view=summary" in ref["portable"]
                             for ref in first["references"]), 2)
        issues, concepts = inspect(self.output, self.repo / "unavailable-checkout", "spec")
        self.assertFalse(any(issues.values()), issues)
        self.assertEqual([path.relative_to(self.output).as_posix() for path in concepts], ["contract.md"])

    def test_verifier_rejects_tampering_even_with_a_rewritten_report(self):
        self.build()
        contract = self.output / "contract.md"
        original = contract.read_bytes()
        for name, before, after, error in (
            ("missing duplicate", b" and [again][record]", b"", "multiplicity differs"),
            ("fragment removed", b"?view=raw#L7", b"?view=raw", "reference differs"),
            ("prose changed", b"The source supports", b"A different source supports", "bytes outside"),
            ("exact spelling changed", b"/evidence/readable.txt", b"/Evidence/readable.txt", "reference differs"),
        ):
            with self.subTest(name=name):
                contract.write_bytes(original.replace(before, after, 1))
                self.assertNotEqual(contract.read_bytes(), original)
                detached = {"files": [{"path": "contract.md", "sha256": portable.sha256(contract.read_bytes())}],
                            "status": "PASS"}
                (self.repo / "modified-build-report.json").write_text(json.dumps(detached), encoding="utf-8")
                with self.assertRaisesRegex(ValueError, error):
                    self.verify()

    def test_verifier_rejects_extra_missing_and_unhydrated_payloads(self):
        self.build()
        payload = self.output / "evidence/image.bin"
        payload.write_bytes(self.pointer)
        with self.assertRaisesRegex(ValueError, "payload does not match"):
            self.verify()
        payload.unlink()
        with self.assertRaisesRegex(ValueError, "membership differs"):
            self.verify()
        payload.write_bytes(self.lfs_bytes)
        (self.output / "extra.bin").write_bytes(b"unapproved")
        with self.assertRaisesRegex(ValueError, "membership differs"):
            self.verify()

    def test_lfs_payload_must_be_hydrated_before_output_created(self):
        with self.assertRaisesRegex(ValueError, "LFS payload unavailable"):
            portable.build_candidate(self.repo, self.revision, self.policy(), self.output)
        self.assertFalse(self.output.exists())
        (self.lfs / self.lfs_oid).write_bytes(b"wrong bytes")
        with self.assertRaisesRegex(ValueError, "payload does not match"):
            self.build()
        self.assertFalse(self.output.exists())

    def test_case_distinct_git_sources_can_use_different_asset_destinations(self):
        upper, lower = "evidence/Exact.txt", "evidence/exact.txt"
        self.blobs[upper], self.blobs[lower] = b"upper", b"lower"
        self.blobs["docs/contract.md"] += b"\n[Upper](../evidence/Exact.txt) [Lower](../evidence/exact.txt)\n"
        for name, destination in ((upper, "case/upper.txt"), (lower, "case/lower.txt")):
            self.policy_data["copies"].append({"gitPath": name, "destination": destination,
                                                 "sha256": portable.sha256(self.blobs[name])})
        self.assertEqual(self.build(), self.verify())
        self.assertEqual((self.output / "case/upper.txt").read_bytes(), b"upper")
        self.assertEqual((self.output / "case/lower.txt").read_bytes(), b"lower")
        self.policy_data["copies"][-1]["destination"] = "Case/lower.txt"
        with self.assertRaisesRegex(ValueError, "case, or file/directory collision"):
            self.policy()

    def test_policy_rejects_conflicts_unapproved_files_and_escapes(self):
        original = self.policy_data["copies"][0]["destination"]
        for destination in ("../../escape.txt", "C:/escape.txt", "evidence/NUL.txt", "index.md/asset.bin", "evidence/copied.md"):
            with self.subTest(destination=destination):
                self.policy_data["copies"][0]["destination"] = destination
                with self.assertRaises(ValueError):
                    self.policy()
        self.policy_data["copies"][0]["destination"] = original
        self.blobs["docs/unapproved.txt"] = b"unapproved"
        with self.assertRaisesRegex(ValueError, "policy and Git bundle membership differ"):
            self.build()
        self.assertFalse(self.output.exists())

    def test_frozen_document_and_output_overlap_are_rejected_before_writing(self):
        self.policy_data["frozen"] = ["contract.md"]
        with self.assertRaisesRegex(ValueError, "frozen document requires"):
            self.build()
        self.assertFalse(self.output.exists())
        self.policy_data["frozen"] = []
        docs = self.repo / "docs"
        docs.mkdir()
        with self.assertRaisesRegex(ValueError, "overlaps an input"):
            self.build(docs / "candidate")
        self.assertFalse((docs / "candidate").exists())
        self.build()
        with self.assertRaisesRegex(ValueError, "already exists"):
            self.build()

    def test_verifier_does_not_follow_a_candidate_junction_or_symlink(self):
        self.build()
        escape = self.output / "escape"
        try:
            if sys.platform == "win32":
                from _winapi import CreateJunction

                CreateJunction(str(self.lfs), str(escape))
            else:
                escape.symlink_to(self.lfs, target_is_directory=True)
        except OSError as exc:
            self.skipTest(f"directory link unavailable: {exc}")
        with self.assertRaisesRegex(ValueError, "linked candidate member: escape"):
            self.verify()

    def test_cli_keeps_reports_detached_and_preserves_native_status(self):
        policy_path = self.repo / "policy.json"
        policy_path.write_text(json.dumps(self.policy_data), encoding="utf-8")
        report = self.repo / "build.json"
        base = ["portable_bundle.py", "build", "--repo-root", str(self.repo), "--revision", self.revision,
                "--policy", str(policy_path), "--output", str(self.output), "--lfs-dir", str(self.lfs)]
        with patch("sys.argv", base + ["--report", str(self.output / "report.json")]), contextlib.redirect_stderr(io.StringIO()):
            self.assertEqual(portable.main(), 1)
        with patch("sys.argv", base + ["--report", str(report)]), contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(portable.main(), 0)
        verify_args = [base[0], "verify", *base[2:-2], "--report", str(self.repo / "verified.json")]
        with patch("sys.argv", verify_args), contextlib.redirect_stdout(io.StringIO()):
            self.assertEqual(portable.main(), 0)
        self.assertEqual(report.read_bytes(), (self.repo / "verified.json").read_bytes())
        self.assertFalse((self.output / "report.json").exists())

    def test_multiple_large_payloads_stream_through_one_git_reader_per_operation(self):
        for number in range(3):
            name = f"large-{number}.bin"
            self.blobs["docs/" + name] = bytes([number]) * (8 * BLOCK_BYTES)
            self.policy_data["files"].append(name)
        read_bytes = Path.read_bytes

        def forbid_eager_asset_read(path):
            self.assertFalse(path.name.startswith("large-"), f"eager read of {path.name}")
            return read_bytes(path)

        tracemalloc.start()
        try:
            with patch.object(Path, "read_bytes", forbid_eager_asset_read):
                built, verified = self.build(), self.verify()
            _, peak = tracemalloc.get_traced_memory()
        finally:
            tracemalloc.stop()
        self.assertEqual(built, verified)
        self.assertEqual(self.batch_count, 2)
        self.assertEqual(self.max_git_chunk, BLOCK_BYTES)
        self.assertLess(peak, 8 * BLOCK_BYTES)
        self.assertEqual(sum(item["bytes"] for item in built["files"] if item["path"].startswith("large-")), 24 * BLOCK_BYTES)

    def test_failed_anchor_does_not_promote_staging_directory(self):
        name = "docs/contract.md"
        self.blobs[name] = self.blobs[name].replace(b"#L7", b"#L999")
        with self.assertRaisesRegex(ValueError, "missing fragment"):
            self.build()
        self.assertFalse(self.output.exists())
        self.assertEqual(list(self.repo.glob(".okf-stage-*")), [])

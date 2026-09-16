"""Hermetic validation fixtures for the OKF bundle adapter."""
import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

from okf import inspect, render_index


class OKFTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.repo = Path(self.temp.name)
        self.bundle = self.repo / "docs"
        self.bundle.mkdir()

    def write(self, name, content):
        path = self.bundle / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")
        return path

    def scan(self, profile="spec"):
        return inspect(self.bundle, self.repo, profile)[0]

    def test_minimal_unknown_and_missing_optional_are_spec_valid(self):
        self.write("concept.md", "---\ntype: Unknown Future Type\ncustom: {nested: true}\n---\n\n[future](missing.md)\n")
        self.assertFalse(any(self.scan().values()))
        self.assertTrue(self.scan("project")["project"])

    def test_required_type_and_frontmatter(self):
        path = self.write("concept.md", "body")
        self.assertTrue(self.scan()["core"])
        for metadata in ("{}", "type: null", "type: []", "type: ' '"):
            path.write_text(f"---\n{metadata}\n---\nbody\n", encoding="utf-8")
            self.assertTrue(self.scan()["core"], metadata)

    def test_duplicate_keys_are_project_policy(self):
        self.write("concept.md", "---\ntype: Reference\ntype: Playbook\n---\nbody\n")
        self.assertFalse(self.scan()["core"])
        self.assertTrue(self.scan("project")["project"])

    def test_optional_family_shapes_and_offsets(self):
        self.write("concept.md", """---
type: Reference
sources: [{id: one}]
generated: {at: 2026-01-01T00:00:00}
verified: [{by: human:alice, at: 2026-01-01}]
stale_after: 2026-01-01
---
Claim.[^missing]
""")
        messages = " ".join(x["message"] for x in self.scan()["optional"])
        for needle in ("source", "generated", "verified", "stale_after", "footnote"):
            self.assertIn(needle, messages)

    def test_verified_mapping_and_list(self):
        path = self.write("concept.md", "---\ntype: Reference\nverified: {by: human:alice, at: 2026-01-01T00:00:00Z}\n---\n")
        self.assertFalse(any(self.scan().values()))
        path.write_text("---\ntype: Reference\nverified: [{by: process:ci, at: 2026-01-01T00:00:00+02:00}]\n---\n", encoding="utf-8")
        self.assertFalse(any(self.scan().values()))

    def test_reserved_files(self):
        self.write("index.md", "---\nokf_version: '0.2'\n---\n# Index\n* [Nested](nested/index.md)\n")
        self.write("nested/index.md", "# Nested\n* [Index](../index.md)\n")
        self.write("log.md", "# Log\n## 2026-02-02\n* Update\n## 2026-01-01\n* Prior\n")
        self.assertFalse(self.scan()["core"])
        self.write("nested/index.md", "---\ntype: Reference\n---\n# Nested\n")
        self.write("log.md", "## yesterday\n")
        self.assertGreaterEqual(len(self.scan()["core"]), 2)

    def test_log_rejects_impossible_calendar_date(self):
        self.write("log.md", "# Log\n## 2026-99-99\n* Update\n")
        self.assertTrue(any("log dates" in item["message"] for item in self.scan()["core"]))

    def test_root_version_is_advisory_to_spec(self):
        index = self.write("index.md", "---\nokf_version: '0.1'\n---\n# Index\n* [Item](item.md)\n")
        self.assertFalse(self.scan()["core"])
        self.assertTrue(any(item["rule"] == "optional.index.version" for item in self.scan()["optional"]))
        index.write_text("---\n{}\n---\n# Index\n* [Item](item.md)\n", encoding="utf-8")
        self.assertFalse(self.scan()["core"])
        self.assertTrue(self.scan()["optional"])

    def test_project_links_and_sources(self):
        self.write("target.md", "---\ntype: Reference\ntitle: Target\ndescription: Describes a target.\ntags: [test]\nsources: [{resource: ../README.md}]\nstatus: stable\n---\n# Exact Heading\n")
        (self.repo / "README.md").write_text("source", encoding="utf-8")
        path = self.write("sub/concept.md", "---\ntype: Reference\ntitle: Source\ndescription: Describes the source.\ntags: [test]\nsources: [{resource: ../../README.md}]\nstatus: stable\n---\n[absolute](/target.md#exact-heading) [relative](../target.md#L9)\n")
        self.assertFalse(any(self.scan("project").values()))
        path.write_text(path.read_text(encoding="utf-8").replace("exact-heading", "Exact-Heading"), encoding="utf-8")
        self.assertTrue(self.scan("project")["project"])

    def test_fenced_example_links_are_literal(self):
        (self.repo / "README.md").write_text("source", encoding="utf-8")
        self.write("concept.md", """---
type: Reference
title: Example
description: Shows a literal link.
tags: [test]
sources: [{resource: ../README.md}]
status: stable
---
```markdown
[future](/missing.md)
```
""")
        self.assertFalse(any(self.scan("project").values()))

    def test_fragment_only_links_resolve_against_containing_file(self):
        (self.repo / "README.md").write_text("source", encoding="utf-8")
        path = self.write("concept.md", """---
type: Reference
title: Local anchors
description: Links to local headings.
tags: [test]
sources: [{resource: ../README.md}]
status: stable
---
# Present Heading

[works](#present-heading)
""")
        self.assertFalse(any(self.scan("project").values()))
        path.write_text(path.read_text(encoding="utf-8") + "[broken](#missing-heading)\n", encoding="utf-8")
        self.assertTrue(any("missing heading anchor" in item["message"] for item in self.scan("project")["project"]))

    def test_index_determinism_and_check_no_write(self):
        self.write("z.md", "---\ntype: Reference\ntitle: Zee\ndescription: A final entry.\n---\n")
        self.write("a.md", "---\ntype: Playbook\ntitle: Aye\ndescription: A first entry.\n---\n")
        expected = render_index(self.bundle, self.bundle, inspect(self.bundle, self.repo, "spec")[1])
        self.assertLess(expected.index("## Playbook"), expected.index("## Reference"))
        command = [sys.executable, "-B", str(Path(__file__).with_name("okf.py")), "indexes", "--bundle", str(self.bundle)]
        result = subprocess.run(command + ["--check"], capture_output=True, text=True)
        self.assertEqual(1, result.returncode)
        self.assertFalse((self.bundle / "index.md").exists())
        self.assertEqual(0, subprocess.run(command, capture_output=True).returncode)
        self.assertEqual(expected, (self.bundle / "index.md").read_text(encoding="utf-8"))
        self.assertEqual(0, subprocess.run(command + ["--check"], capture_output=True).returncode)

    def test_spec_exit_tolerates_optional_diagnostics(self):
        self.write("concept.md", "---\ntype: Reference\nverified: malformed\n---\n")
        command = [sys.executable, "-B", str(Path(__file__).with_name("okf.py")), "check", "--bundle", str(self.bundle), "--repo-root", str(self.repo), "--format", "json"]
        result = subprocess.run(command + ["--profile", "spec"], capture_output=True, text=True)
        self.assertEqual(0, result.returncode)
        self.assertEqual("optional", json.loads(result.stdout)["diagnostics"]["optional"][0]["category"])
        self.assertEqual(1, subprocess.run(command + ["--profile", "project"], capture_output=True).returncode)


if __name__ == "__main__":
    unittest.main()

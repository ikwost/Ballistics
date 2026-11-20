"""Versioned reader, pinned validation, and root-index preservation fixtures."""
import json
import subprocess
import sys
import tempfile
import unittest
from datetime import date, datetime, timezone
from pathlib import Path

from okf import inspect
from v03_reading import parse_instant, resolve_reference


class OKFV03Tests(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.repo = Path(temporary.name)
        self.bundle = self.repo / "docs"
        self.bundle.mkdir()
        self.write("index.md", "---\nokf_version: '0.3'\n---\n\n# Index\n\n* [Example](example.md)\n")

    def write(self, name, content):
        path = self.bundle / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8", newline="")
        return path

    def cli(self, command, *args):
        return subprocess.run(
            [sys.executable, "-B", str(Path(__file__).with_name("okf.py")), command, "--bundle", str(self.bundle), *args],
            capture_output=True, text=True,
        )

    def test_core_scalar_parsing_and_unknown_metadata(self):
        self.write("source.md", "---\ntype: Evidence\n---\n")
        path = self.write(
            "example.md",
            """---
type: On
title: off
tags: technical, example
sources: {id: on, resource: source.md, x-repo-enabled: yes}
stale_after:
verified: []
x-local: {settings: [012, 0o12, 0x12, 1e2, false, NO, null]}
---
Claim.[^on]
""",
        )
        diagnostics, concepts = inspect(self.bundle, self.repo, "spec")
        self.assertFalse(any(diagnostics.values()), diagnostics)
        metadata = concepts[path].frontmatter
        self.assertEqual((metadata["type"], metadata["title"], metadata["tags"]), ("On", "off", "technical, example"))
        self.assertEqual(metadata["sources"]["x-repo-enabled"], "yes")
        self.assertEqual(metadata["x-local"]["settings"], [12, 10, 18, 100.0, False, "NO", None])
        self.assertIsNone(metadata["stale_after"])

    def test_exact_delimiters_duplicate_keys_and_untyped_discovery(self):
        self.write("example.md", "---\ntype: Example\nx-example: {on: 1, on: 2}\n---\n")
        self.write("wrong-delimiter.md", "--- \ntype: Evidence\n---\n")
        self.write("untyped.md", "# Auxiliary document\n")
        self.write(".hidden/hidden.md", "---\ntype: Evidence\n---\n")
        self.write("sub/index.md", "---\ntype: Evidence\n---\n\n# Sub\n\n* [Index](../index.md)\n")
        self.write("log.md", "# Milestones\n\n## 2026-11-18\n\n* Created\n")
        diagnostics, concepts = inspect(self.bundle, self.repo, "spec")
        messages = [item["message"] for item in diagnostics["core"]]
        self.assertTrue(any("duplicate YAML key: on" in item for item in messages))
        self.assertTrue(any("delimiter must be exactly" in item for item in messages))
        self.assertTrue(any("nested index must not have frontmatter" in item for item in messages))
        self.assertEqual(["untyped.md"], [item["path"] for item in diagnostics["optional"]])
        self.assertEqual({}, concepts)

    def test_index_generation_preserves_metadata_and_check_is_read_only(self):
        header = (
            "---\r\n# authored version\r\nokf_version: '0.3'\r\n"
            "title: Original name  # preserve this comment\r\n"
            "description: Scope of the bundle.\r\nlicense: ./LICENSE.txt\r\n"
            "x-owner:\r\n  on: Off\r\n  review: '2026-11-18'\r\n---\r\n"
        )
        root = self.write("index.md", header + "\n# Stale content\n")
        self.write("LICENSE.txt", "fixture license")
        self.write("nested/deeper/example name.md", "---\ntype: Evidence\n---\n")
        original_bytes = root.read_bytes()
        check = self.cli("indexes", "--check")
        self.assertEqual(check.returncode, 1, check.stderr)
        self.assertEqual(original_bytes, root.read_bytes())
        self.assertFalse((self.bundle / "nested/index.md").exists())
        result = self.cli("indexes")
        self.assertEqual(result.returncode, 0, result.stderr)
        baseline = root.read_bytes()
        self.assertTrue(baseline.startswith(header.encode()))
        self.assertIn(b"# Original name", baseline)
        nested = self.bundle / "nested/deeper/index.md"
        self.assertFalse(nested.read_bytes().startswith(b"---"))
        self.assertIn(b"example%20name.md", nested.read_bytes())
        self.assertEqual(self.cli("indexes", "--check").returncode, 0)
        self.assertEqual(self.cli("indexes").returncode, 0)
        self.assertEqual(baseline, root.read_bytes())

        edited_header = header.replace("Original name", "Revised name")
        root.write_bytes(baseline.replace(header.encode(), edited_header.encode(), 1))
        self.assertEqual(self.cli("indexes").returncode, 0)
        self.assertEqual(root.read_bytes(), baseline.replace(b"Original name", b"Revised name"))

    def test_repo_and_portable_readers_select_their_own_path_boundary(self):
        root_target = self.write("Target Name.md", "---\ntype: Evidence\n---\n\n# Root\n")
        relative_target = self.write("nested/Target Name.md", "---\ntype: Evidence\n---\n\n# Relative\n")
        sentinel = self.repo / "outside.md"
        sentinel.write_text("# Outside\n", encoding="utf-8")
        declaration = self.write(
            "nested/example.md",
            """---
type: Example
title: Example
description: Shows the evidence links.
tags: fixture
status: stable
sources: {resource: ../../outside.md#outside}
---
[Relative](Target%20Name.md#relative) and [Root](/Target%20Name.md#root).
[Wrong case](/target%20Name.md).
[Missing][unavailable].

[unavailable]: /missing.md
""",
        )
        self.assertEqual(resolve_reference("Target%20Name.md?view=one#relative", declaration, self.bundle).path, relative_target)
        self.assertEqual(resolve_reference("/Target%20Name.md#root", declaration, self.bundle).path, root_target)
        self.assertEqual(resolve_reference("../../outside.md", declaration, self.bundle).kind, "external")
        self.assertEqual(resolve_reference("../../outside.md", declaration, self.bundle, boundary=self.repo).path, sentinel)
        spec, _ = inspect(self.bundle, self.repo, "spec")
        self.assertFalse(spec["core"])
        self.assertEqual(2, sum(item["rule"] == "optional.reference.unresolved" for item in spec["optional"]))
        project, _ = inspect(self.bundle, self.repo, "project")
        messages = [item["message"] for item in project["project"] if item["path"] == "nested/example.md"]
        self.assertEqual(messages, ["unresolved local link: /target%20Name.md", "unresolved local link: /missing.md"])

        with tempfile.TemporaryDirectory() as alias_parent:
            alias_repo = Path(alias_parent) / "alias"
            try:
                if sys.platform == "win32":
                    from _winapi import CreateJunction

                    CreateJunction(str(self.repo), str(alias_repo))
                    self.assertTrue(alias_repo.is_junction())
                else:
                    alias_repo.symlink_to(self.repo, target_is_directory=True)
            except OSError as exc:
                self.skipTest(f"directory link unavailable: {exc}")
            alias_bundle = alias_repo / "docs"
            alias_declaration = alias_bundle / "nested/example.md"
            self.assertNotEqual(alias_bundle, alias_bundle.resolve())
            self.assertEqual(
                resolve_reference("Target%20Name.md?view=one#relative", alias_declaration, alias_bundle).path,
                alias_bundle / "nested/Target Name.md",
            )
            self.assertEqual(
                resolve_reference("Target%20Name.md?view=one#relative", declaration.resolve(), alias_bundle).path,
                alias_bundle / "nested/Target Name.md",
            )
            self.assertEqual(
                resolve_reference("/Target%20Name.md#root", declaration.resolve(), alias_bundle).path,
                alias_bundle / "Target Name.md",
            )
            self.assertEqual(resolve_reference("../../outside.md", alias_declaration, alias_bundle).kind, "external")
            self.assertEqual(
                resolve_reference("../../outside.md", alias_declaration, alias_bundle, boundary=alias_repo).path,
                alias_repo / "outside.md",
            )
            alias_project, _ = inspect(alias_bundle, alias_repo, "project")
            alias_messages = [item["message"] for item in alias_project["project"] if item["path"] == "nested/example.md"]
            self.assertEqual(alias_messages, ["unresolved local link: /target%20Name.md", "unresolved local link: /missing.md"])

    def test_legacy_relative_path_field_can_fall_back_to_bundle_root(self):
        self.write("shared.txt", "source")
        self.write(
            "nested/example.md",
            """---
type: Example
title: Example
description: Lets the legacy reader locate this source.
tags: [fixture]
status: stable
sources: [{resource: shared.txt}]
---
""",
        )
        modern, _ = inspect(self.bundle, self.repo, "project")
        self.assertTrue(any("unresolved local source" in item["message"] for item in modern["project"]))
        self.write("index.md", "---\nokf_version: '0.2'\n---\n\n# Index\n\n* [Example](nested/example.md)\n")
        legacy, _ = inspect(self.bundle, self.repo, "project")
        self.assertFalse(any(legacy.values()), legacy)

    def test_upstream_strict_check_uses_the_pinned_validator(self):
        self.write("example.md", "---\ntype: Evidence\n---\n")
        result = self.cli("upstream-check", "--strict", "--format", "json", "--now", "2026-11-18T00:00:00Z")
        self.assertEqual(result.returncode, 0, result.stdout + result.stderr)
        self.assertEqual(2, json.loads(result.stdout)["files_checked"])

    def test_cli_current_verification_and_freshness_boundary(self):
        self.write(
            "example.md",
            """---
type: Example
generated: {by: tool/v1, at: 2026-11-18}
verified:
  - {by: human:reviewer, at: "2026-11-17T23:59:59Z"}
  - {by: team:verification, at: "2026-11-18T02:00:00+02:00"}
  - {by: human:, at: invalid}
stale_after: "2026-11-18"
---
""".replace("by: human:,", 'by: "human:",'),
        )
        result = self.cli("check", "--repo-root", str(self.repo), "--profile", "project", "--format", "json",
                          "--now", "2026-11-18T00:00:00Z")
        self.assertEqual(1, result.returncode, result.stderr)
        report = json.loads(result.stdout)
        self.assertEqual(report["trust_tiers"], {"unverified": 0, "machine-confirmed": 1, "human-reviewed": 0})
        self.assertIn("project.freshness.stale", [item["rule"] for item in report["diagnostics"]["project"]])
        diagnostics, _ = inspect(self.bundle, self.repo, "project", now=datetime(2026, 11, 17, tzinfo=timezone.utc))
        self.assertNotIn("project.freshness.stale", [item["rule"] for item in diagnostics["project"]])

    def test_viewer_graph_and_current_lookup_use_the_same_concept_ids(self):
        self.write("nested/old.md", """---
type: Example
status: deprecated
resource: /Resource.md
sources:
  - {id: on, resource: /Evidence.md#record}
  - {resource: "all archived records for Q1"}
  - {resource: /binary.bin}
  - {resource: /index.md}
computation: /Computation.md
executor: {resource: /Executor.md}
attester: {resource: /Attester.md}
superseded_by: /middle.md
---
# Overview

[body link](</With Name.md#detail> "label") and [duplicate][/Evidence] [also](/Evidence.md).
[same document](#overview) and [untyped](/guide.md) and [index](/index.md).
[hidden](/.secret/concept.md) and [external](../../outside.md).

| Section | Link |
| --- | --- |
| details | [Table][tbl] |

Source note.[^on]

[^on]: Supporting [footnote](/Footnote.md).

~~~
[fenced](/ignored.md)
~~~

    [indented](/ignored.md)

Inline `[code](/ignored.md)` and ![image](/ignored.md).

[/Evidence]: /Evidence.md
[tbl]: /Table.md
""")
        for target in ("Resource", "Evidence", "Executor", "Attester", "Computation", "With Name", "Footnote", "Table", "ignored", "current"):
            self.write(target + ".md", "---\ntype: Evidence\n---\n\n# Detail\n")
        self.write("middle.md", "---\ntype: Example\nstatus: deprecated\nsuperseded_by: /current.md\n---\n")
        self.write("queued.md", "---\ntype: Example\nstatus: queued\nsuperseded_by: /current.md\n---\n")
        self.write("draft.md", "---\ntype: Example\nstatus: draft\n---\n")
        self.write("guide.md", "# Untyped\n")
        self.write(".secret/concept.md", "---\ntype: Evidence\n---\n")
        self.write("binary.bin", "fixture asset")
        (self.repo / "outside.md").write_text("---\ntype: Evidence\n---\n", encoding="utf-8")

        graph, html = self.viewer()
        pairs = {(row["data"]["source"], row["data"]["target"]) for row in graph["edges"]}
        expected = {
            "Resource", "Evidence", "Executor", "Attester", "Computation", "With Name", "Footnote", "Table", "middle",
        }
        self.assertEqual(pairs, {("nested/old", target) for target in expected} | {("middle", "current")})
        self.assertEqual(len(pairs), len(graph["edges"]))
        self.assertEqual(graph["body_links"]["nested/old"]["/With Name.md#detail"],
                         {"id": "With Name", "fragment": "detail"})
        self.assertIn("detail-replacement", html)
        self.assertIn("data.lifecycle.outcome", html)
        old_node = next(node["data"] for node in graph["nodes"] if node["data"]["id"] == "nested/old")
        self.assertEqual(old_node["sources"][0]["id"], "on")
        self.assertIn('name: "okfClaimSource"', html)
        self.assertIn('sourceNumbers.get(match[1])', html)

        historical = self.lookup("nested/old")
        self.assertEqual(historical["concept"]["path"], "nested/old.md")
        self.assertEqual(historical["concept"]["status"], "deprecated")
        self.assertIn("[body link]", historical["concept"]["body"])
        current = self.lookup("nested/old", "--current")
        self.assertEqual(current["lookup"], {"outcome": "replaced", "id": "current", "trail": ["nested/old", "middle", "current"]})
        self.assertEqual(current["concept"]["status"], "stable")
        self.assertEqual(self.lookup("draft", "--current")["lookup"]["id"], "draft")
        self.assertEqual(self.lookup("queued")["concept"]["status"], "queued")
        self.assertEqual(self.lookup("queued", "--current", exit_code=1)["lookup"]["outcome"], "not_current")

    def test_missing_and_cyclic_replacements_have_visible_outcomes(self):
        self.write("cycle-a.md", "---\ntype: Example\nstatus: deprecated\nsuperseded_by: cycle-b.md\n---\n")
        self.write("cycle-b.md", "---\ntype: Example\nstatus: deprecated\nsuperseded_by: cycle-a.md\n---\n")
        self.write("absent.md", "---\ntype: Example\nstatus: deprecated\n---\n")
        self.write("missing.md", "---\ntype: Example\nstatus: deprecated\nsuperseded_by: /unknown.md\n---\n")
        self.assertEqual(self.lookup("cycle-a", "--current", exit_code=1)["lookup"],
                         {"outcome": "cycle", "id": None, "trail": ["cycle-a", "cycle-b", "cycle-a"]})
        self.assertEqual(self.lookup("absent", "--current", exit_code=1)["lookup"]["outcome"], "no_replacement")
        self.assertEqual(self.lookup("missing", "--current", exit_code=1)["lookup"]["outcome"], "missing_replacement")
        graph, _ = self.viewer()
        lookup_outcomes = {row["data"]["id"]: row["data"]["lifecycle"]["outcome"] for row in graph["nodes"]}
        self.assertEqual(lookup_outcomes, {"absent": "no_replacement", "cycle-a": "cycle", "cycle-b": "cycle",
                                         "missing": "missing_replacement"})

    def test_viewer_preserves_history_and_distinguishes_changed_and_stale_concepts(self):
        path = self.write("example.md", """---
type: Example
generated: {by: tool/v1, at: "2026-11-18"}
verified:
  - {by: human:prior, at: 2026-11-17T23:59:59Z}
  - {by: team:current, at: 2026-11-18T02:00:00+02:00}
stale_after: 2026-11-18
---
Statement.
""")
        self.write("reviewed.md", "---\ntype: Example\nverified: {by: human:reviewer, at: 2026-11-18}\n---\n")
        self.write("malformed.md", "---\ntype: Example\nstale_after: tomorrow\n---\n")
        self.assertEqual(parse_instant(date(2026, 11, 18)), datetime(2026, 11, 18, tzinfo=timezone.utc))
        graph, html = self.viewer()
        data = {row["data"]["id"]: row["data"] for row in graph["nodes"]}
        self.assertEqual(data["example"]["trust_tier"], "machine-confirmed")
        self.assertEqual([row["state"] for row in data["example"]["verification_history"]], ["historical", "current"])
        self.assertEqual(data["reviewed"]["trust_tier"], "human-reviewed")
        self.assertEqual(data["example"]["freshness"], "stale")
        self.assertEqual(data["malformed"]["freshness"], "malformed")
        self.assertIn("Invalid freshness date", html)
        self.assertIn("before the last change", html)

        original = path.read_text(encoding="utf-8")
        path.write_text(original.replace("Statement.", "**Statement.**"), encoding="utf-8")
        self.assertEqual(self.lookup("example")["concept"]["trust_tier"], "machine-confirmed")
        path.write_text(original.replace('at: "2026-11-18"', 'at: "2026-11-19"').replace("Statement.", "New statement."),
                        encoding="utf-8")
        changed = self.lookup("example")["concept"]
        self.assertEqual(changed["trust_tier"], "unverified")
        self.assertEqual([row["state"] for row in changed["verification_history"]], ["historical", "historical"])

    def test_outside_link_target_cannot_become_a_portable_concept(self):
        outside = self.repo / "outside"
        outside.mkdir()
        (outside / "secret.md").write_text("---\ntype: Sentinel\n---\n", encoding="utf-8")
        external_directory = self.bundle / "shortcut"
        try:
            if sys.platform == "win32":
                from _winapi import CreateJunction

                CreateJunction(str(outside), str(external_directory))
                self.assertTrue(external_directory.is_junction())
            else:
                external_directory.symlink_to(outside, target_is_directory=True)
        except OSError as exc:
            self.skipTest(f"directory link unavailable: {exc}")
        example = self.write("example.md", "---\ntype: Example\n---\n[Escape](shortcut/secret.md)\n")
        self.assertEqual(resolve_reference("shortcut/secret.md", example, self.bundle).kind, "external")
        graph, _ = self.viewer()
        self.assertEqual([row["data"]["id"] for row in graph["nodes"]], ["example"])
        self.assertEqual(graph["edges"], [])

    def lookup(self, identifier, *flags, exit_code=0):
        result = self.cli("lookup", "--concept", identifier, "--format", "json",
                          "--now", "2026-11-18T00:00:00Z", *flags)
        self.assertEqual(result.returncode, exit_code, result.stderr)
        return json.loads(result.stdout)

    def viewer(self):
        target = self.repo / "viewer.html"
        result = self.cli("visualize", "--out", str(target), "--now", "2026-11-18T00:00:00Z")
        self.assertEqual(result.returncode, 0, result.stderr)
        html = target.read_text(encoding="utf-8")
        data, _ = html.split("window.BUNDLE = ", 1)[1].split(";\n</script>", 1)
        return json.loads(data), html

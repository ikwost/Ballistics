"""Nonblocking source-impact report for the OKF bundle.

Resolves each concept's ``sources[].resource`` relative to its containing file,
compares local source paths against changed Git paths, and reports concepts whose
cited sources changed without an accompanying concept edit.  External URLs, missing
files, and paths outside the repository are silently skipped.

This script never rewrites documentation or adds verification timestamps.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path, PurePosixPath

try:
    from vendor.document import OKFDocument, OKFDocumentError
except ImportError as exc:
    print(f"OKF setup error: {exc}; install scripts/okf/requirements.txt", file=sys.stderr)
    sys.exit(2)


def _changed_files(repo: Path, base: str) -> set[str]:
    """Return repo-relative POSIX paths changed between *base* and HEAD."""
    result = subprocess.run(
        ["git", "diff", "--name-only", f"{base}..HEAD"],
        capture_output=True, text=True, cwd=str(repo),
    )
    if result.returncode != 0:
        raise SourceImpactError(f"git diff failed: {result.stderr.strip()}")
    return {line.strip() for line in result.stdout.splitlines() if line.strip()}


class SourceImpactError(RuntimeError):
    """The comparison could not be performed; this is not an empty impact report."""


def _resolve_source(concept_path: Path, resource: str, bundle: Path, repo: Path) -> str | None:
    """Resolve a local source *resource* to a repo-relative POSIX path, or None."""
    if not isinstance(resource, str) or resource.startswith(("http:", "https:")) or " " in resource:
        return None
    if resource.startswith("/"):
        target = bundle / resource.lstrip("/")
    else:
        target = concept_path.parent / resource
    try:
        resolved = target.resolve()
        return resolved.relative_to(repo.resolve()).as_posix()
    except (OSError, ValueError):
        return None


def check_source_impact(bundle: Path, repo: Path, base: str) -> list[dict]:
    """Return a list of impact findings."""
    changed = _changed_files(repo, base)
    if not changed:
        return []

    findings: list[dict] = []
    for path in sorted(bundle.rglob("*.md")):
        if path.name in ("index.md", "log.md"):
            continue
        try:
            raw = path.read_text(encoding="utf-8-sig")
        except (OSError, UnicodeError):
            continue
        if not raw.startswith("---\n"):
            continue
        try:
            doc = OKFDocument.parse(raw)
        except (OKFDocumentError, ValueError):
            continue
        sources = doc.frontmatter.get("sources", [])
        if not isinstance(sources, list):
            continue

        concept_rel = path.resolve().relative_to(repo.resolve()).as_posix()
        concept_changed = concept_rel in changed

        for item in sources:
            if not isinstance(item, dict):
                continue
            resource = item.get("resource")
            resolved = _resolve_source(path, resource, bundle, repo)
            if resolved is None:
                continue
            if resolved in changed and not concept_changed:
                findings.append({
                    "concept": concept_rel,
                    "source": resolved,
                    "original_resource": resource,
                })
    return findings


def main() -> int:
    parser = argparse.ArgumentParser(
        description="Report OKF concepts whose cited sources changed without a concept edit."
    )
    parser.add_argument("--bundle", required=True, help="Path to the OKF bundle directory")
    parser.add_argument("--repo-root", default=".", help="Path to the repository root")
    parser.add_argument("--base", required=True, help="Base Git revision to compare against")
    args = parser.parse_args()

    bundle = Path(args.bundle).resolve()
    repo = Path(args.repo_root).resolve()
    if not bundle.is_dir():
        print(f"Missing bundle: {bundle}", file=sys.stderr)
        return 2

    try:
        findings = check_source_impact(bundle, repo, args.base)
    except (SourceImpactError, OSError) as exc:
        print(f"Source impact: comparison unavailable: {exc}", file=sys.stderr)
        return 2
    if findings:
        print(f"Source impact: {len(findings)} concept(s) have changed sources without a concept edit.")
        for f in findings:
            print(f"  {f['concept']}: source {f['source']} changed (declared as {f['original_resource']})")
        return 0  # Nonblocking: report but succeed
    else:
        print("Source impact: no impacted concepts found.")
        return 0


if __name__ == "__main__":
    sys.exit(main())

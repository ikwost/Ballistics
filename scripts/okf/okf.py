"""Offline OKF v0.2 bundle checks and deterministic index generation."""
from __future__ import annotations

import argparse
import json
import re
import sys
from datetime import date, datetime
from pathlib import Path
from urllib.parse import unquote, urlsplit

try:
    import yaml
    from vendor.document import OKFDocument, OKFDocumentError
except ImportError as exc:
    print(f"OKF setup error: {exc}; install scripts/okf/requirements.txt", file=sys.stderr)
    sys.exit(2)


class UniqueLoader(yaml.SafeLoader):
    pass


class DuplicateKeyError(ValueError):
    pass


def unique_mapping(loader, node):
    result = {}
    for key_node, value_node in node.value:
        key = loader.construct_object(key_node)
        try:
            duplicate = key in result
        except TypeError as exc:
            raise ValueError("unhashable YAML key") from exc
        if duplicate:
            raise DuplicateKeyError(f"duplicate YAML key: {key}")
        result[key] = loader.construct_object(value_node)
    return result


UniqueLoader.add_constructor(yaml.resolver.BaseResolver.DEFAULT_MAPPING_TAG, unique_mapping)


def timestamp(value):
    if not isinstance(value, str) or "T" not in value:
        return False
    try:
        parsed = datetime.fromisoformat(value)
        return parsed.tzinfo is not None and parsed.utcoffset() is not None
    except ValueError:
        return False


def actor(value):
    return isinstance(value, str) and bool(re.fullmatch(r"(?:human:[^\s:]+|process:[^\s:]+|[^\s/:]+/[^\s/]+)", value))


def text(value):
    return isinstance(value, str) and bool(value.strip())


def exact_path(path: Path, root: Path):
    """Reject case drift even on case-insensitive developer workstations."""
    try:
        parts = path.resolve().relative_to(root.resolve()).parts
        current = root.resolve()
        for part in parts:
            if part not in (child.name for child in current.iterdir()):
                return False
            current /= part
        return current.exists()
    except (OSError, ValueError):
        return False


def anchors(raw: str):
    seen, found = {}, set()
    fenced = False
    for line in raw.splitlines():
        if re.match(r"^\s*(`{3,}|~{3,})", line):
            fenced = not fenced
            continue
        if fenced:
            continue
        heading = re.match(r"^\s{0,3}#{1,6}\s+(.+?)\s*#*\s*$", line)
        if heading:
            slug = re.sub(r"\s", "-", re.sub(r"[^\w\s-]", "", heading[1].lower()))
            suffix = seen.get(slug, 0)
            seen[slug] = suffix + 1
            found.add(slug + (f"-{suffix}" if suffix else ""))
        found.update(re.findall(r'''(?:id|name)=["']([^"']+)["']''', line))
    return found


def frontmatter(raw, strict):
    doc = OKFDocument.parse(raw)
    if strict:
        lines = raw.splitlines()
        if lines and lines[0] == "---":
            end = lines.index("---", 1)
            yaml.load("\n".join(lines[1:end]), Loader=UniqueLoader)
    return doc


def inspect(bundle: Path, repo: Path, profile: str):
    issues = {"core": [], "optional": [], "project": []}
    concepts = {}
    def add(section, path, message, rule=None):
        issues[section].append({"category": section, "rule": rule or f"{section}.validation", "path": path.relative_to(bundle).as_posix(), "message": message})
    for path in sorted(bundle.rglob("*.md")):
        rel = path.relative_to(bundle).as_posix()
        try:
            raw = path.read_text(encoding="utf-8-sig")
            if path.read_bytes().startswith(b"\xef\xbb\xbf"):
                add("core", path, "UTF-8 BOM")
            if path.name == "index.md":
                if raw.startswith("---\n"):
                    doc = frontmatter(raw, profile == "project")
                    if path == bundle / "index.md":
                        if set(doc.frontmatter) - {"okf_version"}:
                            add("core", path, "root index frontmatter may contain only okf_version")
                        if doc.frontmatter.get("okf_version") != "0.2":
                            add("optional", path, "root index should declare okf_version: '0.2'", "optional.index.version")
                    else:
                        add("core", path, "nested index must not have frontmatter")
                    body = doc.body
                else:
                    body = raw
                if not re.search(r"(?m)^#{1,6}\s+\S", body):
                    add("core", path, "index needs a section heading", "core.index.structure")
                if not re.search(r"(?m)^\s*[*-]\s+\[[^]]+\]\([^)]+\)", body):
                    add("core", path, "index needs a linked entry", "core.index.structure")
                continue
            if path.name == "log.md":
                if raw.startswith("---\n"):
                    add("core", path, "log must not have frontmatter")
                dates = re.findall(r"(?m)^##\s+(.+)$", raw)
                valid_dates = True
                for value in dates:
                    if not re.fullmatch(r"\d{4}-\d{2}-\d{2}", value):
                        valid_dates = False
                        break
                    try:
                        date.fromisoformat(value)
                    except ValueError:
                        valid_dates = False
                        break
                if not dates or not valid_dates or dates != sorted(dates, reverse=True):
                    add("core", path, "log dates must be ISO dates, newest first")
                if not re.search(r"(?m)^\s*[*-]\s+\S", raw):
                    add("core", path, "log needs a list entry", "core.log.structure")
                continue
            if not raw.startswith("---\n"):
                add("core", path, "missing YAML frontmatter")
                continue
            doc = frontmatter(raw, profile == "project")
            fm = doc.frontmatter
            if not text(fm.get("type")):
                add("core", path, "type must be a nonblank string")
            concepts[path] = doc
        except DuplicateKeyError as exc:
            add("project", path, str(exc), "project.yaml.duplicate_key")
        except (UnicodeError, OSError, OKFDocumentError, yaml.YAMLError, ValueError) as exc:
            add("core", path, str(exc))
    for path, doc in concepts.items():
        fm, body = doc.frontmatter, doc.body
        def opt(message): add("optional", path, message)
        def project(message): add("project", path, message)
        for key in ("title", "description", "resource"):
            if key in fm and not text(fm[key]): opt(f"{key} must be a nonblank string")
        if "tags" in fm and (not isinstance(fm["tags"], list) or any(not text(x) for x in fm["tags"])):
            opt("tags must be a string list")
        for key in ("stale_after",):
            if key in fm and not timestamp(fm[key]): opt(f"{key} needs an offset datetime")
        if "status" in fm and fm["status"] not in ("draft", "stable", "deprecated"):
            opt("status must be draft, stable or deprecated")
        for key in ("generated",):
            if key in fm:
                item = fm[key]
                if not isinstance(item, dict) or not actor(item.get("by")) or ("at" in item and not timestamp(item["at"])):
                    opt("generated needs actor by and optional offset datetime at")
        if "verified" in fm:
            items = fm["verified"] if isinstance(fm["verified"], list) else [fm["verified"]]
            if any(not isinstance(item, dict) or not actor(item.get("by")) or not timestamp(item.get("at")) for item in items):
                opt("verified needs mapping or list of by/at events")
        for key in ("usage_window",):
            if key in fm and (not isinstance(fm[key], dict) or any(not timestamp(fm[key].get(k)) for k in ("from", "to"))):
                opt(f"{key} needs from/to offset datetimes")
        ids = set()
        sources = fm.get("sources", [])
        if not isinstance(sources, list):
            opt("sources must be a list")
            sources = []
        for item in sources:
            if not isinstance(item, dict) or not text(item.get("resource")):
                opt("each source needs resource")
                continue
            if "id" in item:
                if not text(item["id"]): opt("source ids must be unique nonblank strings")
                elif item["id"] in ids: opt("source ids must be unique nonblank strings")
                else: ids.add(item["id"])
            if "last_modified" in item and not timestamp(item["last_modified"]): opt("source last_modified needs offset datetime")
            if "author" in item and not actor(item["author"]): opt("source author needs actor")
            if "usage_count" in item and (type(item["usage_count"]) is not int or item["usage_count"] < 0): opt("source usage_count needs nonnegative integer")
            if "usage_window" in item and (not isinstance(item["usage_window"], dict) or any(not timestamp(item["usage_window"].get(k)) for k in ("from", "to"))): opt("source usage_window needs from/to offset datetimes")
        for label in re.findall(r"\[\^([^\]]+)\]", body):
            if label not in ids: opt(f"footnote source id missing: {label}")
        if fm.get("type") == "Attested Computation":
            if not text(fm.get("runtime")): opt("Attested Computation needs runtime")
            for key in ("executor", "attester"):
                if key in fm and (not isinstance(fm[key], dict) or not text(fm[key].get("resource"))): opt(f"{key} needs resource")
            if "parameters" in fm and (not isinstance(fm["parameters"], list) or any(not isinstance(p, dict) or not text(p.get("name")) or not text(p.get("type")) or type(p.get("required")) is not bool for p in fm["parameters"])):
                opt("parameters need name, type and boolean required")
        if profile == "project":
            for key in ("title", "description", "tags", "sources", "status"):
                if key not in fm: project(f"project requires {key}")
            if fm.get("status") == "stable" and not sources: project("stable project concept needs a source")
            # Local source paths refer to the full repository, not just the distributed bundle.
            for item in sources:
                if not isinstance(item, dict) or not isinstance(item.get("resource"), str): continue
                resource = item["resource"]
                if resource.startswith(("http:", "https:")) or " " in resource: continue
                target = (bundle / resource.lstrip("/")) if resource.startswith("/") else (path.parent / resource)
                if not exact_path(target, repo):
                    project(f"missing local source: {resource}")
        # Structural OKF permits broken relationships; the project requires live local links.
        if profile == "project":
            unfenced = re.sub(r"(?ms)^\s*(`{3,}|~{3,})[^\n]*\n.*?^\s*\1\s*$", "", body)
            for link in re.findall(r"(?<!!)\[[^\]]+\]\(([^)\s]+)\)", unfenced):
                if link.startswith(("https:", "http:", "mailto:", "app:")): continue
                parsed = urlsplit(link)
                target = path if not parsed.path else ((bundle / parsed.path.lstrip("/")) if parsed.path.startswith("/") else (path.parent / parsed.path))
                if not exact_path(target, repo):
                    project(f"missing local link: {link}")
                elif parsed.fragment:
                    fragment = unquote(parsed.fragment)
                    if re.fullmatch(r"L\d+(?:-L\d+)?", fragment):
                        nums = [int(n) for n in re.findall(r"\d+", fragment)]
                        count = len(target.read_text(encoding="utf-8").splitlines())
                        if nums[0] < 1 or nums[0] > count or (len(nums) == 2 and (nums[1] < nums[0] or nums[1] > count)):
                            project(f"invalid line anchor: {link}")
                    elif target.suffix in (".md", ".txt") and fragment not in anchors(target.read_text(encoding="utf-8")):
                        project(f"missing heading anchor: {link}")
    return issues, concepts


def render_index(bundle: Path, directory: Path, concepts):
    grouped = {}
    for path, doc in concepts.items():
        if path.parent == directory:
            title = doc.frontmatter.get("title") or path.stem.replace("-", " ").title()
            desc = doc.frontmatter.get("description") or ""
            grouped.setdefault(str(doc.frontmatter.get("type", "Concept")), []).append((path.name, title, desc))
    lines = []
    if directory == bundle:
        lines += ["---", "okf_version: '0.2'", "---", ""]
    lines += ["# " + ("Knowledge bundle" if directory == bundle else directory.name.replace("-", " ").title()), ""]
    for kind in sorted(grouped, key=str.casefold):
        lines += ["## " + kind, ""]
        for name, title, desc in sorted(grouped[kind], key=lambda row: row[0].casefold()):
            lines.append(f"* [{title}]({name})" + (f" - {desc}" if desc else ""))
        lines.append("")
    subdirs = sorted((p for p in directory.iterdir() if p.is_dir() and any(p.rglob("*.md"))), key=lambda p: p.name.casefold())
    if subdirs:
        lines += ["## Directories", ""]
        for sub in subdirs:
            lines.append(f"* [{sub.name.replace('-', ' ').title()}]({sub.name}/index.md) - Browse {sub.name.replace('-', ' ')} concepts.")
        lines.append("")
    return "\n".join(lines).rstrip() + "\n"


def main():
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)
    check = sub.add_parser("check")
    check.add_argument("--bundle", required=True)
    check.add_argument("--repo-root", default=".")
    check.add_argument("--profile", choices=("spec", "project"), default="project")
    check.add_argument("--format", choices=("text", "json"), default="text")
    indexes = sub.add_parser("indexes")
    indexes.add_argument("--bundle", required=True)
    indexes.add_argument("--check", action="store_true")
    args = parser.parse_args()
    bundle = Path(args.bundle).resolve()
    if not bundle.is_dir():
        print(f"Missing bundle: {bundle}", file=sys.stderr)
        return 2
    issues, concepts = inspect(bundle, Path(getattr(args, "repo_root", ".")).resolve(), getattr(args, "profile", "spec"))
    if args.command == "indexes":
        stale = []
        dirs = sorted({bundle, *(p.parent for p in concepts)}, key=lambda p: str(p))
        for directory in dirs:
            target = directory / "index.md"
            expected = render_index(bundle, directory, concepts)
            if not target.exists() or target.read_text(encoding="utf-8") != expected:
                stale.append(target.relative_to(bundle).as_posix())
                if not args.check: target.write_text(expected, encoding="utf-8", newline="\n")
        if stale: print(("Stale" if args.check else "Updated") + " indexes: " + ", ".join(stale))
        return int(bool(stale) and args.check)
    failures = issues["core"] + (issues["optional"] + issues["project"] if args.profile == "project" else [])
    if args.format == "json": print(json.dumps({"profile": args.profile, "diagnostics": issues}, indent=2))
    else:
        for section, entries in issues.items():
            for entry in entries: print(f"{section}: {entry['path']}: {entry['message']}")
        print(f"OKF {args.profile}: {len(concepts)} concepts, {len(failures)} failures")
    return int(bool(failures))


if __name__ == "__main__":
    sys.exit(main())

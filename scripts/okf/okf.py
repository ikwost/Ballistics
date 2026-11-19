"""Offline OKF bundle checks, deterministic indexes, attestation, and visualization."""
from __future__ import annotations

import argparse
import hashlib
import importlib.util
import json
import re
import subprocess
import sys
from datetime import date, datetime
from pathlib import Path
from typing import Any
from urllib.parse import quote, unquote, urlsplit

try:
    import yaml
    import v03_reading as v03
    from v03_attestation import attest_v03
    from document_format import (
        DuplicateKeyError, allow_legacy_fallback, declared_version, frontmatter, modern_format, root_text, split_frontmatter,
    )
    from markdown_links import link_destinations, prose
    from vendor.document import OKFDocument, OKFDocumentError, is_stale, normalize_verified, trust_tier
except ImportError as exc:
    print(f"OKF setup error: {exc}; install scripts/okf/requirements.txt", file=sys.stderr)
    sys.exit(2)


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
    return anchors_from_lines(raw.splitlines())


def anchors_from_lines(lines):
    seen, found = {}, set()
    fenced = False
    for line in lines:
        if re.match(r"^\s*(`{3,}|~{3,})", line):
            fenced = not fenced
            continue
        if fenced:
            continue
        heading = re.match(r"^\s{0,3}#{1,6}\s+(.+?)\s*#*\s*$", line)
        if heading:
            cleaned = re.sub(r"<[^>]+>", "", re.sub(r"\[([^\]]+)\]\([^)]+\)", r"\1", heading[1]))
            slug = re.sub(r"\s", "-", re.sub(r"[^\w\s-]", "", cleaned.lower()))
            suffix = seen.get(slug, 0)
            seen[slug] = suffix + 1
            found.add(slug + (f"-{suffix}" if suffix else ""))
        found.update(re.findall(r'''(?:id|name)=["']([^"']+)["']''', line))
    return found


def walk_bundle_markdown(bundle: Path) -> list[Path]:
    """Walk bundle markdown files deterministically, skipping dot-entries and escaping symlinks."""
    root = bundle.resolve()
    results: list[Path] = []
    visited_dirs: set[Path] = {root}

    def _walk(current: Path) -> None:
        try:
            entries = sorted(current.iterdir(), key=lambda p: p.name)
        except OSError:
            return
        for entry in entries:
            if entry.name.startswith("."):
                continue
            try:
                resolved = entry.resolve(strict=True)
            except (OSError, RuntimeError):
                continue
            if not resolved.is_relative_to(root):
                continue
            if entry.is_dir():
                if resolved in visited_dirs:
                    continue
                visited_dirs.add(resolved)
                _walk(entry)
            elif entry.is_file() and entry.suffix == ".md":
                results.append(entry)

    _walk(bundle)
    return sorted(results, key=lambda p: p.relative_to(bundle).as_posix())


def check_v03_references(path, metadata, body, bundle, repo, add, profile):
    references = [*v03.path_fields(metadata), *(("link", link) for link in link_destinations(body))]
    project = profile == "project"
    for field, resource in references:
        if not text(resource):
            continue
        resolved = v03.resolve_reference(resource, path, bundle, boundary=repo if project else bundle, scope=field == "source")
        parsed = urlsplit(resource) if resolved.kind == "external" else None
        escapes_checkout = project and parsed is not None and not (parsed.scheme or parsed.netloc)
        if resolved.kind == "unresolved" or escapes_checkout:
            category = "project" if project else "optional"
            add(category, path, f"unresolved local {field}: {resource}", f"{category}.reference.unresolved")
        if not project or resolved.kind != "local" or not resolved.fragment:
            continue
        target, fragment = resolved.path, resolved.fragment
        try:
            if re.fullmatch(r"L\d+(?:-L\d+)?", fragment):
                nums = [int(number) for number in re.findall(r"\d+", fragment)]
                count = len(target.read_text(encoding="utf-8").splitlines())
                if nums != sorted(nums) or any(number < 1 or number > count for number in nums):
                    add("project", path, f"invalid line anchor: {resource}")
            elif target.suffix in (".md", ".txt") and fragment not in anchors(target.read_text(encoding="utf-8")):
                add("project", path, f"missing heading anchor: {resource}")
        except (OSError, UnicodeError):
            add("project", path, f"unreadable anchor target: {resource}")


def inspect(bundle: Path, repo: Path, profile: str, *, now: datetime | None = None):
    issues = {"core": [], "optional": [], "project": []}
    concepts = {}
    version = declared_version(root_text(bundle))
    modern = modern_format(version)
    legacy_fallback = allow_legacy_fallback(version)
    valid_time = v03.parse_instant if modern else timestamp
    valid_actor = v03.valid_actor if modern else actor
    def add(section, path, message, rule=None):
        issues[section].append({"category": section, "rule": rule or f"{section}.validation", "path": path.relative_to(bundle).as_posix(), "message": message})
    for path in walk_bundle_markdown(bundle):
        rel = path.relative_to(bundle).as_posix()
        try:
            raw = path.read_text(encoding="utf-8-sig")
            if path.read_bytes().startswith(b"\xef\xbb\xbf"):
                add("core", path, "UTF-8 BOM")
            if path.name == "index.md":
                opening = raw.partition("\n")[0]
                if opening.strip() == "---" and opening != "---":
                    add("core", path, "YAML frontmatter delimiter must be exactly ---")
                if raw.startswith("---\n"):
                    doc = frontmatter(raw, profile == "project", version)
                    if path == bundle / "index.md":
                        metadata = doc.frontmatter
                        if not modern and set(metadata) - {"okf_version"}:
                            add("core", path, "root index frontmatter may contain only okf_version")
                        if metadata.get("okf_version") not in ("0.2", "0.3"):
                            message = "root index should declare a supported quoted okf_version"
                            add("optional", path, message, "optional.index.version")
                        if modern:
                            for field in ("title", "description"):
                                if field in metadata and not text(metadata[field]):
                                    add("optional", path, f"root index {field} must be a nonblank string")
                            if "license" in metadata:
                                license = metadata["license"]
                                spdx = isinstance(license, str) and re.fullmatch(r"[A-Za-z0-9.+-]+(?: (?:AND|OR|WITH) [A-Za-z0-9.+-]+)*", license)
                                reference = v03.resolve_reference(license, path, bundle)
                                if not spdx and (reference.kind != "local" or not reference.path.is_file()):
                                    add("optional", path, "root index license needs an SPDX expression or an in-bundle file")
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
                if raw.startswith("---\n") or (modern and raw.splitlines() and raw.splitlines()[0].strip() == "---"):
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
            if not modern and not raw.startswith("---\n"):
                add("core", path, "missing YAML frontmatter")
                continue
            doc = frontmatter(raw, profile == "project", version)
            fm = doc.frontmatter
            if modern and "type" not in fm:
                add("optional", path, "Markdown file is not a typed concept", "optional.discovery.untyped")
                continue
            if not text(fm.get("type")):
                add("core", path, "type must be a nonblank string")
                if modern:
                    continue
            concepts[path] = doc
        except DuplicateKeyError as exc:
            category = "core" if modern else "project"
            add(category, path, str(exc), f"{category}.yaml.duplicate_key")
        except (UnicodeError, OSError, OKFDocumentError, yaml.YAMLError, ValueError) as exc:
            add("core", path, str(exc))
    for path, doc in concepts.items():
        fm, body = doc.frontmatter, doc.body
        if modern:
            fm = {key: value for key, value in fm.items() if not v03.empty(value)}
        def opt(message): add("optional", path, message)
        def project(message, rule=None): add("project", path, message, rule)
        for key in ("title", "description", "resource"):
            if key in fm and not text(fm[key]): opt(f"{key} must be a nonblank string")
        tags = v03.items(fm.get("tags")) if modern else fm.get("tags", [])
        if not isinstance(tags, list) or any(not text(tag) for tag in tags):
            opt("tags must be a string list")
        for key in ("stale_after",):
            if key in fm and not valid_time(fm[key]):
                opt(f"{key} is malformed" if modern else f"{key} needs an offset datetime")
        if "status" in fm and fm["status"] not in ("draft", "stable", "deprecated"):
            opt("status must be draft, stable or deprecated")
        for key in ("generated",):
            if key in fm:
                item = fm[key]
                if not isinstance(item, dict) or not valid_actor(item.get("by")) or ("at" in item and not valid_time(item["at"])):
                    opt("generated needs actor by and optional offset datetime at")
        if "verified" in fm:
            items = fm["verified"] if isinstance(fm["verified"], list) else [fm["verified"]]
            if any(not isinstance(item, dict) or not valid_actor(item.get("by")) or not valid_time(item.get("at")) for item in items):
                opt("verified needs mapping or list of by/at events")
        for key in ("usage_window",):
            if key in fm and (not isinstance(fm[key], dict) or any(not valid_time(fm[key].get(k)) for k in ("from", "to"))):
                opt(f"{key} needs from/to offset datetimes")
        ids = set()
        sources = v03.source_entries(fm) if modern else fm.get("sources", [])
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
            if "last_modified" in item and not valid_time(item["last_modified"]): opt("source last_modified needs offset datetime")
            if "author" in item and not valid_actor(item["author"]): opt("source author needs actor")
            if "usage_count" in item and (type(item["usage_count"]) is not int or item["usage_count"] < 0): opt("source usage_count needs nonnegative integer")
            if "usage_window" in item and (not isinstance(item["usage_window"], dict) or any(not valid_time(item["usage_window"].get(k)) for k in ("from", "to"))): opt("source usage_window needs from/to offset datetimes")
        for label in re.findall(r"\[\^([^\]]+)\]", prose(body) if modern else body):
            if label not in ids: opt(f"footnote source id missing: {label}")
        if fm.get("type") == "Attested Computation":
            if not text(fm.get("runtime")): opt("Attested Computation needs runtime")
            for key in ("executor", "attester"):
                if key in fm and (not isinstance(fm[key], dict) or not text(fm[key].get("resource"))): opt(f"{key} needs resource")
            executor_cfg = fm.get("executor") if isinstance(fm.get("executor"), dict) else {}
            if "receipt" in executor_cfg and (not isinstance(executor_cfg["receipt"], list) or any(not text(x) for x in executor_cfg["receipt"])):
                opt("executor receipt must be a string list")
            parameters = v03.items(fm.get("parameters")) if modern else fm.get("parameters", [])
            if not isinstance(parameters, list) or any(not isinstance(p, dict) or not text(p.get("name")) or not text(p.get("type")) or type(p.get("required")) is not bool for p in parameters):
                opt("parameters need name, type and boolean required")
        if profile == "project":
            for key in ("title", "description", "tags", "sources", "status"):
                if key not in fm: project(f"project requires {key}")
            if fm.get("status") == "stable" and not sources: project("stable project concept needs a source")
            stale = v03.freshness(fm, now) == "stale" if modern else is_stale(fm, now=now)
            if "stale_after" in fm and valid_time(fm["stale_after"]) and stale:
                project(f"concept is stale (stale_after: {fm['stale_after']})", "project.freshness.stale")
            if modern:
                check_v03_references(path, fm, body, bundle, repo, add, profile)
                continue
            # Local source paths refer to the full repository, not just the distributed bundle.
            for item in sources:
                if not isinstance(item, dict) or not isinstance(item.get("resource"), str): continue
                resource = item["resource"]
                if resource.startswith(("http:", "https:")) or " " in resource: continue
                target = (bundle / resource.lstrip("/")) if resource.startswith("/") else (path.parent / resource)
                if not exact_path(target, repo) and (not legacy_fallback or resource.startswith("/") or not exact_path(bundle / resource, repo)):
                    project(f"missing local source: {resource}")
            if fm.get("type") == "Attested Computation":
                exec_res = fm.get("executor", {}).get("resource") if isinstance(fm.get("executor"), dict) else None
                att_res = fm.get("attester", {}).get("resource") if isinstance(fm.get("attester"), dict) else None
                comp_res = fm.get("computation") if isinstance(fm.get("computation"), str) else None
                for role, raw_res in (("executor", exec_res), ("attester", att_res), ("computation", comp_res)):
                    if not isinstance(raw_res, str) or not raw_res.strip():
                        continue
                    if raw_res.startswith(("http:", "https:")) or " " in raw_res or "\n" in raw_res:
                        continue
                    target = (bundle / raw_res.lstrip("/")) if raw_res.startswith("/") else (path.parent / raw_res)
                    if not exact_path(target, repo) and (not legacy_fallback or raw_res.startswith("/") or not exact_path(bundle / raw_res, repo)):
                        project(f"missing local {role}: {raw_res}")
        if modern:
            check_v03_references(path, fm, body, bundle, repo, add, profile)
            continue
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
    original_header = root_text(bundle)
    version = declared_version(original_header)
    modern = modern_format(version)
    grouped = {}
    for path, doc in concepts.items():
        if path.parent == directory:
            title = doc.frontmatter.get("title") or path.stem.replace("-", " ").title()
            desc = doc.frontmatter.get("description") or ""
            grouped.setdefault(str(doc.frontmatter.get("type", "Concept")), []).append((path.name, title, desc))
    heading = "Knowledge bundle" if directory == bundle else directory.name.replace("-", " ").title()
    if modern and directory == bundle:
        title = frontmatter(original_header, True, version).frontmatter.get("title")
        if text(title):
            heading = " ".join(title.split())
    lines = ["# " + heading, ""]
    for kind in sorted(grouped, key=str.casefold):
        lines += ["## " + kind, ""]
        for name, title, desc in sorted(grouped[kind], key=lambda row: row[0].casefold()):
            destination = quote(name) if modern else name
            lines.append(f"* [{title}]({destination})" + (f" - {desc}" if desc else ""))
        lines.append("")
    if modern:
        children = {directory / path.relative_to(directory).parts[0] for path in concepts
                    if path.is_relative_to(directory) and path.parent != directory}
    else:
        children = {path for path in directory.iterdir() if not path.name.startswith(".") and path.is_dir()
                    and path.resolve().is_relative_to(bundle.resolve()) and walk_bundle_markdown(path)}
    subdirs = sorted(children, key=lambda path: path.name.casefold())
    if subdirs:
        lines += ["## Directories", ""]
        for sub in subdirs:
            destination = quote(sub.name) if modern else sub.name
            lines.append(f"* [{sub.name.replace('-', ' ').title()}]({destination}/index.md) - Browse {sub.name.replace('-', ' ')} concepts.")
        lines.append("")
    body = "\n".join(lines).rstrip() + "\n"
    if directory != bundle:
        return body
    header, _, _ = split_frontmatter(original_header)
    if not header:
        header = "---\nokf_version: '0.2'\n---\n"
    if not header.endswith("\n"):
        header += "\n"
    return header + "\n" + body


def canonicalize_computation(raw_text: str) -> str:
    """Strip comments, normalize whitespace, and lowercase for deterministic computation equality."""
    no_block = re.sub(r"/\*.*?\*/", " ", raw_text, flags=re.DOTALL)
    no_line = re.sub(r"(?:--|#).*?$", " ", no_block, flags=re.MULTILINE)
    collapsed = re.sub(r"\s+", " ", no_line).strip().rstrip(";").strip()
    return collapsed.lower()


def extract_computation_body(doc: OKFDocument, concept_path: Path, bundle: Path | None = None) -> str:
    """Extract canonical computation source from frontmatter path/string or first fenced code block."""
    fm = doc.frontmatter
    comp = fm.get("computation")
    if isinstance(comp, str) and comp.strip():
        raw = comp.strip()
        if "\n" not in raw and " " not in raw and not raw.startswith(("http:", "https:")):
            root = bundle.resolve() if bundle is not None else concept_path.parent.resolve()
            candidate = (root / raw.lstrip("/")) if raw.startswith("/") else (concept_path.parent / raw)
            if candidate.is_file():
                file_text = candidate.read_text(encoding="utf-8")
                fenced = re.search(r"(?ms)^\s*(?:`{3,}|~{3,})[^\n]*\n(.*?)^\s*(?:`{3,}|~{3,})\s*$", file_text)
                return (fenced.group(1) if fenced else file_text).strip()
        return raw
    fenced = re.search(r"(?ms)^\s*(?:`{3,}|~{3,})[^\n]*\n(.*?)^\s*(?:`{3,}|~{3,})\s*$", doc.body)
    return fenced.group(1).strip() if fenced else ""


def attest_concept(
    concept_path: Path,
    receipt_path: Path,
    *,
    bundle: Path | None = None,
    claimed_value: Any = None,
    tolerance: float | None = None,
    attester_sha256: str | None = None,
    run_record: Path | None = None,
    run_record_sha256: str | None = None,
    verification_inputs: dict | None = None,
) -> dict[str, Any]:
    """Deterministically verify an Attested Computation concept against an execution receipt."""
    concept_path = Path(concept_path).absolute()
    receipt_path = Path(receipt_path).resolve()
    bundle_root = Path(bundle).resolve() if bundle is not None else concept_path.parent.resolve()
    version = declared_version(root_text(bundle_root))
    if bundle is None:
        for parent in concept_path.parents:
            selected = declared_version(root_text(parent))
            if selected is not None:
                version = selected
                if modern_format(version):
                    bundle_root = parent.resolve()
                break
    explicit_review = any(value is not None for value in (attester_sha256, run_record, run_record_sha256, verification_inputs))
    if modern_format(version) or explicit_review:
        return attest_v03(
            concept_path, receipt_path, bundle_root,
            version=version if modern_format(version) else "0.3", claimed_value=claimed_value, tolerance=tolerance,
            attester_sha256=attester_sha256, run_record=run_record, run_record_sha256=run_record_sha256,
            verification_inputs=verification_inputs,
        )
    concept_path = concept_path.resolve()
    if bundle is None:
        bundle_root = concept_path.parent
    doc = OKFDocument.parse(concept_path.read_text(encoding="utf-8"))
    fm = doc.frontmatter
    reasons: list[str] = []

    if fm.get("type") != "Attested Computation":
        return {
            "attested": False,
            "concept": concept_path.name,
            "reasons": [f"concept type must be 'Attested Computation', got {fm.get('type')!r}"],
        }

    if version is None and not text(fm.get("runtime")):
        return {"attested": False, "concept": concept_path.name, "reasons": ["unversioned computation requires runtime"]}

    receipt = json.loads(receipt_path.read_text(encoding="utf-8"))
    if not isinstance(receipt, dict):
        return {
            "attested": False,
            "concept": concept_path.name,
            "reasons": ["receipt JSON must be an object"],
        }

    executor_cfg = fm.get("executor") if isinstance(fm.get("executor"), dict) else {}
    required_keys = executor_cfg.get("receipt") if isinstance(executor_cfg.get("receipt"), list) else []
    for req_key in required_keys:
        if isinstance(req_key, str) and req_key not in receipt:
            reasons.append(f"receipt missing required executor.receipt field: {req_key}")

    expected_comp = extract_computation_body(doc, concept_path, bundle_root)
    effective_claimed = claimed_value if claimed_value is not None else fm.get("claimed_value", receipt.get("claimed_value"))
    effective_tol = float(tolerance if tolerance is not None else fm.get("tolerance", 0.0))

    attester_cfg = fm.get("attester") if isinstance(fm.get("attester"), dict) else {}
    attester_res = attester_cfg.get("resource")
    if isinstance(attester_res, str) and attester_res.endswith(".py") and not attester_res.startswith(("http:", "https:")):
        att_target = (bundle_root / attester_res.lstrip("/")) if attester_res.startswith("/") else (concept_path.parent / attester_res)
        if att_target.is_file():
            spec = importlib.util.spec_from_file_location("okf_custom_attester", att_target)
            if spec and spec.loader:
                module = importlib.util.module_from_spec(spec)
                spec.loader.exec_module(module)
                if hasattr(module, "attest"):
                    custom_res = module.attest(
                        expected_comp,
                        receipt,
                        effective_claimed,
                        tolerance=effective_tol,
                    )
                    if isinstance(custom_res, dict):
                        custom_reasons = list(custom_res.get("reasons", []))
                        all_reasons = reasons + custom_reasons
                        return {
                            "attested": bool(custom_res.get("attested", False)) and not all_reasons,
                            "concept": concept_path.name,
                            "reasons": all_reasons,
                        }

    if not expected_comp:
        reasons.append("concept does not define a computation body or path")
    else:
        executed_raw = receipt.get("executed_sql") or receipt.get("executed_computation")
        if isinstance(executed_raw, str):
            if canonicalize_computation(expected_comp) != canonicalize_computation(executed_raw):
                reasons.append("executed computation does not match canonicalized concept computation")
        elif "computation_sha256" in receipt:
            expected_hash = hashlib.sha256(expected_comp.strip().encode("utf-8")).hexdigest().lower()
            actual_hash = str(receipt.get("computation_sha256") or "").strip().lower()
            if expected_hash != actual_hash:
                reasons.append(f"computation_sha256 mismatch: expected {expected_hash}, got {actual_hash}")
        else:
            reasons.append("receipt must include executed_sql, executed_computation, or computation_sha256")

    if effective_claimed is not None:
        if "result_value" not in receipt and "actual_value" not in receipt:
            reasons.append("receipt missing result_value for claimed_value check")
        else:
            actual_val = receipt.get("result_value", receipt.get("actual_value"))
            try:
                diff = abs(float(actual_val) - float(effective_claimed))
                if diff > effective_tol:
                    reasons.append(
                        f"result_value {actual_val} differs from claimed_value {effective_claimed} by {diff} (> tolerance {effective_tol})"
                    )
            except (TypeError, ValueError):
                if str(actual_val) != str(effective_claimed):
                    reasons.append(f"result_value {actual_val!r} does not match claimed_value {effective_claimed!r}")

    return {
        "attested": len(reasons) == 0,
        "concept": concept_path.name,
        "reasons": reasons,
    }


_VIZ_TYPE_PALETTE: dict[str, str] = {
    "Architecture": "#3b82f6",
    "Feature": "#10b981",
    "Design": "#8b5cf6",
    "Verification": "#f59e0b",
    "Audit": "#ef4444",
    "Attested Computation": "#06b6d4",
    "BigQuery Dataset": "#8b5cf6",
    "BigQuery Table": "#3b82f6",
    "Reference": "#10b981",
}
_VIZ_DEFAULT_COLOR = "#64748b"

_VIZ_CSS = """\
* { box-sizing: border-box; }
body {
  margin: 0;
  font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", system-ui, sans-serif;
  font-size: 14px;
  color: #0f172a;
  background: #f8fafc;
  display: flex;
  flex-direction: column;
  height: 100vh;
}
header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #fff;
  border-bottom: 1px solid #e2e8f0;
  flex-shrink: 0;
}
.title strong { font-size: 16px; margin-right: 8px; }
.muted { color: #64748b; font-size: 12px; }
.controls { display: flex; gap: 8px; }
.controls input, .controls select, .controls button {
  font-size: 13px;
  padding: 5px 8px;
  border: 1px solid #cbd5e1;
  border-radius: 4px;
  background: #fff;
}
.controls input { width: 220px; }
.controls button { cursor: pointer; background: #f1f5f9; }
.controls button:hover { background: #e2e8f0; }
main { display: flex; flex: 1; min-height: 0; }
#graph {
  flex: 1 1 60%;
  background: #fff;
  border-right: 1px solid #e2e8f0;
  min-width: 0;
  position: relative;
}
#detail {
  flex: 0 0 40%;
  overflow-y: auto;
  padding: 18px 22px;
  background: #fff;
}
#detail-empty { text-align: center; margin-top: 40px; }
.detail-header { margin-bottom: 12px; }
.detail-header h1 { font-size: 18px; margin: 4px 0 2px; font-weight: 600; }
.type-chip {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
  color: #fff;
  background: #94a3b8;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}
dl.frontmatter {
  display: grid;
  grid-template-columns: 90px 1fr;
  row-gap: 4px;
  column-gap: 12px;
  margin: 8px 0 12px;
  font-size: 13px;
}
dl.frontmatter dt { color: #64748b; font-weight: 500; }
dl.frontmatter dd { margin: 0; }
dl.frontmatter a { color: #2563eb; word-break: break-all; }
.tag {
  display: inline-block;
  padding: 1px 6px;
  margin: 0 4px 2px 0;
  border-radius: 4px;
  background: #f1f5f9;
  color: #475569;
  font-size: 11px;
}
.badges { display: flex; flex-wrap: wrap; gap: 6px; margin: 8px 0 4px; }
.badge {
  display: inline-block;
  padding: 2px 8px;
  border-radius: 10px;
  font-size: 11px;
  font-weight: 600;
  border: 1px solid transparent;
}
.badge.status-stable { background: #ecfdf5; color: #047857; border-color: #a7f3d0; }
.badge.status-draft { background: #fefce8; color: #a16207; border-color: #fde68a; }
.badge.status-deprecated { background: #f1f5f9; color: #64748b; border-color: #cbd5e1; text-decoration: line-through; }
.badge.trust-unverified { background: #f1f5f9; color: #64748b; border-color: #cbd5e1; }
.badge.trust-machine-confirmed { background: #eff6ff; color: #1d4ed8; border-color: #bfdbfe; }
.badge.trust-human-reviewed { background: #f5f3ff; color: #6d28d9; border-color: #ddd6fe; }
.badge.stale { background: #fef2f2; color: #b91c1c; border-color: #fecaca; }
.badge.fresh { background: #ecfdf5; color: #047857; border-color: #a7f3d0; }
.sources-list { padding-left: 18px; margin: 0; }
.sources-list li { margin: 1px 0; }
hr { border: none; border-top: 1px solid #e2e8f0; margin: 14px 0; }
#detail-body { font-size: 13px; line-height: 1.55; }
#detail-body h1 { font-size: 16px; margin: 18px 0 6px; padding-bottom: 4px; border-bottom: 1px solid #e2e8f0; }
#detail-body h2 { font-size: 14px; margin: 14px 0 4px; }
#detail-body h3 { font-size: 13px; margin: 12px 0 4px; }
#detail-body p { margin: 6px 0; }
#detail-body code {
  background: #f1f5f9;
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 12px;
  font-family: ui-monospace, "SF Mono", Consolas, monospace;
}
#detail-body pre {
  background: #0f172a;
  color: #e2e8f0;
  padding: 10px 12px;
  border-radius: 6px;
  overflow-x: auto;
  font-size: 12px;
}
#detail-body pre code { background: transparent; color: inherit; padding: 0; }
#detail-body ul, #detail-body ol { padding-left: 22px; margin: 6px 0; }
#detail-body li { margin: 2px 0; }
#detail-body table { border-collapse: collapse; margin: 8px 0; }
#detail-body th, #detail-body td { border: 1px solid #e2e8f0; padding: 4px 8px; font-size: 12px; }
#detail-body a.internal { color: #2563eb; cursor: pointer; }
#detail-body a.external { color: #2563eb; }
#detail-backlinks { margin-top: 18px; }
#detail-backlinks h2 { font-size: 13px; color: #64748b; margin-bottom: 6px; }
#detail-backlinks ul { padding-left: 18px; }
#detail-backlinks a { color: #2563eb; cursor: pointer; }
"""

_VIZ_JS = """\
(function () {
  const bundle = window.BUNDLE;
  const bundleName = window.BUNDLE_NAME;
  document.title = `${bundleName} — OKF Viewer`;
  document.getElementById("bundle-name").textContent = bundleName;

  const typeSelect = document.getElementById("filter-type");
  for (const t of bundle.types) {
    const opt = document.createElement("option");
    opt.value = t;
    opt.textContent = t;
    typeSelect.appendChild(opt);
  }

  const backlinks = {};
  for (const edge of bundle.edges) {
    const { source, target } = edge.data;
    (backlinks[target] ||= []).push(source);
  }

  const nodeIndex = {};
  for (const n of bundle.nodes) nodeIndex[n.data.id] = n.data;

  const cy = cytoscape({
    container: document.getElementById("graph"),
    elements: [...bundle.nodes, ...bundle.edges],
    style: [
      {
        selector: "node",
        style: {
          "background-color": "data(color)",
          "label": "data(label)",
          "color": "#0f172a",
          "font-size": 11,
          "text-valign": "bottom",
          "text-margin-y": 4,
          "text-wrap": "wrap",
          "text-max-width": 120,
          "width": "data(size)",
          "height": "data(size)",
          "border-width": 1,
          "border-color": "#0f172a",
        },
      },
      {
        selector: "node[?stale]",
        style: {
          "border-width": 2,
          "border-color": "#b91c1c",
          "border-style": "dashed",
        },
      },
      {
        selector: 'node[status = "deprecated"]',
        style: { "opacity": 0.55 },
      },
      {
        selector: "node:selected",
        style: { "border-width": 3, "border-color": "#f59e0b" },
      },
      {
        selector: "edge",
        style: {
          "width": 1.5,
          "line-color": "#cbd5e1",
          "target-arrow-color": "#cbd5e1",
          "target-arrow-shape": "triangle",
          "curve-style": "bezier",
          "arrow-scale": 0.9,
        },
      },
      {
        selector: "edge:selected",
        style: { "line-color": "#f59e0b", "target-arrow-color": "#f59e0b", "width": 2.5 },
      },
      {
        selector: ".dim",
        style: { "opacity": 0.15 },
      },
    ],
    layout: { name: "cose", animate: false, padding: 30 },
    wheelSensitivity: 0.2,
  });

  cy.on("tap", "node", (evt) => showDetail(evt.target.id()));
  cy.on("tap", (evt) => { if (evt.target === cy) clearSelection(); });

  document.getElementById("layout").addEventListener("change", (e) => {
    cy.layout({ name: e.target.value, animate: false, padding: 30 }).run();
  });

  document.getElementById("reset").addEventListener("click", () => {
    cy.fit(null, 30);
    clearSelection();
  });

  document.getElementById("search").addEventListener("input", (e) => {
    const q = e.target.value.trim().toLowerCase();
    if (!q) {
      cy.elements().removeClass("dim");
      return;
    }
    cy.nodes().forEach((n) => {
      const d = n.data();
      const hay = (d.label || "").toLowerCase() + " " + d.id.toLowerCase() + " " + (d.tags || []).join(" ").toLowerCase();
      n.toggleClass("dim", !hay.includes(q));
    });
    cy.edges().forEach((edge) => {
      edge.toggleClass("dim", edge.source().hasClass("dim") || edge.target().hasClass("dim"));
    });
  });

  document.getElementById("filter-type").addEventListener("change", (e) => {
    const t = e.target.value;
    if (!t) {
      cy.elements().removeClass("dim");
      return;
    }
    cy.nodes().forEach((n) => { n.toggleClass("dim", n.data("type") !== t); });
    cy.edges().forEach((edge) => {
      edge.toggleClass("dim", edge.source().hasClass("dim") || edge.target().hasClass("dim"));
    });
  });

  function clearSelection() {
    cy.elements().unselect();
    document.getElementById("detail-empty").hidden = false;
    document.getElementById("detail-content").hidden = true;
  }

  function resolveConceptHref(href, currentId) {
    const clean = href.split("#")[0];
    if (!clean || !clean.endsWith(".md") || /^[a-z]+:/i.test(clean)) return null;
    if (clean.startsWith("/")) {
      return clean.slice(1, -3);
    }
    const baseParts = currentId.includes("/") ? currentId.split("/").slice(0, -1) : [];
    for (const part of clean.slice(0, -3).split("/")) {
      if (!part || part === ".") continue;
      if (part === "..") baseParts.pop();
      else baseParts.push(part);
    }
    return baseParts.join("/");
  }

  function showDetail(conceptId) {
    const data = nodeIndex[conceptId];
    if (!data) return;
    cy.elements().unselect();
    const node = cy.getElementById(conceptId);
    if (node) node.select();

    document.getElementById("detail-empty").hidden = true;
    const content = document.getElementById("detail-content");
    content.hidden = false;

    const chip = document.getElementById("detail-type");
    chip.textContent = data.type;
    chip.style.background = data.color;

    document.getElementById("detail-title").textContent = data.label;
    document.getElementById("detail-id").textContent = conceptId;
    document.getElementById("detail-description").textContent = data.description || "—";

    const resourceEl = document.getElementById("detail-resource");
    resourceEl.innerHTML = "";
    /*__RESOURCE_CONDITION__*/
      const a = document.createElement("a");
      a.href = data.resource;
      a.textContent = data.resource;
      a.target = "_blank";
      a.rel = "noopener";
      a.className = "external";
      resourceEl.appendChild(a);
    } else {
      /*__RESOURCE_TEXT__*/
    }

    const tagsEl = document.getElementById("detail-tags");
    tagsEl.innerHTML = "";
    if (data.tags && data.tags.length) {
      for (const t of data.tags) {
        const span = document.createElement("span");
        span.className = "tag";
        span.textContent = t;
        tagsEl.appendChild(span);
      }
    } else {
      tagsEl.textContent = "—";
    }

    const badgesEl = document.getElementById("detail-badges");
    badgesEl.innerHTML = "";
    const status = data.status || "stable";
    badgesEl.appendChild(makeBadge(status, "status-" + status));
    const tier = data.trust_tier || "unverified";
    badgesEl.appendChild(makeBadge(tier.replace(/-/g, " "), "trust-" + tier));
    if (data.stale) {
      const label = data.stale_after ? `stale (since ${data.stale_after})` : "stale";
      badgesEl.appendChild(makeBadge(label, "stale"));
    /*__FRESHNESS_CONDITION__*/
      badgesEl.appendChild(makeBadge(`stale after ${data.stale_after}`, "fresh"));
    }

    document.getElementById("detail-generated").textContent = formatActorEvent(data.generated);

    const verifiedEl = document.getElementById("detail-verified");
    const verified = data.verified || [];
    verifiedEl.textContent = verified.length ? verified.map(formatActorEvent).join("; ") : "—";

    const sourcesEl = document.getElementById("detail-sources");
    sourcesEl.innerHTML = "";
    const sources = data.sources || [];
    if (sources.length) {
      const ul = document.createElement("ul");
      ul.className = "sources-list";
      for (const [index, s] of sources.entries()) {
        const li = document.createElement("li");
        if (typeof s.id === "string") {
          li.id = "okf-source-" + (index + 1);
          li.tabIndex = -1;
        }
        const label = s.title || s.resource || s.id || "source";
        if (s.resource && /^https?:\\/\\//.test(s.resource)) {
          const a = document.createElement("a");
          a.href = s.resource;
          a.textContent = label;
          a.target = "_blank";
          a.rel = "noopener";
          a.className = "external";
          li.appendChild(a);
        } else {
          li.textContent = s.resource ? `${label} (${s.resource})` : label;
        }
        ul.appendChild(li);
      }
      sourcesEl.appendChild(ul);
    } else {
      sourcesEl.textContent = "—";
    }

    /*__CONCEPT_BODY__*/

    const bl = backlinks[conceptId] || [];
    const blSection = document.getElementById("detail-backlinks");
    const blList = document.getElementById("backlinks-list");
    blList.innerHTML = "";
    if (bl.length) {
      blSection.hidden = false;
      for (const src of bl) {
        const li = document.createElement("li");
        const a = document.createElement("a");
        a.textContent = nodeIndex[src]?.label || src;
        a.dataset.target = src;
        a.addEventListener("click", () => showDetail(src));
        li.appendChild(a);
        const muted = document.createElement("span");
        muted.className = "muted";
        muted.textContent = ` (${src})`;
        li.appendChild(muted);
        blList.appendChild(li);
      }
    } else {
      blSection.hidden = true;
    }

    cy.animate({ center: { eles: node }, zoom: Math.max(cy.zoom(), 1.0) }, { duration: 200 });
  }

  function makeBadge(text, cls) {
    const span = document.createElement("span");
    span.className = "badge " + cls;
    span.textContent = text;
    return span;
  }

  function formatActorEvent(event) {
    if (!event || !event.by) return "—";
    return event.at ? `${event.by} · ${event.at}` : String(event.by);
  }

  function rewriteInternalLinks(root, currentId) {
    root.querySelectorAll("a[href]").forEach((a) => {
      const href = a.getAttribute("href");
      if (!href) return;
      const target = resolveConceptHref(href, currentId);
      if (target && nodeIndex[target]) {
        a.className = "internal";
        a.setAttribute("href", "javascript:void(0)");
        a.addEventListener("click", (e) => {
          e.preventDefault();
          showDetail(target);
        });
        return;
      }
      a.className = "external";
      a.setAttribute("target", "_blank");
      a.setAttribute("rel", "noopener");
    });
  }

  const initial = bundle.nodes[0];
  if (initial) showDetail(initial.data.id);
})();
"""

_VIZ_HTML_TEMPLATE = """\
<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<title>OKF Bundle Viewer</title>
<script src="https://cdn.jsdelivr.net/npm/cytoscape@3.28.1/dist/cytoscape.min.js"></script>
<script src="https://cdn.jsdelivr.net/npm/marked@12.0.0/marked.min.js"></script>
<style>
/*__VIZ_CSS__*/
</style>
</head>
<body>
<header>
  <div class="title">
    <strong id="bundle-name"></strong>
    <span class="muted">OKF bundle</span>
  </div>
  <div class="controls">
    <input id="search" type="search" placeholder="Search title / id / tag">
    <select id="filter-type">
      <option value="">All types</option>
    </select>
    <select id="layout">
      <option value="cose">cose (force)</option>
      <option value="concentric">concentric</option>
      <option value="breadthfirst">breadth-first</option>
      <option value="circle">circle</option>
      <option value="grid">grid</option>
    </select>
    <button id="reset">Reset view</button>
  </div>
</header>

<main>
  <section id="graph"></section>
  <section id="detail">
    <div id="detail-empty" class="muted">Click a node to see its details.</div>
    <article id="detail-content" hidden>
      <header class="detail-header">
        <span class="type-chip" id="detail-type"></span>
        <h1 id="detail-title"></h1>
        <div class="muted" id="detail-id"></div>
      </header>
      <div class="badges" id="detail-badges"></div>
/*__VIZ_REPLACEMENT__*/
      <dl class="frontmatter">
        <dt>Description</dt><dd id="detail-description"></dd>
        <dt>Resource</dt><dd id="detail-resource"></dd>
        <dt>Tags</dt><dd id="detail-tags"></dd>
        <dt>Generated</dt><dd id="detail-generated"></dd>
        <dt>Verified</dt><dd id="detail-verified"></dd>
        <dt>Sources</dt><dd id="detail-sources"></dd>
      </dl>
      <hr>
      <div id="detail-body"></div>
      <section id="detail-backlinks" hidden>
        <h2>Cited by</h2>
        <ul id="backlinks-list"></ul>
      </section>
    </article>
  </section>
</main>

<script>
window.BUNDLE_NAME = __BUNDLE_NAME__;
window.BUNDLE = __BUNDLE_DATA__;
</script>
<script>
/*__VIZ_JS__*/
</script>
</body>
</html>
"""


_LEGACY_CONCEPT_BODY = """\
    const body = bundle.bodies[conceptId] || "";
    const html = marked.parse(body, { breaks: false, gfm: true });
    const bodyEl = document.getElementById("detail-body");
    bodyEl.innerHTML = html;
    rewriteInternalLinks(bodyEl, conceptId);
"""

_V03_CONCEPT_BODY = r"""
    const history = data.verification_history;
    const historyLabels = {
      historical: "before the last change",
      invalid: "invalid",
      unknown: "generation date unavailable",
    };
    verifiedEl.textContent = history.length ? history.map(({ event, state }) => {
      const label = formatActorEvent(event);
      return historyLabels[state] ? label + " (" + historyLabels[state] + ")" : label;
    }).join("; ") : "—";

    const replacement = document.getElementById("detail-replacement");
    replacement.replaceChildren();
    replacement.hidden = data.lifecycle.outcome === "found";
    if (data.lifecycle.outcome === "replaced") {
      const targetId = data.lifecycle.id;
      const link = document.createElement("a");
      link.href = "#" + encodeURIComponent(targetId);
      link.textContent = nodeIndex[targetId].label;
      link.addEventListener("click", (event) => {
        event.preventDefault();
        showDetail(targetId);
      });
      replacement.append("Current replacement: ", link);
    } else {
      const messages = {
        no_replacement: "No replacement declared.",
        missing_replacement: "Replacement is missing from the bundle.",
        cycle: "Replacement chain contains a cycle.",
        not_current: "This status is excluded from current lookups.",
      };
      replacement.textContent = messages[data.lifecycle.outcome] || "";
    }

    const body = bundle.bodies[conceptId] || "";
    const sourceNumbers = new Map();
    (data.sources || []).forEach((source, index) => {
      if (typeof source.id === "string" && !sourceNumbers.has(source.id)) {
        sourceNumbers.set(source.id, index + 1);
      }
    });
    const parser = new marked.Marked({
      extensions: [{
        name: "okfClaimSource",
        level: "inline",
        start: (input) => input.indexOf("[^"),
        tokenizer(input) {
          const match = /^\[\^([^\]\n]+)\](?!:)/.exec(input);
          if (!match || !sourceNumbers.has(match[1])) return;
          return { type: "okfClaimSource", raw: match[0], number: sourceNumbers.get(match[1]), id: match[1] };
        },
        renderer(citation) {
          const link = document.createElement("a");
          link.className = "claim-source";
          link.href = "#okf-source-" + citation.number;
          link.textContent = "[" + citation.number + "]";
          link.setAttribute("aria-label", "Source for claim: " + citation.id);
          const marker = document.createElement("sup");
          marker.appendChild(link);
          return marker.outerHTML;
        },
      }],
    });
    const renderer = new marked.Renderer();
    renderer.html = () => "";
    renderer.image = (_href, _title, alternative) => {
      const description = document.createElement("span");
      description.textContent = alternative;
      return description.outerHTML;
    };
    const bodyEl = document.getElementById("detail-body");
    bodyEl.innerHTML = parser.parse(body, { breaks: false, gfm: true, renderer });
    const headings = new Map();
    bodyEl.querySelectorAll("h1, h2, h3, h4, h5, h6").forEach((heading) => {
      const slug = heading.textContent.trim().toLowerCase()
        .replace(/[^\p{L}\p{N}\s_-]/gu, "").replace(/\s/g, "-");
      const previous = headings.get(slug) || 0;
      headings.set(slug, previous + 1);
      heading.id = "okf-heading-" + slug + (previous ? "-" + previous : "");
    });
    const mappedLinks = bundle.body_links[conceptId] || {};
    bodyEl.querySelectorAll("a[href]").forEach((link) => {
      const href = link.getAttribute("href");
      if (link.classList.contains("claim-source")) {
        link.addEventListener("click", (event) => {
          event.preventDefault();
          document.getElementById(href.slice(1))?.focus();
        });
        return;
      }
      const target = Object.hasOwn(mappedLinks, href) ? mappedLinks[href] : null;
      if (target) {
        link.className = "internal";
        link.addEventListener("click", (event) => {
          event.preventDefault();
          if (target.id !== conceptId) showDetail(target.id);
          if (target.fragment) document.getElementById("okf-heading-" + target.fragment)?.scrollIntoView();
        });
      } else if (/^(https?:\/\/|mailto:)/i.test(href)) {
        link.className = "external";
        link.target = "_blank";
        link.rel = "noopener";
      } else {
        link.removeAttribute("href");
        link.setAttribute("aria-disabled", "true");
      }
    });
""".lstrip("\n")


def _viewer_javascript(modern):
    resource = ("    if (data.resource && /^https?:\\/\\//i.test(data.resource)) {\n"
                if modern else "    if (data.resource) {\n")
    resource_text = '      resourceEl.textContent = data.resource || "—";\n' if modern else '      resourceEl.textContent = "—";\n'
    freshness = '    } else if (data.stale_after) {\n'
    if modern:
        freshness = ('    } else if (data.freshness === "malformed") {\n'
                     '      badgesEl.appendChild(makeBadge("Invalid freshness date", "stale"));\n' + freshness)
    return (
        _VIZ_JS.replace("    /*__RESOURCE_CONDITION__*/\n", resource)
        .replace("      /*__RESOURCE_TEXT__*/\n", resource_text)
        .replace("    /*__FRESHNESS_CONDITION__*/\n", freshness)
        .replace("    /*__CONCEPT_BODY__*/\n", _V03_CONCEPT_BODY if modern else _LEGACY_CONCEPT_BODY)
    )


def _safe_script_json(value: Any) -> str:
    """Serialize JSON for embedding inside an HTML <script> block without </script> breakout."""
    encoded = json.dumps(value, default=str)
    return encoded.replace("</", "<\\/").replace("<script", "\\u003cscript").replace("<SCRIPT", "\\u003cSCRIPT")


def _extract_bundle_links(body: str, doc_dir: Path, bundle_root: Path) -> list[str]:
    """Extract internal .md concept links outside fenced code blocks (supporting /... and relative paths)."""
    out: list[str] = []
    seen: set[str] = set()
    bundle_resolved = bundle_root.resolve()
    unfenced = re.sub(r"(?ms)^\s*(`{3,}|~{3,})[^\n]*\n.*?^\s*\1\s*$", "", body)
    for match in re.finditer(r"(?<!!)\[[^\]]+\]\(([^)\s]+\.md)(?:#[^)\s]*)?\)", unfenced):
        target = match.group(1)
        if "://" in target or target.startswith(("mailto:", "app:")):
            continue
        candidate = (bundle_root / target.lstrip("/")) if target.startswith("/") else (doc_dir / target)
        try:
            rel_path = candidate.resolve().relative_to(bundle_resolved)
        except (OSError, ValueError):
            continue
        if rel_path.name in ("index.md", "log.md"):
            continue
        rel = rel_path.with_suffix("").as_posix()
        if rel and rel not in seen:
            seen.add(rel)
            out.append(rel)
    return out


def read_viewer_documents(bundle, version):
    """Read the viewer's concept set using the bundle's declared format."""
    modern = modern_format(version)
    concepts = {}
    for path in walk_bundle_markdown(bundle):
        if path.name in ("index.md", "log.md"):
            continue
        try:
            doc = frontmatter(path.read_text(encoding="utf-8"), strict=False, version=version)
        except (OSError, UnicodeError, ValueError, yaml.YAMLError):
            continue
        if modern and not text(doc.frontmatter.get("type")):
            continue
        concepts[path] = doc
    return concepts


def _v03_graph_links(path, doc, bundle, concepts):
    """Return the concept links exposed in the reader and their graph targets."""
    body_links = {}
    targets = {}
    for resource in link_destinations(doc.body):
        link = v03.resolve_reference(resource, path, bundle)
        if link.kind == "local" and link.path in concepts:
            target = v03.concept_id(link.path, bundle)
            body_links[resource] = {"id": target, "fragment": link.fragment}
            if urlsplit(resource).path:
                targets[target] = None
    for field, resource in v03.path_fields(doc.frontmatter):
        link = v03.resolve_reference(resource, path, bundle, scope=field == "source")
        if link.kind == "local" and link.path in concepts:
            targets[v03.concept_id(link.path, bundle)] = None
    return body_links, list(targets)


def _v03_concept_state(path, concepts, bundle, now):
    metadata = concepts[path].frontmatter
    freshness = v03.freshness(metadata, now)
    return {
        "status": v03.status(metadata),
        "trust_tier": v03.trust_tier(metadata),
        "stale": freshness == "stale",
        "freshness": freshness,
        "verification_history": [
            {"event": event, "state": state} for event, state in v03.verification_history(metadata)
        ],
        "lifecycle": v03.current_lookup(path, concepts, bundle),
    }


def lookup_concept(bundle, identifier, *, current=False, now=None):
    version = declared_version(root_text(bundle))
    concepts = {path: doc for path, doc in read_viewer_documents(bundle, version).items() if text(doc.frontmatter.get("type"))}
    matches = {v03.concept_id(path, bundle): path for path in concepts}
    if current:
        lookup = v03.current_lookup(matches.get(identifier), concepts, bundle, fallback=allow_legacy_fallback(version))
    elif identifier in matches:
        lookup = {"outcome": "found", "id": identifier, "trail": [identifier]}
    else:
        lookup = {"outcome": "missing", "id": None, "trail": []}
    result = {"requested": identifier, "current": current, "lookup": lookup, "concept": None}
    if lookup["id"] is not None:
        path = matches[lookup["id"]]
        doc = concepts[path]
        state = _v03_concept_state(path, concepts, bundle, now)
        result["concept"] = {
            "id": lookup["id"], "path": path.relative_to(bundle).as_posix(), **state,
            "metadata": doc.frontmatter, "body": doc.body,
        }
    return result


def generate_visualization(
    bundle: Path,
    out_path: Path,
    *,
    bundle_name: str | None = None,
    now: datetime | None = None,
) -> dict[str, int]:
    """Walk an OKF bundle and write a single self-contained interactive HTML visualization."""
    bundle = Path(bundle).resolve()
    out_path = Path(out_path)
    if not bundle.is_dir():
        raise FileNotFoundError(f"Bundle directory not found: {bundle}")

    nodes: list[dict[str, Any]] = []
    bodies: dict[str, str] = {}
    links_by_id: dict[str, list[str]] = {}
    body_links: dict[str, dict] = {}
    types_set: set[str] = set()
    version = declared_version(root_text(bundle))
    modern = modern_format(version)
    concepts = read_viewer_documents(bundle, version)

    for md_path, doc in concepts.items():
        fm = doc.frontmatter or {}
        concept_id = md_path.relative_to(bundle).with_suffix("").as_posix()
        ctype = str(fm.get("type") or "Unknown")
        types_set.add(ctype)
        raw_tags = fm.get("tags") or []
        tags = [str(t) for t in (raw_tags if isinstance(raw_tags, list) else [raw_tags])]
        generated = fm.get("generated") if isinstance(fm.get("generated"), dict) else {}
        raw_sources = fm.get("sources")
        if isinstance(raw_sources, dict):
            sources = [raw_sources]
        elif isinstance(raw_sources, list):
            sources = [s for s in raw_sources if isinstance(s, dict)]
        else:
            sources = []
        body_text = doc.body or ""
        color = _VIZ_TYPE_PALETTE.get(ctype, _VIZ_DEFAULT_COLOR)
        nodes.append(
            {
                "data": {
                    "id": concept_id,
                    "label": str(fm.get("title") or concept_id),
                    "type": ctype,
                    "description": str(fm.get("description") or ""),
                    "resource": str(fm.get("resource") or ""),
                    "tags": tags,
                    "status": str(fm.get("status") or "stable"),
                    "generated": generated,
                    "verified": normalize_verified(fm),
                    "stale_after": str(fm.get("stale_after") or ""),
                    "sources": sources,
                    "trust_tier": trust_tier(fm),
                    "stale": is_stale(fm, now=now),
                    "color": color,
                    "size": 30 + min(60, len(body_text) // 200),
                }
            }
        )
        bodies[concept_id] = body_text
        if modern:
            nodes[-1]["data"].update(_v03_concept_state(md_path, concepts, bundle, now))
            body_links[concept_id], links_by_id[concept_id] = _v03_graph_links(md_path, doc, bundle, concepts)
        else:
            links_by_id[concept_id] = _extract_bundle_links(body_text, md_path.parent, bundle)

    ids = set(bodies.keys())
    edges: list[dict[str, Any]] = []
    seen_edges: set[tuple[str, str]] = set()
    for cid, targets in links_by_id.items():
        for target in targets:
            if (not modern and target == cid) or target not in ids or (cid, target) in seen_edges:
                continue
            seen_edges.add((cid, target))
            edge_id = f"edge:{len(edges)}" if modern else f"{cid}__{target}"
            edges.append({"data": {"id": edge_id, "source": cid, "target": target}})

    graph = {
        "nodes": nodes,
        "edges": edges,
        "bodies": bodies,
        "types": sorted(types_set),
        "palette": _VIZ_TYPE_PALETTE,
    }
    if modern:
        graph["body_links"] = body_links
    name = bundle_name or bundle.name
    replacements = {
        "/*__VIZ_CSS__*/": _VIZ_CSS,
        "/*__VIZ_JS__*/": _viewer_javascript(modern),
        "/*__VIZ_REPLACEMENT__*/\n": '      <p id="detail-replacement" class="muted" hidden></p>\n' if modern else "",
        "__BUNDLE_NAME__": _safe_script_json(name),
        "__BUNDLE_DATA__": _safe_script_json(graph),
    }
    pattern = re.compile("|".join(re.escape(k) for k in replacements))
    html = pattern.sub(lambda m: replacements[m.group(0)], _VIZ_HTML_TEMPLATE)

    out_path.parent.mkdir(parents=True, exist_ok=True)
    out_path.write_text(html, encoding="utf-8", newline="\n")
    return {
        "concepts": len(nodes),
        "edges": len(edges),
        "bytes": len(html.encode("utf-8")),
    }


def summarize_trust_tiers(concepts: dict[Path, OKFDocument], version=None) -> dict[str, int]:
    """Count concepts by the bundle version's trust rules."""
    counts = {"unverified": 0, "machine-confirmed": 0, "human-reviewed": 0}
    rank_trust = v03.trust_tier if modern_format(version) else trust_tier
    for doc in concepts.values():
        tier = rank_trust(doc.frontmatter)
        counts[tier] = counts.get(tier, 0) + 1
    return counts


def check_upstream(bundle, *, strict=False, output_format="text", now=None):
    root = Path(__file__).resolve().parent
    try:
        pin = json.loads((root / "upstream.json").read_bytes())
        if pin["spec_version"] != "0.3":
            raise ValueError("The active upstream pin must declare OKF v0.3")
        for name, record in pin["files"].items():
            if hashlib.sha256((root / name).read_bytes()).hexdigest() != record["sha256"]:
                raise ValueError(f"Pinned upstream file SHA-256 differs: {name}")
        command = [sys.executable, "-B", str(root / "vendor/v03/validate.py"), str(bundle)]
        if strict:
            command.append("--strict")
        if output_format == "json":
            command.append("--json")
        if now is not None:
            command += ["--now", now]
        return subprocess.run(command).returncode
    except (OSError, ValueError, KeyError, TypeError) as exc:
        print(f"Pinned upstream OKF v0.3 check unavailable: {exc}", file=sys.stderr)
        return 2


def main():
    parser = argparse.ArgumentParser()
    sub = parser.add_subparsers(dest="command", required=True)
    check = sub.add_parser("check")
    check.add_argument("--bundle", required=True)
    check.add_argument("--repo-root", default=".")
    check.add_argument("--profile", choices=("spec", "project"), default="project")
    check.add_argument("--format", choices=("text", "json"), default="text")
    check.add_argument("--now", help="Validation clock as an ISO date or offset datetime")
    upstream = sub.add_parser("upstream-check", help="Run the pinned upstream OKF v0.3 validator")
    upstream.add_argument("--bundle", required=True)
    upstream.add_argument("--strict", action="store_true")
    upstream.add_argument("--format", choices=("text", "json"), default="text")
    upstream.add_argument("--now")
    indexes = sub.add_parser("indexes")
    indexes.add_argument("--bundle", required=True)
    indexes.add_argument("--check", action="store_true")
    visualize = sub.add_parser("visualize")
    visualize.add_argument("--bundle", required=True)
    visualize.add_argument("--out", default="build/okf-viz.html")
    visualize.add_argument("--name", default=None)
    visualize.add_argument("--now", help="Freshness clock as an ISO date or offset datetime")
    lookup = sub.add_parser("lookup", help="Read a concept by its bundle-relative ID")
    lookup.add_argument("--bundle", required=True)
    lookup.add_argument("--concept", required=True, help="Exact bundle-relative concept ID without .md")
    lookup.add_argument("--current", action="store_true", help="Follow deprecated concept replacements")
    lookup.add_argument("--format", choices=("text", "json"), default="text")
    lookup.add_argument("--now", help="Freshness clock as an ISO date or offset datetime")
    attest = sub.add_parser("attest")
    attest.add_argument("--concept", required=True)
    attest.add_argument("--receipt", required=True)
    attest.add_argument("--bundle", default=None)
    attest.add_argument("--claimed-value", default=None)
    attest.add_argument("--tolerance", type=float, default=None)
    attest.add_argument("--attester-sha256", help="SHA-256 of the independently reviewed Python attester")
    attest.add_argument("--run-record", help="Detached authoritative run record")
    attest.add_argument("--run-record-sha256", help="SHA-256 taken from the independent run authority")
    attest.add_argument("--format", choices=("text", "json"), default="text")
    args = parser.parse_args()

    if args.command == "attest":
        concept_path = Path(args.concept)
        receipt_path = Path(args.receipt)
        if not concept_path.is_file():
            print(f"Missing concept: {concept_path}", file=sys.stderr)
            return 2
        if not receipt_path.is_file():
            print(f"Missing receipt: {receipt_path}", file=sys.stderr)
            return 2
        bundle_dir = Path(args.bundle).resolve() if args.bundle else None
        result = attest_concept(
            concept_path,
            receipt_path,
            bundle=bundle_dir,
            claimed_value=args.claimed_value,
            tolerance=args.tolerance,
            attester_sha256=args.attester_sha256,
            run_record=args.run_record,
            run_record_sha256=args.run_record_sha256,
        )
        if args.format == "json":
            print(json.dumps(result, indent=2))
        else:
            status = "PASS" if result["attested"] else "FAIL"
            print(f"OKF attest [{status}]: {result['concept']}")
            if result["attested"] and result.get("reason"):
                print(result["reason"])
            for reason in result["reasons"]:
                print(f"  - {reason}")
        return 0 if result["attested"] else 1

    bundle = Path(args.bundle).resolve()
    if not bundle.is_dir():
        print(f"Missing bundle: {bundle}", file=sys.stderr)
        return 2

    if args.command == "upstream-check":
        return check_upstream(bundle, strict=args.strict, output_format=args.format, now=args.now)

    now_value = getattr(args, "now", None)
    now = v03.parse_instant(now_value)
    if now_value is not None and now is None:
        parser.error("--now requires an ISO date or offset datetime")

    if args.command == "visualize":
        stats = generate_visualization(bundle, Path(args.out), bundle_name=args.name, now=now)
        print(
            f"Generated OKF visualization: {args.out} "
            f"({stats['concepts']} concepts, {stats['edges']} edges, {stats['bytes']} bytes)"
        )
        return 0

    if args.command == "lookup":
        result = lookup_concept(bundle, args.concept, current=args.current, now=now)
        if args.format == "json":
            print(json.dumps(result, default=str, indent=2))
        else:
            outcome = result["lookup"]["outcome"].replace("_", " ")
            print(f"OKF lookup for {args.concept}: {outcome}")
            if result["concept"]:
                concept = result["concept"]
                print(f"{concept['id']} ({concept['status']}, {concept['trust_tier']}, {concept['freshness']})")
                print(concept["body"])
        return 0 if result["concept"] else 1

    version = declared_version(root_text(bundle))
    issues, concepts = inspect(bundle, Path(getattr(args, "repo_root", ".")).resolve(), getattr(args, "profile", "spec"), now=now)
    if args.command == "indexes":
        stale = []
        dirs = {bundle, *(path.parent for path in concepts)}
        if modern_format(version):
            dirs.update(parent for path in concepts for parent in path.parents if parent.is_relative_to(bundle))
        for directory in sorted(dirs):
            target = directory / "index.md"
            if target.is_symlink() or not target.resolve().is_relative_to(bundle):
                print(f"Invalid index output path: {target}", file=sys.stderr)
                return 2
            try:
                expected = render_index(bundle, directory, concepts)
            except (OSError, ValueError, yaml.YAMLError) as exc:
                print(f"Unable to render index {target}: {exc}", file=sys.stderr)
                return 1
            current = None
            if target.exists():
                if directory == bundle and modern_format(version):
                    current = target.read_bytes().decode("utf-8")
                else:
                    current = target.read_text(encoding="utf-8")
                    expected = expected.replace("\r\n", "\n")
            if current != expected:
                stale.append(target.relative_to(bundle).as_posix())
                if not args.check: target.write_text(expected, encoding="utf-8", newline="\n")
        if stale: print(("Stale" if args.check else "Updated") + " indexes: " + ", ".join(stale))
        return int(bool(stale) and args.check)
    failures = issues["core"] + (issues["optional"] + issues["project"] if args.profile == "project" else [])
    if args.format == "json":
        print(
            json.dumps(
                {
                    "profile": args.profile,
                    "diagnostics": issues,
                    "trust_tiers": summarize_trust_tiers(concepts, version),
                },
                indent=2,
            )
        )
    else:
        for section, entries in issues.items():
            for entry in entries: print(f"{section}: {entry['path']}: {entry['message']}")
        print(f"OKF {args.profile}: {len(concepts)} concepts, {len(failures)} failures")
    return int(bool(failures))


if __name__ == "__main__":
    sys.exit(main())

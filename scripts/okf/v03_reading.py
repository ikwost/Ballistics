"""OKF v0.3 timestamps, provenance, and repository-independent path resolution."""
from __future__ import annotations

import os
import re
from datetime import date, datetime, time, timezone
from pathlib import Path
from typing import NamedTuple
from urllib.parse import unquote, urlsplit

from vendor.document import normalize_verified


def parse_instant(value):
    if isinstance(value, date) and not isinstance(value, datetime):
        return datetime.combine(value, time(), timezone.utc)
    if isinstance(value, str):
        try:
            if re.fullmatch(r"\d{4}-\d{2}-\d{2}", value):
                return parse_instant(date.fromisoformat(value))
            if re.fullmatch(r"\d{4}-\d{2}-\d{2}[Tt]\d{2}:\d{2}:\d{2}(?:\.\d+)?(?:[Zz]|[+-]\d{2}:\d{2})", value):
                value = datetime.fromisoformat(value.removesuffix("z") + "Z" if value.endswith("z") else value)
        except ValueError:
            return None
    if isinstance(value, datetime) and value.utcoffset() is not None:
        return value
    return None


def valid_actor(value):
    return isinstance(value, str) and bool(re.fullmatch(r"(?:[^\s/:]+/\S+|[A-Za-z][A-Za-z0-9+.-]*:\S+)", value))


def verification_history(metadata):
    generation = metadata.get("generated")
    boundary = parse_instant(generation.get("at")) if isinstance(generation, dict) else None
    states = []
    for event in normalize_verified(metadata):
        instant = parse_instant(event.get("at"))
        if not valid_actor(event.get("by")) or instant is None:
            state = "invalid"
        elif empty(generation):
            state = "current"
        elif boundary is None:
            state = "unknown"
        else:
            state = "current" if instant >= boundary else "historical"
        states.append((event, state))
    return states


def trust_tier(metadata):
    current = [event for event, state in verification_history(metadata) if state == "current"]
    if any(event["by"].startswith("human:") for event in current):
        return "human-reviewed"
    return "machine-confirmed" if current else "unverified"


def freshness(metadata, now=None):
    raw = metadata.get("stale_after")
    if empty(raw):
        return "unspecified"
    expiry = parse_instant(raw)
    if expiry is None:
        return "malformed"
    return "stale" if (now or datetime.now(timezone.utc)) >= expiry else "fresh"


def empty(value):
    return value is None or value == "" or value == []


def items(value):
    if empty(value):
        return []
    return value if isinstance(value, list) else [value]


def source_entries(metadata):
    return items(metadata.get("sources"))


def path_fields(metadata):
    for field in ("resource", "computation", "superseded_by"):
        if field in metadata and (field != "superseded_by" or metadata.get("status") == "deprecated"):
            yield field, metadata[field]
    for field in ("executor", "attester"):
        value = metadata.get(field)
        if isinstance(value, dict) and "resource" in value:
            yield field, value["resource"]
    for source in source_entries(metadata):
        if isinstance(source, dict) and "resource" in source:
            yield "source", source["resource"]


class Reference(NamedTuple):
    kind: str
    path: Path | None = None
    fragment: str = ""


def _within_boundary(anchor, lexical_boundary, resolved_boundary):
    lexical = Path(os.path.abspath(anchor))
    if lexical.is_relative_to(lexical_boundary):
        return lexical
    try:
        return lexical_boundary / Path(anchor).resolve().relative_to(resolved_boundary)
    except (OSError, ValueError):
        return lexical


def _exact_reference(candidate, boundary, fragment, *, resolved_boundary=None):
    # Keep lexical spelling until each path element has been matched exactly.
    # An in-tree link is allowed, with containment checked before moving onward.
    candidate = Path(os.path.abspath(candidate))
    boundary = Path(os.path.abspath(boundary))
    resolved_boundary = resolved_boundary or boundary.resolve()
    try:
        relative = candidate.relative_to(boundary)
        current = boundary
        for part in relative.parts:
            current = next((child for child in current.iterdir() if child.name == part), None)
            if current is None:
                return Reference("unresolved")
            if not current.resolve(strict=True).is_relative_to(resolved_boundary):
                return Reference("external")
        return Reference("local", candidate, fragment)
    except ValueError:
        return Reference("external")
    except (OSError, RuntimeError):
        return Reference("unresolved")


def resolve_reference(resource, document, bundle, *, boundary=None, fallback=False, scope=False):
    """Resolve a path inside the selected reader boundary, without opening targets."""
    if not isinstance(resource, str) or not resource:
        return Reference("unresolved")
    try:
        parsed = urlsplit(resource)
        if parsed.scheme or parsed.netloc:
            return Reference("external")
        decoded = unquote(parsed.path, errors="strict")
        fragment = unquote(parsed.fragment, errors="strict")
    except ValueError:
        return Reference("unresolved")

    if "\\" in decoded or ":" in decoded or any(ord(char) < 32 for char in decoded):
        return Reference("unresolved")
    lexical_boundary = Path(os.path.abspath(boundary or bundle))
    resolved_boundary = lexical_boundary.resolve()
    bundle = _within_boundary(bundle, lexical_boundary, resolved_boundary)
    document = _within_boundary(document, lexical_boundary, resolved_boundary)
    if not decoded:
        candidate = document
    elif decoded.startswith("/"):
        candidate = bundle / decoded.lstrip("/")
    else:
        candidate = _within_boundary(document.parent, lexical_boundary, resolved_boundary) / decoded
    result = _exact_reference(candidate, lexical_boundary, fragment, resolved_boundary=resolved_boundary)
    if result.kind != "unresolved":
        return result
    if fallback and decoded and not decoded.startswith("/"):
        alternative = _exact_reference(bundle / decoded, lexical_boundary, fragment, resolved_boundary=resolved_boundary)
        if alternative.kind != "unresolved":
            return alternative
    if scope and " " in decoded and "/" not in decoded and not Path(decoded).suffix:
        return Reference("scope")
    return result


def concept_id(path, bundle):
    return path.relative_to(bundle).with_suffix("").as_posix()


def status(metadata):
    value = metadata.get("status")
    return "stable" if empty(value) else value


def current_lookup(path, concepts, bundle, *, fallback=False):
    """Resolve a current concept without removing historical concept IDs."""
    trail = []
    seen = set()
    while path in concepts:
        identity = concept_id(path, bundle)
        trail.append(identity)
        if identity in seen:
            return {"outcome": "cycle", "id": None, "trail": trail}
        seen.add(identity)

        metadata = concepts[path].frontmatter
        lifecycle = status(metadata)
        if lifecycle in ("stable", "draft"):
            outcome = "found" if len(trail) == 1 else "replaced"
            return {"outcome": outcome, "id": identity, "trail": trail}
        if lifecycle != "deprecated":
            return {"outcome": "not_current", "id": None, "trail": trail}

        replacement = metadata.get("superseded_by")
        if empty(replacement):
            return {"outcome": "no_replacement", "id": None, "trail": trail}
        target = resolve_reference(replacement, path, bundle, fallback=fallback)
        if target.kind != "local" or target.path not in concepts:
            return {"outcome": "missing_replacement", "id": None, "trail": trail, "resource": replacement}
        path = target.path
    return {"outcome": "missing", "id": None, "trail": trail}

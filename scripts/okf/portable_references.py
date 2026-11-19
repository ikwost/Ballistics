"""Positioned OKF path fields and Markdown references for portable projection."""
from __future__ import annotations

from dataclasses import dataclass
from typing import NamedTuple

import yaml

from document_format import CoreLoader, frontmatter, split_frontmatter
from markdown_links import markdown_references


class Reference(NamedTuple):
    field: str
    value: str
    start: int
    end: int
    source_id: str | None = None


@dataclass(frozen=True)
class Document:
    raw: str
    references: list[Reference]
    version: Reference | None
    is_concept: bool


def _mapping(node):
    if not isinstance(node, yaml.nodes.MappingNode):
        return {}
    return {key.value: value for key, value in node.value if isinstance(key, yaml.nodes.ScalarNode)}


def _string(node):
    return node.value if isinstance(node, yaml.nodes.ScalarNode) and node.tag == "tag:yaml.org,2002:str" else None


def _empty(node):
    return node is None or node.tag == "tag:yaml.org,2002:null" or node.value in ("", [])


def parse_document(data, name):
    raw = data.decode("utf-8")
    if raw.startswith("\ufeff"):
        raise ValueError(f"UTF-8 BOM in {name}")
    header, metadata, body = split_frontmatter(raw)
    parsed = frontmatter(raw, strict=True, version="0.3")
    fields = _mapping(yaml.compose(metadata, Loader=CoreLoader)) if header else {}
    has_alias = header and any(isinstance(event, yaml.AliasEvent) for event in yaml.parse(metadata, Loader=CoreLoader))
    prefix_length = raw.index("\n") + 1 if header else 0
    references = []
    root_index = name == "index.md"
    version = None

    def scalar(field, node, source_id=None):
        if _empty(node):
            return None
        value = _string(node)
        if value is None:
            raise ValueError(f"{name}: {field} must be a string")
        if has_alias or node.style not in (None, "'", '"'):
            raise ValueError(f"{name}: {field} needs a direct single-line scalar")
        start = prefix_length + node.start_mark.index
        end = prefix_length + node.end_mark.index
        if node.style:
            if raw[start] != node.style or raw[end - 1] != node.style:
                raise ValueError(f"{name}: {field} has a tag or anchor on the path value")
            start += 1
            end -= 1
        if raw[start:end] != value or "\n" in value or "\r" in value:
            raise ValueError(f"{name}: {field} uses an unsupported scalar spelling")
        return Reference(field, value, start, end, source_id)

    if root_index:
        version = scalar("okf_version", fields.get("okf_version"))
        license_ref = scalar("license", fields.get("license"))
        if license_ref:
            references.append(license_ref)
    if name.rsplit("/", 1)[-1] not in ("index.md", "log.md"):
        for field in ("resource", "computation", "superseded_by", "executor", "attester"):
            node = fields.get(field)
            if field in ("executor", "attester"):
                node = _mapping(node).get("resource")
            item = scalar(field, node)
            if item:
                references.append(item)
        sources = fields.get("sources")
        if isinstance(sources, yaml.nodes.SequenceNode):
            entries = sources.value
        elif isinstance(sources, yaml.nodes.MappingNode):
            entries = [sources]
        elif _empty(sources):
            entries = []
        else:
            raise ValueError(f"{name}: sources must be a mapping or list")
        for source in entries:
            record = _mapping(source)
            item = scalar("sources.resource", record.get("resource"), _string(record.get("id")))
            if item:
                references.append(item)
            else:
                raise ValueError(f"{name}: sources entry has no resource")
    body_offset = len(raw) - len(body)
    for found in markdown_references(body):
        references.append(Reference("markdown." + found.kind, found.value, body_offset + found.start, body_offset + found.end))
    type_value = parsed.frontmatter.get("type")
    visible = not any(part.startswith(".") for part in name.split("/"))
    is_concept = (visible and name.rsplit("/", 1)[-1] not in ("index.md", "log.md")
                  and isinstance(type_value, str) and bool(type_value.strip()))
    return Document(raw, references, version, is_concept)


def replace_spans(raw, replacements):
    pieces = []
    at = 0
    for (start, end), value in sorted(replacements.items()):
        if not at <= start <= end <= len(raw):
            raise ValueError("overlapping or invalid destination spans")
        pieces.extend((raw[at:start], value))
        at = end
    pieces.append(raw[at:])
    return "".join(pieces)

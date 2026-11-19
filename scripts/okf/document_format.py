"""Local readers for OKF v0.2 and v0.3 frontmatter."""
from __future__ import annotations

import re

import yaml

from vendor.document import OKFDocument, OKFDocumentError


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


class CoreLoader(UniqueLoader):
    """YAML 1.2 core schema for OKF v0.3."""

    yaml_implicit_resolvers = {}
    yaml_constructors = {
        tag: constructor for tag, constructor in UniqueLoader.yaml_constructors.items()
        if tag is None or tag.rsplit(":", 1)[-1] in {"null", "bool", "int", "float", "str", "seq", "map"}
    }


for name, pattern, initials in (
    ("null", r"^(?:null|Null|NULL|~|)$", "nN~"),
    ("bool", r"^(?:true|True|TRUE|false|False|FALSE)$", "tTfF"),
    ("int", r"^(?:[-+]?[0-9]+|0o[0-7]+|0x[0-9a-fA-F]+)$", "+-0123456789"),
    ("float", r"^(?:[-+]?(?:\.[0-9]+|[0-9]+(?:\.[0-9]*)?)(?:[eE][-+]?[0-9]+)?"
              r"|[-+]?\.(?:inf|Inf|INF)|\.(?:nan|NaN|NAN))$", "+-.0123456789"),
):
    CoreLoader.add_implicit_resolver(f"tag:yaml.org,2002:{name}", re.compile(pattern), list(initials) + ([""] if name == "null" else []))


def _core_int(loader, node):
    raw = loader.construct_scalar(node)
    base = 8 if raw.startswith("0o") else 16 if raw.startswith("0x") else 10
    return int(raw, base)


CoreLoader.add_constructor("tag:yaml.org,2002:int", _core_int)


def split_frontmatter(raw):
    """Return the original delimited header, YAML text, and remaining body."""
    start = re.match(r"\A---\r?\n", raw)
    if not start:
        return "", "", raw
    end = re.compile(r"(?m)^---(?:\r?\n|\Z)").search(raw, start.end())
    if end is None:
        raise OKFDocumentError("Unterminated YAML frontmatter block")
    return raw[:end.end()], raw[start.end():end.start()], raw[end.end():]


def modern_format(version):
    """Use v0.3 reading rules for v0.3 or a later declared version."""
    fields = str(version).split(".")
    return len(fields) == 2 and all(field.isascii() and field.isdigit() for field in fields) and tuple(map(int, fields)) >= (0, 3)


def allow_legacy_fallback(version):
    return version is None or version in ("0.0", "0.1", "0.2")


def declared_version(raw):
    """Read only the root version to select the loader for a bundle."""
    try:
        _, metadata, _ = split_frontmatter(raw)
        node = yaml.compose(metadata, Loader=CoreLoader)
        if isinstance(node, yaml.nodes.MappingNode):
            return next((value.value for key, value in node.value
                         if isinstance(key, yaml.nodes.ScalarNode) and key.value == "okf_version"
                         and isinstance(value, yaml.nodes.ScalarNode)), None)
    except (OKFDocumentError, yaml.YAMLError):
        return None
    return None


def root_text(bundle):
    """Read the root index only when its resolved path stays inside the bundle."""
    path = bundle / "index.md"
    try:
        if path.resolve(strict=True).is_relative_to(bundle.resolve()):
            return path.read_bytes().decode("utf-8-sig")
    except (OSError, UnicodeError):
        pass
    return ""


def frontmatter(raw, strict, version=None):
    if not modern_format(version):
        doc = OKFDocument.parse(raw)
        if strict:
            lines = raw.splitlines()
            if lines and lines[0] == "---":
                end = lines.index("---", 1)
                yaml.load("\n".join(lines[1:end]), Loader=UniqueLoader)
        return doc

    header, metadata, body = split_frontmatter(raw)
    if not header:
        if raw.splitlines() and raw.splitlines()[0].strip() == "---":
            raise OKFDocumentError("YAML frontmatter delimiter must be exactly ---")
        return OKFDocument({}, body)
    data = yaml.load(metadata, Loader=CoreLoader)
    if data is None:
        data = {}
    if not isinstance(data, dict):
        raise OKFDocumentError("Frontmatter must be a YAML mapping")
    return OKFDocument(data, body.lstrip("\r\n"))

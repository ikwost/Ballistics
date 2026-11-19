"""Detached historical registrations for portable OKF projections."""
from __future__ import annotations

import hashlib
import json
import re
from dataclasses import dataclass


_SHA256 = re.compile(r"[0-9a-f]{64}")
_OBJECT_ID = re.compile(r"[0-9a-f]{40}|[0-9a-f]{64}")


def _unique(pairs):
    fields = {}
    for key, value in pairs:
        if key in fields:
            raise ValueError(f"duplicate historical registration field: {key}")
        fields[key] = value
    return fields


def _rows(values, fields, label, *, alternate=None):
    if not isinstance(values, list):
        raise ValueError(f"historical {label} must be a list")
    for row in values:
        if not isinstance(row, dict) or row.keys() not in (fields, alternate):
            raise ValueError(f"invalid historical {label} fields")
        for field, value in row.items():
            if field in ("bytes", "ordinal"):
                if type(value) is not int or value < (1 if field == "ordinal" else 0):
                    raise ValueError(f"invalid historical {label} {field}")
            elif not isinstance(value, str) or not value.strip():
                raise ValueError(f"historical {label} {field} must be a nonempty string")
            elif field in ("blob", "documentBlob") and not _OBJECT_ID.fullmatch(value):
                raise ValueError(f"invalid historical {label} Git blob")
            elif field == "sha256" and not _SHA256.fullmatch(value):
                raise ValueError(f"invalid historical {label} SHA-256")
        yield row


@dataclass(frozen=True)
class HistoricalRegistry:
    digest: str
    mapping: str
    frozen: dict[str, dict]
    records: dict[str, dict]
    bindings: dict[tuple[str, int], dict]

    @classmethod
    def read(cls, raw, *, pin, revision, tree):
        digest = hashlib.sha256(raw).hexdigest()
        if digest != pin:
            raise ValueError("detached historical registration SHA-256 differs from policy")
        value = json.loads(raw, object_pairs_hook=_unique)
        required = {"schema", "revision", "tree", "mapping", "frozen", "records", "bindings"}
        if not isinstance(value, dict) or value.keys() != required or type(value["schema"]) is not int or value["schema"] != 1:
            raise ValueError("invalid detached historical registration schema")
        if value["revision"] != revision or value["tree"] != tree:
            raise ValueError("historical registration revision or tree differs from the selected source")
        if not isinstance(value["mapping"], str) or not value["mapping"].strip():
            raise ValueError("historical registration must name a candidate identity map")

        frozen = {}
        for row in _rows(value["frozen"], {"document", "blob", "sha256", "bytes", "destination"}, "frozen view"):
            if row["document"] in frozen:
                raise ValueError(f"duplicate frozen view: {row['document']}")
            frozen[row["document"]] = row
        records = {}
        identities = set()
        record_fields = {"id", "registration", "container", "member", "sha256", "bytes", "destination"}
        git_fields = record_fields | {"storagePath", "blob"}
        for row in _rows(value["records"], git_fields, "payload record", alternate=record_fields | {"provider"}):
            if "provider" in row and (row["provider"] != "H01" or row["registration"] != "H01"):
                raise ValueError(f"unknown historical archive provider: {row['id']}")
            identity = (row["registration"], row["container"], row["member"])
            if row["id"] in records or identity in identities:
                raise ValueError(f"duplicate historical payload identity: {row['id']}")
            records[row["id"]] = row
            identities.add(identity)
        bindings = {}
        binding_fields = {"document", "documentBlob", "ordinal", "field", "literal", "gitPath", "recordId"}
        for row in _rows(value["bindings"], binding_fields, "occurrence binding"):
            key = (row["document"], row["ordinal"])
            if key in bindings or row["recordId"] not in records:
                raise ValueError(f"duplicate occurrence binding or missing record: {key}")
            bindings[key] = row
        if {row["recordId"] for row in bindings.values()} != records.keys():
            raise ValueError("historical registration has unbound payload records")
        return cls(digest, value["mapping"], frozen, records, bindings)

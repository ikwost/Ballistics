"""Build or verify a local offline OKF v0.3 candidate from a pinned Git tree.

Schema 1 policy fields are revision (full commit ID), bundle (Git directory),
audience, files (exact bundle-relative members), and copies (gitPath,
destination, and sha256 for each checkout dependency). The optional scopes
and frozen fields list literal descriptions and files requiring byte preservation.
historicalRegistrySha256 binds a detached historical registration.
An H01 archive record additionally requires h01QualificationSha256 and the
detached native qualification for the selected revision.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import posixpath
import re
import sys
import tempfile
import unicodedata
import zipfile
from contextlib import contextmanager
from dataclasses import dataclass, replace
from pathlib import Path
from urllib.parse import quote, unquote, urlsplit

import yaml

from check_change_selection import git, git_files
from document_format import allow_legacy_fallback
from h01_archive import Qualification, open_member_stream
from okf import anchors_from_lines
from portable_history import HistoricalRegistry
from portable_io import BLOCK_BYTES, GitBatch, file_chunks, measure
from portable_references import parse_document, replace_spans


PRODUCER_VERSION = 1
_OBJECT_ID = re.compile(r"[0-9a-f]{40}|[0-9a-f]{64}")
_SHA256 = re.compile(r"[0-9a-f]{64}")
_LFS_PREFIX = b"version https://git-lfs.github.com/spec/v1"
_LFS_POINTER = re.compile(rb"version https://git-lfs.github.com/spec/v1\r?\noid sha256:([0-9a-f]{64})\r?\nsize (\d+)\r?\n?")
_DEVICES = re.compile(r"CON|PRN|AUX|NUL|COM[1-9¹²³]|LPT[1-9¹²³]", re.I)
_SPDX = re.compile(r"[A-Za-z0-9.+-]+(?: (?:AND|OR|WITH) [A-Za-z0-9.+-]+)*")


def sha256(data):
    return hashlib.sha256(data).hexdigest()


def member_parts(name, *, portable=True):
    if not isinstance(name, str) or "\\" in name:
        raise ValueError(f"invalid relative member path: {name!r}")
    parts = name.split("/")
    if any(part in ("", ".", "..") or any(ord(char) < 32 for char in part) for part in parts):
        raise ValueError(f"invalid relative member path: {name!r}")
    if portable and any(part.endswith((".", " ")) or _DEVICES.fullmatch(part.split(".")[0])
                        or any(char in '<>:"|?*' for char in part) for part in parts):
        raise ValueError(f"path is not portable across Windows and Linux: {name!r}")
    return parts


def directories(names):
    result = set()
    for name in names:
        parts = name.split("/")
        result.update("/".join(parts[:i]) for i in range(1, len(parts)))
    return result


def validate_members(names):
    entries = {}
    for name in names:
        parts = member_parts(name)
        for i in range(1, len(parts) + 1):
            spelling = "/".join(parts[:i])
            key = unicodedata.normalize("NFC", spelling).casefold()
            is_file = i == len(parts)
            previous = entries.get(key)
            if previous is not None and (previous != (spelling, is_file) or is_file):
                raise ValueError(f"duplicate, case, or file/directory collision: {previous[0]} and {spelling}")
            entries[key] = (spelling, is_file)


def _unique_json(pairs):
    output = {}
    for key, value in pairs:
        if key in output:
            raise ValueError(f"duplicate policy key: {key}")
        output[key] = value
    return output


@dataclass(frozen=True)
class Policy:
    revision: str
    bundle: str
    audience: str
    files: frozenset
    copies: dict
    scopes: frozenset
    frozen: frozenset
    historical_pin: str | None
    h01_pin: str | None
    digest: str

    @classmethod
    def read(cls, raw):
        policy = json.loads(raw, object_pairs_hook=_unique_json)
        required = {"schema", "revision", "bundle", "audience", "files", "copies"}
        optional = {"scopes", "frozen", "historicalRegistrySha256", "h01QualificationSha256"}
        if (not isinstance(policy, dict) or not required <= policy.keys()
                or policy.keys() - required - optional
                or type(policy["schema"]) is not int or policy["schema"] != 1):
            raise ValueError("invalid portable policy schema")
        if not isinstance(policy["revision"], str) or not _OBJECT_ID.fullmatch(policy["revision"]):
            raise ValueError("policy revision must be a full lowercase Git commit ID")
        member_parts(policy["bundle"], portable=False)
        if not isinstance(policy["audience"], str) or not policy["audience"].strip():
            raise ValueError("policy must name its intended audience")
        for field in ("files", "copies", "scopes", "frozen"):
            if not isinstance(policy.get(field, []), list):
                raise ValueError(f"policy {field} must be a list")
        files = policy["files"]
        if "index.md" not in files:
            raise ValueError("policy must include the bundle root index.md")
        if any(not isinstance(scope, str) or not scope.strip() for scope in policy.get("scopes", [])):
            raise ValueError("policy scopes must be literal nonempty strings")
        copies = {}
        for record in policy["copies"]:
            if not isinstance(record, dict) or set(record) != {"gitPath", "destination", "sha256"}:
                raise ValueError("invalid offline copy record")
            source, destination, digest = (record[key] for key in ("gitPath", "destination", "sha256"))
            member_parts(source, portable=False)
            member_parts(destination)
            if (not isinstance(digest, str) or not _SHA256.fullmatch(digest) or source in copies
                    or source.startswith(policy["bundle"] + "/") or destination.casefold().endswith(".md")):
                raise ValueError(f"invalid or duplicate offline copy: {source}")
            copies[source] = (destination, digest)
        validate_members([*files, *(record[0] for record in copies.values())])
        frozen = policy.get("frozen", [])
        if any(not isinstance(path, str) or path not in files for path in frozen):
            raise ValueError("frozen inputs must be listed bundle files")
        pin = policy.get("historicalRegistrySha256")
        if pin is not None and (not isinstance(pin, str) or not _SHA256.fullmatch(pin)):
            raise ValueError("historical registry pin must be a lowercase SHA-256")
        h01_pin = policy.get("h01QualificationSha256")
        if h01_pin is not None and (pin is None or not isinstance(h01_pin, str) or not _SHA256.fullmatch(h01_pin)):
            raise ValueError("H01 qualification requires a historical registry pin and a lowercase SHA-256")
        return cls(policy["revision"], policy["bundle"], policy["audience"], frozenset(files), copies,
                   frozenset(policy.get("scopes", [])), frozenset(frozen), pin, h01_pin, sha256(raw))


@dataclass(frozen=True)
class Payload:
    blob: str
    digest: str
    size: int
    lfs: bool

    @classmethod
    def read(cls, reader, entry, *, capture=False):
        if entry.mode not in ("100644", "100755"):
            raise ValueError(f"unsupported Git file mode {entry.mode}")
        if not _OBJECT_ID.fullmatch(entry.oid):
            raise ValueError(f"invalid Git object ID: {entry.oid}")
        captured = [] if capture else None

        def blocks():
            for block in reader.chunks(entry.oid):
                if captured is not None:
                    captured.append(block)
                yield block

        observed = measure(blocks(), prefix_size=1024)
        if observed.prefix.startswith(_LFS_PREFIX):
            pointer = _LFS_POINTER.fullmatch(observed.prefix) if observed.size == len(observed.prefix) else None
            if not pointer:
                raise ValueError(f"unsupported LFS pointer {entry.oid}")
            return cls(entry.oid, pointer[1].decode("ascii"), int(pointer[2]), True), None
        return cls(entry.oid, observed.digest, observed.size, False), b"".join(captured) if capture else None

    def _chunks(self, reader, lfs_root):
        if not self.lfs:
            return reader.chunks(self.blob)
        if lfs_root is None:
            raise ValueError(f"LFS payload unavailable: {self.digest}")
        path = lfs_root / self.digest
        if path.is_symlink() or path.is_junction() or not path.is_file() or path.name not in {child.name for child in lfs_root.iterdir()}:
            raise ValueError(f"LFS payload unavailable: {self.digest}")
        return file_chunks(path)

    def _verified(self, observed):
        if (observed.size != self.size or observed.digest != self.digest
                or (self.lfs and observed.prefix.startswith(_LFS_PREFIX))):
            raise ValueError(f"payload does not match expected SHA-256 and size: {self.digest}")
        return observed

    def write(self, reader, lfs_root, stream):
        return self._verified(measure(self._chunks(reader, lfs_root), destination=stream, prefix_size=len(_LFS_PREFIX)))

    def verify_file(self, path):
        return self._verified(measure(file_chunks(path), prefix_size=len(_LFS_PREFIX)))


@dataclass(frozen=True)
class H01Payload:
    qualification: Qualification
    archive: Payload
    descriptor: dict

    @property
    def digest(self):
        return self.descriptor["sha256"]

    @contextmanager
    def open(self, reader, lfs_root):
        with tempfile.SpooledTemporaryFile(max_size=BLOCK_BYTES) as container:
            self.archive.write(reader, lfs_root, container)
            with open_member_stream(self.qualification, container, self.descriptor["member"]) as (_, member):
                yield member

    def write(self, reader, lfs_root, stream):
        with self.open(reader, lfs_root) as member:
            return measure(iter(lambda: member.read(BLOCK_BYTES), b""), destination=stream)

    def verify_file(self, path):
        observed = measure(file_chunks(path))
        if (observed.digest, observed.size) != (self.digest, self.descriptor["bytes"]):
            raise ValueError(f"candidate H01 raw bytes differ from qualified member: {self.descriptor['member']}")
        return observed


@dataclass(frozen=True)
class Target:
    kind: str
    git_path: str | None
    path: str | None
    uri: str
    historical_record: str | None = None
    logical_blob: str | None = None


@dataclass(frozen=True)
class Source:
    policy: Policy
    tree: str
    original: dict
    documents: dict
    source_lines: dict
    targets: dict
    copies: dict
    history: HistoricalRegistry | None
    historical_payloads: dict


def _uri_parts(value):
    location, mark, fragment = value.partition("#")
    path, query_mark, query = location.partition("?")
    return path, query_mark + query, mark + fragment


def _target(policy, names, folders, document, reference, fallback, historical=None):
    value = reference.value
    parsed = urlsplit(value)
    if parsed.scheme or parsed.netloc:
        if historical:
            raise ValueError(f"{document}: historical occurrence must identify a Git path")
        return Target("external", None, None, value)
    _, query, fragment = _uri_parts(value)
    path = unquote(parsed.path, errors="strict")
    if "\\" in path or ":" in path or any(ord(char) < 32 for char in path):
        raise ValueError(f"{document}: invalid local reference {value}")
    source_doc = policy.bundle + "/" + document
    prefix = policy.bundle + "/"
    if not path:
        original = source_doc
    elif path.startswith("/"):
        original = posixpath.normpath(posixpath.join(prefix, path.lstrip("/")))
    else:
        original = posixpath.normpath(posixpath.join(posixpath.dirname(source_doc), path))
    alternative = posixpath.normpath(prefix + path)
    used_fallback = (original not in names and original not in folders and fallback and path
                     and not path.startswith("/") and not reference.field.startswith("markdown.")
                     and (alternative in names or alternative in folders))
    if used_fallback:
        original = alternative
    if historical:
        binding, record = historical
        if original != binding["gitPath"] or original not in names:
            raise ValueError(f"{document}: historical binding differs from the literal Git target")
        destination = record["destination"]
        return Target("copy", original, destination, "/" + quote(destination) + query + fragment,
                      record["id"], names[original].oid)
    if original in names or original in folders:
        if original == policy.bundle or original.startswith(prefix):
            resolved = original.removeprefix(prefix) if original != policy.bundle else ""
            uri = "/" + quote(resolved) + query + fragment if used_fallback else value
            return Target("offline", original, resolved, uri)
        if original not in policy.copies:
            raise ValueError(f"{document}: no approved offline copy for {original}")
        resolved = policy.copies[original][0]
        return Target("copy", original, resolved, "/" + quote(resolved) + query + fragment)
    if reference.field == "sources.resource" and value in policy.scopes:
        return Target("scope", None, None, value)
    if reference.field == "license" and _SPDX.fullmatch(value):
        return Target("scope", None, None, value)
    raise ValueError(f"{document}: unresolved {reference.field}: {value}")


def _h01_payloads(reader, policy, tree, files, original, records, raw):
    if not records:
        if policy.h01_pin is not None or raw is not None:
            raise ValueError("H01 qualification requires an explicitly selected archive record")
        return {}
    if policy.h01_pin is None or raw is None:
        raise ValueError("H01 archive records require a policy-pinned detached qualification")
    qualification = Qualification.read(raw, pin=policy.h01_pin, revision=policy.revision, tree=tree)
    prefix = policy.bundle + "/"
    inputs = {}
    for path, pin in qualification.inputs.items():
        if path not in files:
            raise ValueError(f"qualified H01 Git input unavailable: {path}")
        payload = original[path[len(prefix):]] if path.startswith(prefix) else Payload.read(reader, files[path])[0]
        storage = "git-lfs-payload" if payload.lfs else "git-blob"
        if (payload.blob, payload.digest, payload.size, storage) != (pin["blob"], pin["sha256"], pin["bytes"], pin["storage"]):
            raise ValueError(f"qualified H01 input differs from the selected Git tree: {path}")
        inputs[path] = payload

    archive = inputs[qualification.archive["gitPath"]]
    payloads = {}
    for row in records:
        if row["member"] not in qualification.records:
            raise ValueError(f"H01 member was not qualified: {row['member']}")
        descriptor = qualification.storage_record(row["member"])
        keys = ("container", "member", "sha256", "bytes")
        if any(row[key] != descriptor[key] for key in keys):
            raise ValueError(f"H01 archive or raw member pin differs from the qualification: {row['id']}")
        payloads[row["destination"]] = H01Payload(qualification, archive, {**descriptor, "containerBytes": archive.size})
    return payloads


def _qualify_history(reader, policy, tree, files, original, documents, raw, h01_qualification):
    if raw is None:
        if policy.frozen or policy.historical_pin is not None:
            raise ValueError("frozen document requires a detached historical registration when selected by policy")
        if h01_qualification is not None:
            raise ValueError("H01 qualification requires an explicitly selected archive record")
        return None, {}
    if policy.historical_pin is None:
        raise ValueError("detached historical registration needs a policy pin")
    history = HistoricalRegistry.read(raw, pin=policy.historical_pin, revision=policy.revision, tree=tree)
    if history.frozen.keys() != policy.frozen:
        raise ValueError("registered frozen documents differ from the policy")
    raw_rows = [*history.frozen.values(), *history.records.values()]
    destinations = [row["destination"] for row in raw_rows]
    if any(name.casefold().endswith(".md") for name in destinations) or not history.mapping.casefold().endswith(".json"):
        raise ValueError("historical originals need asset names and the identity map needs a JSON name")
    validate_members([*policy.files, *(record[0] for record in policy.copies.values()), *destinations, history.mapping])

    def require_identity(label, row, payload):
        if (row["blob"], row["sha256"], row["bytes"]) != (payload.blob, payload.digest, payload.size):
            raise ValueError(f"historical bytes or blob differ: {label}")

    h01_records = [row for row in history.records.values() if row.get("provider") == "H01"]
    payloads = _h01_payloads(reader, policy, tree, files, original, h01_records, h01_qualification)
    for name, row in history.frozen.items():
        if name not in documents:
            raise ValueError(f"registered frozen view is not Markdown in the selected bundle: {name}")
        payload = original[name]
        require_identity(name, row, payload)
        payloads[row["destination"]] = payload
    for record_id, row in history.records.items():
        member_parts(row["container"], portable=False)
        member_parts(row["member"], portable=False)
        if row.get("provider") == "H01":
            continue
        storage = row["storagePath"]
        member_parts(storage, portable=False)
        if storage not in files:
            raise ValueError(f"registered raw Git payload unavailable: {record_id}")
        payload, _ = Payload.read(reader, files[storage])
        require_identity(record_id, row, payload)
        payloads[row["destination"]] = payload
    for (document, ordinal), binding in history.bindings.items():
        member_parts(binding["gitPath"], portable=False)
        payload = payloads[history.records[binding["recordId"]]["destination"]]
        if isinstance(payload, H01Payload) and binding["gitPath"] != payload.descriptor["logicalGitPath"]:
            raise ValueError(f"H01 occurrence does not name the qualified logical Git path: {document} occurrence {ordinal}")
        if document not in documents or ordinal > len(documents[document].references):
            raise ValueError(f"registered historical occurrence unavailable: {document} occurrence {ordinal}")
        ref = documents[document].references[ordinal - 1]
        if (binding["documentBlob"], binding["field"], binding["literal"]) != (original[document].blob, ref.field, ref.value):
            raise ValueError(f"historical occurrence pin differs: {document} occurrence {ordinal}")
    return history, payloads


def assess_source(repo, revision, policy, *, historical_registry=None, h01_qualification=None):
    """Derive the projection requirements from Git and the external policy."""
    with GitBatch(repo) as reader:
        return _assess_source(repo, revision, policy, reader, historical_registry, h01_qualification)


def _assess_source(repo, revision, policy, reader, historical_registry, h01_qualification):
    if revision != policy.revision:
        raise ValueError("requested commit differs from the policy commit")
    if git(repo, "rev-parse", "--verify", revision + "^{commit}").strip() != revision:
        raise ValueError(f"immutable Git commit unavailable: {revision}")
    tree = git(repo, "rev-parse", "--verify", revision + "^{tree}").strip()
    if not _OBJECT_ID.fullmatch(tree):
        raise ValueError("invalid Git tree identity")
    files = git_files(repo, revision)
    prefix = policy.bundle + "/"
    selected = {path.removeprefix(prefix): entry for path, entry in files.items() if path.startswith(prefix)}
    if set(selected) != policy.files:
        unexpected = sorted(set(selected) - policy.files)
        missing = sorted(policy.files - set(selected))
        raise ValueError(f"policy and Git bundle membership differ; unapproved {unexpected[:5]}; missing {missing[:5]}")
    original = {}
    documents = {}
    source_lines = {}
    for name, entry in selected.items():
        markdown = name.endswith(".md")
        item, raw = Payload.read(reader, entry, capture=markdown)
        original[name] = item
        if not markdown:
            continue
        if raw is None:
            raise ValueError(f"Markdown LFS inputs need a registered source view: {name}")
        document = parse_document(raw, name)
        source_lines[name] = [document.raw.count("\n", 0, ref.start) + 1 for ref in document.references]
        documents[name] = replace(document, raw="")
        del document, raw
    version = documents["index.md"].version
    if not version or version.value not in ("0.2", "0.3"):
        raise ValueError("root index must declare OKF v0.2 or v0.3")

    history, historical_payloads = _qualify_history(reader, policy, tree, files, original, documents,
                                                    historical_registry, h01_qualification)
    folders = directories(files)
    fallback = allow_legacy_fallback(version.value)
    targets = {}
    for name, doc in documents.items():
        rows = []
        for ordinal, ref in enumerate(doc.references, 1):
            binding = history.bindings.get((name, ordinal)) if history else None
            historical = (binding, history.records[binding["recordId"]]) if binding else None
            rows.append(_target(policy, files, folders, name, ref, fallback, historical))
        targets[name] = rows
    used = {ref.git_path for rows in targets.values() for ref in rows if ref.kind == "copy" and ref.historical_record is None}
    if used != policy.copies.keys():
        raise ValueError(f"unused offline copy selections: {sorted(policy.copies.keys() - used)}")
    copies = {}
    for source, (destination, digest) in policy.copies.items():
        payload, _ = Payload.read(reader, files[source])
        if payload.digest != digest:
            raise ValueError(f"offline copy digest differs from policy: {source}")
        copies[destination] = payload
    return Source(policy, tree, original, documents, source_lines, targets, copies, history, historical_payloads)


def _release_edits(doc, targets):
    replacements = {}
    planned = {}
    for ref, target in zip(doc.references, targets, strict=True):
        span = (ref.start, ref.end)
        if span in planned and planned[span] != target.uri:
            raise ValueError("one shared Markdown destination cannot target distinct historical payloads")
        planned[span] = target.uri
        if target.uri != ref.value:
            replacements[span] = target.uri
    if doc.version and doc.version.value != "0.3":
        replacements[doc.version.start, doc.version.end] = "0.3"
    return replacements


def _validate_anchor(paths, target, uri):
    _, _, fragment = _uri_parts(uri)
    if target is None or not fragment[1:]:
        return
    if target not in paths:
        raise ValueError(f"fragment refers to a directory: {uri}")
    try:
        location = unquote(fragment[1:], errors="strict")
        with paths[target].open(encoding="utf-8-sig") as stream:
            lines = (part for line in stream for part in line.splitlines())
            line_range = re.fullmatch(r"L(\d+)(?:-L(\d+))?", location)
            if line_range:
                first, last = int(line_range[1]), int(line_range[2] or line_range[1])
                if 1 <= first <= last <= sum(1 for _ in lines):
                    return
            elif location in anchors_from_lines(lines):
                return
    except UnicodeError as exc:
        raise ValueError(f"unsupported fragment target: {uri}") from exc
    raise ValueError(f"missing fragment at {target}: {fragment}")


def _validate_references(source, paths):
    checked = set()
    for targets in source.targets.values():
        for target in targets:
            identity = target.path, _uri_parts(target.uri)[2]
            if identity not in checked:
                _validate_anchor(paths, target.path, target.uri)
                checked.add(identity)


def _historical_map(source, observed):
    history = source.history
    frozen = [{**history.frozen[name], "viewSha256": observed[name].digest} for name in sorted(history.frozen)]
    records = []
    for key in sorted(history.records):
        row = history.records[key]
        payload = source.historical_payloads[row["destination"]]
        records.append({**row, "qualifiedArchive": payload.descriptor} if isinstance(payload, H01Payload) else row)
    identity = {
        "schema": 1, "revision": source.policy.revision, "tree": source.tree,
        "registrySha256": history.digest, "frozen": frozen, "records": records,
        "bindings": [history.bindings[key] for key in sorted(history.bindings)],
    }
    return (json.dumps(identity, indent=2, sort_keys=True, ensure_ascii=True) + "\n").encode("utf-8")


def _report(source, observed):
    file_rows = [{"path": path, "sha256": item.digest, "bytes": item.size}
                 for path, item in sorted(observed.items())]
    references = []
    for name, document in sorted(source.documents.items()):
        for index, (ref, target) in enumerate(zip(document.references, source.targets[name], strict=True), 1):
            _, query, fragment = _uri_parts(ref.value)
            if target.historical_record:
                payload = source.historical_payloads[target.path]
            elif target.kind == "copy":
                payload = source.copies[target.path]
            else:
                payload = source.original.get(target.path)
            row = {
                "document": name, "field": ref.field, "ordinal": index, "sourceId": ref.source_id,
                "sourceLine": source.source_lines[name][index - 1],
                "literal": ref.value, "query": query, "fragment": fragment,
                "gitPath": target.git_path, "gitBlob": target.logical_blob or (payload.blob if payload else None),
                "payloadSha256": payload.digest if payload else None, "portable": target.uri,
                "access": target.kind,
            }
            if target.historical_record:
                row["historicalRecord"] = target.historical_record
                if isinstance(payload, H01Payload):
                    row["historicalArchive"] = payload.descriptor
                else:
                    row["historicalPayloadBlob"] = payload.blob
            references.append(row)
    report = {
        "producerVersion": PRODUCER_VERSION,
        "revision": source.policy.revision,
        "tree": source.tree,
        "policySha256": source.policy.digest,
        "audience": source.policy.audience,
        "conceptIds": sorted(name[:-3] for name, doc in source.documents.items() if doc.is_concept),
        "reservedFiles": sorted(name for name in source.documents if name.rsplit("/", 1)[-1] in ("index.md", "log.md")),
        "files": file_rows,
        "packageSha256": sha256(json.dumps(file_rows, separators=(",", ":"), ensure_ascii=True).encode("utf-8")),
        "references": references,
        "counts": {
            "offline": sum(row["access"] in ("copy", "offline") for row in references),
            "checkoutCopies": sum(row["access"] == "copy" and not row["gitPath"].startswith(source.policy.bundle + "/")
                                  for row in references),
            "existingExternal": sum(row["access"] == "external" for row in references),
            "unresolved": 0,
        },
        "externalAccess": "NOT_RUN",
    }
    if source.history:
        report["historicalRegistrySha256"] = source.history.digest
        report["historicalIdentityMap"] = source.history.mapping
    return report


def _extended_path(path):
    if sys.platform != "win32":
        return path
    prefix = "\\\\?\\"
    value = str(path)
    if value.startswith(prefix):
        return path
    if value.startswith("\\\\"):
        return Path(prefix + "UNC\\" + value[2:])
    return Path(prefix + value)


def build_candidate(repo, revision, policy, output, *, lfs_root=None, historical_registry=None, h01_qualification=None):
    leaf = output.parent.resolve(strict=True) / output.name
    input_scope = (repo / policy.bundle).resolve()
    if (leaf == repo or leaf.is_relative_to(repo / ".git") or leaf.is_relative_to(input_scope)
            or (lfs_root is not None and leaf.is_relative_to(lfs_root.resolve()))):
        raise ValueError(f"output overlaps an input: {leaf}")
    if leaf.exists() or leaf.is_symlink() or leaf.is_junction():
        raise ValueError(f"output leaf already exists: {leaf}")
    with tempfile.TemporaryDirectory(prefix=".okf-stage-", dir=_extended_path(leaf.parent)) as scratch:
        stage = Path(scratch) / "candidate"
        stage.mkdir()
        observed = {}
        paths = {}
        with GitBatch(repo) as reader:
            source = _assess_source(repo, revision, policy, reader, historical_registry, h01_qualification)
            expected = source.original | source.copies | source.historical_payloads
            for name, payload in sorted(expected.items()):
                member = stage.joinpath(*name.split("/"))
                member.parent.mkdir(parents=True, exist_ok=True)
                with member.open("xb") as stream:
                    if name in source.documents:
                        document = source.documents[name]
                        raw = b"".join(reader.chunks(payload.blob)).decode("utf-8")
                        data = replace_spans(raw, _release_edits(document, source.targets[name])).encode("utf-8")
                        observed[name] = measure((data,), destination=stream)
                        del raw, data
                    else:
                        observed[name] = payload.write(reader, lfs_root, stream)
                paths[name] = member
        _validate_references(source, paths)
        if source.history:
            member = stage.joinpath(*source.history.mapping.split("/"))
            member.parent.mkdir(parents=True, exist_ok=True)
            with member.open("xb") as stream:
                observed[source.history.mapping] = measure((_historical_map(source, observed),), destination=stream)
        report = _report(source, observed)
        if leaf.exists() or leaf.is_symlink() or leaf.is_junction():
            raise ValueError(f"output leaf already exists: {leaf}")
        stage.rename(_extended_path(leaf))
    return report


def _candidate_members(output):
    if not output.is_dir() or output.is_symlink() or output.is_junction():
        raise ValueError(f"candidate is not an ordinary directory: {output}")
    output = _extended_path(output)
    files = {}
    folders = set()
    pending = [output]
    while pending:
        for path in sorted(pending.pop().iterdir()):
            name = path.relative_to(output).as_posix()
            if path.is_symlink() or path.is_junction():
                raise ValueError(f"linked candidate member: {name}")
            if path.is_dir():
                folders.add(name)
                pending.append(path)
            elif path.is_file():
                files[name] = path
            else:
                raise ValueError(f"unsupported candidate member: {name}")
    validate_members(files)
    return files, folders


def _candidate_target(document, resource):
    decoded = unquote(urlsplit(resource).path, errors="strict")
    if not decoded:
        return document
    target = decoded.lstrip("/") if decoded.startswith("/") else posixpath.join(posixpath.dirname(document), decoded)
    target = posixpath.normpath(target)
    return "" if target == "." else target


def _verify_document(name, original, candidate, targets):
    if original.is_concept != candidate.is_concept:
        raise ValueError(f"{name}: concept membership differs")
    original_masks = {}
    observed_masks = {}
    if original.version:
        if not candidate.version or candidate.version.value != "0.3":
            raise ValueError("candidate root must declare OKF v0.3")
        if original.version.value != "0.3":
            original_masks[original.version.start, original.version.end] = ""
            observed_masks[candidate.version.start, candidate.version.end] = ""

    if len(original.references) != len(candidate.references):
        raise ValueError(f"{name}: reference multiplicity differs")
    for expected, actual, target in zip(original.references, candidate.references, targets, strict=True):
        if (actual.field, actual.source_id, actual.value) != (expected.field, expected.source_id, target.uri):
            raise ValueError(f"{name}: reference differs; expected {target.uri!r}, found {actual.value!r}")
        if target.path is not None and _candidate_target(name, actual.value) != target.path:
            raise ValueError(f"{name}: candidate reference does not resolve to {target.path}: {actual.value}")
        if expected.value != target.uri:
            original_masks[expected.start, expected.end] = ""
            observed_masks[actual.start, actual.end] = ""
    if replace_spans(original.raw, original_masks) != replace_spans(candidate.raw, observed_masks):
        raise ValueError(f"{name}: bytes outside the planned destination and version edits differ")


def verify_candidate(repo, revision, policy, output, *, historical_registry=None, h01_qualification=None, lfs_root=None):
    """Reconcile actual package files and occurrences without a producer report."""
    with GitBatch(repo) as reader:
        source = _assess_source(repo, revision, policy, reader, historical_registry, h01_qualification)
        return _verify_candidate(reader, source, output, lfs_root)


def _verify_candidate(reader, source, output, lfs_root):
    files, folders = _candidate_members(output)
    expected = source.original | source.copies | source.historical_payloads
    members = set(expected)
    if source.history:
        members.add(source.history.mapping)
    expected_folders = directories(members)
    if files.keys() != members or folders != expected_folders:
        raise ValueError(f"candidate file/directory membership differs; missing {sorted(members - files.keys())}; "
                         f"extra {sorted(files.keys() - members)}; folder difference {sorted(folders ^ expected_folders)}")
    observed = {}
    for name, payload in expected.items():
        if name in source.documents:
            raw = b"".join(reader.chunks(payload.blob)).decode("utf-8")
            original = replace(source.documents[name], raw=raw)
            candidate_bytes = files[name].read_bytes()
            actual = parse_document(candidate_bytes, name)
            _verify_document(name, original, actual, source.targets[name])
            observed[name] = measure((candidate_bytes,))
            del raw, original, actual, candidate_bytes
        elif isinstance(payload, H01Payload):
            with payload.open(reader, lfs_root):
                observed[name] = payload.verify_file(files[name])
        else:
            observed[name] = payload.verify_file(files[name])
    _validate_references(source, files)
    if source.history:
        mapping = source.history.mapping
        observed[mapping] = measure(file_chunks(files[mapping]))
        if observed[mapping] != measure((_historical_map(source, observed),)):
            raise ValueError("candidate historical identity map differs from the detached registration and actual views")
    return _report(source, observed)


def _read_detached(path, output, canonical, label):
    if not path:
        return None
    detached = Path(path).resolve(strict=True)
    if detached.is_relative_to(output.resolve()) or detached.is_relative_to(canonical):
        raise ValueError(f"{label} must be detached from the canonical bundle and candidate")
    return detached.read_bytes()


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("command", choices=("build", "verify"))
    parser.add_argument("--repo-root", default=".")
    parser.add_argument("--revision", required=True)
    parser.add_argument("--policy", required=True)
    parser.add_argument("--output", required=True)
    parser.add_argument("--lfs-dir", help="Directory containing materialized payloads named by their SHA-256")
    parser.add_argument("--historical-registry", help="Detached historical registration pinned by the policy")
    parser.add_argument("--h01-qualification", help="Detached native H01 qualification pinned by the policy")
    parser.add_argument("--report", help="Fresh JSON evidence file outside the candidate")
    args = parser.parse_args()
    try:
        repo = Path(args.repo_root).resolve(strict=True)
        output = Path(args.output).absolute()
        report = Path(args.report).resolve() if args.report else None
        if report and (report.is_relative_to(output.resolve()) or report.is_relative_to(repo / ".git")
                       or report.exists() or report.is_symlink()):
            raise ValueError("report needs a fresh path outside the candidate and Git storage")
        policy = Policy.read(Path(args.policy).read_bytes())
        canonical = (repo / policy.bundle).resolve()
        if report and report.is_relative_to(canonical):
            raise ValueError("report overlaps the canonical bundle")
        registry = _read_detached(args.historical_registry, output, canonical, "historical registration")
        qualification = _read_detached(args.h01_qualification, output, canonical, "H01 qualification")
        if args.command == "verify" and args.lfs_dir and policy.h01_pin is None:
            raise ValueError("verification derives expected LFS identity from Git pointers")
        lfs_root = Path(args.lfs_dir).resolve(strict=True) if args.lfs_dir else None
        if args.command == "verify" and lfs_root is not None and lfs_root.is_relative_to(output.resolve()):
            raise ValueError("verification LFS input must be detached from the candidate")
        if args.command == "build":
            result = build_candidate(repo, args.revision, policy, output, lfs_root=lfs_root,
                                     historical_registry=registry, h01_qualification=qualification)
        else:
            result = verify_candidate(repo, args.revision, policy, output, historical_registry=registry,
                                      h01_qualification=qualification, lfs_root=lfs_root)
        if report:
            with report.open("x", encoding="utf-8", newline="\n") as stream:
                json.dump(result, stream, indent=2)
                stream.write("\n")
        print(f"Portable {args.command} PASS: {len(result['files'])} files; {result['packageSha256']}")
        return 0
    except (OSError, UnicodeError, ValueError, yaml.YAMLError, zipfile.BadZipFile) as exc:
        print(f"Portable {args.command} FAIL: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())

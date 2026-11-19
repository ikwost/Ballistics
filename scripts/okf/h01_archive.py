"""Reopen exact H01 raw members from an independently pinned qualification."""
from __future__ import annotations

import argparse
import hashlib
import json
import re
import stat
import sys
import tempfile
import zipfile
from contextlib import contextmanager
from dataclasses import dataclass
from pathlib import Path

from portable_io import BLOCK_BYTES, measure


_HEX_SHA = re.compile(r"[0-9a-f]{64}")
_GIT_ID = re.compile(r"[0-9a-f]{40}|[0-9a-f]{64}")
_MEMBER = re.compile(r"[A-Za-z0-9_-][A-Za-z0-9_.-]*")
_PATH = re.compile(r"[A-Za-z0-9_.-]+(?:/[A-Za-z0-9_.-]+)*")


def _unique_json(pairs):
    record = {}
    for name, value in pairs:
        if name in record:
            raise ValueError(f"duplicate H01 qualification field: {name}")
        record[name] = value
    return record


def _digest(value):
    return isinstance(value, str) and bool(_HEX_SHA.fullmatch(value))


def _exact_shape(value, fields, description):
    if not isinstance(value, dict) or value.keys() != fields:
        raise ValueError(f"invalid H01 {description} fields")


def _validate_input(item):
    _exact_shape(item, {"gitPath", "blob", "sha256", "bytes", "storage"}, "input")
    path, blob = item["gitPath"], item["blob"]
    if (not isinstance(path, str) or not _PATH.fullmatch(path) or {".", ".."}.intersection(path.split("/"))
            or not isinstance(blob, str) or not _GIT_ID.fullmatch(blob)
            or not _digest(item["sha256"]) or type(item["bytes"]) is not int or item["bytes"] < 0
            or item["storage"] not in ("git-blob", "git-lfs-payload")):
        raise ValueError("invalid H01 input identity")


@dataclass(frozen=True)
class Qualification:
    digest: str
    revision: str
    tree: str
    archive: dict
    registration: dict
    records: dict
    inputs: dict

    @classmethod
    def read(cls, raw, *, pin, revision, tree):
        digest = hashlib.sha256(raw).hexdigest()
        if not _digest(pin) or digest != pin:
            raise ValueError("H01 qualification SHA-256 differs from the independent pin")
        data = json.loads(raw, object_pairs_hook=_unique_json)
        _exact_shape(data, {"schema", "family", "verdict", "revision", "tree", "validators", "registration",
                             "archive", "inputs", "records"}, "qualification")
        if (type(data["schema"]) is not int or data["schema"] != 1 or data["family"] != "H01" or data["verdict"] != "PASS"
                or data["validators"] != ["Test-NativeMetadataRegistrations", "Test-NativeLogResolution"]):
            raise ValueError("H01 qualification does not record both required successful validators")
        if (not isinstance(revision, str) or not _GIT_ID.fullmatch(revision)
                or not isinstance(tree, str) or not _GIT_ID.fullmatch(tree)
                or data["revision"] != revision or data["tree"] != tree):
            raise ValueError("H01 qualification revision or tree differs from the selected source")
        inputs = {}
        if not isinstance(data["inputs"], list) or not isinstance(data["records"], list):
            raise ValueError("invalid H01 inventories")
        for item in data["inputs"]:
            _validate_input(item)
            key = item["gitPath"]
            if key.casefold() in inputs:
                raise ValueError("duplicate or case-ambiguous H01 Git input")
            inputs[key.casefold()] = item

        archive = data["archive"]
        registration = data["registration"]
        _exact_shape(registration, {"parentManifest", "metadataManifest", "sourceManifestMember", "sourceManifestSha256"},
                     "registration")
        for item in (archive, registration["parentManifest"], registration["metadataManifest"]):
            _validate_input(item)
            if inputs.get(item["gitPath"].casefold()) != item:
                raise ValueError("H01 registry input differs from the qualified inventory")
        if not {"scripts/agent/common.ps1", "scripts/agent/documentation.psd1"} <= inputs.keys():
            raise ValueError("H01 qualifier source pins are missing")

        records = {}
        folded = set()
        logical_paths = set()
        for row in data["records"]:
            _exact_shape(row, {"member", "sha256", "bytes", "logicalGitPath", "liveView", "live"}, "raw member")
            name = row["member"]
            if (not isinstance(name, str) or not _MEMBER.fullmatch(name) or name.casefold() in folded
                    or not _digest(row["sha256"]) or type(row["bytes"]) is not int or row["bytes"] < 0):
                raise ValueError("invalid or duplicate H01 raw member pin")
            _validate_input(row["live"])
            live = row["live"]
            if (row["logicalGitPath"] != live["gitPath"] or inputs.get(live["gitPath"].casefold()) != live
                    or live["gitPath"].casefold() in logical_paths):
                raise ValueError("H01 live identity differs from the Git input inventory")
            if row["liveView"] not in ("byte-exact-live", "strict-utf8-conversion", "registered-metadata-view"):
                raise ValueError("unrecognized H01 live view kind")
            if row["liveView"] == "byte-exact-live" and (row["sha256"], row["bytes"]) != (live["sha256"], live["bytes"]):
                raise ValueError("byte-exact H01 live view differs from the original")
            records[name] = row
            folded.add(name.casefold())
            logical_paths.add(live["gitPath"].casefold())
        member = registration["sourceManifestMember"]
        manifest = records.get(member) if isinstance(member, str) else None
        if not manifest or manifest["sha256"] != registration["sourceManifestSha256"]:
            raise ValueError("H01 archived source manifest differs from its pin")
        inventory = {item["gitPath"]: item for item in inputs.values()}
        return cls(digest, revision, tree, archive, registration, records, inventory)

    def storage_record(self, name):
        """Return the descriptor for the portable archive storage provider."""
        row = self.records[name]
        return {
            "registration": "H01",
            "container": self.archive["gitPath"],
            "containerBlob": self.archive["blob"],
            "containerSha256": self.archive["sha256"],
            "qualificationSha256": self.digest,
            "member": name,
            "logicalGitPath": row["logicalGitPath"],
            "sha256": row["sha256"],
            "bytes": row["bytes"],
            "liveView": row["liveView"],
            "live": row["live"],
        }


@contextmanager
def open_member(qualification, archive, name):
    """Open a local container for exact H01 member recovery."""
    archive = Path(archive)
    if archive.is_symlink() or archive.is_junction() or not archive.is_file():
        raise ValueError("H01 archive must be an ordinary file")
    with archive.open("rb") as file, open_member_stream(qualification, file, name) as result:
        yield result


@contextmanager
def open_member_stream(qualification, archive, name):
    """Check a seekable container and yield the selected byte-exact member."""
    if name not in qualification.records:
        raise ValueError(f"H01 member was not qualified: {name}")
    with tempfile.SpooledTemporaryFile(max_size=BLOCK_BYTES) as selected:
        archive.seek(0)
        observed = measure(iter(lambda: archive.read(BLOCK_BYTES), b""))
        archive_pin = qualification.archive
        if (observed.digest, observed.size) != (archive_pin["sha256"], archive_pin["bytes"]):
            raise ValueError("H01 archive bytes differ from the pinned Git or LFS payload")
        archive.seek(0)
        with zipfile.ZipFile(archive) as bundle:
            entries = bundle.infolist()
            if len(entries) != len(qualification.records) or set(bundle.namelist()) != qualification.records.keys():
                raise ValueError("H01 ZIP member inventory differs from the qualification")
            for entry in entries:
                pin = qualification.records[entry.filename]
                mode = stat.S_IFMT(entry.external_attr >> 16)
                if (entry.orig_filename != entry.filename or entry.is_dir() or entry.external_attr & 0x10
                        or mode not in (0, stat.S_IFREG) or entry.file_size != pin["bytes"]):
                    raise ValueError(f"invalid H01 ZIP member shape: {entry.filename}")
                with bundle.open(entry) as stream:
                    observed = measure(iter(lambda: stream.read(BLOCK_BYTES), b""),
                                       destination=selected if entry.filename == name else None)
                if (observed.digest, observed.size) != (pin["sha256"], pin["bytes"]):
                    raise ValueError(f"H01 raw member differs from its pin: {entry.filename}")
        selected.seek(0)
        yield qualification.storage_record(name), selected


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--qualification", required=True)
    parser.add_argument("--qualification-sha256", required=True)
    parser.add_argument("--revision", required=True)
    parser.add_argument("--tree", required=True)
    parser.add_argument("--archive", required=True)
    parser.add_argument("--member", required=True)
    args = parser.parse_args()
    try:
        proof = Qualification.read(Path(args.qualification).read_bytes(), pin=args.qualification_sha256,
                                   revision=args.revision, tree=args.tree)
        with open_member(proof, args.archive, args.member) as (record, stream):
            observed = measure(iter(lambda: stream.read(BLOCK_BYTES), b""))
        print(json.dumps({**record, "observedRawSha256": observed.digest, "observedRawBytes": observed.size}, indent=2))
        return 0
    except (OSError, ValueError, KeyError, TypeError, zipfile.BadZipFile) as exc:
        print(f"H01 member qualification failed: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())

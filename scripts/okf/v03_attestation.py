"""Guarded attestation for OKF v0.3 concepts."""
from __future__ import annotations

import base64
import hashlib
import json
import math
import os
import re
import subprocess
import sys
import tempfile
from pathlib import Path

import yaml

from document_format import frontmatter
from v03_reading import empty, resolve_reference


_PIN = re.compile(r"[0-9a-f]{64}")
_FENCE = re.compile(r"^ {0,3}(\x60{3,}|~{3,})(.*)$")
_HEADING = re.compile(r"^ {0,3}(#{1,6})(?:[ \t]+(.*)|$)")
_WORKER = """
import base64
import contextlib
import io
import json
import sys

request = json.load(sys.stdin)
scope = {"__name__": "okf_reviewed_attester"}
with contextlib.redirect_stdout(io.StringIO()):
    source = base64.b64decode(request["attester"], validate=True)
    exec(compile(source, "<reviewed attester>", "exec"), scope)
    options = {"tolerance": request["tolerance"]}
    if request["context"]:
        options["context"] = request["context"]
    verdict = scope["attest"](request["computation"], request["receipt"], request["claimed"], **options)
json.dump(verdict, sys.stdout, allow_nan=False)
"""


def inline_computation(body):
    """Read the first complete fence under the first Computation ATX heading."""
    section = None
    fence = ""
    captured = []
    for line in body.splitlines(keepends=True):
        raw = line.rstrip("\r\n")
        marker = _FENCE.fullmatch(raw)
        if fence:
            if marker and marker[1][0] == fence[0] and len(marker[1]) >= len(fence) and not marker[2].strip():
                if section is not None:
                    return "".join(captured)
                fence = ""
            elif section is not None:
                captured.append(line)
            continue
        heading = _HEADING.fullmatch(raw)
        if heading:
            if section is not None and len(heading[1]) <= section:
                break
            title = re.sub(r"[ \t]+#+[ \t]*$", "", heading[2] or "").strip()
            if section is None and title == "Computation":
                section = len(heading[1])
        if marker and not (marker[1][0] == "\x60" and "\x60" in marker[2]):
            fence = marker[1]
    return ""


def _local_file(resource, concept, bundle, field):
    if not isinstance(resource, str) or not resource.strip():
        raise ValueError(f"{field} must declare an in-bundle file")
    selected = resolve_reference(resource, concept, bundle)
    if selected.kind != "local" or not selected.path.is_file():
        raise ValueError(f"{field} is unavailable inside the bundle: {resource}")
    return selected.path


def _json_object(raw, label):
    def unique(pairs):
        fields = {}
        for key, value in pairs:
            if key in fields:
                raise ValueError(f"{label} contains a duplicate field: {key}")
            fields[key] = value
        return fields

    def invalid(value):
        raise ValueError(f"{label} contains a non-finite number: {value}")

    value = json.loads(raw, object_pairs_hook=unique, parse_constant=invalid)
    if not isinstance(value, dict):
        raise ValueError(f"{label} JSON must be an object")
    return value


def _pinned_bytes(path, digest, label):
    if not isinstance(digest, str) or not _PIN.fullmatch(digest):
        raise ValueError(f"{label} requires a separately supplied SHA-256")
    data = path.read_bytes()
    if hashlib.sha256(data).hexdigest() != digest:
        raise ValueError(f"{label} SHA-256 differs from the supplied pin")
    return data


def _attester_verdict(source, computation, receipt, claimed, tolerance, context):
    request = {
        "attester": base64.b64encode(source).decode("ascii"),
        "computation": computation,
        "receipt": receipt,
        "claimed": claimed,
        "tolerance": tolerance,
        "context": context,
    }
    environment = {name: value for name, value in os.environ.items() if name.upper() in ("SYSTEMROOT", "WINDIR", "TEMP", "TMP")}
    with tempfile.TemporaryDirectory(prefix="okf-attester-") as scratch:
        child = subprocess.run(
            [sys.executable, "-I", "-S", "-B", "-c", _WORKER],
            input=json.dumps(request, allow_nan=False), capture_output=True,
            text=True, encoding="utf-8", cwd=scratch, env=environment, timeout=20,
        )
    if child.returncode:
        raise ValueError(f"reviewed attester process failed (exit {child.returncode})")
    verdict = _json_object(child.stdout, "attester verdict")
    if type(verdict.get("ok")) is not bool or ("reason" in verdict and not isinstance(verdict["reason"], str)):
        raise ValueError("attester verdict needs boolean ok and optional string reason")
    return verdict


def attest_v03(concept, receipt_file, bundle, *, version, claimed_value=None, tolerance=None, attester_sha256=None,
               run_record=None, run_record_sha256=None, verification_inputs=None):
    result = {"attested": False, "concept": concept.name, "reasons": []}
    try:
        concept = concept.resolve(strict=True)
        if not concept.is_relative_to(bundle):
            raise ValueError("computation concept is outside the bundle")
        doc = frontmatter(concept.read_bytes().decode("utf-8"), strict=True, version=version)
        metadata = doc.frontmatter
        if metadata.get("type") != "Attested Computation":
            raise ValueError("concept type must be 'Attested Computation'")
        runtime = metadata.get("runtime")
        if not isinstance(runtime, str) or not runtime.strip():
            raise ValueError("runtime is required for v0.3 attestation")
        attester = metadata.get("attester")
        resource = attester.get("resource") if isinstance(attester, dict) else None
        script = _local_file(resource, concept, bundle, "attester.resource")
        if script.suffix != ".py":
            raise ValueError("this attestation reader supports reviewed Python attesters")
        source = _pinned_bytes(script, attester_sha256, "reviewed attester")

        comp_path = metadata.get("computation")
        if empty(comp_path):
            computation = inline_computation(doc.body)
        else:
            computation = _local_file(comp_path, concept, bundle, "computation").read_bytes().decode("utf-8")
        if not computation.strip():
            raise ValueError("concept has no computation file or fence in its Computation section")

        receipt = _json_object(receipt_file.read_bytes(), "receipt")
        executor = metadata.get("executor")
        required = executor.get("receipt", []) if isinstance(executor, dict) else []
        if not isinstance(required, list) or any(not isinstance(field, str) for field in required):
            raise ValueError("executor.receipt must be a list of field names")
        missing = [field for field in required if field not in receipt]
        if missing:
            raise ValueError(f"receipt missing required executor.receipt fields: {missing}")

        context = dict(verification_inputs or {})
        if "run_record" in context:
            raise ValueError("the authoritative run record has its own detached input and pin")
        if run_record is not None or run_record_sha256 is not None:
            if run_record is None:
                raise ValueError("authoritative run record is unavailable")
            record = Path(run_record).resolve(strict=True)
            if record.is_relative_to(bundle) or record.samefile(receipt_file):
                raise ValueError("authoritative run record must be detached from the bundle and receipt")
            content = _pinned_bytes(record, run_record_sha256, "authoritative run record")
            context["run_record"] = _json_object(content, "authoritative run record")
            result["runRecordSha256"] = run_record_sha256
        effective_claimed = claimed_value if claimed_value is not None else metadata.get("claimed_value", receipt.get("claimed_value"))
        permitted_difference = float(tolerance if tolerance is not None else metadata.get("tolerance", 0.0))
        if not math.isfinite(permitted_difference) or permitted_difference < 0:
            raise ValueError("tolerance must be nonnegative and finite")

        result["attesterSha256"] = attester_sha256
        result["computationSha256"] = hashlib.sha256(computation.encode("utf-8")).hexdigest()
        verdict = _attester_verdict(source, computation, receipt, effective_claimed, permitted_difference, context)
        result["attested"] = verdict["ok"]
        if "reason" in verdict:
            result["reason"] = verdict["reason"]
        if not verdict["ok"]:
            result["reasons"].append(verdict.get("reason") or "reviewed attester rejected the receipt")
    except (OSError, ValueError, TypeError, yaml.YAMLError, subprocess.TimeoutExpired) as exc:
        result["reasons"].append(str(exc))
    return result

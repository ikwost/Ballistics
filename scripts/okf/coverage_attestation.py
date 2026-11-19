"""Measure and attest local offline citation coverage for a verified candidate."""
from __future__ import annotations

import hashlib
import json
from pathlib import Path


COMPUTATION_SHA256 = "3997de204403ca8e6bf6393e13187d954f8298a5d29a9ba6955576cd15d70b08"
_SCOPES = ("LOCAL_FIXTURE", "OWNER_RELEASE")
_OBSERVATION_SOURCES = (
    "coverage_attestation.py", "portable_bundle.py", "portable_history.py", "portable_io.py", "portable_references.py", "markdown_links.py",
    "h01_archive.py", "check_change_selection.py", "repository_citations.py", "document_format.py", "vendor/document.py",
    "okf.py", "v03_reading.py", "v03_attestation.py", "requirements.txt",
)


def _sha256(raw):
    return hashlib.sha256(raw).hexdigest()


def observe_coverage(repo, revision, policy, package, *, historical_registry=None):
    """Reconcile Git policy inputs and actual package contents before counting."""
    import yaml
    from portable_bundle import verify_candidate

    report = verify_candidate(repo, revision, policy, package, historical_registry=historical_registry)
    occurrences = []
    prefix = policy.bundle + "/"
    for row in report["references"]:
        target = row["gitPath"]
        if target and target != policy.bundle and not target.startswith(prefix):
            occurrences.append({**row, "offline": row["access"] == "copy"})
    inventory = json.dumps(report["references"], sort_keys=True, separators=(",", ":"), ensure_ascii=True).encode("utf-8")
    tool_root = Path(__file__).resolve().parent
    dependencies = {name: _sha256((tool_root / name).read_bytes()) for name in _OBSERVATION_SOURCES}
    dependencies["PyYAML/__init__.py"] = _sha256(Path(yaml.__file__).read_bytes())
    return {
        "parameters": {
            "revision": report["revision"],
            "tree": report["tree"],
            "package_sha256": report["packageSha256"],
            "inventory_sha256": _sha256(inventory),
            "policy_sha256": report["policySha256"],
        },
        "dependencies": dependencies,
        "occurrences": occurrences,
    }


def record_coverage_run(observation, *, run_id, attempt_id, scope="LOCAL_FIXTURE"):
    """Run the pinned computation and prepare a record for the designated authority."""
    if any(not isinstance(value, str) or not value.strip() for value in (run_id, attempt_id)):
        raise ValueError("coverage run and attempt IDs must be nonempty strings")
    if scope not in _SCOPES:
        raise ValueError("unsupported coverage run scope")
    source = Path(__file__).with_name("coverage_computation.py")
    artifact = source.read_bytes()
    digest = _sha256(artifact)
    if digest != COMPUTATION_SHA256:
        raise ValueError("reviewed coverage computation bytes differ from the pin")
    namespace = {}
    exec(compile(artifact, str(source), "exec"), namespace)
    result = namespace["measure"](observation["occurrences"])
    return {
        "schema": 1,
        "scope": scope,
        "run_id": run_id,
        "attempt_id": attempt_id,
        "runtime": "python",
        "computation_sha256": digest,
        "parameters": observation["parameters"],
        "dependencies": observation["dependencies"],
        "result": result,
    }


def _same_pair(candidate, expected):
    return (isinstance(candidate, dict) and candidate.keys() == expected.keys()
            and all(type(candidate[key]) is int and candidate[key] == value for key, value in expected.items()))


def attest(computation, receipt, claimed, *, tolerance=0.0, context=None):
    """Verify coverage against a detached run record and a fresh package observation."""
    context = context or {}
    run = context.get("run_record")
    observed = context.get("coverage")
    if not isinstance(run, dict):
        return {"ok": False, "reason": "authoritative coverage run record is unavailable"}
    if not isinstance(observed, dict):
        return {"ok": False, "reason": "independent package observation is unavailable"}
    scope = context.get("coverage_scope", "LOCAL_FIXTURE")
    if (type(run.get("schema")) is not int or run["schema"] != 1 or scope not in _SCOPES
            or run.get("scope") != scope or run.get("runtime") != "python"):
        return {"ok": False, "reason": "coverage run record has an unsupported identity"}
    if any(not isinstance(run.get(key), str) or not run[key].strip() or run[key] != receipt.get(key)
           for key in ("run_id", "attempt_id")):
        return {"ok": False, "reason": "receipt run or attempt differs from the independent record"}
    digest = _sha256(computation.encode("utf-8"))
    if digest != COMPUTATION_SHA256 or run.get("computation_sha256") != digest:
        return {"ok": False, "reason": "computation differs from the reviewed execution artifact"}
    if run.get("parameters") != observed["parameters"] or receipt.get("parameters") != observed["parameters"]:
        return {"ok": False, "reason": "receipt or run parameters differ from the verified package inputs"}
    if run.get("dependencies") != observed["dependencies"]:
        return {"ok": False, "reason": "observation dependencies differ from the authoritative run"}
    occurrences = observed["occurrences"]
    denominator = len(occurrences)
    # Recalculate directly from the independent occurrence observations.
    numerator = len([row for row in occurrences if row.get("offline") is True])
    pair = {"numerator": numerator, "denominator": denominator}
    displayed = receipt.get("result") if claimed is None else claimed
    if tolerance != 0 or not all(_same_pair(value, pair) for value in (run.get("result"), receipt.get("result"), displayed)):
        return {"ok": False, "reason": "coverage integers differ from independently counted evidence"}
    label = "release coverage" if scope == "OWNER_RELEASE" else "local fixture coverage"
    reason = "no applicable occurrences" if denominator == 0 else f"{label} {numerator}/{denominator}"
    return {"ok": True, "reason": reason}


def attest_coverage(repo, revision, policy, package, bundle, concept, receipt, *,
                    attester_sha256, run_record=None, run_record_sha256=None, claimed_value=None,
                    historical_registry=None, scope="LOCAL_FIXTURE"):
    """Supply a fresh observation separately from the receipt and authority."""
    import yaml
    from okf import attest_concept

    try:
        if scope not in _SCOPES:
            raise ValueError("unsupported coverage run scope")
        if scope == "OWNER_RELEASE" and (not run_record or not run_record_sha256):
            raise ValueError("release coverage requires the owner's detached run record and independent SHA-256 pin")
        inputs = [Path(receipt)]
        if run_record is not None:
            inputs.append(Path(run_record))
        if any(path.resolve().is_relative_to(Path(package).resolve()) for path in inputs):
            raise ValueError("receipt and authoritative run record must be detached from the measured package")
        observation = observe_coverage(repo, revision, policy, package, historical_registry=historical_registry)
    except (OSError, ValueError, yaml.YAMLError) as exc:
        return {"attested": False, "concept": Path(concept).name, "reasons": [f"portable verification failed: {exc}"]}
    return attest_concept(
        concept, receipt, bundle=bundle, claimed_value=claimed_value,
        attester_sha256=attester_sha256, run_record=run_record, run_record_sha256=run_record_sha256,
        verification_inputs={"coverage": observation, "coverage_scope": scope},
    )

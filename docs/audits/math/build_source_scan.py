"""Inert current-worktree reconciliation; historical generator is never executed."""
from pathlib import Path
import argparse
import base64
import hashlib
import json
import os
import re
import stat
import subprocess
import uuid

BASE = 'docs/audits/math/'
OUTPUTS = (BASE + 'source-scan-current.md', BASE + 'source-scan-current.manifest.json')
INPUTS = tuple(BASE + p for p in ('inventory.md', 'report.md', 'evidence.md', 'source-scan-routing.json', 'build_source_scan.py', 'source-scan.md', 'reference/build_source_scan-3550f351.py.snapshot', 'index.md')) + ('AGENTS.md', 'docs/agent-workflows.md', 'docs/architecture/implementation-status.md', 'scripts/agent/test_math_source_scan.py')
NUMERIC = re.compile(r'kotlin\.math|\bMath\.|\b(?:sin|cos|tan|atan2|sqrt|hypot|pow|exp|ln|log|roundToInt|roundToLong|toFloatOrNull|toDoubleOrNull|SystemClock|currentTimeMillis|nanoTime)\s*\(|\s[+*/%\u2212-]\s|\.coerce(?:AtLeast|AtMost|In)\s*\(')


def digest(data):
    return hashlib.sha256(data).hexdigest()


def json_bytes(value):
    return (json.dumps(value, indent=2, ensure_ascii=False, sort_keys=True) + '\n').encode('utf-8')


def parse_inventory(data):
    ids = re.findall(r'(?m)^\| ([A-Z]\d\d) \|', data.decode('utf-8', errors='strict'))
    if not ids or len(ids) != len(set(ids)):
        raise ValueError('Inventory IDs must be unique and nonempty')
    return sorted(ids)


def exact_relative_path(value):
    # POSIX spelling is required even when validation runs on a POSIX host.
    if not isinstance(value, str) or not value or '\\' in value or ':' in value:
        raise ValueError('Route paths must be exact workspace-relative POSIX paths')
    if any(part in ('', '.', '..') for part in value.split('/')):
        raise ValueError('Unsafe route path: ' + value)
    return value


def validate_attestation(proof, flag):
    if not isinstance(proof, dict) or proof.get(flag) is not True:
        raise ValueError('Required whole-file/cosmetic review attestation')
    exact_relative_path(proof.get('reference'))
    if not isinstance(proof.get('sha256'), str) or not re.fullmatch(r'[0-9a-fA-F]{64}', proof['sha256']):
        raise ValueError('Invalid attestation SHA-256')
    if not isinstance(proof.get('provenance'), str) or not proof['provenance'].strip():
        raise ValueError('Review provenance required')


def capture_review_proofs(root, routing):
    # Proof bytes join frozen inputs and publication/check-current rechecks.
    inputs = {}
    for route in routing['routes']:
        for field in ('mapping_review', 'binary_cosmetic_review'):
            if field not in route:
                continue
            proof = route[field]
            data = validate_destination(root, proof['reference']).read_bytes()
            if digest(data) != proof['sha256'].lower():
                raise ValueError('Review proof hash mismatch: ' + route['path'])
            packet = json.loads(data.decode('utf-8', errors='strict'))
            rows = packet.get('rows') if isinstance(packet, dict) else None
            if not isinstance(rows, list):
                raise ValueError('Review proof rows required')
            matches = [row for row in rows if isinstance(row, dict) and row.get('path') == route['path']]
            if len(matches) != 1:
                raise ValueError('Review proof requires one exact source row')
            row = matches[0]
            if field == 'mapping_review':
                if row.get('decision') != 'APPROVE' or row.get('source_sha256') != route['reviewed_source_sha256'] or row.get('whole_file_branches_reviewed') is not True or any(row.get(k) != route[k] for k in ('ids', 'anchors', 'reason')):
                    raise ValueError('Route differs from approved review row')
            elif row.get('decision') != 'reviewed-exclusion' or row.get('source_sha256') != route['reviewed_source_sha256'] or row.get('caller_use') != proof['caller_use'] or row.get('nonphysical_cosmetic_caller_use_verified') is not True:
                raise ValueError('Binary cosmetic proof mismatch')
            inputs[proof['reference']] = digest(data)
    return inputs


def load_routing(data, ids):
    routing = json.loads(data.decode('utf-8', errors='strict'))
    if not isinstance(routing, dict) or type(routing.get('schema_version')) is not int or routing['schema_version'] != 1:
        raise ValueError('Routing schema_version must be 1')
    if not isinstance(routing.get('routes'), list):
        raise ValueError('Routing routes must be a list')
    if 'scope' in routing and not isinstance(routing['scope'], str):
        raise ValueError('Routing scope must be a string')
    seen, known_ids = {}, set(ids)
    for route in routing['routes']:
        if not isinstance(route, dict):
            raise ValueError('Route must be an object')
        path = exact_relative_path(route.get('path'))
        if path in seen or not production_path(path):
            raise ValueError('Duplicate/non-production route path: ' + path)
        seen[path] = route
        for key in ('ids', 'anchors', 'evidence'):
            values = route.get(key)
            if not isinstance(values, list) or any(not isinstance(v, str) or not v for v in values):
                raise ValueError('Route field must contain nonempty strings: ' + key)
        if len(route['ids']) != len(set(route['ids'])):
            raise ValueError('Duplicate inventory IDs: ' + path)
        if not set(route['ids']) <= known_ids:
            raise ValueError('Unknown inventory ID: ' + path)
        for evidence in route['evidence']:
            exact_relative_path(evidence)
        if not isinstance(route.get('reviewed_source_sha256'), str) or not re.fullmatch(r'[0-9a-fA-F]{64}', route['reviewed_source_sha256']):
            raise ValueError('Invalid reviewed source SHA-256: ' + path)
        for key in ('role', 'reason', 'decision'):
            if not isinstance(route.get(key), str) or not route[key]:
                raise ValueError('Missing/invalid route field: ' + key)
        if route['role'] not in ('implementation', 'caller', 'alias', 'resource', 'cosmetic'):
            raise ValueError('Unknown role')
        if route['decision'] not in ('proposed-review', 'reviewed-exclusion', 'reviewed-mapping'):
            raise ValueError('Unknown decision')
        if route['decision'] == 'reviewed-mapping':
            if route['role'] not in ('implementation', 'caller', 'alias') or not route['ids'] or not route['anchors']:
                raise ValueError('Mapped routes require calculation IDs and anchors')
            validate_attestation(route.get('mapping_review'), 'whole_file_branches_reviewed')
        if 'binary_cosmetic_review' in route:
            if route['decision'] != 'reviewed-exclusion' or route['role'] not in ('resource', 'cosmetic') or route['ids']:
                raise ValueError('Binary cosmetic exclusion must have no physical case IDs')
            validate_attestation(route['binary_cosmetic_review'], 'nonphysical_cosmetic_caller_use_verified')
            if not isinstance(route['binary_cosmetic_review'].get('caller_use'), str) or not route['binary_cosmetic_review']['caller_use'].strip():
                raise ValueError('Binary exclusion requires specific verified caller use')
        if 'review_qualification' in route and not isinstance(route['review_qualification'], str):
            raise ValueError('Invalid review qualification')
        if route['role'] == 'alias':
            exact_relative_path(route.get('alias_target'))
        elif 'alias_target' in route:
            raise ValueError('Only aliases may have an alias target')
    for route in routing['routes']:
        visited, current = set(), route
        while current['role'] == 'alias':
            if current['path'] in visited:
                raise ValueError('Alias cycle: ' + route['path'])
            visited.add(current['path'])
            target = current['alias_target']
            if target not in seen:
                raise ValueError('Alias target is not routed: ' + target)
            current = seen[target]
    return routing


class GitReader:
    def __init__(self, root):
        self.root = Path(root)

    def run(self, *args):
        return subprocess.run(['git', '--no-optional-locks', *args], cwd=self.root, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True).stdout


def status_records(raw):
    fields, records, i = raw.split(b'\0'), [], 0
    while i < len(fields) and fields[i]:
        field = fields[i]
        if len(field) < 4:
            raise ValueError('Malformed Git status')
        record = [field]
        if b'R' in field[:2] or b'C' in field[:2]:
            i += 1
            if i >= len(fields) or not fields[i]:
                raise ValueError('Missing rename source')
            record.append(fields[i])
        records.append(record)
        i += 1
    return records


def filtered_status(raw, ignored):
    ignored, result = {p.encode('utf-8') for p in ignored}, []
    for record in status_records(raw):
        if not all(p in ignored for p in [record[0][3:], *record[1:]]):
            result.extend(record)
    return b'\0'.join(result) + (b'\0' if result else b'')


def fingerprint(path):
    try:
        return digest(path.read_bytes())
    except FileNotFoundError:
        return None


def collect_git_snapshot(reader, ignored=()):
    raw = reader.run('status', '--porcelain=v1', '-z', '--untracked-files=all')
    index = Path(os.fsdecode(reader.run('rev-parse', '--git-path', 'index').strip()))
    if not index.is_absolute():
        index = reader.root / index
    shared = reader.run('rev-parse', '--shared-index-path').strip()
    shared_path = Path(os.fsdecode(shared)) if shared else None
    if shared_path and not shared_path.is_absolute():
        shared_path = reader.root / shared_path
    return {'head': reader.run('rev-parse', 'HEAD').decode('ascii').strip(), 'index_sha256': fingerprint(index), 'index_stage_sha256': digest(reader.run('ls-files', '--stage', '-z')), 'shared_index_path': str(shared_path) if shared_path else None, 'shared_index_sha256': fingerprint(shared_path) if shared_path else None, 'raw_status_base64': base64.b64encode(raw).decode('ascii'), 'filtered_status_sha256': digest(filtered_status(raw, ignored))}


ARCHIVED_SOURCE_PREFIXES = (
    'docs/audits/math/reference/target-async-red-v1/sources-v1/',
    'docs/audits/math/reference/target-async-repair-v1/baseline-source/',
    'docs/audits/math/reference/target-async-repair-v1/stopped-candidate/',
    'docs/audits/math/reference/timer-draft-ownership-repair-v1/frozen-sources/',
    'docs/audits/math/reference/timer-draft-ownership-repair-v1/publication-red-1-sources/',
    'docs/audits/math/reference/timer-draft-ownership-repair-v1/writer-checkpoint-sources/',
    'docs/audits/math/reference/timer-draft-wait-aware-reg-v1/frozen-sources/',
    'docs/audits/math/reference/timer-draft-wait-aware-reg-v2/frozen-sources/',
)


def production_path(path):
    if path.startswith(ARCHIVED_SOURCE_PREFIXES):
        return False
    parts = path.split('/')
    return any(parts[i:i+2] == ['src', 'main'] for i in range(len(parts)-1)) and not set(parts) & {'build', '.gradle'}


def enumerate_production_paths(reader):
    raw = reader.run('ls-files', '--cached', '-z') + reader.run('ls-files', '--others', '--exclude-standard', '-z')
    paths = {os.fsdecode(p) for p in raw.split(b'\0') if p}
    for record in status_records(reader.run('status', '--porcelain=v1', '-z', '--untracked-files=all')):
        paths.update(os.fsdecode(p) for p in [record[0][3:], *record[1:]])
    return sorted(p for p in paths if production_path(p))


def validate_destination(root, relative):
    root = Path(root).absolute()
    exact_relative_path(relative)
    path = root / relative
    if not path.is_relative_to(root) or '..' in Path(relative).parts:
        raise ValueError('Destination escapes workspace')
    for part in (root, *reversed(path.parents), path):
        if not part.exists() and not part.is_symlink():
            continue
        info = part.lstat()
        if stat.S_ISLNK(info.st_mode) or getattr(info, 'st_file_attributes', 0) & 0x400:
            raise ValueError('Symlink/junction/reparse ancestry refused')
    if path.exists() and not path.is_file():
        raise ValueError('Destination is not a regular file')
    return path


def read_source_record(root, relative):
    record = {'path': relative, 'sha256': None, 'byte_length': None, 'read_status': 'deleted', 'numeric_signature': False}
    try:
        data = validate_destination(root, relative).read_bytes()
    except FileNotFoundError:
        return record, None
    except (OSError, ValueError) as exc:
        record.update(read_status='unreadable', error=type(exc).__name__)
        return record, None
    record.update(sha256=digest(data), byte_length=len(data))
    try:
        text = data.decode('utf-8', errors='strict')
        if '\0' in text:
            raise UnicodeError('Binary NUL')
    except UnicodeError:
        record['read_status'] = 'binary'
        return record, None
    record.update(read_status='utf8', numeric_signature=bool(NUMERIC.search(text)))
    return record, text


def reconcile_routes(records, texts, routing, ids):
    routes, inverse = {r['path']: r for r in routing['routes']}, {case: [] for case in ids}
    for record in records:
        route = routes.get(record['path'])
        record.update(disposition='REVIEW', ids=[], reason='Unclassified current source; manual branch review required')
        if route:
            record.update(route=route, ids=route['ids'], reason=route['reason'])
            anchors_ok = all(a in (texts.get(record['path']) or '') for a in route['anchors'])
            unchanged = record['sha256'] == route['reviewed_source_sha256']
            record.update(route_hash_matches=unchanged, route_anchors_match=anchors_ok)
            binary_cosmetic = record['read_status'] == 'binary' and bool(route.get('binary_cosmetic_review'))
            if unchanged and (anchors_ok or binary_cosmetic) and route.get('decision') == 'reviewed-exclusion' and route['role'] in ('resource', 'cosmetic'):
                record['disposition'] = 'EXCLUDED'
                record['exclusion_scope'] = 'executable-formula screening only'
                if binary_cosmetic:
                    record['resource_data_presentation_review'] = 'EXCLUDED: verified nonphysical cosmetic caller use'
                    record['reason'] = 'Exact binary path/raw hash and verified nonphysical cosmetic caller use'
                elif route['role'] == 'resource':
                    record['resource_data_presentation_review'] = 'REVIEW'
                    record['reason'] = 'Exact resource path/hash excludes executable-formula screening only; math data, labels and physical bounds require REVIEW handoff'
            elif unchanged and anchors_ok and route.get('decision') == 'reviewed-mapping' and record['read_status'] == 'utf8':
                record['disposition'] = 'MAPPED'
                record['mapping_scope'] = 'whole-file source routing only; scientific correctness not certified'
            elif not unchanged or not anchors_ok:
                record['reason'] = 'Route source hash/anchor mismatch; fresh review required'
            if record['read_status'] != 'utf8' and not (binary_cosmetic and record['disposition'] == 'EXCLUDED'):
                record.update(disposition='REVIEW', reason=record['read_status'] + '; coverage cannot be inferred')
                record.pop('exclusion_scope', None)
            for case in route['ids']:
                inverse[case].append({'path': record['path'], 'role': route['role'], 'anchors': route['anchors'], 'disposition': record['disposition']})
        if record['read_status'] != 'utf8' and record['disposition'] != 'EXCLUDED':
            record.update(disposition='REVIEW', reason=record['read_status'] + '; coverage cannot be inferred')
    return inverse


def render_markdown(records, inverse, snapshot):
    counts = {k: sum(r['disposition'] == k for r in records) for k in ('MAPPED', 'REVIEW', 'EXCLUDED')}
    lines = ['---', 'type: Audit Source Scan', 'title: Current worktree source reconciliation', 'description: Conservatively records current production paths and proposed calculation routing.', 'tags: [audit, math, source-scan]', 'sources:', '  - resource: inventory.md', '  - resource: source-scan-routing.json', 'status: draft', '---', '', '# Current worktree source reconciliation', '', 'HEAD `' + snapshot['head'] + '`. This is a dirty-worktree snapshot, not a clean revision claim.', '', 'MAPPED attests whole-file source routing at the exact reviewed hash, not scientific PASS. Every REVIEW requires fresh source review. Proposed IDs and anchors are caller leads, not numerical PASS or complete branch coverage. Numeric regex screening is incomplete. Exact resource exclusions concern executable-formula screening only; they do not prove absence of math data or presentation. Resource labels and physical bounds require a separate REVIEW handoff. Validate the markdown/manifest coherence marker with `--check-current`.', '', f"Production paths: {len(records)}; MAPPED: {counts['MAPPED']}; REVIEW: {counts['REVIEW']}; EXCLUDED: {counts['EXCLUDED']}; inventory IDs: {len(inverse)}.", '', ('W23 is registered in the current inventory; its mapping dispositions below do not certify scientific correctness.' if 'W23' in inverse else 'W23 is outside the current inventory; proposed Mirage/gust caller leads require separate review.'), '', '| Production path | Read status | Signature | Decision | Proposed IDs | Reason |', '| --- | --- | --- | --- | --- | --- |']
    for record in records:
        cells = [record['path'], record['read_status'], str(record['numeric_signature']), record['disposition'], ', '.join(record['ids']), record['reason']]
        lines.append('| ' + ' | '.join(c.replace('|', '\\|').replace('\n', ' ') for c in cells) + ' |')
    lines.extend(['', '## Inventory inverse routing', '', '| Inventory ID | Current implementation/caller leads |', '| --- | --- |'])
    for case, entries in inverse.items():
        leads = '; '.join(e['path'] + ' (' + e['role'] + ', ' + e['disposition'] + ')' for e in entries)
        lines.append('| ' + case + ' | ' + (leads or 'REVIEW: no current route') + ' |')
    return ('\n'.join(lines) + '\n').encode('utf-8'), counts


def build_manifest(markdown, records, inverse, snapshot, inputs, prior, counts):
    return {'schema_version': 1, 'scope': 'current-worktree; scientific audit NOT_RUN', 'markdown_sha256': digest(markdown), 'git': snapshot, 'inputs': inputs, 'prior_outputs': prior, 'counts': counts, 'sources': records, 'inventory_inverse': inverse}


def recheck_snapshot(root, frozen, ignored):
    reader = GitReader(root)
    now = collect_git_snapshot(reader, ignored)
    for key in ('head', 'index_sha256', 'index_stage_sha256', 'shared_index_path', 'shared_index_sha256', 'filtered_status_sha256'):
        if now[key] != frozen['git'][key]:
            raise ValueError('Git snapshot changed: ' + key)
    if enumerate_production_paths(reader) != [r['path'] for r in frozen['sources']]:
        raise ValueError('Production path set changed')
    for path, expected in frozen['inputs'].items():
        if fingerprint(Path(root) / path) != expected:
            raise ValueError('Input changed: ' + path)
    for record in frozen['sources']:
        current, _ = read_source_record(root, record['path'])
        if any(current[k] != record[k] for k in ('sha256', 'read_status', 'byte_length')):
            raise ValueError('Production source changed: ' + record['path'])


def publish_pair(root, markdown, manifest):
    root = Path(root)
    destinations = [validate_destination(root, p) for p in OUTPUTS]
    staging = [BASE + '.current-scan-' + uuid.uuid4().hex + suffix for suffix in ('.md.tmp', '.json.tmp')]
    owned = []
    try:
        for rel, data in zip(staging, (markdown, json_bytes(manifest))):
            path = validate_destination(root, rel)
            with path.open('xb') as stream:
                owned.append(path)
                stream.write(data)
                stream.flush()
                os.fsync(stream.fileno())
        recheck_snapshot(root, manifest, (*OUTPUTS, *staging))
        for rel, path in zip(OUTPUTS, destinations):
            validate_destination(root, rel)
            if fingerprint(path) != manifest['prior_outputs'][rel]:
                raise ValueError('Output prior-hash preflight failed: ' + rel)
        # Optimistic checks under coordinated one-writer ownership, not atomic CAS.
        # A race after the final hash check is unsupported. Preserve interrupted pairs.
        for rel, staged, destination in zip(OUTPUTS, owned, destinations):
            validate_destination(root, rel)
            if fingerprint(destination) != manifest['prior_outputs'][rel]:
                raise ValueError('Output prior-hash changed before replacement: ' + rel)
            os.replace(staged, destination)
    finally:
        for path in owned:
            if path.exists():
                validate_destination(root, path.relative_to(root).as_posix())
                path.unlink()


def validate_output_pair(root, check_inputs=True):
    markdown = validate_destination(root, OUTPUTS[0]).read_bytes()
    manifest = json.loads(validate_destination(root, OUTPUTS[1]).read_bytes().decode('utf-8', errors='strict'))
    if digest(markdown) != manifest['markdown_sha256']:
        raise ValueError('Output pair mismatch; interrupted/stale publication')
    if check_inputs:
        recheck_snapshot(root, manifest, OUTPUTS)
    return manifest


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--current-worktree', action='store_true')
    parser.add_argument('--check-current', action='store_true')
    parser.add_argument('--finalize', action='store_true')
    args = parser.parse_args(argv)
    if args.finalize:
        parser.error('--finalize is retired and refused')
    if args.current_worktree == args.check_current:
        parser.error('Choose exactly one of --current-worktree or --check-current; default writes nothing')
    root = Path(__file__).resolve().parents[3]
    if args.check_current:
        manifest = validate_output_pair(root)
    else:
        reader = GitReader(root)
        snapshot = collect_git_snapshot(reader, OUTPUTS)
        input_bytes = {p: validate_destination(root, p).read_bytes() for p in INPUTS}
        inputs = {p: digest(data) for p, data in input_bytes.items()}
        prior = {p: fingerprint(validate_destination(root, p)) for p in OUTPUTS}
        ids = parse_inventory(input_bytes[BASE + 'inventory.md'])
        routing = load_routing(input_bytes[BASE + 'source-scan-routing.json'], ids)
        inputs.update(capture_review_proofs(root, routing))
        records, texts = [], {}
        for path in enumerate_production_paths(reader):
            record, text = read_source_record(root, path)
            records.append(record)
            texts[path] = text
        inverse = reconcile_routes(records, texts, routing, ids)
        markdown, counts = render_markdown(records, inverse, snapshot)
        manifest = build_manifest(markdown, records, inverse, snapshot, inputs, prior, counts)
        publish_pair(root, markdown, manifest)
        validate_output_pair(root)
    print(json.dumps({'sources': len(manifest['sources']), 'inventory_ids': len(manifest['inventory_inverse']), **manifest['counts']}))
    return 0


if __name__ == '__main__':
    raise SystemExit(main())

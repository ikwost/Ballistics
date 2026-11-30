"""Bounded full-diff path/disposition checks, never semantic or reviewer approval."""
from __future__ import annotations
import argparse
import fnmatch
import hashlib
import io
import json
import os
import subprocess
import sys
from pathlib import Path
from repository_citations import CitationTree, GitFile, citation_input_paths, compare_citations, read_citation_index


def git(repo, *args, input_bytes=None):
    run = subprocess.run(
        ['git', *args], cwd=repo, input=input_bytes, capture_output=True,
        env={**os.environ, 'GIT_NO_LAZY_FETCH': '1', 'GIT_NO_REPLACE_OBJECTS': '1'},
    )
    if run.returncode:
        raise ValueError(run.stderr.decode('utf-8', 'replace').strip())
    return run.stdout.decode('utf-8', 'surrogateescape')


def worktree_changes(repo, candidate):
    staged = git(repo, 'diff', '--no-renames', '--name-only', '-z', '--cached', candidate)
    unstaged = git(repo, 'diff', '--no-renames', '--name-only', '-z')
    untracked = git(repo, 'ls-files', '--others', '--exclude-standard', '-z')
    return set(filter(None, (staged + unstaged + untracked).split('\0')))


def changed_paths(repo, base, candidate='HEAD', worktree=False, *, edited_paths=None):
    # --no-renames includes both deleted and added names. Never a last-commit-only diff.
    paths = set(filter(None, git(repo, 'diff', '--no-renames', '--name-only', '-z', base, candidate).split('\0')))
    if worktree:
        paths.update(worktree_changes(repo, candidate) if edited_paths is None else edited_paths)
    return sorted(paths)


def git_files(repo, revision):
    files = {}
    listing = git(repo, 'ls-tree', '--full-tree', '-r', '-z', revision)
    for record in filter(None, listing.split('\0')):
        metadata, path = record.split('\t', 1)
        mode, _, oid = metadata.split()
        files[path] = GitFile(mode, oid)
    return files


def git_blobs(repo, *file_lists):
    # Batch immutable object IDs, shared by the two trees where their bytes match.
    oids = sorted({files[path].oid for files in file_lists for path in citation_input_paths(files)
                   if files[path].mode in ('100644', '100755')})
    if not oids:
        return {}
    request = ('\n'.join(oids) + '\n').encode('ascii')
    raw = git(repo, 'cat-file', '--batch', input_bytes=request).encode('utf-8', 'surrogateescape')
    stream = io.BytesIO(raw)
    blobs = {}
    for oid in oids:
        header = stream.readline().split()
        object_id = oid.encode('ascii')
        if header == [object_id, b'missing']:
            continue
        if len(header) != 3 or header[:2] != [object_id, b'blob']:
            raise ValueError(f'invalid response while reading Git blob {oid}')
        size = int(header[2])
        data = stream.read(size)
        if len(data) != size or stream.read(1) != b'\n':
            raise ValueError(f'incomplete response while reading Git blob {oid}')
        blobs[oid] = data
    return blobs


DOC_EXTENSIONS = ('.md', '.txt', '.rst', '.adoc')


def required_checks(path, consumers):
    checks = {'manual-review'}
    if (
        path.startswith(('docs/', '.agents/'))
        or ('/' not in path and path.endswith(DOC_EXTENSIONS))
        or (path.startswith(('.github/', '.codex/', '.claude/')) and path.endswith(DOC_EXTENSIONS))
        or (path.startswith('.github/workflows/') and path.endswith(('.yml', '.yaml')))
    ):
        checks.add('docs')
    if path.startswith('scripts/agent/'):
        checks.update(('docs', 'helpers'))
    if path.startswith('scripts/okf/'):
        checks.update(('docs', 'okf-tests'))
    # These inputs are consumed by verify_docs/common.ps1, not just cited by concepts.
    if (
        path.startswith(('app/', 'core/', 'feature/', 'shared/', 'iosApp/', 'gradle/wrapper/'))
        or path in (
            'settings.gradle.kts',
            'gradle/libs.versions.toml',
            'gradle.properties',
            'build.gradle.kts',
            'gradlew',
            'gradlew.bat',
            'gradle/gradle-daemon-jvm.properties',
        )
    ):
        checks.update(('docs', 'application-selection'))
    if '/res/values' in path and path.endswith('/strings.xml'):
        checks.add('strings')
    if consumers:
        checks.add('contract-review')
    return checks


def evaluate(repo, base, candidate, disposition_path, worktree=False):
    base_oid = git(repo, 'rev-parse', '--verify', base+'^{commit}').strip()
    candidate_oid = git(repo, 'rev-parse', '--verify', candidate+'^{commit}').strip()
    head_oid = git(repo, 'rev-parse', 'HEAD').strip()
    if worktree and candidate_oid != head_oid:
        raise ValueError('WORKTREE mode requires the current HEAD candidate; use Git-candidate mode for another revision')
    if not isinstance(disposition_path, str):
        raise ValueError('Disposition must be a repository-relative input path, not mutable parsed data')
    disposition_name = disposition_path.replace('\\', '/')
    if Path(disposition_name).is_absolute() or disposition_name.startswith('/') or '..' in disposition_name.split('/'):
        raise ValueError('Disposition must be a repository-relative path without traversal')
    raw_disposition = (repo / disposition_name).read_text(encoding='utf-8') if worktree else git(repo, 'show', f'{candidate_oid}:{disposition_name}')
    disposition = json.loads(raw_disposition)
    if not isinstance(disposition, dict):
        raise ValueError('Disposition root must be an object')
    edited = worktree_changes(repo, candidate_oid) if worktree else None
    paths = changed_paths(repo, base_oid, candidate_oid, worktree, edited_paths=edited)
    base_files = git_files(repo, base_oid)
    candidate_files = base_files if base_oid == candidate_oid else git_files(repo, candidate_oid)
    blobs = git_blobs(repo, base_files, {} if worktree else candidate_files)
    base_index = read_citation_index(CitationTree(repo, base_files, blobs))
    if worktree:
        working_paths = set(filter(None, git(repo, 'ls-files', '--cached', '--others', '--exclude-standard', '-z').split('\0')))
        candidate_tree = CitationTree(repo, candidate_files, blobs, working_paths=working_paths, edited_paths=edited)
        candidate_index = read_citation_index(candidate_tree)
    else:
        candidate_index = base_index if base_oid == candidate_oid else read_citation_index(CitationTree(repo, candidate_files, blobs))
    citation_changes = compare_citations(base_index, candidate_index, paths)
    citation_paths = {path for change in citation_changes for path in change['changedPaths']}
    citation_errors = {
        'base': base_index.errors,
        'candidate': candidate_index.errors,
    }
    partial = any(citation_errors.values())
    errors = []
    if type(disposition.get('schema')) is not int or disposition.get('schema') != 1:
        errors.append('Unsupported disposition schema')
    if disposition.get('comparison_base') != base_oid:
        errors.append('Disposition comparison_base differs; review target movement/rebase')
    groups = disposition.get('groups', [])
    if not isinstance(groups, list):
        raise ValueError('Disposition groups must be a list')
    rows = []
    for path in paths:
        matches = [g for g in groups if isinstance(g, dict) and isinstance(g.get('paths'), list) and any(isinstance(p, str) and fnmatch.fnmatchcase(path, p) for p in g['paths'])]
        base_consumers = base_index.consumers.get(path, set())
        candidate_consumers = candidate_index.consumers.get(path, set())
        consumers = sorted(base_consumers | candidate_consumers)
        needed = required_checks(path, consumers)
        if path in citation_paths:
            needed.add('contract-review')
        row = {'path': path, 'baseConsumers': sorted(base_consumers), 'candidateConsumers': sorted(candidate_consumers),
               'consumers': consumers, 'required': sorted(needed)}
        if len(matches) != 1:
            errors.append(f'{path}: requires exactly one disposition group (found {len(matches)})')
        else:
            group = matches[0]
            checks = group.get('checks', [])
            if not isinstance(checks, list) or any(not isinstance(c, str) for c in checks):
                errors.append(f'{path}: invalid checks'); checks = []
            missing = needed-set(checks)
            if missing:
                errors.append(f'{path}: missing selection {sorted(missing)}')
            if not isinstance(group.get('reason'), str) or len(group['reason'].strip()) < 12:
                errors.append(f'{path}: substantive selection rationale required')
            if group.get('deadline') not in ('local', 'merge', 'release'):
                errors.append(f'{path}: deadline must be local, merge or release')
            if 'application-selection' in needed:
                app = group.get('application', {})
                valid = isinstance(app, dict) and isinstance(app.get('rationale'), str) and len(app['rationale'].strip()) >= 12
                choices = []
                if isinstance(app, dict):
                    for key in ('named_tests', 'scenarios'):
                        values = app.get(key, [])
                        if not isinstance(values, list) or any(not isinstance(v, str) or not v.strip() for v in values):
                            valid = False
                        else:
                            choices.extend(values)
                    reason = app.get('no_behavior_change', '')
                    if not isinstance(reason, str):
                        valid = False
                    elif len(reason.strip()) >= 12:
                        choices.append(reason)
                if not valid or not choices:
                    errors.append(f'{path}: application test/scenario selection or reasoned no-behavior-change disposition required')
            row.update(selected=checks, deadline=group.get('deadline'), reason=group.get('reason'))
        rows.append(row)
    errors.extend(f'{side} citation index: {error}' for side, problems in citation_errors.items() for error in problems)
    scope = 'UNKNOWN' if partial else ('WORKTREE_ONLY' if worktree else 'GIT_CANDIDATE')
    return {'scope': scope, 'base': base_oid, 'candidate': candidate_oid,
            'head': head_oid, 'inputSource': 'WORKTREE' if worktree else f'GIT_TREE:{candidate_oid}',
            'dispositionPath': disposition_name,
            'index_entries_sha256': hashlib.sha256(
                git(repo, 'ls-files', '--stage').encode('utf-8', 'surrogateescape')
            ).hexdigest(),
            'status': git(repo, 'status', '--porcelain=v1', '--untracked-files=all'),
            'independentReview': 'NOT_PROVEN', 'remoteRequiredStatuses': 'NOT_RUN',
            'limitation': 'Path/citation selection only; no semantic conformance, check execution, or reviewer authorization is proved.',
            'paths': rows, 'citationChanges': citation_changes,
            'citationIndex': {'complete': not partial, 'errors': citation_errors},
            'errors': errors, 'gate': 'FAIL' if errors else 'PASS'}


def main():
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument('--repo-root', default='.')
    p.add_argument('--base', required=True)
    p.add_argument('--candidate', default='HEAD')
    p.add_argument('--disposition', default='.github/change-selection.json')
    p.add_argument('--worktree', action='store_true')
    p.add_argument('--output')
    a=p.parse_args()
    try:
        repo=Path(a.repo_root).resolve()
        report=evaluate(repo,a.base,a.candidate,a.disposition,a.worktree)
        code = 2 if report['scope'] == 'UNKNOWN' else int(bool(report['errors']))
    except (OSError, ValueError, TypeError) as exc:
        report = {'scope': 'UNKNOWN', 'gate': 'FAIL', 'paths': [], 'citationChanges': [], 'errors': [str(exc)],
                  'independentReview': 'NOT_PROVEN', 'remoteRequiredStatuses': 'NOT_RUN'}
        code = 2
    data=json.dumps(report,indent=2,ensure_ascii=True)+'\n'
    if a.output:
        # Caller owns the output; preserve previous evidence.
        try:
            with Path(a.output).open('x', encoding='utf-8', newline='\n') as f:
                f.write(data)
        except OSError as exc:
            print(f'Selection output failed: {exc}', file=sys.stderr)
            return 2
    print(f"Selection {report['gate']}: {len(report['paths'])} paths; {report['scope']}; independent review NOT_PROVEN")
    for error in report['errors']: print(error)
    return code

if __name__=='__main__':
    raise SystemExit(main())

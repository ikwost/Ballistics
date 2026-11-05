"""Bounded full-diff path/disposition checks, never semantic or reviewer approval."""
from __future__ import annotations
import argparse
import fnmatch
import json
import posixpath
import subprocess
from pathlib import Path
from check_source_impact import _resolve_source
from vendor.document import OKFDocument, OKFDocumentError


def git(repo, *args):
    run = subprocess.run(['git', *args], cwd=repo, capture_output=True)
    if run.returncode:
        raise ValueError(run.stderr.decode('utf-8', 'replace').strip())
    return run.stdout.decode('utf-8', 'surrogateescape')


def changed_paths(repo, base, candidate='HEAD', worktree=False):
    # --no-renames includes both deleted and added names. Never a last-commit-only diff.
    paths = set(filter(None, git(repo, 'diff', '--no-renames', '--name-only', '-z', base, candidate).split('\0')))
    if worktree:
        paths.update(filter(None, git(repo, 'diff', '--no-renames', '--name-only', '-z', candidate).split('\0')))
        paths.update(filter(None, git(repo, 'ls-files', '--others', '--exclude-standard', '-z').split('\0')))
    return sorted(paths)


def source_consumers(repo, paths, candidate=None):
    """Declared local citations only, including sources whose concepts also changed."""
    consumers = {p: [] for p in paths}
    bundle = repo / 'docs'
    if candidate:
        names = git(repo, 'ls-tree', '-r', '--name-only', '-z', candidate, '--', 'docs').split('\0')
        concepts = [(repo / name, name) for name in sorted(filter(None, names)) if name.endswith('.md')]
    else:
        concepts = [(path, path.relative_to(repo).as_posix()) for path in sorted(bundle.rglob('*.md'))]
    for concept, concept_name in concepts:
        if concept.name in ('index.md', 'log.md'):
            continue
        candidate_text = git(repo, 'show', f'{candidate}:{concept_name}') if candidate else None
        try:
            text = candidate_text if candidate else concept.read_text(encoding='utf-8-sig')
            doc = OKFDocument.parse(text)
        except (OSError, UnicodeError, ValueError, OKFDocumentError):
            continue  # The independent documentation gate diagnoses invalid concepts.
        for source in doc.frontmatter.get('sources', []) or []:
            if not isinstance(source, dict):
                continue
            resource = source.get('resource')
            if candidate:
                # Resolve Git paths lexically: mutable checkout symlinks must not
                # change the meaning of a committed candidate's declared inputs.
                if not isinstance(resource, str) or resource.startswith(('http:', 'https:')) or ' ' in resource:
                    continue
                prefix = 'docs' if resource.startswith('/') else posixpath.dirname(concept_name)
                resolved = posixpath.normpath(posixpath.join(prefix, resource.lstrip('/')))
                if resolved == '..' or resolved.startswith('../'):
                    continue
            else:
                resolved = _resolve_source(concept, resource, bundle, repo)
            if resolved in consumers:
                consumers[resolved].append(concept_name)
    return consumers


def required_checks(path, consumers):
    checks = {'manual-review'}
    if path.startswith(('docs/', '.agents/')) or path in ('AGENTS.md', 'llms.txt', 'CLAUDE.md', 'GEMINI.md'):
        checks.add('docs')
    if path.startswith('scripts/agent/'):
        checks.update(('docs', 'helpers'))
    if path.startswith('scripts/okf/'):
        checks.update(('docs', 'okf-tests'))
    # These inputs are consumed by verify_docs/common.ps1, not just cited by concepts.
    if path.startswith(('app/', 'core/', 'feature/')) or path in ('settings.gradle.kts', 'gradle/libs.versions.toml', 'gradle.properties', 'build.gradle.kts'):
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
    paths = changed_paths(repo, base_oid, candidate_oid, worktree)
    consumers = source_consumers(repo, paths, None if worktree else candidate_oid)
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
        needed = required_checks(path, consumers[path])
        row = {'path': path, 'consumers': consumers[path], 'required': sorted(needed)}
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
    return {'scope': 'WORKTREE_ONLY' if worktree else 'GIT_CANDIDATE', 'base': base_oid, 'candidate': candidate_oid,
            'head': head_oid, 'inputSource': 'WORKTREE' if worktree else f'GIT_TREE:{candidate_oid}',
            'dispositionPath': disposition_name, 'index_entries': git(repo, 'ls-files', '--stage'),
            'status': git(repo, 'status', '--porcelain=v1', '--untracked-files=all'),
            'independentReview': 'NOT_PROVEN', 'remoteRequiredStatuses': 'NOT_RUN',
            'limitation': 'Path/citation selection only; no semantic conformance, check execution, or reviewer authorization is proved.',
            'paths': rows, 'errors': errors, 'gate': 'FAIL' if errors else 'PASS'}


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
        code = 1 if report['errors'] else 0
    except (OSError, ValueError, TypeError) as exc:
        report = {'scope': 'UNKNOWN', 'gate': 'FAIL', 'paths': [], 'errors': [str(exc)], 'independentReview': 'NOT_PROVEN', 'remoteRequiredStatuses': 'NOT_RUN'}
        code = 2
    data=json.dumps(report,indent=2,ensure_ascii=True)+'\n'
    if a.output:
        # Caller owns the output; preserve previous evidence.
        with Path(a.output).open('x',encoding='utf-8') as f: f.write(data)
    print(f"Selection {report['gate']}: {len(report['paths'])} paths; {report['scope']}; independent review NOT_PROVEN")
    for error in report['errors']: print(error)
    return code

if __name__=='__main__':
    raise SystemExit(main())

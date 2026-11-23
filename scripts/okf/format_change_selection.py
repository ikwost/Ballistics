"""Render a bounded PR summary from the existing selection evidence artifact."""

import argparse
from collections import defaultdict
from html import escape
import json
import os
from pathlib import Path
import re
from urllib.parse import quote


def render(report, outcome, repository=None, limit=20, candidate_revision=None, candidate_repository=None):
    lines = ['## Documentation impact', '', f'Selection step: <code>{escape(outcome)}</code>.']
    if report is None:
        lines.extend(['', 'Selection evidence is unavailable.'])
        return '\n'.join(lines) + '\n'

    base, candidate = report.get('base'), report.get('candidate')
    candidate_rev = candidate_revision or candidate
    candidate_repo = candidate_repository or repository

    def ref(text, revision=None, query=None, fragment=None, repo_url=None):
        label = f'<code>{escape(text[:240])}</code>'
        target_repo = repo_url or repository
        if target_repo and revision and re.fullmatch(r'[0-9a-f]{40}|[0-9a-f]{64}', revision):
            url = f'{target_repo}/blob/{revision}/{quote(text)}'
            if query is not None:
                url += '?' + quote(query, safe='=&%')
            if fragment is not None:
                url += '#' + quote(fragment)
            return f'<a href="{escape(url, quote=True)}">{label}</a>'
        return label

    def citation(entry, revision, repo_url=None):
        if entry is None:
            return 'no citation'
        target = entry['target']
        if target['kind'] == 'repository':
            return ref(target['location'], revision, target.get('query'), target.get('fragment'), repo_url=repo_url)
        return ref(entry['resource'])

    contracts = defaultdict(list)
    present_in_candidate = set()
    for row in report.get('paths', []):
        before = set(row.get('baseConsumers', []))
        after = set(row.get('candidateConsumers', []))
        present_in_candidate.update(after)
        for doc in before | after:
            appearances = []
            if doc in before:
                appearances.append(f'base {ref(row["path"], base)}')
            if doc in after:
                appearances.append(f'candidate {ref(row["path"], candidate_rev, repo_url=candidate_repo)}')
            contracts[doc].append('Source changed: ' + ' · '.join(appearances))

    for change in report.get('citationChanges', []):
        doc = change['path']
        old, new = change['old'], change['new']
        if new is not None:
            present_in_candidate.add(doc)
        contracts[doc].append(
            f'Citation changed: base {citation(old, base)} → candidate {citation(new, candidate_rev, repo_url=candidate_repo)}'
        )

    errors = report.get('errors') or []
    total = sum(map(len, contracts.values()))
    lines.extend(['', f'{len(contracts)} affected contracts, {total} changes, {len(errors)} selection issues.'])
    if report.get('scope') == 'UNKNOWN':
        lines.append('The scope is unknown. The artifact preserves details available from the incomplete comparison.')
    if errors:
        lines.extend(['', '### Selection issues', ''])
        for err in errors[:15]:
            lines.append(f'- <code>{escape(str(err))}</code>')
        if len(errors) > 15:
            lines.append(f'- ... and {len(errors) - 15} more selection issues (see artifact).')
    shown = 0
    for doc in sorted(contracts):
        if shown >= limit:
            break
        revision = candidate_rev if doc in present_in_candidate else base
        doc_repo = candidate_repo if doc in present_in_candidate else repository
        lines.extend(['', f'- {ref(doc, revision, repo_url=doc_repo)}'])
        for entry in sorted(contracts[doc])[:limit - shown]:
            lines.append(f'  - {entry}')
            shown += 1
    if shown < total:
        lines.extend(['', f'Showing {shown} of {total} changes. See the per-OS selection artifact for the full list.'])
    return '\n'.join(lines) + '\n'


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--report', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    parser.add_argument('--outcome', required=True)
    args = parser.parse_args()
    report = None
    if args.report.is_file():
        try:
            report = json.loads(args.report.read_text(encoding='utf-8'))
        except (OSError, json.JSONDecodeError):
            report = None
    server = os.environ.get('GITHUB_SERVER_URL')
    repo = os.environ.get('GITHUB_REPOSITORY')
    repository = f'{server.rstrip("/")}/{repo}' if server and repo else None
    pr_head_sha = os.environ.get('PR_HEAD_SHA') or None
    pr_head_repo = os.environ.get('PR_HEAD_REPO')
    candidate_repository = f'{server.rstrip("/")}/{pr_head_repo}' if server and pr_head_repo else None
    with args.output.open('a', encoding='utf-8', newline='\n') as out:
        out.write(
            render(
                report,
                args.outcome,
                repository,
                candidate_revision=pr_head_sha,
                candidate_repository=candidate_repository,
            )
        )


if __name__ == '__main__':
    main()

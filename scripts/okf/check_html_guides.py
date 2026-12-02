"""Check bounded HTML path/selector inventory; prose still requires human review."""
import argparse
import json
import re
import subprocess
from pathlib import Path

import okf

PAGES = ('docs/interactive-guide.html', 'docs/decision-tree-flow.html', 'docs/doc-skills-matrix.html')
PATH = re.compile(r'''(?:file|path|contract):\s*["']((?:docs/|\.agents/|scripts/|app/|core/|feature/)[^"'\n<>]+)["']''')
EXT = r'(?:kts|kt|psd1|ps1|yaml|yml|html|json|toml|md|txt|xml|py|cjs)'
ROOT_PREFIX = r'(?:docs/|\.agents/|\.github/|scripts/|app/|core/|feature/|gradle/)'
ROOT_DOC = r'(?:AGENTS\.md|CLAUDE\.md|GEMINI\.md|README\.md|llms\.txt)'
INLINE_PATH = re.compile(
    rf'''(?<![A-Za-z0-9_./:-])(?:\.\./)?((?:{ROOT_PREFIX}[^\s"'`<>\)\}},;\]\[{{]+\.{EXT}|{ROOT_DOC})(?:#[^\s"'`<>\]\}},;\[\{{&]*)?)'''
)
PLACEHOLDER_TOKENS = ('*', '${', '...', '<', '>', '&lt;', '&gt;', '{', '}', '[', ']')
SELECTOR = re.compile(r'''-Class\s+["']?([A-Za-z_]\w*(?:\.[A-Za-z_]\w*)*)''')
TEST_SOURCE = re.compile(r'/src/(?:test|androidTest|commonTest|androidHostTest)/')


def _extract_paths(text):
    found = set(PATH.findall(text))
    for match in INLINE_PATH.finditer(text):
        prefix = text[max(0, match.start() - 120):match.start()].rsplit(None, 1)[-1:]
        if prefix and ('http://' in prefix[0] or 'https://' in prefix[0] or '://' in prefix[0]):
            continue
        candidate = match.group(1)
        if '#' in candidate:
            base, frag = candidate.split('#', 1)
            frag = frag.rstrip('.,;:)')
            candidate = f'{base}#{frag}' if frag else base
        if any(token in candidate for token in PLACEHOLDER_TOKENS):
            continue
        found.add(candidate)
    return sorted(found)


def inventory(repo):
    result = {}
    for name in PAGES:
        text = (repo / name).read_text(encoding='utf-8')
        result[name] = {'paths': _extract_paths(text), 'selectors': sorted(set(SELECTOR.findall(text)))}
    return result


def _exact_repo_file(repo: Path, base: str):
    parts = Path(base).parts
    if not parts or Path(base).is_absolute() or '..' in parts:
        return None
    repo_root = repo.resolve()
    current = repo_root
    try:
        for part in parts:
            current = next((child for child in current.iterdir() if child.name == part), None)
            if current is None:
                return None
            if not current.resolve(strict=True).is_relative_to(repo_root):
                return None
        if not (okf.exact_path(current, repo_root) and current.is_file()):
            return None
        return current
    except (OSError, RuntimeError):
        return None


def check(repo, registered, tracked):
    errors = []
    current = inventory(repo)
    if registered != {'schema': 1, 'pages': current}:
        errors.append('HTML inventory drift: review changes, then regenerate --update')
    for page, data in current.items():
        for path in data['paths']:
            base, has_frag, frag = path.partition('#')
            if not base or '..' in Path(base).parts:
                errors.append(f'{page}: invalid relative path {path}')
                continue
            target = _exact_repo_file(repo, base)
            if target is None:
                errors.append(f'{page}: missing canonical path {path}')
                continue
            if has_frag and frag:
                try:
                    if re.fullmatch(r'L\d+(?:-L\d+)?', frag):
                        nums = [int(n) for n in re.findall(r'\d+', frag)]
                        count = len(target.read_text(encoding='utf-8').splitlines())
                        if nums != sorted(nums) or any(n < 1 or n > count for n in nums):
                            errors.append(f'{page}: invalid line anchor {path}')
                    elif target.suffix in ('.md', '.txt'):
                        if frag not in okf.anchors(target.read_text(encoding='utf-8')):
                            errors.append(f'{page}: missing heading anchor {path}')
                except (OSError, UnicodeError):
                    errors.append(f'{page}: unreadable anchor target {path}')
        for selector in data['selectors']:
            matches = [
                p for p in tracked
                if p.startswith(('app/', 'core/', 'feature/'))
                and TEST_SOURCE.search(p)
                and Path(p).stem == selector.split('.')[-1]
            ]
            if len(matches) != 1:
                errors.append(f'{page}: selector {selector} resolves to {len(matches)} test filenames')
    return errors


def main():
    p = argparse.ArgumentParser(description=__doc__)
    p.add_argument('--repo-root', default='.')
    p.add_argument('--update', action='store_true')
    a = p.parse_args()
    repo = Path(a.repo_root).resolve()
    path = repo / 'scripts/agent/html-guide-inventory.json'
    if a.update:
        path.write_text(json.dumps({'schema': 1, 'pages': inventory(repo)}, indent=2) + '\n', encoding='utf-8', newline='\n')
    tracked = subprocess.run(['git', 'ls-files', '-z'], cwd=repo, capture_output=True, check=True).stdout.decode().split('\0')
    errors = check(repo, json.loads(path.read_text(encoding='utf-8')), tracked)
    for error in errors:
        print(error)
    if not errors:
        print('PASS: HTML inventoried paths and test filenames; prose, runner execution and browser behavior are separate')
    return 1 if errors else 0


if __name__ == '__main__':
    raise SystemExit(main())

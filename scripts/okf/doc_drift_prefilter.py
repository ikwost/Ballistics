"""Advisory behavioral doc-drift prefilter and bounded patch exporter.

Computes deterministic candidate contracts across living OKF guides/contracts,
structural governance files, and targeted APP-XX rows in implementation-status
without relying on brittle folder maps or loading large binary/test diffs.
"""
from __future__ import annotations

import argparse
from collections import Counter, defaultdict
import difflib
import json
import os
from pathlib import Path
import posixpath
import re
import subprocess
import sys

from check_change_selection import git_files, worktree_changes
from document_format import frontmatter
from repository_citations import (
    BUNDLE_INDEX,
    CitationTree,
    GitFile,
    citation_input_paths,
    read_citation_index,
)

LIVING_CONTRACT_TYPES = frozenset({'Architecture Guide', 'Feature Contract'})
LEDGER_DOC = 'docs/architecture/implementation-status.md'
GOVERNANCE_DOCS = frozenset({'AGENTS.md', 'llms.txt'})
ANDROID_APP_ROOTS = ('app', 'app/androidApp')
ANDROID_APP_MANIFESTS = tuple(f'{root}/src/main/AndroidManifest.xml' for root in ANDROID_APP_ROOTS)
ANDROID_APP_NAVIGATION = tuple(
    f'{root}/src/main/java/com/eli/ballisticspec/ui/navigation/AppScreenNavigation.kt'
    for root in ANDROID_APP_ROOTS
)
VERIFY_DOCS_PARTIAL_TRIGGERS = (
    *(f'{root}/build.gradle.kts' for root in ANDROID_APP_ROOTS),
    *ANDROID_APP_MANIFESTS,
    'core/common/src/main/res/xml/file_paths.xml',
    *ANDROID_APP_NAVIGATION,
)
CODE_EXTENSIONS = ('.kt', '.java', '.cpp', '.c', '.h', '.hpp')
KOTLIN_MODULE_ROOTS = ('app/', 'core/', 'feature/', 'shared/')
TEST_SOURCE_SETS = (
    '/src/test/', '/src/androidTest/', '/src/commonTest/',
    '/src/androidHostTest/', '/src/androidDeviceTest/',
    '/src/iosTest/', '/src/iosSimulatorArm64Test/', '/src/swiftTest/',
)
CORE_MODULE_FALLBACKS = frozenset({'core/designsystem', 'core/navigation', 'core/common'})
PATCH_CHUNK_MAX_LINES = 700
PATCH_CHUNK_MAX_BYTES = 40000
HUB_THRESHOLD = 6

_COMMENT_OR_STRING = re.compile(
    r'""".*?"""|"(?:\\.|[^"\\])*"|//[^\n]*|/\*.*?\*/',
    re.DOTALL,
)
_PACKAGE_RE = re.compile(r'^\s*package\s+([\w.]+)', re.MULTILINE)
_IMPORT_RE = re.compile(r'^\s*import\s+([\w.*]+)(?:\s+as\s+[A-Za-z_]\w*)?', re.MULTILINE)
_FQN_RE = re.compile(r'\b(com\.eli\.ballisticspec(?:\.[a-z_]\w*)+\.[A-Za-z_]\w*)\b')
_TYPE_DECL_RE = re.compile(
    r'^\s*(?:(?:public|private|protected|internal|abstract|sealed|open|final|'
    r'data|value|inline|enum|annotation|expect|actual|companion|fun)\s+)*'
    r'(?:class|interface|object|typealias)\s+([A-Za-z_]\w*)',
    re.MULTILINE,
)
_FUN_DECL_RE = re.compile(
    r'^(?:@[A-Za-z_]\w*(?:\([^)\n]*\))?\s+)*'
    r'(?:(?:public|internal|private|inline|suspend|operator|infix|tailrec|'
    r'external|actual)\s+)*fun\s+(?:<[^>]+>\s+)?'
    r'(?:[A-Za-z_][\w<>, ?.*]*\.)?([A-Za-z_]\w*)\s*\(',
    re.MULTILINE,
)
_PROP_DECL_RE = re.compile(
    r'^(?:@[A-Za-z_]\w*(?:\([^)\n]*\))?\s+)*'
    r'(?:(?:public|internal|private|const|lateinit)\s+)*'
    r'(?:val|var)\s+(?:<[^>]+>\s+)?'
    r'(?:[A-Za-z_][\w<>, ?.*]*\.)?([A-Za-z_]\w*)',
    re.MULTILINE,
)
_IDENT_RE = re.compile(r'\b([A-Za-z_]\w{4,})\b')
_MD_LINK_RE = re.compile(r'(?<!\\)\[[^\]]+\]\(([^)#\s]+)')
_MODULE_INCLUDE_RE = re.compile(r'include\("(:[^"]+)"\)')


def _git_env() -> dict[str, str]:
    return {
        **os.environ,
        'GIT_NO_LAZY_FETCH': '1',
        'GIT_NO_REPLACE_OBJECTS': '1',
    }


def git_bytes(repo: Path, *args: str, input_bytes: bytes | None = None) -> bytes:
    """Run git with unquoted paths and clean environment, returning raw stdout bytes."""
    run = subprocess.run(
        ['git', '-c', 'core.quotepath=false', *args],
        cwd=repo,
        input=input_bytes,
        capture_output=True,
        env=_git_env(),
    )
    if run.returncode:
        raise ValueError(run.stderr.decode('utf-8', 'replace').strip())
    return run.stdout


def git_text(repo: Path, *args: str, input_bytes: bytes | None = None) -> str:
    """Run git with unquoted paths and decode stdout cleanly."""
    return git_bytes(repo, *args, input_bytes=input_bytes).decode('utf-8', 'surrogateescape')


def batch_read_blobs(repo: Path, oids: list[str] | set[str]) -> dict[str, bytes]:
    """Read multiple Git blobs in one batched git cat-file --batch call."""
    unique_oids = sorted({oid for oid in oids if oid})
    if not unique_oids:
        return {}
    request = ('\n'.join(unique_oids) + '\n').encode('ascii')
    raw = git_bytes(repo, 'cat-file', '--batch', input_bytes=request)
    stream = memoryview(raw)
    blobs: dict[str, bytes] = {}
    pos = 0
    total_len = len(raw)
    for oid in unique_oids:
        nl = raw.find(b'\n', pos)
        if nl < 0:
            raise ValueError(f'incomplete git cat-file header for {oid}')
        header = raw[pos:nl].split()
        pos = nl + 1
        oid_bytes = oid.encode('ascii')
        if header == [oid_bytes, b'missing']:
            continue
        if len(header) != 3 or header[:2] != [oid_bytes, b'blob']:
            raise ValueError(f'invalid response while reading Git blob {oid}')
        size = int(header[2])
        if pos + size + 1 > total_len:
            raise ValueError(f'truncated Git blob payload for {oid}')
        blobs[oid] = bytes(stream[pos:pos + size])
        pos += size + 1  # skip trailing '\n'
    return blobs


class RevisionReader:
    """Reads text/bytes safely from either a Git tree/blobs map or a worktree overlay."""

    def __init__(
        self,
        repo: Path,
        files: dict[str, GitFile],
        blobs: dict[str, bytes] | None = None,
        *,
        worktree: bool = False,
        working_paths: set[str] | None = None,
    ):
        self.repo = repo
        self.files = files
        self.blobs = dict(blobs or {})
        self.worktree = worktree
        self.working_paths = working_paths
        self._text_cache: dict[str, str] = {}

    def available_paths(self) -> set[str]:
        if self.worktree and self.working_paths is not None:
            return set(self.working_paths)
        return set(self.files.keys())

    def preload(self, paths: set[str] | list[str]) -> None:
        if self.worktree:
            return
        needed = [
            self.files[p].oid
            for p in paths
            if p in self.files
            and self.files[p].mode in ('100644', '100755')
            and self.files[p].oid not in self.blobs
        ]
        if needed:
            self.blobs.update(batch_read_blobs(self.repo, needed))

    def _safe_worktree_file(self, rel_path: str) -> Path | None:
        if self.working_paths is not None and rel_path not in self.working_paths:
            return None
        current = self.repo
        for part in rel_path.split('/'):
            if not part or part in ('.', '..'):
                return None
            current = current / part
            if current.is_symlink() or current.is_junction():
                return None
        return current if current.is_file() else None

    def read_bytes(self, rel_path: str) -> bytes | None:
        if self.worktree:
            target = self._safe_worktree_file(rel_path)
            if target is not None:
                return target.read_bytes()
            return None
        entry = self.files.get(rel_path)
        if not entry or entry.mode not in ('100644', '100755'):
            return None
        if entry.oid not in self.blobs:
            self.blobs.update(batch_read_blobs(self.repo, [entry.oid]))
        return self.blobs.get(entry.oid)

    def read_text(self, rel_path: str) -> str | None:
        if rel_path in self._text_cache:
            return self._text_cache[rel_path]
        raw = self.read_bytes(rel_path)
        if raw is None:
            return None
        text = raw.decode('utf-8-sig', 'replace')
        self._text_cache[rel_path] = text
        return text


def _parse_name_status_z(payload: str) -> list[tuple[str, str | None, str]]:
    """Parse git diff --name-status -M -z output into (status, old_path, path)."""
    tokens = payload.split('\0')
    if tokens and tokens[-1] == '':
        tokens.pop()
    entries: list[tuple[str, str | None, str]] = []
    i = 0
    while i < len(tokens):
        status = tokens[i]
        i += 1
        if not status:
            continue
        code = status[0]
        if code in ('R', 'C'):
            if i + 1 >= len(tokens):
                break
            old_path, new_path = tokens[i], tokens[i + 1]
            i += 2
            entries.append((code, old_path, new_path))
        else:
            if i >= len(tokens):
                break
            path = tokens[i]
            i += 1
            entries.append((code, None, path))
    return entries


def _parse_numstat_z(payload: str) -> dict[str, tuple[bool, int, int, str | None]]:
    """Parse git diff --numstat -M -z output keyed by destination path."""
    tokens = payload.split('\0')
    if tokens and tokens[-1] == '':
        tokens.pop()
    stats: dict[str, tuple[bool, int, int, str | None]] = {}
    i = 0
    while i < len(tokens):
        record = tokens[i]
        i += 1
        if not record:
            continue
        parts = record.split('\t', 2)
        if len(parts) != 3:
            continue
        added_s, deleted_s, rest = parts
        is_binary = added_s == '-' or deleted_s == '-'
        added = 0 if is_binary else int(added_s)
        deleted = 0 if is_binary else int(deleted_s)
        if rest == '':
            if i + 1 >= len(tokens):
                break
            old_path, new_path = tokens[i], tokens[i + 1]
            i += 2
            stats[new_path] = (is_binary, added, deleted, old_path)
        else:
            stats[rest] = (is_binary, added, deleted, None)
    return stats


def _is_binary_bytes(raw: bytes | None) -> bool:
    return bool(raw is not None and b'\x00' in raw[:8192])


def collect_diff_metadata(
    repo: Path,
    merge_base: str,
    candidate_oid: str,
    worktree: bool,
    reader: RevisionReader,
) -> tuple[list[dict], dict | None]:
    """Collect metadata-only file change entries before inspecting content diffs."""
    if worktree:
        ns_raw = git_text(repo, 'diff', '--name-status', '-M', '-z', merge_base)
        num_raw = git_text(repo, 'diff', '--numstat', '-M', '-z', merge_base)
        staged = sorted(
            filter(None, git_text(repo, 'diff', '--no-renames', '--name-only', '-z', '--cached', candidate_oid).split('\0'))
        )
        unstaged = sorted(
            filter(None, git_text(repo, 'diff', '--no-renames', '--name-only', '-z').split('\0'))
        )
        untracked = sorted(
            filter(None, git_text(repo, 'ls-files', '--others', '--exclude-standard', '-z').split('\0'))
        )
        worktree_meta = {
            'stagedPaths': staged,
            'unstagedPaths': unstaged,
            'untrackedPaths': untracked,
        }
    else:
        ns_raw = git_text(repo, 'diff', '--name-status', '-M', '-z', merge_base, candidate_oid)
        num_raw = git_text(repo, 'diff', '--numstat', '-M', '-z', merge_base, candidate_oid)
        untracked = []
        worktree_meta = None

    numstats = _parse_numstat_z(num_raw)
    entries: list[dict] = []
    seen_paths: set[str] = set()
    for status, old_path, path in _parse_name_status_z(ns_raw):
        seen_paths.add(path)
        is_binary, added, deleted, stat_old = numstats.get(path, (False, 0, 0, None))
        entries.append({
            'path': path,
            'oldPath': old_path or stat_old,
            'status': status,
            'isBinary': is_binary,
            'addedLines': added,
            'deletedLines': deleted,
            'untracked': False,
        })

    for path in untracked:
        if path in seen_paths:
            continue
        raw = reader.read_bytes(path)
        is_bin = _is_binary_bytes(raw)
        line_count = 0 if (raw is None or is_bin) else len(raw.decode('utf-8', 'replace').splitlines())
        entries.append({
            'path': path,
            'oldPath': None,
            'status': 'A',
            'isBinary': is_bin,
            'addedLines': line_count,
            'deletedLines': 0,
            'untracked': True,
        })

    entries.sort(key=lambda item: item['path'])
    return entries, worktree_meta


def is_production_kotlin(path: str) -> bool:
    return (
        path.startswith(KOTLIN_MODULE_ROOTS)
        and path.endswith('.kt')
        and not any(source_set in path for source_set in TEST_SOURCE_SETS)
        and '/src/debug/' not in path
    )


def classify_path_tier(entry: dict, direct_docs: set[str]) -> int:
    """Classify changed file into Tier 1 (behavioral), Tier 2 (low-priority), or Tier 3 (excluded)."""
    path = entry['path']
    if entry['isBinary']:
        return 3
    if path.startswith('docs/') or path.startswith('.agents/') or path == '.github/change-selection.json':
        return 3
    if '/' not in path and path.endswith(('.md', '.txt', '.rst', '.adoc')):
        return 3
    if any(source_set in path for source_set in TEST_SOURCE_SETS):
        return 1 if direct_docs else 3
    if '/res/values-' in path and path.endswith('/strings.xml'):
        return 1 if direct_docs else 3
    if path.startswith(KOTLIN_MODULE_ROOTS) and '/src/debug/' in path:
        return 1 if direct_docs else 2
    if path == 'core/common/src/main/res/values/strings.xml':
        return 2
    if path.startswith(KOTLIN_MODULE_ROOTS) and path.endswith(CODE_EXTENSIONS):
        return 1
    if path.startswith('iosApp/') and path.endswith(('.swift', '.xcstrings')):
        return 1
    if (
        path in ANDROID_APP_MANIFESTS
        or (path.startswith('core/common/src/main/res/xml/') and path.endswith('.xml'))
        or (path.startswith(('core/data/schemas/', 'core/database/schemas/')) and path.endswith('.json'))
        or path in (
            'settings.gradle.kts',
            'build.gradle.kts',
            'gradle/libs.versions.toml',
            'gradle.properties',
            'gradlew',
            'gradlew.bat',
            'gradle/gradle-daemon-jvm.properties',
        )
        or path.startswith('gradle/wrapper/')
        or path.endswith('/build.gradle.kts')
        or (path.startswith('scripts/agent/') and path.endswith(('.ps1', '.psd1')))
        or (path.startswith('scripts/okf/') and path.endswith('.py'))
        or (path.startswith('.github/workflows/') and path.endswith(('.yml', '.yaml')))
    ):
        return 1
    return 1 if direct_docs else 3


def classify_target_docs(reader: RevisionReader, available_paths: set[str]) -> tuple[dict[str, str], bool]:
    """Inspect docs/**/*.md frontmatter types to isolate living contracts and the ledger."""
    doc_types: dict[str, str] = {}
    has_ledger = False
    for path in sorted(available_paths):
        if not path.startswith('docs/') or not path.endswith('.md'):
            continue
        if path in (BUNDLE_INDEX, 'docs/log.md', 'docs/architecture/README.md'):
            continue
        raw = reader.read_text(path)
        if not raw:
            continue
        try:
            parsed = frontmatter(raw, strict=False, version='0.3')
        except Exception:
            continue
        doc_type = parsed.frontmatter.get('type')
        if not isinstance(doc_type, str):
            continue
        if doc_type in LIVING_CONTRACT_TYPES:
            doc_types[path] = doc_type
        elif path == LEDGER_DOC:
            has_ledger = True
    return doc_types, has_ledger


def discover_paired_skills(reader: RevisionReader, available_paths: set[str]) -> dict[str, list[str]]:
    """Map OKF contracts to paired .agents/skills/*/SKILL.md routers from primary contract links."""
    mapping: dict[str, set[str]] = defaultdict(set)
    skill_paths = sorted(
        p for p in available_paths if p.startswith('.agents/skills/') and p.endswith('/SKILL.md')
    )
    reader.preload(skill_paths)
    for skill_path in skill_paths:
        text = reader.read_text(skill_path)
        if not text:
            continue
        # Only inspect text before "## Entry points" (or first contract block) so secondary links do not pollute pairing.
        head = re.split(r'(?im)^##\s+Entry\s+points\b', text, maxsplit=1)[0]
        header_lines = [
            line for line in head.splitlines()
            if 'OKF contract' in line or line.lstrip().startswith('- **Contracts:**')
        ]
        scan_text = '\n'.join(header_lines) if header_lines else head
        parent = posixpath.dirname(skill_path)
        for match in _MD_LINK_RE.finditer(scan_text):
            target = match.group(1)
            if target.startswith(('http://', 'https://')):
                continue
            resolved = posixpath.normpath(posixpath.join(parent, target))
            if re.fullmatch(r'docs/(?:architecture|features)/[^/]+\.md', resolved):
                mapping[resolved].add(skill_path)
    return {doc: sorted(skills) for doc, skills in mapping.items()}


def discover_gradle_modules(reader: RevisionReader) -> list[str]:
    """Derive Gradle module directories from settings.gradle.kts, falling back cleanly."""
    raw = reader.read_text('settings.gradle.kts') or ''
    modules = []
    for match in _MODULE_INCLUDE_RE.finditer(raw):
        mod_path = match.group(1).lstrip(':').replace(':', '/')
        if mod_path:
            modules.append(mod_path)
    return sorted(set(modules), key=len, reverse=True)


def module_for_path(path: str, modules: list[str]) -> str | None:
    for mod in modules:
        if path.startswith(mod + '/'):
            return mod
    return None


def _strip_comments_preserve_strings(text: str) -> str:
    def repl(match: re.Match[str]) -> str:
        token = match.group(0)
        if token.startswith('/'):
            return '\n' * token.count('\n') if token.startswith('/*') else ' '
        return token

    return _COMMENT_OR_STRING.sub(repl, text)


class KotlinReferenceIndex:
    """Lightweight 1-hop Kotlin symbol/import/FQN/same-package reference graph."""

    def __init__(self, reader: RevisionReader, kt_paths: list[str]):
        self.files = kt_paths
        self.package_of: dict[str, str] = {}
        self.exports_by_file: dict[str, set[str]] = {}
        self.symbol_owners: dict[tuple[str, str], set[str]] = defaultdict(set)
        self.package_files: dict[str, set[str]] = defaultdict(set)
        self.imports_by_file: dict[str, tuple[set[str], set[str]]] = {}
        self.fqns_by_file: dict[str, set[tuple[str, str]]] = {}
        self.idents_by_file: dict[str, set[str]] = {}
        self.forward_edges: dict[str, set[str]] = defaultdict(set)
        self.reverse_edges: dict[str, set[str]] = defaultdict(set)
        self._build(reader)

    def _build(self, reader: RevisionReader) -> None:
        reader.preload(self.files)
        for path in self.files:
            raw = reader.read_text(path)
            if raw is None:
                continue
            clean = _strip_comments_preserve_strings(raw)
            pkg_match = _PACKAGE_RE.search(clean)
            pkg = pkg_match.group(1) if pkg_match else ''
            self.package_of[path] = pkg
            if pkg:
                self.package_files[pkg].add(path)

            exports = set(_TYPE_DECL_RE.findall(clean))
            exports.update(_FUN_DECL_RE.findall(clean))
            exports.update(_PROP_DECL_RE.findall(clean))
            stem = Path(path).stem
            if stem and stem[0].isupper():
                exports.add(stem)
            self.exports_by_file[path] = exports
            if pkg:
                for sym in exports:
                    self.symbol_owners[(pkg, sym)].add(path)

            exact_imports: set[str] = set()
            star_pkgs: set[str] = set()
            for imp in _IMPORT_RE.findall(clean):
                if not imp.startswith('com.eli.ballisticspec'):
                    continue
                if imp.endswith('.*'):
                    star_pkgs.add(imp[:-2])
                else:
                    exact_imports.add(imp)
            self.imports_by_file[path] = (exact_imports, star_pkgs)
            fqns: set[tuple[str, str]] = set()
            for fqn in _FQN_RE.findall(clean):
                pkg_part, _, sym_part = fqn.rpartition('.')
                if pkg_part and sym_part:
                    fqns.add((pkg_part, sym_part))
            self.fqns_by_file[path] = fqns
            self.idents_by_file[path] = set(_IDENT_RE.findall(clean))

        for src in self.files:
            pkg = self.package_of.get(src, '')
            exact_imports, star_pkgs = self.imports_by_file.get(src, (set(), set()))
            fqns = self.fqns_by_file.get(src, set())
            idents = self.idents_by_file.get(src, set())
            targets: set[str] = set()

            for imp in exact_imports:
                imp_pkg, _, imp_sym = imp.rpartition('.')
                owners = self.symbol_owners.get((imp_pkg, imp_sym), ())
                if owners:
                    targets.update(owners)
                elif imp_pkg:
                    # Kotlin nested symbol import (e.g. pkg.Outer.Inner)
                    outer_pkg, _, outer_sym = imp_pkg.rpartition('.')
                    if outer_pkg and outer_sym:
                        targets.update(self.symbol_owners.get((outer_pkg, outer_sym), ()))
            for star_pkg in star_pkgs:
                targets.update(self.package_files.get(star_pkg, ()))
            for f_pkg, f_sym in fqns:
                targets.update(self.symbol_owners.get((f_pkg, f_sym), ()))

            if pkg:
                for sibling in self.package_files.get(pkg, ()):
                    if sibling == src:
                        continue
                    for sym in self.exports_by_file.get(sibling, ()):
                        if ((sym[0].isupper() and len(sym) >= 5) or len(sym) >= 8) and sym in idents:
                            targets.add(sibling)
                            break

            targets.discard(src)
            if targets:
                self.forward_edges[src] = targets
                for dst in targets:
                    self.reverse_edges[dst].add(src)


def is_wiring_hub(path: str) -> bool:
    """True for DI graphs/modules and AppScreenNavigation router that should not act as transitive bridges."""
    return (
        path.endswith('/AppModule.kt')
        or path in ANDROID_APP_NAVIGATION
        or ('/di/' in path and (path.endswith('Module.kt') or path.endswith('Bindings.kt') or path.endswith('Graph.kt')))
        or path.endswith('AppGraph.kt')
    )


def build_directory_and_module_affinities(
    living_docs: dict[str, str],
    base_index,
    candidate_index,
    modules: list[str],
) -> tuple[dict[str, tuple[set[str], set[str]]], dict[str, Counter[str]], dict[str, Counter[str]]]:
    """Auto-derive specific-directory affinity (<=2 docs) and module citation counts."""
    dir_all: dict[str, set[str]] = defaultdict(set)
    dir_features: dict[str, set[str]] = defaultdict(set)
    mod_all: dict[str, Counter[str]] = defaultdict(Counter)
    mod_features: dict[str, Counter[str]] = defaultdict(Counter)

    seen_pairs: set[tuple[str, str]] = set()
    for index in (base_index, candidate_index):
        for src_path, docs in index.consumers.items():
            for doc in docs:
                if doc in living_docs:
                    seen_pairs.add((doc, src_path))

    for doc, src_path in seen_pairs:
        doc_type = living_docs[doc]
        parent = posixpath.dirname(src_path)
        dir_all[parent].add(doc)
        if doc_type == 'Feature Contract':
            dir_features[parent].add(doc)
        mod = module_for_path(src_path, modules)
        if mod:
            mod_all[mod][doc] += 1
            if doc_type == 'Feature Contract':
                mod_features[mod][doc] += 1

    specific_dirs: dict[str, tuple[set[str], set[str]]] = {}
    for directory in dir_all.keys() | dir_features.keys():
        all_set = dir_all[directory] if 1 <= len(dir_all[directory]) <= 2 else set()
        feat_set = dir_features[directory] if 1 <= len(dir_features[directory]) <= 2 else set()
        if all_set or feat_set:
            specific_dirs[directory] = (all_set, feat_set)
    return specific_dirs, mod_all, mod_features


def _module_owner_fallback(
    path: str,
    modules: list[str],
    mod_all: dict[str, Counter[str]],
    mod_features: dict[str, Counter[str]],
) -> str | None:
    mod = module_for_path(path, modules)
    if not mod:
        return None
    if mod.startswith('feature/'):
        counts = mod_features.get(mod)
        if not counts:
            return None
        total = sum(counts.values())
        top_doc, top_count = counts.most_common(1)[0]
        if len(counts) == 1 or (top_count / total) >= 0.75:
            return top_doc
        return None
    if mod in CORE_MODULE_FALLBACKS:
        counts = mod_all.get(mod)
        if not counts:
            return None
        total = sum(counts.values())
        top_doc, top_count = counts.most_common(1)[0]
        if (top_count / total) >= 0.50:
            return top_doc
    return None


def structural_matches_for_path(path: str) -> list[tuple[str, str, bool]]:
    """Return (target_doc, reason, verify_docs_partial) structural cross-cutting rules."""
    hits: list[tuple[str, str, bool]] = []
    if path == 'settings.gradle.kts' or path == 'build.gradle.kts' or path.endswith('/build.gradle.kts'):
        hits.append(('docs/architecture/mvi-architecture.md', 'structural:gradle_build', False))
        hits.append(('llms.txt', 'structural:gradle_build', False))
    if path == 'gradle/libs.versions.toml':
        hits.append(('llms.txt', 'structural:version_catalog', False))
    if path.startswith(('core/data/schemas/', 'core/database/schemas/')) or re.search(r'/data/(?:dao|entity|database|mapper|repository)/', path):
        hits.append(('docs/architecture/data-layer.md', 'structural:room_or_data_layer', False))
    if path.endswith('/AppModule.kt') or ('/di/' in path and path.endswith('Module.kt')):
        hits.append(('docs/architecture/mvi-architecture.md', 'structural:koin_di', False))
    if path.endswith('AppGraph.kt') or ('/di/' in path and (path.endswith('Bindings.kt') or path.endswith('Graph.kt'))):
        hits.append(('docs/architecture/mvi-architecture.md', 'structural:metro_di', False))
    if path == 'core/common/src/main/res/values/strings.xml':
        hits.append(('docs/architecture/design-system.md', 'structural:base_strings', False))
    if path in VERIFY_DOCS_PARTIAL_TRIGGERS or (path.startswith('scripts/agent/') and path.endswith('.ps1')):
        hits.append(('AGENTS.md', 'structural:agent_registry_or_harness', True))
    return hits


def match_ledger_rows(ledger_text: str, source_paths: list[str]) -> list[str]:
    """Match Table 1 APP-XX rows (excluding Table 2 Evidence Ledger), Operational limitations, and footnotes."""
    lines = ledger_text.splitlines()
    table1_rows: list[tuple[str, str]] = []
    op_lim_lines: list[str] = []
    footnotes: dict[str, str] = {}

    section = 'preamble'
    for line in lines:
        if line.startswith('| ID | Implemented behavior'):
            section = 'table1'
            continue
        if line.startswith('## Operational limitations'):
            section = 'op_limitations'
            continue
        if line.startswith('## Evidence ledger'):
            section = 'post_table1'
            continue

        if section == 'table1' and line.startswith('| APP-'):
            parts = [p.strip() for p in line.split('|')]
            if len(parts) >= 3 and parts[1].startswith('APP-'):
                table1_rows.append((parts[1], line))
        elif section == 'op_limitations':
            op_lim_lines.append(line)

        fn_match = re.match(r'^\[\^([^\]]+)\]:\s*(.+)$', line)
        if fn_match:
            footnotes[fn_match.group(1)] = fn_match.group(2)

    op_lim_text = '\n'.join(op_lim_lines)
    matched: set[str] = set()
    for src in source_paths:
        src_matched = False
        stem = Path(src).stem
        stem_re = re.compile(rf'(?<![A-Za-z0-9_]){re.escape(stem)}(?![A-Za-z0-9_])') if stem else None
        rel_from_arch = posixpath.relpath(src, 'docs/architecture')

        def _text_matches(text: str) -> bool:
            if rel_from_arch in text or src in text:
                return True
            if stem_re and len(stem) >= 4 and stem_re.search(text):
                return True
            return False

        matched_fns = [fn_id for fn_id, fn_text in footnotes.items() if _text_matches(fn_text)]
        for fn_id in matched_fns:
            matched.add(f'footnote:[^{fn_id}]')
            src_matched = True

        for app_id, row_line in table1_rows:
            if _text_matches(row_line) or any(f'[^{fn_id}]' in row_line for fn_id in matched_fns):
                matched.add(app_id)
                src_matched = True

        if op_lim_text and (_text_matches(op_lim_text) or any(f'[^{fn_id}]' in op_lim_text for fn_id in matched_fns)):
            matched.add('OPERATIONAL_LIMITATIONS')
            src_matched = True

        if not src_matched:
            matched.add('UNMAPPED_INSPECT_L56_L88')

    return sorted(matched)


def _direct_docs_for_entry(entry: dict, index_a, index_b, allowed: set[str] | None = None) -> set[str]:
    docs: set[str] = set()
    lookup_paths = [entry['path']]
    if entry.get('oldPath'):
        lookup_paths.append(entry['oldPath'])
    for p in lookup_paths:
        docs.update(index_a.consumers.get(p, ()))
        docs.update(index_b.consumers.get(p, ()))
    if allowed is not None:
        docs = {d for d in docs if d in allowed}
    return docs


def _contracts_for_kotlin_node(
    path: str,
    living_docs: dict[str, str],
    base_index,
    candidate_index,
    specific_dirs: dict[str, tuple[set[str], set[str]]],
    prefer_feature_for_feature_path: bool = True,
) -> set[str]:
    direct = {
        d for d in (base_index.consumers.get(path, set()) | candidate_index.consumers.get(path, set()))
        if d in living_docs
    }
    if direct:
        if prefer_feature_for_feature_path and path.startswith('feature/'):
            feat_only = {d for d in direct if living_docs[d] == 'Feature Contract'}
            if feat_only:
                return feat_only
        return direct
    parent = posixpath.dirname(path)
    if parent in specific_dirs:
        all_set, feat_set = specific_dirs[parent]
        return set(feat_set) if path.startswith('feature/') else set(all_set)
    return set()


def _deleted_kt_symbols(
    reader_base: RevisionReader,
    deleted_paths: list[str],
    kt_graph: KotlinReferenceIndex,
) -> dict[str, set[str]]:
    """Find remaining candidate files that still import/reference symbols from deleted .kt files."""
    if not deleted_paths:
        return {}
    reader_base.preload(deleted_paths)
    deleted_reverse: dict[str, set[str]] = defaultdict(set)
    for dpath in deleted_paths:
        raw = reader_base.read_text(dpath)
        if not raw:
            continue
        clean = _strip_comments_preserve_strings(raw)
        pkg_m = _PACKAGE_RE.search(clean)
        pkg = pkg_m.group(1) if pkg_m else ''
        exports = set(_TYPE_DECL_RE.findall(clean)) | set(_FUN_DECL_RE.findall(clean)) | set(_PROP_DECL_RE.findall(clean))
        stem = Path(dpath).stem
        if stem and stem[0].isupper():
            exports.add(stem)
        if not pkg:
            continue
        for cpath in kt_graph.files:
            exact_imports, star_pkgs = kt_graph.imports_by_file.get(cpath, (set(), set()))
            fqns = kt_graph.fqns_by_file.get(cpath, set())
            if pkg in star_pkgs or any(f'{pkg}.{sym}' in exact_imports for sym in exports) or any(fp == pkg and fs in exports for fp, fs in fqns):
                deleted_reverse[dpath].add(cpath)
            elif kt_graph.package_of.get(cpath) == pkg:
                idents = kt_graph.idents_by_file.get(cpath, set())
                if any(((sym[0].isupper() and len(sym) >= 5) or len(sym) >= 8) and sym in idents for sym in exports):
                    deleted_reverse[dpath].add(cpath)
    return deleted_reverse


def _stream_patch_for_file(
    repo: Path,
    merge_base: str,
    candidate_oid: str,
    worktree: bool,
    entry: dict,
    reader_cand: RevisionReader,
    patch_context: int,
    max_patch_bytes: int,
) -> tuple[str, bool]:
    """Stream git diff for a single behavioral non-binary file with hard byte cap."""
    path = entry['path']
    if entry.get('untracked'):
        raw = reader_cand.read_bytes(path) or b''
        text = raw.decode('utf-8', 'replace')
        lines = text.splitlines(keepends=True)
        diff_lines = list(
            difflib.unified_diff(
                [],
                lines,
                fromfile='/dev/null',
                tofile=f'b/{path}',
                lineterm='',
                n=patch_context,
            )
        )
        # Format header cleanly with trailing newlines per hunk line
        header = [f'diff --git a/{path} b/{path}', 'new file mode 100644']
        rendered = []
        for idx, dl in enumerate(diff_lines):
            rendered.append(dl.rstrip('\r\n') + '\n')
        body = '\n'.join(header) + '\n' + ''.join(rendered)
        encoded = body.encode('utf-8', 'replace')
        if len(encoded) > max_patch_bytes:
            trimmed = encoded[:max_patch_bytes].decode('utf-8', 'ignore')
            return trimmed + f'\n... [truncated at {max_patch_bytes} bytes]\n', True
        return body, False

    cmd = ['git', '-c', 'core.quotepath=false', 'diff', '-M', f'-U{patch_context}']
    if worktree:
        cmd.append(merge_base)
    else:
        cmd.extend([merge_base, candidate_oid])
    cmd.append('--')
    if entry.get('oldPath'):
        cmd.append(entry['oldPath'])
    cmd.append(path)

    proc = subprocess.Popen(cmd, cwd=repo, stdout=subprocess.PIPE, stderr=subprocess.PIPE, env=_git_env())
    assert proc.stdout is not None and proc.stderr is not None
    chunks: list[bytes] = []
    collected = 0
    truncated = False
    while True:
        block = proc.stdout.read(8192)
        if not block:
            break
        remaining = max_patch_bytes - collected
        if remaining <= 0:
            truncated = True
            proc.terminate()
            break
        if len(block) > remaining:
            chunks.append(block[:remaining])
            collected += remaining
            truncated = True
            proc.terminate()
            break
        chunks.append(block)
        collected += len(block)

    proc.stdout.close()
    stderr_bytes = proc.stderr.read()
    proc.stderr.close()
    rc = proc.wait()
    if rc and not truncated:
        raise ValueError(stderr_bytes.decode('utf-8', 'replace').strip() or f'git diff failed for {path}')

    text = b''.join(chunks).replace(b'\r\n', b'\n').decode('utf-8', 'replace')
    if truncated:
        if text and not text.endswith('\n'):
            text += '\n'
        text += f'... [truncated at {max_patch_bytes} bytes]\n'
    return text, truncated


def _split_line_chunks(lines: list[str], start_line_1: int) -> list[list[int]]:
    """Partition 1-based line ranges so each read_file chunk is <=700 lines and <=40,000 bytes."""
    if not lines:
        return []
    chunks: list[list[int]] = []
    chunk_start = start_line_1
    chunk_lines = 0
    chunk_bytes = 0
    for idx, line in enumerate(lines):
        line_bytes = len((line + '\n').encode('utf-8', 'replace'))
        if chunk_lines > 0 and (chunk_lines + 1 > PATCH_CHUNK_MAX_LINES or chunk_bytes + line_bytes > PATCH_CHUNK_MAX_BYTES):
            chunks.append([chunk_start, chunk_start + chunk_lines - 1])
            chunk_start = start_line_1 + idx
            chunk_lines = 0
            chunk_bytes = 0
        chunk_lines += 1
        chunk_bytes += line_bytes
    if chunk_lines > 0:
        chunks.append([chunk_start, chunk_start + chunk_lines - 1])
    return chunks


def evaluate_prefilter(
    repo: Path,
    base: str,
    candidate: str = 'HEAD',
    worktree: bool = False,
    write_patch_path: Path | None = None,
    patch_context: int = 8,
    max_patch_bytes: int = 122880,
) -> dict:
    """Evaluate 3-tier behavioral doc-drift prefilter and optionally write chunked patch."""
    base_oid = git_text(repo, 'rev-parse', '--verify', f'{base}^{{commit}}').strip()
    candidate_oid = git_text(repo, 'rev-parse', '--verify', f'{candidate}^{{commit}}').strip()
    head_oid = git_text(repo, 'rev-parse', 'HEAD').strip()
    if worktree and candidate_oid != head_oid:
        raise ValueError('WORKTREE mode requires HEAD as --candidate')
    merge_base = git_text(repo, 'merge-base', base_oid, candidate_oid).strip()
    base_diverged = merge_base != base_oid

    base_files = git_files(repo, merge_base)
    cand_files = base_files if (not worktree and merge_base == candidate_oid) else git_files(repo, candidate_oid)

    edited_worktree = worktree_changes(repo, candidate_oid) if worktree else set()
    working_paths = (
        set(filter(None, git_text(repo, 'ls-files', '--cached', '--others', '--exclude-standard', '-z').split('\0')))
        if worktree else None
    )

    doc_blobs = git_blobs_for_citations(repo, base_files, {} if worktree else cand_files)
    base_index = read_citation_index(CitationTree(repo, base_files, doc_blobs))
    if worktree:
        cand_index = read_citation_index(
            CitationTree(repo, cand_files, doc_blobs, working_paths=working_paths, edited_paths=edited_worktree)
        )
    else:
        cand_index = base_index if merge_base == candidate_oid else read_citation_index(CitationTree(repo, cand_files, doc_blobs))

    partial = bool(base_index.errors or cand_index.errors)
    scope = 'UNKNOWN' if partial else ('WORKTREE_ONLY' if worktree else 'GIT_CANDIDATE')

    base_reader = RevisionReader(repo, base_files, doc_blobs, worktree=False)
    cand_reader = RevisionReader(repo, cand_files, doc_blobs, worktree=worktree, working_paths=working_paths)
    cand_paths = cand_reader.available_paths()

    diff_entries, worktree_meta = collect_diff_metadata(repo, merge_base, candidate_oid, worktree, cand_reader)
    touched_raw_paths: set[str] = set()
    for entry in diff_entries:
        touched_raw_paths.add(entry['path'])
        if entry.get('oldPath'):
            touched_raw_paths.add(entry['oldPath'])

    living_docs, has_ledger = classify_target_docs(cand_reader, cand_paths)
    paired_skills = discover_paired_skills(cand_reader, cand_paths)
    modules = discover_gradle_modules(cand_reader)
    specific_dirs, mod_all, mod_features = build_directory_and_module_affinities(living_docs, base_index, cand_index, modules)

    # Index Kotlin production reference graph for candidate main .kt files
    cand_kt_files = sorted(p for p in cand_paths if is_production_kotlin(p))
    kt_graph = KotlinReferenceIndex(cand_reader, cand_kt_files)
    living_set = set(living_docs.keys())

    classified_files: list[dict] = []
    tier1_entries: list[dict] = []
    candidate_records: dict[str, dict] = {}
    governance_records: dict[str, dict] = {}
    hub_alerts: list[dict] = []
    ledger_triggers: list[str] = []
    skipped_adrs: set[str] = set()

    def _record_hit(target_map: dict[str, dict], doc: str, tier_label: str, reason: str, src_path: str, verify_partial: bool = False) -> None:
        rec = target_map.get(doc)
        if rec is None:
            rec = {
                'doc': doc,
                'docType': living_docs.get(doc, 'Governance' if doc in GOVERNANCE_DOCS else 'Ledger'),
                'tier': tier_label,
                'reasons': set(),
                'sources': set(),
                'pairedSkills': paired_skills.get(doc, []),
                'docTouchedInDiff': doc in touched_raw_paths,
                'verifyDocsPartial': False,
            }
            target_map[doc] = rec
        # Keep highest-priority tier label (DIRECT < BEHAVIORAL_EXPANDED < HUB_DOMINANT < LEDGER_ADVISORY)
        tier_rank = {'DIRECT': 0, 'STRUCTURAL': 1, 'SPECIFIC_DIR': 2, 'MODULE_OWNER': 3, 'REVERSE_1HOP': 4, 'HUB_DOMINANT': 5, 'FORWARD_1HOP': 6}
        if tier_rank.get(tier_label, 9) < tier_rank.get(rec['tier'], 9):
            rec['tier'] = tier_label
        rec['reasons'].add(reason)
        rec['sources'].add(src_path)
        if verify_partial:
            rec['verifyDocsPartial'] = True

    deleted_kt_paths = [
        e['path'] for e in diff_entries
        if e['status'] == 'D' and is_production_kotlin(e['path'])
    ]
    deleted_reverse = _deleted_kt_symbols(base_reader, deleted_kt_paths, kt_graph)

    for entry in diff_entries:
        path = entry['path']
        all_direct = _direct_docs_for_entry(entry, base_index, cand_index)
        for doc in all_direct:
            if re.match(r'^docs/architecture/ADR-', doc):
                skipped_adrs.add(doc)
            elif doc == LEDGER_DOC:
                ledger_triggers.append(path)

        direct_living = {d for d in all_direct if d in living_set}
        tier = classify_path_tier(entry, direct_living)
        classified_files.append({**entry, 'tier': tier})

        if tier == 1:
            tier1_entries.append(entry)

        if tier == 3 and not direct_living:
            continue

        direct_hits_for_file: set[str] = set()
        structural_hits_for_file: set[str] = set()

        for doc in sorted(direct_living):
            _record_hit(candidate_records, doc, 'DIRECT', 'direct:sources', path)
            direct_hits_for_file.add(doc)

        for target_doc, reason, verify_partial in structural_matches_for_path(path):
            if target_doc in living_set:
                _record_hit(candidate_records, target_doc, 'STRUCTURAL', reason, path, verify_partial)
                structural_hits_for_file.add(target_doc)
            elif target_doc in GOVERNANCE_DOCS and target_doc in cand_paths:
                _record_hit(governance_records, target_doc, 'STRUCTURAL', reason, path, verify_partial)

        if tier == 1 and path.endswith('.kt'):
            dir_matched: set[str] = set()
            parent = posixpath.dirname(path)
            if parent in specific_dirs:
                all_set, feat_set = specific_dirs[parent]
                dir_docs = feat_set if path.startswith('feature/') else all_set
                for doc in sorted(dir_docs):
                    _record_hit(candidate_records, doc, 'SPECIFIC_DIR', f'specific_dir:{parent}', path)
                    dir_matched.add(doc)

            if not direct_hits_for_file and not dir_matched:
                owner = _module_owner_fallback(path, modules, mod_all, mod_features)
                if owner and owner in living_set:
                    _record_hit(candidate_records, owner, 'MODULE_OWNER', f'module_owner:{module_for_path(path, modules)}', path)
                    dir_matched.add(owner)

            # Directional 1-hop reverse Kotlin references (skip :core:designsystem primitives)
            if not path.startswith('core/designsystem/'):
                consumers = (
                    deleted_reverse.get(path, set())
                    if entry['status'] == 'D'
                    else kt_graph.reverse_edges.get(path, set())
                )
                reverse_counts: Counter[str] = Counter()
                for consumer in consumers:
                    if is_wiring_hub(consumer):
                        continue
                    c_docs = _contracts_for_kotlin_node(consumer, living_docs, base_index, cand_index, specific_dirs, True)
                    for doc in c_docs:
                        reverse_counts[doc] += 1

                if len(reverse_counts) >= HUB_THRESHOLD:
                    ranked = [doc for doc, _ in sorted(reverse_counts.items(), key=lambda kv: (-kv[1], kv[0]))]
                    hub_alerts.append({
                        'path': path,
                        'affectedContractCount': len(reverse_counts),
                        'topContracts': ranked[:5],
                    })
                    if not (direct_hits_for_file or structural_hits_for_file or dir_matched):
                        _record_hit(candidate_records, ranked[0], 'HUB_DOMINANT', 'hub_dominant_owner', path)
                        dir_matched.add(ranked[0])
                elif reverse_counts:
                    for doc in sorted(reverse_counts):
                        _record_hit(candidate_records, doc, 'REVERSE_1HOP', 'reverse_1hop', path)
                        dir_matched.add(doc)

            # New / uncited orphan fallback via 1-hop forward references
            if not (direct_hits_for_file or structural_hits_for_file or dir_matched):
                fwd_counts: Counter[str] = Counter()
                for target in kt_graph.forward_edges.get(path, ()):
                    t_docs = _contracts_for_kotlin_node(
                        target, living_docs, base_index, cand_index, specific_dirs,
                        prefer_feature_for_feature_path=path.startswith('feature/'),
                    )
                    for doc in t_docs:
                        fwd_counts[doc] += 1
                if fwd_counts:
                    top_doc = sorted(fwd_counts.items(), key=lambda kv: (-kv[1], kv[0]))[0][0]
                    _record_hit(candidate_records, top_doc, 'FORWARD_1HOP', 'forward_1hop_orphan', path)

    ledger_advisory = None
    if has_ledger and ledger_triggers:
        ledger_text = cand_reader.read_text(LEDGER_DOC) or ''
        unique_triggers = sorted(set(ledger_triggers))
        rows = match_ledger_rows(ledger_text, unique_triggers)
        ledger_advisory = {
            'doc': LEDGER_DOC,
            'docTouchedInDiff': LEDGER_DOC in touched_raw_paths,
            'triggeredBy': unique_triggers,
            'matchedRows': rows,
        }

    patch_index: list[dict] = []
    if write_patch_path is not None:
        write_patch_path.parent.mkdir(parents=True, exist_ok=True)
        current_line = 1
        patch_parts: list[str] = []
        for entry in tier1_entries:
            patch_text, truncated = _stream_patch_for_file(
                repo, merge_base, candidate_oid, worktree, entry, cand_reader, patch_context, max_patch_bytes
            )
            if not patch_text:
                continue
            lines = patch_text.splitlines()
            chunks = _split_line_chunks(lines, current_line)
            patch_index.append({
                'path': entry['path'],
                'oldPath': entry.get('oldPath'),
                'status': entry['status'],
                'truncated': truncated,
                'lineCount': len(lines),
                'chunks': chunks,
            })
            patch_parts.append(patch_text if patch_text.endswith('\n') else patch_text + '\n')
            current_line += len(lines)
        write_patch_path.write_text(''.join(patch_parts), encoding='utf-8', newline='\n')

    def _serialize(items: dict[str, dict]) -> list[dict]:
        return [
            {
                **val,
                'reasons': sorted(val['reasons']),
                'sources': sorted(val['sources']),
            }
            for _, val in sorted(items.items())
        ]

    return {
        'schema': 1,
        'scope': scope,
        'base': base_oid,
        'mergeBase': merge_base,
        'baseDiverged': base_diverged,
        'candidate': candidate_oid,
        'head': head_oid,
        'worktree': worktree_meta,
        'counts': {
            'totalChangedFiles': len(diff_entries),
            'tier1BehavioralFiles': len(tier1_entries),
            'candidateContracts': len(candidate_records),
            'governanceDocs': len(governance_records),
            'skippedAdrs': len(skipped_adrs),
            'hubAlerts': len(hub_alerts),
        },
        'candidateContracts': _serialize(candidate_records),
        'governanceDocs': _serialize(governance_records),
        'ledgerAdvisory': ledger_advisory,
        'hubAlerts': sorted(hub_alerts, key=lambda x: x['path']),
        'skippedAdrs': sorted(skipped_adrs),
        'patchIndex': patch_index,
        'changedFiles': classified_files,
        'citationErrors': {'base': base_index.errors, 'candidate': cand_index.errors},
    }


def git_blobs_for_citations(repo: Path, *file_lists: dict[str, GitFile]) -> dict[str, bytes]:
    oids = sorted({
        files[path].oid
        for files in file_lists
        for path in citation_input_paths(files)
        if files[path].mode in ('100644', '100755')
    })
    return batch_read_blobs(repo, oids)


def render_summary_markdown(report: dict) -> str:
    """Render concise Markdown PR summary section for GitHub Step Summary."""
    lines = ['## Behavioral doc-drift prefilter (advisory)', '']
    base_short = (report.get('base') or '')[:8]
    merge_short = (report.get('mergeBase') or '')[:8]
    cand_short = (report.get('candidate') or '')[:8]
    lines.append(
        f"Scope: `{report.get('scope')}` (`merge-base {merge_short}` -> `{cand_short}`; PR base `{base_short}`). "
        f"Tier-1 behavioral files: `{report['counts']['tier1BehavioralFiles']}`, "
        f"candidate contracts: `{report['counts']['candidateContracts']}`, "
        f"ADRs skipped: `{report['counts']['skippedAdrs']}`."
    )
    if report.get('baseDiverged'):
        lines.append('')
        lines.append('> [!NOTE]')
        lines.append('> Base branch moved since branch creation (`merge-base != base`); diff computed strictly from `merge-base`.')

    rows = report.get('candidateContracts', []) + report.get('governanceDocs', [])
    if rows:
        lines.extend([
            '',
            '| Target Doc | Tier | Matched Sources / Reason | Paired Skill | Edited in PR? |',
            '| :--- | :--- | :--- | :--- | :--- |',
        ])
        for row in rows:
            skills = ', '.join(f'`{s}`' for s in row['pairedSkills']) or '_none_'
            reasons = ', '.join(f'`{r}`' for r in row['reasons'])
            sources = ', '.join(f'`{s}`' for s in row['sources'][:3])
            if len(row['sources']) > 3:
                sources += f' (+{len(row["sources"]) - 3})'
            edited = 'Yes' if row['docTouchedInDiff'] else 'No'
            lines.append(f"| `{row['doc']}` | `{row['tier']}` | {reasons}: {sources} | {skills} | {edited} |")
    else:
        lines.extend(['', 'No living contract or governance drift candidates detected.'])

    if report.get('ledgerAdvisory'):
        led = report['ledgerAdvisory']
        matched_rows = ', '.join(f'`{r}`' for r in led['matchedRows'])
        edited = 'Yes' if led['docTouchedInDiff'] else 'No'
        lines.append('')
        lines.append(
            f"- **Requirements ledger advisory:** `{led['doc']}` (Edited: {edited}) — rows: {matched_rows}."
        )
    if report.get('hubAlerts'):
        lines.append('')
        hub_alerts = report['hubAlerts']
        for alert in hub_alerts[:15]:
            tops = ', '.join(f'`{d}`' for d in alert['topContracts'])
            lines.append(
                f"- **Shared-hub notice:** `{alert['path']}` affects `{alert['affectedContractCount']}` contracts (top: {tops})."
            )
        if len(hub_alerts) > 15:
            lines.append(f'- _(+{len(hub_alerts) - 15} more shared-hub notices; see artifact.)_')
    lines.append('')
    return '\n'.join(lines)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--repo-root', default='.')
    parser.add_argument('--base', required=True)
    parser.add_argument('--candidate', default='HEAD')
    parser.add_argument('--worktree', action='store_true')
    parser.add_argument('--output', type=Path)
    parser.add_argument('--write-patch', type=Path)
    parser.add_argument('--patch-context', type=int, default=8)
    parser.add_argument('--max-patch-bytes', type=int, default=122880)
    parser.add_argument('--summary-output', type=Path)
    args = parser.parse_args()

    repo = Path(args.repo_root).resolve()
    try:
        report = evaluate_prefilter(
            repo,
            args.base,
            args.candidate,
            worktree=args.worktree,
            write_patch_path=args.write_patch,
            patch_context=args.patch_context,
            max_patch_bytes=args.max_patch_bytes,
        )
    except (OSError, ValueError, TypeError) as exc:
        err_report = {
            'schema': 1,
            'scope': 'UNKNOWN',
            'error': str(exc),
            'counts': {'totalChangedFiles': 0, 'tier1BehavioralFiles': 0, 'candidateContracts': 0, 'governanceDocs': 0, 'skippedAdrs': 0, 'hubAlerts': 0},
            'candidateContracts': [],
            'governanceDocs': [],
            'ledgerAdvisory': None,
            'hubAlerts': [],
            'skippedAdrs': [],
            'patchIndex': [],
            'changedFiles': [],
        }
        if args.output:
            args.output.parent.mkdir(parents=True, exist_ok=True)
            args.output.write_text(json.dumps(err_report, indent=2, ensure_ascii=True) + '\n', encoding='utf-8', newline='\n')
        if args.summary_output:
            args.summary_output.parent.mkdir(parents=True, exist_ok=True)
            safe_exc = ' '.join(str(exc).split())[:300]
            with args.summary_output.open('a', encoding='utf-8', newline='\n') as out:
                out.write(
                    '## Behavioral doc-drift prefilter (advisory)\n\n'
                    '> [!WARNING]\n'
                    f'> Prefilter unavailable (advisory exit `2`): `{safe_exc}`\n'
                )
        print(f'Prefilter unavailable: {exc}', file=sys.stderr)
        return 2

    if args.output:
        args.output.parent.mkdir(parents=True, exist_ok=True)
        args.output.write_text(json.dumps(report, indent=2, ensure_ascii=True) + '\n', encoding='utf-8', newline='\n')

    if args.summary_output:
        args.summary_output.parent.mkdir(parents=True, exist_ok=True)
        with args.summary_output.open('a', encoding='utf-8', newline='\n') as out:
            out.write(render_summary_markdown(report))

    if report['scope'] == 'UNKNOWN':
        print(f"Prefilter UNKNOWN: {report['citationErrors']}", file=sys.stderr)
        return 2

    c = report['counts']
    print(
        f"Prefilter PASS ({report['scope']}): tier1={c['tier1BehavioralFiles']}, "
        f"contracts={c['candidateContracts']}, governance={c['governanceDocs']}, skipped_adrs={c['skippedAdrs']}"
    )
    return 0


if __name__ == '__main__':
    raise SystemExit(main())

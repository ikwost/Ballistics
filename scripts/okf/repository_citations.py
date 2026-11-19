"""Revision-scoped citation inputs for the OKF change selection gate."""
from __future__ import annotations

import hashlib
import posixpath
import re
from collections import defaultdict
from dataclasses import dataclass
from itertools import zip_longest
from typing import NamedTuple
from urllib.parse import unquote, urlsplit

import yaml

from document_format import declared_version, frontmatter, modern_format


BUNDLE_INDEX = 'docs/index.md'
INPUT_ERRORS = (OSError, ValueError, yaml.YAMLError)


class GitFile(NamedTuple):
    mode: str
    oid: str


def is_concept_path(path):
    parts = path.split('/')
    return (
        parts[0] == 'docs'
        and path.endswith('.md')
        and not any(part.startswith('.') for part in parts[1:])
        and parts[-1] not in ('index.md', 'log.md')
    )


def citation_input_paths(files):
    return sorted(path for path in files if path == BUNDLE_INDEX or is_concept_path(path))


class CitationTree:
    """An exact-case Git catalog, optionally overlaid with current checkout files."""

    def __init__(self, repo, files, blobs, *, working_paths=None, edited_paths=()):
        self.repo = repo
        self.files = files
        self.blobs = blobs
        self.working_paths = working_paths
        self.edited_paths = set(edited_paths)
        self._directory_names = {}
        self._payloads = {}
        self._algorithm = 'sha256' if any(len(file.oid) == 64 for file in files.values()) else 'sha1'

    def _working_file(self, path):
        current = self.repo
        for part in path.split('/'):
            if current not in self._directory_names:
                self._directory_names[current] = {child.name for child in current.iterdir()}
            if part not in self._directory_names[current]:
                return None
            current /= part
            if current.is_symlink() or current.is_junction():
                raise ValueError(f'cannot read checkout link: {path}')
            if current != self.repo / path and not current.is_dir():
                return None
        return current if current.is_file() else None

    def has_path(self, path):
        if self.working_paths is not None:
            return path in self.working_paths and self._working_file(path) is not None
        return path in self.files

    def read(self, path):
        if self.working_paths is not None:
            file = self._working_file(path)
            if file is None:
                raise ValueError('checkout file unavailable')
            return file.read_bytes()
        entry = self.files[path]
        if entry.mode not in ('100644', '100755'):
            raise ValueError(f'unsupported Git file mode {entry.mode}')
        blob = self.blobs.get(entry.oid)
        if blob is None:
            raise ValueError(f'Git blob unavailable: {entry.oid}')
        return blob

    def payload(self, path):
        entry = self.files.get(path)
        if entry and (self.working_paths is None or path not in self.edited_paths):
            if entry.mode not in ('100644', '100755'):
                raise ValueError(f'unsupported Git file mode {entry.mode}: {path}')
            return entry.oid
        if path not in self._payloads:
            raw = self.read(path)
            header = f'blob {len(raw)}\0'.encode('ascii')
            self._payloads[path] = hashlib.new(self._algorithm, header + raw).hexdigest()
        return self._payloads[path]


class Target(NamedTuple):
    kind: str
    location: str
    query: str | None
    fragment: str | None
    payload: str | None = None


def _normalize_uri_escapes(value):
    def replace(match):
        char = chr(int(match[0][1:], 16))
        if char.isascii() and (char.isalnum() or char in '-._~'):
            return char
        return match[0].upper()

    return re.sub(r'%[\da-fA-F]{2}', replace, value)


def root_fallback(version):
    if version is None:
        return True
    if not isinstance(version, (str, float)) or not re.fullmatch(r'\d+\.\d+', str(version)):
        raise ValueError('invalid bundle okf_version')
    return tuple(map(int, str(version).split('.'))) <= (0, 2)


def resolve_resource(tree, document, resource, allow_root_fallback):
    """Resolve repository inputs. Network destinations are compared as URIs."""
    location_query, hash_mark, fragment = resource.partition('#')
    location, query_mark, query = location_query.partition('?')
    query = _normalize_uri_escapes(query) if query_mark else None
    fragment = _normalize_uri_escapes(fragment) if hash_mark else None
    try:
        parsed = urlsplit(location)
        decoded = unquote(location, errors='strict')
    except ValueError:
        return Target('unresolved', location, query, fragment)
    if parsed.scheme or parsed.netloc:
        return Target('external', _normalize_uri_escapes(location), query, fragment)
    if any(ord(char) < 32 or char == '\\' for char in decoded):
        return Target('unresolved', location, query, fragment)
    if not decoded:
        candidates = [document]
    elif decoded.startswith('/'):
        candidates = [posixpath.normpath('docs/' + decoded.lstrip('/'))]
    else:
        candidates = [posixpath.normpath(posixpath.join(posixpath.dirname(document), decoded))]
        if allow_root_fallback:
            candidates.append(posixpath.normpath(posixpath.join('docs', decoded)))
    for path in candidates:
        if tree.has_path(path):
            local_fragment = unquote(fragment, errors='strict') if fragment is not None else None
            return Target('repository', path, query, local_fragment, tree.payload(path))
    if ' ' in location and '/' not in location and not posixpath.splitext(location)[1]:
        return Target('scope', resource, None, None)
    return Target('unresolved', location, query, fragment)


_FENCE = re.compile(r'^ {0,3}(`{3,}|~{3,})(.*)$')
_CODE_SPAN = re.compile(r'(?<!`)(`+)(?!`).*?(?<!`)\1(?!`)', re.S)
_FOOTNOTE = re.compile(r'(?<!\\)\[\^([^\]\n]+)\](?!:)')
_FOOTNOTE_DEFINITION = re.compile(r'^ {0,3}\[\^[^\]]+\]:')
_NAVIGATION_LINK = re.compile(r'(?<!\\)\[([^\]\n]+)\]\((?:<[^>\n]+>|[^()\n]*)\)')


def claim_bindings(body):
    """Compare the prose around source footnotes, ignoring code and link destinations."""
    lines = []
    fence = ''
    for line in body.splitlines():
        content = re.sub(r'^(?: {0,3}> ?)+', '', line)
        marker = _FENCE.match(content)
        if fence:
            if marker and marker[1][0] == fence[0] and len(marker[1]) >= len(fence) and not marker[2].strip():
                fence = ''
            continue
        if marker:
            fence = marker[1]
            lines.append('')
        elif not _FOOTNOTE_DEFINITION.match(content):
            lines.append(content)
    prose = re.sub(r'<!--.*?-->', '', '\n'.join(lines), flags=re.S)
    bindings = defaultdict(list)
    for paragraph in re.split(r'\n[ \t]*\n', prose):
        paragraph = _NAVIGATION_LINK.sub(r'\1', paragraph)
        masked = _CODE_SPAN.sub(lambda match: ' ' * len(match[0]), paragraph)
        matches = list(_FOOTNOTE.finditer(masked))
        if not matches:
            continue
        pieces = []
        offset = 0
        for match in matches:
            pieces.append(paragraph[offset:match.start()])
            offset = match.end()
        pieces.append(paragraph[offset:])
        context = ' '.join(''.join(pieces).split())
        for ordinal, match in enumerate(matches):
            prefix = ' '.join(''.join(pieces[:ordinal + 1]).split())
            bindings[match[1]].append((context, prefix))
    return {label: tuple(sorted(claims)) for label, claims in bindings.items()}


@dataclass(frozen=True)
class Citation:
    source_id: str | None
    ordinal: int
    resource: str
    target: Target
    dependencies: tuple[tuple[str, str], ...]
    claims: tuple[tuple[str, str], ...]

    @property
    def identity(self):
        return self.target, self.dependencies, self.claims

    def report(self):
        return {
            'sourceId': self.source_id,
            'ordinal': self.ordinal,
            'resource': self.resource,
            'target': self.target._asdict(),
            'dependencies': [{'path': path, 'blob': blob} for path, blob in self.dependencies],
            'claims': [{'text': text, 'prefix': prefix} for text, prefix in self.claims],
        }


def concept_citations(tree, path, raw, allow_root_fallback, version=None):
    doc = frontmatter(raw.decode('utf-8-sig'), strict=True, version=version)
    if 'type' not in doc.frontmatter:
        return []
    sources = doc.frontmatter.get('sources')
    if sources is None or (modern_format(version) and sources == ''):
        sources = []
    if isinstance(sources, dict):
        sources = [sources]
    if not isinstance(sources, list):
        raise ValueError('sources must be a mapping or list')
    bindings = claim_bindings(doc.body) if '[^' in doc.body else {}
    citations = []
    ids = set()
    for ordinal, source in enumerate(sources, 1):
        if not isinstance(source, dict) or not isinstance(source.get('resource'), str) or not source['resource'].strip():
            raise ValueError(f'invalid resource in sources entry {ordinal}')
        source_id = source.get('id')
        if 'id' in source:
            if not isinstance(source_id, str) or not source_id.strip() or source_id in ids:
                raise ValueError(f'invalid or duplicate source ID in sources entry {ordinal}')
            ids.add(source_id)
        resource = source['resource']
        target = resolve_resource(tree, path, resource, allow_root_fallback)
        dependencies = ((target.location, target.payload),) if target.kind == 'repository' else ()
        citations.append(Citation(source_id, ordinal, resource, target, dependencies, bindings.get(source_id, ())))
    return citations


@dataclass
class CitationIndex:
    documents: dict[str, list[Citation]]
    consumers: dict[str, set[str]]
    unavailable: set[str]
    errors: list[str]
    root_fallback: bool


def read_citation_index(tree):
    documents = {}
    consumers = defaultdict(set)
    errors = []
    unavailable = set()
    allow_root_fallback = True
    version = None
    try:
        if tree.has_path(BUNDLE_INDEX):
            root = tree.read(BUNDLE_INDEX).decode('utf-8-sig')
            version = declared_version(root)
            metadata = frontmatter(root, strict=True, version=version).frontmatter
            allow_root_fallback = root_fallback(metadata.get('okf_version'))
    except INPUT_ERRORS as exc:
        errors.append(f'{BUNDLE_INDEX}: {exc}')
    names = tree.files if tree.working_paths is None else tree.working_paths
    for path in citation_input_paths(names):
        if path == BUNDLE_INDEX:
            continue
        try:
            if not tree.has_path(path):
                continue
            citations = concept_citations(tree, path, tree.read(path), allow_root_fallback, version)
        except INPUT_ERRORS as exc:
            errors.append(f'{path}: {exc}')
            unavailable.add(path)
            continue
        documents[path] = citations
        for citation in citations:
            for dependency, _ in citation.dependencies:
                consumers[dependency].add(path)
    return CitationIndex(documents, consumers, unavailable, errors, allow_root_fallback)


def _changes(old, new):
    old_keyed = {citation.source_id: citation for citation in old if citation.source_id is not None}
    new_keyed = {citation.source_id: citation for citation in new if citation.source_id is not None}
    for key in sorted(old_keyed.keys() | new_keyed.keys()):
        before, after = old_keyed.get(key), new_keyed.get(key)
        if before is None or after is None or before.identity != after.identity:
            yield before, after

    new_unkeyed = defaultdict(list)
    for citation in new:
        if citation.source_id is None:
            new_unkeyed[citation.identity].append(citation)
    old_unmatched = []
    for citation in old:
        if citation.source_id is not None:
            continue
        if new_unkeyed[citation.identity]:
            new_unkeyed[citation.identity].pop()
        else:
            old_unmatched.append(citation)
    new_unmatched = sorted(
        (citation for entries in new_unkeyed.values() for citation in entries),
        key=lambda citation: citation.ordinal,
    )
    yield from zip_longest(old_unmatched, new_unmatched)


def compare_citations(base, candidate, changed_paths):
    changed = set(changed_paths)
    root_changed = BUNDLE_INDEX in changed and base.root_fallback != candidate.root_fallback
    rows = []
    for path in sorted(base.documents.keys() | candidate.documents.keys()):
        if path in base.unavailable or path in candidate.unavailable:
            continue
        if path not in changed and not root_changed:
            continue
        for before, after in _changes(base.documents.get(path, []), candidate.documents.get(path, [])):
            selected_paths = {path} & changed
            if (
                root_changed and before and after and before.resource == after.resource
                and (before.target.kind, before.target.location) != (after.target.kind, after.target.location)
            ):
                selected_paths.add(BUNDLE_INDEX)
            if not selected_paths:
                continue
            rows.append({
                'path': path,
                'changedPaths': sorted(selected_paths),
                'old': before.report() if before else None,
                'new': after.report() if after else None,
            })
    return rows

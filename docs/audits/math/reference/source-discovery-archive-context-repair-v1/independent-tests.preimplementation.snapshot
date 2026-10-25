"""Named hermetic regression suite for current math source reconciliation."""
from pathlib import Path
import importlib.util
import json
import os
import subprocess
import tempfile
import unittest
from unittest.mock import patch

ROOT = Path(__file__).resolve().parents[2]
SPEC = importlib.util.spec_from_file_location('math_source_scan', ROOT / 'docs/audits/math/build_source_scan.py')
scan = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(scan)

# Independent literal oracle: never derives expected paths from scanner policy.
HISTORICAL_SOURCE_FIXTURES = (
    'docs/audits/math/reference/target-async-red-v1/sources-v1/module/src/main/a.kt',
    'docs/audits/math/reference/target-async-repair-v1/baseline-source/module/src/main/a.kt',
    'docs/audits/math/reference/target-async-repair-v1/stopped-candidate/module/src/main/a.kt',
    'docs/audits/math/reference/timer-draft-ownership-repair-v1/frozen-sources/module/src/main/a.kt',
    'docs/audits/math/reference/timer-draft-ownership-repair-v1/publication-red-1-sources/module/src/main/a.kt',
    'docs/audits/math/reference/timer-draft-ownership-repair-v1/writer-checkpoint-sources/module/src/main/a.kt',
    'docs/audits/math/reference/timer-draft-wait-aware-reg-v1/frozen-sources/module/src/main/a.kt',
    'docs/audits/math/reference/timer-draft-wait-aware-reg-v2/frozen-sources/module/src/main/a.kt',
)


class FakeGit:
    def __init__(self, root, cached=b'', others=b'', status=b''):
        self.root, self.cached, self.others, self.status = Path(root), cached, others, status
        self.head, self.stage = b'1234567890\n', b'100644 object 0\tsrc/main/a.kt\0'

    def run(self, *args):
        if args[0] == 'status': return self.status
        if args == ('rev-parse', 'HEAD'): return self.head
        if args == ('rev-parse', '--git-path', 'index'): return b'.git/index\n'
        if args == ('rev-parse', '--shared-index-path'): return b''
        if args == ('ls-files', '--stage', '-z'): return self.stage
        if args == ('ls-files', '--cached', '-z'): return self.cached
        if args == ('ls-files', '--others', '--exclude-standard', '-z'): return self.others
        raise AssertionError(args)


class MathSourceScanTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.root = Path(self.temp.name)
        (self.root / '.git').mkdir()
        (self.root / '.git/index').write_bytes(b'index bytes')
        (self.root / scan.BASE).mkdir(parents=True)

    def write(self, path, data):
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_bytes(data)
        return file

    def freeze(self, git, source='new-module/src/main/a.kt'):
        self.write(source, b'fun a() = 2 * 3\n')
        git.cached = source.encode() + b'\0'
        record, _ = scan.read_source_record(self.root, source)
        snapshot = scan.collect_git_snapshot(git, scan.OUTPUTS)
        return scan.build_manifest(b'markdown\n', [record], {'U01': []}, snapshot, {}, {p: scan.fingerprint(self.root / p) for p in scan.OUTPUTS}, {'REVIEW': 1, 'EXCLUDED': 0})

    def test_import_has_no_io_or_subprocess(self):
        module = importlib.util.module_from_spec(SPEC)
        with patch.object(Path, 'read_bytes', side_effect=AssertionError('read')), patch.object(Path, 'write_bytes', side_effect=AssertionError('write')), patch('subprocess.run', side_effect=AssertionError('process')):
            SPEC.loader.exec_module(module)

    def test_default_and_finalize_refuse_before_io(self):
        with patch.object(Path, 'read_bytes', side_effect=AssertionError('read')), patch('subprocess.run', side_effect=AssertionError('process')):
            for args in ([], ['--finalize'], ['--finalize', '--current-worktree']):
                with self.assertRaises(SystemExit) as raised:
                    scan.main(args)
                self.assertEqual(raised.exception.code, 2)

    def test_dynamic_inventory_unique_and_inverse(self):
        ids = scan.parse_inventory(b'| U01 | a |\n| W99 | b |\n')
        self.assertEqual(ids, ['U01', 'W99'])
        self.assertEqual(scan.reconcile_routes([], {}, {'routes': []}, ids), {'U01': [], 'W99': []})
        with self.assertRaises(ValueError): scan.parse_inventory(b'| U01 | a |\n| U01 | b |')

    def test_full_path_collisions_new_modules_and_literal_segments(self):
        git = FakeGit(self.root, b'core/src/main/a.kt\0new/src/main/a.kt\0x/src/mainly/a.kt\0x/build/src/main/a.kt\0', b'brand-new/src/main/b.kt\0')
        self.assertEqual(scan.enumerate_production_paths(git), ['brand-new/src/main/b.kt', 'core/src/main/a.kt', 'new/src/main/a.kt'])

    def test_historical_archive_contexts_not_production(self):
        for path in HISTORICAL_SOURCE_FIXTURES:
            with self.subTest(path=path):
                self.assertFalse(scan.production_path(path))
                self.assertEqual(scan.enumerate_production_paths(FakeGit(self.root, cached=path.encode()+b'\0')), [])

    def test_archive_context_discovery_sources_and_renames(self):
        for archived in HISTORICAL_SOURCE_FIXTURES:
            for origin in ('cached', 'others', 'deleted', 'rename-destination', 'rename-source'):
                with self.subTest(path=archived, origin=origin):
                    real = 'fresh-module/src/main/a.kt'
                    git = FakeGit(self.root, cached=real.encode()+b'\0')
                    raw = archived.encode()
                    if origin == 'cached': git.cached += raw+b'\0'
                    if origin == 'others': git.others = raw+b'\0'
                    if origin == 'deleted': git.status = b'D  '+raw+b'\0'
                    if origin == 'rename-destination': git.status = b'R  '+raw+b'\0'+real.encode()+b'\0'
                    if origin == 'rename-source': git.status = b'R  '+real.encode()+b'\0'+raw+b'\0'
                    self.assertEqual(scan.enumerate_production_paths(git), [real])

    def test_unknown_real_modules_survive_archive_classification(self):
        paths = ['brand-new/src/main/a.kt', 'nested/new-module/src/main/a.kt',
                 'docs/audits/math/reference/new-live-module/src/main/a.kt',
                 'other/sources-v1/module/src/main/a.kt']
        git = FakeGit(self.root, others=b'\0'.join(p.encode() for p in paths)+b'\0')
        self.assertEqual(scan.enumerate_production_paths(git), sorted(paths))
        records, texts = [], {}
        for path in paths:
            self.write(path, b'fun a() = 2 * 3\n')
            record, text = scan.read_source_record(self.root, path)
            records.append(record); texts[path] = text
        self.assertEqual(scan.reconcile_routes(records, texts, self.load_routes([]), ['U01']), {'U01': []})
        self.assertTrue(all(r['disposition'] == 'REVIEW' for r in records))

    def test_archive_prefix_boundaries_are_exact(self):
        paths = [
            'docs/audits/math/reference/target-async-red-v1/sources-v1-copy/module/src/main/a.kt',
            'docs/audits/math/reference/other-packet/sources-v1/module/src/main/a.kt',
            'docs/audits/math/reference/Target-async-red-v1/sources-v1/module/src/main/a.kt',
            'elsewhere/docs/audits/math/reference/target-async-red-v1/sources-v1/module/src/main/a.kt',
        ]
        for path in HISTORICAL_SOURCE_FIXTURES:
            # Exact root context and case, not a directory-name or substring rule.
            paths.extend([path.replace('/module/', '-copy/module/'), path.replace('/reference/', '/Reference/')])
        self.assertEqual(scan.enumerate_production_paths(FakeGit(self.root, cached=b'\0'.join(p.encode() for p in paths)+b'\0')), sorted(set(paths)))
        for path in ('x/src/mainly/a.kt', 'x/build/src/main/a.kt', 'x/.gradle/src/main/a.kt'):
            self.assertFalse(scan.production_path(path))

    def test_archived_routes_rejected_and_inverse_uses_current_sources(self):
        for archived in HISTORICAL_SOURCE_FIXTURES:
            with self.subTest(path=archived):
                with self.assertRaisesRegex(ValueError, 'non-production'):
                    self.load_routes([self.approved_route(path=archived)])
        current, unknown = 'module/src/main/a.kt', 'new-module/src/main/a.kt'
        git = FakeGit(self.root, cached=b'\0'.join(p.encode() for p in [*HISTORICAL_SOURCE_FIXTURES, current, unknown])+b'\0')
        records, texts = [], {}
        for path in scan.enumerate_production_paths(git):
            self.write(path, b'fun a() = 1')
            record, text = scan.read_source_record(self.root, path)
            records.append(record); texts[path] = text
        inverse = scan.reconcile_routes(records, texts, self.load_routes([self.approved_route(path=current)]), ['U01'])
        self.assertEqual([r['path'] for r in records], [current, unknown])
        self.assertEqual([r['path'] for r in inverse['U01']], [current])
        self.assertEqual(records[0]['disposition'], 'MAPPED')
        self.assertEqual(records[1]['disposition'], 'REVIEW')

    def test_archive_status_change_still_invalidates_snapshot(self):
        for archived in HISTORICAL_SOURCE_FIXTURES:
            with self.subTest(path=archived):
                git = FakeGit(self.root)
                frozen = self.freeze(git)
                git.status = b'?? '+archived.encode()+b'\0'
                self.assertEqual(scan.enumerate_production_paths(git), ['new-module/src/main/a.kt'])
                self.assertNotEqual(scan.collect_git_snapshot(git, scan.OUTPUTS)['filtered_status_sha256'], frozen['git']['filtered_status_sha256'])
                with patch.object(scan, 'GitReader', return_value=git), self.assertRaises(ValueError):
                    scan.recheck_snapshot(self.root, frozen, scan.OUTPUTS)

    def test_ignored_untracked_excluded_tracked_ignored_included(self):
        git = FakeGit(self.root, b'ignored/src/main/tracked.kt\0', b'normal/src/main/new.kt\0')
        self.assertEqual(scan.enumerate_production_paths(git), ['ignored/src/main/tracked.kt', 'normal/src/main/new.kt'])

    def test_real_git_temporary_index_ignored_and_staged_delete_rename(self):
        # Reuse existing read-only objects; no fixture commit or production index write.
        def git(*args):
            return subprocess.run(['git', '--no-optional-locks', *args], cwd=self.root, env=environment, stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True).stdout
        environment = dict(os.environ)
        environment['GIT_INDEX_FILE'] = str(self.root / 'fixture-index')
        subprocess.run(['git', 'init', '--quiet', str(self.root)], stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True)
        objects = scan.GitReader(ROOT).run('rev-parse', '--git-path', 'objects').strip()
        objects = Path(os.fsdecode(objects))
        if not objects.is_absolute(): objects = ROOT / objects
        self.write('.git/objects/info/alternates', (str(objects.absolute()).replace('\\', '/') + '\n').encode())
        head = scan.GitReader(ROOT).run('rev-parse', 'HEAD').strip()
        git('update-ref', 'HEAD', head.decode())
        git('read-tree', head.decode())
        existing = 'core/model/src/main/java/com/eli/ballisticspec/core/model/UnitConverterUtil.kt'
        stage = git('ls-files', '--stage', existing).decode().split()
        blob = stage[1]
        git('update-index', '--force-remove', existing)
        renamed = 'brand-new/src/main/renamed.kt'
        git('update-index', '--add', '--cacheinfo', '100644,' + blob + ',' + renamed)
        tracked_ignored = 'ignored/src/main/tracked.kt'
        git('update-index', '--add', '--cacheinfo', '100644,' + blob + ',' + tracked_ignored)
        self.write('.gitignore', b'ignored/\n')
        self.write('ignored/src/main/untracked.kt', b'ignored')
        self.write('fresh/src/main/a.kt', b'fun a() = 1')
        class RealReader(scan.GitReader):
            def run(self, *args): return git(*args)
        paths = scan.enumerate_production_paths(RealReader(self.root))
        self.assertIn(existing, paths)  # Explicit staged deletion remains visible.
        self.assertIn(renamed, paths)
        self.assertIn(tracked_ignored, paths)
        self.assertIn('fresh/src/main/a.kt', paths)
        self.assertNotIn('ignored/src/main/untracked.kt', paths)

    def test_staged_delete_and_both_rename_paths(self):
        git = FakeGit(self.root, status=b'D  x/src/main/deleted.kt\0R  x/src/main/new.kt\0x/src/main/old.kt\0')
        self.assertEqual(scan.enumerate_production_paths(git), ['x/src/main/deleted.kt', 'x/src/main/new.kt', 'x/src/main/old.kt'])
        record, _ = scan.read_source_record(self.root, 'x/src/main/deleted.kt')
        self.assertEqual(record['read_status'], 'deleted')

    def test_strict_utf8_binary_unreadable_and_exact_byte_hash(self):
        for data in (b'\xff', b'a\0b', 'fun Î»() = 1 + 2'.encode()):
            self.write('src/main/a.kt', data)
            record, text = scan.read_source_record(self.root, 'src/main/a.kt')
            self.assertEqual(record['sha256'], scan.digest(data))
            self.assertEqual(record['read_status'], 'utf8' if b'\0' not in data and data != b'\xff' else 'binary')
        with patch.object(Path, 'read_bytes', side_effect=PermissionError):
            record, _ = scan.read_source_record(self.root, 'src/main/a.kt')
            self.assertEqual(record['read_status'], 'unreadable')

    def assert_numeric_record(self, path, text, expected):
        data = text.encode('utf-8')
        self.write(path, data)
        record, decoded = scan.read_source_record(self.root, path)
        self.assertEqual(decoded, text)
        self.assertEqual(record['read_status'], 'utf8')
        self.assertEqual(record['sha256'], scan.digest(data))
        self.assertEqual(record['byte_length'], len(data))
        self.assertEqual(record['numeric_signature'], expected)

    def test_numeric_signature_ascii_whitespace_operators(self):
        for operator in ('+', '-', '*', '/', '%'):
            with self.subTest(operator=operator):
                self.assert_numeric_record('src/main/a.kt', 'fun a() = 2 ' + operator + ' 3\n', True)

    def test_numeric_signature_unicode_minus_physical_presentation(self):
        # U+2212 screens physical presentation; it is not a Kotlin operator.
        for path, text in (
            ('src/main/comment.kt', '// physical offset 2 \u2212 3 mm\n'),
            ('src/main/label.kt', 'val label = "offset 2 \u2212 3 mm"\n'),
            ('src/main/res/values/strings.xml', '<string name="offset">2 \u2212 3 mm</string>\n'),
        ):
            with self.subTest(path=path):
                self.assert_numeric_record(path, text, True)

    def test_numeric_signature_isolated_mojibake_glyphs_are_negative(self):
        for glyph in ('\u00e2', '\u02c6', '\u2019'):
            with self.subTest(codepoint=ord(glyph)):
                self.assert_numeric_record('src/main/comment.kt', '// text ' + glyph + ' text\n', False)

    def test_numeric_signature_plain_digits_and_no_space_controls(self):
        for text in ('plain text\n', '12345\n', 'fun a() = 2*3\n'):
            with self.subTest(text=text):
                self.assert_numeric_record('src/main/a.kt', text, False)

    def test_numeric_signature_existing_math_and_coerce_positives(self):
        for text in ('import kotlin.math.PI\n', 'val a = Math.abs(2)\n', 'val a = sqrt(2.0)\n', 'val a = value.coerceIn(0, 10)\n', 'val a = value.coerceAtLeast(0)\n'):
            with self.subTest(text=text):
                self.assert_numeric_record('src/main/a.kt', text, True)

    def test_numeric_signature_flags_preserve_exact_proof_mapping(self):
        data = b'fun a() = 1'
        route = self.approved_route()
        row = dict(path=route['path'], decision='APPROVE', source_sha256=scan.digest(data), whole_file_branches_reviewed=True, **{k: route[k] for k in ('ids', 'anchors', 'reason')})
        proof = scan.json_bytes({'rows': [row]})
        self.write('proof.json', proof)
        route['mapping_review']['sha256'] = scan.digest(proof)
        routing = self.load_routes([route])
        self.assertEqual(scan.capture_review_proofs(self.root, routing), {'proof.json': scan.digest(proof)})
        self.write(route['path'], data)
        outcomes = []
        for flag in (False, True):
            record, text = scan.read_source_record(self.root, route['path'])
            record['numeric_signature'] = flag
            inverse = scan.reconcile_routes([record], {route['path']: text}, routing, ['U01'])
            self.assertEqual(record['disposition'], 'MAPPED')
            self.assertIn('not certified', record['mapping_scope'])
            outcomes.append(({k: v for k, v in record.items() if k != 'numeric_signature'}, inverse))
        self.assertEqual(outcomes[0], outcomes[1])

    def test_numeric_signature_flags_preserve_unclassified_and_physical_review(self):
        for flag in (False, True):
            with self.subTest(flag=flag):
                path = 'src/main/res/values/strings.xml'
                data = '<string name="offset">2 \u2212 3 mm</string>'.encode('utf-8')
                self.write(path, data)
                record, text = scan.read_source_record(self.root, path)
                record['numeric_signature'] = flag
                self.assertEqual(scan.reconcile_routes([record], {path: text}, self.load_routes([]), ['U01']), {'U01': []})
                self.assertEqual(record['disposition'], 'REVIEW')
                route = self.route(path, role='resource', reviewed_source_sha256=scan.digest(data), anchors=[], decision='reviewed-exclusion')
                scan.reconcile_routes([record], {path: text}, self.load_routes([route]), ['U01'])
                self.assertEqual(record['disposition'], 'EXCLUDED')
                self.assertEqual(record['exclusion_scope'], 'executable-formula screening only')
                self.assertEqual(record['resource_data_presentation_review'], 'REVIEW')

    def route(self, path='src/main/a.kt', **extra):
        value = dict(path=path, ids=['U01'], reviewed_source_sha256=scan.digest(b'fun a() = 1'), role='implementation', anchors=['fun a()'], reason='proposed lead', evidence=['inventory.md'], decision='proposed-review')
        value.update(extra)
        return value

    def test_alias_target_and_duplicate_path_validation(self):
        for routes in ([self.route(role='alias', alias_target='missing')], [self.route(), self.route()]):
            with self.assertRaises(ValueError): scan.load_routing(scan.json_bytes({'schema_version': 1, 'routes': routes}), ['U01'])
        routes = [self.route(), self.route('alias/src/main/a.kt', role='alias', alias_target='src/main/a.kt')]
        self.assertEqual(len(scan.load_routing(scan.json_bytes({'schema_version': 1, 'routes': routes}), ['U01'])['routes']), 2)

    def load_routes(self, routes):
        return scan.load_routing(scan.json_bytes({'schema_version': 1, 'routes': routes}), ['U01'])

    def test_route_schema_types_and_required_fields(self):
        for payload in ([], {}, {'schema_version': True, 'routes': []}, {'schema_version': 2, 'routes': []}, {'schema_version': 1, 'routes': {}}, {'schema_version': 1, 'routes': [None]}):
            with self.subTest(payload=payload), self.assertRaises(ValueError):
                scan.load_routing(scan.json_bytes(payload), ['U01'])
        for field, values in {'ids': [None, 'U01', [1], ['U01', 'U01'], ['W99']], 'anchors': [None, 'x', [1], ['']], 'evidence': [None, 'x', ['../outside']], 'reviewed_source_sha256': [None, 'a'*63, 'g'*64, 1], 'role': [None, [], 'unknown'], 'reason': [None, ''], 'decision': [None, 'unknown'], 'review_qualification': [False]}.items():
            for value in values:
                with self.subTest(field=field, value=value), self.assertRaises(ValueError):
                    self.load_routes([self.route(**{field: value})])

    def test_repeated_anchors_are_valid_caller_leads(self):
        self.assertEqual(self.load_routes([self.route(anchors=['fun a()', 'fun a()'])])['routes'][0]['anchors'], ['fun a()', 'fun a()'])

    def test_cross_platform_route_and_destination_paths(self):
        for path in ('C:/src/main/a.kt', 'C:src/main/a.kt', '/src/main/a.kt', '//host/src/main/a.kt', 'x\\src\\main\\a.kt', '../src/main/a.kt', 'x/src/main/../a.kt', 'x//src/main/a.kt', 'x/./src/main/a.kt', ''):
            with self.subTest(path=path):
                with self.assertRaises(ValueError): self.load_routes([self.route(path)])
                with self.assertRaises(ValueError): scan.validate_destination(self.root, path)
        with self.assertRaises(ValueError): self.load_routes([self.route('outside/a.kt')])

    def test_alias_cycles_unknown_target_and_valid_chain(self):
        a, b, c = 'a/src/main/a.kt', 'b/src/main/a.kt', 'c/src/main/a.kt'
        for routes in ([self.route(a, role='alias', alias_target=a)], [self.route(a, role='alias', alias_target=b), self.route(b, role='alias', alias_target=a)], [self.route(a, role='alias', alias_target='missing/src/main/a.kt')], [self.route(a, role='alias', alias_target=[])], [self.route(a, alias_target=b)]):
            with self.assertRaises(ValueError): self.load_routes(routes)
        self.assertEqual(len(self.load_routes([self.route(a, role='alias', alias_target=b), self.route(b, role='alias', alias_target=c), self.route(c)])['routes']), 3)

    def test_bad_read_status_finalizes_before_inverse_even_malformed_null_hash(self):
        for status in ('deleted', 'unreadable', 'binary'):
            record = {'path': 'src/main/a.kt', 'sha256': None, 'read_status': status}
            route = self.route(role='resource', reviewed_source_sha256=None, anchors=[], decision='reviewed-exclusion')
            inverse = scan.reconcile_routes([record], {}, {'routes': [route]}, ['U01'])
            self.assertEqual(record['disposition'], 'REVIEW')
            self.assertEqual(inverse['U01'][0]['disposition'], 'REVIEW')
            self.assertNotIn('exclusion_scope', record)
        # Real undecodable bytes still match the raw SHA, but never qualify as excluded.
        for data in (b'\xff', b'x\0y'):
            self.write('src/main/a.kt', data)
            record, text = scan.read_source_record(self.root, 'src/main/a.kt')
            route = self.route(role='cosmetic', reviewed_source_sha256=scan.digest(data), anchors=[], decision='reviewed-exclusion')
            inverse = scan.reconcile_routes([record], {'src/main/a.kt': text}, {'routes': [route]}, ['U01'])
            self.assertEqual(inverse['U01'][0]['disposition'], 'REVIEW')

    def test_resource_exclusion_is_formula_only_with_review_handoff(self):
        data = b'<string name="physical_bound">1.4</string>'
        path = 'core/src/main/res/values/strings.xml'
        self.write(path, data)
        record, text = scan.read_source_record(self.root, path)
        route = self.route(path, role='resource', reviewed_source_sha256=scan.digest(data), anchors=[], decision='reviewed-exclusion')
        scan.reconcile_routes([record], {path: text}, {'routes': [route]}, ['U01'])
        self.assertEqual(record['disposition'], 'EXCLUDED')
        self.assertEqual(record['exclusion_scope'], 'executable-formula screening only')
        self.assertEqual(record['resource_data_presentation_review'], 'REVIEW')
        self.assertIn('physical bounds', record['reason'])

    def test_unknown_branch_mapped_file_and_changed_hash_remain_review(self):
        for data in (b'fun a() = 1', b'fun a() = 1\nfun unknown() = 5 / 0'):
            self.write('src/main/a.kt', data)
            record, text = scan.read_source_record(self.root, 'src/main/a.kt')
            inverse = scan.reconcile_routes([record], {'src/main/a.kt': text}, {'routes': [self.route()]}, ['U01', 'W99'])
            self.assertEqual(record['disposition'], 'REVIEW')
            self.assertEqual(inverse['W99'], [])
        record, _ = scan.read_source_record(self.root, 'src/main/a.kt')
        scan.reconcile_routes([record], {}, {'routes': []}, [])
        self.assertEqual(record['disposition'], 'REVIEW')

    def approval(self, flag='whole_file_branches_reviewed'):
        return {flag: True, 'reference': 'proof.json', 'sha256': 'a'*64, 'provenance': 'parent-transcribed HIGH review'}

    def approved_route(self, **extra):
        route = self.route(decision='reviewed-mapping', mapping_review=self.approval())
        route.update(extra)
        return route

    def disposition(self, route, data=b'fun a() = 1'):
        self.write(route['path'], data)
        record, text = scan.read_source_record(self.root, route['path'])
        inverse = scan.reconcile_routes([record], {route['path']: text}, self.load_routes([route]), ['U01'])
        return record, inverse

    def test_approved_whole_file_mapping_and_inverse(self):
        record, inverse = self.disposition(self.approved_route())
        self.assertEqual(record['disposition'], 'MAPPED')
        self.assertEqual(inverse['U01'][0]['disposition'], 'MAPPED')
        self.assertIn('not certified', record['mapping_scope'])

    def test_mapping_requires_nonempty_ids_anchors_provenance_whole_file_types(self):
        for extra in ({'ids': []}, {'anchors': []}, {'mapping_review': None}, {'role': 'resource'}):
            with self.subTest(extra=extra), self.assertRaises(ValueError): self.load_routes([self.approved_route(**extra)])
        for key, values in {'whole_file_branches_reviewed': [False, 1, 'true', None], 'provenance': ['', ' ', None], 'reference': ['../proof', None], 'sha256': ['x'*64, None]}.items():
            for value in values:
                proof = self.approval(); proof[key] = value
                with self.subTest(key=key, value=value), self.assertRaises(ValueError): self.load_routes([self.approved_route(mapping_review=proof)])

    def test_subset_changed_source_missing_anchor_binary_remain_review(self):
        for route, data in ((self.route(), b'fun a() = 1'), (self.approved_route(), b'fun a() = 1; fun added() = 2'), (self.approved_route(anchors=['missing']), b'fun a() = 1'), (self.approved_route(reviewed_source_sha256=scan.digest(b'\xff')), b'\xff')):
            record, inverse = self.disposition(route, data)
            self.assertEqual(record['disposition'], 'REVIEW')
            self.assertEqual(inverse['U01'][0]['disposition'], 'REVIEW')
        record, _ = scan.read_source_record(self.root, 'src/main/a.kt')
        record['path'] = 'other/src/main/a.kt'
        scan.reconcile_routes([record], {}, {'routes': [self.approved_route()]}, ['U01'])
        self.assertEqual(record['disposition'], 'REVIEW')

    def test_mapping_proof_exact_row_hash_and_duplicate_rejection(self):
        route = self.approved_route()
        row = dict(path=route['path'], decision='APPROVE', source_sha256=route['reviewed_source_sha256'], whole_file_branches_reviewed=True, **{k: route[k] for k in ('ids', 'anchors', 'reason')})
        def freeze(rows):
            data = scan.json_bytes({'rows': rows}); self.write('proof.json', data)
            route['mapping_review']['sha256'] = scan.digest(data)
        freeze([row])
        self.assertEqual(scan.capture_review_proofs(self.root, self.load_routes([route])), {'proof.json': route['mapping_review']['sha256']})
        for key, value in [('ids', []), ('anchors', []), ('reason', 'changed'), ('source_sha256', 'b'*64), ('whole_file_branches_reviewed', False), ('path', 'other/src/main/a.kt')]:
            changed = dict(row); changed[key] = value; freeze([changed])
            with self.subTest(key=key), self.assertRaises(ValueError): scan.capture_review_proofs(self.root, self.load_routes([route]))
        freeze([row, row])
        with self.assertRaises(ValueError): scan.capture_review_proofs(self.root, self.load_routes([route]))
        freeze([row]); self.write('proof.json', b'changed')
        with self.assertRaises(ValueError): scan.capture_review_proofs(self.root, self.load_routes([route]))

    def test_binary_cosmetic_exact_attestation_no_blanket_exclusion(self):
        data = b'\xffWEBP'; proof = self.approval('nonphysical_cosmetic_caller_use_verified'); proof['caller_use'] = 'Manifest launcher branding only'
        route = self.route('app/src/main/res/mipmap/icon.webp', role='resource', ids=[], anchors=[], decision='reviewed-exclusion', reviewed_source_sha256=scan.digest(data), binary_cosmetic_review=proof)
        record, inverse = self.disposition(route, data)
        self.assertEqual(record['disposition'], 'EXCLUDED'); self.assertEqual(inverse['U01'], [])
        self.assertIn('nonphysical', record['resource_data_presentation_review'])
        plain = dict(route); plain.pop('binary_cosmetic_review')
        self.assertEqual(self.disposition(plain, data)[0]['disposition'], 'REVIEW')
        self.assertEqual(self.disposition(route, data+b'changed')[0]['disposition'], 'REVIEW')
        for status in ('unreadable', 'deleted'):
            record = dict(path=route['path'], sha256=route['reviewed_source_sha256'], read_status=status)
            scan.reconcile_routes([record], {}, self.load_routes([route]), ['U01'])
            self.assertEqual(record['disposition'], 'REVIEW')
        for extra in ({'ids': ['U01']}, {'binary_cosmetic_review': None}, {'decision': 'proposed-review'}):
            with self.assertRaises(ValueError): self.load_routes([dict(route, **extra)])
        numeric = self.route('app/src/main/assets/calculation.dat', ids=[], anchors=[], reviewed_source_sha256=scan.digest(data))
        self.assertEqual(self.disposition(numeric, data)[0]['disposition'], 'REVIEW')

    def test_binary_proof_pins_specific_caller_and_raw_hash(self):
        proof = self.approval('nonphysical_cosmetic_caller_use_verified'); proof['caller_use'] = 'Manifest branding'
        route = self.route('app/src/main/res/icon.webp', role='resource', ids=[], anchors=[], decision='reviewed-exclusion', binary_cosmetic_review=proof)
        row = dict(path=route['path'], decision='reviewed-exclusion', source_sha256=route['reviewed_source_sha256'], caller_use=proof['caller_use'], nonphysical_cosmetic_caller_use_verified=True)
        for valid in (True, False):
            changed = dict(row); changed['caller_use'] = row['caller_use'] if valid else 'physical calculator data'
            data = scan.json_bytes({'rows': [changed]}); self.write('proof.json', data); proof['sha256'] = scan.digest(data)
            if valid: scan.capture_review_proofs(self.root, self.load_routes([route]))
            else:
                with self.assertRaises(ValueError): scan.capture_review_proofs(self.root, self.load_routes([route]))

    def test_w23_note_tracks_dynamic_registration(self):
        for ids in ({'W23': []}, {'U01': []}):
            text, counts = scan.render_markdown([], ids, {'head': 'test'})
            self.assertEqual('W23 is registered' in text.decode(), 'W23' in ids)
            self.assertEqual(counts, {'MAPPED': 0, 'REVIEW': 0, 'EXCLUDED': 0})

    def test_exact_self_noise_filter_no_directory_blanket(self):
        raw = b'?? docs/audits/math/exact.tmp\0?? docs/audits/math/other.tmp\0'
        self.assertEqual(scan.filtered_status(raw, ['docs/audits/math/exact.tmp']), b'?? docs/audits/math/other.tmp\0')
        rename = b'R  output\0source\0'
        self.assertEqual(scan.filtered_status(rename, ['output']), rename)

    def test_status_head_index_stage_and_source_mutations_abort(self):
        for mutation in ('status', 'head', 'index', 'stage', 'source', 'newpath'):
            with self.subTest(mutation=mutation):
                git = FakeGit(self.root)
                frozen = self.freeze(git)
                if mutation == 'status': git.status = b'?? unrelated-evidence.log\0'
                if mutation == 'head': git.head = b'changed\n'
                if mutation == 'index': (self.root / '.git/index').write_bytes(os.urandom(8))
                if mutation == 'stage': git.stage = b'changed'
                if mutation == 'source': self.write('new-module/src/main/a.kt', b'changed')
                if mutation == 'newpath': git.others = b'new/src/main/b.kt\0'
                with patch.object(scan, 'GitReader', return_value=git), self.assertRaises(ValueError):
                    scan.recheck_snapshot(self.root, frozen, scan.OUTPUTS)

    def test_input_mutation_abort(self):
        git = FakeGit(self.root)
        frozen = self.freeze(git)
        path = self.write('input.json', b'before')
        frozen['inputs'] = {'input.json': scan.digest(b'before')}
        path.write_bytes(b'after')
        with patch.object(scan, 'GitReader', return_value=git), self.assertRaises(ValueError): scan.recheck_snapshot(self.root, frozen, scan.OUTPUTS)

    def test_shared_index_dependency_mutation_abort(self):
        git = FakeGit(self.root)
        shared = self.write('.git/sharedindex.fixture', b'before')
        original = git.run
        def with_shared(*args):
            return b'.git/sharedindex.fixture\n' if args == ('rev-parse', '--shared-index-path') else original(*args)
        git.run = with_shared
        frozen = self.freeze(git)
        shared.write_bytes(b'after')
        with patch.object(scan, 'GitReader', return_value=git), self.assertRaises(ValueError): scan.recheck_snapshot(self.root, frozen, scan.OUTPUTS)

    def test_create_new_collision_preserves_foreign_leaf(self):
        git = FakeGit(self.root)
        frozen = self.freeze(git)
        foreign = self.write(scan.BASE + '.current-scan-fixed.md.tmp', b'foreign')
        class Fixed:
            hex = 'fixed'
        with patch.object(scan.uuid, 'uuid4', return_value=Fixed()), self.assertRaises(FileExistsError): scan.publish_pair(self.root, b'markdown\n', frozen)
        self.assertEqual(foreign.read_bytes(), b'foreign')

    def test_publication_source_mutation_aborts_and_cleans_only_owned(self):
        git = FakeGit(self.root)
        frozen = self.freeze(git)
        foreign = self.write(scan.BASE + '.current-scan-foreign.tmp', b'foreign')
        self.write('new-module/src/main/a.kt', b'changed')
        with patch.object(scan, 'GitReader', return_value=git), self.assertRaises(ValueError): scan.publish_pair(self.root, b'markdown\n', frozen)
        self.assertFalse((self.root / scan.OUTPUTS[0]).exists())
        self.assertEqual(foreign.read_bytes(), b'foreign')
        self.assertEqual(list((self.root / scan.BASE).glob('.current-scan-*')), [foreign])

    def test_prior_hash_preflight_preserves_existing_output(self):
        git = FakeGit(self.root)
        frozen = self.freeze(git)
        self.write(scan.OUTPUTS[0], b'user edit')
        with patch.object(scan, 'recheck_snapshot'), self.assertRaises(ValueError): scan.publish_pair(self.root, b'markdown\n', frozen)
        self.assertEqual((self.root / scan.OUTPUTS[0]).read_bytes(), b'user edit')
        self.assertEqual(list((self.root / scan.BASE).glob('.current-scan-*')), [])

    def test_manifest_edit_during_markdown_replace_is_preserved(self):
        git = FakeGit(self.root)
        self.write(scan.OUTPUTS[1], b'prior manifest')
        frozen = self.freeze(git)
        original = os.replace
        calls = []
        def intervening_edit(source, destination):
            calls.append(destination)
            result = original(source, destination)
            if len(calls) == 1:
                self.write(scan.OUTPUTS[1], b'user intervening manifest edit')
            return result
        with patch.object(scan, 'recheck_snapshot'), patch.object(scan.os, 'replace', side_effect=intervening_edit), self.assertRaisesRegex(ValueError, 'before replacement'):
            scan.publish_pair(self.root, b'markdown\n', frozen)
        self.assertEqual(len(calls), 1)
        self.assertEqual((self.root / scan.OUTPUTS[1]).read_bytes(), b'user intervening manifest edit')
        self.assertEqual((self.root / scan.OUTPUTS[0]).read_bytes(), b'markdown\n')
        with self.assertRaises((ValueError, json.JSONDecodeError)):
            scan.validate_output_pair(self.root, False)
        self.assertEqual(list((self.root / scan.BASE).glob('.current-scan-*')), [])

    def test_ordered_pair_interruption_detected_without_restore(self):
        git = FakeGit(self.root)
        frozen = self.freeze(git)
        original = os.replace
        calls = []
        def interrupted(source, destination):
            calls.append(destination)
            if len(calls) == 2: raise OSError('interrupted')
            return original(source, destination)
        with patch.object(scan, 'recheck_snapshot'), patch.object(scan.os, 'replace', side_effect=interrupted), self.assertRaises(OSError): scan.publish_pair(self.root, b'markdown\n', frozen)
        self.assertEqual((self.root / scan.OUTPUTS[0]).read_bytes(), b'markdown\n')
        self.write(scan.OUTPUTS[1], scan.json_bytes({'markdown_sha256': 'wrong'}))
        with self.assertRaises(ValueError): scan.validate_output_pair(self.root, False)
        self.assertEqual(list((self.root / scan.BASE).glob('.current-scan-*')), [])

    def test_successful_pair_and_readonly_validation(self):
        git = FakeGit(self.root)
        frozen = self.freeze(git)
        with patch.object(scan, 'GitReader', return_value=git):
            scan.publish_pair(self.root, b'markdown\n', frozen)
            self.assertEqual(scan.validate_output_pair(self.root)['counts']['REVIEW'], 1)

    def test_reparse_ancestry_and_traversal_refused(self):
        with self.assertRaises(ValueError): scan.validate_destination(self.root, '../outside')
        actual = Path.lstat
        class Reparse:
            st_mode = 0o100644
            st_file_attributes = 0x400
        def fake(path):
            return Reparse() if path == self.root / scan.BASE else actual(path)
        with patch.object(Path, 'lstat', fake), self.assertRaises(ValueError): scan.validate_destination(self.root, scan.OUTPUTS[0])


if __name__ == '__main__':
    unittest.main(verbosity=2)

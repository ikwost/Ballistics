"""Meaningful selection fixtures without Git mutations or application builds."""
import contextlib
import hashlib
import io
import json
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch
import check_change_selection as selection

class SelectionTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory(); self.addCleanup(self.temp.cleanup)
        self.repo=Path(self.temp.name); (self.repo/'docs').mkdir()
        self.base='a'*40; self.candidate='b'*40
    def doc(self,name,source):
        (self.repo/'docs'/name).write_text('---\ntype: Reference\nsources:\n- resource: '+source+'\n---\n',encoding='utf-8')
        target=(self.repo/'docs'/source).resolve();target.parent.mkdir(parents=True,exist_ok=True)
        target.write_text('fixture source',encoding='utf-8')
    def git(self,repo,*args,input_bytes=None):
        if args[0]=='rev-parse': return (self.base if args[-1].startswith('base') else self.candidate)+'\n'
        if args[0]=='diff': return self.diff
        if args[0]=='ls-tree': return ''
        if args[0]=='ls-files' and '--cached' in args: return checkout_names(repo)
        if args[0]=='ls-files': return ''
        if args[0]=='status': return ' M app/source.kt\n?? fixture.json\n'
        raise AssertionError(args)
    def evaluate(self,paths,checks,groups=None):
        self.diff='\0'.join(paths)+'\0'
        record={'schema':1,'comparison_base':self.base,'groups':groups or [{'paths':['*'],'reason':'Reviewed bounded fixture selection','checks':checks,'deadline':'merge','application':{'rationale':'Fixture selection only, not application acceptance','no_behavior_change':'Fixture inputs are simulated'}}]}
        (self.repo/'record.json').write_text(json.dumps(record),encoding='utf-8')
        with patch.object(selection,'git',side_effect=self.git):
            return selection.evaluate(self.repo,'base','HEAD','record.json',True)
    def test_irrelevant_concept_edit_cannot_hide_source_impact(self):
        self.doc('real.md','../core/domain/source.kt'); self.doc('irrelevant.md','../other.kt')
        r=self.evaluate(['core/domain/source.kt','docs/irrelevant.md'],['manual-review','docs','application-selection'])
        self.assertEqual(r['gate'],'FAIL'); self.assertIn('contract-review',str(r['errors']))
        self.assertEqual(r['paths'][0]['consumers'],['docs/real.md'])
    def test_even_cited_concept_edit_still_requires_contract_review(self):
        self.doc('real.md','../source.ps1')
        r=self.evaluate(['source.ps1','docs/real.md'],['manual-review','docs'])
        self.assertEqual(r['gate'],'FAIL')
    def test_uncited_source_requires_disposition(self):
        r=self.evaluate(['core/uncited.kt'],['manual-review'])
        self.assertEqual(r['gate'],'FAIL'); self.assertIn('application-selection',str(r['errors']))
    def test_app_build_manifest_and_resource_inputs_require_docs(self):
        for path in ['app/build.gradle.kts','settings.gradle.kts','app/src/main/AndroidManifest.xml','core/common/src/main/res/values/strings.xml']:
            with self.subTest(path=path):
                r=self.evaluate([path],['manual-review','application-selection','strings'])
                self.assertEqual(r['gate'],'FAIL'); self.assertIn('docs',str(r['errors']))
    def test_shared_and_ios_sources_require_application_selection(self):
        for path in ['shared/src/commonMain/kotlin/Api.kt', 'iosApp/Settings/View.swift', 'iosApp/Settings/Localizable.xcstrings']:
            with self.subTest(path=path):
                result = self.evaluate([path], ['manual-review'])
                self.assertEqual(result['gate'], 'FAIL')
                self.assertIn('docs', str(result['errors']))
                self.assertIn('application-selection', str(result['errors']))
    def test_reviewed_disposition_path_is_usable_but_not_approval(self):
        self.doc('real.md','../core/source.kt')
        r=self.evaluate(['core/source.kt'],['manual-review','docs','application-selection','contract-review'])
        self.assertEqual(r['gate'],'PASS'); self.assertEqual(r['independentReview'],'NOT_PROVEN')
    def test_unknown_path_and_missing_match_fail(self):
        r=self.evaluate(['new/unknown.file'],[],[{'paths':['docs/*'],'reason':'Only doc work here','checks':['docs'],'deadline':'local'}])
        self.assertEqual(r['gate'],'FAIL')
    def test_target_movement_invalidates_base(self):
        (self.repo/'record.json').write_text(json.dumps({'schema':1,'comparison_base':self.base,'groups':[]}),encoding='utf-8')
        self.diff=''
        with patch.object(selection,'git',side_effect=self.git):
            r=selection.evaluate(self.repo,'moved-base','HEAD','record.json',True)
        self.assertEqual(r['gate'],'FAIL')
        self.assertIn('comparison_base differs', r['errors'][0])
    def test_full_diff_includes_deletions_renames_and_worktree_inputs(self):
        calls=[]
        def git(repo,*args):
            calls.append(args)
            if args[0]=='diff':return 'old.kt\0new.kt\0' if 'base' in args else 'unstaged.kt\0staged.kt\0'
            return 'untracked.kt\0'
        with patch.object(selection,'git',side_effect=git):
            paths=selection.changed_paths(self.repo,'base','candidate',True)
        self.assertEqual(paths,['new.kt','old.kt','staged.kt','unstaged.kt','untracked.kt'])
        self.assertIn('--no-renames',calls[0]); self.assertIn('base',calls[0]); self.assertIn('candidate',calls[0])
    def test_unknown_base_is_not_empty_pass(self):
        with patch.object(selection,'git',side_effect=ValueError('missing base')):
            with self.assertRaisesRegex(ValueError,'missing base'):
                selection.evaluate(self.repo,'bad','HEAD','record.json',True)
    def test_cli_unavailable_scope_native_contract(self):
        p=self.repo/'record.json';p.write_text('{}',encoding='utf-8')
        with patch('sys.argv',['selection','--repo-root',str(self.repo),'--base','missing','--disposition','record.json']):
            with patch.object(selection,'evaluate',side_effect=ValueError('missing base')):
                with contextlib.redirect_stdout(io.StringIO()) as output:
                    code=selection.main()
        self.assertEqual(code,2);self.assertIn('UNKNOWN',output.getvalue())
    def test_typo_only_proportional(self):
        r=self.evaluate(['docs/guide.md'],['docs','manual-review'])
        self.assertEqual(r['gate'],'PASS')
    def test_helpers_need_regressions(self):
        r=self.evaluate(['scripts/agent/helper.ps1'],['docs','manual-review'])
        self.assertEqual(r['gate'],'FAIL');self.assertIn('helpers',str(r['errors']))
    def test_application_marker_alone_is_not_substantive_selection(self):
        group={'paths':['*'],'reason':'Fixture scope under review','checks':['docs','manual-review','application-selection'],'deadline':'merge'}
        r=self.evaluate(['core/source.kt'],[],[group])
        self.assertEqual(r['gate'],'FAIL');self.assertIn('application test/scenario',str(r['errors']))
    def test_malformed_disposition_is_unknown_scope(self):
        (self.repo/'record.json').write_text('[]',encoding='utf-8')
        with self.assertRaisesRegex(ValueError,'root must be an object'):
            with patch.object(selection,'git',side_effect=self.git):
                selection.evaluate(self.repo,'base','HEAD','record.json',True)

    def test_root_docs_and_host_doc_adapters_require_docs_but_selection_json_does_not(self):
        for path in ('README.md', 'report.md', 'llms.txt', '.github/copilot-instructions.md'):
            with self.subTest(path=path):
                r = self.evaluate([path], ['manual-review'])
                self.assertEqual(r['gate'], 'FAIL')
                self.assertIn('docs', str(r['errors']))
        self.assertEqual(self.evaluate(['.github/change-selection.json'], ['manual-review'])['gate'], 'PASS')
        self.assertEqual(self.evaluate(['README.md', '.github/copilot-instructions.md'], ['manual-review', 'docs'])['gate'], 'PASS')

    def test_gradle_wrapper_daemon_and_workflows_require_expected_checks(self):
        for path in ('gradlew', 'gradlew.bat', 'gradle/wrapper/gradle-wrapper.properties', 'gradle/gradle-daemon-jvm.properties'):
            with self.subTest(path=path):
                r = self.evaluate([path], ['manual-review', 'docs'])
                self.assertEqual(r['gate'], 'FAIL')
                self.assertIn('application-selection', str(r['errors']))
                r_ok = self.evaluate([path], ['manual-review', 'docs', 'application-selection'])
                self.assertEqual(r_ok['gate'], 'PASS')
        for wf in ('.github/workflows/new_ci.yml', '.github/workflows/new_ci.yaml'):
            with self.subTest(wf=wf):
                r = self.evaluate([wf], ['manual-review'])
                self.assertEqual(r['gate'], 'FAIL')
                self.assertIn('docs', str(r['errors']))
                r_ok = self.evaluate([wf], ['manual-review', 'docs'])
                self.assertEqual(r_ok['gate'], 'PASS')

    def test_output_writes_lf_hash_and_handles_existing_file(self):
        out_path = self.repo / 'out.json'
        self.diff = 'docs/guide.md\0'
        record = {'schema': 1, 'comparison_base': self.base, 'groups': [{'paths': ['*'], 'reason': 'Reviewed bounded fixture selection', 'checks': ['docs', 'manual-review'], 'deadline': 'merge'}]}
        (self.repo / 'record.json').write_text(json.dumps(record), encoding='utf-8')
        args = ['selection', '--repo-root', str(self.repo), '--base', 'base', '--disposition', 'record.json', '--worktree', '--output', str(out_path)]
        with patch('sys.argv', args), patch.object(selection, 'git', side_effect=self.git), contextlib.redirect_stdout(io.StringIO()):
            code = selection.main()
        self.assertEqual(code, 0)
        raw_bytes = out_path.read_bytes()
        self.assertNotIn(b'\r\n', raw_bytes)
        payload = json.loads(raw_bytes.decode('utf-8'))
        self.assertNotIn('index_entries', payload)
        self.assertRegex(payload['index_entries_sha256'], r'^[0-9a-f]{64}$')
        with patch('sys.argv', args), patch.object(selection, 'git', side_effect=self.git), contextlib.redirect_stdout(io.StringIO()), contextlib.redirect_stderr(io.StringIO()):
            code2 = selection.main()
        self.assertEqual(code2, 2)

def checkout_names(repo):
    return ''.join(path.relative_to(repo).as_posix()+'\0' for path in sorted(repo.rglob('*')) if path.is_file())


class CandidateInputTests(unittest.TestCase):
    """Immutable Git-blob fixtures; no Git writes or invented reviewer execution."""
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup)
        self.repo=Path(self.temp.name);(self.repo/'docs').mkdir()
        self.base='a'*40;self.head='b'*40;self.other='c'*40
        self.concept='---\ntype: Reference\nsources:\n- resource: ../core/source.kt\n---\n'
        self.record={'schema':1,'comparison_base':self.base,'groups':[{'paths':['*'],'reason':'Candidate fixture selection under review','checks':['manual-review','docs','application-selection'],'deadline':'merge','application':{'rationale':'Candidate fixture application selection','named_tests':['ExampleTest']}}]}
        self.blobs={}
        self.trees={oid: set() for oid in (self.base,self.head,self.other)}
        self.changed=['core/source.kt']
        for oid in self.trees:
            self.tree_file(oid,'docs/index.md',"---\nokf_version: '0.2'\n---\n")
            self.tree_file(oid,'docs/consumer.md',self.concept)
            self.tree_file(oid,'record.json',json.dumps(self.record))
            self.tree_file(oid,'core/source.kt','base source' if oid==self.base else 'candidate source')
        (self.repo/'docs/consumer.md').write_text(self.concept,encoding='utf-8')
        (self.repo/'record.json').write_text(json.dumps(self.record),encoding='utf-8')
        (self.repo/'core').mkdir()
        (self.repo/'core/source.kt').write_text('candidate source',encoding='utf-8')

    def tree_file(self, revision, path, text):
        self.trees[revision].add(path)
        self.blobs[f'{revision}:{path}'] = text

    def catalog(self, revision):
        for path in sorted(self.trees[revision]):
            text = self.blobs.get(f'{revision}:{path}')
            if text is None:
                yield path, hashlib.sha1(f'{revision}:{path}'.encode()).hexdigest(), None
            else:
                blob = text.encode('utf-8')
                oid = hashlib.sha1(f'blob {len(blob)}\0'.encode() + blob).hexdigest()
                yield path, oid, blob

    def git(self,repo,*args,input_bytes=None):
        if args[0]=='rev-parse':
            if args[-1]=='HEAD':return self.head
            ref=args[-1].removesuffix('^{commit}')
            return {'base':self.base,'HEAD':self.head,'other':self.other}.get(ref,ref)
        if args[0]=='show':
            if args[1] not in self.blobs:raise ValueError('candidate blob unavailable')
            return self.blobs[args[1]]
        if args[0]=='ls-tree':
            return ''.join(f'100644 blob {oid}\t{path}\0' for path, oid, _ in self.catalog(args[-1]))
        if args[0]=='cat-file':
            blobs = {oid: blob for ref in self.trees for _, oid, blob in self.catalog(ref)}
            response = bytearray()
            for oid in input_bytes.decode('ascii').splitlines():
                content = blobs[oid]
                if content is None:
                    response.extend(f'{oid} missing\n'.encode())
                else:
                    response.extend(f'{oid} blob {len(content)}\n'.encode() + content + b'\n')
            return response.decode('utf-8', 'surrogateescape')
        if args[0]=='diff':return ''.join(path+'\0' for path in self.changed)
        if args[0]=='ls-files' and '--cached' in args:return checkout_names(repo)
        if args[0]=='ls-files':return ''
        if args[0]=='status':return ' D docs/consumer.md\n M record.json\n'
        raise AssertionError(args)
    def run_candidate(self,candidate='HEAD',worktree=False):
        with patch.object(selection,'git',side_effect=self.git):
            return selection.evaluate(self.repo,'base',candidate,'record.json',worktree)
    def test_dirty_concept_deletion_cannot_remove_candidate_requirement(self):
        before=self.run_candidate();(self.repo/'docs/consumer.md').unlink();after=self.run_candidate()
        self.assertEqual(before['gate'],'FAIL');self.assertEqual(after['gate'],'FAIL')
        self.assertEqual(before['paths'],after['paths']);self.assertIn('contract-review',after['paths'][0]['required'])
        self.assertEqual(after['inputSource'],'GIT_TREE:'+self.head)
    def test_dirty_disposition_cannot_approve_candidate(self):
        disk=json.loads((self.repo/'record.json').read_text());disk['groups'][0]['checks'].append('contract-review')
        (self.repo/'record.json').write_text(json.dumps(disk),encoding='utf-8')
        self.assertEqual(self.run_candidate()['gate'],'FAIL')
        self.assertEqual(self.run_candidate(worktree=True)['gate'],'PASS')
    def test_explicit_other_candidate_reads_its_own_inputs(self):
        other=json.loads(self.blobs[self.other+':record.json']);other['groups'][0]['checks'].append('contract-review')
        self.blobs[self.other+':record.json']=json.dumps(other)
        result=self.run_candidate('other')
        self.assertEqual(result['gate'],'PASS');self.assertEqual(result['candidate'],self.other)
        self.assertEqual(result['inputSource'],'GIT_TREE:'+self.other)
        self.assertEqual(self.run_candidate()['gate'],'FAIL')
        with self.assertRaisesRegex(ValueError,'current HEAD'):
            self.run_candidate('other',True)
    def test_unchanged_candidate_and_worktree_modes_are_usable(self):
        record=json.loads(self.blobs[self.head+':record.json']);record['groups'][0]['checks'].append('contract-review')
        self.blobs[self.head+':record.json']=json.dumps(record)
        (self.repo/'record.json').write_text(json.dumps(record),encoding='utf-8')
        committed=self.run_candidate();working=self.run_candidate(worktree=True)
        self.assertEqual(committed['gate'],'PASS');self.assertEqual(committed['scope'],'GIT_CANDIDATE')
        self.assertEqual(working['gate'],'PASS');self.assertEqual(working['scope'],'WORKTREE_ONLY')
    def test_unavailable_candidate_blob_is_not_silently_skipped(self):
        del self.blobs[self.head+':docs/consumer.md']
        code, result = self.cli()
        self.assertEqual(code, 2)
        self.assertEqual(result['scope'], 'UNKNOWN')
        self.assertEqual(result['paths'][0]['baseConsumers'], ['docs/consumer.md'])
        self.assertEqual(result['paths'][0]['candidateConsumers'], [])
        self.assertIn('Git blob unavailable', result['citationIndex']['errors']['candidate'][0])

    def cli(self):
        report_path = self.repo / 'selection-result.json'
        args = ['selection', '--repo-root', str(self.repo), '--base', 'base',
                '--disposition', 'record.json', '--output', str(report_path)]
        with patch('sys.argv', args), patch.object(selection, 'git', side_effect=self.git):
            with contextlib.redirect_stdout(io.StringIO()):
                code = selection.main()
        return code, json.loads(report_path.read_text(encoding='utf-8'))

    def set_record_checks(self, *checks):
        record = json.loads(self.blobs[self.head+':record.json'])
        record['groups'][0]['checks'].extend(checks)
        self.tree_file(self.head, 'record.json', json.dumps(record))

    def remove_tree_file(self, revision, path):
        self.trees[revision].remove(path)
        del self.blobs[f'{revision}:{path}']

    def test_replace_citation_and_delete_old_source(self):
        self.changed = ['core/source.kt', 'docs/consumer.md']
        self.remove_tree_file(self.head, 'core/source.kt')
        for oid in (self.base, self.head):
            self.tree_file(oid, 'core/replacement.kt', 'unchanged replacement source')
        self.tree_file(self.head, 'docs/consumer.md', self.concept.replace('source.kt', 'replacement.kt'))
        code, result = self.cli()
        self.assertEqual(code, 1)
        old_source, edited_doc = result['paths']
        self.assertEqual(old_source['baseConsumers'], ['docs/consumer.md'])
        self.assertEqual(old_source['candidateConsumers'], [])
        self.assertIn('contract-review', old_source['required'])
        self.assertIn('contract-review', edited_doc['required'])
        change, = result['citationChanges']
        self.assertEqual(change['old']['target']['location'], 'core/source.kt')
        self.assertEqual(change['new']['target']['location'], 'core/replacement.kt')

    def test_consumers_from_renamed_and_deleted_concepts_are_retained(self):
        self.changed = ['core/source.kt', 'docs/consumer.md', 'docs/removed.md', 'docs/sub/moved.md']
        self.tree_file(self.base, 'docs/removed.md', self.concept)
        self.remove_tree_file(self.head, 'docs/consumer.md')
        self.tree_file(self.head, 'docs/sub/moved.md', self.concept.replace('../core/', '../../core/'))
        self.set_record_checks('contract-review')
        code, result = self.cli()
        self.assertEqual(code, 0)
        self.assertEqual([row['path'] for row in result['paths']], self.changed)
        source = result['paths'][0]
        self.assertEqual(source['baseConsumers'], ['docs/consumer.md', 'docs/removed.md'])
        self.assertEqual(source['candidateConsumers'], ['docs/sub/moved.md'])
        self.assertEqual(source['consumers'], ['docs/consumer.md', 'docs/removed.md', 'docs/sub/moved.md'])
        self.assertEqual(
            [(row['path'], bool(row['old']), bool(row['new'])) for row in result['citationChanges']],
            [('docs/consumer.md', True, False), ('docs/removed.md', True, False), ('docs/sub/moved.md', False, True)],
        )

    def test_doc_only_swap_between_unchanged_sources_needs_review(self):
        self.changed = ['docs/consumer.md']
        for oid in (self.base, self.head):
            self.tree_file(oid, 'core/source.kt', 'same bytes')
            self.tree_file(oid, 'core/replacement.kt', 'same bytes')
        self.tree_file(self.head, 'docs/consumer.md', self.concept.replace('source.kt', 'replacement.kt'))
        code, result = self.cli()
        self.assertEqual(code, 1)
        row, = result['paths']
        self.assertEqual(row['path'], 'docs/consumer.md')
        self.assertEqual(row['required'], ['contract-review', 'docs', 'manual-review'])
        change, = result['citationChanges']
        self.assertEqual(change['old']['target']['location'], 'core/source.kt')
        self.assertEqual(change['new']['target']['location'], 'core/replacement.kt')
        self.assertEqual(change['old']['target']['payload'], change['new']['target']['payload'])

    def test_source_reordering_and_equivalent_uri_spelling_are_ordinary_doc_changes(self):
        self.changed = ['docs/consumer.md']
        first = "- id: first\n  resource: ../core/extra%20source.kt?name=%66oo#%E2%9C%93\n"
        second = "- id: second\n  resource: https://example.org/source\n"
        body = "First claim.[^first]\n\nSecond [claim](guide.md).[^second]\n"
        for oid, declarations in ((self.base, first+second), (self.head, second+first)):
            self.tree_file(oid, 'core/extra source.kt', 'unchanged first source')
            self.tree_file(oid, 'docs/consumer.md', '---\ntype: Reference\nsources:\n'+declarations+'---\n'+body)
        candidate_doc = self.blobs[self.head+':docs/consumer.md']
        self.tree_file(
            self.head, 'docs/consumer.md',
            candidate_doc.replace('%66oo#%E2%9C%93', 'foo#✓').replace('(guide.md)', '(navigation.md)'),
        )
        code, result = self.cli()
        self.assertEqual(code, 0)
        self.assertEqual(len(result['paths']), 1)
        self.assertEqual(result['citationChanges'], [])

    def test_single_source_mapping_syntax_exact_case_and_fragments(self):
        self.changed = ['core/Evidence One.kt']
        for oid in (self.base, self.head):
            self.tree_file(oid, 'core/Evidence One.kt', f'{oid} source')
        self.remove_tree_file(self.base, 'docs/consumer.md')
        self.tree_file(self.head, 'docs/consumer.md',
                       '---\ntype: Reference\nsources: {resource: "../core/Evidence%20One.kt#proof"}\n---\n')
        self.tree_file(self.head, 'docs/wrong-case.md',
                       '---\ntype: Reference\nsources: {resource: "../core/evidence%20One.kt#proof"}\n---\n')
        result = self.run_candidate()
        row, = result['paths']
        self.assertEqual(row['baseConsumers'], [])
        self.assertEqual(row['candidateConsumers'], ['docs/consumer.md'])
        self.assertEqual(result['citationChanges'], [])

    def test_claim_binding_and_duplicate_counts_are_evidence_changes(self):
        self.changed = ['docs/consumer.md']
        declarations = (
            '---\ntype: Reference\nsources:\n'
            '- id: first\n  resource: ../core/source.kt\n'
            '- id: second\n  resource: https://example.org/source\n'
            '- resource: https://example.org/archive\n'
        )
        ignored = '\n\nExample `[^first]`\n\n~~~md\nExample.[^second]\n~~~\n'
        self.tree_file(self.base, 'docs/consumer.md',
                       declarations+'- resource: https://example.org/archive\n---\nClaim A.[^first] Claim B.[^second]'+ignored)
        self.tree_file(self.head, 'docs/consumer.md',
                       declarations+'---\nClaim A.[^second] Claim B.[^first]'+ignored.replace('[^first]', '[^second]'))
        result = self.run_candidate()
        self.assertEqual(result['gate'], 'FAIL')
        first, second, removed = result['citationChanges']
        self.assertEqual(first['old']['claims'], [{'text': 'Claim A. Claim B.', 'prefix': 'Claim A.'}])
        self.assertEqual(second['new']['claims'], first['old']['claims'])
        self.assertEqual(removed['old']['ordinal'], 4)
        self.assertIsNone(removed['new'])

    def test_each_tree_resolves_using_its_own_root_version(self):
        self.changed = ['docs/index.md', 'docs/evidence/source.md']
        for oid in (self.base, self.head):
            self.tree_file(oid, 'docs/sub/guide.md', self.concept.replace('../core/source.kt', 'evidence/source.md#proof'))
            self.tree_file(oid, 'docs/evidence/source.md', f'# Proof\n\n{oid}\n')
        self.tree_file(self.head, 'docs/index.md', "---\nokf_version: '0.3'\n---\n")
        result = self.run_candidate()
        source, root = result['paths']
        self.assertEqual(source['baseConsumers'], ['docs/sub/guide.md'])
        self.assertEqual(source['candidateConsumers'], [])
        self.assertIn('contract-review', root['required'])
        change, = result['citationChanges']
        self.assertEqual(change['old']['target']['fragment'], 'proof')
        self.assertEqual(change['new']['target']['kind'], 'unresolved')

    def test_malformed_concept_leaves_partial_index_and_actual_diff(self):
        self.changed = ['core/source.kt', 'docs/broken.md']
        self.tree_file(self.head, 'docs/broken.md', '---\ntype: Reference\nsources: wrong shape\n---\n')
        code, result = self.cli()
        self.assertEqual(code, 2)
        self.assertFalse(result['citationIndex']['complete'])
        self.assertEqual([row['path'] for row in result['paths']], self.changed)
        self.assertEqual(result['paths'][0]['consumers'], ['docs/consumer.md'])
        self.assertEqual(result['citationChanges'], [])
        self.assertIn('sources must be a mapping or list', result['citationIndex']['errors']['candidate'][0])

    def test_v03_source_ids_use_core_yaml_in_both_trees(self):
        for oid in (self.base, self.head):
            self.tree_file(oid, 'docs/index.md', "---\nokf_version: '0.3'\n---\n")
            self.tree_file(oid, 'docs/consumer.md',
                           '---\ntype: Reference\nsources: {id: on, resource: ../core/source.kt}\n---\nClaim.[^on]\n')
        self.set_record_checks('contract-review')
        code, result = self.cli()
        self.assertEqual(code, 0)
        self.assertTrue(result['citationIndex']['complete'])
        row, = result['paths']
        self.assertEqual(row['baseConsumers'], ['docs/consumer.md'])
        self.assertEqual(row['candidateConsumers'], ['docs/consumer.md'])

if __name__=='__main__': unittest.main()

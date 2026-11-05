"""Meaningful selection fixtures without Git mutations or application builds."""
import contextlib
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
    def git(self,repo,*args):
        if args[0]=='rev-parse': return (self.base if args[-1].startswith('base') else self.candidate)+'\n'
        if args[0]=='diff': return self.diff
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
    def test_reviewed_disposition_path_is_usable_but_not_approval(self):
        self.doc('real.md','../core/source.kt')
        r=self.evaluate(['core/source.kt'],['manual-review','docs','application-selection','contract-review'])
        self.assertEqual(r['gate'],'PASS'); self.assertEqual(r['independentReview'],'NOT_PROVEN')
    def test_unknown_path_and_missing_match_fail(self):
        r=self.evaluate(['new/unknown.file'],[],[{'paths':['docs/*'],'reason':'Only doc work here','checks':['docs'],'deadline':'local'}])
        self.assertEqual(r['gate'],'FAIL')
    def test_target_movement_invalidates_base(self):
        (self.repo/'record.json').write_text(json.dumps({'schema':1,'comparison_base':self.base,'groups':[]}),encoding='utf-8')
        with patch.object(selection,'git',return_value='c'*40):
            with patch.object(selection,'changed_paths',return_value=[]):
                r=selection.evaluate(self.repo,'base','HEAD','record.json',True)
        self.assertEqual(r['gate'],'FAIL')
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

class CandidateInputTests(unittest.TestCase):
    """Immutable Git-blob fixtures; no Git writes or invented reviewer execution."""
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory();self.addCleanup(self.temp.cleanup)
        self.repo=Path(self.temp.name);(self.repo/'docs').mkdir()
        self.base='a'*40;self.head='b'*40;self.other='c'*40
        self.concept='---\ntype: Reference\nsources:\n- resource: ../core/source.kt\n---\n'
        self.record={'schema':1,'comparison_base':self.base,'groups':[{'paths':['*'],'reason':'Candidate fixture selection under review','checks':['manual-review','docs','application-selection'],'deadline':'merge','application':{'rationale':'Candidate fixture application selection','named_tests':['ExampleTest']}}]}
        self.blobs={}
        for oid in (self.head,self.other):
            self.blobs[oid+':docs/consumer.md']=self.concept
            self.blobs[oid+':record.json']=json.dumps(self.record)
        (self.repo/'docs/consumer.md').write_text(self.concept,encoding='utf-8')
        (self.repo/'record.json').write_text(json.dumps(self.record),encoding='utf-8')
    def git(self,repo,*args):
        if args[0]=='rev-parse':
            if args[-1]=='HEAD':return self.head
            ref=args[-1].removesuffix('^{commit}')
            return {'base':self.base,'HEAD':self.head,'other':self.other}.get(ref,ref)
        if args[0]=='show':
            if args[1] not in self.blobs:raise ValueError('candidate blob unavailable')
            return self.blobs[args[1]]
        if args[0]=='ls-tree':return 'docs/consumer.md\0'
        if args[0]=='diff':return 'core/source.kt\0'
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
        with self.assertRaisesRegex(ValueError,'blob unavailable'):self.run_candidate()

if __name__=='__main__': unittest.main()

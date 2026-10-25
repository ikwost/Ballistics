"""Stdlib-only capture regressions; never import/run the scientific generator."""
import copy
import hashlib
import json
from pathlib import Path
import unittest

from reference_aggregation import aggregate_modes,expected_case_names

HERE=Path(__file__).resolve().parent
V2=HERE.parent/'wez-wind-reference-convergence-v2'

def serialized(value):return json.dumps(value,sort_keys=True,allow_nan=False,separators=(',',':')).encode()

def checksum(path):return hashlib.sha256(path.read_bytes()).hexdigest().upper()

class ReferenceAggregationTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.old_pins={name:checksum(V2/name) for name in ('reference-raw.json','comparison.json','review-manifest.json','independent_reference.py')}
        cls.p=json.loads((HERE/'protocol.json').read_text())['frozen_S1_point_mass_contract']
        cls.recorded_comparison=json.loads((V2/'comparison.json').read_text())
        actual=json.loads((V2/'reference-raw.json').read_text())
        channels=[k for k in cls.p['convergence_absolute'] if k!='zero_residual_m']
        cls.header={k:actual[k] for k in ('schema','protocol_sha256','source_register_sha256','environment')}
        cls.base={mode:{'zero_status':actual[mode]['zero_status'],'zero_residual_m':actual[mode]['zero_residual_m'],
            'zero_root_trials':[{'stub_trial':mode,'residual_m':actual[mode]['zero_residual_m']}],
            'cases':[{key:case[key] for key in ('name','status',*channels)} for case in actual[mode]['cases']]}
            for mode in ('normal','strict')}

    @classmethod
    def tearDownClass(cls):
        for name,expected in cls.old_pins.items():
            if checksum(V2/name)!=expected:raise AssertionError('Historical file changed: '+name)

    def publish_stub(self,modes):
        """Publish complete raw/comparison JSON, not just a helper result tuple."""
        before=hashlib.sha256(serialized(modes)).hexdigest()
        rows,maxima,passed,diagnostics=aggregate_modes(modes,self.p)
        comparison=copy.deepcopy(self.recorded_comparison)
        comparison.update({'reference_convergence':'PASS' if passed else 'FAIL',
            'normal_cases':len(modes['normal']['cases']),'strict_cases':len(modes['strict']['cases']),
            'zero_residual_m':{mode:modes[mode].get('zero_residual_m') for mode in ('normal','strict')},
            'maximum_absolute_channel_differences':maxima,'per_case_channel_residuals':rows})
        if diagnostics:comparison['inventory_diagnostics']=diagnostics
        raw={**copy.deepcopy(self.header),'normal':modes['normal'],'strict':modes['strict']}
        encoded=serialized({'raw':raw,'comparison':comparison})
        restored=json.loads(encoded)
        self.assertEqual(raw,restored['raw'])
        self.assertEqual(comparison,restored['comparison'])
        self.assertEqual(before,hashlib.sha256(serialized(modes)).hexdigest(),'Aggregation mutated raw cases/trials/errors')
        print('CAPTURE_STUB '+json.dumps({'test':self.id().split('.')[-1],'status':comparison['reference_convergence'],
            'normal_cases':len(modes['normal']['cases']),'strict_cases':len(modes['strict']['cases']),
            'comparison_rows':len(rows),'publication_bytes':len(encoded),'raw_input_hash_unchanged':True}),flush=True)
        return restored

    def failed_zero(self,mode):
        return {'zero_status':'FAIL','zero_exception_type':'RuntimeError',
            'zero_exception':'Dry-zero trial UNSUPPORTED_MONOTONIC_DOMAIN '+mode,
            'zero_root_trials':[{'angle_rad':-.05,'residual_m':None,'integration':{
                'status':'UNSUPPORTED_MONOTONIC_DOMAIN','segments':[{'event':'retained-'+mode,'state':[0,-.0381,0,800,0,0]}]}}],
            'cases':[]}

    def test_one_zero_exception_empty_vs_complete_publishes_21_missing_rows(self):
        modes=copy.deepcopy(self.base);modes['normal']=self.failed_zero('normal')
        result=self.publish_stub(modes);comparison=result['comparison']
        self.assertEqual('FAIL',comparison['reference_convergence'])
        self.assertEqual(21,len(comparison['per_case_channel_residuals']))
        self.assertTrue(all(row['status']=='FAIL_MISSING_CASE' and not row['normal_present'] and row['strict_present'] for row in comparison['per_case_channel_residuals']))
        self.assertEqual(modes['normal']['zero_exception'],result['raw']['normal']['zero_exception'])
        self.assertEqual(modes['normal']['zero_root_trials'],result['raw']['normal']['zero_root_trials'])

    def test_both_zero_exceptions_empty_publish_21_rows_and_both_errors(self):
        modes={mode:self.failed_zero(mode) for mode in ('normal','strict')}
        result=self.publish_stub(modes);comparison=result['comparison']
        self.assertEqual('FAIL',comparison['reference_convergence'])
        self.assertEqual(21,len(comparison['per_case_channel_residuals']))
        self.assertTrue(all(row['status']=='FAIL_MISSING_CASE' and not row['normal_present'] and not row['strict_present'] for row in comparison['per_case_channel_residuals']))
        for mode in ('normal','strict'):
            self.assertEqual(modes[mode],result['raw'][mode])

    def test_one_missing_case_publishes_one_missing_and_20_residual_rows(self):
        modes=copy.deepcopy(self.base);missing=modes['normal']['cases'].pop(5)['name']
        result=self.publish_stub(modes);comparison=result['comparison'];rows=comparison['per_case_channel_residuals']
        self.assertEqual('FAIL',comparison['reference_convergence'])
        self.assertEqual(21,len(rows))
        self.assertEqual([missing],[row['name'] for row in rows if row.get('status')=='FAIL_MISSING_CASE'])
        ordinary=[row for row in rows if 'channels' in row]
        self.assertEqual(20,len(ordinary))
        self.assertEqual([row for row in self.recorded_comparison['per_case_channel_residuals'] if row['name']!=missing],ordinary)
        self.assertEqual(20,len(result['raw']['normal']['cases']))

    def test_canonical_21_pair_preserves_entire_recorded_success_comparison(self):
        modes=copy.deepcopy(self.base);result=self.publish_stub(modes)
        self.assertEqual('PASS',result['comparison']['reference_convergence'])
        self.assertEqual(self.recorded_comparison,result['comparison'])
        self.assertEqual(expected_case_names(self.p),[row['name'] for row in result['comparison']['per_case_channel_residuals']])
        self.assertNotIn('inventory_diagnostics',result['comparison'])

    def test_duplicate_and_unexpected_reject_without_dropping_raw_entries(self):
        modes=copy.deepcopy(self.base)
        duplicate=copy.deepcopy(modes['normal']['cases'][0]);unexpected=copy.deepcopy(duplicate);unexpected['name']='unexpected-capture-stub'
        modes['normal']['cases'].extend([duplicate,unexpected])
        result=self.publish_stub(modes);comparison=result['comparison']
        self.assertEqual('FAIL',comparison['reference_convergence'])
        diagnostic=comparison['inventory_diagnostics']['normal']
        self.assertEqual([duplicate['name']],diagnostic['duplicates'])
        self.assertEqual(['unexpected-capture-stub'],diagnostic['unexpected'])
        self.assertEqual([],diagnostic['missing'])
        self.assertEqual(23,len(result['raw']['normal']['cases']))
        self.assertEqual(modes['normal']['cases'],result['raw']['normal']['cases'])
        self.assertEqual(self.recorded_comparison['per_case_channel_residuals'],comparison['per_case_channel_residuals'])

if __name__=='__main__':unittest.main(verbosity=2)

"""Literal allowlisted DERIVED view; no model execution or numerical calculations.

Python JSON float round trips preserve binary64 values, not decimal spellings.
Every retained leaf has a source identifier and exact JSON pointer. Publication
uses exclusive creation. Fresh independent bit-for-bit semantic join is required.
"""
from pathlib import Path
import hashlib
import json
import math

ROOT = Path(__file__).resolve().parents[5]
SOURCE = 'docs/audits/math/reference/wez-wind-reference-convergence-v2/'
PINS = {
    'review-manifest.json': ('1CCFA64146E3A179A852192CC459804C8AE9D420F1A433091AAC72B12D34FF6A', None),
    'reference-raw.json': ('59321B374ED95FA71FA0BDAEC6529DE89CABE33E60EE7EFD4CD07513924808B0', 42015442),
    'protocol.json': ('F49F4EFF8D1DB1CD1E9A674CC98F61BC858C07B032F363A246039168C9940DAB', None),
    'source-register.json': ('A8001F05A85D11CBC9485F660FE562F27EC5021A63DF11280317EE1C9DC56920', None),
    'independent_reference.py': ('8910705DC62A05D5139AA2D4C25CA402C5F89A1331FAE2848994E714A0F3C6A7', None),
    'comparison.json': ('3EFAAB9409204F60F64F974AD5BBDBAC1EC5DBBA173DA4B363107E6CA3C6FF75', None),
}
def pairs(items):
    out = {}
    for k, v in items:
        if k in out: raise ValueError('duplicate key: ' + k)
        out[k] = v
    return out
def reject(v): raise ValueError('nonfinite JSON: ' + v)
def load(b):
    v = json.loads(b, object_pairs_hook=pairs, parse_constant=reject)
    def finite(x):
        if isinstance(x, float) and not math.isfinite(x): raise ValueError('nonfinite number')
        if isinstance(x, dict):
            for y in x.values(): finite(y)
        if isinstance(x, list):
            for y in x: finite(y)
    finite(v)
    return v
def read_pinned(name):
    b = (ROOT / (SOURCE + name)).read_bytes()
    sha, size = PINS[name]
    assert hashlib.sha256(b).hexdigest().upper() == sha, name
    assert size is None or len(b) == size, name
    return b
def pointer(obj, path):
    for bit in path.strip('/').split('/'):
        obj = obj[int(bit)] if isinstance(obj, list) else obj[bit]
    return obj
def main():
    blobs = {n: read_pinned(n) for n in PINS}
    manifest = load(blobs['review-manifest.json'])
    for name in PINS.keys() - {'review-manifest.json'}:
        matches = [r for r in manifest['records'] if r['path'] == SOURCE + name]
        assert len(matches) == 1
        assert matches[0]['sha256'] == PINS[name][0]
        assert matches[0]['bytes'] == len(blobs[name])
    sources = {'raw': load(blobs['reference-raw.json']), 'protocol': load(blobs['protocol.json'])}
    provenance = {}
    def copy(source, path, dest):
        value = pointer(sources[source], path)
        def leaves(v, s, d):
            if isinstance(v, dict):
                for k, x in v.items(): leaves(x, s+'/'+k, d+'/'+k)
            elif isinstance(v, list):
                for i, x in enumerate(v): leaves(x, s+'/'+str(i), d+'/'+str(i))
            else: provenance[d] = {'source': source, 'pointer': s}
        leaves(value, path, dest)
        return value
    expected_names = [n for r in (100,800,1000) for n in
        [f'r{r}_calm_control'] + [f'r{r}_u{u}_clock{c}' for u in ('4.47','30') for c in (0,3,9)]]
    raw = sources['raw']
    assert [c['name'] for c in raw['strict']['cases']] == expected_names
    assert raw['strict']['zero_status'] == 'PASS'
    out = {'metadata': {'derived': True, 'selected_mode': 'strict', 'all21_not_subset': True,
        'scope': 'conditional-model-only', 'generator_not_rerun': True,
        'serialization': 'binary64 values and leaf types retained; decimal spellings not retained',
        'sources': {n: {'path': SOURCE+n, 'sha256': h, 'bytes':len(blobs[n])} for n,(h,_) in PINS.items()},
        'omissions': ['normal', 'strict/zero_root_trials', 'remaining accepted meshes',
                      'per-segment mechanics', 'unselected integration diagnostics',
                      'incremental_lateral_minus_rotating_calm_m', 'comparison residuals'],
        'case_indices': list(range(21)), 'case_order': expected_names},
        'raw': {}, 'strict': {}, 'physical_contract': {}, 'cases': []}
    for k in ('schema','protocol_sha256','source_register_sha256','environment'):
        out['raw'][k] = copy('raw','/'+k,'/raw/'+k)
    for k in ('mode','settings','zero_density_kg_m3','zero_sound_mps','live_density_kg_m3',
              'live_sound_mps','bore_rad','zero_status','zero_residual_m'):
        out['strict'][k] = copy('raw','/strict/'+k,'/strict/'+k)
    for k in ('bc','mass_grains','muzzle_mps','sight_m','constants','dry_zero','live','main_grid',
              'controls','future_S2_engineering_application_bounds'):
        out['physical_contract'][k] = copy('protocol','/frozen_S1_point_mass_contract/'+k,'/physical_contract/'+k)
    out['integration_override'] = copy('protocol','/integration_override','/integration_override')
    fields = ('name','range_m','wind_speed_mps','clock','wind_xyz_mps','status','drop_m','lateral_m',
              'speed_mps','air_relative_speed_mps','time_s','mach','energy_j')
    for i in range(21):
        src, dst = f'/strict/cases/{i}', f'/cases/{i}'
        c = {k: copy('raw',src+'/'+k,dst+'/'+k) for k in fields}
        assert c['status'] == 'RANGE_REACHED'
        position = i % 7
        assert c['range_m'] == (100,800,1000)[i // 7]
        assert c['wind_speed_mps'] == (0.0 if position == 0 else 4.47 if position <= 3 else 30)
        assert c['clock'] == (None if position == 0 else (0,3,9)[(position-1) % 3])
        c['integration'] = {k: copy('raw',src+'/integration/'+k,dst+'/integration/'+k) for k in
            ('range_m','angle_rad','rho_kg_m3','sound_mps','wind_xyz_mps','omega_xyz_rad_s','terminal_time_s','terminal_state')}
        c['initial_state'] = copy('raw',src+'/integration/segments/0/accepted_mesh/0/state',dst+'/initial_state')
        assert len(c['initial_state']) == 6
        out['cases'].append(c)
    out['pointer_map'] = provenance
    b = (json.dumps(out, indent=2, ensure_ascii=False, allow_nan=False)+'\n').encode('utf-8')
    target = ROOT/'core/domain/src/test/resources/wez-wind-reference-convergence-v2-strict-derived.json'
    with target.open('xb') as f: f.write(b)
    print(json.dumps({'path':target.relative_to(ROOT).as_posix(),'bytes':len(b),'sha256':hashlib.sha256(b).hexdigest().upper(),'cases':21}))
if __name__ == '__main__': main()

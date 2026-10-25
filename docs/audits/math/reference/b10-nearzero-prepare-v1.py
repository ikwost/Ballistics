"""B10 preparation only: create new immutable baseline and frozen protocol artifacts."""
import hashlib, json, subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parents[4]
HERE = Path(__file__).resolve().parent
def digest(raw): return hashlib.sha256(raw).hexdigest().upper()
def write(name, raw):
    with (HERE / name).open('xb') as out: out.write(raw)
def json_write(name, obj): write(name, (json.dumps(obj, indent=2) + '\n').encode())
def git(*args):
    run = subprocess.run(['git', *args], cwd=ROOT, capture_output=True)
    if run.returncode: raise RuntimeError(run.stderr.decode(errors='replace'))
    return run.stdout

write('b10-nearzero-baseline-status-v1.txt', git('status', '--porcelain=v1', '--untracked-files=all'))
write('b10-nearzero-baseline-v1.diff', git('diff', '--binary', 'HEAD'))
inventory = {}
for base in (ROOT/'docs/audits/math', ROOT/'core/domain/src'):
    for path in base.rglob('*'):
        if path.is_file() and not path.name.startswith('b10-nearzero-'):
            inventory[path.relative_to(ROOT).as_posix()] = digest(path.read_bytes())
json_write('b10-nearzero-baseline-inventory-v1.json', inventory)
pins = {
 'core/domain/src/main/java/com/eli/ballisticspec/domain/util/BallisticTrajectoryMath.kt': '0DA48688D87186688E8AFA72D3C3CAAA1ECD3787FA0FD49899F39731D9F48D9E',
 'core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt': 'A710B34CA1A19A37B380A5CD25D19242231A7666486C0DBCD2957F7195616534',
 'docs/audits/math/reference/jbm_mcg1.txt': '0E40F44240ABC62427065D5BF2DB67FE4522A093E8A9A6C839F2ACC930074635',
 'docs/audits/math/reference/point_mass_reference.py': 'D6C8FB3A72D19C265ECAF27AA5DFE99406E55E8F12752095FF8B19A0116894E6',
 'docs/audits/math/reference/point_mass_fixture.json': '7AB4C966EE1B85B1F30E3080949F53D1A0DEE5874470908BDF3C2027517C33D6',
}
for relative, expected in pins.items():
    raw=(ROOT/relative).read_bytes()
    assert digest(raw)==expected, relative
    if relative.endswith('.kt'): write('b10-nearzero-before-'+Path(relative).name+'.snapshot', raw)
json_write('b10-nearzero-protected-pins-v1.json', pins)
protocol = {
 'version': 1, 'frozen_before_outputs': True,
 'model': 'Independent four-state point mass, x forward/y up, level LOS; no wind or Omega',
 'inputs': {'rho_kg_m3':1.225, 'sound_m_s':340.29, 'g_m_s2':9.80665, 'bc_g1':0.5, 'velocity_m_s':800.0, 'sight_m':0.0381, 'far_zero_m':[100.0,200.0]},
 'initial_state': '[0, -sight, velocity*cos(theta), velocity*sin(theta)]',
 'drag': '-pi*rho*Cd(speed/sound)*speed*v/(8*(0.45359237/0.0254**2)*BC)',
 'table': {'file':'jbm_mcg1.txt','sha256':pins['docs/audits/math/reference/jbm_mcg1.txt'],'interpolation':'linear Mach/Cd; constant endpoints'},
 'brent': {'bracket_rad':[-0.05,0.15], 'xtol':1e-14,'rtol':9e-16},
 'normal': {'method':'DOP853','rtol':1e-12,'atol':1e-13,'max_step':0.0025},
 'strict': {'method':'DOP853','rtol':1e-13,'atol':1e-14,'max_step':0.00125},
 'events': {'near':'ascending y=0','apex':'descending vy=0','far':'terminal ascending x=far_zero','time_span_s':[0,30], 'require':'successful integration and exactly one of each event at solved angle'},
 'absolute_convergence_limits': {'angle_rad':1e-10,'near_x_m':1e-6,'near_t_s':1e-9,'near_vy_m_s':1e-6,'apex_x_m':1e-6,'apex_y_m':1e-8,'apex_t_s':1e-9,'normal_zero_residual_m':1e-10,'strict_zero_residual_m':1e-10,'zero_residual_difference_m':1e-10},
 'future_app_bounds': {'near_x_m':{'100':1.0,'200':0.25}, 'apex_x_m':1.0,'apex_y_m':0.002,'far_ordinate_m':0.002,'far_zero':'exact tagged Float identity','imperial':'distance/bounds divide by 0.9144; height/bounds divide by 0.0254','scope':'fixture-specific engineering bounds, not universal accuracy'},
 'future_analytical_crossing': {'previous':[10.0,-0.2],'current':[12.0,0.3],'expected_m':10.8,'absolute_tolerance_m':1e-6},
 'failure_policy':'Preserve all outputs, environment, stdout, exit, counts, residuals and violations; never retune; failed/unavailable reference blocks numerical patch',
 'provenance_packets':['point_mass_fixture.json','b15_zero_atmosphere_review_manifest.json','b20-predeclared-reference-policy.json'],
}
json_write('b10-nearzero-protocol-v1.json', protocol)
write('b10-nearzero-protocol-v1.md', b'''---
type: Reference
title: B10 near-zero frozen reference protocol
description: Freezes the two independent level-fire references and future engineering bounds before output generation.
tags: [ballistics, reference, near-zero]
sources:
  - resource: b10-nearzero-protocol-v1.json
  - resource: point_mass_fixture.json
  - resource: ../../../agent-workflows.md
status: draft
---

# B10 near-zero frozen reference protocol

The [machine-readable protocol](b10-nearzero-protocol-v1.json) freezes all inputs,
solver settings, event requirements, absolute convergence limits and future app
bounds before either reference output. NORMAL and STRICT solve their bore angles
independently. Any violation blocks the mathematical patch without retuning.

The independent generator uses the published JBM G1 Mach/Cd table, four-state
DOP853 integration and Brent zeroing. It imports neither app code nor historical
generators. Existing primary-source provenance is retained in the pinned packets.
This measures numerical model conformance for two fixtures, not empirical firing
accuracy. Future app bounds are fixture-specific engineering tolerances.

This preparation phase extracts only the existing endpoint-returning condition
into an internal primitive seam. Its previousX input is intentionally unused.
No interpolation, tolerance, integration or public-model change is made here.
Actual behavioral RED tests and the numerical patch require a later fresh review.
''')
print(json.dumps({'status':'frozen','protocol_sha256':digest((HERE/'b10-nearzero-protocol-v1.json').read_bytes()),'inventory_count':len(inventory)}))

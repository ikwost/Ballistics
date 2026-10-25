"""Explicit S1 source/protocol freeze; no writes on import/default invocation."""
import argparse
import hashlib
import json
from pathlib import Path
from datetime import datetime, timezone

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[4]

def pin(path):
    raw = path.read_bytes()
    return {'bytes': len(raw), 'sha256': hashlib.sha256(raw).hexdigest().upper()}

def main():
    p = argparse.ArgumentParser()
    p.add_argument('--freeze', action='store_true')
    a = p.parse_args()
    if not a.freeze:
        p.print_help()
        return
    protocol = json.loads((HERE / 'protocol.json').read_text(encoding='utf-8'))
    names = [
        'core/domain/src/main/java/com/eli/ballisticspec/domain/util/MonteCarloWezSimulator.kt',
        'core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt',
        'core/domain/src/main/java/com/eli/ballisticspec/domain/util/VectorBallisticsEngine.kt',
        'core/domain/src/test/java/com/eli/ballisticspec/domain/util/BryanLitzWezBenchmarkTest.kt',
        'core/model/src/main/java/com/eli/ballisticspec/core/model/WezModels.kt',
        'core/model/src/main/java/com/eli/ballisticspec/core/model/TargetContour.kt',
        'core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/SimulateWezHitProbabilityUseCase.kt',
        'docs/audits/math/reference/sniper_point_mass_reference.py',
        'docs/audits/math/reference/sniper_point_mass_fixture.json',
        'docs/audits/math/reference/jbm_mcg1.txt',
        'docs/audits/math/reference/w04-bryan-litz-final-postrepair.xml',
        'docs/audits/math/reference/w04-historical-bryan-litz-diagnostic.xml',
        'docs/audits/math/reference/w06-wilson-reference-postextract.xml',
    ]
    records = []
    for name in names:
        path = ROOT / name
        record = {'path': name, **pin(path)}
        if path.name in protocol['immutable_inputs']:
            assert record['sha256'] == protocol['immutable_inputs'][path.name], name
        snapshot = path.name + '.snapshot'
        with (HERE / snapshot).open('xb') as f:
            f.write(path.read_bytes())
        records.append({**record, 'snapshot': snapshot})
    sources = [
        {'id': 'AB068', 'url': 'https://appliedballisticsllc.com/wp-content/uploads/2019/11/Applied-Ballistics-Analytics-User-Manual.pdf', 'version': 'Build068; printed pp18-20', 'consulted_utc_date': '2026-10-16', 'scope': 'Uncertainty convention qualification only; p18 narrative approximately 95 percent, p19 Table3 labels one sigma. No support for inherited exact bands.', 'capture': 'Live web text inspected; p19 PDF screenshot requested. No byte-pinned PDF download retained; metadata/URL citation only.'},
        {'id': 'NWS', 'url': 'https://forecast.weather.gov/glossary.php?word=wind', 'version': 'Live glossary retrieved 2026-10-16; no fixed version', 'scope': 'Wind FROM convention, observation averaging versus peak gust; no universal gust ratio', 'capture': 'Live web text inspected; no byte-pinned HTML retained.'},
        {'id': 'NIST-Wilson', 'url': 'https://www.itl.nist.gov/div898/handbook/prc/section2/prc241.htm', 'version': 'Existing primary control in protected evidence.md WEZ statistics', 'scope': 'Wilson score interval; reused provenance, not new discovery'},
        {'id': 'JBM-G1', 'url': 'https://jbmballistics.com/ballistics/downloads/text/mcg1.txt', 'version': 'Pinned existing 79-node BRL/JBM G1 table', 'scope': 'Mach/Cd nodes; exact raw bytes in snapshot'},
        {'id': 'NASA-drag', 'url': 'https://www1.grc.nasa.gov/beginners-guide-to-aeronautics/drag-equation/', 'version': 'Existing primary provenance in evidence.md', 'scope': 'Drag law only, not calibrated WEZ gains'},
        {'id': 'Sierra-BC', 'url': 'https://www.sierrabullets.com/wp-content/uploads/2018/10/the_ballistic_coefficient.pdf', 'version': 'Existing primary provenance in evidence.md', 'scope': 'Conventional G-model BC normalization'},
        {'id': 'SciPy', 'url': 'https://docs.scipy.org/doc/scipy/reference/generated/scipy.integrate.solve_ivp.html', 'version': 'Execution package pinned1.18.0; existing official reference', 'scope': 'DOP853 high precision integrator; not field validation'},
    ]
    output = {'schema': 'ballisticspec.s1.source-register.v1', 'frozen_utc': datetime.now(timezone.utc).isoformat(), 'protocol': pin(HERE / 'protocol.json'), 'records': records, 'primary_sources': sources,
              'independence': 'Application snapshots are source/API qualification only. Numerical solver is existing independently formulated SciPy reference; no Kotlin solver code is translated or invoked. Newly derived Gaussian/wind/Wilson controls use mathematical distributions, not application outputs.'}
    with (HERE / 'source-register.json').open('x', encoding='utf-8', newline='\n') as f:
        json.dump(output, f, indent=2)
        f.write('\n')
    print(json.dumps({'sources': len(records), 'protocol': output['protocol'], 'frozen_utc': output['frozen_utc']}))

if __name__ == '__main__':
    main()

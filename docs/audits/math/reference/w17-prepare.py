from pathlib import Path
import hashlib,json,subprocess
r=Path('docs/audits/math/reference')
def new(name,data):
    with (r/name).open('xb') as f:f.write(data if isinstance(data,bytes) else data.encode('utf-8'))
paths=['feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModel.kt','feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/WindClockBoundaryTest.kt','feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperViewModelTest.kt','feature/sniper/impl/src/test/java/com/eli/ballisticspec/feature/sniper/ui/SniperAsyncPublicationTest.kt','core/domain/src/main/java/com/eli/ballisticspec/domain/util/SniperBallisticsSolver.kt','core/domain/src/main/java/com/eli/ballisticspec/domain/usecase/CalculateSniperSolutionUseCase.kt']
docs=['docs/audits/math/inventory.md','docs/audits/math/report.md','docs/audits/math/evidence.md','docs/audit-remediation.md','docs/features/sniper-mode.md','docs/architecture/implementation-status.md']
pins=[]
for p in paths+docs:
    b=Path(p).read_bytes();new('w17-before-'+Path(p).name+'.snapshot',b);pins.append({'path':p,'sha256':hashlib.sha256(b).hexdigest(),'bytes':len(b)})
new('w17-baseline-pins.json',json.dumps(pins,indent=2)+'\n')
new('w17-baseline-status.txt',subprocess.check_output(['git','status','--short']))
new('w17-baseline-diff.snapshot',subprocess.check_output(['git','diff','--binary']))
new('w17-baseline-scope.diff',subprocess.check_output(['git','diff','--']+paths))
old=Path(paths[0]).read_text(encoding='utf-8')
math='''        val relAngleRad = Math.toRadians((effectiveClock * 30.0) % 360.0)
        val crosswindMps = (state.windBracket.speedAverageMps * kotlin.math.sin(relAngleRad)).toFloat()

        // Aerodynamic Jump: AJ (MIL) = 0.010 * W_cross * (1.5 / Sg) * TwistDir
        val sg = 1.5f // Nominal gyroscopic stability
        val twistDir = 1.0f // Right-hand twist
        val ajMil = 0.010f * crosswindMps * (1.5f / sg) * twistDir

'''
transforms=[(math,''),('windBracket = current.windBracket.copy(directionClockHour = effectiveClock),\n                aerodynamicJumpMil = ajMil','windBracket = current.windBracket.copy(directionClockHour = effectiveClock)'),('''                solution = null,
                wezSimulationResult = null,
                rangeCardTargets = current.rangeCardTargets.map { it.copy(solution = null) }''','''                solution = null,
                aerodynamicJumpMil = 0f,
                wezSimulationResult = null,
                rangeCardTargets = current.rangeCardTargets.map { it.copy(solution = null) }'''),('current.copy(solution = solution, rangeCardTargets = updatedRangeCards)','current.copy(solution = solution, aerodynamicJumpMil = solution.aerodynamicJumpMil, rangeCardTargets = updatedRangeCards)'),('''                            solution = null,
                            wezSimulationResult = null,''','''                            solution = null,
                            aerodynamicJumpMil = 0f,
                            wezSimulationResult = null,''')]
proposal=old
for a,b in transforms:
    assert proposal.count(a)==1,(a,proposal.count(a));proposal=proposal.replace(a,b)
inverse=proposal
for a,b in reversed(transforms):
    if b:assert inverse.count(b)==1;inverse=inverse.replace(b,a)
    else:inverse=inverse.replace('        _uiState.update { current ->\n            current.copy(\n                windBracket = current.windBracket.copy(directionClockHour = effectiveClock)',a+'        _uiState.update { current ->\n            current.copy(\n                windBracket = current.windBracket.copy(directionClockHour = effectiveClock)',1)
assert inverse==old
new('w17-production.proposal',proposal)
new('w17-production-transforms.json',json.dumps([{'old':a,'new':b} for a,b in transforms],indent=2)+'\n')
new('w17-production-inverse.json',json.dumps({'exact_inverse_matches_baseline':True,'baseline_sha256':hashlib.sha256(Path(paths[0]).read_bytes()).hexdigest()})+'\n')
print('W17 baseline and exact proposal captured')

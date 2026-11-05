from pathlib import Path
import re
p=Path('docs/decision-tree-flow.html');s=p.read_text(encoding='utf-8')
s=s.replace('G7 Drag Trajectory Formula (Exterior Math)','G1-Scaled Table Trajectory (Exterior Math)')
s=s.replace('The feature contract defines shipped behavioral invariants; the cited ADR provides the mathematical formulation; the open APP-xx item flags pending work. All other 47 docs are safely omitted.','The feature contract records shipped behavior; ADRs retain decisions and open APP items identify gaps. This illustrated selection is not an exhaustive impact review; inspect affected consumers before excluding other contracts.')
start=s.index('    const SDD_SLICES_DATA =');end=s.index('    let activeScenario',start)
part=s[start:end]
examples=[('docs/features/sniper-mode.md','SniperBallisticsSolverTest'),('docs/features/ballistic-table.md','BallisticTrajectoryMathTest'),('docs/features/shot-timer.md','ShotDetectorTest'),('docs/architecture/data-layer.md','TargetDatabaseMigrationTest'),('docs/features/hit-factor.md','HitFactorUseCasesTest')]
i=iter(examples)
def replace(m):
    path,test=next(i)
    return 'code: `Illustrative navigation sketch; not a contract excerpt.\\nRead '+path+' and its cited sources/current implementation status.\\nExample routing only (not test execution):\\n& ./scripts/agent/run_test.ps1 -Class '+test+' -Plan`,\n        rationale: "Illustrative starting context. Review the full base-to-candidate change, shared consumers and acceptance before selecting or excluding further evidence; token figures are unmeasured estimates."'
part=re.sub(r'code: `[\s\S]*?`,\n        rationale: "[^"\n]*"',replace,part)
s=s[:start]+part+s[end:];p.write_text(s,encoding='utf-8',newline='')
p=Path('docs/interactive-guide.html');s=p.read_text(encoding='utf-8')
s=re.sub(r'constraints: "[^"\n]*"','constraints: "Read the linked canonical contract, current implementation status and canonical verification policy; this optional view does not restate acceptance requirements."',s)
p.write_text(s,encoding='utf-8',newline='')
p=Path('docs/doc-skills-matrix.html');s=p.read_text(encoding='utf-8').replace('Playbook for trajectory solver, drag functions (G1, G7), atmospheric calculations, ammo presets.','Playbook for the G1-scaled trajectory table, ammo presets and local unit overrides; see canonical contract.');p.write_text(s,encoding='utf-8',newline='')

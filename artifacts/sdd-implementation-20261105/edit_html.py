from pathlib import Path
import re,json,subprocess
root=Path.cwd()
pages=['interactive-guide.html','decision-tree-flow.html','doc-skills-matrix.html']
replace={'AcousticShotDetectorEngineTest':'ShotDetectorTest','AppDatabaseMigrationTest':'TargetDatabaseMigrationTest','DatabaseMigrationTest':'TargetDatabaseMigrationTest','ExteriorBallisticsEngineBenchmarkTest':'BallisticTrajectoryMathTest','HitFactorScoringEngineTest':'HitFactorUseCasesTest','SniperHudSolverEngineTest':'SniperBallisticsSolverTest','TargetCoordinateTransformTest':'TargetImageCoordinateUtilTest','TargetViewModelTest':'TargetAnalysisViewModelTest','UnitConversionEngineTest':'UnitConverterUtilTest','NavigationDestinationRouteTest':'DeepLinkRoutingTest','BallisticsSolverTest':'BallisticTrajectoryMathTest'}
for page in pages:
    p=root/'docs'/page;s=p.read_text(encoding='utf-8')
    for a,b in replace.items():s=re.sub(r'\b'+a+r'\b',b,s)
    s=s.replace('docs/features/settings-preferences.md','docs/features/settings-prefs.md').replace('docs/features/target-camera.md','docs/features/target-analysis.md')
    s=s.replace('app/src/test/java/com/eli/ballisticspec/AppModuleKoinTest.kt','app/src/test/java/com/eli/ballisticspec/di/AppModuleKoinTest.kt').replace('app/src/test/java/com/eli/ballisticspec/AppModuleRuntimeGraphTest.kt','app/src/test/java/com/eli/ballisticspec/di/AppModuleRuntimeGraphTest.kt')
    s=s.replace('Strict UTF-8 without BOM confirmed.','No U+FEFF at start of pasted text; original file encoding is not inspected.')
    s=s.replace('Grounded \'sources:\' entry confirmed.','A sources entry is present; checkout grounding is not checked.')
    s=s.replace('OKF & Documentation Gate Passed cleanly!','Illustrative text checks found no issues; authoritative validation NOT_RUN.')
    s=s.replace('Validation Gate Errors Found:','Illustrative text issues found:')
    s=s.replace('Missing or invalid \'type\'. Allowed OKF types: Feature, Architecture, Reference, Playbook, Audit, Report.','Missing nonempty type (portable OKF allows custom types).')
    s=s.replace('/^type:\\s*(Feature|Architecture|Reference|Playbook|Audit|Report)\\b/m','/^type:[ \\t]*[^\\s]+/m')
    s=s.replace("OKF Portable Spec: 'type' is valid.","Nonempty type text present; this is not a YAML parser.")
    s=s.replace('tags\' array verified.','tags\' text pattern matched.')
    s=s.replace('G1 and G7 standard drag tables','G1-scaled trajectory table; no G7 selection')
    s=s.replace('G1/G7 drag curves','G1-scaled trajectory table')
    s=s.replace('Slices trajectory math and G1/G7 drag equations from ADR-006. Completely filters out UI layout files, audio DSP docs, and navigation specifications.','Illustrative starting selection. Review full change and affected consumers before excluding any contract.')
    s=s.replace('The agent slices ONLY the 2 relevant files (features/sniper-mode.md and ADR-010). All other 46 documents (room, audio DSP, ballistics table, historical audit archives) are safely excluded, saving 125,000+ tokens.','Illustrative starting selection, not an exhaustive impact assessment. Context figures are estimates, not measured token savings.')
    s=s.replace('Tokens Injected','Illustrative tokens').replace('Tokens Saved','Illustrative tokens').replace('Tokens saved','Illustrative tokens')
    s=s.replace('${sliceData.reduction} Filtered','${sliceData.reduction} illustrative selection')
    # Human optional view: every mirrored constraint array points to the real contract,
    # avoiding a second set of purported implementation invariants.
    if page=='doc-skills-matrix.html':
        s=re.sub(r'constraints: \[[\s\S]*?\n          \],',"constraints: ['Read the linked canonical contract and current implementation status; this optional map does not restate acceptance requirements.'],",s)
        s=s.replace('Point-mass 3DOF trajectory solver, G1-scaled trajectory table, atmospheric density altitude, drop/drift.','G1-scaled trajectory table; see canonical contract for solver and unit boundaries.')
    notice='<aside style="padding:16px;border:2px solid #888">Optional human view. Examples and traces are simulated; token figures are illustrative estimates. Canonical contracts govern. The pasted-text exercise cannot validate YAML, original UTF-8 bytes, checkout paths, or complete gates. Run <code>scripts/agent/verify_docs.ps1</code>; review <a href="agent-workflows.md">agent workflows</a>.</aside>'
    s=s.replace('<body>','<body>\n'+notice,1)
    p.write_text(s,encoding='utf-8',newline='')

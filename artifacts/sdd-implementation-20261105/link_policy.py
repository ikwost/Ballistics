from pathlib import Path
import json
for p in [Path('.agents/skills/design-system/SKILL.md'),Path('.agents/subagents/android-ui-designer.md')]:
    s=p.read_text(encoding='utf-8')
    s=s.replace('requires Android CLI; validates rendering and 48dp touch targets, report `NOT_RUN` if CLI unavailable','requires Android CLI; reports rendering separately from the observed layout-bounds screen; physical touch regions/accessibility remain `NOT_RUN` without runtime evidence')
    s=s.replace('Audit: Ensure 48dp minimum touch targets pass without violations (`A11y Violations: 0`).','Audit: Use the fresh run report for layout PASS/FAIL/NOT_RUN and static NOT_APPLICABLE; this 48dp layout diagnostic does not certify physical touch regions or general accessibility. See the [canonical preview limits](../../docs/agent-workflows.md#preview-evidence-limits).')
    s=s.replace('under `build/previews/`','under the reported fresh `build/previews/run-<guid>/` leaf')
    p.write_text(s,encoding='utf-8',newline='')
# Every existing skill/role links to the shared policy rather than copying a matrix.
for p in list(Path('.agents/skills').glob('*/SKILL.md'))+list(Path('.agents/subagents').glob('*.md')):
    s=p.read_text(encoding='utf-8')
    relative='../../../' if p.name=='SKILL.md' else '../../'
    line='\nVerification selection and readiness follow the [canonical change policy]('+relative+'docs/agent-workflows.md#proportionate-change-verification).\n'
    if 'canonical change policy' not in s:s+=line
    p.write_text(s,encoding='utf-8',newline='')
record={'schema':1,'comparison_base':'39698b267b8af0ef6f4735924ffe23f129a71e4e','review':'Pending independent implementation review; this author selection is not approval.', 'groups':[{'paths':['docs/*','.agents/*','scripts/*','.github/*','artifacts/sdd-reaudit-20261105/*','artifacts/sdd-implementation-20261105/*'],'reason':'Authorized verification tooling and policy pilot; application inputs are read-only. Review canonical claims, helper failures, HTML parity, and full changed-path disposition. Preserve historical audit bytes.','checks':['manual-review','contract-review','docs','helpers','okf-tests','html-inventory','selector-plans'],'deadline':'merge'}]}
Path('.github/change-selection.json').write_text(json.dumps(record,indent=2)+'\n',encoding='utf-8')
# Explicit UTF-8 without BOM for newly written task tooling.
for p in list(Path('scripts/okf').glob('*.py'))+list(Path('scripts/agent').glob('*.ps1'))+[Path('scripts/agent/test_html_exercise.cjs')]:
    raw=p.read_bytes()
    if raw.startswith(b'\xef\xbb\xbf'):p.write_bytes(raw[3:])

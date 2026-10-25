from pathlib import Path
import json,datetime
p=Path(__file__).parent
names={f.name for f in p.iterdir() if f.is_file()}
for phase,cls in [('range-ui','com.eli.ballisticspec.ui.sniper.SniperRangeCardPresentationTest'),('wind-ui','com.eli.ballisticspec.ui.sniper.WindStoredGustPresentationTest')]:
    for attempt in range(1,4):
        leaf=f'{phase}-attempt{attempt}'
        for suffix in ['-pins.json','-runner.snapshot','-exit.json','-source.snapshot',f'-TEST-{cls}.xml']:
            names.add(leaf+suffix)
names.update(['packet-manifest.json','frozen-filenames.json','case-outcomes.json','preservation.json','verify-docs-output.snapshot','verify-docs-exit.json','verify-okf-output.snapshot','verify-okf-exit.json','execution-report.md','index.md','freeze-packet.py'])
names.update(['verify-docs-final-output.snapshot','verify-docs-final-exit.json','verify-okf-final-output.snapshot','verify-okf-final-exit.json'])
(p/'frozen-filenames.json').write_text(json.dumps({'utc':datetime.datetime.now(datetime.timezone.utc).isoformat(),'purpose':'Fixed capture names before packet freeze; optional unexecuted attempts are not artifacts or test evidence.','names':sorted(names)},indent=2)+'\n',encoding='utf-8')
print('fixed possible artifact names',len(names))

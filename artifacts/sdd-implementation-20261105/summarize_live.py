from pathlib import Path
import json,struct
root=Path('artifacts/sdd-implementation-20261105')
image=next((root/'live-preview/com').rglob('*.png'))
tree=json.loads(image.with_suffix('.json').read_text(encoding='utf-8'))
screen=root/'live-preview/run-99d6ad282bb84b62afc4a791e35986ad/report.json'
result=json.loads(screen.read_text(encoding='utf-8'))
metadata={'cli_version':(root/'cli-version.txt').read_text(encoding='utf-8'),'discovery':{'command':"android preview list '.?:core:designsystem@debug'",'native_exit':0,'artifact':'cli-list.txt'},'render':{'command':"android preview render '.?:core:designsystem@debug' --fqn="+tree['methodFQN']+' --component-tree --output=artifacts/sdd-implementation-20261105/live-preview','native_exit':0,'artifact':'cli-render.txt','image':image.relative_to(root).as_posix(),'tree':image.with_suffix('.json').relative_to(root).as_posix()},'configuration':{k:tree[k] for k in ['previewId','methodFQN','width','height','densityDpi','fontScale','uiMode','deviceId']},'png_ihdr_dimensions':struct.unpack('>II',image.read_bytes()[16:24]),'layout_screen':{'command':'render_all_previews.ps1 -SkipRender -OutputDir artifacts/sdd-implementation-20261105/live-preview','native_exit':1,'report':screen.relative_to(root).as_posix(),'result':result['previews'][0]},'visual_inspection':{'status':'PASS','scope':'One produced image inspected: Save Profile and Cancel visible, no obvious cropping. No claim of correct theme, all variants, effective touch regions or runtime behavior.'},'schema_limit':'One observed CLI layout shape, not a complete published schema guarantee. Pixel interpretation is inferred from PNG/root dimensions; DPI is from metadata. Physical accessibility NOT_RUN.'}
(root/'live-preview-evidence.json').write_text(json.dumps(metadata,indent=2)+'\n',encoding='utf-8')
print('Layout:',result['previews'][0]['layout'],'eligible:',result['previews'][0]['eligible'],'violations:',result['previews'][0]['violations'])

from pathlib import Path
import hashlib, json, struct
root = Path(__file__).resolve().parents[4]
ref = root / 'docs/audits/math/reference'
sha = lambda b: hashlib.sha256(b).hexdigest().upper()
def create(name, data):
    with (ref / name).open('xb') as f:
        f.write(data)
f32 = lambda value: struct.unpack('!f', struct.pack('!f', value))[0]
p1 = f32(f32(.15) * 400)
p2 = f32(f32(.2) * 400)
distance = f32(p2 - p1)
spacing = f32(distance / 10)
screen = f32(spacing * 5)
assert screen < 10
supplement = dict(
    status='Pre-execution correction; original C998 planning immutable',
    distinction='Original Fraction difference represents ideal arithmetic over stored Float inputs, not the actual unchanged Float projection sequence. Float projection rounding is material at the strict10screen-pixel visibility boundary; no tolerance changes visibility policy.',
    source_stage_reference=dict(p1_local=p1,p2_local=p2,distance_local=distance,spacing_local=spacing,zoom5_screen_spacing=screen,expected='HIDDEN at zoom1 and zoom5'),
    exact_equality_fixture=dict(bitmap='1000x1000',canvas='400x400',p1=[.125,.25],p2=[.25,.25],reference_length=25,spacing_local=2,zoom5_screen_spacing=10,expected='HIDDEN zoom1; VISIBLE equality at zoom5'),
    native_safety='Only positive finite400x400 viewport and supportedzoom1..5. No zero-size Canvas or unsupportedviewport/zoom claims. NaN length currently100fallback, Inf length10floor, coincident points10floor; nonfinite reference starting modulo can suppress loops already. Per-case actual attribution only, no universal invalidRED claim.',
    unit_control='Binary-exact normalized span .125 gives50local px. Length6.25cm ->8local px per cm; corresponding represented inch length6.25/2.54 approximate ->20.32local px per inch, .001px tolerance. Exact ideal physical relation2.54*cmPeriod=inchPeriod; each selected unit differs.',
    unchanged='Original public signature/defaultzoom, colors/strokes/major pattern/coordinates/units/source ownership. No application change or tests executed.'
)
create('t15-preexecution-reference-supplement.json',(json.dumps(supplement,indent=2)+'\n').encode())
old=(ref/'t15-planning-review-packet.json').read_bytes()
packet=json.loads(old)
for p in packet['pinned_files']:
    assert sha((root/p['path']).read_bytes())==p['sha256']
pins=[dict(path='docs/audits/math/reference/'+n,sha256=sha((ref/n).read_bytes())) for n in ['t15-preexecution-reference-supplement.json','t15-freeze-planning-supplement.py','t15-planning-review-packet.json']]
create('t15-planning-supplement-review-packet.json',(json.dumps(dict(status='HIGH corrected planning pending; tests NOT_RUN',original_packet_sha=sha(old),original_pins_checked=len(packet['pinned_files']),pinned_files=pins),indent=2)+'\n').encode())
print(sha((ref/'t15-planning-supplement-review-packet.json').read_bytes()),supplement['source_stage_reference'])

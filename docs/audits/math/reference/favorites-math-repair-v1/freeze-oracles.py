import hashlib, json, pathlib
root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
tests = [
 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfilePublicationFixture.kt',
 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileDraftStabilityCoherenceTest.kt',
 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/ProfileAsyncPublicationTest.kt',
 'app/src/test/java/com/eli/ballisticspec/ui/favorites/BallisticAmmunitionTemperaturePresentationTest.kt']
packet = {
 'phase': 'Frozen before first native regression run; production untouched',
 'science': 'Input coherence/algebra only; empirical Miller accuracy UNVERIFIED',
 'stability': {'base': 2.5958573528, 'twist20': 0.6489643382, 'tolerance': 0.00001, 'length_ratio': 'l_old*(1+l_old^2)/(l_new*(1+l_new^2)), l=length/0.308', 'fixture': 'CAL_308_WIN,168gr,1.2in,10in,2800FPS'},
 'initialization': 'Early title/twist/advanced-zero edits survive actual profile first/settings firstOrNull while existing ID, unedited metadata and stored dirty baseline hydrate; reset/reentry supersedes old success/error fallback',
 'save': 'Authorized invocation snapshot A may persist/activate; newer draft, dirty, Sg and validation cannot be overwritten by A. A alone may clear own busy; B owns its busy after reentry. Cleanup consumes captured A URIs only.',
 'presentation': 'Manual FPS/mps velocity remains enabled with optional dormant table, unsupported controlled badge absent; disabled control and toggle/add/remove callbacks retained',
 'open': ['APP-02 cross-repository atomicity', 'B13 live powder/ambient/zero-temperature consumption', 'hardware/process-death'],
 'tests': []}
for path in tests:
 raw = (root / path).read_bytes()
 leaf = pathlib.Path(path).name + '.before-red.snapshot'
 with (out / leaf).open('xb') as handle: handle.write(raw)
 packet['tests'].append({'path': path, 'sha256': hashlib.sha256(raw).hexdigest(), 'snapshot': leaf})
data = (json.dumps(packet, indent=2) + '\n').encode()
with (out / 'frozen-oracles.json').open('xb') as handle: handle.write(data)
print('Frozen oracle packet SHA256 ' + hashlib.sha256(data).hexdigest())

import hashlib, json, pathlib

root = pathlib.Path.cwd()
out = pathlib.Path(__file__).parent
def pin(path):
    raw = (root / path).read_bytes()
    return {'path': path, 'sha256': hashlib.sha256(raw).hexdigest(), 'bytes': len(raw)}
def put(name, raw):
    with (out / name).open('xb') as handle:
        handle.write(raw)
tests = ['ProfileInitializationSaveEligibilityTest', 'ProfileImageCleanupLivenessTest']
prefix = 'feature/favorites/impl/src/test/java/com/eli/ballisticspec/ui/favorites/'
rows = []
for test in tests:
    path = prefix + test + '.kt'
    rows.append(pin(path))
    put(test + '.source.snapshot', (root / path).read_bytes())
production = 'feature/favorites/impl/src/main/java/com/eli/ballisticspec/ui/favorites/'
data = {
    'phase': 'FROZEN BEFORE FIRST NATIVE RUN; literal policy oracles, no production repair',
    'tests': rows,
    'unchanged_original_test_support': [pin(prefix + name + '.kt') for name in ['ProfilePublicationFixture', 'ProfileAsyncPublicationTest', 'ProfileDraftStabilityCoherenceTest', 'AddEditProfileViewModelTest']],
    'candidate_sources': [pin(production + name) for name in ['AddEditProfileViewModel.kt', 'ProfileFormOperationOwnership.kt', 'components/BallisticAmmunitionBallisticsSection.kt']],
    'policies': ['Reject pre-Init/pending Init/post-Reset Save, no writes/activation/cleanup/draft clear/success or autoqueue', 'Preserve early title/twist/zero and existing ID/untouched metadata after hydration and explicit Save', 'Second busy Save benign; no synchronous exception, coherent busy state', 'Old A cleanup preserves current selected or authorized B URI and unresolved B hydration conservatively', 'Already-started deletion call and completion are distinct cancellable repository proxies; no actual disk claim'],
    'report_and_discovery': [pin(out.relative_to(root).as_posix() + '/regression-report.md'), pin(out.relative_to(root).as_posix() + '/index.md'), pin('docs/audits/math/reference/index.md')],
}
put('frozen-oracles.json', (json.dumps(data, indent=2) + '\n').encode())
print(json.dumps({'tests': rows, 'oracles_sha256': hashlib.sha256((out / 'frozen-oracles.json').read_bytes()).hexdigest()}, indent=2))

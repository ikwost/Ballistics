"""Insert only the independently reviewed fixed sources blocks from archived originals."""
import hashlib
import json
import pathlib
import zipfile

root = pathlib.Path.cwd()
leaf = pathlib.Path(__file__).resolve().parent
identity = json.loads((leaf / 'original-identity.json').read_bytes())
manifest_path = leaf / 'metadata-view-manifest.json'
assert not manifest_path.exists(), 'Do not regenerate a frozen view manifest'
def pin(path):
    data = path.read_bytes()
    return dict(path=path.relative_to(root).as_posix(), bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest().upper())

blocks = {
    'capture-recovery-protocol.md': b'sources:\n  - resource: capture_recovery.py\n  - resource: native-attempt1-prelaunch.json\n',
    'report.md': b'sources:\n  - resource: protocol.md\n  - resource: preexecution-pins.json\n  - resource: native-attempt1-native.xml\n  - resource: native-attempt2-execution.json\n',
}
views = []
with zipfile.ZipFile(leaf / 'original-documents.zip') as archive:
    assert sorted(archive.namelist()) == sorted(x['path'] for x in identity['originals'])
    for original in identity['originals']:
        path = root / original['path']
        assert pin(path) == original, 'Original changed after baseline'
        raw = archive.read(original['path'])
        assert raw == path.read_bytes()
        marker = b'status: draft\n---\n'
        assert raw.count(marker) == 1
        offset = raw.index(marker)
        assert raw.startswith(b'---\n') and raw.index(b'\n---\n', 4) == offset + len(b'status: draft')
        path.write_bytes(raw[:offset] + blocks[path.name] + raw[offset:])
        views.append(dict(original=original, entry=original['path'], offset=offset, current=pin(path)))
manifest = dict(schemaVersion=1, transform='insert fixed sources block into original first frontmatter',
    provenance='Parent implementation of independent /root/archive_review plan; exact originals retained, no native rerun',
    sourceContainer=identity['sourceContainer'], sourceSidecar=identity['sourceSidecar'],
    archive=identity['archive'], views=views)
manifest_path.write_text(json.dumps(manifest, indent=2) + '\n', encoding='utf-8')
registry = root / 'scripts/agent/documentation.psd1'
data = registry.read_bytes()
assert b'GaussianMetadataViews' not in data
newline = b'\r\n' if data.startswith(b'@{\r\n') else b'\n'
line = ("    GaussianMetadataViews = @(@{ Manifest = '" + manifest_path.relative_to(root).as_posix()
        + "'; Sha256 = '" + pin(manifest_path)['sha256'] + "' })").encode('utf-8')
position = data.index(newline) + len(newline)
registry.write_bytes(data[:position] + line + newline + data[position:])
print(json.dumps(dict(manifest=pin(manifest_path), views=views)))

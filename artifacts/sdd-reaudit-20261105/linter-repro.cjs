const fs = require('node:fs');
const vm = require('node:vm');
const crypto = require('node:crypto');
const path = 'docs/interactive-guide.html';
const bytes = fs.readFileSync(path);
const html = bytes.toString('utf8');
const observedHash = crypto.createHash('sha256').update(bytes).digest('hex');
const recordedHash = JSON.parse(fs.readFileSync(
  'artifacts/sdd-reaudit-20261105/linter-results.json', 'utf8')).sha256;
if (observedHash !== recordedHash) {
  throw new Error('Source differs from the preserved audit; create a separate new-run record.');
}
const start = html.indexOf('    function runLiveLinter() {');
const end = html.indexOf('    // --- Modal Logic ---', start);
if (start < 0 || end < 0) throw new Error('Linter extraction anchors missing');
const cases = [
  ['nonexistent-resource', 'Reference', './THIS_SOURCE_DOES_NOT_EXIST.kt'],
  ['valid-project-type', 'Requirements Register', '../AGENTS.md'],
];
const results = [];
for (const [name, type, resource] of cases) {
  const elements = {
    linterInput: { value: ['---', `type: ${type}`, 'title: Probe',
      'description: A valid probe.', 'tags: [probe]', 'sources:',
      `  - resource: ${resource}`, 'status: stable', '---'].join('\n') },
    linterOutput: { innerHTML: '' },
  };
  vm.runInNewContext(html.slice(start, end) + '\nrunLiveLinter();', {
    document: { getElementById: id => elements[id] },
  });
  const output = elements.linterOutput.innerHTML;
  results.push({ case: name, fullGateClaim: output.includes('Gate Passed cleanly'),
    invalidType: output.includes('Missing or invalid'),
    groundedClaim: output.includes("Grounded 'sources:' entry confirmed") });
}
const evidence = { source: path, sha256: observedHash,
  sourceMatchesRecordedAudit: true, results };
process.stdout.write(JSON.stringify(evidence) + '\n');

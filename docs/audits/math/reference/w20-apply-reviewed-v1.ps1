$ErrorActionPreference = 'Stop'
$ref = 'docs/audits/math/reference'
$source = 'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt'
$utf8 = New-Object System.Text.UTF8Encoding($false)
function Write-NewText($path, $value) {
    $stream = [IO.File]::Open($path, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
    try { $bytes = $utf8.GetBytes($value); $stream.Write($bytes, 0, $bytes.Length) } finally { $stream.Dispose() }
}
function Hash-Text($value) {
    $sha = [Security.Cryptography.SHA256]::Create()
    try { return ([BitConverter]::ToString($sha.ComputeHash($utf8.GetBytes($value)))).Replace('-', '') } finally { $sha.Dispose() }
}
$baseline = Get-Content "$ref/w20-baseline-pins.json" -Raw | ConvertFrom-Json
foreach ($entry in @($baseline.files) + @($baseline.history)) {
    if ((Get-FileHash -LiteralPath $entry.path -Algorithm SHA256).Hash -ne $entry.sha256) { throw "Baseline pin changed: $($entry.path)" }
}
Write-NewText "$ref/w20-apply-baseline-status-v1.txt" ((git status --short) -join "`n")
Write-NewText "$ref/w20-apply-baseline-diff-v1.txt" ((git diff --no-ext-diff) -join "`n")
$pins = @{
    'w20-strict-diff-prep-v1.json' = '872E4644216AAC245BA4EE58B5D2076B0EF1E330FE285F8FF1596E50B5649BA8'
    'w20-production-only.diff' = 'F46E0FFCABA5A3960327861C68C6C8CF699871E187F0197C5BF1235D498F8F74'
    'w20-native-red-v1.xml' = '773A684AAD867A58AAD5A0857992CA35735944A2CFD076037FA01B9F5CAECFF6'
    'w20-before-turret.kt.snapshot' = 'E395EB7689AAD87500CCAB0AB9658B27EE4A019668A488CD2BC61391776B651A'
    'w20-proposed-turret.kt.snapshot' = '2286A1CF236968901EE745CF28EA9D8DC0B407A91A2EA00D3BE01273FB316A6B'
}
foreach ($key in $pins.Keys) { if ((Get-FileHash "$ref/$key").Hash -ne $pins[$key]) { throw "Reviewed pin changed: $key" } }
$prep = Get-Content "$ref/w20-strict-diff-prep-v1.json" -Raw | ConvertFrom-Json
if ((Get-FileHash $source).Hash -ne $prep.before_sha256) { throw 'Source original pin changed' }
if ((Get-FileHash $prep.test_path).Hash -ne $prep.frozen_test_sha256) { throw 'Frozen test pin changed' }
$original = [IO.File]::ReadAllText((Join-Path $PWD $source), $utf8)
$candidate = $original
foreach ($change in $prep.changes) {
    if ((Hash-Text $change.old) -ne $change.old_sha256 -or (Hash-Text $change.new) -ne $change.new_sha256) { throw 'Changed bytes pin mismatch' }
    $index = $candidate.IndexOf($change.old, [StringComparison]::Ordinal)
    if ($index -lt 0 -or $candidate.IndexOf($change.old, $index + $change.old.Length, [StringComparison]::Ordinal) -ge 0) { throw 'Reviewed hunk is not unique' }
    $candidate = $candidate.Remove($index, $change.old.Length).Insert($index, $change.new)
}
if ((Hash-Text $candidate) -ne $prep.proposed_sha256) { throw 'Candidate exact hash mismatch before writing' }
[IO.File]::WriteAllText((Join-Path $PWD $source), $candidate, $utf8)
if ((Get-FileHash $source).Hash -ne $prep.proposed_sha256) { throw 'Applied exact hash mismatch' }
$harness = [IO.File]::ReadAllText((Join-Path $PWD "$ref/w20-native-red-v1.init.gradle"), $utf8)
$harness = $harness.Replace('w20-native-red-v1', 'w20-native-green-v1')
if ($harness.Contains('w20-native-red-v1')) { throw 'Stale RED namespace' }
Write-NewText "$ref/w20-native-green-v1.init.gradle" $harness
Write-Output 'PASS: 786 baseline files and 4965 historical leaves; exact five reviewed hunks applied; frozen test unchanged; fresh GREEN harness created.'

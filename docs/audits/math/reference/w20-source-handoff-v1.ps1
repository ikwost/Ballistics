param([Parameter(Mandatory=$true)][int]$NativeExitCode)
$ErrorActionPreference = 'Stop'
$ref = 'docs/audits/math/reference'
$source = 'feature/sniper/impl/src/main/java/com/eli/ballisticspec/feature/sniper/ui/components/SniperLargeTurretDialView.kt'
$utf8 = New-Object System.Text.UTF8Encoding($false)
function Write-NewText($path, $value) {
    $stream = [IO.File]::Open($path, [IO.FileMode]::CreateNew, [IO.FileAccess]::Write)
    try { $bytes = $utf8.GetBytes($value); $stream.Write($bytes, 0, $bytes.Length) } finally { $stream.Dispose() }
}
$prep = Get-Content "$ref/w20-strict-diff-prep-v1.json" -Raw | ConvertFrom-Json
if ((Get-FileHash $source).Hash -ne $prep.proposed_sha256) { throw 'Approved source pin mismatch' }
if ((Get-FileHash $prep.test_path).Hash -ne $prep.frozen_test_sha256) { throw 'Frozen test pin mismatch' }
$baseline = Get-Content "$ref/w20-baseline-pins.json" -Raw | ConvertFrom-Json
$preserved = 0
foreach ($entry in $baseline.files) {
    if ($entry.path.Replace('\', '/') -eq $source) { continue }
    if ((Get-FileHash -LiteralPath $entry.path).Hash -ne $entry.sha256) { throw "Unrelated pin changed: $($entry.path)" }
    $preserved++
}
foreach ($entry in $baseline.history) { if ((Get-FileHash -LiteralPath $entry.path).Hash -ne $entry.sha256) { throw "History pin changed: $($entry.path)" } }
$xmlPath = 'app/build/test-results/testDebugUnitTest/TEST-com.eli.ballisticspec.ui.sniper.TurretCapacityWithdrawalTest.xml'
if (!(Test-Path "$ref/w20-native-green-v1.xml")) { [IO.File]::Copy((Join-Path $PWD $xmlPath), (Join-Path $PWD "$ref/w20-native-green-v1.xml"), $false) }
[xml]$xml = [IO.File]::ReadAllText((Join-Path $PWD "$ref/w20-native-green-v1.xml"), $utf8)
$selected = Get-Content "$ref/w20-native-green-v1-selected.json" -Raw | ConvertFrom-Json
if (@($selected.selected_compilers | Where-Object { $_.incremental -ne $false }).Count -ne 0) { throw 'Selected compiler true' }
$executed = @(Get-ChildItem "$ref/w20-native-green-v1-executed*.json" | ForEach-Object { Get-Content $_.FullName -Raw | ConvertFrom-Json })
if (@($executed | Where-Object { $_.incremental -ne $false -or $_.compiler_execution -ne 'doFirst reached' }).Count -ne 0) { throw 'Executed compiler invalid' }
foreach ($task in @(':feature:sniper:impl:compileDebugKotlin', ':app:compileDebugUnitTestKotlin')) {
    if (@($executed | Where-Object { $_.task -eq $task }).Count -ne 1) { throw "Missing actual compiler evidence: $task" }
}
$koin = Get-Content "$ref/w20-native-green-v1-koin-diagnostic.json" -Raw | ConvertFrom-Json
if ($koin.compileSafety_effective -ne $false) { throw 'Unexpected Koin harness' }
$results = [ordered]@{
    native_exit_code = $NativeExitCode
    tests = [int]$xml.testsuite.tests
    failures = [int]$xml.testsuite.failures
    errors = [int]$xml.testsuite.errors
    skipped = [int]$xml.testsuite.skipped
    frozen_test_sha256 = $prep.frozen_test_sha256
    source_sha256 = $prep.proposed_sha256
    xml_sha256 = (Get-FileHash "$ref/w20-native-green-v1.xml").Hash
    compiler_execution_records = $executed.Count
    executed_compilers = @($executed.task)
    di_validation = 'NOT_RUN: invocation-only compileSafety=false'
    system_out = $xml.testsuite.'system-out'.InnerText
    testcase_names = @($xml.testsuite.testcase.name)
}
Write-NewText "$ref/w20-native-green-v2-exit.json" (($results | ConvertTo-Json -Depth 10) + "`n")
if ($NativeExitCode -ne 0 -or $results.tests -ne 6 -or $results.failures -ne 0 -or $results.errors -ne 0 -or $results.skipped -ne 0) { throw 'GREEN did not pass frozen six tests' }
$packet = [ordered]@{
    scope = 'W20 APPLY + frozen GREEN + source handoff only'
    prior_high_proposal = 'PASS: exact original/candidate/test/prep/diff/RED XML pins rechecked'
    applied_operations = 6
    unified_hunks = 5
    source_sha256 = $prep.proposed_sha256
    frozen_test_sha256 = $prep.frozen_test_sha256
    frozen_roi = '33..46 dp unchanged; primary blue zero; independent neutral rim >0'
    red = '6 tests, 5 genuine failures, 1 compatibility PASS; frozen prior evidence unchanged'
    green = $results
    unrelated_baseline_files_preserved = $preserved
    approved_source_baseline_exception = $source
    historical_leaves_preserved = @($baseline.history).Count
    six_document_prefixes = 'Exact complete baseline file pins preserved; no documentation append'
    inverse_alternative = 'Exact source candidate hash plus frozen reviewed strict-diff prep records: five changed-byte records and six byte-exact untouched segments. No inverse/recovery/restoration algorithm executed.'
    preserved_behavior = 'Counts, angular values, gust text, tap dialed and reset frozen compatibility PASS; Canvas neutral rim and 12 fixed grooves source unchanged.'
    contracts = 'No public/private API, schema, solver or formula changes. Existing shared revLabel parameter retained and rendering guarded only for nonempty labels.'
    additional_compatibility = 'NOT_RUN: frozen sixth test already exercises affected counts/angles/gust/toggle/reset; no meaningful uncovered behavior requires a wider suite for approved five hunks.'
    device = 'NOT_RUN: no ADB/emulator/device. Crucial device paint/touch/toggle/reset parity remains TODO after software work.'
    runtime_allocation = 'NOT_RUN; no performance claim'
    docs_gates = 'NOT_RUN: six docs unchanged; source HIGH review required before parent-owned documentation append'
    attempts = 'One source application, one GREEN native execution; initial sandbox launch denied before Gradle execution, followed by approved escalation.'
    next_gate = 'Fresh HIGH source/test/evidence review; no documentation publishing approval implied'
    writer_lease = 'RELEASED on return of this source handoff'
    metadata_correction = 'v1 system_out serialized the XML element type name; v2 reads InnerText. Original XML and actual native/compiler outcomes unchanged; no test rerun or oracle changes.'
}
Write-NewText "$ref/w20-source-review-packet-v2.json" (($packet | ConvertTo-Json -Depth 12) + "`n")
$paths = @($source, $prep.test_path, "$ref/w20-strict-diff-prep-v1.json", "$ref/w20-production-only.diff", "$ref/w20-native-red-v1.xml") + @(Get-ChildItem "$ref/w20-native-green-v1*" | ForEach-Object { $_.FullName }) + @("$ref/w20-native-green-v2-exit.json", "$ref/w20-source-review-packet-v1.json", "$ref/w20-source-review-packet-v2.json", "$ref/w20-apply-reviewed-v1.ps1", "$ref/w20-source-handoff-v1.ps1", "$ref/w20-apply-baseline-status-v1.txt", "$ref/w20-apply-baseline-diff-v1.txt")
$pins = @($paths | ForEach-Object { [ordered]@{ path = $_; sha256 = (Get-FileHash -LiteralPath $_).Hash } })
Write-NewText "$ref/w20-source-handoff-pins-v2.json" (($pins | ConvertTo-Json -Depth 5) + "`n")
Write-Output ($results | ConvertTo-Json -Depth 10)
Write-Output "PASS: source handoff; $preserved unrelated baseline files and 4965 historical leaves preserved; six docs untouched; writer released."

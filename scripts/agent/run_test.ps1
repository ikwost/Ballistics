param(
    [Parameter(Mandatory=$false)]
    [string]$Module,
    [Parameter(Mandatory=$true, Position=0)]
    [Alias("Class")]
    [string]$TestClass
)

if (-not $Module) {
    $matchedFile = Get-ChildItem -Path . -Recurse -Filter "$TestClass.kt" -Exclude "build", ".gradle" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($matchedFile) {
        $relPath = $matchedFile.FullName.Substring($PWD.Path.Length + 1).Replace("\", "/")
        if ($relPath -match "^([^/]+/[^/]+)/src/test/") {
            $Module = ":" + $matches[1].Replace("/", ":")
        } elseif ($relPath -match "^([^/]+)/src/test/") {
            $Module = ":" + $matches[1]
        }
    }
}

if (-not $Module) {
    Write-Host "Error: Could not auto-detect module for test class '$TestClass'. Please specify -Module."
    exit 1
}

$task = if ($Module.StartsWith(":")) { "${Module}:testDebugUnitTest" } else { ":${Module}:testDebugUnitTest" }
$output = .\gradlew.bat $task --tests "$TestClass" -q 2>&1
if ($LASTEXITCODE -eq 0) {
    Write-Host "PASS: $TestClass ($Module)"
} else {
    Write-Host "FAIL: $TestClass ($Module)"
    $output | Select-Object -First 30
    exit 1
}

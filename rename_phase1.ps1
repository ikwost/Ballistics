Write-Host "Starting Refactor..."

# 1. String replacements in files
$extensions = @("*.kt", "*.kts", "*.xml", "*.md", "*.txt", "*.yaml", "*.yml", "*.properties")
$files = Get-ChildItem -Path . -Include $extensions -Recurse -File | Where-Object { 
    $_.FullName -notmatch "\\build\\" -and 
    $_.FullName -notmatch "\\\.gradle\\" -and 
    $_.FullName -notmatch "\\\.git\\" 
}

foreach ($file in $files) {
    $content = Get-Content $file.FullName -Raw
    $modified = $false
    
    if ($content -match "com\.eli\.testai") {
        $content = $content -replace "com\.eli\.testai", "com.eli.ballisticspec"
        $modified = $true
    }
    
    if ($file.Name -eq "settings.gradle.kts" -and $content -match "TestAi") {
        $content = $content -replace 'rootProject.name = "TestAi"', 'rootProject.name = "BallisticSpec"'
        $modified = $true
    }
    
    if ($file.Name -eq "strings.xml" -and $content -match "TestAi") {
        $content = $content -replace ">TestAi<", ">BallisticSpec<"
        $modified = $true
    }
    
    if ($modified) {
        $utf8NoBom = New-Object System.Text.UTF8Encoding($false)
        [System.IO.File]::WriteAllText($file.FullName, $content, $utf8NoBom)
        
        # enforce LF
        $bytes = [System.IO.File]::ReadAllBytes($file.FullName)
        $newBytes = [System.Collections.Generic.List[byte]]::new()
        foreach ($b in $bytes) { if ($b -ne 13) { $newBytes.Add($b) } }
        [System.IO.File]::WriteAllBytes($file.FullName, $newBytes.ToArray())
    }
}
Write-Host "Replaced strings in files."

# 2. Rename directories
$dirs = Get-ChildItem -Path . -Directory -Recurse | Where-Object { 
    $_.Name -eq "testai" -and 
    $_.Parent.Name -eq "eli" -and 
    $_.Parent.Parent.Name -eq "com" -and
    $_.FullName -notmatch "\\build\\" -and
    $_.FullName -notmatch "\\\.git\\"
} | Sort-Object -Property @{Expression={$_.FullName.Length}; Descending=$true}

foreach ($dir in $dirs) {
    Rename-Item -Path $dir.FullName -NewName "ballisticspec" -Force
    Write-Host "Renamed directory: $($dir.FullName)"
}

Write-Host "Refactor complete."
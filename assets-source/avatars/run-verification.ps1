$ErrorActionPreference = 'Stop'
$projectRoot = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
$testDirectory = 'C:/Users/Said/Desktop/Naruto_Avatar_Verification_20261020'
$verificationLog = 'C:/Users/Said/Desktop/Naruto_Avatar_Backup_20261020/final-tests.log'
if (Get-CimInstance Win32_Process | Where-Object { $_.Name -match '^java(w)?\.exe$' -and $_.CommandLine -like '*forgeclientuserdev*' }) {
    throw 'A development client is using build outputs. Close it before verification.'
}
Push-Location $projectRoot
try {
    & node assets-source/avatars/validate-assets.cjs
    if ($LASTEXITCODE -ne 0) { throw 'Avatar asset validation failed' }
    & node assets-source/avatars/validate-art.cjs
    if ($LASTEXITCODE -ne 0) { throw 'Avatar art contract validation failed' }
    & ./gradlew.bat --offline "-PlandTestDir=$testDirectory" runGameTestServer --console=plain *> $verificationLog
    $gradleExit = $LASTEXITCODE
    $result = Get-Content -LiteralPath $verificationLog -Raw
    $count = [regex]::Match($result, 'All (\d+) required tests passed')
    if ($gradleExit -ne 0 -or !$count.Success -or [int]$count.Groups[1].Value -lt 67 -or $result -match 'Failed to complete lifecycle|failed!') {
        Get-Content -LiteralPath $verificationLog -Tail 28
        throw 'GameTest discovery/execution failed; a successful Gradle exit alone is insufficient'
    }
    Write-Output "PASS: $($count.Groups[1].Value) required GameTests. Log: $verificationLog"
    & ./gradlew.bat --offline build --console=plain
    if ($LASTEXITCODE -ne 0) { throw 'Build failed' }
} finally { Pop-Location }

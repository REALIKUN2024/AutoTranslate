param(
    [ValidateSet('core', 'forge', 'legacy', 'modern26')]
    [string[]]$Targets = @('core', 'forge', 'legacy', 'modern26')
)

$ErrorActionPreference = 'Stop'
$root = Split-Path -Parent $MyInvocation.MyCommand.Path

function Invoke-BuildStep {
    param(
        [string]$Name,
        [string]$GradleBatch,
        [string[]]$GradleArguments
    )

    Write-Host "=== $Name ===" -ForegroundColor Cyan
    # Gradle/JDK write warnings to stderr. Windows PowerShell 5 turns those into
    # non-terminating error records, which must not abort a successful build.
    $previousPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    & $GradleBatch @GradleArguments 2>&1 | ForEach-Object { Write-Host $_ }
    $exitCode = $LASTEXITCODE
    $ErrorActionPreference = $previousPreference
    if ($exitCode -ne 0) {
        throw "$Name failed with exit code $exitCode"
    }
}

if ($Targets -contains 'core') {
    Invoke-BuildStep 'Core unit tests' (Join-Path $root 'gradlew.bat') @('-p', (Join-Path $root 'core'), 'test', '--console=plain')
}

if ($Targets -contains 'forge') {
    Invoke-BuildStep 'Forge 1.20.1 (active full adapter)' (Join-Path $root 'gradlew.bat') @('-p', $root, 'build', '--console=plain')
}

if ($Targets -contains 'legacy') {
    Invoke-BuildStep 'Legacy Fabric/NeoForge matrix (1.20.x, 1.21.x)' (Join-Path $root 'legacy\gradlew.bat') @('-p', (Join-Path $root 'legacy'), 'buildAll', '--console=plain')
}

if ($Targets -contains 'modern26') {
    Invoke-BuildStep 'Modern 26.x Fabric/NeoForge matrix' (Join-Path $root 'modern26\gradlew.bat') @('-p', (Join-Path $root 'modern26'), 'buildAll', '--console=plain')
}

& (Join-Path $root 'gradle/collect-jars.ps1') -Targets $Targets
Write-Host 'All selected builds succeeded.' -ForegroundColor Green

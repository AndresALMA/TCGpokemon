# Run only the given backend test classes instead of the full ~611-test suite.
# Usage:
#   .\scripts\run-scoped-tests.ps1 EffectsG10Test,EffectsG11Test
#   .\scripts\run-scoped-tests.ps1 EffectsG10Test -BeDir "C:\path\to\worktree\BE"
#
# Skips JaCoCo instrumentation (-Djacoco.skip=true) since coverage isn't needed
# for an edit-compile-test loop, only for the batch's final aggregate run.

param(
    [Parameter(Mandatory = $true)]
    [string]$Tests,

    [string]$BeDir = (Join-Path $PSScriptRoot "..\BE"),

    [string]$JavaHome = "C:\Program Files\Java\jdk-21.0.11"
)

$env:JAVA_HOME = $JavaHome
Set-Location $BeDir

Write-Host "Running scoped tests: $Tests" -ForegroundColor Cyan
.\mvnw.cmd test "-Dtest=$Tests" "-Djacoco.skip=true" 2>&1 |
    Select-String -Pattern "BUILD|Tests run|FAIL|ERROR" |
    Select-Object -Last 60

$ErrorActionPreference = "Stop"

$root = Split-Path -Parent $PSScriptRoot
$pidFile = Join-Path $root "logs\local-services.pids"

if (-not (Test-Path $pidFile)) {
    Write-Host "No PID file found: $pidFile"
    exit 0
}

Get-Content $pidFile | ForEach-Object {
    $parts = $_ -split "=", 2
    if ($parts.Count -ne 2) {
        return
    }

    $name = $parts[0]
    $pidValue = [int]$parts[1]
    $process = Get-Process -Id $pidValue -ErrorAction SilentlyContinue
    if ($null -eq $process) {
        Write-Host "$name already stopped"
        return
    }

    Stop-Process -Id $pidValue -Force
    Write-Host "$name stopped"
}

Remove-Item $pidFile -Force

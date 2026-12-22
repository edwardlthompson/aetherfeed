# AetherFeed ADB Pairing Script
# Reads lan-hub-pairing.json and launches Android app with pairing URI

param(
    [switch]$Reverse
)

$ErrorActionPreference = "Stop"

# Read pairing file
$appDataDir = "$env:APPDATA\org.aetherfeed.app"
$pairingFile = Join-Path $appDataDir "lan-hub-pairing.json"

if (-not (Test-Path $pairingFile)) {
    Write-Host "Error: LAN hub pairing file not found. Start the LAN Hub first." -ForegroundColor Red
    exit 1
}

try {
    $pairing = Get-Content $pairingFile -Raw | ConvertFrom-Json
    
    if (-not $pairing.hubUrl -or -not $pairing.passphrase) {
        Write-Host "Error: Invalid pairing file format." -ForegroundColor Red
        exit 1
    }

    # Find connected ADB devices
    $devices = adb devices | Select-String "device" | ForEach-Object {
        $_.ToString().Split(" ")[0]
    }

    if ($devices.Count -eq 0) {
        Write-Host "Error: No Android devices connected via ADB." -ForegroundColor Red
        exit 1
    }

    # Use first device or prompt for selection
    $deviceId = $devices[0]
    if ($devices.Count -gt 1) {
        Write-Host "Connected devices:" -ForegroundColor Yellow
        for ($i = 0; $i -lt $devices.Count; $i++) {
            Write-Host "  [$i] $($devices[$i])"
        }
        $choice = Read-Host "Select device (press Enter for first)"
        if ([int]::TryParse($choice, [ref]$null)) {
            $deviceId = $devices[$choice]
        }
    }

    # Setup reverse tunnel if requested
    if ($Reverse) {
        Write-Host "Setting up ADB reverse tunnel on $deviceId..." -ForegroundColor Cyan
        adb -s $deviceId reverse --remove tcp:8797 2>$null
        $result = adb -s $deviceId reverse tcp:8797 tcp:8797
        if ($LASTEXITCODE -ne 0) {
            Write-Host "Warning: Failed to setup reverse tunnel. Using loopback URL." -ForegroundColor Yellow
            $hubUrl = "http://127.0.0.1:8797"
        } else {
            $hubUrl = "http://127.0.0.1:8797"
        }
    } else {
        $hubUrl = $pairing.hubUrl
    }

    # Build pairing URI (never print full URI with passphrase)
    $encodedHub = [Uri]::EscapeDataString($hubUrl)
    $encodedPass = [Uri]::EscapeDataString($pairing.passphrase)
    $uri = "aetherfeed://pair?hub=$encodedHub&pass=$encodedPass"

    # Launch Android app with pairing URI
    Write-Host "Launching AetherFeed on device $deviceId..." -ForegroundColor Green
    adb -s $deviceId shell am start -a android.intent.action.VIEW -d $uri org.aetherfeed.app

    if ($LASTEXITCODE -eq 0) {
        Write-Host "Success! Open AetherFeed on your Android device to complete pairing." -ForegroundColor Green
    } else {
        Write-Host "Error: Failed to launch app on device." -ForegroundColor Red
        exit 1
    }

} catch {
    Write-Host "Error: $_" -ForegroundColor Red
    exit 1
}

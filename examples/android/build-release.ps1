# Load signing credentials silently
$path = Join-Path $env:USERPROFILE '.android\aetherfeed-upload.env'
if (Test-Path $path) {
    Get-Content $path | ForEach-Object {
        if ($_ -match '^\s*([^#=][^=]+)\s*=\s*(.+)\s*$') {
            $name = $matches[1].Trim()
            $value = $matches[2].Trim().Replace('"', '')
            [Environment]::SetEnvironmentVariable($name, $value, 'Process')
        }
    }
}

# Build the signed release APK
& .\gradlew.bat :app:assembleRelease --no-daemon

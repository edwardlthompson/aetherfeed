$ErrorActionPreference = 'Stop'
[Console]::OutputEncoding = New-Object System.Text.UTF8Encoding($false)
Add-Type -AssemblyName PresentationCore
Add-Type -AssemblyName WindowsBase
function Send([string]$line) {
    [Console]::Out.WriteLine($line)
    [Console]::Out.Flush()
}
function OneLine([string]$text) {
    return ($text -replace '[\r\n]+', ' ').Trim()
}
$script:volume = 1.0
$envVolume = 0
if ($env:AETHERFEED_AUDIO_VOLUME -and [int]::TryParse($env:AETHERFEED_AUDIO_VOLUME, [ref]$envVolume)) {
    $script:volume = [Math]::Max(0, [Math]::Min(100, $envVolume)) / 100.0
}
$script:player = $null
$script:isOpen = $false
$script:announcedOpen = $false
$script:wantPlay = $false
$script:ended = $false
$script:openedAt = [DateTime]::UtcNow
$script:lastState = [DateTime]::MinValue
$script:dispatcher = [System.Windows.Threading.Dispatcher]::CurrentDispatcher

function ClosePlayer {
    if ($script:player -ne $null) {
        try { $script:player.Close() } catch { }
    }
    $script:player = $null
    $script:isOpen = $false
    $script:announcedOpen = $false
    $script:wantPlay = $false
    $script:ended = $false
}

function OpenMedia([string]$url) {
    ClosePlayer
    $p = New-Object System.Windows.Media.MediaPlayer
    $p.Volume = $script:volume
    $p.add_MediaFailed({ param($s, $e) Send ('failed ' + (OneLine ([string]$e.ErrorException.Message))); ClosePlayer })
    $p.add_MediaEnded({ param($s, $e) $script:ended = $true; Send 'ended'; $script:wantPlay = $false })
    $script:player = $p
    $script:isOpen = $true
    $script:openedAt = [DateTime]::UtcNow
    try { $p.Open([Uri]$url) } catch { Send ('failed ' + (OneLine $_.Exception.Message)); ClosePlayer }
}

function Tick {
    $p = $script:player
    if ($p -eq $null) { return }
    $hasDuration = $p.NaturalDuration.HasTimeSpan
    if (-not $script:announcedOpen) {
        if ($hasDuration) {
            $script:announcedOpen = $true
            Send ('opened ' + [int]$p.NaturalDuration.TimeSpan.TotalMilliseconds)
            if ($script:wantPlay) { $p.Play() }
        } elseif (([DateTime]::UtcNow - $script:openedAt).TotalSeconds -gt 25) {
            Send 'failed timeout while opening'
            ClosePlayer
            return
        }
    }
    if ($script:announcedOpen -and (([DateTime]::UtcNow - $script:lastState).TotalMilliseconds -ge 500)) {
        $script:lastState = [DateTime]::UtcNow
        $dur = if ($hasDuration) { [int]$p.NaturalDuration.TimeSpan.TotalMilliseconds } else { -1 }
        $playing = if ($script:wantPlay -and -not $script:ended) { 1 } else { 0 }
        Send ('state ' + [int]$p.Position.TotalMilliseconds + ' ' + $dur + ' ' + $playing + ' ' + [int]($p.BufferingProgress * 100))
    }
}

function Handle([string]$line) {
    $parts = $line.Trim().Split(' ', 2)
    $cmd = $parts[0].ToLowerInvariant()
    $arg = if ($parts.Length -gt 1) { $parts[1].Trim() } else { '' }
    switch ($cmd) {
        'open' { OpenMedia $arg; $script:wantPlay = $false }
        'play' {
            $script:wantPlay = $true; $script:ended = $false
            if ($script:player -ne $null -and $script:announcedOpen) { $script:player.Play() }
        }
        'pause' {
            $script:wantPlay = $false
            if ($script:player -ne $null) { $script:player.Pause() }
        }
        'seek' {
            $ms = 0.0
            if ($script:player -ne $null -and [double]::TryParse($arg, [ref]$ms)) {
                $script:ended = $false
                $script:player.Position = [TimeSpan]::FromMilliseconds($ms)
            }
        }
        'volume' {
            $v = 0
            if ([int]::TryParse($arg, [ref]$v)) {
                $script:volume = [Math]::Max(0, [Math]::Min(100, $v)) / 100.0
                if ($script:player -ne $null) { $script:player.Volume = $script:volume }
            }
        }
        'quit' { ClosePlayer; exit 0 }
    }
}

Send 'ready'
$stdin = [Console]::OpenStandardInput()
$buffer = New-Object 'byte[]' 4096
$chars = New-Object 'char[]' 4096
$decoder = (New-Object System.Text.UTF8Encoding($false)).GetDecoder()
$pending = New-Object System.Text.StringBuilder
$readTask = $stdin.ReadAsync($buffer, 0, $buffer.Length)
while ($true) {
    if ($readTask.IsCompleted) {
        $count = $readTask.Result
        if ($count -le 0) { ClosePlayer; exit 0 }
        $decoded = $decoder.GetChars($buffer, 0, $count, $chars, 0)
        [void]$pending.Append($chars, 0, $decoded)
        $readTask = $stdin.ReadAsync($buffer, 0, $buffer.Length)
        $text = $pending.ToString()
        $newline = $text.IndexOf("`n")
        while ($newline -ge 0) {
            $line = $text.Substring(0, $newline).TrimEnd("`r")
            $text = $text.Substring($newline + 1)
            try { Handle $line } catch { Send ('failed ' + (OneLine $_.Exception.Message)) }
            $newline = $text.IndexOf("`n")
        }
        [void]$pending.Clear()
        [void]$pending.Append($text)
    }
    try { Tick } catch { Send ('failed ' + (OneLine $_.Exception.Message)); ClosePlayer }
    $script:dispatcher.Invoke([Action]{}, [System.Windows.Threading.DispatcherPriority]::Background)
    Start-Sleep -Milliseconds 60
}

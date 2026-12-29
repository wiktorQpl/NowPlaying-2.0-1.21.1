# Reads Windows "System Media Transport Controls" and prints one line per update.
# Commands arrive on stdin. The script exits when stdin closes (the game quit).
$ErrorActionPreference = 'Stop'

function B64([string]$s) { [Convert]::ToBase64String([Text.Encoding]::UTF8.GetBytes($s)) }

try {
    Add-Type -AssemblyName System.Runtime.WindowsRuntime
    $Manager = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionManager, Windows.Media.Control, ContentType = WindowsRuntime]
    $Props = [Windows.Media.Control.GlobalSystemMediaTransportControlsSessionMediaProperties, Windows.Media.Control, ContentType = WindowsRuntime]
    $ArtStream = [Windows.Storage.Streams.IRandomAccessStreamWithContentType, Windows.Storage.Streams, ContentType = WindowsRuntime]
    $InStream = [Windows.Storage.Streams.IInputStream, Windows.Storage.Streams, ContentType = WindowsRuntime]

    $asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object {
        $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and
        $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]
    $asStream = [System.IO.WindowsRuntimeStreamExtensions].GetMethod('AsStreamForRead', [type[]]@($InStream))

    function Await($op, $type) {
        $task = $asTask.MakeGenericMethod($type).Invoke($null, @($op))
        if (-not $task.Wait(3000)) { throw 'Windows media request timed out' }
        $task.Result
    }

    $mgr = Await ($Manager::RequestAsync()) $Manager
} catch {
    [Console]::Out.WriteLine("ERROR`t" + (B64 "Windows media controls unavailable: $($_.Exception.Message)"))
    exit 1
}

$stdin = New-Object System.IO.StreamReader([Console]::OpenStandardInput())
$pending = $stdin.ReadLineAsync()
$sonoraOnly = $false
$lastKey = ''
$lastArt = ''
$polls = 0
$lastApp = ''

function Is-Playing($s) { $null -ne $s -and [string]$s.GetPlaybackInfo().PlaybackStatus -eq 'Playing' }

# Whatever is playing wins (Sonora first). When nothing plays, stay on the last one.
function Pick-Session {
    $all = @($mgr.GetSessions())
    $sonora = $all | Where-Object { $_.SourceAppUserModelId -match 'sonora' } | Select-Object -First 1
    if ($sonoraOnly) { return $sonora }
    $pick = $null
    if (Is-Playing $sonora) { $pick = $sonora }
    if ($null -eq $pick) { $c = $mgr.GetCurrentSession(); if (Is-Playing $c) { $pick = $c } }
    if ($null -eq $pick) { $pick = $all | Where-Object { Is-Playing $_ } | Select-Object -First 1 }
    if ($null -eq $pick) { $pick = $all | Where-Object { $_.SourceAppUserModelId -eq $script:lastApp } | Select-Object -First 1 }
    if ($null -eq $pick) { $pick = $sonora }
    if ($null -eq $pick) { $pick = $mgr.GetCurrentSession() }
    if ($null -ne $pick) { $script:lastApp = $pick.SourceAppUserModelId }
    return $pick
}

function Run-Command([string]$line) {
    $parts = $line.Split(' ')
    if ($parts[0] -eq 'only') { $script:sonoraOnly = $parts[1] -eq 'true'; return }
    $s = Pick-Session
    if ($null -eq $s) { return }
    switch ($parts[0]) {
        'toggle' { [void](Await ($s.TryTogglePlayPauseAsync()) ([bool])) }
        'next'   { [void](Await ($s.TrySkipNextAsync()) ([bool])) }
        'prev'   { [void](Await ($s.TrySkipPreviousAsync()) ([bool])) }
        'seek'   {
            $ticks = $s.GetTimelineProperties().StartTime.Ticks + [long]$parts[1] * 10000
            [void](Await ($s.TryChangePlaybackPositionAsync($ticks)) ([bool]))
        }
        'shuffle' {
            $on = [bool]$s.GetPlaybackInfo().IsShuffleActive
            [void](Await ($s.TryChangeShuffleActiveAsync(-not $on)) ([bool]))
        }
        'repeat' {
            # 0 = off, 1 = track, 2 = list
            $mode = [int]$s.GetPlaybackInfo().AutoRepeatMode
            $nextMode = @(2, 0, 1)[$mode]
            [void](Await ($s.TryChangeAutoRepeatModeAsync($nextMode)) ([bool]))
        }
    }
}

function Read-Art($thumb) {
    if ($null -eq $thumb) { return '' }
    $ras = Await ($thumb.OpenReadAsync()) $ArtStream
    $net = $asStream.Invoke($null, @($ras))
    $mem = New-Object System.IO.MemoryStream
    try { $net.CopyTo($mem); return [Convert]::ToBase64String($mem.ToArray()) }
    finally { $net.Dispose(); $mem.Dispose() }
}

while ($true) {
    while ($pending.IsCompleted) {
        $line = $pending.Result
        if ($null -eq $line) { exit 0 }
        try { Run-Command $line } catch { [Console]::Error.WriteLine($_.Exception.Message) }
        $pending = $stdin.ReadLineAsync()
    }

    try {
        $s = Pick-Session
        if ($null -eq $s) {
            $lastKey = ''
            [Console]::Out.WriteLine('NONE')
        } else {
            $p = Await ($s.TryGetMediaPropertiesAsync()) $Props
            $info = $s.GetPlaybackInfo()
            $t = $s.GetTimelineProperties()
            $status = [string]$info.PlaybackStatus
            $dur = [long]($t.EndTime - $t.StartTime).TotalMilliseconds
            $pos = [long]($t.Position - $t.StartTime).TotalMilliseconds
            if ($status -eq 'Playing') {
                $age = [long]([DateTimeOffset]::Now - $t.LastUpdatedTime).TotalMilliseconds
                if ($age -gt 0 -and $age -lt $dur) { $pos += $age }
            }
            $key = "$($s.SourceAppUserModelId)|$($p.Title)|$($p.Artist)|$($p.AlbumTitle)"
            if ($key -ne $lastKey) { $lastKey = $key; $polls = 0; $lastArt = $null }
            # Cover art often arrives a moment after the title, so look a few times.
            if (($polls -lt 12 -and $polls % 2 -eq 0) -or $polls % 8 -eq 0) {
                try {
                    $art = Read-Art $p.Thumbnail
                    if ($art -cne $lastArt) { $lastArt = $art; [Console]::Out.WriteLine("ART`t$art") }
                } catch { [Console]::Error.WriteLine($_.Exception.Message) }
            }
            $polls++
            [Console]::Out.WriteLine((@('TRACK', (B64 $s.SourceAppUserModelId), (B64 $p.Title), (B64 $p.Artist),
                (B64 $p.AlbumTitle), $status, $pos, $dur, [bool]$info.IsShuffleActive,
                [int]$info.AutoRepeatMode) -join "`t"))
        }
    } catch {
        [Console]::Error.WriteLine($_.Exception.Message)
    }
    Start-Sleep -Milliseconds 400
}

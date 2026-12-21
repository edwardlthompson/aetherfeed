# ADR-0014: Desktop Podcast Audio — Keep Download-Before-Play Over Streaming Decoder

- **Status:** Accepted
- **Date:** 2026-12-20
- **Scope:** `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/audio/`

## Context

`DesktopPlayer` downloads HTTPS podcast episodes to a pruned local cache via `AudioDownloader` before handing the local file path to `PowerShellAudioEngine` (Windows `MediaPlayer`). Sprint 86 item 7 asked whether to introduce a third-party streaming audio decoder so HTTPS episodes begin playback before download finishes.

## Decision

Keep the download-to-cache playback architecture and do **not** add a third-party streaming decoder dependency.

## Rationale

1. **Local-first & offline parity:** Once downloaded, episodes play and seek cleanly with radio-off and zero extra network retries.
2. **Pure FOSS / zero new native dependencies:** Adding FFmpeg, VLCJ, or JavaFX media binaries increases installer size, license surface, and platform-specific breakage across Windows/macOS/Linux.
3. **Reliable seeking & bounded storage:** Local files avoid HTTP range-request flakiness on podcast CDNs, and `AudioDownloader.prune()` bounds cache size on startup.

## Consequences

- Short startup wait while episodes download (surfaced live via `PlayerState.downloadPercent` in `DesktopNowPlayingBar`).
- Revisit only if real-world testing shows unacceptable latency on multi-hour episodes and a pure-FOSS JVM/KMP decoder without native bloat is warranted.

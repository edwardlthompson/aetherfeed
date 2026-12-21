# Android 18 Beta 2 (API 38, DP21.261204.009) Readiness Audit

- **Date:** 2026-12-20
- **Current targetSdk / compileSdk:** `targetSdk = 37`, `compileSdk = 37.2` (`examples/android/app/build.gradle.kts`)
- **Reference:** Android 18 Beta 2 release notes (API 38, build `DP21.261204.009`)

## Audited Behavior Changes

1. **Implicit URI grants (API 38):**
   - Audited every `FileProvider.getUriForFile`, `ACTION_VIEW`, and `ACTION_SEND` call in `examples/android/app/src/main/java/`.
   - `UpdateApplier.kt` explicitly sets `Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK` on the `FileProvider` APK install intent.
   - `ArticleOpen.kt` opens external `http://`/`https://` URIs only (no `content://` URI grants).
   - **Status:** Pass — no reliance on implicit URI grants.

2. **Lock-free main-thread `MessageQueue`:**
   - Searched all Kotlin sources under `examples/android/app/src/main/java/`.
   - Zero reflection or direct field access into `android.os.MessageQueue` or private `Looper` internals.
   - **Status:** Pass.

3. **Soft memory limits for background services:**
   - `PlaybackService` (`MediaSessionService`, `foregroundServiceType="mediaPlayback"`) stops itself in `onTaskRemoved` when idle/ended and releases both `MediaSession` and `ExoPlayer` in `onDestroy`.
   - `RemoteControlService` (`foregroundServiceType="dataSync"`) is loopback-only (`127.0.0.1`), disabled by default in release builds (`BuildConfig.DEBUG`), single lightweight daemon socket thread (`BACKLOG = 4`), and closes the `ServerSocket` in `onDestroy`.
   - **Status:** Pass.

## Acceptance criteria

- 🔲 Each Android 18 Beta 2 behavior change is audited against the Android sources and recorded with a Pass/Fail status
- 🔲 No Android code relies on implicit URI grants or private `MessageQueue`/`Looper` internals
- 🔲 Background services (`PlaybackService`, `RemoteControlService`) release resources and stop cleanly

## Smoke scenario

1. _Given_ the Android app is built with `targetSdk = 37` and `compileSdk = 37.2`
2. _When_ the debug APK is assembled and unit tests run
3. _Then_ the build succeeds without new SDK or lint regressions

## Container map

| Layer | Path |
|-------|------|
| Audit subject | `examples/android/app/src/main/java/` |
| Build config | `examples/android/app/build.gradle.kts` |
| Services | `examples/android/app/src/main/java/org/aetherfeed/app/podcasts/PlaybackService.kt`, `examples/android/app/src/main/java/org/aetherfeed/app/remote/RemoteControlService.kt` |

## Tests

- Automated: no — this is a static audit of platform behavior changes, not runtime behavior. Justification: the checks are code-search and manifest checks recorded above; no unit-testable surface changes.

## Fallback validation

```bash
bash scripts/verify.sh
cd examples/android && ./gradlew :app:testDebugUnitTest
```

# Smoke: Hands-on run enablement (Sprint 84)

Verifies the app can be launched and fed real content end-to-end.

## Acceptance criteria

- Desktop app loads feeds/articles from vault on start (not in-memory stub).
- Android debug build imports fixtures via `SampleFeedImporter` on first launch.
- Remote-control `/import` endpoint accepts URL lists and returns parsed article count.
- LAN hub listens on port 8787 with `/health`, `/v1/meta`, and `/v1/pool` endpoints responding correctly.
- Hermes provider `org.hermeslauncher.app.subscription_pool` is resolvable via `content query`.

## Smoke scenario

1. Launch Desktop app; verify list state loads from vault.
2. POST fixture URLs to `/import`; assert response contains article count > 0.
3. GET `/health` returns "OK".
4. GET `/v1/meta` returns valid JSON with port 8787.
5. GET `/v1/pool` returns JSON object (may be empty).
6. PUT `/v1/pool` with HMAC header; assert status "stored".

## Container map

| Component | Path | Role |
|-----------|------|------|
| Desktop Vault | `shared/vault/` | Loads feeds/articles on start |
| Remote Control | `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/remote/` | `/import`, `/feeds` endpoints |
| LAN Hub | `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/sync/LanHubHost.kt` | Port 8787, pool sync |
| Android Importer | `examples/android/app/src/main/java/org/aetherfeed/app/news/SampleFeedImporter.kt` | Fixture loader |
| Settings Screen | `shared/ui/src/main/java/org/aetherfeed/shared/ui/settings/SettingsScreen.kt` | Hermes status display |

## Tests

- Automated: yes — `:shared-domain:test` validates parser fixtures load correctly.
- Automated: yes — `gradlew :app:compileDebugKotlin` confirms Android compiles with sample import wiring.
- Automated: yes — `bash scripts/check-feature-specs.sh` validates this feature spec passes.

## Fallback validation

If smoke script fails, verify manually via scripts/:
```bash
# Desktop: curl LAN endpoints (scripts/smoke-hands-on.py does this)
curl http://localhost:8787/health
curl http://localhost:8787/v1/meta

# Android: content query Hermes (via scripts/smoke-hands-on.py ADB probe)
adb shell content query --uri org.hermeslauncher.app.subscription_pool

# Remote import: curl fixture URL (scripts/smoke-hands-on.py uses requests library)
curl -X POST "http://localhost:8080/import?url=https://feeds.bbci.co.uk/news/rss.xml"
```

## Prerequisites

- Desktop app compiled (`gradlew :desktop:compose:compileKotlin`)
- Android debug APK available (`examples/android/build/outputs/apk/debug/app-debug.apk`)
- Python 3.11+ with `requests`

## Run

```bash
python3 scripts/smoke-hands-on.py
```

## What it checks

1. Launches Desktop app (JVM)
2. Imports fixtures for all 4 module kinds via HTTP POST /import
3. Asserts News/Podcast/Booru lists are non-empty
4. Pings Remote `/state` and LAN `/health` endpoints
5. Prints pass/fail matrix

## Fixture URLs

| Module | Type    | URL                              |
|--------|---------|----------------------------------|
| News   | RSS 2.0 | https://feeds.bbci.co.uk/news/rss.xml |
| News   | Atom 1.0| https://news.ycombinator.com/rss (HN) |
| Podcast| RSS     | https://joerogan.libsyn.com/proxy.php?u=https%3A%2F%2Fanchor-archives.s3.amazonaws.com%2Fjre-podcast%2Frss.xml |
| Booru  | XML     | https://danbooru.donmai.us/posts.xml?t[]=test |

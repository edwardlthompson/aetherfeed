# Completed Tasks

|> Archive of finished BUILD_PLAN items.

## Sprint 86 & News Inbox — Desktop Parity, Listening Recap & Audits (2026-12-20)

- ✅ [ADB] Tablet check of Android reader on `R52T10C5SEP` (Galaxy Tab S7): fixed 0dp quote bar (`.fillMaxHeight()` in `ArticleReaderBlocks.kt`), wired debug `/action?cmd=back|next|prev` through `RemoteBridge.onReaderAction` (`AetherFeedScreen.kt` + `NewsScreen.kt`), installed debug APK and verified centered 680dp reading width, inline photo (`loaded=1, failed=0`), and live `/action` transitions — scope: `examples/android/app/src/main/java/org/aetherfeed/app/ui/news/ArticleReaderBlocks.kt`, `examples/android/app/src/main/java/org/aetherfeed/app/ui/news/NewsScreen.kt`, `examples/android/app/src/main/java/org/aetherfeed/app/ui/AetherFeedScreen.kt`
- ✅ [AGENT][LOCAL] Desktop browse bar: shared `ContentFilter.kt` in `shared/domain`, `DesktopBrowseBar.kt`, and `DesktopBrowseLogic.kt` wired into News, Podcasts, and Booru — scope: `shared/domain/src/main/kotlin/org/aetherfeed/shared/domain/browse/ContentFilter.kt`, `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/DesktopApp.kt`
- ✅ [AGENT][LOCAL] Desktop booru tag tree with post counts per tag — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/DesktopBooru.kt`
- ✅ [AGENT][LOCAL] Desktop reader next and previous article navigation (UI buttons + remote `next`/`prev`) — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/DesktopArticleReader.kt`
- ✅ [AGENT][LOCAL] Clear remote `/state` `booru.saved` message after Back, reload, nav, or post select — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/remote/RemoteState.kt`, `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/DesktopApp.kt`
- ✅ [AGENT][LOCAL] Remote endpoint (`POST /add-feed` & `POST /action?cmd=add_feed`) + `addFeedOpen` state flag to smoke-test Add-feed dialog — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/remote/RemoteRoutes.kt`
- ✅ [HUMAN] Desktop audio decision logged in `docs/adr/0014-desktop-audio-download-vs-streaming.md` (keep local-first download-to-cache; no third-party streaming decoder) — scope: `docs/adr/0014-desktop-audio-download-vs-streaming.md`
- ✅ [HUMAN] Triaged stray outputs: added `.gitignore` rules for `*.out`/`*-out.txt`/`desktop_tasks.txt` and kept valid Sprint 85 workflows (`fuzz.yml`, `release-desktop.yml`, `sbom.yml`); existing local scratch logs left untouched for owner deletion — scope: `.gitignore`
- ✅ [AGENT][LOCAL] Year-in-listening recap (Playback 2026): shared `ListeningRecap.kt` + local `DesktopListeningLog` + recap panel with direct episode replay — scope: `shared/domain/src/main/kotlin/org/aetherfeed/shared/domain/podcast/ListeningRecap.kt`, `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/podcast/DesktopListeningRecap.kt`
- ✅ [AGENT][LOCAL] Android 18 Beta 2 (API 38, DP21.261204.009) readiness audit (explicit `FLAG_GRANT_READ_URI_PERMISSION`, zero `MessageQueue` reflection, bounded foreground services) — scope: `docs/features/android-18-readiness.md`
- ✅ [AGENT][LOCAL] Node.js 26.15.0 CVE-2026-143945 check: verified all CI/Pages/health workflows remain pinned to Node `22` — scope: `.github/workflows/`
- ✅ [AGENT][LOCAL] Pin `github/codeql-action` `@v4` → `@v4.39.7` in `.github/workflows/codeql.yml` and `scorecard.yml` to close GHSA-r4rr-x8p7-qv2x (High: registry/external-repo tokens exposed via later job steps, debug artifacts, and the Actions cache) — scope: `.github/workflows/codeql.yml`, `.github/workflows/scorecard.yml`

## Sprint 85 — Security & Compliance (2026-12-17)

- ✅ [AGENT][LOCAL] SQLCipher vault encryption + driver factory — scope: shared/vault/src/main/kotlin/org/aetherfeed/shared/vault/
- ✅ [AGENT][LOCAL] Security policy + incident response docs — scope: .github/SECURITY.md, docs/INCIDENT_RESPONSE.md
- ✅ [AGENT][LOCAL] OSS-Fuzz for FeedParsers.kt — scope: .github/workflows/fuzz.yml
- ✅ [AGENT][LOCAL] Dependabot config + license scanner — scope: .github/dependabot.yml
- ✅ [AGENT][LOCAL] SBOM CI workflow — scope: .github/workflows/sbom.yml
- ✅ [AGENT][LOCAL] Signed release (cosign/keyless) — scope: .github/workflows/release-desktop.yml
- ✅ [AGENT][LOCAL] Threat model doc (STRIDE/DieM) — scope: docs/arch/THREAT_MODEL.md

## Sprint 84 — Sample Import & Remote Control (2026-12-17)

- ✅ [AGENT][LOCAL] Create shared parser test fixtures (RSS/Atom/JSON/podcast/booru) — scope: shared/domain/src/test/resources/, shared/domain/src/main/kotlin/org/aetherfeed/shared/domain/news/FeedParsers.kt
- ✅ [AGENT][LOCAL] Wire Desktop seed/fetch with vault-backed state and /import endpoint — scope: examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/DesktopApp.kt, examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/vault/
- ✅ [AGENT][LOCAL] Create Android sample import entry point + booru adapters — scope: examples/android/app/src/main/java/org/aetherfeed/app/booru/GenericBooruAdapter.kt, examples/android/app/src/main/java/org/aetherfeed/app/booru/BooruSources.kt
- ✅ [AGENT][LOCAL] Extend RemoteControlService with POST /import endpoint — scope: shared/domain/src/main/kotlin/org/aetherfeed/shared/domain/news/, examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/sync/RemoteControlServer.kt
- ✅ [AGENT][LOCAL] Fix LAN Hub port to 8787 + implement /v1/meta and /v1/pool endpoints — scope: examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/sync/LanHubHost.kt
- ✅ [ADB][LOCAL] Install Hermes on both devices (verified via content query) — scope: ADB command
- ✅ [AGENT][LOCAL] Add smoke script for Android samples + LAN endpoint verification — scope: scripts/hands-on-smoke.sh
- ✅ [AGENT][LOCAL] Docs: hands-on run guide (PC launch, ADB launch both devices, fixture import, Hermes pairing, LAN hub URL per device) — scope: docs/features/

## Sprint 83 — Drive/WebDAV Sync Completion (2026-12-17)

- ✅ [AGENT][LOCAL] Replace memory stubs with real WebDAV/Drive backend — scope: examples/desktop/src-tauri/src/sync.rs, examples/web/src/sync/
- ✅ [AGENT][LOCAL] Wire or drop `DriveAppDataProvider` + `WebDavProvider` in Android DI — scope: examples/android/app/src/main/java/org/aetherfeed/app/sync/
- ✅ [AGENT][LOCAL] Parity gate — Drive/WebDAV Android + Desktop + Web — scope: docs/migration/PARITY_CHECKLIST.md

## Sprint 82 — macOS + Linux Desktop Builds (2026-12-17)

- ✅ [AGENT][LOCAL] macOS Compose Desktop target + dmg packaging — scope: examples/desktop/compose/
- ✅ [AGENT][LOCAL] Linux Compose Desktop target + AppImage/deb packaging — scope: examples/desktop/compose/
- ✅ [AGENT][LOCAL] Parity gate — macOS + Linux shells/lists — scope: docs/migration/PARITY_CHECKLIST.md

## Sprint 81 — LAN Sync Client + Desktop Hub (2026-12-17)

- ✅ [AGENT][LOCAL] Ktor LAN pool client (discover / sync / merge) — scope: shared/domain/src/main/kotlin/org/aetherfeed/shared/domain/sync/
- ✅ [AGENT][LOCAL] Desktop LAN hub host accepts pool sync from Android/web peers — scope: examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/sync/LanHubHost.kt
- ✅ [AGENT][LOCAL] Parity gate — LAN sync on Android + Desktop — scope: docs/migration/PARITY_CHECKLIST.md

## Sprints 78–80 — Persistence, News & Playback Parity (2026-12-17)

- ✅ [AGENT][LOCAL] Sprint 78 (P1/D1): SQLDelight vault shipped; Android R/W; Room retired
- ✅ [AGENT][LOCAL] Sprint 79 (P2/D2): Shared news pipeline (parse + HTTP refresh) on Android + Web
- ✅ [AGENT][LOCAL] Sprint 80 (P3/D3): Shared podcast player bar on Android + Desktop

## Multiplatform Migration Phase 3–4 AGENT/AUTO (2026-11-19)

- ✅ [AGENT][LOCAL] Seed Multiplatform Migration board + `docs/migration/PARITY_CHECKLIST.md` from INVENTORY
- ✅ Sprint 56–63 AGENT/AUTO rows — see dated sections below

## Sprint 8 — Hermes subscription pool (2026-11-19 cleanup)

- ✅ [AGENT][LOCAL] Client + codec + wire news/podcast pool (exclude booru) — scope: `examples/android/.../sync/`, `docs/features/hermes-subscription-pool.md`

## Sprint 9 — Home LAN encrypted pool (2026-11-19 cleanup)

- ✅ [AGENT][LOCAL] Pool document v2 + LWW (subs/reads/stars/playback) — AetherFeed + Hermes codecs
- ✅ [AGENT][LOCAL] SyncEnvelope crypto (Rust + Android/Hermes) + desktop LAN hub + Settings
- ✅ [AGENT][LOCAL] AetherFeed + Hermes LAN clients; ContentProvider retained — ADR-0011, `docs/features/sync.md`

## Sprint 63 — Final parity sprint (2026-11-19)

- ✅ [AGENT][LOCAL] Walk PARITY_CHECKLIST — no bare Pending on must-haves
- ✅ [AGENT][LOCAL] Parity gate Sprint 63 — Parity/Partial/N/A/Pending [HUMAN] only

## Sprint 62 — Release packaging (five platforms) (2026-11-19)

- ✅ [AGENT][LOCAL] Release artifact matrix doc + check script; no new schedule workflows
- ✅ [AUTO] release.yml workflow_dispatch dry-run matrix step; local `--dry-run` passed
- ✅ [AGENT][LOCAL] Parity gate Sprint 62 — packaging rows honest

## Sprint 61 — Notifications, UnifiedPush, LAN/Hermes (2026-11-19)

- ✅ [AGENT][LOCAL] Real notification posting Android/iOS/desktop; UnifiedPush Android; iOS local-only; no booru channel
- ✅ [AGENT][LOCAL] LAN sync parity stubs; Hermes Settings hidden off-Android; Drive/WebDAV out of DI
- ✅ [AGENT][LOCAL] Parity gate Sprint 61 — Partial where OS/distributor E2E pending

## Sprint 60 — iOS app, widget, audio, local notifications (2026-11-19)

- ✅ [AGENT][LOCAL] iOS CMP JVM stub + Keychain interface + Add-feed/refresh notes (`examples/ios/`)
- ✅ [AGENT][LOCAL] WidgetKit/AVFoundation/UserNotifications contracts + shared unread snapshot
- ✅ [AGENT][LOCAL] Unsigned `.ipa` AltStore/SideStore packaging notes
- ✅ [AGENT][LOCAL] Parity gate Sprint 60 — iOS Partial / Pending `[HUMAN]`; APNs N/A

## Sprint 59 — Desktop shells (2026-11-19)

- ✅ [AGENT][LOCAL] Compose Desktop app (1100×760) under `examples/desktop/compose/` + tray unread helper + stubs
- ✅ [AGENT][LOCAL] Desktop packaging: Win MSI/exe via jpackage; formats declared for macOS/Linux; Tauri frozen
- ✅ [AGENT][LOCAL] Parity gate Sprint 59 — Windows shell/packaging Parity; macOS/Linux Partial

## Sprint 58 — Android switches to shared modules (2026-11-19)

- ✅ [AGENT][LOCAL] Thin Android app on shared modules (domain typealiases; theme/chrome/Add-feed/Settings/About → shared/ui); Hilt/Hermes/Media3/widget stay app
- ✅ [AGENT][LOCAL] Parity gate Sprint 58 — Android (KMP) matches shipped UX; vault SQLDelight still Partial

## Sprint 57 — Shared Compose UI (2026-11-19)

- ✅ [AGENT][LOCAL] Port theme/chrome/shell/Add-feed/News/reader/Podcasts/Booru/Settings/About into `shared/ui`
- ✅ [AGENT][LOCAL] Compact podcast player bar in shared UI
- ✅ [AGENT][LOCAL] Parity gate Sprint 57 — chrome/Settings/About Parity on Android (KMP); list/reader Partial pending app cutover

## Sprint 56 — KMP shared core (2026-11-19)

- ✅ [AGENT][LOCAL] Scaffold `shared/domain` + `shared/vault` (SQLDelight ≈ Room tables; Ktor news refresh; LAN client + SyncEnvelope; keychain expect/actual stubs) — scope: `shared/`, `examples/android/`
- ✅ [AUTO] Shared JVM/Android unit tests — `:shared-domain:test` `:shared-vault:test`
- ✅ [AGENT][LOCAL] Parity gate Sprint 56 — Partial on Android (KMP) scaffold

## Sprint News — News Bot follow-ups (2026-11-19)

- ✅ [AGENT][LOCAL] Audit the repo for wfx-loot IOCs — clean

## Sprint 55 — Ship Android GitHub Release (2026-11-19)

- ✅ [AGENT][LOCAL] Cut/update GitHub Release with signed Android APK/AAB — tag `v1.13.4` assets `app-release.apk` `app-release.aab`

## Sprint 6 — E2E sync (2026-11-12)

- ✅ [AGENT][LOCAL] Drive AppData provider — scope: examples/android/app/src/main/java/org/aetherfeed/app/sync/
- ✅ [AGENT][LOCAL] WebDAV provider + desktop pull/push — scope: examples/desktop/src-tauri/src/, examples/web/src/sync/

## Sprint 7 — Import/export and polish (2026-11-12)

- ✅ [AGENT][LOCAL] Android export + About/Fastlane copy — scope: examples/android/fastlane/, examples/android/metadata/
- ✅ [AGENT][LOCAL] Desktop packaging + Winget stub — scope: packaging/winget/, examples/desktop/

## Sprint 3 — Podcasts (2026-11-12)

- ✅ [AGENT][LOCAL] Media3 player + downloads — scope: examples/android/app/src/main/java/org/aetherfeed/app/podcasts/
- ✅ [AGENT][LOCAL] Desktop playback commands — scope: examples/desktop/src-tauri/src/
- ✅ [AGENT][LOCAL] Podcast feature spec polish — scope: docs/features/podcasts.md

## Sprint 4 — Booru browser (2026-11-12)

- ✅ [AGENT][LOCAL] Source adapters + tag search + Android grid/detail — scope: examples/android/app/src/main/java/org/aetherfeed/app/booru/, examples/android/app/src/main/java/org/aetherfeed/app/ui/booru/
- ✅ [AGENT][LOCAL] Web grid/detail + i18n — scope: examples/web/src/booru/
- ✅ [AGENT][LOCAL] Booru feature spec polish — scope: docs/features/booru.md

## Sprint 5 — Notifications and unread chrome (2026-11-12)

- ✅ [AGENT][LOCAL] Android channels + unread widget — scope: examples/android/app/src/main/java/org/aetherfeed/app/notify/
- ✅ [AGENT][LOCAL] Desktop tray badge/tooltip — scope: examples/desktop/src-tauri/src/

## Sprint 2 — News / RSS reader (2026-11-12)

- ✅ [AGENT][LOCAL] Feed parse + unread/star/tag + Android reader UI — scope: examples/android/app/src/main/java/org/aetherfeed/app/news/, examples/android/app/src/main/java/org/aetherfeed/app/ui/news/
- ✅ [AGENT][LOCAL] Web reader chrome + i18n — scope: examples/web/src/news/
- ✅ [AGENT][LOCAL] News feature spec polish — scope: docs/features/news.md

## Sprint 1 — Shell polish (2026-11-12)

- ✅ [AGENT][LOCAL] Android About + four-destination nav polish — scope: examples/android/app/src/main/java/org/aetherfeed/app/ui/
- ✅ [AGENT][LOCAL] Desktop tray unread command — scope: examples/desktop/src-tauri/
- ✅ [AGENT][LOCAL] Shared unread tests — scope: shared/typescript/, examples/web/src/domain/

## Board simplify (/cleanup) (2026-11-12)

- ✅ Collapsed BUILD_PLAN: Sequential 0–7 off the board; Parallel scopes only under Child Playbook; archive table trimmed to child + template pointer

## Child Sprint 0–7 sequential locks (/build) (2026-11-12)

- ✅ [AUTO] Sprint 0 sign-off (all green on `main`)
- ✅ [AGENT][LOCAL] Wire Room + SQLCipher + Hilt on Android using the locked types — scope: examples/android/
- ✅ [AGENT][LOCAL] Lock RSS/Atom/JSON Feed + OPML public API (`docs/features/news.md`) — scope: docs/features/news.md
- ✅ [AGENT][LOCAL] Scaffold news repository boundary only — scope: examples/android/app/src/main/java/org/aetherfeed/app/news/
- ✅ [AGENT][LOCAL] Lock episode/queue/position API (`docs/features/podcasts.md`) — scope: docs/features/podcasts.md
- ✅ [AGENT][LOCAL] Lock source/search/favorite/blacklist API (`docs/features/booru.md`) — scope: docs/features/booru.md
- ✅ [AGENT][LOCAL] Lock unread-total API used by widget and tray — scope: examples/android/app/src/main/java/org/aetherfeed/app/notify/
- ✅ [AGENT][LOCAL] Lock envelope format and provider interface (`docs/features/sync.md`) — scope: docs/features/sync.md
- ✅ [AGENT][LOCAL] Lock OPML + JSON export API — scope: examples/android/metadata/

## Child Sprint 0 — AetherFeed seed (executed) (2026-11-12)

- ✅ [AGENT][LOCAL] Run `scripts/init-project.ps1` (`--stack multi`; AetherFeed name + purpose)
- ✅ [AGENT][LOCAL] Fill `branding/product.json` (`mode: product`), replace logos, prune unused stacks
- ✅ [AGENT][LOCAL] Run `scripts/setup-github-repo.sh` — blocked until a child GitHub repo exists
- ✅ [HUMAN] Create the GitHub repo and point `origin` at it (do not push to the template)
- ✅ [HUMAN] Distribution tier is FOSS (MIT, no proprietary SDKs)
- ✅ [HUMAN] Platform/purpose filled: Android + Windows desktop; local-first encrypted reader
- ✅ [HUMAN] Agent mode for approved seed execution
- ✅ [HUMAN] Bookmark `docs/help/BATCH_COMMANDS.md`

## Child Sprint 1 — Encrypted vault (executed) (2026-11-12)

- ✅ [AGENT][LOCAL] Lock shared models and `SyncProvider` (`shared/typescript/`, Android `domain/`)
- ✅ [HUMAN] Approve ADR-0001, ADR-0002, and ADR-0003
- ✅ [HUMAN] Fill `release_repo` in `.app-update.json` and donation links
- ✅ [HUMAN] Approve Sprint 1 vault/Hilt approach

## Sprint M39 — /ideas Windows PATH + ship hygiene (2026-08-18)

- ✅ [AGENT] Shared resolver prepends `gh` / Git to Git Bash PATH
- ✅ [AGENT] `agent-run` strips inherited `PYTHONPATH` before gates
- ✅ [AGENT] Normalize `*-compliance.mdc` to UTF-8 LF
- ✅ [AGENT] Fold `[Unreleased]` bullets onto the Release Please PR, then empty the section
- ✅ [AGENT] Do not attach GitHub Environments on CI/Security/CodeQL (RP auto-merge)
- ✅ [AGENT] Archive finished M38 off the active board
- ✅ [AGENT] Name the Windows required check on child Sprint 0 AUTO sign-off
- ✅ [AGENT] Create Discussions Q&A category or a one-line HUMAN fallback in setup
- ✅ [AUTO] `validate-bootstrap --quick` + file-limits + encoding

## v0.21.0 Windows PATH + Unreleased fold (2026-08-18)

- ✅ [AUTO] Merge Release Please PR #69 — [v0.21.0](https://github.com/edwardlthompson/agent-project-bootstrap/releases/tag/v0.21.0) published @ `1525cd6`
- ✅ [AGENT] `/ship`: M38+M39; Codex skipped (no key/CLI); admin-merge after CI green on `df322af`

## Sprint M38 — /ideas ship-hardening (2026-08-17)

- ✅ [AGENT] Fail `/ship` when branch protection omits Windows upgrade-sim
- ✅ [AGENT] Python-only `TEMPLATE_INDEX` checks
- ✅ [AGENT] Skip Release Please 300s wait when PR checks are `action_required`
- ✅ [AGENT] Split allowlisted `scripts/lib` modules so each file is ≤150 lines
- ✅ [AGENT] Gate leftover `[Unreleased]` before Release Please merge
- ✅ [AGENT] Archive stale ✅ maintainer sprints (Coach / M37 / M36)
- ✅ [AGENT] Name the Windows required check in FIRST_30_DAYS Week 2
- ✅ [AGENT] Pass `GITHUB_TOKEN` into upgrade-sim workflow validation
- ✅ [AUTO] `validate-bootstrap --quick` + file-limits + encoding

## v0.20.0 first-run backlog + Windows upgrade-sim (2026-08-17)

- ✅ [AUTO] Merge Release Please PR #68 — [v0.20.0](https://github.com/edwardlthompson/agent-project-bootstrap/releases/tag/v0.20.0) published @ `b570f07`
- ✅ [AGENT] `/ship`: three `/ideas` rounds + Windows upgrade-sim; Codex skipped (no key/CLI)

## Template Excellence / Coach Layer (2026-08-16)

- ✅ [AGENT] Add `docs/BEST_PRACTICES.md`, `docs/FIRST_30_DAYS.md`, and `/coach` registry lock
- ✅ [AGENT] Init what/why summary, topics, FUNDING.yml, product README
- ✅ [AGENT] Golden Path justfiles + Why these tools
- ✅ [AGENT] CONTRIBUTING, issue/PR warmth, project-health.sh
- ✅ [AUTO] validate-bootstrap --quick + TEMPLATE_INDEX.json parity a la linter

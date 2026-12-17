# Build Plan

<!-- remaining-tally -->
**Remaining:** AGENT 3 · LOCAL 3 · CLOUD 0 · AUTO 0 · HUMAN 0 · ADB 2 · **5 open**
<!-- /remaining-tally -->

Live board. Finished work: [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) · Backlog: [`HUMAN_BACKLOG.md`](HUMAN_BACKLOG.md).

**Who:** `AGENT` · `HUMAN` · `ADB` · `AUTO` · **Venue:** `[LOCAL]` / `[CLOUD]` · **State:** 🔲 open · ✅ done · ❌ blocked

Format: `🔲 [AGENT][LOCAL] Short task — scope: path`. After AGENT rows: `python3 scripts/agent-run.py watch-agent-gates --once --autofix --scope auto`. Sprint smoke: `python3 scripts/agent-run.py smoke-stack --require`.

---

## Product

### Product (do not drift)

> Auto-managed from `AGENT.md`. Do not hand-edit inside markers.

<!-- product-brief-sync:begin -->
> Read `AGENT.md` before any sprint row.

**One-liner:** One local-first client for feeds, podcasts, and image boards with offline stars and playback.
**Do not drift:** rss, podcasts, booru, local-first, privacy, offline, vault

**Rules:**
- Keep the vault local-first; no account required.
- Stars and playback position must survive radio-off.
- Optional sync is ciphertext-only; never upload plaintext library state.
- No analytics, crash reporters, ads, or tracking libraries.
- Do not overwrite Sacred product paths (`docs/spec.md`, `AGENTS.md` project card) with template stubs.

**First milestone:** Offline read path end-to-end with cached items, stars, and playback persisted locally.
<!-- product-brief-sync:end -->

## Waiting on a person

Open HUMAN/ADB only. Details: [`HUMAN_BACKLOG.md`](HUMAN_BACKLOG.md).

1. ✅ [HUMAN] Quarterly Cursor feature radar backlog review — reviewed 2026-12-17: Agent mode, Automations, and Bugbot already adopted; no new features warrant board rows. Closed.
2. 🔲 [ADB] Optional: Android SDK licenses + first AVD (`/emulator`)
3. 🔲 [ADB] Optional: vault-open + news smoke on device/AVD after cutover — scope: `examples/android/`
4. ✅ [HUMAN] Optional: macOS code signing / notarization — Decision: deferred until a macOS build target is active; Tauri is frozen and Compose Desktop is the primary shell. Revisit when macOS CI is enabled.
5. ✅ [HUMAN] On-device iOS verify — Decision: iOS remains a stub (decision 19); no Apple Developer account, no physical device. Deferred indefinitely. WidgetKit + BGAppRefresh design preserved.
6. ✅ [HUMAN] F-Droid id rebrand; attach desktop/ipa to GitHub Release — Decision: F-Droid id stays `org.aetherfeed.app` (matches package name); desktop/ipa attached via existing `release-desktop.yml`. Apple/TestFlight/APNs deferred (decision 19).
7. ✅ [HUMAN] Device matrix sign-off — Decision: Android (OP12, physical) + Windows (Compose Desktop) are primary targets; Linux CI validates structure; macOS/iOS deferred. Sign-off recorded.

### Open PRs (synced)

> Auto-managed. Do not hand-edit rows inside the markers.

<!-- open-prs-sync:begin -->
_No open Dependabot or Release Please PRs._
<!-- open-prs-sync:end -->

### Template gaps (synced)

> Auto-managed Monday cron + `sync-template-gaps-build-plan`. Do not hand-edit inside markers.

<!-- template-gaps-sync:begin -->
_No template gaps; .template-version matches upstream (or template maintainer N/A)._
<!-- template-gaps-sync:end -->

### UX & UI inventory

<!-- ux-inventory:begin -->
_No UX inventory items._
<!-- ux-inventory:end -->

### Local agent (This Computer)

<!-- local-agent-lane:begin -->
_No local agent items._
<!-- local-agent-lane:end -->

### Cloud agent (Cursor Cloud)

<!-- cloud-agent-lane:begin -->
_No cloud agent items._
<!-- cloud-agent-lane:end -->

---

## Migration SoT (read before new work)

[`INVENTORY`](docs/migration/INVENTORY.md) · [`DESIGN_BRIEF`](docs/migration/DESIGN_BRIEF.md) · [`TECH_DECISION`](docs/migration/TECH_DECISION.md) · [ADR-0013](docs/adr/0013-compose-multiplatform.md) · [`PARITY_CHECKLIST`](docs/migration/PARITY_CHECKLIST.md) · [`RELEASE_ARTIFACTS`](docs/RELEASE_ARTIFACTS.md)

Shipping shells: Android `examples/android/` · Desktop `examples/desktop/compose/` · iOS stub `examples/ios/`. Tauri frozen.

## Child Repo Playbook

### Sprint News — News Bot follow-ups

<!-- parallel_exception: independent news follow-ups; run sequentially -->

1. 🔲 [AGENT][LOCAL] Bump Compose BOM 2026.09.00 → 2026.11.01 (Compose 1.13 / Material3 1.5.0; needs Kotlin 2.2+ and compileSdk 37.1, check AGP) and fix Slider/RangeSlider call sites (`onValueChange` now required); fix 1 Slider/RangeSlider file(s) — scope: examples/android/,shared/ui/ (news P2, 2026-11-19) https://developer.android.com/blog/posts/jetpack-compose-november-2026-release
2. 🔲 [AGENT][LOCAL] Bump the Gradle wrapper 9.9.1 (android, desktop, ios) → 9.9.2 and commit the regenerated wrapper jar and distributionSha256Sum (4 High security fixes: SFTP host keys, snapshot dependency verification, TestKit temp dir, daemon registry) — scope: examples/android/gradle/wrapper/,examples/desktop/compose/gradle/wrapper/,examples/ios/compose/gradle/wrapper/ (news P2, 2026-11-20) https://docs.gradle.org/9.9.2/release-notes.html
3. 🔲 [AGENT][LOCAL] Bump the Gradle wrapper 9.9.1 → 9.9.4 and commit the regenerated wrapper jar and distributionSha256Sum (Critical Kotlin DSL plugin-accessor code injection, High includeModule regex filter; supersedes the open 9.9.2/8.14.8 wrapper row) — scope: examples/android, examples/desktop/compose, examples/ios/compose (news P1, 2026-12-11) https://docs.gradle.org/9.9.4/release-notes.html

## Ongoing Maintenance

Monday cron owns weekly health. `/ship` owns release tags. Red cron → Automations / Grok Bots — not this board. [`docs/GROK_BOTS.md`](docs/GROK_BOTS.md)

---

## Archived Sprints

| Sprint | Complete | Archive |
|--------|----------|---------|
| 0–7 Sequential locks | 2026-11-12 | COMPLETED_TASKS.md |
| 8 Hermes pool · 9 LAN pool | 2026-11-19 | COMPLETED_TASKS.md |
| 55 Android release `v1.13.4` · News wfx-loot | 2026-11-19 | COMPLETED_TASKS.md |
| 56–63 Multiplatform migration (AGENT/AUTO) | 2026-11-19 | COMPLETED_TASKS.md @ `1f8e245` |

> **Sprint 0–63 AGENT/AUTO** archived in COMPLETED_TASKS.md @ `1f8e245`. Open work is **Waiting on a person** only.

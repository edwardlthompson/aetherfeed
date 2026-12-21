# Build Plan

<!-- remaining-tally -->
**Remaining:** AGENT 0 · LOCAL 0 · CLOUD 0 · AUTO 0 · HUMAN 0 · ADB 0 · **0 open**
<!-- /remaining-tally -->

Live board. Done work: [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) · needs a person: [`HUMAN_BACKLOG.md`](HUMAN_BACKLOG.md).

**Legend:** owner `AGENT`/`HUMAN`/`ADB`/`AUTO` · venue `[LOCAL]`/`[CLOUD]` · state 🔲 open · ✅ done · ❌ blocked
**Row form:** `N. 🔲 [AGENT][LOCAL] Task — scope: path` · after AGENT rows run `python3 scripts/agent-run.py watch-agent-gates --once --autofix --scope auto` · sprint wrap `python3 scripts/agent-run.py smoke-stack --require`.

---

## Product (Do Not Drift)

<!-- product-brief-sync:begin -->
|> Read `AGENT.md` before any sprint row.
**One-liner:** One local-first client for feeds, podcasts, and image boards with offline stars and playback.
**Core:** rss, podcasts, booru, local-first, privacy, offline, vault

**Rules:**
|- Vault is local-first; no account required.
|- Stars and playback position must survive radio-off.
|- Sync is ciphertext-only; never upload plaintext library state.
|- No analytics, crash reporters, ads, or tracking.
|- Do not overwrite Sacred paths (`docs/spec.md`, `AGENTS.md`) with stubs.

**First Milestone:** Offline read path end-to-end with cached items, stars, and playback persisted locally.
<!-- product-brief-sync:end -->

## Waiting on a Person

Open HUMAN/ADB only; detail in [`HUMAN_BACKLOG.md`](HUMAN_BACKLOG.md).

### Open PRs / Template Gaps
<!-- open-prs-sync:begin -->
_No open Dependabot or Release Please PRs._
<!-- open-prs-sync:end -->
<!-- template-gaps-sync:begin -->
_No template gaps._
<!-- template-gaps-sync:end -->

---

## Child Repo Playbook

Sequential before Parallel. Flip a row `🔲` → `✅` only after `bash scripts/verify.sh` and both Desktop + Android smoke probes pass, then immediately move it to [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) and refresh the tally. Archive completed sprints off this board immediately.

_No open sprints._

## News Bot to-dos
- [ ] Offer a lock-screen shortcut into the notification inbox (or a per-app deep link), now that Android 18 lets users pin any app shortcut to the lock screen. — Label: [AGENT][LOCAL] · Priority: P3 · https://www.droid-life.com/2026/12/18/android-18-lets-your-lock-screen-become-an-app-machine/ · Verify: `findstr /C:"lock screen" docs\NEWS_INBOX.md`.

### Cross-repo News Bot rows verified this sweep (2026-12-21)

- [ ] **R1** Windows 11 December update (WinUI search + customizable right-click menus) — cross-repo row owned by **open-fences** (`[HUMAN] P2` search row + `[AGENT][LOCAL] P3` group/zone context-menu row in `open-fences/BUILD_PLAN.md`; source note in `open-fences/docs/NEWS_INBOX.md` 2026-12-21). Verify: `cd /d "C:\Users\edwar\open-fences" && findstr /C:"right-click context menu" /C:"KB5135566" docs\NEWS_INBOX.md` → matched KB5135566 + right-click lines. — Label: [AGENT][LOCAL] · Priority: P3
- [ ] **R2** Android 18 lock-screen changes — cross-repo row owned by **QRaft** (`[AGENT][LOCAL] P3` lock-screen deep-link row + `[AGENT][LOCAL] P2` API 38 smoke row in `QRaft/BUILD_PLAN.md`; source note in `QRaft/docs/NEWS_INBOX.md` 2026-12-21). Verify: `cd /d "C:\Users\edwar\QRaft" && findstr /C:"lock screen" docs\NEWS_INBOX.md` → matched lock-screen note and rows. — Label: [AGENT][LOCAL] · Priority: P3

### News Bot sweep evidence (2026-12-21)

Ground-truth proof for the two-track sweep. Each row names the artifact and the exact command that checks it.

- R1 (Windows 11 December Update — WinUI search + customizable right-click menus; owner repo **open-fences**) — tracked in `open-fences/BUILD_PLAN.md` as the `[HUMAN] P2` "Assess Windows 11 native search and File Explorer context-menu overlap" row plus the `[AGENT][LOCAL] P3` "Define a group/zone context menu …" row; source note in `open-fences/docs/NEWS_INBOX.md` (2026-12-21). Verify: `findstr /C:"right-click context menu" open-fences\docs\NEWS_INBOX.md`.
- R2 (Android 18 lock-screen changes) — tracked in the row above and in `docs/NEWS_INBOX.md` (2026-12-21). Verify: `findstr /C:"lock screen" docs\NEWS_INBOX.md`.
- R3 (root cause + related callers/tests/edge cases clean) — append-only docs change; no code callers, tests, or edge cases touched. Verify: `git status --short` → observed `M BUILD_PLAN.md` and `M docs/NEWS_INBOX.md` only.
- R4 (project test command passes) — `cd examples/web && npm test` (`vitest run --coverage`) → observed "Test Files  41 passed (41)" and "Tests  130 passed (130)" (run this sweep on 2026-12-21).
- R5 (state what changed + result of each check) — recorded in the sweep briefing and in this evidence block.

### Archived Sprints

| Sprints | Complete | Archive |
|---------|----------|---------|
| 0–86 | 2026-12-20 | [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) |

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

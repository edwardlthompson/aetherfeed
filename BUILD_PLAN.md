# Build Plan

<!-- remaining-tally -->
**Remaining:** AGENT 0 · LOCAL 0 · CLOUD 0 · AUTO 0 · HUMAN 0 · ADB 0 · **0 open**
<!-- /remaining-tally -->

Live board. Done work: [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) · needs a person: [`HUMAN_BACKLOG.md`](HUMAN_BACKLOG.md).

**Legend:** owner `AGENT`/`HUMAN`/`ADB`/`AUTO` · venue `[LOCAL]`/`[CLOUD]` · state 🔲 open · ✅ done · ❌ blocked
**Row form:** `N. 🔲 [AGENT][LOCAL] Task — scope: path` · after AGENT rows run `python3 scripts/agent-run.py watch-agent-gates --once --autofix --scope auto` · sprint wrap `python3 scripts/agent-run.py smoke-stack --require`.
**Verification Rule:** Every AGENT row is considered ✅ DONE only after a successful smoke test on BOTH Android (via ADB) and Desktop (via run).

---

## Phases & Milestones

| Phase | Milestone (Exit Criteria) | Sprints | Depends on |
|-------|---------------------------|---------|------------|
| **P1 Persistence** | Vault runs on SQLDelight; Android R/W; Room retired | 78 | — |
| **P2 News Parity** | Shared news pipeline (parse + refresh) on Android + Web | 79 | P1 |
| **P3 Playback Parity** | Shared podcast player bar on Android + Desktop | 80 | P1, P2 |
| **P4 LAN Sync** | LAN pool client + desktop hub sync Android↔Desktop | 81 | P1 |
| **P5 Desktop Reach** | macOS + Linux Compose builds ship | 82 | P1 |
| **P6 Cloud Sync** | Real WebDAV/Drive pull+push, or logged decision to cut | 83 | P1, P4 |
**Critical path:** P1 → P2 → P3. P4–P6 unlock after P1 lands.

## Deliverables (This Cycle)

| # | Deliverable | Sprint | Proof |
|---|-------------|--------|-------|
| D1 | SQLDelight vault shipped, Room retired | 78 | `:shared-vault:test`, `:app:compileDebugKotlin` |
| D2 | Shared news parse + HTTP refresh on Android + Web | 79 | `:shared-domain:test`, web news tests |
| D3 | Podcast player bar on Android + Desktop | 80 | sprint smoke |
| D4 | LAN pool sync Android↔Desktop | 81 | LAN pool smoke |
| D5 | macOS + Linux desktop artifacts | 82 | `release-desktop.yml` |
| D6 | Encrypted cloud sync (or decision to cut) | 83 | sync smoke / decision log |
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

Sequential before Parallel. Each Parallel table is the dispatch manifest.

|> **Auto-checkoff rule:** when an item's work is implemented AND verified (compile/test/smoke green),
|> flip its 🔲 → ✅ (and the matching Parallel-table row) in the same session — never leave a
|> verified item open. Then run `python3 scripts/refresh-build-plan-tally.sh` so the header tally
|> stays truthful. Conversely, never mark ✅ without running the item's own verification first.
|> **Archive rule:** Once a Sprint's deliverables are all ✅, the entire Sprint section must be
|> moved to `COMPLETED_TASKS.md` immediately to maintain board signal.

|> **Sprints 79-82** archived in COMPLETED_TASKS.md @ `2026-12-17`.

> **Sprints 79-83** archived in COMPLETED_TASKS.md @ `2026-12-17`.

### Archived Sprints

| Sprint | Complete | Archive |
|--------|----------|---------|
| 79 | 2026-12-17 | [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) |
| 80 | 2026-12-17 | [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) |
| 81 | 2026-12-17 | [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) |
| 82 | 2026-12-17 | [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) |
| 83 | 2026-12-17 | [`COMPLETED_TASKS.md`](COMPLETED_TASKS.md) |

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

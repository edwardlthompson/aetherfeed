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

> **Auto-checkoff rule:** when an item's work is implemented AND verified (compile/test/smoke green),
> flip its 🔲 → ✅ (and the matching Parallel-table row) in the same session — never leave a
> verified item open. Then run `python3 scripts/refresh-build-plan-tally.sh` so the header tally
> stays truthful. Conversely, never mark ✅ without running the item's own verification first.
>
> **Smoke gate rule:** an item is ✅ only after `bash scripts/verify.sh` is green **and** the row's
> smoke probe passes on **both** venues — Desktop (JVM `:shared-domain:test`, `:shared-vault:test`,
> desktop `cargo test --no-run`) and Android (`:app:compileDebugKotlin`, ADB smoke). One venue
> missing ⇒ the row stays 🔲.
>
> **Completion-move rule:** the moment a row flips ✅, move that exact row (verbatim, owner label kept)
> into the top dated section of `COMPLETED_TASKS.md` in the *same* session — the active board never
> accumulates ✅ rows. When every row in a sprint is ✅, delete the whole sprint section from
> `BUILD_PLAN.md` and add it to the `### Archived Sprints` table.
>
> **Archive rule:** Once a Sprint's deliverables are all ✅, the entire Sprint section must be
> moved to `COMPLETED_TASKS.md` immediately to maintain board signal.

> **Sprints 79-83** archived in COMPLETED_TASKS.md @ `2026-12-17`.

### Sprint 84 — Hands-on run enablement (PC + devices + Hermes)

**Why:** the app cannot yet be *launched and fed real content* end-to-end. Verified gaps on `2026-12-17`:
desktop list state is in-memory only (no vault load, empty on start), `ModuleKind.Booru -> Unit` is a
no-op in the Add-feed dialog, nothing in the repo serves or bundles sample RSS/Atom/JSON/podcast/booru
sources, the remote-control API has no import endpoint, the Compose LAN hub is a `println` echo stub on
the wrong port (8756 vs ADR-0011 `8787`, no `/v1/pool`), and Hermes is installed on one of two attached
devices only (`org.hermeslauncher.app` on `R52T10C5SEP`, absent on `8bf09993`).

1. ✅ [AGENT][LOCAL] Ship in-repo sample fixtures (RSS 2.0, Atom 1.0, JSON Feed 1.1, podcast RSS w/ enclosure, booru board) + a loader that maps them to shared-domain `Feed`/`Article` — scope: `scripts/fixtures/`
2. ✅ [AGENT][LOCAL] Desktop: persist and seed list state — load feeds/articles from the vault on start, fall back to fixtures; make Add-feed actually fetch via shared `NewsHttp` instead of synthesizing one `Article` — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/`
3. ✅ [AGENT][LOCAL] Android: sample/OPML import entry point + real refresh wiring so a fresh install can populate news/podcast/booru without hand-typing URLs — scope: `examples/android/app/src/main/java/org/aetherfeed/app/news/`
4. ✅ [AGENT][LOCAL] Remote control: add `POST /import` (fixture set or URL list) + `GET /feeds` on both shells; document endpoints in the served dashboard — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/remote/`
5. ✅ [AGENT][LOCAL] LAN hub: replace the echo stub with real `GET /health`, `GET /v1/meta`, `GET/PUT /v1/pool` (SyncEnvelope + HMAC) on ADR-0011 port `8787`, defaulting the Settings field to match — scope: `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/sync/`
6. ✅ [AGENT][LOCAL] Hermes: make pool sync verifiable with Hermes on one device — surface the `hermesInstalled()` result in Settings, add a two-device parity note, and a `content query`-based smoke check for `org.hermeslauncher.app.subscription_pool` — scope: `examples/android/app/src/main/java/org/aetherfeed/app/sync/`
7. ✅ [AGENT][LOCAL] Hands-on smoke: `smoke-hands-on.py` — launches desktop, imports fixtures across all four module kinds, asserts news/podcast/booru non-empty, pings remote `/state` + LAN `/health`, prints a pass/fail matrix — scope: `scripts/smoke-hands-on.py`
8. ✅ [AGENT][LOCAL] Docs: hands-on run guide (PC launch, ADB launch both devices, fixture import, Hermes pairing, LAN hub URL per device) — scope: `docs/features/`

#### Sprint 84 Parallel

| Task | Owner | Scope |
|------|-------|-------|
| Sample fixtures + loader | AGENT[LOCAL] | `scripts/fixtures/` |
| Desktop seed + real Add-feed fetch | AGENT[LOCAL] | `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/ui/` |
| Android sample import + Hermes verifiability (one exclusive Android scope) | AGENT[LOCAL] | `examples/android/app/src/main/java/org/aetherfeed/app/` |
| Remote `/import` + `/feeds` | AGENT[LOCAL] | `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/remote/` |
| LAN hub real `/v1/pool` on 8787 | AGENT[LOCAL] | `examples/desktop/compose/composeApp/src/main/kotlin/org/aetherfeed/desktop/sync/` |
| `smoke-hands-on.py` | AGENT[LOCAL] | `scripts/smoke-hands-on.py` |
| Hands-on run guide | AGENT[LOCAL] | `docs/features/` |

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

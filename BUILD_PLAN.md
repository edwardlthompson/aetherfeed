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
_No open News Bot to-dos._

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

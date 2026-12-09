# Lore

Facilities Desk is about six weeks old (Oct 26 to Dec 9, 2026). Its history is short but busy: the app was built once by hand, then grew almost entirely through the pipeline it exists to demonstrate, while the pipeline itself was redesigned three times.

## Eras

### 1. Launch day (Oct 26, 2026)

Ten commits in one day. The baseline (`ca40edf`, 35 files, +1,959 lines) delivered the app with its workflow, response targets, overdue flag, UI, tests, Dockerfile, and `ci.yml`. The same day brought the pipeline skill, then named `cbre-demo-prd-to-pr` (#2), the switch to existing Linear labels (#3), Droid Code Review and `/install-qa` (#1, +961 lines), PRD delegation from outside the repo (#4), trust rules for the delegation service account (#5) and for GitHub input to the babysitter (#7), and pinning review to GPT-6.1 Sol (#8).

The first two pipeline-built features landed before the day ended: **SED-571** at-risk flag in the API (#6) and **SED-572** at-risk in the UI (#9).

### 2. Rename and the reopen feature (Oct 28, 2026)

The demo identity was revised (`fb2be53`), and the skill was renamed from `cbre-demo-prd-to-pr` to `prd-to-pr-demo` along with the repository and Linear project (#12). The pipeline then built **SED-618** reopen API (#13) and **SED-619** Reopen button and badge (#14).

### 3. Review and QA move to the Droid Computer (Oct 29, 2026)

`023d295` (#16) added `stages/review.md` and `stages/qa.md`, running Code Review and QA as agents that loop findings back to Dev instead of relying on the GitHub babysitter. **SED-621** priority change (#15) landed the same day.

### 4. Webhooks and the orchestrator (Nov 29-30, 2026)

After a month's pause: **SED-634** notes (#17), fix loops recorded on the PR and merged stories closed out by the Planner (#18), webhook handoffs through `scripts/handoff.sh` so each agent calls the next (#19), and the orchestrated PDLC mode docs (#20). The next day, Code Review and QA moved back to GitHub Actions as one sequential workflow for orchestrated mode, deleting `qa.yml` (#21), and the QA runner learned to install `droid-control` and `agent-browser` (#24).

### 5. Self-documentation (Dec 9, 2026)

`7d6053e` (#30) added the Droid Wiki Refresh workflow, which generates this wiki on every push to `main`.

## Longest-standing features

- **The status workflow** (`Status.ALLOWED`) is unchanged since the baseline, and every later feature routed around it (reopen uses its own action rather than adding a COMPLETED edge).
- **`WorkOrder` and `WorkOrderService`** date from the baseline and were extended by all four feature APIs; each is among the most-changed files.
- **The trust rules** in `SKILL.md` (#5, #7) have survived every pipeline redesign.

## Deprecated features

| Feature | Introduced | Deprecated | Replaced by |
| --- | --- | --- | --- |
| `cbre-demo-prd-to-pr` skill name | Oct 26, 2026 | Oct 28, 2026 | `prd-to-pr-demo` |
| PR Babysitter (`stages/babysit.md`) | Oct 2026 | Paused by Nov 29, 2026 | Webhook review/qa stages, then orchestrated mode |
| The qa.yml workflow (now deleted) | Oct 26, 2026 (#1) | Nov 30, 2026 (#21) | `Required functional QA` job in `droid-review.yml` |

## Major rewrites

The pipeline was reshaped three times in five weeks: scheduled babysitter (Oct 26), agent review and QA with chained automations (Oct 29), webhook handoffs (Nov 29), and the orchestrator with GitHub-hosted review and QA (Nov 30). `SKILL.md` and `docs/pipeline.md` were rewritten along the way, and `docs/pipeline.md` appears not to have fully caught up (see [Pitfalls](background/pitfalls.md)).

## Growth trajectory

The app grew from the baseline's six sample orders to eight, and from six endpoints to nine plus health. Each feature added roughly 400-500 lines, most of them tests. Main Java is still under 1,000 lines. All commits are by one account, with 20 of 23 co-authored by `factory-droid[bot]`. See [By the numbers](by-the-numbers.md).

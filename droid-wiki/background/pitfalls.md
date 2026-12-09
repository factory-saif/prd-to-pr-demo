# Pitfalls

Known gotchas, mostly from documentation drifting behind the code, plus a few code-level traps. Each was checked against the code at commit `7d6053e` (Dec 2026).

## Documentation drift

| Where | What it says | What is true |
| --- | --- | --- |
| `.factory/skills/qa-web/SKILL.md`, `.factory/skills/qa-api/SKILL.md` | Six sample orders, Active 5, Urgent active 2, one completed order (`WO-1006`), filter results like ASSIGNED = `WO-1001`, `WO-1005` | Eight orders; Active 6, Overdue 2, At risk 1, Urgent active 3, Completed 2; the cleaning order is `WO-1006`. See [Demo data](../features/demo-data.md) |
| `.factory/skills/qa-api/SKILL.md` API summary | No `atRisk`, reopen, priority, or notes endpoints | All exist; see [API](../api/index.md) |
| `docs/pipeline.md` | Planner every 5 minutes; PR Babysitter as stage 6 | `SKILL.md` says the Planner runs every 15 minutes and the babysitter is paused; review and QA are webhook stages or GitHub jobs |
| `.factory/skills/prd-to-pr-demo/stages/babysit.md` | Checks include `qa.yml` | `qa.yml` was deleted in `a7026e4` (Nov 30, 2026); QA is a job in `droid-review.yml` |
| `.factory/skills/prd-to-pr-demo/SKILL.md` | "No GitHub Actions workflow is part of the pipeline" except orchestrated mode | True for the webhook mode, but `droid-review.yml` still runs on every PR regardless of mode |
| `.factory/skills/qa/.install-progress.yaml` | `video_evidence: true`, `compose: true` | `config.yaml` has both `false`; config wins |

QA agents that follow the flow menus literally will report false FAILs on count-based flows. Update the menus when the seed changes.

## Two Linear projects

The webhook chain uses project `Demo` (ID `b8241ee7-...`). Orchestrated mode uses `PRD to PR Demo` (ID `275f8294-...`). Several projects contain "Demo", so stages must match by exact name or ID.

## Enum parsing differs by endpoint

Only `PriorityChangeRequest` has the strict `NamedPriorityDeserializer`. `POST /api/work-orders` uses Jackson defaults, so `"priority": 0` is accepted as URGENT (verified: returns 201). `StatusChangeRequest` has the same default behavior. If strictness matters, reuse the deserializer.

## One 409 title for every conflict

`ApiExceptionHandler.invalidTransition` always uses the title "Invalid status change", including for note, priority, and reopen conflicts. Clients should read `detail`.

## Reads are not synchronized

Mutations are `synchronized`, but `get`, `list`, `summary`, and response building are not, and `WorkOrder` uses plain fields and an `ArrayList` for activity. A read that overlaps a write could in principle see a half-applied change or fail while copying the activity list. It has not mattered for a single-user demo.

## Client copies of server rules

`src/main/resources/static/app.js` duplicates the enum lists and the 7-day reopen window (`REOPEN_WINDOW_MS`). The server is authoritative, but the Reopen form's visibility comes from the client copy.

## Missing UI for two features

Priority change and notes are API-only. A story that assumes UI controls exist will not find them; see [Web UI](../systems/web-ui.md).

## Workflow edits skip review

Droid Auto Review skips itself, and still reports success, when the PR changes `.github/workflows/droid-review.yml`. Orchestrated mode treats this as "Review blocked".

## Large list responses

Every list item includes the full activity array. Fine for eight orders; it grows with history.

# Glossary

Terms used in the code, the README, and the pipeline skills.

## Application terms

| Term | Meaning | Where |
| --- | --- | --- |
| Work order | One facilities request, ID `WO-<n>` starting at `WO-1001` | `src/main/java/com/example/facilities/workorder/WorkOrder.java` |
| Requester | Person who logged the request | `WorkOrder.requester()` |
| Assignee / technician | Person assigned to do the work | `WorkOrder.assignee()` |
| Category | HVAC, ELECTRICAL, PLUMBING, CLEANING, SECURITY, GENERAL | `src/main/java/com/example/facilities/workorder/Category.java` |
| Priority | URGENT, HIGH, MEDIUM, LOW, each with a response target | `src/main/java/com/example/facilities/workorder/Priority.java` |
| Response target | Time allowed to resolve an order: 4h, 24h, 72h, 7d | `Priority.responseTarget()` |
| Response window | The span from `windowStart` to `dueAt`. `windowStart` is `createdAt`, or the latest reopen time | `WorkOrder.windowStart` |
| Due time (`dueAt`) | `windowStart` plus the current priority's target | `WorkOrder` |
| Active | Any status other than Completed or Cancelled | `Status.isClosed()` |
| Closed | Completed or Cancelled. Closed orders cannot be reassigned, moved, reprioritized, or noted | `Status.isClosed()` |
| Overdue | Active and now is after `dueAt` | `WorkOrder.isOverdueAt` |
| At risk | Active, at least 75% of the window has passed, and not yet overdue | `WorkOrder.isAtRiskAt` |
| Reopen | Return a completed order to In progress within 7 days of completion | `WorkOrderService.reopen` |
| Activity | Append-only list of timestamped messages on an order | `src/main/java/com/example/facilities/workorder/ActivityEntry.java` |
| Note | Activity entry `Note from <author>: <text>` that changes nothing else; counted in `noteCount` | `WorkOrder.addNote` |
| `nextStatuses` | Statuses the workflow allows from the current one, returned in every response | `Status.nextStatuses()` |
| Demo data | Eight seeded orders loaded when `facilities.demo-data` is true | `src/main/java/com/example/facilities/workorder/DemoDataLoader.java` |
| Problem detail | RFC 9457 JSON error body | `src/main/java/com/example/facilities/workorder/api/ApiExceptionHandler.java` |

## Pipeline terms

| Term | Meaning | Where |
| --- | --- | --- |
| Stage | One of `prd`, `plan`, `dev`, `review`, `qa`, `babysit` | `.factory/skills/prd-to-pr-demo/stages/` |
| Structured PRD | Linear comment starting with `## Structured PRD`; the gate for planning | `stages/prd.md` |
| Story | Linear sub-issue with an `## Implementation Plan` description, built as one PR | `stages/plan.md` |
| Signal | A label or comment heading that moves work between stages | `.factory/skills/prd-to-pr-demo/SKILL.md` |
| Trusted comment | A signal comment from an allowed author (Factory agent, the delegation service account, or the session user) | `SKILL.md` "Linear signals" |
| Story branch | `story/<KEY>`, e.g. `story/SED-142` | `SKILL.md` |
| Handoff | A webhook POST that wakes the next stage | `scripts/handoff.sh` |
| Fix Loop | One attempt to fix review or QA findings on the same branch, recorded as `## Fix Loop #<n>`; at most 3 | `stages/dev.md`, `stages/babysit.md` |
| Seeded defect | A deliberate bug Dev adds when a story carries `Experiment`, so the fix loop is visible | `stages/dev.md` |
| `route:human` | Label that stops automation and hands the story to a person | `SKILL.md` |
| `Release` | Label meaning Code Review is clean and QA passed | `stages/qa.md` |
| PR Babysitter | Legacy scheduled stage that drove PRs to green; now paused | `stages/babysit.md` |
| Orchestrated mode / PDLC | Mode where one orchestrator starts every agent and reads results | `.factory/skills/prd-to-pr-demo/orchestrated.md` |
| `PDLC-REPORT` | Block every orchestrated agent ends with | `orchestrated.md` |
| Droid Computer | The machine that runs the webhook automations and holds webhook secrets | `scripts/handoff.sh` |
| Sticky QA comment | PR comment starting `<!-- qa-report -->`, edited on each run | `.github/workflows/droid-review.yml` |

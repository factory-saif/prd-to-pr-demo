# Cleanup opportunities

The codebase is young (Oct to Dec 2026) and tidy: zero TODO, FIXME, or HACK comments in `src/` or `scripts/`, and no unused production classes. The opportunities below are mostly drift between docs and code.

## Stale docs and skills

1. Refresh `.factory/skills/qa-web/SKILL.md` and `.factory/skills/qa-api/SKILL.md` for the eight-order seed and the newer endpoints. Highest value, because QA agents read these on every PR.
2. Align `docs/pipeline.md` with `SKILL.md` (Planner cadence, babysitter paused, webhook handoffs).
3. Update or retire `.factory/skills/prd-to-pr-demo/stages/babysit.md`, which references the deleted `qa.yml`. Orchestrated mode still borrows its GraphQL snippets, so moving those into `orchestrated.md` would let the file go.

## Small code items

| Item | File | Note |
| --- | --- | --- |
| Strict enum parsing only on one endpoint | `src/main/java/com/example/facilities/workorder/api/PriorityChangeRequest.java` | Could be applied to create and status requests |
| Domain imports an API record | `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | `createAt` takes `api.CreateWorkOrderRequest` |
| `WorkOrderFilter.none()` | `src/main/java/com/example/facilities/workorder/WorkOrderFilter.java` | Used only by tests |
| Shared 409 title | `src/main/java/com/example/facilities/workorder/api/ApiExceptionHandler.java` | "Invalid status change" for all conflicts |
| Unsynchronized reads | `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | See [Pitfalls](background/pitfalls.md) |
| Missing UI for priority and notes | `src/main/resources/static/app.js` | Natural next stories |

## Complexity hotspots

The largest files are tests: `WorkOrderServiceTest.java` (671 lines) and `WorkOrderPriorityApiTest.java` (315). The largest production files are `app.js` (310), `WorkOrder.java` (178), and `WorkOrderService.java` (164). None is large enough to need splitting yet; `WorkOrderServiceTest` could be split per feature the way the API tests are.

## Dependencies

Spring Boot 3.3.5 (via the parent POM) is the only versioned dependency. The workflows pin `actions/*` at major versions and use `Factory-AI/droid-action@main` unpinned. See [Dependencies](reference/dependencies.md).

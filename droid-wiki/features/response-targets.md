# Response targets

Active contributors: factory-saif

## Purpose

Each priority has a response target. A work order's due time, overdue flag, and at-risk flag all derive from it. Overdue was in the baseline (Oct 2026); at-risk was added by SED-571 (API) and SED-572 (UI) the same day.

## Targets

| Priority | Target | At risk from | Source |
| --- | --- | --- | --- |
| URGENT | 4 hours | 3h after window start | `src/main/java/com/example/facilities/workorder/Priority.java` |
| HIGH | 24 hours | 18h | |
| MEDIUM | 72 hours | 54h | |
| LOW | 7 days | 5.25 days | |

## Definitions

All three values live in `src/main/java/com/example/facilities/workorder/WorkOrder.java`:

- `dueAt = windowStart + priority.responseTarget()`. `windowStart` is `createdAt`, reset to the reopen time on each reopen.
- **Overdue**: `!status.isClosed() && now.isAfter(dueAt)`. Exactly at `dueAt` is not overdue.
- **At risk**: `!status.isClosed() && now >= windowStart + 3/4 * target && now <= dueAt`. Both ends are inclusive, so an order is at risk at the exact due instant and overdue one instant later, never both.

```mermaid
graph LR
    A[windowStart] -->|0-75% of target| B[On track]
    B -->|75%| C[At risk]
    C -->|after dueAt| D[Overdue]
```

Closed orders are never overdue or at risk. Neither flag is stored; `WorkOrderService.isOverdue` and `isAtRisk` evaluate them against the current clock when a response is built, and `list` and `summary` evaluate them against one `now` per call.

## Where it shows up

| Surface | Behavior |
| --- | --- |
| `WorkOrderResponse` | `dueAt`, `overdue`, `atRisk` on every order |
| `GET /api/work-orders?overdue=true&atRisk=true` | Filters; see [Search and filters](search-and-filters.md) |
| `GET /api/work-orders/summary` | `overdue` and `atRisk` counts |
| List order | Active orders sorted by `dueAt`, so the most urgent come first |
| Web UI | "Overdue by 2h" in red, "Due in 3h", an "At risk" badge, and Overdue / At risk cards (`src/main/resources/static/app.js` `dueText`, `dueCell`) |

[Priority change](priority-change.md) and [Reopen](reopen.md) both recompute `dueAt`.

## Tests

`WorkOrderServiceTest` has a parameterized test over all four targets and `urgentWorkOrderIsAtRiskFromThreeQuartersOfItsWindowUntilDue`. `src/test/java/com/example/facilities/workorder/api/WorkOrderAtRiskApiTest.java` checks the boundaries over HTTP (`atRiskFieldCoversTheLastQuarterOfTheWindowUntilDue`) and that the summary matches the filter. Tests move time with `MutableClock`.

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/Priority.java` | Targets |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | `dueAt`, `isOverdueAt`, `isAtRiskAt` |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | `summary`, sorting |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderAtRiskApiTest.java` | Boundary tests |

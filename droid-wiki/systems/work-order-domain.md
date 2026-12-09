# Work-order domain

Active contributors: factory-saif

## Purpose

This package holds every rule in the app: what a work order is, how it moves through statuses, how due times and risk flags are computed, and how the in-memory store works. The HTTP layer in `workorder/api/` is a thin adapter over `WorkOrderService`.

## Directory layout

```text
src/main/java/com/example/facilities/
├── FacilitiesDeskApplication.java   Spring Boot entry point
├── ClockConfig.java                 UTC Clock bean
└── workorder/
    ├── WorkOrder.java               Mutable aggregate: fields, mutators, overdue/at-risk
    ├── WorkOrderService.java        Rules, locking, listing, summary
    ├── WorkOrderRepository.java     ConcurrentHashMap store and WO- ID sequence
    ├── WorkOrderFilter.java         List filter record and matching logic
    ├── WorkOrderSummary.java        Summary counts record
    ├── Status.java                  Status enum and transition table
    ├── Priority.java                Priority enum and response targets
    ├── Category.java                Category enum
    ├── ActivityEntry.java           (at, message) record
    ├── DemoDataLoader.java          Seeds 8 orders at startup
    ├── InvalidTransitionException.java   Becomes HTTP 409
    ├── WorkOrderNotFoundException.java   Becomes HTTP 404
    └── api/                         HTTP layer, see the API page
```

Ten main source files plus the `api/` package, about 919 lines of main Java in total. Tests outnumber main code roughly 2:1 (1,998 lines in `src/test/`).

## Key abstractions

| Type | File | Description |
| --- | --- | --- |
| `WorkOrder` | `src/main/java/com/example/facilities/workorder/WorkOrder.java` | Holds identity, priority, status, assignee, timestamps, `windowStart`, `dueAt`, reopen and note counters, and the activity list |
| `WorkOrderService` | `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | Public operations: `create`, `list`, `get`, `assign`, `changeStatus`, `reopen`, `changePriority`, `addNote`, `summary`, `isOverdue`, `isAtRisk` |
| `Status` | `src/main/java/com/example/facilities/workorder/Status.java` | `ALLOWED` `EnumMap` of legal transitions, `isClosed`, `canTransitionTo`, `nextStatuses` |
| `Priority` | `src/main/java/com/example/facilities/workorder/Priority.java` | Display name and `Duration` response target |
| `WorkOrderFilter` | `src/main/java/com/example/facilities/workorder/WorkOrderFilter.java` | Nullable criteria; `matches(order, now)` ANDs them; free-text `query` searches ID, title, location, requester, and assignee |
| `WorkOrderRepository` | `src/main/java/com/example/facilities/workorder/WorkOrderRepository.java` | `nextId`, `save`, `findById`, `findAll` over a `ConcurrentHashMap` |
| `WorkOrderSummary` | `src/main/java/com/example/facilities/workorder/WorkOrderSummary.java` | `total`, `active`, `overdue`, `atRisk`, `urgentActive`, `byStatus` |

## How it works

### Creating

`WorkOrderService.createAt` trims text fields, drops a blank description to `null`, takes the next ID (`WO-1001`, `WO-1002`, ...), and constructs a `WorkOrder` in status `OPEN`. The constructor sets `windowStart = createdAt`, `dueAt = createdAt + priority.responseTarget()`, and writes the first activity entry, `Request created by <requester>`.

### Mutating

Every mutation follows the same shape:

```mermaid
graph LR
    A[Service method, synchronized] --> B[get id or 404]
    B --> C{Rule check}
    C -->|fails| D[InvalidTransitionException -> 409]
    C -->|passes| E[WorkOrder mutator]
    E --> F[touch: updatedAt + activity entry]
```

| Operation | Rule in the service | Effect on `WorkOrder` |
| --- | --- | --- |
| `assign` | Not closed | Sets assignee; OPEN becomes ASSIGNED; activity `Assigned to X` or `Reassigned from X to Y` |
| `changeStatus` | Target is not ASSIGNED; `Status.canTransitionTo` allows it | Sets status; COMPLETED sets `completedAt`; activity with optional note |
| `reopen` | Status is COMPLETED and now is within 7 days of `completedAt` (inclusive) | IN_PROGRESS, clears `completedAt`, sets `reopenedAt` and `windowStart` to now, recomputes `dueAt`, increments `reopenCount` |
| `changePriority` | Not closed, new priority differs | Sets priority, `dueAt = windowStart + new target` |
| `addNote` | Not closed | Increments `noteCount`, activity `Note from <author>: <text>` |

Details of each are on the feature pages: [Status workflow](../features/status-workflow.md), [Reopen](../features/reopen.md), [Priority change](../features/priority-change.md), [Notes](../features/notes.md).

### Reading

`list(filter)` reads the clock once, filters with `WorkOrderFilter.matches`, and sorts with `DISPLAY_ORDER`: active before closed, then by `dueAt`, then by ID. `summary()` counts all orders by status and computes active, overdue, at-risk, and urgent-active counts against a single `now`. Overdue and at-risk are never stored; see [Response targets](../features/response-targets.md).

## Integration points

- **Called by** `src/main/java/com/example/facilities/workorder/api/WorkOrderController.java` and `DemoDataLoader`.
- **Depends on** the `Clock` bean from `src/main/java/com/example/facilities/ClockConfig.java`.
- `WorkOrderService.createAt` takes `CreateWorkOrderRequest` from the `api` package, so the domain package has one import from the HTTP layer.
- Exceptions are translated by `src/main/java/com/example/facilities/workorder/api/ApiExceptionHandler.java`.

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | State and transitions of one order |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | All business rules and locking |
| `src/main/java/com/example/facilities/workorder/Status.java` | Workflow table |
| `src/main/java/com/example/facilities/workorder/Priority.java` | Response targets |
| `src/main/java/com/example/facilities/workorder/WorkOrderFilter.java` | Filtering and search |
| `src/main/java/com/example/facilities/workorder/WorkOrderRepository.java` | In-memory store |

## Entry points for modification

To add a new action, add a package-private mutator on `WorkOrder` that ends in `touch(...)`, a `synchronized` public method on `WorkOrderService` that checks rules and reads the clock inside the lock, then a request record and endpoint in `api/`. Add a field to `WorkOrderResponse.from` if the action exposes new state. The notes feature (commit `bd7f2bf`, Nov 2026) is a compact example of the whole path.

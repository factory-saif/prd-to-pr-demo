# Status workflow

Active contributors: factory-saif

## Purpose

Every work order follows a fixed status workflow. The rules are encoded once, in `src/main/java/com/example/facilities/workorder/Status.java`, and both the service and the UI read them from there.

## The workflow

```mermaid
stateDiagram-v2
    [*] --> OPEN: create
    OPEN --> ASSIGNED: assign action only
    ASSIGNED --> IN_PROGRESS
    IN_PROGRESS --> ON_HOLD
    ON_HOLD --> IN_PROGRESS
    IN_PROGRESS --> COMPLETED
    OPEN --> CANCELLED
    ASSIGNED --> CANCELLED
    IN_PROGRESS --> CANCELLED
    ON_HOLD --> CANCELLED
    COMPLETED --> IN_PROGRESS: reopen action only, within 7 days
    COMPLETED --> [*]
    CANCELLED --> [*]
```

`Status.ALLOWED` is an `EnumMap<Status, Set<Status>>`. COMPLETED and CANCELLED map to empty sets, which is what makes them closed.

## Rules

| Rule | Enforced in |
| --- | --- |
| A status request with `ASSIGNED` is always rejected: "Use the assign action to assign WO-..." | `WorkOrderService.changeStatusAt` |
| Any move not in `ALLOWED` is rejected: "Cannot move WO-... from Open to Completed" | `WorkOrderService.changeStatusAt` |
| Assigning an OPEN order moves it to ASSIGNED; assigning any other active order keeps its status and logs "Reassigned from X to Y" | `WorkOrder.assignTo` |
| Closed orders cannot be reassigned | `WorkOrderService.assignAt` |
| Moving to COMPLETED sets `completedAt` | `WorkOrder.moveTo` |
| COMPLETED to IN_PROGRESS is possible only through `/reopen` | `Status.ALLOWED` has no such edge; see [Reopen](reopen.md) |

All violations throw `InvalidTransitionException`, returned as HTTP 409. An optional `note` (max 500 characters) on a status change is appended to the activity message: `Status changed from In progress to Completed: Tile replaced`.

## API and UI

- `POST /api/work-orders/{id}/assign` with `{"assignee": "..."}` (1 to 80 characters).
- `POST /api/work-orders/{id}/status` with `{"status": "IN_PROGRESS", "note": "optional"}`.
- Every response includes `nextStatuses`. The UI in `src/main/resources/static/app.js` renders one button per next status, excluding `ASSIGNED`, and hides the assign form for closed orders.

## Tests

`WorkOrderServiceTest` covers `statusChangesMustFollowTheWorkflow`, `assigningRequiresTheAssignAction`, `closedWorkOrdersCannotBeReassigned`, and `reassigningAnInProgressWorkOrderKeepsItsStatus`. `WorkOrderApiTest` covers the HTTP side (`workOrderMovesThroughAssignStartAndComplete`, `invalidStatusChangeReturnsConflict`).

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/Status.java` | Transition table |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | `assign`, `changeStatus` checks |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | `assignTo`, `moveTo` and activity messages |
| `src/main/java/com/example/facilities/workorder/api/StatusChangeRequest.java` | Request validation |

## Entry points for modification

To add a status, add it to `Status` with a display name, add its edges to `ALLOWED`, decide whether `isClosed()` includes it, and add it to the `STATUSES` array in `app.js` and a `status-<name>` badge style in `styles.css`.

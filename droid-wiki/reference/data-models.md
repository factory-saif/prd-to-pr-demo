# Data models

All types live in `src/main/java/com/example/facilities/workorder/` and its `api/` subpackage.

## WorkOrder

`src/main/java/com/example/facilities/workorder/WorkOrder.java` is a mutable class (not a record).

| Field | Type | Mutable | Notes |
| --- | --- | --- | --- |
| `id` | String | no | `WO-<n>` |
| `title`, `location`, `requester` | String | no | Trimmed |
| `description` | String | no | Nullable |
| `category` | `Category` | no | |
| `priority` | `Priority` | yes | Via priority change |
| `createdAt` | Instant | no | |
| `status` | `Status` | yes | Starts `OPEN` |
| `assignee` | String | yes | Nullable until assigned |
| `updatedAt` | Instant | yes | Set by every mutation |
| `completedAt` | Instant | yes | Set on COMPLETED, cleared on reopen |
| `windowStart` | Instant | yes | `createdAt`, then latest reopen time; not exposed in responses |
| `dueAt` | Instant | yes | `windowStart + priority target` |
| `reopenCount`, `reopenedAt` | int, Instant | yes | |
| `noteCount` | int | yes | |
| `activity` | `List<ActivityEntry>` | append-only | Returned as a copy |

## Enums

| Enum | Values | File |
| --- | --- | --- |
| `Status` | OPEN, ASSIGNED, IN_PROGRESS, ON_HOLD, COMPLETED, CANCELLED | `src/main/java/com/example/facilities/workorder/Status.java` |
| `Priority` | URGENT, HIGH, MEDIUM, LOW | `src/main/java/com/example/facilities/workorder/Priority.java` |
| `Category` | HVAC, ELECTRICAL, PLUMBING, CLEANING, SECURITY, GENERAL | `src/main/java/com/example/facilities/workorder/Category.java` |

## Records

| Record | Fields | File |
| --- | --- | --- |
| `ActivityEntry` | `at`, `message` | `src/main/java/com/example/facilities/workorder/ActivityEntry.java` |
| `WorkOrderFilter` | `status`, `priority`, `category`, `overdue`, `atRisk`, `query` | `src/main/java/com/example/facilities/workorder/WorkOrderFilter.java` |
| `WorkOrderSummary` | `total`, `active`, `overdue`, `atRisk`, `urgentActive`, `byStatus` | `src/main/java/com/example/facilities/workorder/WorkOrderSummary.java` |
| `CreateWorkOrderRequest` | `title` (≤120), `description` (≤2000), `location` (≤120), `category`, `priority`, `requester` (≤80) | `src/main/java/com/example/facilities/workorder/api/CreateWorkOrderRequest.java` |
| `AssignRequest` | `assignee` (≤80) | `src/main/java/com/example/facilities/workorder/api/AssignRequest.java` |
| `StatusChangeRequest` | `status`, `note` (≤500) | `src/main/java/com/example/facilities/workorder/api/StatusChangeRequest.java` |
| `ReopenRequest` | `reason` (≤500) | `src/main/java/com/example/facilities/workorder/api/ReopenRequest.java` |
| `PriorityChangeRequest` | `priority` (names only), `reason` (≤500) | `src/main/java/com/example/facilities/workorder/api/PriorityChangeRequest.java` |
| `AddNoteRequest` | `text` (≤500), `author` (≤100) | `src/main/java/com/example/facilities/workorder/api/AddNoteRequest.java` |
| `WorkOrderResponse` | All `WorkOrder` fields except `windowStart`, plus `overdue`, `atRisk`, `reopened`, `nextStatuses` | `src/main/java/com/example/facilities/workorder/api/WorkOrderResponse.java` |

Required text fields are `@NotBlank`; required enums are `@NotNull`.

```mermaid
graph LR
    WO[WorkOrder] -->|has many| AE[ActivityEntry]
    WO --> S[Status]
    WO --> P[Priority]
    WO --> C[Category]
    WO -->|WorkOrderResponse.from| R[WorkOrderResponse]
```

See [API](../api/index.md) for JSON examples.

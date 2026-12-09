# API

The REST API lives under `/api/work-orders` and is implemented by `src/main/java/com/example/facilities/workorder/api/WorkOrderController.java`. It has no authentication. Bodies are JSON and need `Content-Type: application/json` (otherwise Spring returns 415).

## Endpoints

| Method | Path | Body | Success | Errors |
| --- | --- | --- | --- | --- |
| `GET` | `/api/work-orders` | Query: `status`, `priority`, `category`, `overdue`, `atRisk`, `q` | 200, array of `WorkOrderResponse` | 400 bad param |
| `POST` | `/api/work-orders` | `title` (1-120), `location` (1-120), `category`, `priority`, `requester` (1-80), optional `description` (max 2000) | 201 with `Location: /api/work-orders/{id}` | 400 |
| `GET` | `/api/work-orders/summary` | | 200, `WorkOrderSummary` | |
| `GET` | `/api/work-orders/{id}` | | 200 | 404 |
| `POST` | `/api/work-orders/{id}/assign` | `assignee` (1-80) | 200 | 400, 404, 409 closed |
| `POST` | `/api/work-orders/{id}/status` | `status`, optional `note` (max 500) | 200 | 400, 404, 409 workflow |
| `POST` | `/api/work-orders/{id}/reopen` | `reason` (1-500) | 200 | 400, 404, 409 |
| `POST` | `/api/work-orders/{id}/priority` | `priority` (name only), `reason` (1-500) | 200 | 400, 404, 409 |
| `POST` | `/api/work-orders/{id}/notes` | `text` (1-500), `author` (1-100) | 200 | 400, 404, 409 |
| `GET` | `/actuator/health` | | 200 `{"status":"UP"}` | |

`/actuator/info` is also exposed (`management.endpoints.web.exposure.include: health,info` in `src/main/resources/application.yml`). `/summary` is mapped before `/{id}`, and Spring prefers the literal path, so `summary` is never treated as an ID.

Behavior of each action is on its feature page: [Status workflow](../features/status-workflow.md), [Reopen](../features/reopen.md), [Priority change](../features/priority-change.md), [Notes](../features/notes.md), [Search and filters](../features/search-and-filters.md).

## Response shape

Every endpoint except `/summary` returns `WorkOrderResponse` (`src/main/java/com/example/facilities/workorder/api/WorkOrderResponse.java`):

```json
{
  "id": "WO-1003", "title": "...", "description": "...", "location": "...",
  "category": "PLUMBING", "priority": "HIGH", "status": "IN_PROGRESS",
  "requester": "Riley Patel", "assignee": "Priya Shah",
  "createdAt": "...", "dueAt": "...", "updatedAt": "...", "completedAt": null,
  "overdue": false, "atRisk": false,
  "reopened": false, "reopenCount": 0, "reopenedAt": null,
  "noteCount": 0,
  "nextStatuses": ["ON_HOLD", "COMPLETED", "CANCELLED"],
  "activity": [{"at": "...", "message": "Request created by Riley Patel"}]
}
```

The list endpoint includes the full `activity` array for every order. `overdue` and `atRisk` are computed when the response is built.

Summary:

```json
{"total":8,"active":6,"overdue":2,"atRisk":1,"urgentActive":3,
 "byStatus":{"OPEN":3,"ASSIGNED":2,"IN_PROGRESS":1,"ON_HOLD":0,"COMPLETED":2,"CANCELLED":0}}
```

## Errors

Errors are RFC 9457 problem details from `src/main/java/com/example/facilities/workorder/api/ApiExceptionHandler.java`:

```json
{"type":"about:blank","title":"Invalid status change","status":409,
 "detail":"Cannot reopen WO-1008: it was completed more than 7 days ago",
 "instance":"/api/work-orders/WO-1008/reopen"}
```

| Status | Title | When |
| --- | --- | --- |
| 400 | Validation failed | Bean Validation failure; adds `errors: {field: message}` with the first message per field |
| 400 | Malformed request | Unreadable JSON, unknown enum in a body, or a bad query parameter |
| 404 | Work order not found | Unknown ID |
| 409 | Invalid status change | Any workflow rule, including reopen, priority, and note conflicts |

## Tests

The HTTP contract is pinned by MockMvc tests in `src/test/java/com/example/facilities/workorder/api/`. See [Testing](../how-to-contribute/testing.md). The full data model is on [Data models](../reference/data-models.md).

# Notes

Active contributors: factory-saif

## Purpose

Coordinators can add a note to an active work order to record progress that does not change its status, for example "Parts ordered, back Thursday". Built by SED-634 (`bd7f2bf`, Nov 2026). API only; notes appear in the web UI's activity list but there is no form to add one.

## Rules

| Condition | Result |
| --- | --- |
| `text` blank or over 500 characters | 400 on `text` |
| `author` blank or over 100 characters | 400 on `author` |
| Order is closed | 409 "Cannot add a note to WO-...: it is completed" |
| Order was reopened | Accepted again |

Source: `src/main/java/com/example/facilities/workorder/api/AddNoteRequest.java` and `WorkOrderService.addNote`.

## Effects

`WorkOrder.addNote` increments `noteCount` and appends `Note from <author>: <text>` through `touch`, which advances `updatedAt`. Status, assignee, priority, and due time are unchanged. `noteCount` counts only notes, not other activity entries, and is kept after the order closes (`noteCountIsKeptWhenAnOrderWithNotesIsClosed`).

## Example

```bash
curl -s -X POST localhost:8080/api/work-orders/WO-1003/notes \
  -H 'Content-Type: application/json' \
  -d '{"text":"Parts ordered, back Thursday","author":"Priya Shah"}'
```

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | `addNote`, `noteCount` |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | Closed-order check |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderNotesApiTest.java` | 11 HTTP tests, including exactly 500 characters |

See [Status workflow](status-workflow.md) for which statuses count as active.

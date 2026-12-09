# Priority change

Active contributors: factory-saif

## Purpose

Coordinators can change the priority of an active work order, with a reason. The due time moves to match the new priority's target, measured from the start of the current response window. Built by SED-621 (`3b214cf`, Oct 2026). The API is complete; the web UI has no control for it yet.

## Rules

From `WorkOrderService.changePriority`:

| Condition | Result |
| --- | --- |
| Order is closed | 409 "Cannot change the priority of WO-...: it is completed" |
| New priority equals current | 409 "...it is already High" (checked after the closed check) |
| Unknown or numeric priority | 400 "Malformed request" |
| Reason blank or over 500 characters | 400 validation error on `reason` |

## Effects

`WorkOrder.changePriority` sets `priority`, sets `dueAt = windowStart + newTarget`, and logs `Priority changed from Medium to Urgent: <reason>`. Status, assignee, and earlier history are unchanged. Because the window start does not move, an order can become overdue immediately (raising Low to Urgent on a day-old order) or stop being overdue (lowering High to Low). The at-risk threshold uses the new target too. After a reopen, `windowStart` is the reopen time.

## Strict enum parsing

`src/main/java/com/example/facilities/workorder/api/PriorityChangeRequest.java` uses a custom `NamedPriorityDeserializer`. Jackson normally accepts numeric ordinals for enums, so `0` or `"0"` would mean URGENT. This deserializer accepts only the exact names `URGENT`, `HIGH`, `MEDIUM`, `LOW`. The create endpoint does not use it (see [Pitfalls](../background/pitfalls.md)).

## Example

```bash
curl -s -X POST localhost:8080/api/work-orders/WO-1006/priority \
  -H 'Content-Type: application/json' \
  -d '{"priority":"URGENT","reason":"Board visit moved up"}'
```

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | Rule checks |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | `changePriority` |
| `src/main/java/com/example/facilities/workorder/api/PriorityChangeRequest.java` | Request record and strict deserializer |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderPriorityApiTest.java` | 12 HTTP tests |

See [Response targets](response-targets.md) for how due time and at-risk are computed.

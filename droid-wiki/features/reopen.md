# Reopen

Active contributors: factory-saif

## Purpose

A completed work order can come back if the problem returns. Reopening keeps the same technician, returns the order to In progress, and restarts the response target from the reopen time. Built by SED-618 (API, `0080c74`) and SED-619 (UI, `3b52500`) in Oct 2026.

## Rules

From `WorkOrderService.reopen` in `src/main/java/com/example/facilities/workorder/WorkOrderService.java`:

| Condition | Result |
| --- | --- |
| Status is not COMPLETED (including CANCELLED) | 409 "Cannot reopen WO-...: only completed work orders can be reopened" |
| Now is after `completedAt + 7 days` | 409 "...it was completed more than 7 days ago" |
| Exactly 7 days after completion | Allowed (inclusive) |
| Reason blank or over 500 characters | 400 validation error on `reason` |

`REOPEN_WINDOW` is a package-visible constant `Duration.ofDays(7)`, used by `DemoDataLoaderTest` as well.

## Effects

`WorkOrder.reopen` sets status IN_PROGRESS, clears `completedAt`, sets `reopenedAt` and `windowStart` to now, recomputes `dueAt`, increments `reopenCount`, and logs `Status changed from Completed to In progress: Reopened: <reason>`. The order can be completed and reopened again; each reopen counts from the latest completion. Responses expose `reopened` (`reopenCount > 0`), `reopenCount`, and `reopenedAt`.

The plain status endpoint still rejects COMPLETED to IN_PROGRESS (`statusEndpointStillRejectsCompletedToInProgress` in `WorkOrderReopenApiTest`).

## Web UI

`canReopen(order)` in `src/main/resources/static/app.js` repeats the 7-day check on the client using `REOPEN_WINDOW_MS`, and shows the reopen form only when it passes. Submitting with an empty reason shows a client-side error before any request. Reopened orders carry a "Reopened" badge in the list.

## Sample data

`WO-1007` (ceiling tile) is completed at startup and can be reopened. `WO-1008` (kitchen drain) was completed 10 days earlier and cannot. See [Demo data](demo-data.md).

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | Window check |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | `reopen` mutator |
| `src/main/java/com/example/facilities/workorder/api/ReopenRequest.java` | `reason` validation |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderReopenApiTest.java` | 10 HTTP tests including the exact 7-day boundary |

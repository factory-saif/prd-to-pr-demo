# Search and filters

Active contributors: factory-saif

## Purpose

`GET /api/work-orders` accepts optional filters that are combined with AND. The web UI exposes all of them above the table.

## Parameters

| Param | Type | Matches |
| --- | --- | --- |
| `status` | `Status` name | Exact status |
| `priority` | `Priority` name | Exact priority |
| `category` | `Category` name | Exact category |
| `overdue` | boolean | `isOverdueAt(now) == value`, so `overdue=false` returns orders that are not overdue |
| `atRisk` | boolean | `isAtRiskAt(now) == value` |
| `q` | string | Case-insensitive substring of ID, title, location, requester, or assignee (trimmed) |

Implemented in `WorkOrderFilter.matches` in `src/main/java/com/example/facilities/workorder/WorkOrderFilter.java`. An unknown enum or boolean value fails Spring's conversion and returns 400 "Malformed request" with `Unsupported value for parameter 'priority'`.

Results are sorted active first, then by `dueAt`, then by ID (`WorkOrderService.DISPLAY_ORDER`).

## Web UI

`currentFilters()` in `src/main/resources/static/app.js` builds the query string. Selects and checkboxes reload on change; the search box reloads 200 ms after the last keystroke. The "Overdue only" and "At risk only" checkboxes only ever send `true`. An empty result shows "No work orders match these filters."

## Examples on fresh sample data

| Query | Result |
| --- | --- |
| `q=priya` | `WO-1003`, `WO-1008` (Priya Shah is assignee on both) |
| `priority=URGENT` | `WO-1001`, `WO-1005`, `WO-1004` (by due time) |
| `overdue=true` | `WO-1002`, `WO-1001` |
| `atRisk=true` | `WO-1005` |

These follow from the seed in `DemoDataLoader`; see [Demo data](demo-data.md).

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/WorkOrderFilter.java` | Matching |
| `src/main/java/com/example/facilities/workorder/api/WorkOrderController.java` | `@RequestParam` binding |
| `src/main/resources/static/app.js` | Filter bar |

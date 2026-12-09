# Web UI

Active contributors: factory-saif

## Purpose

A single-page UI that lets a coordinator see the summary, search and filter the list, create requests, assign technicians, change status, and reopen completed orders. It is three static files served by Spring Boot from `src/main/resources/static/`, with no framework and no build step.

![Facilities Desk](../images/facilities-desk.png)

The screenshot above is `docs/facilities-desk.png` from the repository.

## Directory layout

```text
src/main/resources/static/
├── index.html   Markup: header, summary cards, filters, table, detail panel, new-request dialog
├── app.js       All behavior (310 lines)
└── styles.css   Styling (161 lines)
```

## Key abstractions

| Function | File | Description |
| --- | --- | --- |
| `api(path, options)` | `src/main/resources/static/app.js` | `fetch` wrapper; on error throws an `Error` with the problem `detail` and a `fieldErrors` map |
| `loadSummary()` | `src/main/resources/static/app.js` | Fills the five summary cards from `/api/work-orders/summary` |
| `currentFilters()` / `loadOrders()` | `src/main/resources/static/app.js` | Builds `q`, `status`, `priority`, `category`, `overdue`, `atRisk` query params and renders rows |
| `renderRows(orders)` | `src/main/resources/static/app.js` | Table rows with priority/status badges, Reopened badge, At risk badge, due text |
| `renderDetail(order)` | `src/main/resources/static/app.js` | Detail panel: metadata, assign form, status buttons from `nextStatuses`, reopen form, activity (newest first) |
| `canReopen(order)` | `src/main/resources/static/app.js` | Client-side copy of the 7-day reopen window, decides whether to show the Reopen form |
| `dueText(order)` | `src/main/resources/static/app.js` | "Due in 3h", "Overdue by 2h", or the closed status label |

## How it works

```mermaid
graph TD
    Load[Page load] --> S[loadSummary]
    Load --> L[loadOrders]
    F[Filter change / 200ms search debounce] --> L
    Row[Row click or Enter] --> Sel[selectOrder: GET /id]
    Sel --> D[renderDetail]
    D --> Act[Assign / status button / reopen]
    Act -->|POST| API[(REST API)]
    API --> R[refreshSelected: renderDetail + loadOrders + loadSummary]
```

- The status buttons come straight from the server's `nextStatuses`, with `ASSIGNED` filtered out because assignment uses the assign form.
- Closed orders hide the assign form. Status buttons disappear because closed statuses have no next statuses.
- The new-request form is a native `<dialog>`. On a 400 it lists each field error as "`<Field> <message>`" and stays open.
- Summary cards: Active, Overdue, At risk, Urgent active, Completed.

## Gaps against the API

The API supports changing priority (`POST /{id}/priority`) and adding notes (`POST /{id}/notes`), but the UI has no controls for either. Those stories (SED-621 and SED-634) shipped API-only. Notes still show in the activity list because they are activity entries. See [Priority change](../features/priority-change.md) and [Notes](../features/notes.md).

## Integration points

- Calls only the endpoints under `/api/work-orders` ([API](../api/index.md)).
- Enum lists (`STATUSES`, `PRIORITIES`, `CATEGORIES`) and `REOPEN_WINDOW_MS` are duplicated from the Java enums and `WorkOrderService.REOPEN_WINDOW`. Change both sides together.
- `data-testid` attributes (`work-order-row-<ID>`, `status-<STATUS>`, `reopen-button`, `at-risk-badge-<ID>`, and others) are the contract used by `.factory/skills/qa-web/SKILL.md`.
- `WorkOrderApiTest.webUiAndHealthAreServed` checks that `/` serves the page.

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/resources/static/index.html` | Layout and element IDs |
| `src/main/resources/static/app.js` | Fetching, rendering, and event handlers |
| `src/main/resources/static/styles.css` | Badge colors, layout, overdue/at-risk styling |

## Entry points for modification

To add a control for a new action, add a form to the detail panel in `index.html` with `data-testid` attributes, toggle its visibility in `renderDetail`, and post through `api()` followed by `refreshSelected`. Follow the reopen form as a model: it validates the reason client-side, then shows `fieldErrors.reason` from the server.

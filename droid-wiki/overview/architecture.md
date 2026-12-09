# Architecture

Facilities Desk is a single deployable Spring Boot jar. The same process serves the REST API, the static web UI, and the actuator health endpoint. There is no database: a `ConcurrentHashMap` in `src/main/java/com/example/facilities/workorder/WorkOrderRepository.java` holds every work order until the process stops.

Around the app sits the agent pipeline, which lives entirely in Markdown skills and GitHub Actions workflows.

## Application layers

```mermaid
graph TD
    Browser[Browser: index.html + app.js] -->|fetch JSON| Controller
    Curl[curl / QA agent] -->|HTTP| Controller
    Controller[WorkOrderController] -->|validated requests| Service[WorkOrderService]
    Controller -.->|exceptions| Handler[ApiExceptionHandler]
    Service -->|rules, timestamps| Model[WorkOrder]
    Service -->|save / find| Repo[WorkOrderRepository]
    Service -->|now| Clock[Clock bean]
    Loader[DemoDataLoader] -->|seed 8 orders at startup| Service
    Model --> Status[Status workflow table]
    Model --> Priority[Priority response targets]
```

| Layer | Package / path | Responsibility |
| --- | --- | --- |
| Static UI | `src/main/resources/static/` | Renders summary cards, list, filters, and detail panel by calling the API |
| HTTP | `src/main/java/com/example/facilities/workorder/api/` | Request records with Bean Validation, the controller, the response record, and problem-detail error mapping |
| Service | `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | Workflow checks, the reopen window, sorting, summary counts; all mutations are `synchronized` |
| Domain | `src/main/java/com/example/facilities/workorder/` | `WorkOrder`, `Status`, `Priority`, `Category`, `WorkOrderFilter`, `ActivityEntry` |
| Storage | `src/main/java/com/example/facilities/workorder/WorkOrderRepository.java` | In-memory map plus a `WO-` ID sequence starting at `WO-1001` |
| Time | `src/main/java/com/example/facilities/ClockConfig.java` | A UTC `Clock` bean; tests replace it with `MutableClock` |

See [Work-order domain](../systems/work-order-domain.md) for the internals and [API](../api/index.md) for the HTTP contract.

## Request lifecycle

```mermaid
sequenceDiagram
    participant UI as app.js
    participant C as WorkOrderController
    participant S as WorkOrderService
    participant W as WorkOrder
    UI->>C: POST /api/work-orders/WO-1003/status {status, note}
    C->>C: @Valid StatusChangeRequest
    C->>S: changeStatus(id, next, note)
    S->>S: get(id) or WorkOrderNotFoundException (404)
    S->>S: Status.canTransitionTo? else InvalidTransitionException (409)
    S->>W: moveTo(next, clock.instant(), note)
    W->>W: update status, completedAt, activity
    S-->>C: WorkOrder
    C->>S: isOverdue / isAtRisk
    C-->>UI: WorkOrderResponse JSON
```

## Pipeline around the app

```mermaid
graph LR
    L[Linear issue] -->|prd stage| PRD[Structured PRD]
    PRD -->|plan stage| ST[Story sub-issues]
    ST -->|dev stage| PR[Pull request on story/KEY]
    PR -->|droid-review.yml| CR[Code Review]
    CR --> QA[Required functional QA]
    PR -->|ci.yml| CI[Build, tests, container]
    QA -->|findings| FX[Fix loop on same branch]
    FX --> PR
    QA -->|clean| H[Human merges]
```

The pipeline has two modes, described in [PRD-to-PR pipeline](../systems/prd-to-pr-pipeline/index.md): a webhook-chained mode where each stage calls the next, and an orchestrated mode where one orchestrator starts every agent and Code Review and QA run in GitHub Actions.

## Language breakdown

Line counts from `git ls-files` (Dec 2026). See [By the numbers](../by-the-numbers.md) for more.

```mermaid
xychart-beta horizontal
    title "Lines by language"
    x-axis ["Java (tests)", "Markdown", "Java (main)", "YAML", "JavaScript", "CSS", "HTML", "XML", "Shell"]
    y-axis "Lines" 0 --> 2100
    bar [1998, 1648, 919, 539, 310, 161, 113, 55, 35]
```

Markdown is the second-largest "language" because the pipeline's behavior is written as skill instructions rather than code.

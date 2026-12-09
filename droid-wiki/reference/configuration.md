# Configuration

## Application

`src/main/resources/application.yml`:

| Property | Default | Meaning |
| --- | --- | --- |
| `spring.application.name` | `facilities-desk` | App name |
| `server.port` | `${PORT:8080}` | HTTP port; set `PORT` or `--server.port` |
| `management.endpoints.web.exposure.include` | `health,info` | Exposed actuator endpoints |
| `facilities.demo-data` | `true` | Seeds eight orders via `DemoDataLoader`; `false` starts empty |

The `Clock` bean in `src/main/java/com/example/facilities/ClockConfig.java` is always UTC. There are no profiles and no other custom properties.

## Code constants

| Constant | Value | File |
| --- | --- | --- |
| Response targets | 4h, 24h, 72h, 7d | `src/main/java/com/example/facilities/workorder/Priority.java` |
| At-risk threshold | 3/4 of the target | `src/main/java/com/example/facilities/workorder/WorkOrder.java` |
| `REOPEN_WINDOW` | 7 days | `src/main/java/com/example/facilities/workorder/WorkOrderService.java` |
| `REOPEN_WINDOW_MS` | 7 days | `src/main/resources/static/app.js` |
| ID sequence start | `WO-1001` | `src/main/java/com/example/facilities/workorder/WorkOrderRepository.java` |
| Search debounce | 200 ms | `src/main/resources/static/app.js` |

## QA

`.factory/skills/qa/config.yaml` is the single source of truth for QA. The workflow reads `imagemagick`, `video_evidence`, `droid_control.compose`, and `droid_control.plugin` from it with `awk`. See [QA automation](../systems/prd-to-pr-pipeline/qa-automation.md).

## Pipeline

| Item | Location |
| --- | --- |
| Linear team, project, states, branch naming | Fixed context table in `.factory/skills/prd-to-pr-demo/SKILL.md` |
| Orchestrated-mode project and repo | Configuration table in `.factory/skills/prd-to-pr-demo/orchestrated.md` |
| Webhook URLs and secrets | `~/.config/prd-to-pr-demo/webhooks.env` on the Droid Computer, or `$DEMO_WEBHOOKS_ENV` (read by `scripts/handoff.sh`) |
| Review model and depth | `.github/workflows/droid-review.yml` (`review_model: gpt-6.1-sol`, `review_depth: shallow`) |
| Wiki rolling branch | `WIKI_BRANCH: factory/droid-wiki` in `.github/workflows/droid-wiki-refresh.yml` |

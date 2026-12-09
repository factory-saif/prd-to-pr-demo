# Debugging

The app logs to stdout with Spring Boot's defaults and has no custom logging. Most problems are visible in the HTTP response, because every error is a problem detail with a specific `detail` message.

## Common errors

| Symptom | Cause | Fix |
| --- | --- | --- |
| `415 Unsupported Media Type` on a POST | Missing `Content-Type: application/json` | Add the header |
| `400 Malformed request` | Bad JSON, an unknown enum value in the body, or a bad query parameter | Check enum names: `URGENT`, `IN_PROGRESS`, `HVAC`, etc. |
| `409 Invalid status change` on reopen, priority, or notes | The title is shared across all workflow conflicts | Read `detail`, which names the rule |
| `409` "Use the assign action to assign WO-..." | Sent `status: ASSIGNED` | Call `/assign` |
| Counts differ from the README | Earlier actions changed in-memory data, or the seed shifted | Restart the app; compare against `DemoDataLoaderTest` |
| Due text shifts between runs | Seed data is relative to startup time | Expected |
| `Port 8080 already in use` | A stale `facilities-desk.jar` | Stop it, or set `PORT` / `--server.port` |

## Inspecting state

There is no database to query. Use the API:

```bash
curl -s localhost:8080/api/work-orders/WO-1003 | python3 -m json.tool
curl -s localhost:8080/api/work-orders/summary
curl -s localhost:8080/actuator/health
```

The `activity` array on each order is the audit trail of every change with its timestamp.

## Pipeline problems

| Symptom | Where to look |
| --- | --- |
| QA check failed with "QA did not produce a report" | The `qa-evidence-<run>` artifact and `qa-output.txt` in the workflow run |
| `droid-review` passed in seconds with nothing posted | Workflow file on the PR differs from `main`; rebase. See [Orchestrated mode](../systems/prd-to-pr-pipeline/orchestrated-mode.md) |
| QA expectations do not match the app | The QA skills describe the older six-order seed; see [Pitfalls](../background/pitfalls.md) |
| Handoff failed | `scripts/handoff.sh` prints `handoff: <stage> responded HTTP <code>` or a missing env file message; the Planner sweep retries |
| Story stuck | Look for `route:human`, an `In progress` Fix Loop under 30 minutes old, or a missing `<!-- code-review sha=... -->` comment |

See [Testing](../how-to-contribute/testing.md) to reproduce a rule failure in a unit test.

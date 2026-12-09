# Demo data

Active contributors: factory-saif

## Purpose

So the UI is never empty during a demo, `src/main/java/com/example/facilities/workorder/DemoDataLoader.java` seeds eight work orders at startup. It is an `ApplicationRunner` guarded by `@ConditionalOnProperty(name = "facilities.demo-data", havingValue = "true", matchIfMissing = true)`, so it runs unless you pass `--facilities.demo-data=false`.

## The seed

All times are relative to startup (`clock.instant()`), so due text changes between restarts.

| ID | Title | Category / priority | Created | State at startup |
| --- | --- | --- | --- | --- |
| WO-1001 | HVAC not cooling in the east wing | HVAC / Urgent | 6h ago | Assigned to Jordan Lee, overdue |
| WO-1002 | Flickering lights in conference room 4B | Electrical / High | 30h ago | Open, overdue |
| WO-1003 | Sink leaking in the north restroom | Plumbing / High | 2h ago | In progress, Priya Shah |
| WO-1004 | Badge reader offline at the loading dock | Security / Urgent | 1h ago | Open |
| WO-1005 | Freight elevator door sticking | General / Urgent | 3h15m ago | Open, at risk |
| WO-1006 | Deep clean after the town hall | Cleaning / Medium | 20h ago | Assigned to Sam Rivera |
| WO-1007 | Replace stained ceiling tile in the lobby | General / Low | 3d ago | Completed now by Alex Kim, reopenable |
| WO-1008 | Clear slow drain in the staff kitchen | Plumbing / Medium | 12d ago | Completed 10d ago by Priya Shah, outside the reopen window |

Resulting summary: total 8, active 6, overdue 2, at risk 1, urgent active 3, and by status OPEN 3, ASSIGNED 2, IN_PROGRESS 1, COMPLETED 2. `src/test/java/com/example/facilities/workorder/DemoDataLoaderTest.java` asserts these counts and that one completed order is inside the reopen window and one outside.

`WO-1008` uses the `assignAt` and `changeStatusAt` service variants to backdate its history.

## Drift in the QA skills

`.factory/skills/qa-web/SKILL.md` and `.factory/skills/qa-api/SKILL.md` still describe the original six-order seed (WO-1006 as the only completed order, Active 5, Urgent active 2). The at-risk and reopen stories added WO-1005 (freight elevator) and WO-1008, which shifted the later IDs. Treat the test file as the source of truth. See [Pitfalls](../background/pitfalls.md).

## Key source files

| File | Purpose |
| --- | --- |
| `src/main/java/com/example/facilities/workorder/DemoDataLoader.java` | Seed definitions |
| `src/main/resources/application.yml` | `facilities.demo-data: true` |
| `src/test/java/com/example/facilities/workorder/DemoDataLoaderTest.java` | Seed assertions |

# By the numbers

Data collected on 2026-12-09 at commit `7d6053e`.

## Size

| Measure | Value |
| --- | --- |
| Tracked files | 63 |
| Main Java files | 23 (919 lines) |
| Test Java files | 8 (1,998 lines) |
| Tests | 94, all passing |
| Static UI files | 3 (584 lines) |
| Skill and doc Markdown | 1,648 lines |
| Workflows | 4 (415 lines of YAML) |
| Shell scripts | 1 (`scripts/handoff.sh`, 35 lines) |
| Maven dependencies | 4 |

```mermaid
xychart-beta horizontal
    title "Lines by language"
    x-axis ["Java (tests)", "Markdown", "Java (main)", "YAML", "JavaScript", "CSS", "HTML", "XML", "Shell"]
    y-axis "Lines" 0 --> 2100
    bar [1998, 1648, 919, 539, 310, 161, 113, 55, 35]
```

Test-to-code ratio for Java is about 2.2 to 1. Markdown outweighs the main Java, because the pipeline's behavior is written as instructions.

## Activity

All 23 commits fall between 2026-10-26 and 2026-12-09.

| Month | Commits |
| --- | --- |
| Oct 2026 | 16 |
| Nov 2026 | 6 |
| Dec 2026 | 1 |

| ISO week | Commits |
| --- | --- |
| 2026-W44 | 16 |
| 2026-W48 | 4 |
| 2026-W49 | 2 |
| 2026-W50 | 1 |

Ten of the 16 October commits landed on a single day, 2026-10-26.

## Churn hotspots (last 90 days, by commits touching the file)

| File | Commits |
| --- | --- |
| `README.md` | 8 |
| `src/main/java/com/example/facilities/workorder/WorkOrderService.java` | 6 |
| `src/test/java/com/example/facilities/workorder/WorkOrderServiceTest.java` | 6 |
| `docs/pipeline.md` | 6 |
| `.factory/skills/prd-to-pr-demo/SKILL.md` | 6 (plus 4 under its old name) |
| `src/main/java/com/example/facilities/workorder/api/WorkOrderController.java` | 5 |
| `src/main/java/com/example/facilities/workorder/WorkOrder.java` | 5 |
| `.github/workflows/droid-review.yml` | 4 |

## Bot-attributed commits

20 of 23 commits (87%) carry a `Co-authored-by: factory-droid[bot]` trailer. This counts only explicit trailers, so it is a lower bound on AI-assisted work. Six commits carry Linear story keys (SED-571, 572, 618, 619, 621, 634), meaning they came through the pipeline's Dev stage.

## Largest commits

| Commit | Change |
| --- | --- |
| `ca40edf` baseline | 35 files, +1,959 |
| `e5d23d5` install Code Review and QA | 12 files, +961 |
| `3b214cf` SED-621 priority change | 8 files, +521 |
| `bd7f2bf` SED-634 notes | 8 files, +474 |
| `0080c74` SED-618 reopen API | 8 files, +415 |

## Complexity

| Directory | Files | Avg lines per file |
| --- | --- | --- |
| `src/main/java/com/example/facilities/workorder/` | 12 | 50 |
| `src/main/java/com/example/facilities/workorder/api/` | 9 | 35 |
| `src/test/java/` | 8 | 250 |
| `.factory/skills/` | 14 | 101 |

Each feature followed the same shape: one mutator on `WorkOrder`, one service method, one request record, one endpoint, and a new MockMvc test class.

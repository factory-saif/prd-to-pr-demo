# Testing

`mvn --batch-mode test` runs 94 tests in about 30 seconds including Maven startup (Dec 2026). All use JUnit 5 and AssertJ from `spring-boot-starter-test`; HTTP tests use MockMvc against a full Spring context.

## Suites

| Class | Tests | Kind | Covers |
| --- | --- | --- | --- |
| `src/test/java/com/example/facilities/workorder/WorkOrderServiceTest.java` | 45 (incl. 8 parameterized cases) | Plain JUnit, no Spring | All service rules |
| `src/test/java/com/example/facilities/workorder/DemoDataLoaderTest.java` | 2 | `@SpringBootTest` | Seed counts and reopen window split |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderApiTest.java` | 10 | MockMvc | Create, validation, lifecycle, filters, summary, UI and health served |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderAtRiskApiTest.java` | 4 | MockMvc | At-risk boundaries, filter, summary |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderReopenApiTest.java` | 10 | MockMvc | Reopen window, effects, errors |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderPriorityApiTest.java` | 12 | MockMvc | Due-time recalculation, strict enum, errors |
| `src/test/java/com/example/facilities/workorder/api/WorkOrderNotesApiTest.java` | 11 | MockMvc | Validation, closed orders, ordering, note count |

Test code is about 2,000 lines against about 900 lines of main Java.

## Controlling time

`src/test/java/com/example/facilities/workorder/MutableClock.java` is a `Clock` subclass with `advance(Duration)`. Service tests construct `new WorkOrderService(new WorkOrderRepository(), clock)` directly. API tests replace the `Clock` bean with a `MutableClock` so they can create an order, advance three hours, and assert `atRisk`. Never use `Thread.sleep` or `Instant.now()` in tests.

## Patterns

- Method names are sentences describing the rule: `reopenIsAllowedAtExactlySevenDaysAndRejectedOneSecondLater`.
- Each feature has boundary tests (exactly 500 characters, exactly 7 days, exactly at `dueAt`).
- Error tests assert the status code, the problem `title`, and the field in `errors`.
- Every feature story added service tests and a new MockMvc class, which is the template to follow.

## Running a subset

```bash
mvn --batch-mode test -Dtest=WorkOrderReopenApiTest
mvn --batch-mode test -Dtest='WorkOrderServiceTest#reopen*'
```

Reports land in `target/surefire-reports/`.

## Functional QA

Browser and HTTP QA is separate from these tests and runs per PR; see [QA automation](../systems/prd-to-pr-pipeline/qa-automation.md).

# Patterns and conventions

The codebase is small and consistent. New code, including code written by the Dev agent, is expected to follow these patterns (`.factory/skills/prd-to-pr-demo/stages/dev.md` step 5 says so explicitly).

## Package layout

- Domain types, the service, the repository, and seed data live in `com.example.facilities.workorder`.
- Anything HTTP-specific (request/response records, the controller, error mapping) lives in `com.example.facilities.workorder.api`.
- Mutators on `WorkOrder` (`assignTo`, `moveTo`, `reopen`, `changePriority`, `addNote`) are package-private, so only `WorkOrderService` can change an order. The repository methods are package-private for the same reason.

## Layer responsibilities

| Concern | Where it goes | Example |
| --- | --- | --- |
| Field shape and length | Bean Validation on a request record | `@NotBlank @Size(max = 500) String reason` in `src/main/java/com/example/facilities/workorder/api/ReopenRequest.java` |
| Business rules that need state | `WorkOrderService`, throwing `InvalidTransitionException` | Closed-order checks, the 7-day reopen window |
| State change plus activity message | A package-private method on `WorkOrder` that ends with `touch(at, message)` | `WorkOrder.changePriority` |
| Derived flags | Computed at read time from the clock, never stored | `isOverdueAt`, `isAtRiskAt` |
| Response shape | `WorkOrderResponse.from(...)` | Adding a field means adding it here and to the README table |

## Records and enums

- Requests, responses, filters, summaries, and activity entries are Java records.
- Enums carry their own behavior: `Priority` has `displayName` and `responseTarget`; `Status` has the transition table, `isClosed()`, and `nextStatuses()`.
- Display names are sentence case ("In progress"). Activity messages use display names, for example `Status changed from Assigned to In progress`.

## Time

Never call `Instant.now()`. Inject `java.time.Clock` (the bean in `src/main/java/com/example/facilities/ClockConfig.java`) and read `clock.instant()`. The service exposes `*At` variants (`createAt`, `assignAt`, `changeStatusAt`) that take an explicit time, used by `DemoDataLoader` to backdate seed data. Tests swap in `src/test/java/com/example/facilities/workorder/MutableClock.java`.

## Concurrency

Every mutating service method is `synchronized`, and it reads the clock inside the lock. The comment on `WorkOrderService.assign` explains why: reading the time outside the monitor could let a later timestamp land before an earlier one. A test (`assignAndChangeStatusReadTheClockWhileHoldingTheServiceLock` in `WorkOrderServiceTest`) checks this. See [Pitfalls](../background/pitfalls.md) for what reads are not protected.

## Errors

| Exception / cause | HTTP | Title |
| --- | --- | --- |
| `WorkOrderNotFoundException` | 404 | Work order not found |
| `InvalidTransitionException` | 409 | Invalid status change (used for every workflow conflict, including reopen, priority, and notes) |
| `MethodArgumentNotValidException` | 400 | Validation failed, plus an `errors` map with the first message per field |
| `HttpMessageNotReadableException` | 400 | Malformed request (bad JSON or unknown enum value) |
| `MethodArgumentTypeMismatchException` | 400 | Malformed request, naming the query parameter |

All handlers live in `src/main/java/com/example/facilities/workorder/api/ApiExceptionHandler.java`. Error messages are full sentences that name the ID, for example `Cannot reopen WO-1008: it was completed more than 7 days ago`.

## Text input

The service trims text before storing it (`request.title().trim()`), and `trimToNull` turns blank optional fields into `null`. Validation runs on the untrimmed value, so `@NotBlank` rejects whitespace-only input.

## Front end

`src/main/resources/static/app.js` is plain browser JavaScript with no framework and no build. It uses a tiny `el()` DOM helper, `$()` for `getElementById`, and an `api()` wrapper that turns problem details into `Error` objects with `fieldErrors`. Elements carry `data-testid` attributes that the QA skills rely on; keep them stable. See [Web UI](../systems/web-ui.md).

## Tests

Each feature gets service-level JUnit tests in `WorkOrderServiceTest` and a dedicated MockMvc class such as `WorkOrderNotesApiTest`. Test method names are full sentences (`reopenIsAllowedAtExactlySevenDaysAndRejectedOneSecondLater`). See [Testing](testing.md).

## Commits and PRs

Story PRs are titled `[<KEY>] <story title>` and commits `<KEY>: <story title>`; fix commits are `<KEY>: fix loop <n>: <summary>`. Human commits use short imperative sentences ("Pin Code Review and security review to GPT-6.1 Sol"). See [Development workflow](development-workflow.md).

## Documentation

`README.md` is the product spec. When an endpoint or behavior changes, update its API table and behavior paragraphs in the same PR.

# Design decisions

These are the decisions visible in the code and docs. Where the reasoning is not written down, the explanation is hedged.

## The app is deliberately small

`README.md` calls Facilities Desk "a small, generic facilities work-order tracker" with fictional data. Keeping it small means an agent can read the whole codebase in one session, and each story fits the Planner's "under about 300 changed lines" target in `.factory/skills/prd-to-pr-demo/stages/plan.md`.

## In-memory storage

`src/main/java/com/example/facilities/workorder/WorkOrderRepository.java` is a `ConcurrentHashMap`. There is no database to provision on a CI runner, QA can reset state by restarting, and `.factory/skills/qa/config.yaml` can declare `cleanup.strategy: none`. The cost is that data does not survive restarts and only one instance can run.

## Time is injected

`WorkOrderService` takes a `java.time.Clock`. Overdue, at-risk, and reopen rules all depend on time, and `MutableClock` lets tests hit exact boundaries ("exactly 7 days, rejected one second later"). The `*At` service variants exist so `DemoDataLoader` can build backdated history.

## Derived flags are computed, never stored

`overdue` and `atRisk` depend on the current time, so storing them would go stale. They are computed on every read against one `now` per list or summary call, which keeps the list filter and the summary count consistent (`summaryCountsTheSameOrdersAsTheAtRiskFilter`).

## Rules live on enums and one service

`Status.ALLOWED` is the single workflow table; `Priority` carries the response target. The UI reads `nextStatuses` instead of hard-coding transitions. Every mutation goes through `synchronized` service methods that read the clock inside the lock.

## Reopen and priority use a window start

Rather than overwriting `createdAt`, the reopen story introduced `windowStart`. Priority change later reused it, so "due = window start + target" holds for every path. This came from the README spec written for SED-618 and SED-621.

## Plain JavaScript UI

No framework and no bundler means the UI ships inside the jar with no Node build, and diffs stay readable for Code Review.

## Pipeline logic is versioned in the repo

`docs/pipeline.md`: "The stage logic lives in this repository, versioned with the code." Automations only name a stage; the skill file decides what happens. Changing the pipeline is a normal PR.

## Linear labels and headings as the state machine

Stages communicate through existing Linear labels and exact comment headings so that every stage can check state before acting and reruns are idempotent. The labels were reused rather than created (`63f74fc`, Oct 2026), so their meaning is defined only inside the `Demo` project.

## From babysitter to webhook chain to orchestrator

1. **PR Babysitter (Oct 2026).** `docs/pipeline.md` explains why a scheduled babysitter was used instead of looping back to Dev: automation chains could not loop, fix pushes rerun GitHub checks anyway, and one PR keeps its history.
2. **Review and QA on the Droid Computer (`023d295`, Oct 29) and webhook handoffs (`26945ad`, Nov 29).** Each stage calls the next; the Planner sweep recovers lost handoffs. The babysitter was paused.
3. **Orchestrated mode (`441acdb`, `a7026e4`, Nov 29-30).** One orchestrator owns routing; Code Review and QA moved back to GitHub Actions in a single workflow, so both results are tied to the same head SHA.

## Seeded defects

The `Experiment` label makes Dev ship one known defect that tests do not catch, so a live audience sees Code Review or QA catch it and a fix loop run. It is recorded only on the Linear story, never in the PR.

## Nothing merges automatically

Every mode stops at a human merge. `Release` and `## Ready to Merge` are signals for a person, not triggers.

See [Pitfalls](pitfalls.md) for the trade-offs these choices create.

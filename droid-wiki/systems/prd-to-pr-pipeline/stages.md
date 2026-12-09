# Stages

Active contributors: factory-saif

Each stage is one file under `.factory/skills/prd-to-pr-demo/stages/`. A caller names exactly one stage; the agent reads `SKILL.md` and that stage's file and nothing else. Every stage starts by checking Linear and GitHub state, so a duplicate wake-up does nothing.

## Overview

| Stage | Trigger | Reads | Writes | Hands off to |
| --- | --- | --- | --- | --- |
| `prd` | Issue assigned to Factory or `@Factory` mention (Linear delegation) | Issue, `README.md`, `docs/pipeline.md` | `## Structured PRD` or `## PRD Questions`, `PRD` label | none |
| `plan` | Scheduled (15 min per `SKILL.md`) | PRDs, merged PRs, story dependencies | Story sub-issues, `## Stories`, `Story` label, `Done` states | `dev` (build), or any stage from the sweep |
| `dev` | Webhook | Handoff body, plan, PRD, review/QA comments | Branch, commits, PR, `## Pull Request`, `## Fix Loop #n` | `review` |
| `review` | Webhook from dev | PR diff, plan | `<!-- code-review sha=... -->` PR comment | `qa` (Clean) or `dev` (Changes requested) |
| `qa` | Webhook from review | Branch build, diff | `<!-- qa-report sha=... -->` PR comment, labels | `dev` (FAIL) or none (Ready to Merge) |
| `babysit` | Legacy schedule, paused | Open story PRs, checks, threads | Fix commits, thread replies | none |

## prd

`.factory/skills/prd-to-pr-demo/stages/prd.md`. Runs on a shared computer without a checkout, so it clones a read-only copy into a fresh `mktemp -d` directory and deletes it afterwards. It never changes the repository. The PRD has fixed sections: Problem, Users, Outcome, Scope (API and web UI), numbered Acceptance criteria including `400`/`404`/`409` cases, Non-goals, and Risks with chosen defaults. If a product decision is missing it posts `## PRD Questions` and stops.

## plan

`.factory/skills/prd-to-pr-demo/stages/plan.md`. Four parts per run:

0. **Close out merged work.** Stories whose PR is `MERGED` move to `Done`; a parent moves to `Done` when all its stories are.
1. **A. New PRDs.** Reads the code the PRD touches and splits it into 1 to 3 stories of roughly 300 changed lines each, API before UI. Each story description starts with `## Implementation Plan` listing Parent, Goal, Acceptance criteria, Files, Tests, Depends on, and Non-goals. Stories with no dependencies get `Story` and a `build` handoff. If the parent has `Experiment`, exactly one user-visible story gets it too.
2. **B. Release waiting stories** when their dependencies are `Done`.
3. **C. Sweep for stalled handoffs.** For PRs whose head commit is over 20 minutes old, re-sends the missing review, QA, or fix handoff. At most one handoff per story per run.

## dev

`.factory/skills/prd-to-pr-demo/stages/dev.md`. Two actions from the handoff body:

- **build**: checks for an existing PR or a fresh `story/<KEY>` branch, branches from `origin/main`, implements the plan, runs `mvn --batch-mode verify` (up to three attempts), commits `<KEY>: <title>`, opens `[<KEY>] <title>`, comments `## Pull Request`, adds `Implementation`, and hands off to review.
- **fix**: confirms the story has `bug` and the PR head is still the named SHA, posts `## Fix Loop #<n>` with `Status: In progress`, fixes each blocking finding and QA FAIL row in application code, pushes without force, posts a `<!-- fix-loop n=... sha=... -->` PR comment, and hands off to review again. After 3 loops it adds `route:human`.

**Seeded defect.** When a story carries `Experiment`, Dev introduces one small user-visible defect that the unit tests do not catch, records it only in a `## Seeded Defect` Linear comment, and never mentions it in the PR. This exists so presenters can show a fix loop.

## review

`.factory/skills/prd-to-pr-demo/stages/review.md`. Runs the `review` skill on `origin/main...HEAD`, reports only high-confidence bugs, classifies P0/P1 as blocking, and posts a new (never edited) comment `<!-- code-review sha=<sha> -->` with `Result: Clean | Changes requested`. It never changes code.

## qa

`.factory/skills/prd-to-pr-demo/stages/qa.md`. Builds the jar, runs the `qa` skill against `origin/main`, and posts `<!-- qa-report sha=<sha> -->`. Its decision table: environment BLOCKED goes to `route:human`; a FAIL after 3 loops goes to `route:human`; a FAIL goes back to dev; no FAIL or BLOCKED adds `Release`, moves the story to `In Review`, and posts `## Ready to Merge`. See [QA automation](qa-automation.md).

## babysit (legacy)

`.factory/skills/prd-to-pr-demo/stages/babysit.md`. A scheduled stage that polled open story PRs and applied the first matching rule: skip if `route:human`, skip if a fix is in progress or checks are pending, `route:human` after 3 loops, fix on failures or open threads, or mark ready. It contains the GraphQL queries for reading and resolving review threads, which [orchestrated mode](orchestrated-mode.md) still references. Its check table names `qa.yml`, which was deleted in Nov 2026.

## Handoffs

```mermaid
sequenceDiagram
    participant P as plan (schedule)
    participant D as dev
    participant R as review
    participant Q as qa
    P->>D: {"action":"build","story":"SED-1"}
    D->>R: {"story","pr","sha"}
    R-->>D: {"action":"fix",...,"from":"review"}
    R->>Q: {"story","pr","sha"}
    Q-->>D: {"action":"fix",...,"from":"qa"}
```

`scripts/handoff.sh <dev|review|qa> '<json>'` reads `DEV_WEBHOOK_URL`/`_SECRET` (and the review and qa equivalents) from `~/.config/prd-to-pr-demo/webhooks.env` (overridable with `DEMO_WEBHOOKS_ENV`), sends the secret in `X-Webhook-Secret`, retries twice, and exits non-zero on a non-2xx response. Bodies always include the head SHA because Factory drops a body identical to one received in the last 10 minutes.

## Related pages

- [PRD-to-PR pipeline](index.md) for the signal table and guardrails.
- [Development workflow](../../how-to-contribute/development-workflow.md) for how humans work alongside these stages.

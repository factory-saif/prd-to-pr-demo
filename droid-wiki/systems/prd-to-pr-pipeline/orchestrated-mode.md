# Orchestrated mode

Active contributors: factory-saif

## Purpose

Orchestrated mode (also called PDLC mode) runs the same stage logic, but a workstream orchestrator starts every agent and routes every result. Agents report only to the orchestrator and never call `scripts/handoff.sh`. Code Review and QA are not agents in this mode; they run in GitHub Actions on every push, and the orchestrator reads their results from the pull request. Added in Nov 2026 (`441acdb`, `a7026e4`).

## Configuration

`.factory/skills/prd-to-pr-demo/orchestrated.md` has a Configuration table: Linear team `SED`, project `PRD to PR Demo` (matched by ID, never by name), repository `factory-saif/prd-to-pr-demo`, base branch `main`. The orchestrator can override any value in its opening message, which makes the skill reusable for other projects. Note this project differs from the `Demo` project used by the webhook chain.

## Agents

| Agent | Runs | Target | Notes |
| --- | --- | --- | --- |
| Planner | `prd` then `plan` part A only | One PRD issue key | Orchestrator decides releases and sweeps |
| Coder | `dev` "Build a new story", then fix rounds | One story key | Stays alive for the story's life; skips the handoff step |
| Code Review | `droid-review` job | Each push | Threads from `factory-droid[bot]` tagged `[P0]` to `[P3]`, sticky summary comment |
| QA | `Required functional QA` job, after `droid-review` | Each push | Sticky `<!-- qa-report -->` comment; required check |

Targets replace each stage's "Select work" listing, but every trust and idempotency check still runs on the target.

## Flow

```mermaid
flowchart TD
    O((Orchestrator)) -->|PRD key| P[Planner]
    P -->|PDLC-REPORT| O
    O -->|story key| C[Coder]
    C -->|push| GH[Droid Auto Review workflow]
    C -->|PDLC-REPORT: PR + SHA| O
    GH -->|checks, threads, QA comment| O
    O -->|findings, round < 3| C
    O -->|3 rounds or env block| H[route:human]
    O -->|review clean + QA pass| R[Release label, human merges]
```

## Verdicts

The orchestrator waits until both checks for the head SHA finish. It ties results to the SHA through `gh pr checks` and `gh run view <run-id> --json headSha`, not comment text, because the QA comment marker has no SHA.

| Verdict | Rule (abridged) |
| --- | --- |
| Review clean | `droid-review` succeeded, summary carries `<!-- droid-review-completed:v1 head=<SHA>`, no counted `[P0]`/`[P1]` thread |
| Review changes requested | At least one counted `[P0]`/`[P1]` thread |
| Review blocked | Check failed, never ran, or passed without the completed marker. Goes to `route:human` |
| QA pass | QA check succeeded and the report for this SHA has no FAIL or BLOCKED row |
| QA fail | A `:x: FAIL` row |
| QA blocked | Failed with no FAIL row. `route:human`, unless the branch itself does not build |

A **counted thread** is unresolved, not outdated, and starts with a `factory-droid` comment.

The review action skips itself (and still passes) when the workflow file on the PR differs from the default branch's. `orchestrated.md` calls this out; rebasing on `main` fixes it.

## Fix rounds and reports

Fix rounds go back to the same Coder session with thread IDs and FAIL rows. The Coder fetches, confirms `origin/story/<KEY>` is at the named SHA, fixes, pushes, then replies to and resolves each fixed thread using the GraphQL mutation in `stages/babysit.md`. Every agent ends with:

```text
PDLC-REPORT
stage: prd|plan|dev|fix
target: <SED key or PR number>
head_sha: <sha or ->
result: done|blocked|failed
links: <URLs>
notes: <one line>
```

## Running the demo

`docs/orchestrated.md` lists the start and reset steps: keep the old `Demo · ...` automations paused, keep `Droid Auto Review` on and `Droid Tag` off, file a `Todo` issue (add `Experiment` for a fix loop), and unpause the wake-up automation. Reset by pausing it, closing PRs and deleting `story/*` branches, archiving the issues, and clearing the issue from the orchestrator's `pdlc/state.json`.

## Key source files

| File | Purpose |
| --- | --- |
| `.factory/skills/prd-to-pr-demo/orchestrated.md` | Overrides, verdicts, report format |
| `docs/orchestrated.md` | Presenter guide |
| `.github/workflows/droid-review.yml` | The two GitHub jobs this mode reads |

See [Deployment](../../deployment.md) for the workflow mechanics and [Stages](stages.md) for the underlying stage files.

# Orchestrated mode (PDLC)

A second way to run the same pipeline. A workstream orchestrator watches
Linear and GitHub, starts one agent per step, and routes each result. Agents
report only to the orchestrator; they never hand off to each other. Code
Review and QA are not agents here: they run as GitHub Actions on every push,
and the orchestrator reads their results from the pull request. Findings go
back to the same Coder agent, at most 3 fix rounds per story. A human merges.

The stage logic is unchanged. Agents load the `prd-to-pr-demo` skill and
apply the overrides in `.factory/skills/prd-to-pr-demo/orchestrated.md`. The
Linear project, team, and repository come from the Configuration table at
the top of that file, or from the orchestrator's opening message.

```mermaid
flowchart TD
    H[Human creates top-level Todo issue<br/>in the configured project] --> O
    O((Orchestrator))
    O -->|PRD key| P[Planner<br/>prd + plan]
    P -->|PDLC-REPORT| O
    O -->|story key| C[Coder<br/>one per story]
    C -->|push| GH
    C -->|PDLC-REPORT: PR + SHA| O
    subgraph GH [GitHub Actions: Droid Auto Review workflow]
        R[droid-review job<br/>review threads] --> Q[Required functional QA job<br/>sticky qa-report comment]
    end
    GH -->|orchestrator reads checks,<br/>threads, QA report| O
    O -->|findings, round under 3| C
    O -->|3 rounds or env block| HU[route:human]
    O -->|review clean + QA pass:<br/>Release label| M[Human merges]
```

## Agents

| Agent | Stage | Target | Writes |
| --- | --- | --- | --- |
| Planner | `prd`, then `plan` | PRD key | `## Structured PRD`, stories, `## Stories` |
| Coder | `dev`, then fix rounds | Story key | Branch, PR, `## Pull Request`, `## Fix Loop #n` |
| Code Review | GitHub Actions job `droid-review` | Each push | Review threads from `factory-droid[bot]` (`[P0]` to `[P3]`), summary comment |
| QA | GitHub Actions job `Required functional QA`, after `droid-review` | Each push | Sticky `<!-- qa-report -->` comment, required check |

Every agent ends with a `PDLC-REPORT` block. The orchestrator checks Linear
and GitHub before acting on it. It decides review and QA verdicts from the
checks and threads on the head SHA, using the rules in the skill's
`orchestrated.md` "Verdicts" section. The Coder replies to and resolves each
review thread it fixes.

## Start the demo

1. Keep the old `Demo · ...` automations paused. Keep the `Droid Auto Review`
   workflow enabled and `Droid Tag` disabled.
2. Create a top-level issue in the configured Linear project and team,
   state `Todo`. A plain-language request is enough. Add `Experiment` to see a
   fix loop.
3. Unpause the orchestrator's wake-up automation. On its next run it picks up
   the issue and starts a Planner.

## Reset

1. Pause the wake-up automation.
2. Close the demo pull requests on GitHub and delete their `story/*`
   branches.
3. In Linear, cancel or archive the demo issue and its stories.
4. Clear the issue's entries from the orchestrator's `pdlc/state.json`.

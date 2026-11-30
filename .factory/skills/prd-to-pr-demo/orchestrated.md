# Orchestrated mode (PDLC)

Read this file only when the caller says it is the PDLC orchestrator. It
overrides `SKILL.md` and the stage files where they differ. Everything not
named here applies unchanged, including every idempotency and trust check.

In this mode a workstream orchestrator starts every agent, and every agent
reports back to it. Agents never hand work to each other.

## Configuration

| Item | Value |
| --- | --- |
| Linear team key | `SED` |
| Linear project name | `PRD to PR Demo` |
| Linear project ID | `275f8294-af82-438e-91f3-787caa3efd90` |
| Repository | `factory-saif/prd-to-pr-demo` |
| Base branch | `main` |

The orchestrator may pass any of these in its opening message. Those values
override this table for the run, so the same skill works for any project.

"The configured project" below means the project in this table, or the one
the orchestrator passed. Use its ID in every project filter and every project
check, wherever a stage file says `Demo`. Match by ID, never by name.

## Target, not selection

The caller names one stage and one target:

| Stage | Target |
| --- | --- |
| `prd` then `plan` | One PRD issue key |
| `dev` | One story key |
| `fix` | One story key and the PR head SHA to fix |

Skip the stage's "Select work" listing and act only on that target. Still run
every check the listing would have run on it: project, trusted signals,
`route:human`, existing PR. If a check says skip, do not
act; report `blocked` with the reason. If the PR head SHA is not the one
named, stop and report it.

## Agents

| Agent | What it does |
| --- | --- |
| Planner | Runs `stages/prd.md` then `stages/plan.md` back to back on the named issue, in one session. No Linear delegation is needed. PRD intake is a top-level issue in the configured project in `Todo`. In `plan`, run only part A for that issue; skip parts B and C (the orchestrator decides releases and sweeps) |
| Coder | Runs `stages/dev.md` "Build a new story" for the named story and stays alive for the story's life. Takes no other story. Skips step 13: it makes no handoff |

The orchestrator starts no Code Review or QA agent. `stages/review.md` and
`stages/qa.md` stay in the repository but are unused in this mode. Code Review
and QA run as GitHub Actions on every push to the pull request, and the
orchestrator reads their results from the PR.

No agent calls `scripts/handoff.sh` in this mode. Every agent reports to the
orchestrator instead.

## Code Review and QA on GitHub

One workflow, `.github/workflows/droid-review.yml` ("Droid Auto Review"),
runs on each push to a pull request. Its `droid-review` job runs Droid Auto
Review. Its `Required functional QA` job starts only after `droid-review`
succeeds on the same run, so both results belong to the same head SHA. A newer
push cancels the older run.

What each job writes:

| Job | Check name | Writes |
| --- | --- | --- |
| `droid-review` | `droid-review` | Inline review threads from `factory-droid[bot]`, each starting with `[P0]` to `[P3]`. One sticky summary comment from `factory-droid[bot]` whose first line is `<!-- droid-review-summary:v1 -->`, edited on every run. When a run finishes it ends with `<!-- droid-review-completed:v1 head=<SHA> run=<run-id> attempt=<n> -->` and has a heading such as `Looks good to merge`. While a run is in progress it shows `Droid is reviewing` instead |
| `Required functional QA` | `Required functional QA` | One sticky comment from `github-actions[bot]` whose first line is `<!-- qa-report -->` (no SHA in the marker), edited on every run. It ends with a link to the workflow run. The check fails on any `:x: FAIL` or `:no_entry: BLOCKED` row, a missing report, or a failed build |

Tie results to the head SHA through the checks, not the comment text:
`gh pr checks <pr> --json name,state,link` reads the checks for the current
head, and `gh run view <run-id> --json headSha` confirms the run that wrote
the QA comment (the run ID is in its last link) is for that SHA.

The action reviews only when the workflow file on the pull request matches the
one on the default branch. Otherwise it logs `Skipping action due to workflow
validation` and the check still passes in seconds with nothing posted. Story
branches start from current `main`, so this happens only on a PR that changes
the workflow or a branch cut before a workflow change merged; rebase the
branch on `main` to fix it.

A **review thread** counts when its first comment is from `factory-droid`
(`factory-droid[bot]` in the REST API), it is unresolved, and it is not
outdated. Read threads with the GraphQL query in `stages/babysit.md`
section 2.

## Verdicts

The orchestrator decides only when both checks for the head SHA have
finished. While either is queued or running, or was cancelled by a newer
push, it waits.

| Verdict | Rule |
| --- | --- |
| Review clean | `droid-review` check is `success`, the `factory-droid[bot]` summary comment carries `<!-- droid-review-completed:v1 head=<head SHA>`, and no counted review thread has a `[P0]` or `[P1]` first line |
| Review changes requested | `droid-review` check is `success` and at least one counted thread starts with `[P0]` or `[P1]`. `[P2]` and `[P3]` threads go to the Coder too, but do not block on their own |
| Review blocked | `droid-review` check is `failure`, it never ran, or it passed but the summary comment has no `droid-review-completed:v1` marker for the head SHA (the action skipped itself, see below). QA is then `skipped`. Infrastructure problem: `route:human`, do not send to the Coder |
| QA pass | `Required functional QA` check is `success`, and the `<!-- qa-report -->` comment comes from a run for this SHA and has no `:x: FAIL` or `:no_entry: BLOCKED` row |
| QA fail | The report for this SHA has at least one `:x: FAIL` row |
| QA blocked | The check failed with no FAIL row: a `:no_entry: BLOCKED` row, the text `QA did not produce a report`, or a build failure. Treat as environmental: `route:human`, do not send to the Coder, unless the log shows the branch itself does not build, which goes to the Coder as a fix |

Ready to merge means review clean and QA pass on the same head SHA. The
orchestrator then removes `bug`, adds `Release`, moves the story to
`In Review`, and posts `## Ready to Merge` on the story, as `stages/qa.md`
row 3 describes. On review changes requested or QA fail it adds `bug`, removes
`Release`, and starts a fix round. After 3 Fix Loops it adds `route:human`
instead.

## Fix rounds

A fix round arrives at the same Coder session as a message from the
orchestrator naming the story, the PR, the head SHA, and the findings: the
review thread IDs and URLs and the QA FAIL rows. The Coder:

1. Follows `stages/dev.md` "Fix a returned story" steps 1 to 9 for that story
   only, with the changes below.
2. May reuse its own private clone. Run `git fetch origin` first and confirm
   `origin/story/<KEY>` is at the named SHA before changing anything.
3. In step 5, reads the counted review threads and the `<!-- qa-report -->`
   comment instead of `<!-- code-review sha=... -->` and
   `<!-- qa-report sha=... -->`.
4. After pushing, replies to and resolves each review thread it fixed, as
   `stages/babysit.md` section 4 steps 5 and 8 describe. A finding it judges
   incorrect gets a `No change:` reply and stays unresolved.
5. Still posts and updates `## Fix Loop #<n>`, and still stops at 3 loops with
   `route:human`. Skips step 10: no handoff. The push reruns the workflow.
6. Reports with `stage: fix` and the new head SHA.
## Report

End every run with this block as the last thing in the turn, and send the same
block to the orchestrator with `SendMessage`:

```
PDLC-REPORT
stage: prd|plan|dev|fix
target: <SED key or PR number>
head_sha: <sha or ->
result: done|blocked|failed
links: <Linear/PR/comment URLs>
notes: <one line>
```

The Planner sends one report for `plan` (or for `prd` when it stops there,
for example after `## PRD Questions`).

## Rules

- Never merge. Never touch a pull request other than the target.
- Never mention `@droid` in any GitHub text.
- Work in a fresh clone under a new `mktemp -d` directory. Never use a
  checkout another session might use.

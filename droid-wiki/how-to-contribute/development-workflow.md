# Development workflow

The repository is trunk-based on `main`. Every change, human or agent, goes through a pull request; history shows 21 squash-merged PRs and two direct commits (the baseline `ca40edf` and `fb2be53`, both Oct 2026).

## The cycle

```mermaid
graph LR
    B[Branch from main] --> C[Code + tests]
    C --> V[mvn --batch-mode verify]
    V --> P[Open PR]
    P --> CI[ci.yml: Build and test]
    P --> DR[droid-review.yml: review then QA]
    DR -->|findings| C
    CI --> M[Human merge]
    DR --> M
```

## Branches and naming

| Who | Branch | Commit message | PR title |
| --- | --- | --- | --- |
| Dev agent | `story/<KEY>` | `<KEY>: <story title>` | `[<KEY>] <story title>` |
| Dev agent fixes | same branch | `<KEY>: fix loop <n>: <summary>` | unchanged |
| Humans | any | Short imperative sentence, sometimes a `docs:` or `ci:` prefix | same |

Agent fixes always push without force; review threads and the QA report stay attached to one PR.

## Checks on every PR

| Check | Workflow | What it does |
| --- | --- | --- |
| Build, unit tests, and container | `.github/workflows/ci.yml` | `mvn --batch-mode verify`, then `docker build` |
| `droid-review` | `.github/workflows/droid-review.yml` | Droid Auto Review plus security review; posts threads |
| Required functional QA | `.github/workflows/droid-review.yml` | Runs the `qa` skill against the branch; sticky report comment |

Draft PRs skip review. Fork PRs skip QA because they get no secrets. A new push cancels the in-flight run for the same PR.

## Things to avoid

- Writing `@droid` in a PR, issue, or comment. `.github/workflows/droid.yml` ("Droid Tag") reacts to it.
- Changing `.github/workflows/droid-review.yml` in a PR and expecting a review: the action skips itself when the workflow differs from `main`'s copy.
- Pushing to `main` or merging story PRs with automation.

See [Tooling](tooling.md) for the workflows in detail and [Testing](testing.md) for what `verify` runs.

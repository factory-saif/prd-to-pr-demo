# How to contribute

Contributions come from two directions: humans editing the app or the pipeline, and Factory agents building Linear stories. Both follow the same rules.

## Picking up work

- **Product changes** start as a Linear issue in the `Demo` project (or the `PRD to PR Demo` project in orchestrated mode). The pipeline writes the PRD and stories; see [PRD-to-PR pipeline](../systems/prd-to-pr-pipeline/index.md).
- **Pipeline and infrastructure changes** (skills, workflows, docs) are made by hand on a branch and merged through a PR. Most of the git history is this kind of change.

## Definition of done

1. `mvn --batch-mode verify` passes. Never skip, delete, or weaken a test.
2. New behavior has service tests in `WorkOrderServiceTest` and HTTP tests in a MockMvc class.
3. `README.md` reflects any API or behavior change.
4. If the change is user-visible, the QA flow menus in `.factory/skills/qa-web/SKILL.md` or `.factory/skills/qa-api/SKILL.md` reflect it.
5. The PR passes `Build and test`, `droid-review`, and `Required functional QA`.
6. A human merges. Nothing merges automatically.

## Pages in this section

- [Development workflow](development-workflow.md): branches, commits, PRs, and checks.
- [Testing](testing.md): JUnit and MockMvc suites, `MutableClock`.
- [Debugging](debugging.md): common errors and how to diagnose them.
- [Patterns and conventions](patterns-and-conventions.md): layering, time, errors, UI style.
- [Tooling](tooling.md): Maven, Docker, workflows, Factory skills.

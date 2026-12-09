# Tooling

## Build

| Tool | Config | Notes |
| --- | --- | --- |
| Maven | `pom.xml` | Parent `spring-boot-starter-parent` 3.3.5, Java release 21, final jar `target/facilities-desk.jar` via `spring-boot-maven-plugin` |
| Docker | `Dockerfile`, `.dockerignore` | Two-stage build; `.dockerignore` excludes `.git`, `.github`, `.factory`, `docs`, and Markdown |

There is no linter, formatter, or static-analysis plugin configured, and no JavaScript tooling: the UI ships as written.

## GitHub Actions

| Workflow | Name | Trigger | Purpose |
| --- | --- | --- | --- |
| `.github/workflows/ci.yml` | Build and test | PRs, pushes to `main` | `mvn --batch-mode verify` and `docker build`, 15-minute timeout |
| `.github/workflows/droid-review.yml` | Droid Auto Review | PR opened, synchronize, ready_for_review, reopened; manual | `droid-review` job (`Factory-AI/droid-action@main`, `review_depth: shallow`, model `gpt-6.1-sol`, security review on), then `Required functional QA` |
| `.github/workflows/droid.yml` | Droid Tag | Comments, issues, PRs mentioning `@droid` | Runs Droid on demand. `docs/orchestrated.md` says to keep it disabled during the demo |
| `.github/workflows/droid-wiki-refresh.yml` | Droid Wiki Refresh | Pushes to `main` | Runs `/wiki`, then opens or updates a `docs: refresh wiki` PR from branch `factory/droid-wiki` |

The wiki refresh workflow splits generation (read-only) from publishing (write permissions) so the agent that reads the repository cannot push. It restores `droid-wiki/` from the rolling branch so refreshes can be incremental.

## Factory configuration

- `.factory/settings.json` registers the `Factory-AI/factory-plugins` marketplace and enables `droid-control@factory-plugins`, which `qa-web` uses to drive the browser.
- `.factory/skills/` holds the pipeline and QA skills; see [PRD-to-PR pipeline](../systems/prd-to-pr-pipeline/index.md).
- `scripts/handoff.sh` is the only script; it calls stage webhooks.

## Secrets

| Secret | Used by |
| --- | --- |
| `FACTORY_API_KEY` | All Droid workflows |
| `QA_EVIDENCE_TOKEN` | QA video upload (classic PAT with `repo` scope) |
| `FACTORY_WIKI_PR_TOKEN` | Optional, wiki PR creation; falls back to `GITHUB_TOKEN` |

See [Deployment](../deployment.md) and [Security](../security.md).

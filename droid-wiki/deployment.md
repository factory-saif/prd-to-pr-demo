# Deployment

Facilities Desk has no hosted environment in this repository. There are no preview deployments, no infrastructure-as-code, and no release workflow. "Deploying" means building the container image; QA always runs the branch locally on the CI runner.

## Container image

`Dockerfile`:

1. `maven:3.9.9-eclipse-temurin-21` copies `pom.xml`, runs `dependency:go-offline` (cached layer), copies `src`, and runs `mvn package -DskipTests`.
2. `eclipse-temurin:21-jre` creates system user `app` (UID 10001), copies `target/facilities-desk.jar` to `/app/app.jar`, exposes 8080, and runs `java -jar app.jar` as `app`.

`.github/workflows/ci.yml` builds this image as `facilities-desk:<sha>` on every PR and push to `main`, but does not push it to a registry.

## Runtime configuration

| Setting | Default | How to change |
| --- | --- | --- |
| Port | 8080 | `PORT` env var or `--server.port` |
| Sample data | on | `--facilities.demo-data=false` or `FACILITIES_DEMODATA=false` (Spring relaxed binding) |
| Health | `/actuator/health` | |

State is in memory and is lost on restart, so only a single instance makes sense. See [Configuration](reference/configuration.md).

## Where things run

```mermaid
graph TD
    subgraph GitHub Actions
        CI[ci.yml: verify + docker build]
        DR[droid-review.yml: review, then QA on localhost:8080]
        WK[droid-wiki-refresh.yml]
    end
    subgraph Droid Computer
        WH[dev / review / qa webhook automations]
        PL[Planner schedule]
    end
    LN[Linear] --> PL
    PL --> WH
    WH -->|git push story/KEY| GH[(GitHub repo)]
    GH --> CI
    GH --> DR
```

The Droid Computer holds `~/.config/prd-to-pr-demo/webhooks.env`; none of those values are in the repository. See [PRD-to-PR pipeline](systems/prd-to-pr-pipeline/index.md).

## Rollback

There is nothing deployed to roll back. To undo a merged change, revert the commit on `main` through a PR.

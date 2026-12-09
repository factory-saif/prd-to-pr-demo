# Dependencies

## Maven

`pom.xml` declares four dependencies, all versioned by `spring-boot-starter-parent` 3.3.5:

| Artifact | Scope | Used for |
| --- | --- | --- |
| `spring-boot-starter-web` | compile | MVC controller, Jackson, embedded Tomcat, static resources |
| `spring-boot-starter-validation` | compile | Bean Validation on request records |
| `spring-boot-starter-actuator` | compile | `/actuator/health`, `/actuator/info` |
| `spring-boot-starter-test` | test | JUnit 5, AssertJ, MockMvc |

Plugin: `spring-boot-maven-plugin` for the executable jar.

## Container images

| Image | Stage |
| --- | --- |
| `maven:3.9.9-eclipse-temurin-21` | Build |
| `eclipse-temurin:21-jre` | Runtime |

## GitHub Actions

| Action | Version | Workflows |
| --- | --- | --- |
| `actions/checkout` | v4, v5 | All |
| `actions/setup-java` | v4 (Temurin 21, Maven cache) | `ci.yml`, `droid-review.yml` |
| `actions/setup-node` | v4 (Node 22) | `droid-review.yml` |
| `actions/upload-artifact` / `download-artifact` | v4 | `droid-review.yml`, `droid-wiki-refresh.yml` |
| `actions/github-script` | v7 | `droid-review.yml` (sticky QA comment) |
| `Factory-AI/droid-action` | `@main` | `droid-review.yml`, `droid.yml` |
| `peter-evans/create-pull-request` | pinned SHA (v8.1.1) | `droid-wiki-refresh.yml` |

## Tools installed at QA time

The Droid CLI (`curl -fsSL https://app.factory.ai/cli | sh`), the `droid-control@factory-plugins` plugin, `agent-browser` from npm with Chrome, and ImageMagick (and ffmpeg when video is on).

## External services

| Service | Used by |
| --- | --- |
| Linear | All pipeline stages via the Linear connector |
| GitHub | `gh` CLI, Actions, user-attachments upload for QA video |
| Factory | Automations, webhooks, `FACTORY_API_KEY` |

The running app has no external dependencies. See [Tooling](../how-to-contribute/tooling.md).

# Getting started

This page covers building, testing, and running Facilities Desk on a laptop or in Docker.

## Prerequisites

| Tool | Version | Notes |
| --- | --- | --- |
| Java | 21 or newer | `pom.xml` sets `maven.compiler.release` to 21. The build also works on newer JDKs |
| Maven | 3.8+ | No Maven wrapper is checked in |
| Docker | Any recent | Optional, for the container image |

No database, message broker, or credentials are needed.

## Build and test

```bash
mvn --batch-mode test      # 94 tests: JUnit service tests and MockMvc API tests
mvn --batch-mode verify    # what CI runs (.github/workflows/ci.yml)
mvn --batch-mode -q package -DskipTests   # builds target/facilities-desk.jar
```

The jar name comes from `<finalName>facilities-desk</finalName>` in `pom.xml`. See [Testing](../how-to-contribute/testing.md) for how the suites are organized.

## Run

```bash
mvn spring-boot:run                       # http://localhost:8080
java -jar target/facilities-desk.jar      # same, from the packaged jar
java -jar target/facilities-desk.jar --facilities.demo-data=false   # start empty
PORT=9090 java -jar target/facilities-desk.jar                     # change port
```

`src/main/resources/application.yml` reads the port from `PORT` (default 8080) and turns sample data on with `facilities.demo-data: true`. Open `http://localhost:8080/` for the UI and `http://localhost:8080/actuator/health` for the health check.

## Docker

```bash
docker build -t facilities-desk .
docker run --rm -p 8080:8080 facilities-desk
```

The `Dockerfile` is a two-stage build: `maven:3.9.9-eclipse-temurin-21` packages the jar, then `eclipse-temurin:21-jre` runs it as the non-root user `app` (UID 10001). See [Deployment](../deployment.md).

## First things to try

1. Open the UI. You should see eight sample orders and the summary cards Active 6, Overdue 2, At risk 1, Urgent active 3, Completed 2.
2. Click `WO-1002` (Open, overdue) and assign a technician.
3. Call the API directly:

```bash
curl -s localhost:8080/api/work-orders/summary
curl -s 'localhost:8080/api/work-orders?atRisk=true'
curl -s -X POST localhost:8080/api/work-orders/WO-1007/reopen \
  -H 'Content-Type: application/json' -d '{"reason":"Tile stained again"}'
```

Sample data is created relative to the start time, so due times shift each restart. See [Demo data](../features/demo-data.md).

## Next steps

- [Development workflow](../how-to-contribute/development-workflow.md) for the branch and PR cycle.
- [Patterns and conventions](../how-to-contribute/patterns-and-conventions.md) before changing code.

# Facilities Desk overview

Facilities Desk is a small Spring Boot work-order tracker for facilities teams. It exists mainly as the target repository for a Factory "PRD-to-PR" demo, where Factory agents take a Linear issue all the way to a reviewed, QA-verified pull request without human steps until the merge.

The repository therefore has two halves that are worth understanding separately:

1. **The application.** A Java 21 / Spring Boot 3.3 service with an in-memory store, a REST API under `/api/work-orders`, and a single-page web UI written in plain JavaScript with no build step. See [Work-order domain](../systems/work-order-domain.md), [Web UI](../systems/web-ui.md), and the [API](../api/index.md).
2. **The agent pipeline.** Skills under `.factory/skills/` and GitHub Actions under `.github/workflows/` that turn a Linear request into a PRD, stories, a pull request, a code review, and a functional QA report. See [PRD-to-PR pipeline](../systems/prd-to-pr-pipeline/index.md).

## What the app does

Coordinators log work orders (HVAC, electrical, plumbing, cleaning, security, general), assign technicians, and move orders through a fixed status workflow. Each order has a due time derived from its priority's response target (Urgent 4h, High 24h, Medium 72h, Low 7d). The app flags orders as **overdue** after the due time and **at risk** during the last quarter of the response window. Completed orders can be reopened within 7 days, active orders can have their priority changed, and coordinators can add notes.

All data lives in memory and is reseeded with eight sample work orders at startup (`src/main/java/com/example/facilities/workorder/DemoDataLoader.java`).

## Who uses it

- **Presenters** running the PRD-to-PR demo, who file a Linear issue and watch the pipeline work.
- **Factory agents** (PRD, Planner, Dev, Code Review, QA) that read and change this repository through the skills in `.factory/skills/`.
- **Developers** extending the demo app or the pipeline instructions.

## Quick links

| Topic | Page |
| --- | --- |
| How the pieces fit together | [Architecture](architecture.md) |
| Build, test, and run locally | [Getting started](getting-started.md) |
| Terms like "at risk", "Fix Loop", "signal comment" | [Glossary](glossary.md) |
| Every endpoint and error code | [API](../api/index.md) |
| Features one by one | [Features](../features/index.md) |
| How the agent pipeline works | [PRD-to-PR pipeline](../systems/prd-to-pr-pipeline/index.md) |
| Known doc drift and gotchas | [Pitfalls](../background/pitfalls.md) |

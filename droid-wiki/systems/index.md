# Systems

The repository has two groups of systems: the application itself, and the agent pipeline that changes it.

| System | Page | Source |
| --- | --- | --- |
| Work-order domain and service | [Work-order domain](work-order-domain.md) | `src/main/java/com/example/facilities/workorder/` |
| Web UI | [Web UI](web-ui.md) | `src/main/resources/static/` |
| PRD-to-PR pipeline | [PRD-to-PR pipeline](prd-to-pr-pipeline/index.md) | `.factory/skills/prd-to-pr-demo/`, `scripts/handoff.sh`, `.github/workflows/` |
| Functional QA automation | [QA automation](prd-to-pr-pipeline/qa-automation.md) | `.factory/skills/qa*/`, `.github/workflows/droid-review.yml` |

The HTTP layer is documented under [API](../api/index.md), and the individual behaviors (workflow, reopen, notes, and so on) under [Features](../features/index.md).

# Features

User-visible behaviors of Facilities Desk. Each one is implemented across the domain service, the API, and (for most) the web UI. Most features after the baseline were built by the pipeline itself from Linear stories; the story key is listed where one exists.

| Feature | API | Web UI | Story | Page |
| --- | --- | --- | --- | --- |
| Status workflow and assignment | Yes | Yes | baseline (Oct 2026) | [Status workflow](status-workflow.md) |
| Response targets, overdue, at risk | Yes | Yes | baseline, SED-571/572 | [Response targets](response-targets.md) |
| Search and filters | Yes | Yes | baseline, SED-571/572 | [Search and filters](search-and-filters.md) |
| Reopen completed orders | Yes | Yes | SED-618/619 | [Reopen](reopen.md) |
| Priority change | Yes | No | SED-621 | [Priority change](priority-change.md) |
| Notes | Yes | Activity only | SED-634 | [Notes](notes.md) |
| Sample data at startup | n/a | n/a | baseline | [Demo data](demo-data.md) |

The domain mechanics behind all of these are on [Work-order domain](../systems/work-order-domain.md).

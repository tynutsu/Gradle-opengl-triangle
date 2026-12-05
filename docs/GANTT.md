# Overall Gantt

## Forecast assumptions

- Baseline: Week 0 began on 2026-11-21 (two weeks before this snapshot); current snapshot is Week 2 on 2026-12-05.
- Capacity: 50 story points per week, supplied by the project owner.
- The forecast serializes phase milestones in roadmap order. It is a planning scenario, not a commitment or an issue-level critical-path calculation; individual dependencies in [ACTION_PLAN.md](./ACTION_PLAN.md) still govern when work can start.
- Estimates include all 50 roadmap issues: 507 non-spike points and 20 spike points, 527 total. Seven closed issues account for 76 points; 451 points remain.
- At 50 points per week, remaining work takes 9.02 weeks from Week 2, for a projected finish at Week 11.02. This assumes capacity is sustained and does not model parallel work, holidays, or re-estimation.
- GitHub milestone progress counts assigned issues and pull requests separately. This chart uses issue story points only to avoid double-counting PRs.
- No GitHub milestone due dates are set by this forecast.

## Phase schedule

The bars use a relative week scale. For open milestones, each `#` is approximately 0.1 week; the exact start and end are shown beside the bar. Completed milestones are marked as complete by the current Week 2 snapshot; their historical start dates are not inferred.

### GitHub-rendered chart

GitHub renders this Mermaid Gantt when viewing the Markdown file. Week 0 is anchored to 2026-11-21; the chart uses calendar dates on its axis and treats a week as seven days.

```mermaid
gantt
    title Game Engine Roadmap - 50 SP/week, forecast
    dateFormat YYYY-MM-DD
    axisFormat %b %d
    section Complete as of Week 2 (76 SP)
    Phase 0 (5 SP) :done, milestone, p0, 2026-12-05, 0d
    Phase 1 (8 SP) :done, milestone, p1, 2026-12-05, 0d
    Phase 11a (13 SP) :done, milestone, p11a, 2026-12-05, 0d
    Phase 2A (16 SP) :done, milestone, p2a, 2026-12-05, 0d
    Phase 2B (34 SP) :done, milestone, p2b, 2026-12-05, 0d
    section Forecast from Week 2 (451 SP)
    Phase 2C (8 SP) :p2c, 2026-12-05, 1.12d
    Phase 3a (13 SP) :p3a, after p2c, 1.82d
    Phase 3b (13 SP) :p3b, after p3a, 1.82d
    Phase 3c (8 SP) :p3c, after p3b, 1.12d
    Phase 4 (13 SP) :p4, after p3c, 1.82d
    Phase 5 (13 SP) :p5, after p4, 1.82d
    Phase 6 (8 SP) :p6, after p5, 1.12d
    Phase 7 (11 SP) :p7, after p6, 1.54d
    Phase 8A (16 SP) :p8a, after p7, 2.24d
    Phase 8B (8 SP) :p8b, after p8a, 1.12d
    Phase 11b (13 SP) :p11b, after p8b, 1.82d
    Phase 9 (13 SP) :p9, after p11b, 1.82d
    Phase 10 (16 SP) :p10, after p9, 2.24d
    Phase 10a (31 SP) :p10a, after p10, 4.34d
    Phase 9a (34 SP) :p9a, after p10a, 4.76d
    Phase 12 (8 SP) :p12, after p9a, 1.12d
    Phase 13 (13 SP) :p13, after p12, 1.82d
    Phase 14 (212 SP) :p14, after p13, 29.68d
```

| Phase | GitHub issues | Estimate | Done | Relative Gantt |
|---|---:|---:|---:|---|
| Phase 0 | #10 | 5 SP | 5 SP | Complete by W2.00 |
| Phase 1 | #11 | 8 SP | 8 SP | Complete by W2.00 |
| Phase 11a | #12 | 13 SP | 13 SP | Complete by W2.00 |
| Phase 2A | #8, #13 | 16 SP | 16 SP | Complete by W2.00 |
| Phase 2B | #14, #61 | 34 SP | 34 SP | Complete by W2.00 |
| Phase 2C | #15 | 8 SP | 0 SP | W2.00 `##` W2.16 |
| Phase 3a | #16 | 13 SP | 0 SP | W2.16 `###` W2.42 |
| Phase 3b | #17 | 13 SP | 0 SP | W2.42 `###` W2.68 |
| Phase 3c | #18 | 8 SP | 0 SP | W2.68 `##` W2.84 |
| Phase 4 | #19 | 13 SP | 0 SP | W2.84 `###` W3.10 |
| Phase 5 | #20 | 13 SP | 0 SP | W3.10 `###` W3.36 |
| Phase 6 | #21 | 8 SP | 0 SP | W3.36 `##` W3.52 |
| Phase 7 | #9, #22 | 11 SP | 0 SP | W3.52 `##` W3.74 |
| Phase 8A | #7, #25 | 16 SP | 0 SP | W3.74 `###` W4.06 |
| Phase 8B | #26 | 8 SP | 0 SP | W4.06 `##` W4.22 |
| Phase 11b | #27 | 13 SP | 0 SP | W4.22 `###` W4.48 |
| Phase 9 | #28 | 13 SP | 0 SP | W4.48 `###` W4.74 |
| Phase 10 | #6, #29 | 16 SP | 0 SP | W4.74 `###` W5.06 |
| Phase 10a | #48-#50 | 31 SP | 0 SP | W5.06 `######` W5.68 |
| Phase 9a | #51-#53 | 34 SP | 0 SP | W5.68 `#######` W6.36 |
| Phase 12 | #38 | 8 SP | 0 SP | W6.36 `##` W6.52 |
| Phase 13 | #39 | 13 SP | 0 SP | W6.52 `###` W6.78 |
| Phase 14 | #23-#24, #30-#37, #40-#47, #54 | 212 SP | 0 SP | W6.78 `##########################################` W11.02 |

Phase 14 is the roadmap's deliberate catch-all label, so this phase-level view groups work that has different detailed dependencies and target milestones in the Action Plan. Its single bar is especially coarse; consult the issue dependencies before sequencing that work.

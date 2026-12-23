# Public repository review — 2026-11-14

Sanitized source/settings review (not app/workflow execution).

GitHub API: `Final` default branch, repo public. Secret scanning + push protection enabled. Default workflow tokens read-only, cannot approve PRs. Private vulnerability reporting + Dependabot security updates disabled then; no rulesets returned (proposed rules in `.github/repository-settings/`, unapplied at review). Server-side full-SHA enforcement disabled (`sha_pinning_required=false`); all actions allowed. Dependabot alert status unconfirmable via available endpoint. No paid features requested.

Only two recent runs available — no representative memory/CPU/cold-build conclusions, no worker-limit improvement claim. Gradle limits + job isolation unchanged. Ignored settings/timing receipt: `local/verification/repository-settings/review-20261114.json` (repo-root relative).

Historical local device/build evidence: [validation](../validation.md) (local-only paths labeled). No original evidence pruned. Historical passes don't validate this source revision.

## Focused settings update — 2026-11-15

Explicitly authorized: API enabled + read back private vulnerability reporting (`enabled=true`), Dependabot alerts (HTTP 204), security-update PRs (`enabled=true`, `paused=false`). Secret-scanning preserved.

Both repo JSON rulesets applied; full requested fields matched fresh API responses: **27280772** Preserve default branch history; **27280775** Preserve shared version reservations and production tags. Active, no bypass actors. Direct pushes/new tags allowed; PRs/approvals/signatures not required. Protected-history repair = temporarily change affected rule.

Default branch `Final`. Full-SHA enforcement, release immutability, broader dependency tooling not enabled. Settings observations ≠ app/runtime verification.

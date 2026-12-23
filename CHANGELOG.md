# Changelog

User-visible changes. Verification/limits: [validation](docs/validation.md).

<a id="unreleased"></a>

## Unreleased

Internal refactor (repository-review Phases 1–8): dead code/string cleanup and feature file splits; the taxonomy type picker is now inline segmented tabs instead of a dialog. No behavior, database-schema or file-format changes — updates from 0.0.13 remain in-place (same signing identity, higher version code). Tests: added SegmentedTabs UI coverage and direct BrowseFilterState/RefreshController unit tests (first hosted run still pending). CI: workflow 07 gains an optional single-batch selector; workflow 04's duplicate workflow-validation job removed (01 covers it).

## 0.0.13 — 2026-11-29

Standard release from `436022e`: universal + ARM32 + ARM64 APKs. [Validation](docs/validation.md#private-release-preparation) (package inspection); open installed-update/runtime checks in [plan](docs/plan.md#rel1--signed-apk-acceptance--p1). [Download 0.0.13](https://github.com/Hjjar-AI/Aqaqeer/releases/tag/v0.0.13)

### Public preview highlights

- Android 6.0 (API 23) preview (earlier emulator verification). Universal covers both ARM variants; `armeabi-v7a` (32-bit) / `arm64-v8a` (64-bit) for smaller downloads. Android 6–9: clipboard warning beside generated-password Copy.
- Home: search/filter pinned in chosen position, What’s new compact inline toggle when tight, admin Add beside search. Reader cards → details; editable-admin cards → Edit, long-press → bulk.
- New meds: per-section initial availability; existing-med availability saves immediately. Bulk adapts narrow/large-text; read-only badges compact height; steps/checklists expose localized a11y states.
- Session-dismissible notices/card tips; snackbars Close + finite timeouts. Home keeps completed rows during recompute (no skeletons); splash whole-logo growth + fade.
- Specific admin-error/manual-refresh feedback; automatic refresh avoids busy/offline/recent-sync, honors Telegram cooldowns.
- Duplicate checks: names/strength/form incl. spacing/digit variants. CSV: flexible delimiters/status labels/section aliases, match actions, atomic 50-row batches.
- PINs/connection passwords ≥4 digits; secure generation at issuance; same-PIN changes rejected.
- History type filtering; shortage reports all active sections; compact-card other-section availability. Bulk previews complete, smaller saved selections.
- History device-local. New backups omit History rows; restores keep current History only same-pharmacy. Demo backup exports stream via encrypted format.
- CSV import: Excel CSV-UTF-8 saving explanation for invalid encoding.
- Production: universal/ARM32/ARM64, matching signing identity/version. Hosted debug: separate permanent identity, shared version-reservation sequence.
- Release bundles: signing receipts, checksums, compressed R8 mappings. Debug publications never Latest.

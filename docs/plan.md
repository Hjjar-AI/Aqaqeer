# Remaining work

The private v1 campaign uses synthetic pharmacy data. Its target is the first public APK. [Requirements](requirements.md) define acceptance. [Validation](validation.md) records outcomes by revision.

<a id="v1--deferred-backuprestore-validation-gate--p1"></a>

## V1 — Backup/restore verification gate / P1

1. Verify the Demo backup reader and the repaired recovery fixtures using the targeted reruns below. Require per-case results. Reuse earlier compilation and runtime passes where source and fixtures still apply. [Observed results](validation.md#private-release-preparation)
2. Verify new archives omit History, valid legacy archives restore without importing it, same-pharmacy restore preserves it and confirmed different-pharmacy replacement clears it. Confirm consistent export capture, provider/close failure handling and typed-name, pending-work and History warnings.
3. Close the offline restore → review → separate publication matrix. Cover backed-up, pending and live PIN differences, repeated reauthorization, uncertain attempts and replacement lineage. Verify reminder role/day/resume/leave boundaries and fresh maintenance backup receipts. [Backup acceptance and earlier evidence](validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22)

<a id="repositoryrelease-follow-up--2026-11-14"></a>
<a id="android-6-preview--p1"></a>

## REL1 — First public APK / P1

1. With separate signing approval, use workflow 11 with `publication=artifacts` and blank `version_code`. Verify the package, permanent signer, ABI/16 KiB alignment and API 23 v1 signatures. Check the packaged launcher and splash on the supported API 23 preview and a newer emulator. [Build and signing](build.md#signed-release-apks-local-and-github)
2. On a separately authorized owned emulator, verify the minified signed APK with synthetic data. Cover backup/restore, offline `.aqz` import through the pending stage, Arabic PDF shaping and pagination, XLSX content, and focused Arabic UI.
3. Rehearse an in-place update ending at that candidate. Use two retained Standard APKs with the permanent signer and increasing codes. Compare installation identity, catalog, pending work, History and protected state. [Update procedure](build.md#installed-update-rehearsal)
4. Add the versioned changelog entry for the accepted artifact. With publication approval, distribute those verified bytes and signing receipts.

<a id="next-hosted-selections-for-this-change"></a>

## Hosted test selections

| Workflow | Inputs for the History/backup batch |
| --- | --- |
| 03 | `scope=all`, `coverage=false` |
| 07 | `demo_checks=true`, `standard_functional=true`, `android6_checks=true`, `android6_exchange_only=true`, `android7_boundary=false`. Set `demo_retry_methods=DemoParityInstrumentedTest#demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog` and use the [exact Standard retry_methods](test-coverage.md#history-and-backup-policy). |
| 16 | `resources=true`. Blank `scenarios` and `resource_methods` cover the recovery matrix and both resource checks. For an exact retry use the [recovery workflow reference](build.md#hosted-recovery-boundaries). |

For the follow-up fixes, use 03 with `scope=jvm` and `coverage=false`. For 07, use `demo_checks=true`, `demo_retry_methods=DemoParityInstrumentedTest#demoBackupRestoreDoesNotAuthorizeOrMutateInstalledCatalog`, `standard_functional=false`, `android6_checks=false` and `android7_boundary=false`. This runs the Demo case on APIs 29 and 35. For 16, use `scenarios=export:export_during_write`, `resources=true` and `resource_methods=controlledHeapPressureRejectsBeforeReplacementAndRecoversAfterRelease`.

<a id="ordered-packages"></a>
<a id="remaining-verification"></a>
<a id="sharing-review-follow-up--p1"></a>
<a id="ui-review-follow-up--p1"></a>

## Ordered delivery backlog

| ID | After | Done when |
| --- | --- | --- |
| UI1 / P1 | Affected compilation | Review Home placement, narrow/wide RTL and large text, focus/IME, drawer routes, splash and role-specific admin tools. Cover backup/import/export warnings and credential screens. Compare Arabic and Latin typography before changing fonts. [Acceptance](requirements.md#9-medication-behavior-and-presentation) |
| UI2 / P1 | UI1 | Verify scoped browse/selection freshness through recomputation, grouping, refresh and lifecycle transitions. Verify the Demo seed, role/reset behavior and isolation from Standard. |
| F1 / P2 | UI1 | Close CSV retry/provider/resource cases. Review saved PDF/XLSX and the report flow across sources, filters, fields, order, RTL text, A5 presets and pagination. |
| S1 / P2 | V1 for restore cases | Close sharing and recovery permutations for conflicts, uncertain writes, reconnect, authorization, retention and protected storage. [Sync acceptance](requirements.md#8-sync-and-publishing) |
| CI1 / P2 | Relevant authorized run | Confirm cache reuse, hosted resource settings, versioning and portability. Review redacted security/cleanup results and record the CodeQL disposition against the [platform TLS rationale](architecture.md#telegram-reads-and-refresh). |

<a id="baseline-profile-proposal--prioritized-separate-future-project"></a>
<a id="performance-tooling--planned"></a>

## Optional startup optimization — PERF / P3

After V1, design an opt-in Baseline Profile generator for Standard and Demo. Use deterministic local startup, Home/search, section switching and detail journeys. Keep generation outside routine CI/signing and version reservation. With separate authorization, generate on an owned emulator, verify packaging and retain provenance and regeneration instructions. Timing and Macrobenchmark comparison are outside scope. [Generator rules](../baselineprofile/AGENTS.md)

<a id="baseline-and-current-stop"></a>

## Deferred scope

Physical devices, live Telegram, API 37 follow-up, local lint and wider provider/OS failure campaigns remain deferred. Human print and spoken TalkBack acceptance stay separate from automated evidence. Diagnostics, screenshot protection, Arabic message refactoring, Android developer registration, dependency checksum enforcement and additional repository automation stay deferred. [Prior deferral register](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/plan.md#deferred-work-and-delivery-boundaries)

<a id="2-ui1--p1--home-controls-presentation-and-admin-tools"></a>
<a id="3-ui2--p1--browse-state-and-demo-isolation"></a>
<a id="4-f1--p2--import-and-report-exports"></a>
<a id="5-s1--p2--sharing-and-recovery-guards"></a>
<a id="6-rel1--p1--release-and-installed-update-continuity"></a>
<a id="7-ci1--p2--hosted-tooling-and-portability"></a>
<a id="android-ui-cleanup--source-implemented--2026-11-17"></a>
<a id="deferred-search-and-grouping-preferences--p2"></a>
<a id="deferred-work-and-delivery-boundaries"></a>
<a id="demo-and-separate-flavor-builds--p1"></a>
<a id="implemented-baseline"></a>
<a id="initial-attribution-free-baseline--2026-11-16"></a>
<a id="pdf-redesign--a5-source-implemented"></a>
<a id="remaining-work-plan"></a>
<a id="responsive-ui-follow-up--source-implemented--2026-11-17"></a>
<a id="review-fixes-and-home-placement--source-implemented--2026-11-15"></a>
<a id="review-fixes-home-placement"></a>
<a id="search-and-grouping-verification--p2"></a>
<a id="start-here"></a>
<a id="string-resource-organization--source-implemented--2026-11-17"></a>
<a id="user-correction-follow-up--2026-11-12"></a>
<a id="validated-ui-refactoring--source-implemented--2026-11-22"></a>

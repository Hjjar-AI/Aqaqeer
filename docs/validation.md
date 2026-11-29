# Validation

Results apply to the named source, artifact and environment. [Requirements](requirements.md) define acceptance. [Plan](plan.md) lists remaining work.

## Private release preparation

On November 29, 2026, all three hosted runs completed on `6fe914b`. Each workflow failed at least one check.

| Workflow | Verified outcome |
| --- | --- |
| [03 #29](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46234661081) | Standard JVM, JDK vectors, both app/test compilations and release compilation passed. Demo JVM recorded 678 passes, 15 skips and one failure. `DemoFilesTest` still expects History from the export snapshot to replace newer local History. |
| [07 #38](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46234664561) | 15 of 16 invocations passed, including all 11 Standard API 35 cases, the three API 23/35 exchange legs and Demo API 35. Demo API 29 failed in export self-validation with `RESOURCE_LIMIT`. Two explicit retry subsets were empty. No capture errors were reported. |
| [16 #7](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46234667261) | 37 of 38 recovery scenarios passed. In the interrupted-write scenario the output authenticated, so the fixture failed to establish partial output. The large legacy archive check passed. The controlled-pressure restore did not reject as expected. Owned packages were removed and the version counter stayed unchanged. |

Per-case reports, failure logs and original recovery evidence are indexed under the three run IDs in the local evidence manifest.

The follow-up source uses the streaming v1 reader for Demo backups. The revised JVM fixture checks both an empty exported History array and preservation of local History while restoring a legacy archive. The recovery fixtures now record a partial destination write and establish pressure with retained allocations. The fixes await an executed targeted retry.

The owner confirmed access to a copy of the original production signing key on separate storage and its recovery password. The private signed feature pass and installed-update rehearsal remain open. Signing evidence below predates the History policy change.

## Android 6 preview source review — 2026-11-28

| Evidence | Result |
| --- | --- |
| [03 #28](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46188809055), `6eb8b75` | All five jobs passed. Standard JVM 646 passed/48 flavor skips, Demo 679/15. Both Android source compilations, Standard release compilation, 37 offline helper checks and JDK vectors passed. |
| [07 #28](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46153811394), `e95595a` | 253 Standard API 35 checks and 18 Demo invocations on each of APIs 29 and 35 passed. The API 23 jobs failed and were superseded by the focused preview reruns. |
| [07 #34](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46191677390), `b15823b` | All 30 invocations passed: 13 Demo and 14 Standard on API 23, two at the API 35 peer and one on API 23 return. Both backup transfers matched hashes and checked correct/wrong PIN. |
| [07 #35](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46191689287), `b15823b` and [#36](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46194596555), `7d52226` | Six of seven API 24 cases passed initially. The connectivity fixture lacked shell permission to disable Wi-Fi. The targeted Settings-based retry proved the offline/online transition and passed. |
| [08 #7](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46196298980), `7d52226` and [#8](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46198530923), `e460015` | Minified Standard initially crashed during API 23 startup in the Material 3 drawer scrim before offset initialization. After the repair, inspection and startup passed on APIs 23 and 35 using a temporary signer, including v1 verification on API 23 and confirmed emulator cleanup. |
| [04 #4](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46198061071) and [07 #37](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46198056181), `e460015` | Production lint and workflow validation passed. Each flavor had 112 warnings, 12 hints and zero errors or new API findings. The targeted drawer → Settings → About → Home case passed on both Demo APIs. |

Earlier preview failures and repairs include dependency manifest floors, splash/resource startup, screenshot capture, font scaling and clipboard fixture setup. The initial API 35 exchange failed its byte check after `adb exec-in`; the first API 24 attempt timed out at `adb install` before assertions. Use the original records for exact failures and unexecuted cases. The November 29 launcher review checked raster and drawable references at source level. [Launcher provenance](../assets/branding/launcher-revision.md)

## Focused Android follow-up — 2026-11-27

Across revisions, 36 selected invocations have scoped passes, including 32 Standard API 35 checks and four Demo invocations across APIs 29 and 35. The earlier batch passed 19 unchanged Standard cases. Later runs covered offline Reader process death/reboot, backup receipt, reports and native splash. The last retry passed both Home cases after fixture repair. Three explicitly targeted matrix jobs selected zero. Retained clips establish observed handoff for the tested paths. [Unchanged cases](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/45901702010) · [Lifecycle and splash](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/45978803738) · [Home retry](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/45983835785)

<a id="repository-home-and-branding-follow-up--2026-11-27"></a>
<a id="pre-production-risk-regressions--2026-11-27"></a>

At `e6fe09b`, workflow 03 passed both JVM suites and compilation. Workflow 07 ran 12 invocations across nine methods with 11 passes and one dosage-vector theme assertion failure. The exact retry passed at `f08bebb`. Earlier Standard cases established scoped restore/live-PIN, protected compatibility and PDF overflow outcomes. Those cases predate the change to archived History. [Compilation and JVM](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46058499917) · [Original outcomes](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46059550320) · [Theme retry](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46064029329)

## Hosted completion batch — 2026-11-24

- **Signing.** Workflow 11 run `45451228272`, source `a9336be`, production-signed the universal, ARM32 and ARM64 0.0.33 APKs with artifact-only publication. Signing, package/version, 16 KiB alignment, ABI and runtime notices were verified. Candidate 0.0.32 predates the lint repair. Both precede the later authorized numbering reset and the current source. Local bundles and receipt records are indexed by run ID. [Public notice and artifact receipt](evidence/runtime-notices-20261124.json)
- **Recovery.** Workflow 16 run `45391633780` at `e808c13` passed 38 semantic restore/export/simulated maintenance scenarios, 36 verified SIGKILL events and 76 cold verifications. The owned fixtures were removed. Scope includes staging, native SQL rollback, activation journals, export interruption and maintenance cleanup.
- **Resources.** Run `45404941086` at `c98e65b` restored 21,040,470 and 56,095,670-byte envelopes with the then-current History policy on an observed 384 MiB heap. Earlier 192 MiB attempts did not establish eligibility. Controlled pressure rejected safely, then restore succeeded after release.
- **Android and security.** 223 Standard methods and 32 Demo API invocations have scoped passes across revisions. The search/clear retry at `103a056` closed the last Demo failure. Dated dependency results covered 334 coordinates with zero OSV advisories in that scan. CodeQL recorded two certificate-pinning recommendations. [Search retry](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/45437744691) · [TLS rationale](architecture.md#telegram-reads-and-refresh)
- **Schema.** KSP generated the checked-in fresh Room v1 export at `7048c2c`. Four hosted job copies matched byte for byte. [Schema export notes](../app/schemas/README.md)

<a id="backuprestore-requirement-to-evidence-audit--2026-11-22"></a>

## Backup and restore evidence

| Boundaries | Retained evidence and limit |
| --- | --- |
| BR01–03, BR07–09 — capture, limits, identity and UI | Earlier Android results cover draft/shared round trips, target identity, admin revocation, compatibility-blocked export and the typed-name guard. JVM verified 64 MiB acceptance and one extra byte rejection. Archive History semantics have changed and need current runtime evidence. SAF and focused Arabic UI acceptance remain open. |
| BR04–06, BR10–12 — validation, resources and interruption | Earlier fixtures cover malformed/authentication/Unicode cases, fresh encryption, protected staging, write/close/cancel and pressure/SQL/activation recovery. Scope is the observed fixture and failure boundary. |
| BR13–17 — publication pause, uncertainty and live PIN | Earlier fixtures establish offline pause, protected same-pharmacy replacement, accepted/unaccepted publication attempts and current PIN guards. The revised end-to-end restore/review/publish and repeated reauthorization matrix remains open. |
| BR18–20 — reminders, maintenance and recipients | Earlier cases cover reminder timing and close handling, same/different-pharmacy state, simulated fresh-backup gating and maintenance recovery. Broader reminder and recipient combinations remain open. Real token rotation effects remain outside the simulated evidence. |

[Current acceptance](requirements.md#11-backup-and-restore) · [Open cases](plan.md#v1--deferred-backuprestore-validation-gate--p1) · [Original BR01–BR20 audit and evidence keys](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22)

<a id="restore-process-death-extension--2026-11-11"></a>
<a id="recovery-extension--2026-11-12"></a>
<a id="focused-backupresourcepdf-evidence--2026-11-12"></a>

## Earlier recovery campaigns

On November 11, the initial restore campaign passed 22 scenarios with 22 observed SIGKILL events and 44 cold starts. November 12 added four native SQL cases, three export cases and six simulated maintenance passes. Seven backup/resource/PDF methods passed on the then-current source, including release after controlled pressure and Arabic text/raster checks. These predate the current payload and report design. The original section identifies local result files, per-case failures and valid retry evidence. [Recovery provenance](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/validation.md#restore-process-death-extension--2026-11-11)

## Creation/sharing baseline — 2026-11-10, preview 0.0.7

123 JVM passes per flavor, 75 Standard device passes and one credential-dependent skip. One live Telegram case passed using two isolated profiles on a physical phone. Owned messages, pin and staged credentials were removed. This predates backup/restore and current production source. Original receipts are under local-only `local/verification/evidence/create-share/`.

<a id="hosted-workflows-03-and-06--2026-11-25"></a>
<a id="current-hosted-result-and-warning-review--2026-11-23"></a>
<a id="current-hosted-evidence--2026-11-14"></a>
<a id="ci-downloads-without-a-payment-method--2026-11-13"></a>

## Earlier hosted checkpoints

November 25 compilation attempts hit Maven Central throttling, stale helper assertions and PDF type inference at separate revisions. After repair, 03 #23 at `d12b23f` passed all five jobs. Earlier debug APKs used their separate debug signer. Original compile failures and valid partial passes remain indexed by run. [Compilation and retry evidence](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/validation.md#hosted-workflows-03-and-06--2026-11-25)

The owner reported no payment method on file. That statement does not establish account settings or runtime success. Historical user-reported previews, original JVM coverage and per-case evidence remain distinguished in the [dated record](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/validation.md#current-hosted-evidence--2026-11-14).

<a id="admin-tools-organization--2026-11-25"></a>
<a id="android-ui-cleanup--2026-11-17"></a>
<a id="arabic-search-and-optional-grouping--2026-11-12"></a>
<a id="availability-and-reviewed-pin-replacement--2026-11-23"></a>
<a id="ci-quality-security-and-diagnostics--2026-11-13"></a>
<a id="ci-tests-and-compilation--2026-11-13"></a>
<a id="compact-drawer-spacing--2026-11-16"></a>
<a id="compact-home-search-and-quick-filters--2026-11-16"></a>
<a id="compact-reports-and-optional-card-hints--2026-11-23"></a>
<a id="compose-styling-and-report-export--2026-11-25"></a>
<a id="cross-section-search-availability-markers--2026-11-16"></a>
<a id="current-artwork-references--2026-11-17"></a>
<a id="current-verification-checkpoint--2026-11-16"></a>
<a id="current-verification-checkpoint--2026-11-22"></a>
<a id="current-verification-checkpoint--2026-11-23"></a>
<a id="demo-content-and-flavor-selection--2026-11-13"></a>
<a id="design-critique-follow-up--2026-11-13"></a>
<a id="dosage-form-vector-refresh--2026-11-16"></a>
<a id="earlier-android-source-reviews--2026-11-17-and-2026-11-22"></a>
<a id="earlier-home-and-startup-changes--2026-11-17"></a>
<a id="earlier-ui-and-documentation-source-checks--2026-11-16"></a>
<a id="expanded-test-source--2026-11-14"></a>
<a id="focused-repository-fixes--2026-11-15"></a>
<a id="historical-functional-results--2026-11-1112"></a>
<a id="historical-verification-checkpoint--2026-11-23"></a>
<a id="home-pending-review-and-splash-source-fixes--2026-11-17"></a>
<a id="hosted-debug-publication--2026-11-17"></a>
<a id="hosted-workflow-03--2026-11-23"></a>
<a id="hosted-workflows-03-06-and-07--2026-11-23"></a>
<a id="initial-attribution-free-baseline--2026-11-16"></a>
<a id="initial-demo-status-correction--2026-11-16"></a>
<a id="initial-grouping-default--2026-11-16"></a>
<a id="initial-medication-availability--2026-11-17"></a>
<a id="initial-version-sequence-and-automatic-selection--2026-11-24"></a>
<a id="keyboard-toolbar-positioning--2026-11-16"></a>
<a id="launcher-artwork-revision--2026-11-17"></a>
<a id="logic-review-enhancements--2026-11-14"></a>
<a id="medication-cards-and-badges--2026-11-23"></a>
<a id="phone-feedback-corrections--2026-11-12"></a>
<a id="post-fix-hosted-result--2026-11-23"></a>
<a id="production-readiness-test-extension--2026-11-24"></a>
<a id="project-independent-guide-extraction--2026-11-15"></a>
<a id="reader-background-refresh--2026-11-25"></a>
<a id="readme-refresh--2026-11-16"></a>
<a id="repair-source-follow-up--2026-11-23"></a>
<a id="repositoryrelease-source-maintenance--2026-11-14"></a>
<a id="resolved-failures-and-retained-originals"></a>
<a id="responsive-ui-follow-up--2026-11-17"></a>
<a id="review-fixes-and-home-placement--2026-11-15"></a>
<a id="review-fixes-home-placement"></a>
<a id="review-preview-delivery--2026-11-13"></a>
<a id="search-controls-and-direct-admin-edit--2026-11-17"></a>
<a id="selected-matte-branding--2026-11-24"></a>
<a id="settings-option-alignment--2026-11-16"></a>
<a id="shared-workstation-paths--2026-11-14"></a>
<a id="sharingadmin-review--2026-11-13"></a>
<a id="signing-and-cache-setup"></a>
<a id="skeleton-placeholder-removal--2026-11-17"></a>
<a id="softer-gold-artwork--2026-11-17"></a>
<a id="source-checks"></a>
<a id="sourceconfiguration-checks"></a>
<a id="splash-growth-and-fade--2026-11-17"></a>
<a id="splash-internal-ring-animation-revision--2026-11-17"></a>
<a id="splash-visibility-correction--2026-11-16"></a>
<a id="startup-and-logic-source-review--2026-11-23"></a>
<a id="string-resource-organization--2026-11-17"></a>
<a id="test-source-follow-up--2026-11-16"></a>
<a id="ui-lint-and-preview-delivery--2026-11-12"></a>
<a id="unified-reader-and-simulated-admin-demo--2026-11-16"></a>
<a id="user-reported-completion--2026-11-13"></a>
<a id="user-run-report-workflows--2026-11-23"></a>
<a id="validated-ui-refactoring--2026-11-22"></a>
<a id="verified-review-and-initial-contract--2026-11-13"></a>
<a id="vs-code-actions--isolated-ay-instance--2026-11-15"></a>
<a id="vs-code-workflow-inputs"></a>
<a id="warning-and-cache-follow-up--2026-11-16"></a>
<a id="working-instructions-follow-up--2026-11-17"></a>

## Evidence custody and remaining limits

Look up receipts, revisions, APK hashes, case reports and retained files in the local-only `local/verification/manifest.json`. Its `historicalReportRetirement20261128` record identifies older evidence already retired. Hosted artifacts expire. Git preserves the dated evidence index and detailed write-up. [Evidence lookup](operations.md#verification-tools) · [Detailed evidence at its original revision](https://github.com/Hjjar-AI/Aqaqeer/blob/6fe914bda26a57398158dd0ead7e3093fa7a4ac3/docs/validation.md)

Scoped results do not establish later source revisions, OS low-memory termination, power loss, all device/provider combinations, current live Telegram behavior, or complete human print, visual and spoken acceptance. [Remaining gates](plan.md#baseline-and-current-stop)

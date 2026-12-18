# Validation

Checked items apply to the listed revision or environment. [Remaining work](plan.md)

## Completed

- [x] Medication detail header source fix from `8134aa9`. The phone toolbar's Box was placing the scientific name and strength at the same origin. The shared title now uses a Column with vertical separation and the toolbar height uses the strength's actual text style. Reviewed phone and two-pane call sites and checked whitespace. On-device rendering remains pending.

- [x] December 18 hosted repository integrity passed on `30f653c714e83307a8a1010923eaaab6ef166afc`. The repository job passed documentation, configuration and redacted credential-pattern checks, CI policy and actionlint. [Run 50170285622](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170285622) · [Other hosted checks](plan.md#whats-new-removed-medications-pending-hosted-run)

- [x] December 18 hosted repository integrity passed on the documentation revision `ecd50356a95c03df1f23ada8973489a702a88a02`. Workflow 01 was dispatched from `Final` at 11:52:55 Asia/Damascus with no inputs. [Run 50260812471](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50260812471)

- [x] December 18 "What’s new" removal retention source update. A committed refresh retains readable removed identities in the installation-local `fetched_changes` preferences for the marker’s two-session lifetime. Authored four JVM (`RemovedMedicationNamesTest`) and five Android (`FetchedChangesInstrumentedTest`) methods and registered the Android five in the Standard selector. [Hosted results](#december-18-catalog-ux-hosted-results)

- [x] December 18 catalog UX source update. Home uses «أدوية أُزيلت من القائمة» with a bounded preview and session dismissal, a numbered compact What’s new control, inline pull feedback, a first-refresh card and swipe-only motion. The follow-up adds the quick-save outline, publish state symbols, shared detail badges and same-scientific-name rows. The edit hint already wraps in the scrollable form. The source palette yields 12.42:1 on AMOLED black and 11.08:1 on its tonal surface for removed names, about 1.06:1 for the decorative OUT stripe on black and 2.16:1 for the decorative `outlineVariant` on black. The AMOLED OUT badge text yields 11.02:1 on its fill. Source resource references, local links and whitespace checks passed. [Remaining acceptance](plan.md#whats-new-removed-medications-pending-hosted-run)

### December 18 catalog UX hosted results

The initial runs used `30f653c714e83307a8a1010923eaaab6ef166afc`. The local verification manifest indexes the retained results and original failure logs.

- Workflow 03 passed Standard JVM (670 passed, 49 skipped), Demo JVM (704 passed, 15 skipped), the public JDK crypto vectors and Standard release compilation. All four removal JVM methods passed in each flavor. The debug and instrumentation compilation job first failed at **Run selected check**. Both flavors’ Android test compilers located the same mismatch at `RecentUiUpdatesTest.kt:97`. The call passes a `Boolean` to an `AppTopBar` parameter that now expects `SharingStatus`. [Run 50170293131](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170293131)
- Workflow 04 passed actionlint and production Android lint for Standard and Demo. [Run 50170368831](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170368831)
- Workflow 07 first failed in the instrumentation packaging step for both Demo API jobs and the Standard functional, sharing and UI jobs. All five packaging logs show the same toolbar test compilation mismatch. The storage job selected zero cases. Zero of the 29 selected emulator invocations executed, including all five Android removal methods. [Run 50170360546](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170360546)

The reruns used `cdb47e1067493fc1634630a43c1539d1e37219dd`, which corrects the toolbar instrumentation call and its accessible-label lookup.

- Workflow 03 passed debug and instrumentation compilation for both flavors, Standard release compilation, public JDK crypto vectors and both JVM suites. Standard passed 670 and skipped 49. Demo passed 704 and skipped 15. [Run 50264216910](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50264216910)
- Workflow 07 passed all 29 selected emulator invocations with zero capture errors. Standard ran 17 methods on API 35, including all five Android removal methods. Demo ran six invocations each on APIs 29 and 35. The storage job selected zero cases. [Run 50264224818](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50264224818)

- [x] Catalog UX test review and source follow-up from `cdb47e1`. A removal now clears any prior changed marker for the same medication, including on reopen of previously written preferences. Same-name details use the catalog’s existing strength comparison for whitespace, digits and letter case. The expanded acceptance batch adds coverage for routine reader and admin edge cases. CI policy covered 16 workflows with zero problems. Static checks matched all method selectors and resources, verified the planned 23 invocations and passed whitespace and changed-link checks. [Coverage review and selectors](test-coverage.md#catalog-ux-acceptance-automation) · [Hosted follow-up](#whole-app-hosted-regression-results)

### Whole-app regression source review

- [x] Reviewed existing coverage against the app's reader, admin, sharing, backup, exchange, Demo, accessibility and release paths. Added seven Standard Android methods, one Demo Android method and one offline Python selector contract. Demo CSV result and retry exports now check the workspace that produced the results before accessing the destination. CI policy found zero problems across 16 workflows. Static checks matched 312 distinct regular-profile method declarations, the nine focused invocations and the 32 combined catalog and whole-app invocations. The History fixture covers both local-midnight cutoffs and the repeated autumn hour. [Review and exact selectors](test-coverage.md#whole-app-test-review)
- [x] Workflow 01 passed on `29b5dc240dad18a09118b2679d97cf78b0205f00`. [Run 50282935453](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282935453)

### Whole-app hosted regression results

The five dispatched workflows all completed on `29b5dc240dad18a09118b2679d97cf78b0205f00`. [Dispatch checkpoint](plan.md#whats-new-removed-medications-pending-hosted-run)

- [x] Workflow 03 passed the public JDK crypto vectors, Standard release compilation, and debug and instrumentation compilation for both flavors. Standard JVM recorded 670 passes and 49 skips. Demo JVM recorded 704 passes and 15 skips. The Standard JVM job also completed the offline CI helper step. [Run 50282940833](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282940833)
- [x] Workflow 04 passed actionlint and Android lint. Each flavor reported 133 warnings and 20 hints with zero errors. [Run 50282946112](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282946112)
- [x] Workflow 05 completed Java/Kotlin, Python and Actions CodeQL. The Java/Kotlin SARIF contains two missing-certificate-pinning results in the Telegram transports, both covered by the documented platform-trust policy. The Python and Actions SARIF contain zero results. [Run 50282951715](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282951715) · [Transport policy](architecture.md#telegram-reads-and-refresh)
- [x] Reconciled all 32 Workflow 07 invocations against the submitted selectors. Demo passed 4/4 on API 29 and 4/4 on API 35. Standard API 35 passed 4/4 functional, 1/1 storage, 3/3 sharing and 15/16 UI. All nine whole-app invocations passed, and the runner reported zero capture errors or unexecuted selections. Android compatibility jobs were disabled. [Run 50282957418](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418)
- [x] Retained the original Standard UI instrumentation transcript and logcat. The first failing step was **Run offline standard functional and review/UI regressions**. The JUnit result for `firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog` failed at the medication-card visibility assertion after the scroll action. Logcat records the IME showing before the assertion. The fallback screenshot shows the Android launcher after teardown. The other offline and refresh assertions in the run retain their original results. [Failed job](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418/job/155099267870)
- [x] Verified the 12 Demo removal screenshots for Light, Dark and AMOLED previews and dialogs across API 29/35. Sampled preview body text against the tonal card background at 7.88:1, 7.64:1 and 11.08:1 respectively on both APIs. The captures use a narrow Home fixture. Production window insets and spoken accessibility remain separate checks. [Visual evidence](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418)
- [x] Workflow 07 passed the single offline-search retry on `99946765c79e0dfd312e7ecd7731fab25f247797`. Standard application and instrumentation packaging passed. The API 35 UI batch selected and executed one test, recorded JUnit `OK (1 test)` and reported zero capture errors. The three other Standard batches selected zero cases. The fixture correction adds the app's IME padding and submits the existing search action, then waits for the keyboard to close before checking the card's visibility. The other 31 passes remain recorded on `29b5dc2`. [Retry run 50364109220](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50364109220)

### Earlier completed evidence

- [x] December 1 branding recoloring from `19fb81e`: installed the approved soft-navy, muted-blue, silver and pale-grey palette using user-requested local color transfer. The 1855 × 1855 RGBA master retains identical alpha bytes, foreground bounds `[0,487,1855,1367]`, fully transparent pixels and zero horizontal padding. Visually compared source/result on Light #F3F6FA, Dark #111922 and black backgrounds, including 48/72/96 px icon previews. Source review confirms byte-for-byte master copies and existing launcher/splash/in-app/PDF references. Master SHA-256 `adae8e48142c1032e58c06fd4aff4b8364b0167177c2b86ccc52373a55e1b956`. Local link/integrity and whitespace checks pass; no build, test inspection/execution, lint or device work. Generated outputs, Android decoding/rendering and human acceptance remain unverified. [Provenance and exact prompts](../assets/branding/launcher-revision.md); local evidence is indexed through the existing evidence lookup.

- [x] November 30 regression-test authoring on `fd04415`: added 20 JVM, 14 Android and one Python method; updated four existing assertions/fixtures to retain their purposes under the current defaults, palette and product identity. Added the two explicitly approved internal formatter/decoder seams, and reconciled hosted selectors/count policy (265 Standard methods). Source/resource/reference, Python AST, selector-declaration, document-link and whitespace checks only. No test execution, compilation, lint, dispatch or device work; [execution inputs and limits](test-coverage.md#november-30-ui-and-product-regression-batch--authored-unexecuted).

- [x] November 30 toolbar source update: vertically centered the logo/pharmacy-name row and moved last-successful-refresh information to a trailing badge with a 48 dp touch target. Non-future ages below 24 hours show visible `hh:mm AM/PM` in pharmacy time; ages at/above 24 hours show only the clock icon. Draft/demo/never-refreshed states remain explicit; removed the width-based icon-only fallback for recent refreshes. Publish remains in the existing separate action slot with unchanged guards. Title/badge retain the detailed refresh/publication dialog; removed its drawer shortcut. Reviewed lifecycle clock, no-refresh/draft/demo/future states, sizing and production call sites; confirmed the Publish/medication action block is unchanged. XML/resource-reference, local link and whitespace checks pass. No compilation, tests, lint or runtime/device verification.

- [x] November 30 clear-filters source update: moved reset from below the search bar to a conditional 48 dp funnel-with-X icon beside the Filters funnel inside both search-field variants, with Arabic label/tooltip. Reused clearFilters, preserving query/section/grouping; retained the filter-sheet reset. Added 52 dp to the fetched-control compact threshold while reset is visible. Added a dedicated filled vector to distinguish filter clearing from the query-clear X; refreshed the saved 34-icon PNG/SVG sheet and hashes and visually inspected the export. Production call-site/state review, changed XML, local links and whitespace checks pass; no compilation, tests, lint or runtime verification.

- [x] November 30 About-header source update: removed the repeated app-name title and separate decorative hexagon, retaining the logo, version, Demo label and existing information/contact/update content. Production-source, local document-link and whitespace checks pass; no compilation, tests, lint or rendered/device verification.

- [x] November 30 navigation/action icon source review: inspected all 33 vectors and a rendered SVG contact sheet, now retained as [PNG/SVG beside the formulation set](../assets/reference/navigation-icons/README.md), with paths compared against current production sources and export hashes recorded. Standardized on filled monochrome 24 dp assets; assigned distinct symbols to Application/Guide/About, catalog heading, data times, Demo, authorization/import/leave and fetched changes, and changed Filters to a funnel. The filled Settings gear is retained; Back/Leave mirror in RTL. No identical vector assets or repeated icon assignments across distinct drawer entries remain. XML/reference, local document-link and whitespace checks pass. No compilation, tests, lint or Android/device rendering.

- [x] November 30 dosage-emblem source update: increased the shared medication-card illustration size from 24 dp to 26.4 dp (×1.1), including custom forms; matched checkbox/placeholder slot width and centered the existing checkbox to retain name alignment. Production call-site, local document-link and whitespace checks pass. No compilation, tests, lint or runtime rendering.

- [x] November 30 Reader Guide source update: replaced the About legend with a standalone Arabic page containing 20 sections/59 paragraphs (about 2,450 words), limited to reader use. Added typed route/title, Demo and recovery access, drawer shortcut immediately above About and Welcome-bottom access. Moved Welcome restore into the admin card; kept existing restore callback/authorization. Reviewed content against reader screens, route storage/call sites and heading semantics; changed XML parses, default resources have no duplicate names, affected production string references resolve, and local document links/whitespace checks pass. No test inspection/execution, compilation, lint, device rendering or human acceptance.

- [x] November 30 source updates: removed the section-tab search icon/empty slot and matched the width allowance to symmetric text padding; retained search-match fill and accessible descriptions. Moved the publication review action section above its pending summary/change list, after status/blocking notices, with unchanged publish/conflict/recovery guards. Qualified shared manual/CSV duplicate keys with normalized brand and both commercial names, including brand in editor preview/confirmation state. Reviewed index reuse, staged commit rechecks and exact-duplicate confirmation; local link and whitespace checks pass. No compilation, test inspection/execution, lint or runtime verification.

- [x] November 30 dosage-form grouping source update: added the Settings choice and form-ID grouping with Arabic catalog headings; removed scientific-letter grouping so only category and dosage form remain, with former letter-mode preferences falling back to category; enabled category grouping by default in both the model and absent-preference reader, preserving explicit saved choices, scientific-name default sort, within-group ordering and search relevance. Reviewed persistence, projection freshness, collapse keys and production call sites; reused Arabic labels resolve, changed-document local file links and whitespace checks pass. No test inspection/execution, compilation, lint or device verification.

- [x] November 30 default accent source update from `855ffa8`: matched Light controls to the image’s Deep Blue #0B2545, coordinated selection and launch backgrounds, and used #A9C8EF in Dark/AMOLED. Reviewed native/Compose wiring and existing BLUE default/persistence. Seven calculated foreground/background contrast pairs range from 7.57:1 to 15.39:1; changed XML parses, local file links and whitespace checks pass. No compilation, tests, lint or device execution; rendered appearance and restart behavior remain unverified.

- [x] November 30 branding source update: installed the user-selected JPEG design as a transparent 1855 × 1855 PNG with zero horizontal padding. Reviewed the neutral-background preview, verified alpha/bounds and master hash, and inspected production resource copy/consumer wiring. No Gradle, compilation, tests, lint or device execution; the published `0.0.13` APK retains its prior artwork. [Provenance](../assets/branding/launcher-revision.md)

<a id="private-release-preparation"></a>
<a id="backuprestore-requirement-to-evidence-audit--2026-11-22"></a>
<a id="backup-and-restore-evidence"></a>

- [x] Standard release compilation and both debug/instrumentation compilations on `6fe914b`.
- [x] Standard API 35 backup, restore and UI checks on `6fe914b`. All 11 selected cases passed, including legacy archive and local History behavior.
- [x] Android 6 ↔ Android 15 backup exchange and PIN checks on `6fe914b`. All three legs passed.
- [x] JVM suites and public crypto vectors on `436022e`, run `46236988893`. Standard 646 passed/49 skipped. Demo 680 passed/15 skipped.
- [x] Demo backup and restore on APIs 29 and 35 on `436022e`, run `46237002223`.
- [x] Interrupted export with verified process death and cold recovery, and controlled-pressure rejection followed by successful restore on `436022e`, run `46237023831`.
- [x] Production signing-key backup and recovery access confirmed by the owner.
- [x] Standard `0.0.13` built, signed, inspected and published from `436022e`. All three APKs passed the expected signer, ABI, 16 KiB alignment and API 23 v1 signature checks. All eight checksum manifest entries match the published asset digests. [Release](https://github.com/Hjjar-AI/Aqaqeer/releases/tag/v0.0.13) · [Workflow 11](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46239334828) · [Release notes](../CHANGELOG.md#0013--2026-11-29)
- [x] Hosted retention run `46238963788` confirmed 39 completed runs absent with zero cleanup errors. The previous retry records remain available through local evidence lookup.

## November 30 hosted regression batch

All seven runs completed on `Final` at `bcac934`. At that revision the preview passed six arguments and `HomeDrawer` accepted five. Failure diagnostics and the two empty emulator result files are indexed by run ID in the local evidence manifest.

| Workflow | Result and first failing step |
| --- | --- |
| 01 Repository integrity | Passed. [Run 46475585522](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475585522) |
| 02 Dependency vulnerabilities | Passed. [Run 46475594677](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475594677) |
| 03 Tests and compilation | Standard stopped at the offline CI helper step, with 39 Python tests run and one failure. The selector assertion expected 18 Demo invocations and got 20. The Demo JVM, release compilation and debug/instrumentation compilation jobs stopped at the selected Gradle check with the preview error. Neither JVM suite ran. Public JDK crypto vectors passed. [Run 46475603533](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475603533) |
| 04 Android quality | Both debug flavors failed to compile during the Android lint step. Workflow validation passed. [Run 46475612400](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475612400) |
| 05 Security analysis | Java/Kotlin CodeQL stopped at production compilation before extraction. Actions and Python CodeQL jobs passed. [Run 46475620231](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475620231) |
| 12 Build tooling | Passed. [Run 46475628966](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475628966) |
| 07 Emulator with visual evidence | Packaging stopped on the preview error for Standard functional/UI on API 35 and Demo on APIs 29 and 35. Four Standard functional, ten Standard UI and two Demo methods per API were selected. Zero of the 18 selected invocations ran. The successful sharing and storage jobs each selected and executed zero cases. Android 6/7 compatibility was skipped. [Run 46475637259](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475637259) |

The retry on `6fd7901` confirmed the preview and selector fixes.

- Workflow 03 passed all 39 offline CI helper tests, public JDK crypto vectors, Standard release compilation and both flavors' debug/instrumentation compilation. Both JVM jobs first failed at the selected Gradle check, during test-source compilation in `HomeGroupingRegressionTest` and `CsvProductVariantsTest`. Neither JVM suite ran on this revision. The source follow-up added explicit fixture types. [Run 46520272538](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520272538)
- Workflow 04 passed workflow validation and Android lint for both debug flavors. Workflow 05 passed Java/Kotlin, Actions and Python CodeQL. [Run 46520279212](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520279212) · [Run 46520287046](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520287046)
- Workflow 07 completed all 18 selected invocations. Sixteen passed and two Standard UI assertions failed in the offline regressions step. Sharing and storage selected zero cases. There were no reported capture errors. The pharmacy title lookup used merged semantics inside a clickable container. The grouping fixture gave both cards the same English name and test tag. The source follow-up targets the title in the unmerged tree and gives the second card a distinct English name. The original instrumentation logs and host fallback captures are retained locally. [Run 46520294105](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520294105)

The targeted retry on `2275e7e` compiled both JVM suites and passed both remaining Standard UI cases on API 35.

- Workflow 03 first failed in the Gradle test step. Standard reported 665 passed, 49 skipped and one failed. Demo reported 699 passed, 15 skipped and one failed. Both failures came from `CsvProductVariantsTest.variantsInTheSameFileStayIndependentAcrossIncrementalPreviewRevision`. The full preview marked both rows selected. The incremental preview retained the second row's previous selection because the test only reported row 2 as changed. The 39 offline CI helper tests and the JDK crypto vectors passed. [Run 46524843819](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46524843819)
- Workflow 07 passed the toolbar and dosage-grouping cases with zero capture errors. The other Standard shards selected zero cases. Demo and compatibility profiles were skipped. [Run 46524849590](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46524849590)

The final targeted retry on `1e8f27f` passed both workflows.

- Workflow 03 passed with 666 Standard and 700 Demo cases, 49 and 15 skips respectively, and zero failures. All three CSV variant tests passed in both flavors. The 39 offline CI helper tests and the JDK crypto vectors also passed. The manifest merger reported the two existing removal-rule warnings. Those rules protect on-demand WorkManager initialization and the foreground-service permission boundary. [Run 46527522518](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46527522518)
- Workflow 07 passed the single API 35 keyboard case with zero capture errors. Instrumentation compiled without the scoped legacy IME deprecation warning. The runner logged ADB and X11 startup messages, then booted the emulator and completed the case. [Run 46527529793](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46527529793)

<a id="open-before-release"></a>

## Open acceptance checks

- [ ] Start the published signed APK on API 23 and a newer emulator. Check launcher and splash.
- [ ] Verify backup/restore warnings, remaining offline reconciliation and live PIN scenarios, reminder boundaries and maintenance backup receipts.
- [ ] Verify the signed candidate with synthetic data, including offline `.aqz` import, focused Arabic UI, PDF pagination and XLSX content.
- [ ] Rehearse an in-place update and confirm installation identity and data preservation.

## Earlier passes

- [x] Android 6 preview and API 24 boundary checks, with minified API 23/35 startup after the drawer repair. Earlier production lint passed with warnings.
- [x] Android UI, Reader lifecycle, report export and offline restore/maintenance scenarios passed in their selected earlier revisions.
- [x] Fresh Room v1 export verification and earlier production APK signing, including `0.0.12` at `9822868`.
- [x] Creation and sharing baseline for preview `0.0.7` on November 10, 2026. One live Telegram case passed on a physical phone.

<a id="evidence-custody-and-remaining-limits"></a>

## Evidence lookup

See the [operations guide](operations.md#verification-tools) for retained results. Current physical-device and live Telegram checks, OS low-memory termination, power loss, and full print/spoken acceptance remain outside the completed scopes.

<a id="admin-tools-organization--2026-11-25"></a>
<a id="android-6-preview-source-review--2026-11-28"></a>
<a id="android-ui-cleanup--2026-11-17"></a>
<a id="arabic-search-and-optional-grouping--2026-11-12"></a>
<a id="availability-and-reviewed-pin-replacement--2026-11-23"></a>
<a id="ci-downloads-without-a-payment-method--2026-11-13"></a>
<a id="ci-quality-security-and-diagnostics--2026-11-13"></a>
<a id="ci-tests-and-compilation--2026-11-13"></a>
<a id="compact-drawer-spacing--2026-11-16"></a>
<a id="compact-home-search-and-quick-filters--2026-11-16"></a>
<a id="compact-reports-and-optional-card-hints--2026-11-23"></a>
<a id="compose-styling-and-report-export--2026-11-25"></a>
<a id="creationsharing-baseline--2026-11-10-preview-007"></a>
<a id="cross-section-search-availability-markers--2026-11-16"></a>
<a id="current-artwork-references--2026-11-17"></a>
<a id="current-hosted-evidence--2026-11-14"></a>
<a id="current-hosted-result-and-warning-review--2026-11-23"></a>
<a id="current-verification-checkpoint--2026-11-16"></a>
<a id="current-verification-checkpoint--2026-11-22"></a>
<a id="current-verification-checkpoint--2026-11-23"></a>
<a id="demo-content-and-flavor-selection--2026-11-13"></a>
<a id="design-critique-follow-up--2026-11-13"></a>
<a id="dosage-form-vector-refresh--2026-11-16"></a>
<a id="earlier-android-source-reviews--2026-11-17-and-2026-11-22"></a>
<a id="earlier-home-and-startup-changes--2026-11-17"></a>
<a id="earlier-hosted-checkpoints"></a>
<a id="earlier-recovery-campaigns"></a>
<a id="earlier-ui-and-documentation-source-checks--2026-11-16"></a>
<a id="expanded-test-source--2026-11-14"></a>
<a id="focused-android-follow-up--2026-11-27"></a>
<a id="focused-backupresourcepdf-evidence--2026-11-12"></a>
<a id="focused-repository-fixes--2026-11-15"></a>
<a id="historical-functional-results--2026-11-1112"></a>
<a id="historical-verification-checkpoint--2026-11-23"></a>
<a id="home-pending-review-and-splash-source-fixes--2026-11-17"></a>
<a id="hosted-completion-batch--2026-11-24"></a>
<a id="hosted-debug-publication--2026-11-17"></a>
<a id="hosted-workflow-03--2026-11-23"></a>
<a id="hosted-workflows-03-06-and-07--2026-11-23"></a>
<a id="hosted-workflows-03-and-06--2026-11-25"></a>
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
<a id="pre-production-risk-regressions--2026-11-27"></a>
<a id="production-readiness-test-extension--2026-11-24"></a>
<a id="project-independent-guide-extraction--2026-11-15"></a>
<a id="reader-background-refresh--2026-11-25"></a>
<a id="readme-refresh--2026-11-16"></a>
<a id="recovery-extension--2026-11-12"></a>
<a id="repair-source-follow-up--2026-11-23"></a>
<a id="repository-home-and-branding-follow-up--2026-11-27"></a>
<a id="repositoryrelease-source-maintenance--2026-11-14"></a>
<a id="resolved-failures-and-retained-originals"></a>
<a id="responsive-ui-follow-up--2026-11-17"></a>
<a id="restore-process-death-extension--2026-11-11"></a>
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

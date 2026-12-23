# Validation

Checked items apply to the listed revision/environment. [Remaining work](plan.md). Source-only items below passed source/resource/link/whitespace checks with no compilation, test execution, lint or device verification unless a hosted run is named.

## Completed

- [x] Medication detail header source fix from `8134aa9`: shared title uses a Column (scientific name and strength were at the same origin in the phone toolbar Box); toolbar height uses the strength's actual text style. Phone/two-pane call sites reviewed. On-device rendering pending.
- [x] Dec 18 hosted integrity passed on `30f653c…` (run [50170285622](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170285622)) and on docs revision `ecd5035…` from `Final` (run [50260812471](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50260812471), no inputs).
- [x] Dec 18 "What's new" removal retention (source): committed refresh retains readable removed identities in local `fetched_changes` prefs for the marker's two-session lifetime. 4 JVM (`RemovedMedicationNamesTest`) + 5 Android (`FetchedChangesInstrumentedTest`) methods authored; Android five registered in Standard selector. [Hosted results](#december-18-catalog-ux-hosted-results)
- [x] Dec 18 catalog UX (source): Home «أدوية أُزيلت من القائمة» bounded preview + session dismissal; numbered compact What's new control; inline pull feedback; first-refresh card; swipe-only motion; quick-save outline; publish state symbols; shared detail badges; same-scientific-name rows. Source palette contrast: removed names 12.42:1 (AMOLED black), 11.08:1 (tonal); decorative OUT stripe ~1.06:1, `outlineVariant` 2.16:1 on black; AMOLED OUT badge text 11.02:1. [Remaining acceptance](plan.md#whats-new-removed-medications-pending-hosted-run)

### December 18 catalog UX hosted results

Initial runs on `30f653c…`; local manifest indexes results and original failure logs.

- Workflow 03: Standard JVM 670 passed/49 skipped, Demo 704/15, public JDK crypto vectors and Standard release compilation passed. Debug/instrumentation compilation first failed at **Run selected check**: `RecentUiUpdatesTest.kt:97` passes `Boolean` to an `AppTopBar` parameter now expecting `SharingStatus`. [Run 50170293131](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170293131)
- Workflow 04 passed actionlint + production lint (both flavors). [Run 50170368831](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170368831)
- Workflow 07 failed in instrumentation packaging (same toolbar mismatch) for Demo API and Standard jobs; storage selected zero cases; 0 of 29 invocations executed incl. all five removal methods. [Run 50170360546](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50170360546)

Reruns on `cdb47e1…` (toolbar test fix + accessible-label lookup):

- Workflow 03 passed both compilations, release compilation, crypto vectors, both JVM suites (Standard 670/49; Demo 704/15). [Run 50264216910](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50264216910)
- Workflow 07 passed all 29 invocations, zero capture errors (Standard 17 methods API 35 incl. five removal methods; Demo 6 each on APIs 29/35; storage zero). [Run 50264224818](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50264224818)

- [x] Catalog UX follow-up from `cdb47e1`: removal clears prior changed marker for the same medication incl. on reopen; same-name details reuse catalog strength comparison (whitespace/digits/case). CI policy: 16 workflows, zero problems. Static checks matched selectors/resources; planned 23 invocations verified. [Coverage](test-coverage.md#catalog-ux-acceptance-automation) · [Hosted follow-up](#whole-app-hosted-regression-results)

### Whole-app regression source review

- [x] Coverage reviewed against reader/admin/sharing/backup/exchange/Demo/accessibility/release paths. Added 7 Standard Android + 1 Demo Android methods + 1 offline Python selector contract. Demo CSV exports now check the producing workspace before destination access. CI policy zero problems (16 workflows). Static checks matched 312 regular-profile declarations, 9 focused + 32 combined invocations. History fixture covers both local-midnight cutoffs and the repeated autumn hour. [Review and selectors](test-coverage.md#whole-app-test-review)
- [x] Workflow 01 passed on `29b5dc2…`. [Run 50282935453](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282935453)

### Whole-app hosted regression results

Five workflows completed on `29b5dc2…`. [Dispatch checkpoint](plan.md#whats-new-removed-medications-pending-hosted-run)

- [x] Workflow 03 passed crypto vectors, Standard release compilation, both debug/instrumentation compilations; Standard JVM 670/49, Demo 704/15; offline CI helper step passed. [Run 50282940833](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282940833)
- [x] Workflow 04 passed actionlint + Android lint (133 warnings, 20 hints, zero errors per flavor). [Run 50282946112](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282946112)
- [x] Workflow 05 completed Java/Kotlin, Python, Actions CodeQL. Java/Kotlin SARIF: two missing-certificate-pinning results (Telegram transports, platform-trust policy); Python/Actions: zero. [Run 50282951715](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282951715) · [Transport policy](architecture.md#telegram-reads-and-refresh)
- [x] Workflow 07: all 32 invocations reconciled. Demo 4/4 API 29 + 4/4 API 35. Standard API 35: functional 4/4, storage 1/1, sharing 3/3, UI 15/16. All 9 whole-app invocations passed; zero capture errors/unexecuted. Compatibility jobs disabled. [Run 50282957418](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418)
- [x] Original failure retained: first failing step **Run offline standard functional and review/UI regressions**; `firstRefreshRequiresConnectionAndOfflineSearchUsesSavedCatalog` failed at card-visibility assertion after scroll; logcat shows IME showing before assertion; fallback screenshot shows launcher after teardown. Other assertions retain original results. [Failed job](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418/job/155099267870)
- [x] 12 Demo removal screenshots verified (Light/Dark/AMOLED × API 29/35); preview body text vs tonal card: 7.88:1 / 7.64:1 / 11.08:1 on both APIs. Narrow Home fixture; production insets and spoken accessibility are separate checks. [Visual evidence](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50282957418)
- [x] Workflow 07 single-case retry passed on `9994676…`: packaging passed, API 35 UI batch 1 test `OK`, zero capture errors, other batches zero cases. Fix: fixture adds IME padding, submits existing search action, waits for keyboard close before visibility check. Other 31 passes remain on `29b5dc2`. [Retry 50364109220](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/50364109220)

### Repository-review refactor, Phases 1–8 (source review only)

- [x] Internal refactor from the 2026-11-14 repository review: dead plumbing/keys removed (76 keys, 12 files); string unification (`UiText`, plurals, `*_format` keys, `metaJoin`, accent swatches, `strings_hijri.xml`, `strings_review.xml` split, `NoticeKind`, `BackupScreenState`); preview seams across screens; 11 feature file splits (`MaintenanceComponents`, `ReportControls`, `SettingsComponents`, `CsvComponents`, `HomeSearchField`, `PharmacyAdminRoutes`, `AvailabilitySelection`, `AppTopBarWiring`+`AppDrawerHost` — AqaqeerApp 245→213 lines, `HomeGridItems`+`HomeBulkController` — HomeScreen 433→422, `RefreshController`/`ConnectivityMonitor`/`BrowseFilterState` — CatalogViewModel 680→523); generic `SegmentedTabs<T>` (`ui/ChoiceComponents.kt`) now used by the taxonomy type selector.
- [x] Phase 8 long lines: `[*.kt] max_line_length = 140` in `.editorconfig`; 23 lines wrapped in the 8 new split files (token-equality verified). Legacy >140 lines remain deferred per the review checklist's opportunistic scoping (330 UI lines at last count) — no compiler-verified mass rewrap.
- [x] Static verification only (no JDK/Gradle in the working sandbox; builds/tests/lint not authorized): delimiter balance clean on touched Kotlin (two pre-existing string-literal false positives in untouched `BackupArchive.kt`/`StrictJson.kt`); string census 1,062 referenced keys, 0 unresolved; 91 resource/manifest XML files well-formed; 23 `@Preview` sites intact; `git diff --check` clean. Compilation, runtime and visual acceptance remain unverified.
- [x] Contracts unchanged: Room entities field-identical to the checked-in v1 schema export (14 tables re-verified 2026-12-21); no crypto, file-format or workflow changes. In-place update from `0.0.13` stays schema-compatible by construction; the installed-update rehearsal ([plan](plan.md#rel1--signed-apk-acceptance--p1)) remains the pending acceptance check.
- [x] Test-source audit for the refactor (static): resource census including `test`/`androidTest`/`demo` sources — 1,062 referenced keys, 0 unresolved; no test references deleted symbols (`PendingChangesBanner`, `PreferenceChoiceRow(s)`); `FormGuidance` single-argument overloads retained for `UiGuidanceTest` (mocked `Resources` still matches the no-argument `getString` path); `AvailabilitySelection` constructor unchanged. One runtime breakage fixed: taxonomy `chooseType` helper clicked the old dialog-picker heading — now clicks the inline `SegmentedTabs` tab directly (3 tests in `ViewModelInstrumentedTest`). No compilation/execution yet; hosted confirmation pending.
- [x] Coverage additions (static, not yet compiled/run): `SegmentedTabsUiTest` (selected-tab semantics, click moves selection/callback, disabled exposes no click action) registered in the UI batch — Standard allowlist 294 → 297 (`emulator.yml`, CI-policy literal and Python selector test updated; selector tests pass locally); JVM `BrowseFilterStateTest` (saved-state restore, 250 ms debounce with blank bypass, status/category/extra-filter and clear semantics) and `RefreshControllerTest` (refresh guards, offline/busy feedback, cooldown/deferred manual-only reporting, pull-result pharmacy/route scoping, failure progress) using the existing mocked-`Resources` pattern; `UiGuidanceTest` gained explicit-`UiText` overload and plural coverage. Hosted compile/run still pending authorization.
- [x] Further coverage/workflow enhancements (static + local Python checks; hosted pending): `SegmentedTabsUiTest` scrollable-row case and real-resource Arabic cooldown-plural test registered (Standard allowlist 297 → 299); `RefreshControllerTest` route/pharmacy-change suppression cases; pure-logic `MetaTextTest`/`PassphraseRuleTest` for previously untested extracted helpers. Workflow 07 gains optional `standard_batches` single-batch selection (unselected batches record zero and skip tooling, mirroring retry-empty batches); workflow 04's duplicate actionlint job removed (01 already validates all workflows); CI policy now derives the standard-check count from the selector registry instead of a literal. Owner declined push/PR triggers — dispatch-only policy unchanged.
- [x] Documentation compaction: all 31 prose `.md` files rewritten (562,413 → ~434,500 bytes); all headings/`<a id>` anchors preserved; all fenced command blocks byte-identical to HEAD; 372 local links resolve, 0 broken.

### Hosted verification of the refactor branch (`0f44755`)

- [x] Workflow 01 passed on `0f44755…`. [Run 51243259704](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51243259704)
- [x] Workflow 03 (`scope=all`, `coverage=false`) passed crypto vectors, both JVM suites, debug/instrumentation compilation and Standard release compilation on `0f44755…`. [Run 51237578246](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51237578246) Earlier diagnostic runs isolated the split-file import errors (`51234718508`) and the 7 JVM harness failures (`51236126889`); fixes in `dd59bd9`/`0f44755`.
- [x] Workflow 04 passed production lint in both debug flavors on `0f44755…`. [Run 51243264173](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51243264173)
- [x] Workflow 05 completed CodeQL Java/Kotlin, Python and Actions on `0f44755…`. [Run 51243268264](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51243268264)
- [x] Hosted log retrieval publishes both full artifacts/step logs and bounded Checks-API annotations (Gradle excerpt, JVM failures, lint errors, emulator failures); see [build triage](build.md#read-remote-logs-with-github-cli).
- [x] Emulator execution of the new UI cases completed later via the non-default opt-in — see the `4fbc201` section below. Default-branch normal runs (06, 07 on `Final`, 08/12/16) remain pending landing.

### Hosted verification of the refactor branch (`4fbc201`)

- [x] Single-HEAD round on `4fbc201…` passed: workflow 01 [51265702799](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265702799), 02 [51265707311](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265707311), 03 (`scope=all`, `coverage=false`) [51265711354](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265711354), 04 [51265715383](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265715383) and 05 [51265719378](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265719378). Workflow 03 on `5994689` [51265221138](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265221138) also passed, proving the mocked-`Resources` fallback in `arabicVariant()`.
- [x] Workflow 07 targeted UI retry passed on `4fbc201` [51265723479](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51265723479). The six originally failing cases (first seen on `9db2af5`, [51248081357](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51248081357); re-diagnosed on `97f2128`, [51262822686](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51262822686)) were fixed by: quoting `shared_meta_separator` so aapt preserves its surrounding spaces (the trimmed value broke every `metaJoin` consumer — immediate-stock, step-header and admin-checklist cases); pinning plural quantity selection to Arabic in `uiPlural`/`UiText.plural` (device-locale rules picked English plural forms — cooldown-plural case); correcting the splash artwork expectation to the 1855×1855 master installed 2026-11-30 (was 1254); and codifying disabled-tab semantics (current Material3 keeps an `OnClick` action on disabled tabs; activation verified as a no-op). The full 73-case UI batch then passed on `4fbc201` [51267161095](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51267161095).
- [x] Workflow 06 branch-preview APK proven on `d818ea4` [51249364257](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51249364257): artifact `branch-debug-standard-25-1`, fake versionCode 2000000001 with an ephemeral debug signature — test-only, never distribution or REL1 evidence.
- [x] Final enhancement batch on `adae8fc…`: agent-guide snapshot-drift preflight/recovery, string/plural pitfalls (quoted whitespace separators, Arabic-pinned plural selection), copy-paste dispatch recipes; workflow 02 now publishes a bounded `Dependency vulnerabilities` grouped annotation on unexcepted OSV findings (annotation format synthetic-tested; none emitted on the clean run). Workflow 01 [51277076646](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51277076646) and 02 [51277080871](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/51277080871) passed on `adae8fc…`.
- [ ] Normal workflow 06, workflow 07 on `Final`, and gated 08/12/16 remain pending landing on `Final`; the branch stays unmerged (no PR) per owner instruction. See [plan](plan.md#ordered-delivery-backlog).

### Earlier completed evidence

- [x] Dec 1 branding recoloring (`19fb81e`): approved soft-navy/muted-blue/silver/pale-grey palette via local color transfer. 1855×1855 RGBA master: alpha bytes identical, bounds `[0,487,1855,1367]`, zero horizontal padding. Compared on Light #F3F6FA / Dark #111922 / black incl. 48/72/96px previews. SHA-256 `adae8e48142c1032e58c06fd4aff4b8364b0167177c2b86ccc52373a55e1b956`. No build/test/lint/device work; generated/decoded/human acceptance unverified. [Provenance](../assets/branding/launcher-revision.md)
- [x] Nov 30 regression-test authoring (`fd04415`): +20 JVM, +14 Android, +1 Python methods; 4 assertions/fixtures updated for current defaults/palette/identity; 2 approved internal seams added; selectors/counts reconciled (265 Standard methods). Source-only checks. [Inputs and limits](test-coverage.md#november-30-ui-and-product-regression-batch--authored-unexecuted)
- [x] Nov 30 toolbar: logo/pharmacy-name row vertically centered; refresh time is a trailing 48dp badge. Non-future <24h: visible `hh:mm AM/PM` pharmacy time; ≥24h: clock icon only (width fallback removed). Draft/demo/never-refreshed explicit; Publish slot/guards unchanged; drawer data-times shortcut removed.
- [x] Nov 30 clear-filters: reset moved below search bar → conditional 48dp funnel-with-X beside Filters funnel in both search variants (Arabic label/tooltip); reuses `clearFilters` (query/section/grouping preserved); sheet reset retained; +52dp compact threshold while visible; dedicated filled vector; 34-icon sheet/hashes refreshed.
- [x] Nov 30 About header: repeated app-name title + decorative hexagon removed; logo, version, Demo label, info/contact/update content retained.
- [x] Nov 30 icons: all 33 vectors inspected vs production sources (contact sheet [PNG/SVG](../assets/reference/navigation-icons/README.md)); filled monochrome 24dp; distinct symbols for Application/Guide/About, catalog heading, data times, Demo, authorization/import/leave, fetched changes; Filters = funnel; Settings gear retained; Back/Leave mirror RTL; no duplicate assets/assignments across drawer entries.
- [x] Nov 30 dosage emblem: card illustration 24dp → 26.4dp (×1.1) incl. custom forms; checkbox/placeholder slot matched, checkbox centered (name alignment retained).
- [x] Nov 30 Reader Guide: standalone Arabic page, 20 sections/59 paragraphs (~2,450 words), reader-only content. Typed route/title; Demo + recovery access; drawer shortcut above About; Welcome-bottom access; Welcome restore moved into admin card (callback/authorization unchanged).
- [x] Nov 30 misc: section-tab search icon/empty slot removed, width allowance matched to symmetric padding (search-match fill/descriptions retained); publication review actions moved above pending summary/change list (guards unchanged); manual/CSV duplicate keys qualified with normalized brand + both commercial names incl. editor preview/confirmation state.
- [x] Nov 30 dosage-form grouping: Settings choice + form-ID grouping (Arabic headings); scientific-letter grouping removed (letter-mode prefs fall back to category); category grouping default on (model + absent-preference reader), explicit saved choices preserved; default sort and within-group/search ordering retained.
- [x] Nov 30 default accent (`855ffa8`): Deep Blue #0B2545 Light controls/selection/launch, #A9C8EF Dark/AMOLED. Contrast pairs 7.57:1–15.39:1. Rendered appearance/restart unverified.
- [x] Nov 30 branding: user-selected JPEG installed as transparent 1855×1855 PNG, zero horizontal padding; alpha/bounds/hash verified. Published `0.0.13` retains prior artwork. [Provenance](../assets/branding/launcher-revision.md)

<a id="private-release-preparation"></a>
<a id="backuprestore-requirement-to-evidence-audit--2026-11-22"></a>
<a id="backup-and-restore-evidence"></a>

- [x] Standard release + both debug/instrumentation compilations on `6fe914b`.
- [x] Standard API 35 backup/restore/UI on `6fe914b`: all 11 cases passed incl. legacy archive and local History.
- [x] Android 6 ↔ 15 backup exchange + PIN checks on `6fe914b`: all 3 legs passed.
- [x] JVM suites + crypto vectors on `436022e` ([run 46236988893](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46236988893)): Standard 646/49, Demo 680/15.
- [x] Demo backup/restore APIs 29+35 on `436022e` ([run 46237002223](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46237002223)).
- [x] Interrupted export with verified process death + cold recovery; controlled-pressure rejection then successful restore on `436022e` ([run 46237023831](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46237023831)).
- [x] Production signing-key backup/recovery access confirmed by owner.
- [x] Standard `0.0.13` built, signed, inspected, published from `436022e`: signer, ABI, 16 KiB alignment, API 23 v1 signature pass; all 8 checksum entries match assets. [Release](https://github.com/Hjjar-AI/Aqaqeer/releases/tag/v0.0.13) · [Workflow 11](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46239334828) · [Notes](../CHANGELOG.md#0013--2026-11-29)
- [x] Retention run `46238963788`: 39 completed runs absent, zero cleanup errors; retry records remain via local evidence lookup.

## November 30 hosted regression batch

All seven runs completed on `Final` `bcac934` (preview passed 6 args, `HomeDrawer` accepted 5). Diagnostics + two empty emulator result files indexed by run ID in local manifest.

| Workflow | Result / first failing step |
| --- | --- |
| 01 Integrity | Passed. [46475585522](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475585522) |
| 02 Dependencies | Passed. [46475594677](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475594677) |
| 03 Tests/compilation | Offline CI helper: 39 Python tests, 1 failure (selector expected 18 Demo invocations, got 20). Demo JVM/release/debug-instrumentation jobs stopped at selected Gradle check (preview error); neither JVM suite ran. Crypto vectors passed. [46475603533](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475603533) |
| 04 Quality | Both debug flavors failed compiling in Android lint step; workflow validation passed. [46475612400](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475612400) |
| 05 Security | Java/Kotlin CodeQL stopped at production compilation; Actions/Python passed. [46475620231](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475620231) |
| 12 Tooling | Passed. [46475628966](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475628966) |
| 07 Emulator | Packaging stopped on preview error (Standard API 35, Demo 29/35). Selected 4 Standard functional + 10 Standard UI + 2 Demo/API; 0 of 18 ran. Sharing/storage selected+executed zero. Android 6/7 skipped. [46475637259](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46475637259) |

Retry `6fd7901` (preview + selector fixes confirmed): 03 passed all 39 helper tests, crypto vectors, release + both debug/instrumentation compilations; both JVM jobs then failed at selected Gradle check during test-source compilation (`HomeGroupingRegressionTest`, `CsvProductVariantsTest`; follow-up added explicit fixture types). 04/05 passed ([46520272538](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520272538) · [46520279212](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520279212) · [46520287046](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520287046)). 07 completed 18 invocations: 16 passed, 2 Standard UI failed (pharmacy title merged-semantics lookup; grouping fixture name/tag collision — follow-up targets unmerged tree, distinct English name). Logs/captures retained locally. [46520294105](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46520294105)

Retry `2275e7e`: both JVM suites compiled/passed; both remaining Standard UI cases passed API 35. First attempt failures: Standard 665/49/1 failed, Demo 699/15/1 failed — `CsvProductVariantsTest.variantsInTheSameFileStayIndependentAcrossIncrementalPreviewRevision` (incremental preview retained row 2's prior selection). [46524843819](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46524843819) · 07 toolbar/grouping passed, zero capture errors ([46524849590](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46524849590)).

Final retry `1e8f27f` passed both: 03 Standard 666, Demo 700, zero failures (CSV variants pass both flavors; helper tests + crypto vectors pass; merger removal-rule warnings expected). 07 single API 35 keyboard case passed, zero capture errors. ([46527522518](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46527522518) · [46527529793](https://github.com/Hjjar-AI/Aqaqeer/actions/runs/46527529793))

<a id="open-before-release"></a>

## Open acceptance checks

- [ ] Published signed APK on API 23 + newer emulator: startup, launcher, splash.
- [ ] Backup/restore warnings, remaining offline reconciliation, live PIN scenarios, reminder boundaries, maintenance backup receipts.
- [ ] Signed candidate with synthetic data: offline `.aqz` import, focused Arabic UI, PDF pagination, XLSX content.
- [ ] In-place update rehearsal: installation identity + data preservation.

## Earlier passes

- [x] Android 6 preview + API 24 boundary; minified API 23/35 startup after drawer repair. Earlier production lint passed with warnings.
- [x] Android UI, Reader lifecycle, report export, offline restore/maintenance in their selected earlier revisions.
- [x] Fresh Room v1 export; earlier production signing incl. `0.0.12` at `9822868`.
- [x] Creation/sharing baseline, preview `0.0.7` (2026-11-10); one live Telegram case passed on a physical phone.

<a id="evidence-custody-and-remaining-limits"></a>

## Evidence lookup

See [operations](operations.md#verification-tools) for retained results. Outside completed scopes: physical-device and live Telegram checks, OS low-memory termination, power loss, full print/spoken acceptance.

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

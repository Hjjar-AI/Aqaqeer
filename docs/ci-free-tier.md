# GitHub CI free-tier controls

[Build](build.md#manual-quality-and-security-workflows) owns workflow commands; [validation](validation.md#ci-downloads-without-a-payment-method--2026-11-13) owns executed evidence. Supports development/testing under [GitHub's Actions terms](https://docs.github.com/en/site-policy/github-terms/github-terms-for-additional-products-and-features#actions); not a certification of account billing or all repo contents.

## Automatic controls

- All 16 workflows: manual dispatch, public-repo guards, standard `ubuntu-24.04`, bounded timeouts, non-cancelling concurrency. Paid runners/remote devices/paid security AI stay disabled. Only 09 also scheduled. Dependabot: weekly action + Gradle proposals for review. [Directory](build.md#manual-quality-and-security-workflows)
- Artifacts (APKs/diagnostics/screenshots/videos) upload automatically at their step condition; 1-day expiry. Quota failure can block upload while logs/summaries remain. Release assets separate retention. Recordings ≤45s/case at 360×640, 1 Mbit/s (~23 MB per API for 4 recordings, before PNGs/logs/overhead).
- 06/10/11: default branch + shared reservation registry. 06 serializes Standard+Demo when both selected. 10 publishes only after all selected builds succeed (`contents: write` reservation/publisher; `actions: read` signing/publisher). 11: `contents: write` reservation/publication. Build jobs get no permanent signing secrets. Signing-only jobs (06/10/11) skip Gradle setup + caches. [Signing/numbering](release.md#shared-numbering-and-signing)

### Hosted caches

| Stored | Key / restore / save |
| --- | --- |
| Wrapper distribution | Exact OS+arch+wrapper-properties key, no fallback. Authorized default-branch miss: save checksum-verified distribution right after provisioning |
| Gradle dependencies | Separate rolling artifacts+resolution-metadata archive (excl. lock files/cleanup markers). Keys: OS, arch, run, attempt, job, matrix index. Restore one snapshot via shared OS/arch prefix. 03 Android test compilation searches its instrumentation prefix → retained pre-change instrumentation snapshot → shared prefix. Save after successful default-branch jobs |
| SDK system images | 07/08/16 cache only selected API 23/24/29/35 `default;x86_64`. Key: OS, arch, API, target, image arch. Exact restore, no fallback; save after successful default-branch jobs. New key generation refreshes immutable entry |

Other branches restore-only; cold miss downloads normally. Shared setup reuses pinned SDK packages, `sdkmanager` only for missing (metadata fetches may still occur). Fresh AVD every run, snapshots disabled. Gradle+image caches share existing 10 GB allowance, subject to eviction. [System-image action](../.github/actions/cache-system-image/action.yml) · [Actions billing](https://docs.github.com/en/billing/concepts/product-billing/github-actions)

### Run retention

09 checks out script from default branch, verifies ref before API access; write permission scoped to cleanup job. Deletes completed runs >7 days at 03:23 UTC (06:23 Asia/Damascus), incl. Dependabot, with logs/summaries/artifacts. Download anything needed first. Active runs, repo files, Releases, caches excluded.

Manual cleanup defaults to 7-day preview: [procedure](build.md#clear-older-ci-evidence-manually) (exact inputs, identity rechecks, read-only post-delete confirmation). Already-accrued storage remains account usage.

### Policy checks

[Policy checker](../.github/scripts/check-ci-policy.py) parses workflows + referenced composites (preserves `on`, rejects duplicate keys, checks named/unnamed steps): triggers, runners, pins, permissions, concurrency, retention, caches, cleanup guards. [Parser dependency](../.github/requirements-ci.txt) pinned by version+checksum (Ubuntu Python 3.12 x86_64 wheel). Checksum-verified actionlint checks syntax/expressions.

<a id="owner-actions-before-enabling-downloads"></a>

## Owner account checks

Owner confirmed: no payment method saved, none will be added. GitHub [blocks quota-limited usage without a valid payment method](https://docs.github.com/en/billing/concepts/product-billing/github-actions#managing-your-budget-for-github-actions); standard public-repo runners stay free; storage limits may block an upload without stopping unrelated checks. Relies on owner's statement; billing settings not independently inspected.

1. No `CI_UPLOAD_ARTIFACTS` variable/paid plan needed. Publish workflows, run manual check, download artifacts within 1 day if upload succeeds.
2. Keep repo public + pinned standard runners (private-repo guards stop jobs if visibility changes).
3. Monitor artifact/cache storage separately; optionally enable included-usage alerts (**Settings → Billing and licensing → Budgets and alerts**). Quota-blocked upload: inspect unexpired artifacts; 1-day expiry usually precedes 7-day run deletion. Cleanup removes attached APKs too; Release assets preserved. Never raise cache allowance to bypass eviction.
4. Payment method ever added → first review an **Actions $0 budget with "Stop usage when budget limit is reached"** where offered (alerts alone don't stop spending). [Budget setup](https://docs.github.com/en/billing/how-tos/set-up-budgets), [behavior/limits](https://docs.github.com/en/billing/concepts/budgets-and-alerts).
5. Run **01** after workflow changes; **09** `dry_run=true` previews manual clear (daily 7-day deletion automatic). Configured check ≠ executed pass.

No billing settings/variables/spending limits/security settings changed. Existing usage/accrued storage not erased by cleanup; account billing remains GitHub-controlled.

## Dependency advisory review

**02** resolves runtime (+test runtime), resolvable KSP, and buildscript classpaths via pinned wrapper + [inventory init](../.github/dependency-inventory.init.gradle). Compiles/packages nothing; reserves no version; writes no lockfiles. Provenance retained; unresolved deps or empty processor/build-plugin inventories fail (no false complete-coverage claim). Nov 13 baseline: 341 coordinates incl. processor/buildscript. Patched graph still needs fresh authorized resolution.

Only resolved public Maven `group:artifact:version` → public [OSV batch API](https://google.github.io/osv.dev/post-v1-querybatch/) (no credentials/app data). Helper follows pagination, fails incomplete requests. `findings.json` raw; `triage.json` active vs excepted. Unexcepted advisories fail (pins unchanged). Embedded native versions, non-Maven tooling, unknown vulns outside scan.

[OSV exceptions](../.github/osv-exceptions.json) empty. Toolchain pins: [build table](build.md#pinned-toolchain) + [catalog](../gradle/libs.versions.toml); patched constraints in [root build config](../build.gradle.kts). Nov 13 candidates (KGP/Compose/serialization 2.4.21, KSP 2.3.13, Guava 33.7.2-jre, Commons Lang 3.18.0, jose4j 0.9.6, Bouncy Castle 1.85, JDOM 2.0.6.1) existed in Maven Central, zero OSV matches then — not a fresh resolved scan. Compilation evidence: [validation](validation.md). KGP override retains AGP built-in Kotlin; KSP global-config flag preserves processors. Constraints permit higher selections; findings stay visible. Exception entry = exactly `id`, `coordinate`, `reason`, `expires` (`YYYY-MM-DD`, exclusive UTC); duplicate/malformed/expired fail even if dep absent. Scope to reviewed exact version; finding+reason+expiry retained in diagnostics.

Security workflow: separate Java/Kotlin, Python, Actions CodeQL. Java/Kotlin: both flavors, forced compilation. Python/Actions: no-build. Java/Kotlin+Python `security-extended`; Actions default suite. Distinct category/artifact per language. Successful analysis/upload ≠ zero findings.

## Emulator presentation and assertion evidence

[Emulator guide](build.md#hosted-emulator-screenshots-and-recordings) owns counts/defaults/inputs (Demo, Standard, API 23 exchange, API 24 boundary). [Selector reference](test-coverage.md) owns targeted lists. Targeted retry may leave a batch empty; default/full batch must select cases. Bounds: regular emulator jobs 45 min, workflow 16 recovery 60 min; both retain 1-day public fixture evidence.

Nonempty batch needs: one matching class/method result per invocation + successful instrumentation terminator + required captures. Ignored/assumption-skipped ≠ pass. Runner keeps transcripts, atomically updates `results.json` (selected/completed/unexecuted); interrupted runs may leave partial evidence. Runner records APK package/certificate/hash + installation UID/identity on fresh owned AVD, rechecking ownership before delayed force-stop.

[Assertion captures](../app/src/androidTest/kotlin/com/aqaqeer/app/CiFailureCaptureRule.kt): inside Compose activity where possible; setup/timeout/process-death fallback = later host screenshot + bounded logcat. Missing required PNGs/capture errors fail helper. API 23: sole running owner via `pm list users`, processes via `ps`; release smoke reads package UID, filters legacy logcat by PID. Physical devices, live Telegram, migration, spoken TalkBack outside fixtures. [API 23 pm](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-6.0.1_r81/cmds/pm/src/com/android/commands/pm/Pm.java) · [ps](https://raw.githubusercontent.com/aosp-mirror/platform_system_core/android-6.0.1_r81/toolbox/ps.c) · [Dated results](validation.md#android-6-preview-source-review--2026-11-28)

## Release output and signing limits

**08** uses wrapper `:app:assembleStandardRelease`, checkout-local numbering, Desktop exports disabled. Requires R8 mapping/resource-shrinker evidence; inspects required code/resource/license entries + forbidden verification files; package/debuggable/min-target SDK, ZIP alignment, native ABI/ELF machine, 64-bit 16 KB load alignment. `apkanalyzer manifest print`: INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED, WAKE_LOCK required; optional app-scoped AndroidX receiver permission needs signature-only declaration. Backup + cleartext traffic must both be explicitly disabled. Diagnostics + unsigned-labelled inspected APK are separate artifacts; run cleanup deletes attached APK artifacts with the run; Release assets separate.

Inspection uses unsigned output. Separate startup job signs a copy with throwaway key: API 35 + API 23 (incl. v1 check) by default; `android6_startup=false` = API 35 only. Production signing/distribution: workflow 11. Update continuity: manually sign with original private release key, verify certificate — never fresh key for installed app. Optional `expected_certificate_sha256`: any signed output must match; supplying it with unsigned output fails identity verification. Production signing material outside repo. Startup evidence applies to throwaway-signed copy only.

## Repository integrity and secret checks

**01** validates: local Markdown links (excl. fenced examples + ignored historical evidence), JSON/TOML/XML/Python syntax, workflow syntax/action pins, CI policy. Credential check scans current tracked UTF-8 text for private-key, GitHub-token, Telegram-token, AWS-access-key, OpenAI-key, Google API-key, Slack-token formats. Recognizable private signing/credential filenames rejected unread. Reports: file/line/category only — values/hashes never printed. Not a full secret/history scan; arbitrary passwords undetectable. Machine-private paths, migration contents, generated schemas excluded.

Enable GitHub **Settings → security** secret scanning/push protection [free for public repos](https://docs.github.com/en/code-security/how-tos/secure-your-secrets/detect-secret-leaks/enable-secret-scanning) incl. [push protection](https://docs.github.com/en/code-security/how-tos/secure-your-secrets/prevent-future-leaks/enable-push-protection). No Advanced Security purchase or paid AI features. Verify a reported public fixture before any narrowly-scoped exception; never weaken checks to hide a real credential.

## Repository/release maintenance controls

Signing environments, reservations, signed bundles, installed-update rehearsal: [release guide](release.md). [Workflow directory](build.md#manual-quality-and-security-workflows): build-tooling check, redacted history scan, preview-first debug Release cleanup, actionlint update proposal.

[Settings review](evidence/repository-review-20261114.md) = dated API observations (Nov 15: both rulesets applied + read back) — not a fresh inspection. No paid features, required reviews, mandatory PRs, or signed commits introduced. Run-cleanup retention 7 days incl. publishing runs. Immutable-release activation undecided.

# GitHub CI free-tier controls

[Build instructions](build.md#manual-quality-and-security-workflows) own workflow commands; [validation](validation.md#ci-downloads-without-a-payment-method--2026-11-13) owns executed evidence. These controls support development/testing of this repository under [GitHub's Actions terms](https://docs.github.com/en/site-policy/github-terms/github-terms-for-additional-products-and-features#actions). They are not a certification of account billing or all repository contents.

## Automatic controls

- All sixteen workflows use manual dispatch, public-repository guards, standard `ubuntu-24.04` runners, bounded timeouts and non-cancelling concurrency. Keep paid runners, remote device services and paid security AI features disabled. Only workflow 09 also runs on a schedule. Dependabot proposes weekly action and Gradle updates for review. [Workflow directory](build.md#manual-quality-and-security-workflows)
- APKs, diagnostics, screenshots and videos upload automatically when their steps reach the upload condition. Actions artifacts expire after one day. A quota failure can block the upload while logs and summaries remain available. Release assets have separate retention. Recordings are limited to 45 seconds per case at 360×640 and 1 Mbit/s. Four recordings use approximately 23 MB per API before PNGs, logs and container overhead.
- Distribution workflows 06, 10 and 11 use the default branch and the shared reservation registry. Workflow 06 serializes independent Standard and Demo builds when both are selected. Workflow 10 publishes after all selected builds succeed. Its reservation and publisher jobs receive `contents: write`, and its signing and publisher jobs receive `actions: read`. Workflow 11 grants `contents: write` to reservation and publication. Build jobs do not receive permanent signing secrets. Signing-only jobs in workflows 06, 10 and 11 skip Gradle setup and its caches. [Signing and numbering](release.md#shared-numbering-and-signing)

### Hosted caches

| What is stored | Key, restore and save policy |
| --- | --- |
| Wrapper distribution | Exact OS, architecture and wrapper-properties key without a restore fallback. On an authorized default-branch miss, save the checksum-verified distribution immediately after provisioning. |
| Gradle dependencies | Separate rolling archive of artifacts and resolution metadata. Exclude lock files and cleanup markers. Keys include OS, architecture, run, attempt, job and matrix index. Restore one snapshot using the shared OS/architecture prefix. Workflow 03 Android test compilation first searches its instrumentation prefix, then the retained pre-change instrumentation snapshot, then the shared prefix. Save after successful default-branch jobs. |
| SDK system images | Workflows 07, 08 and 16 cache only selected API 23/24/29/35 `default;x86_64` SDK packages. The key includes OS, architecture, API, target and image architecture. Restore the exact image without a fallback and save after successful default-branch jobs. Use a new key generation to refresh an immutable entry. |

Other branches restore only. A cold miss downloads normally. Shared setup reuses pinned SDK packages and invokes `sdkmanager` for missing packages. SDK/emulator tooling may still fetch metadata. Every run creates a fresh AVD with snapshots disabled. Gradle and image caches share the repository’s existing 10 GB allowance and are subject to eviction. [System-image action](../.github/actions/cache-system-image/action.yml) · [Actions billing](https://docs.github.com/en/billing/concepts/product-billing/github-actions)

### Run retention

Workflow 09 checks out its script from the default branch and verifies the ref before API access. Write permission is scoped to the cleanup job. It deletes completed runs older than seven days at 03:23 UTC (06:23 Asia/Damascus), including Dependabot runs and all attached logs, summaries and artifacts. Keep any needed download before cleanup. Active runs, repository files, Releases and caches are excluded.

Manual cleanup defaults to a seven-day preview. Use the [cleanup procedure](build.md#clear-older-ci-evidence-manually) for exact inputs, identity rechecks and read-only confirmation after deletion. Storage already accrued remains part of the account’s usage.

### Policy checks

The [policy checker](../.github/scripts/check-ci-policy.py) parses workflow files and referenced composite actions, preserves `on`, rejects duplicate keys, and checks named and unnamed steps. It enforces triggers, runners, pins, permissions, concurrency, retention, caches and cleanup guards. The [parser dependency](../.github/requirements-ci.txt) is pinned by version and checksum for Ubuntu’s Python 3.12 x86_64 wheel. Checksum-verified actionlint checks workflow syntax and expressions.

<a id="owner-actions-before-enabling-downloads"></a>

## Owner account checks

The owner confirmed there is no payment method saved and none will be added. GitHub [blocks quota-limited usage when no valid payment method is on file](https://docs.github.com/en/billing/concepts/product-billing/github-actions#managing-your-budget-for-github-actions). Standard public-repository runners remain free; storage limits may block an artifact upload without stopping unrelated checks. This implementation relies on the owner's account statement; it did not independently inspect billing settings.

1. No `CI_UPLOAD_ARTIFACTS` variable or paid plan is needed. Publish the workflows and run the desired manual check; download APK/PNG/MP4/report artifacts within one day if the upload succeeds.
2. Keep the repository public and keep using the pinned standard runners. Existing private-repository guards prevent these jobs from starting if visibility changes.
3. Monitor artifact and cache storage separately and optionally enable included-usage alerts under account **Settings → Billing and licensing → Budgets and alerts**. If an upload hits quota, inspect unexpired artifacts; one-day artifact expiry usually precedes the scheduled seven-day run deletion. Run cleanup removes attached APK downloads too; Release assets are preserved. Never increase the cache allowance to bypass eviction.
4. If a payment method is ever added, first review an **Actions $0 budget with “Stop usage when budget limit is reached”** where offered. Alerts alone do not stop spending. [Budget setup](https://docs.github.com/en/billing/how-tos/set-up-budgets), [budget behavior and limits](https://docs.github.com/en/billing/concepts/budgets-and-alerts).
5. Run **01 - Checks - Repository integrity** after workflow changes. Use **09 - Maintenance - Clear workflow runs and logs** with `dry_run=true` to preview a manual clear; its daily seven-day deletion is automatic. A configured check is not an executed pass.

No billing settings, variables, spending limits or security settings were changed. Existing usage and accrued storage are not erased by cleanup; account-wide billing remains controlled by GitHub account settings.

## Dependency advisory review

**02 - Checks - Dependency vulnerabilities** resolves app runtime classpaths (including test runtime classpaths), resolvable KSP configurations and project buildscript classpaths using the pinned wrapper and [inventory init script](../.github/dependency-inventory.init.gradle). It compiles/packages nothing and does not reserve a version or write lockfiles. Configuration provenance is retained; unresolved dependencies or empty processor/build-plugin inventories fail rather than claim complete coverage. The November 13 hosted baseline resolved 341 coordinates, including processor/buildscript scopes. The patched graph still needs fresh authorized resolution.

Only resolved public Maven group/artifact/version coordinates are sent to the public [OSV batch API](https://google.github.io/osv.dev/post-v1-querybatch/); no credentials or app data are sent. The helper follows pagination and fails incomplete requests. Raw findings remain in `findings.json`; `triage.json` separates active and excepted matches. Unexcepted advisories fail without changing dependency pins. Embedded native component versions, non-Maven build tooling and unknown vulnerabilities remain outside this scan.

[OSV exceptions](../.github/osv-exceptions.json) remain empty. Current toolchain pins are maintained in the [build table](build.md#pinned-toolchain) and [version catalog](../gradle/libs.versions.toml); the patched buildscript/KSP constraints remain in [the root build configuration](../build.gradle.kts). The November 13 candidates were KGP/Compose/serialization 2.4.21, KSP 2.3.13, Guava 33.7.2-jre, Commons Lang 3.18.0, jose4j 0.9.6, Bouncy Castle 1.85 and JDOM 2.0.6.1. These candidates exist in Maven Central and returned no OSV matches on November 13; that coordinate check is not a fresh resolved advisory scan. Compilation evidence is recorded in [validation](validation.md). The KGP override retains AGP built-in Kotlin and KSP’s global-configuration compatibility flag preserves existing processors. Constraints permit higher selected versions; scanner findings remain visible rather than suppressed. Each entry requires exactly `id`, `coordinate` (`group:artifact:version`), `reason` and `expires` (`YYYY-MM-DD`, exclusive UTC expiry). Duplicate, malformed or expired entries fail, even when the corresponding dependency is absent. Scope exceptions to a reviewed exact version; they suppress matching advisory failures while retaining the finding, reason and expiry in diagnostics.

The manual security workflow has separate Java/Kotlin, Python and Actions CodeQL entries. Java/Kotlin retains both production flavors with forced compilation; Python and Actions use no-build analysis. Java/Kotlin and Python use `security-extended`; Actions uses its default suite. Each language has a distinct result category and artifact. A successful analysis/upload is not proof of zero security findings.

## Emulator presentation and assertion evidence

The [emulator workflow guide](build.md#hosted-emulator-screenshots-and-recordings) owns current counts, defaults and exact inputs for Demo, Standard, API 23 exchange and API 24 boundary checks. The [selector reference](test-coverage.md) owns targeted case lists. An explicitly targeted retry may leave a matrix batch empty. A default or full batch must select cases. The regular emulator jobs have a 45-minute bound and the isolated workflow 16 recovery job has a 60-minute bound. Both retain one-day public fixture evidence.

A nonempty batch needs one matching class/method result per invocation, the successful instrumentation terminator and required captures. Ignored or assumption-skipped invocations do not pass. The runner keeps transcripts and atomically updates `results.json` with selected, completed and unexecuted invocations. Interrupted runs can leave partial evidence. The runner records APK package/certificate/hash and installation UID/identity on a fresh owned AVD, rechecking ownership before delayed force-stop.

[Assertion captures](../app/src/androidTest/kotlin/com/aqaqeer/app/CiFailureCaptureRule.kt) occur inside the Compose activity where possible. If setup, timeout or process death prevents them, use the later host screenshot and bounded logcat. Missing required PNGs or capture errors fail the helper. API 23 observes the sole running owner with `pm list users` and processes with `ps`; release smoke reads the package UID and filters legacy logcat by PID. Physical devices, live Telegram, migration and spoken TalkBack remain outside these fixtures. [API 23 package manager](https://raw.githubusercontent.com/aosp-mirror/platform_frameworks_base/android-6.0.1_r81/cmds/pm/src/com/android/commands/pm/Pm.java) · [Process listing](https://raw.githubusercontent.com/aosp-mirror/platform_system_core/android-6.0.1_r81/toolbox/ps.c) · [Dated results](validation.md#android-6-preview-source-review--2026-11-28)

## Release output and signing limits

**08 - Verify - Release output** uses wrapper `:app:assembleStandardRelease` with normal checkout-local numbering and Desktop exports disabled. It requires R8 mapping/resource-shrinker evidence, inspects required code/resource/license entries and forbidden verification files, checks package/debuggable/minimum/target SDK, ZIP alignment, native ABI/ELF machine and 64-bit 16 KB load alignment. `apkanalyzer manifest print` verifies INTERNET, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED and WAKE_LOCK. The optional app-scoped AndroidX receiver permission requires a signature-only declaration. Backup and cleartext traffic must both be explicitly disabled. Diagnostics and the unsigned-labelled inspected APK are separate artifacts; run cleanup deletes attached APK artifacts with the completed run; GitHub Release assets are separate.

The inspection job uses unsigned output. A separate startup job temporarily signs a copy with a throwaway key. Startup runs on API 35 and API 23 by default, including the API 23 v1 check. Set `android6_startup=false` for API 35 only. Production signing and distribution use workflow 11. To establish update continuity, manually sign with the original private release key and verify its certificate; never substitute a fresh key for an installed app. Optional **Run workflow** input `expected_certificate_sha256` defines the expected original certificate: any signed output must match it, and supplying it with an unsigned output fails identity verification. Production signing material remains outside this repository. Startup evidence applies to the throwaway-signed emulator copy.

## Repository integrity and secret checks

**01 - Checks - Repository integrity** validates local Markdown file/heading links (excluding fenced examples and ignored historical evidence), JSON/TOML/XML/Python syntax, workflow syntax/action pins and CI policy. The credential check scans current tracked UTF-8 text for selected private-key, GitHub-token, Telegram-token, AWS-access-key, OpenAI-key, Google API-key and Slack-token formats. Recognizable private signing/credential filenames are rejected without reading their contents. Reports include file/line/category only; values and credential hashes are never printed. It is not a full secret/history scan and cannot detect arbitrary passwords. Machine-private paths, migration contents and generated schemas are excluded.

For broader prevention, review GitHub's repository **Settings → security** options for secret scanning/push protection and enable the features [available free for public repositories](https://docs.github.com/en/code-security/how-tos/secure-your-secrets/detect-secret-leaks/enable-secret-scanning), including [push protection](https://docs.github.com/en/code-security/how-tos/secure-your-secrets/prevent-future-leaks/enable-push-protection). Do not purchase an Advanced Security plan or enable paid AI features for these workflows. A reported public fixture should be verified before any narrowly scoped exception; do not weaken checks to hide a real credential.

## Repository/release maintenance controls

See the [release guide](release.md) for signing environments, version reservations, signed bundles and installed-update rehearsal.

The [workflow directory](build.md#manual-quality-and-security-workflows) links the build-tooling check, redacted history scan, preview-first debug Release cleanup and actionlint update proposal.

The [settings review](evidence/repository-review-20261114.md) records actual API observations; the November 15 update records both reviewed rulesets applied and read back. This is dated evidence, not a fresh settings inspection. No extra paid features, required reviews, mandatory PRs or signed commits are introduced. Run-cleanup retention remains seven days, including publishing runs. Immutable release activation remains undecided.

<a id="building-aqaqeer"></a>

<a id="aqaqeer-build-signing-and-release-guide"></a>

# Building Aqaqeer

Use the pinned wrapper; preserve permanent signing identities and consumed version codes. [Numbering](release.md#numbering-and-installation-continuity) owns reservation rules; the [initial-baseline record](validation.md#initial-attribution-free-baseline--2026-11-16) documents the one-time reset (must not be repeated).

## Compact summary

JDK 21 + Python + pinned Android SDK (Android Studio and paid signing optional). Build via wrapper; keep each consumed version code; reuse the permanent key for updates.

- **Local APKs.** [Debug](#setup-and-commands) or [signed production](release.md#build-and-sign-locally). Production/Standard debug/Demo debug have separate package IDs and storage.
- **Hosted APKs.** 06 debug, 08 release inspection, 10 debug publication, 11 production signing. 11 defaults to next code + draft, with artifact-only option. [Workflow directory](#manual-quality-and-security-workflows)
- **Signing/updates.** Keys only for new identities; independent backups; compare public certificate fingerprint plus APK checksum. [Key setup](release.md#prepare-signing-once) · [Update procedure](release.md#installed-update-rehearsal)

## Reading routes

| Want | Read next |
| --- | --- |
| Computer without Android Studio | [Pinned toolchain](#pinned-toolchain), then [command-line setup](#set-up-a-computer-without-android-studio) |
| Local standard/demo debug APKs | [Setup and commands](#setup-and-commands) |
| Debug APKs on GitHub | [Manual workflows](#manual-quality-and-security-workflows), then [debug publication](release.md#publish-debug-apks-on-github-releases) |
| Complete key/signing walkthrough | [Prepare both keys and backups](release.md#prepare-signing-once), then [configure both GitHub environments](release.md#configure-github-signing) |
| Completed vs unverified | [Current signing checkpoint](validation.md), then [remaining signed APK checks](plan.md#rel1--signed-apk-acceptance--p1) |
| Signed production APK locally | [Build and sign locally](release.md#build-and-sign-locally) |
| Signed production APK via GitHub | [Configure GitHub signing](release.md#configure-github-signing) |
| Update, failed run, problems | [Updates and distribution](release.md#updates-and-distribution), then [troubleshooting](release.md#release-troubleshooting) |

Workstation references: `/mnt/Common/General Pograming and IDE Related Guides/README.md` (general Actions/signing/toolchain/recovery). Aqaqeer commands/pins live here and in [signing and releases](release.md).

## Pinned toolchain

| Component | Version |
| --- | --- |
| Gradle wrapper | 9.8.2; distribution SHA-256 pinned |
| Android Gradle plugin | 9.5.1 |
| Built-in Kotlin / Compose compiler | 2.4.21 |
| KSP / Hilt | 2.3.13 / 2.60.1 |
| Compose BOM / Room | 2026.09.00 / 2.8.5 |
| SQLCipher Community | 4.20.0 |
| DataStore Preferences | 1.2.1 |
| Compile / target / minimum SDK | 37 / 37 / 23 |
| Core library desugaring | 2.1.5 |
| Build JDK / Java bytecode target | 21 / 17 |

Use pinned [catalog](../gradle/libs.versions.toml) + AGP built-in Kotlin; do not add deprecated Android Kotlin plugin. Root buildscript selects patched KGP 2.4.21 via [AGP's supported override](https://developer.android.com/build/releases/agp-9-0-0-release-notes#runtime-dependency-on-kotlin-gradle-plugin) (aligned with Compose/serialization). KSP 2.3.13 keeps shared Room/Hilt processors via `ksp.allow.all.target.configuration=true`. Constraints address reported transitive advisories; fresh resolved status needs a dependency scan. Compilation evidence: [validation](validation.md). Commands require applicable authorization (stops in [plan](plan.md), evidence in [validation](validation.md)).

DataStore 1.2.1 declares API 23 (1.3.0 core declares API 24). Gradle vector support keeps themed illustrations as XML so Compose resolves colors from the selected theme. [DataStore releases](https://developer.android.com/jetpack/androidx/releases/datastore#1.2.1) · [Vector compatibility](https://developer.android.com/develop/ui/views/graphics/vector-drawable-resources#backward-compatibility-solution)

## Setup and commands

Lightweight source-only check (when test inspection unauthorized): `python3 .github/scripts/check-repository.py --source-only` — checks source/resource/document integrity; rejects UI dimension/hex-colour literals outside exact UiTokens/Theme definitions (masking comments/chars/strings). Add dimensions to scale/role tokens, colors to palettes/resources; extend exceptions only for reviewed definition files. Workflows already invoke it; triggers/inputs/permissions unchanged. Does not compile, test, lint, or establish Android behavior.

Local SDK: `/opt/android-shared/Sdk`; canonical Gradle home: `/opt/android-shared/gradle/user-homes/mhmmd`. POSIX wrapper defaults to that cache unless overridden; Windows uses normal defaults. Other machines: ignored `local.properties` → SDK. Python 3.8+ required (`python3` POSIX, `python` Windows).

Diagnose cache ownership/group/ACL/chmod before repair; never create a replacement cache to bypass access. Preserve shared SDK/tools/downloads; don't merge active binary caches, change global PATH, or add experimental AAPT2 overrides. ` --offline` fails on missing artifacts (online resolution is normal).

### Set up a computer without Android Studio

For a new computer or proven-missing prerequisite (not repair-by-replacement; a machine already building needs nothing):

1. JDK 21 distribution (JRE insufficient); `JAVA_HOME` → JDK, its `bin` on session PATH. `java -version`/`javac -version` = 21; `keytool` ships with JDK (no separate install).
2. Python 3.8+ (`python3` POSIX / `python` Windows); wrapper calls the version helper before Gradle.
3. Android SDK Command-line Tools (official download); arrange `cmdline-tools/latest/bin/sdkmanager` under SDK root. `ANDROID_HOME` = SDK root, not `bin`.
4. Install exact packages below; accept licenses yourself. Existing SDKs: only missing packages, after ownership/access checks. SDK `apksigner`/`zipalign`/`aapt`/`apkanalyzer` support the release helper.
5. Clone with Git; work from root; use repo `gradlew`/`gradlew.bat` only.

```bash
export JAVA_HOME=/absolute/path/to/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/absolute/path/to/android-sdk

"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" --licenses
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" \
  "platforms;android-37.0" "build-tools;36.0.0"
```

Exports affect only the session. Supplied machine: `ANDROID_HOME=/opt/android-shared/Sdk` + shared cache. New POSIX machine without `/opt/android-shared` may explicitly use `GRADLE_USER_HOME="$HOME/.gradle"` (never to bypass an existing cache's permissions). Gradle finds SDK via `ANDROID_HOME` or ignored `local.properties` (`sdk.dir=...`); signing helper reads `ANDROID_HOME` specifically — set it regardless. Initial downloads need network; `--offline` only when artifacts exist.

Windows: same JDK/SDK versions, SDK `.bat` commands, `gradlew.bat`, `python`. Signing examples are Bash (use Git Bash or translate); Windows execution unverified. GitHub-only build needs no local SDK/Gradle; key creation still needs JDK `keytool` (keystore may be created on another trusted computer).

### Reusing dependencies from other projects

[Gradle properties](../gradle.properties): task-output/configuration caching on, no remote cache. Disable with `--no-build-cache` / `--no-configuration-cache`. Authorized local verification: canonical home + `--offline --no-configuration-cache`. Cache reuse/performance, Windows, locking unverified.

Signing-only jobs (06/10/11) set shared setup `setup-gradle: 'false'` (JDK/SDK + isolated signer verification remain; unused Gradle restore skipped). Build/verification jobs keep `true` + wrapper validation + cache policy. No cache entry deleted. Actions restore separate wrapper/dependency caches (emulator jobs also system-image cache): [hosted cache policy](ci-free-tier.md#hosted-caches). Distribution obtains a [shared version reservation](release.md#shared-numbering-and-signing) before the wrapper runs.

Hosted JVM heap caps (runner Gradle properties): Gradle 4 GiB, Kotlin daemon 3 GiB, each test JVM 2 GiB; Gradle 2 workers, tests 1 fork. Workstation: 2 GiB / 1,536 MiB, Kotlin inheritance.

POSIX wrapper optionally selects readable `/opt/android-shared/gradle/dependency-seeds/mukhtabir-v1` as `GRADLE_RO_DEP_CACHE` (explicit nonempty wins; `AQAQEER_SHARED_DEPENDENCIES=0` disables). Point at parent of `modules-2`, never an active writable cache; missing seeds skipped, no copy/merge. Older seed metadata (2.106 vs 2.107) may still need resolution — no download-free guarantee. [Read-only cache contract](https://docs.gradle.org/current/userguide/dependency_caching.html#sub:shared-readonly-cache).

Targeted compilation (when requested):

```sh
./gradlew --gradle-user-home /opt/android-shared/gradle/user-homes/mhmmd \
  :app:compileStandardDebugKotlin :app:compileDemoDebugKotlin
```

Packaging (when requested) selects `standard`, `demo`, or `both` explicitly:

```sh
# Pick the flavor to build; no Gradle runs until this command is invoked.
python3 tools/build_debug.py standard --offline
```

`demo` = sample app; `both` = separate sequential wrapper invocations. `--offline`: existing deps, no config-cache reuse. Omit when online resolution authorized. Windows: `python tools/build_debug.py demo` (uses `gradlew.bat`). `--no-export` disables Desktop copies; `--print-command` prints commands without Gradle/code reservation. Individual tasks: `:app:assembleStandardDebug`, `:app:assembleDemoDebug`. Local `both` attempts each flavor even if the other fails, returns nonzero if either failed; each reserves its code. This documents source only — no build authorized by it.

Outputs: `app/build/outputs/apk/standard/debug/app-standard-debug.apk`, `app/build/outputs/apk/demo/debug/app-demo-debug.apk`. Packages: `com.aqaqeer.app.debug`, `com.aqaqeer.app.demo.debug`, production `com.aqaqeer.app`. Demo (**عقاقير — عرض تجريبي**) supplies 40 [verified sample records](demo-data.md), 2 fictional sections, fictional availability/expiry; opens local sample catalog (standard opens real setup). Demo release disabled; debug APKs are not production releases.

Tests/lint need explicit request: `:app:testStandardDebugUnitTest`, `:app:testDemoDebugUnitTest`, flavor `connected…DebugAndroidTest`, production-only lint below. Device/integration prerequisites need separate authorization; a delivered preview never substitutes fresh instrumentation artifacts.

### Desktop APK copies

`assembleDebug` exports both APKs; flavor assemble/install exports only that variant; standard release has its own directory. Export depends on the producer task (failed packaging never copies stale output). Prior copies/originals remain.

- `Desktop/Aqaqeer/standardDebug/Aqaqeer-v0.0.<code>-app-standard-debug.apk`
- `Desktop/Aqaqeer/demoDebug/Aqaqeer-v0.0.<code>-app-demo-debug.apk`

Linux Desktop dir: `XDG_DESKTOP_DIR` from `${XDG_CONFIG_HOME:-$HOME/.config}/user-dirs.dirs` (expands `$HOME`), fallback `Desktop`. Override root: `-Paqaqeer.apkExportDir=...` or `AQAQEER_APK_EXPORT_DIR` (property wins). Disable: `-Paqaqeer.exportApks=false` (incl. isolated/CI). Compile/sync/lint/bundle alone don't export; release copying doesn't configure signing. Default Linux export has historical evidence; Windows/overrides unverified.

## Manual GitHub Actions build

Default branch → **Actions → workflow → Run workflow**; review ref, exact inputs, defaults. Billing/retention/signing safeguards: [CI controls](ci-free-tier.md). VS Code picker setup (workstation-only): `/mnt/Common/General Pograming and IDE Related Guides/VS Code GitHub Actions - Hints and Pickers.md` — completing the last prompt can dispatch immediately; Escape cancels.

All 16 workflows manual (cleanup also daily). Public-repo-only, standard Ubuntu 24.04, full action pins, non-cancelling workflow/ref concurrency. Shared [Android setup](../.github/actions/setup-android/action.yml) after checkout: JDK 21, wrapper verification, separate wrapper/dependency cache restore. Default-branch runs may save caches; other branches restore-only. Debug flavors build via `tools/build_debug.py` (Desktop exports disabled). 11 builds/signs standard release. 06/10 reserve shared codes + sign in debug-signing environment; 11 auto-selects next code from same registry (optional production override, permanent identity). Verification-only unsigned builds claim no distribution/update continuity; installed-update acceptance unverified. 10 publishes debug APKs to GitHub Releases without changing build type/signing.

API 37 installs as **`platforms;android-37.0`** + build-tools `36.0.0`. [SDK reader](../.github/scripts/android_config.py) derives SDK expectations from literal module declarations (rejects ambiguous/unsupported DSL); [CI toolchain config](../.github/android-toolchain.json) owns build-tools version — readable without Gradle. Shared setup verifies `gradlew` tracked executable (`100755`). Missing-platform error: compare configured package ID (incl. minor suffix) with SDK catalog before touching app targets. Execution status: [validation](validation.md#ci-quality-security-and-diagnostics--2026-11-13). [AGP compatibility](https://developer.android.com/build/releases/agp-9-2-0-release-notes).

### Manual quality and security workflows

Review order: **01–05 Checks → 06 Build → 07–08 Verify → 09 Maintenance → 10–11 Publish**. Numbers imply no prerequisites/chaining. Only cleanup also runs daily 03:23 UTC (06:23 Asia/Damascus). Dependabot is outside this numbering.

| Workflow | Purpose |
| --- | --- |
| [01 - Checks - Repository integrity](../.github/workflows/repository.yml) | Links/configuration/redacted credential patterns, CI policy |
| [02 - Checks - Dependency vulnerabilities](../.github/workflows/dependencies.yml) | Runtime/desugaring/build-plugin/KSP coordinates; OSV review with expiring exceptions |
| [03 - Checks - Tests and compilation](../.github/workflows/verification.yml) | JVM flavors (`scope=jvm`) or JVM + debug/instrumentation/release compilation (`scope=all`, default); public JDK vectors both |
| [04 - Checks - Android quality](../.github/workflows/quality.yml) | Both production lint flavors |
| [05 - Checks - Security analysis](../.github/workflows/security.yml) | Java/Kotlin, Python, Actions CodeQL; alerts under Security → Code scanning |
| [06 - Build - Debug APKs](../.github/workflows/android.yml) | Standard/demo/both; independent APK jobs/checksums/diagnostics |
| [07 - Verify - Emulator with visual evidence](../.github/workflows/emulator.yml) | API 29/35 Demo + Android 6 by default; optional API 35 Standard regressions |
| [08 - Verify - Release output](../.github/workflows/release.yml) | R8/resource/native/signature inspection; API 35 + API 23 startup by default |
| [09 - Maintenance - Clear workflow runs and logs](../.github/workflows/cleanup-evidence.yml) | Daily 7-day completed-run retention + manual preview/clear; incl. run APK artifacts |
| [10 - Publish - Debug APKs to GitHub Releases](../.github/workflows/publish-debug.yml) | Build selected debug APKs → release/prerelease/draft |
| [11 - Publish - Release APK to GitHub Releases](../.github/workflows/publish-release.yml) | Auto-reserve next code (optional override), build/sign standard release → artifacts or release/prerelease/draft |
| [12 - Checks - Build tooling](../.github/workflows/build-tooling.yml) | Two `help` runs/config-cache reuse + packaging dry-run; counter must not change |
| [13 - Checks - Secret history](../.github/workflows/secret-history.yml) | Pinned full-history Gitleaks; counts only, never raw findings artifact |
| [14 - Maintenance - Debug release cleanup](../.github/workflows/cleanup-debug.yml) | Preview default; explicit deletion of publisher-owned debug releases/tags only |
| [15 - Maintenance - Actionlint updates](../.github/workflows/actionlint-updates.yml) | Stable upstream version/SHA-256 patch proposal; never executes/applies candidate |
| [16 - Verify - Recovery boundaries](../.github/workflows/recovery.yml) | Hosted current-format restore/export/simulated-maintenance SIGKILL + cold verification; optional measured resource checks |

Workflow 06 flavor defaults `standard`; `both` = independent jobs, `fail-fast=false`, `max-parallel=1`, each job calls the local selector for its flavor only (demo failure can't block standard APK). Manual `branch_preview=true` dispatch from a non-default ref builds an ephemeral test APK (fake static code `2000000001`, AGP debug certificate, 1-day artifact) with no reservation or shared signing; default `false` leaves the reserved/signed `Final` pipeline unchanged. Artifacts: 1-day retention (quota permitting). Summaries retain outcome/provenance; `pipefail` preserves failures through `tee`; ordinary failures attempt diagnostics, cancellation/runner loss may prevent them. Checksums identify bytes, not runtime/signing acceptance.

Actionlint v1.7.12 checksum-pinned via one shared installer (01; plain-text logs). 01 installs checksum-pinned PyYAML before structural policy (incl. local composites). Production lint: approved severities/suppressions kept, warnings reported, errors fail; `--continue` completes other flavor without ignoring failures. CodeQL v4.39.3: manual `java-kotlin` extraction both flavors + no-build Python/Actions, separate categories/artifacts; extended security queries (Java/Kotlin, Python); job-scoped `security-events: write` minimal. Successful scan ≠ zero alerts. [Dependabot](../.github/dependabot.yml): weekly action-pin + Gradle proposals, ≤5 PRs/ecosystem, no auto-merge; Gradle 7-day cooldown; AGP/Kotlin/KSP/Hilt grouped, AndroidX grouped separately. Proposals authorize nothing.

### APK signing and publication

Procedures: [release guide](release.md).

- <a id="publish-debug-apks-on-github-releases"></a>[Publish debug APKs on GitHub Releases](release.md#publish-debug-apks-on-github-releases)
- <a id="signed-release-apks-local-and-github"></a>[Signed release APKs: local and GitHub](release.md#signed-release-apks-local-and-github)
- <a id="understand-the-files-and-names"></a>[Understand the files and names](release.md#understand-the-files-and-names)
- <a id="prepare-signing-once"></a>[Prepare signing once](release.md#prepare-signing-once)
- <a id="choose-and-coordinate-the-version-code"></a>[Choose and coordinate the version code](release.md#choose-and-coordinate-the-version-code)
- <a id="build-and-sign-locally"></a>[Build and sign locally](release.md#build-and-sign-locally)
- <a id="configure-github-signing"></a>[Configure GitHub signing](release.md#configure-github-signing)
- <a id="updates-and-distribution"></a>[Updates and distribution](release.md#updates-and-distribution)
- <a id="installed-update-rehearsal"></a>[Installed-update rehearsal](release.md#installed-update-rehearsal)
- <a id="release-troubleshooting"></a>[Release troubleshooting](release.md#release-troubleshooting)
- <a id="numbering-and-installation-continuity"></a>[Numbering and installation continuity](release.md#numbering-and-installation-continuity)
- <a id="shared-numbering-and-signing"></a>[Shared numbering and signing](release.md#shared-numbering-and-signing)

### Tests and compilation without a device

[Workflow 03](../.github/workflows/verification.yml), `coverage=false` default:

| Input | Selected checks |
| --- | --- |
| `scope=jvm` | Standard + Demo JVM unit tests, public JDK crypto-vector verifier |
| `scope=all` (default) | Above + debug/instrumentation compilation both flavors + standard-release compilation |
| `coverage=true` | Adds per-flavor JVM coverage reports; no percentage gate, no device execution |

2026-11-23 availability/pin/demo batch: ref with source, `scope=all`, `coverage=false`, run 03 manually (added JVM tests auto-discovered; Android additions compiled only; authoring ran nothing). Warning-fix follow-up: `scope=all`, `coverage=true` (same mode as run 45167699776; compiles Compose v2 test sources, executes no Android scheduling checks).

JVM tests preload MockK's Byte Buddy agent via tracked `@Classpath` provider (`-Xshare:off`, `-XX:-EnableDynamicAgentLoading`; shared startup regression verifies instrumentation available) — no second agent version, no warning suppression; coexists with coverage agent. Still needs an authorized 03 run. 03 also retains `build/reports/problems/` when generated (informational notice ≠ failed check).

Matrix `fail-fast: false`, exact `:app:` tasks; JDK job uses [vector verifier](../tools/VerifyCryptoVectors.java) + stdlib exporter. No connected tasks, packaging/reservation, or signing credentials. JVM XML totals distinguish failures/errors/skips; missing/malformed/empty/all-skipped rejected; partial skips visible, no arbitrary failure %. Compilation ≠ runtime acceptance; executed outcomes in [validation](validation.md#current-verification-checkpoint--2026-11-16).

### Hosted emulator screenshots and recordings

Android 6 only (07): `android6_checks=true` (default), `demo_checks=false`, `standard_functional=false`, `android7_boundary=false`, retry fields blank. Jobs merge/package app+instrumentation manifests per flavor. Selection: 13 Demo + 17 Standard cases incl. exchange on fresh API 23/35/23 AVDs. Download `emulator-android6-*-api23-*` within 1 day. [Selection/phases/coverage](test-coverage.md#android-6-preview)

Backup-exchange retry: `android6_checks=true`, `android6_exchange_only=true`, `demo_checks=false`, `standard_functional=false`, `android7_boundary=false`, retry blank → 1 Standard job, 3 invocations (fresh API 23 generates sample → API 35 restore/export return → API 23 restore). `android6_exchange_only` defaults `false`.

Android 7 boundary: `android7_boundary=true`, `android6_checks=false`, `android6_exchange_only=false`, `demo_checks=false`, `standard_functional=false`; blank `android7_retry_methods` = all 7 Standard methods on one API 24 AVD (exact `Class#method` comma list to retry subset; `android7_boundary` defaults `false`; replaces Android 6 profiles; regular 29/35 controlled by own inputs). Runner uses `adb install --no-streaming` both APKs, 2-min/install limit; failure saves installer output, boot/package-service state, package path, relevant logcat. Download `emulator-android7-standard-api24-*` within 1 day. [ADB install options](https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/docs/user/adb.1.md)

Workflow 08 defaults `android6_startup=true`, blank `expected_certificate_sha256` (`false` = API 35 only). `release-startup-<run-id>-api23` artifact: v1 verification (throwaway signer), launch survival, owned cleanup. Distributable preview: workflow 11 `publication=draft`, blank `version_code`; inspect universal/ARM32/ARM64 + each API 23 v1 result before publishing draft as prerelease. Universal = default download for unknown ABI.

07 jobs normally require the default branch; a manual dispatch from another ref must set `allow_non_default_ref=true` (default `false`). Cache saves remain default-branch-only (non-default dispatches restore-only). Default 07 on default branch: `demo_checks=true` → 24 invocations/20 methods per fresh API 29/35 emulator, one at a time. `standard_functional=true` (default false) → 4 serialized API 35 batches (117 functional, 45 storage, 64 sharing, 73 UI methods). Standard+Demo = 347 invocations/317 methods; Android 6 adds 30 selections/phases. Reader death/reboot cases run setup+verification phases. 45-min job bound, standard Ubuntu, 1-day artifacts (`emulator-evidence-api29-*`, `emulator-evidence-api35-*`, `emulator-<batch>-functional-api35-*`).

Targeted Demo retry (29/35): `android6_checks=false`, `demo_checks=true`, `standard_functional=false`, `demo_retry_methods` = exact comma-separated demo selectors (both APIs run only matches; theme variants together; blank = all demo). Targeted Standard retry (35): `android6_checks=false`, `demo_checks=false`, `standard_functional=true`, `standard_batches` = `all` (default) or one batch (`standard`/`storage`/`sharing`/`ui`; unselected batches record zero and skip tooling), `retry_methods` = exact standard allowlist selectors (no spaces/duplicates; unknown fails pre-mutation; validated before Android setup; targeted batch with zero methods skips tooling/packaging/KVM/emulator and records zero; default/full batches fail pre-setup on zero; blank = entire opted-in set). Confirm execution via `results.json`. 16 owns restore/export/maintenance/resource campaigns; 07 owns the two Reader lifecycle cases with process/boot evidence; both offline fixtures. [CI guidance](ci-free-tier.md#emulator-presentation-and-assertion-evidence) owns ownership/capture limits.

[Catalog UX selection](test-coverage.md#catalog-ux-acceptance-automation): 17 Standard API 35 + 3 large-text Demo theme cases per API 29/35. Download both Demo artifacts to review removed-medication card + full-list dialog.

02/03/04/05/07/12 use `.github/scripts/run-gradle-ci.py` (original task args). 12: 600s/invocation incl. retry waits; second config-cache invocation still checked for reuse. CodeQL keeps `--no-build-cache --rerun-tasks`. Packaging 06/08/10/11 set `AQAQEER_CI_RETRY_LOG`: wrapper reserves code once, helper `--command` mode reuses the fully constructed Java command (incl. code); exhausted retries + new dispatch reserve normally. Local/Windows unchanged. Dependency-only HTTP 429: ≤3 attempts, 120s/240s waits. Kotlin-Compose-plugin-marker-only failure before any task: 1 retry after 30s. Compiler/assertion/mixed/signal failures stop immediately. Full log retained; `*.attempt-N.log` per attempt (1-day diagnostics). On a final failure the helper also republishes a bounded excerpt as check annotations (≤9 file/line annotations + 1 grouped annotation with the first 120 matched compiler/failure lines), readable via the Checks API when raw logs/artifacts cannot be downloaded; workflow 03's summary step additionally lists failed JVM testcase names/messages from the XML reports in the step summary and a grouped annotation. Full logs/XML remain in the 1-day diagnostics artifacts. No repo/version/cache changes, no instrumentation reruns, no counter overrides. 03's standard-unit job first runs six mocked retry-boundary methods in `.github/scripts/tests/test_gradle_ci.py` (no Gradle/network; authoring ≠ execution result).

Emulator 07/08/16 cache system-image packages via `.github/actions/cache-system-image`; AVDs recreated every run. [Cache scope/refresh/limits](ci-free-tier.md). Cache setup launches nothing, installs no SDK.

### Clear older CI evidence manually

Daily 03:23 UTC (06:23 Asia/Damascus) cleanup (once on default branch) deletes completed runs >7 days from all workflows incl. Dependabot (attempts, logs, summaries, artifacts). Schedules may delay; public-repo schedules can disable after 60 days inactive ([event behavior](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule)).

Manual: **Actions → 09 → Run workflow** (default branch). `older_than_days` 0–365 (default 7), `scope=all-workflows|emulator`, `dry_run=true` previews. `dry_run=false` deletes; **days=0 clears all completed runs in scope** (`0` preserved as string, no false-value fallback).

```sh
gh workflow run cleanup-evidence.yml -f older_than_days=0 -f scope=all-workflows -f dry_run=false
```

Remote-deletion command, not an execution record. Includes APK artifacts + check history (download/attach to a Release first if they must survive). Never calls release/repository/cache deletion endpoints. Identity/status/age/attempt/updated rechecked pre-delete; pagination completes before mutations; absence confirmed after (≤6 GETs, ≤31s backoff); confirmation never repeats DELETE; unconfirmed runs reported accurately, others continue, job fails if any unresolved. Active/current runs excluded; API/confirmation failures remain failures.

### Read remote logs with GitHub CLI

Machine-local read auth was verified before but may expire; not embedded in workflows.

```sh
gh run list --workflow android.yml --limit 5
gh run view RUN_ID --log-failed
gh run view RUN_ID --log
gh run download RUN_ID --dir ./ci-output/downloads
```

Use real workflow filename + run ID. Logs may exist without artifact upload. Inspect before sharing; ignored `ci-output/` holds public diagnostics only. No background monitoring.

Hosted failure triage uses both channels: full logs/reports stay in step output, step summaries and 1-day artifacts, and final failures also publish bounded grouped check annotations (`Gradle failure excerpt`, `JVM test failures`, `Android lint errors`, `Emulator failures`, `Dependency vulnerabilities`) within GitHub's 10-annotations-per-step / 50-per-job budgets. If raw-log/artifact downloads fail, read the annotations (Checks API `output.summary` is often `null`, so it is not a substitute):

```sh
gh run view RUN_ID --json jobs --jq '.jobs[] | [.databaseId, .name, .conclusion] | @tsv'
gh api --paginate repos/Hjjar-AI/Aqaqeer/check-runs/CHECK_RUN_ID/annotations \
  --jq '.[] | [.path, (.start_line // ""), .title, .message] | @tsv'
```

Annotation titles are stable greps: `Gradle failure excerpt` (compiler/Gradle lines), `JVM test failures` (XML testcase names/messages), `Android lint errors` (lint XML Error issues), `Emulator failures` (results.json non-passed cases). Individual file/line annotations are capped; grouped annotations carry the first bounded excerpt.

## Isolated verification tools

Ignored init files (local-only): `../local/verification/tools/verification.init.gradle` (`.verification.creation.debug`); `../local/verification/tools/preview.init.gradle` (`.preview.debug` + labels from `../local/verification/tools/preview-res/values/strings.xml`). Supply exactly one, from repo root. Authorized standard preview:

```sh
./gradlew --gradle-user-home /opt/android-shared/gradle/user-homes/mhmmd \
  -I local/verification/tools/preview.init.gradle --offline --no-configuration-cache \
  -Paqaqeer.exportApks=false :app:assembleStandardDebug
```

Reserves a normal code. Verify artifact/signer + physical serial before `adb -s <serial> install -r <apk>`; stop on identity conflict. Verification `package…Debug`/`package…DebugAndroidTest` preserve the counter. Fresh app/test IDs, random storage/Keystore namespaces, owned cleanup mandatory when authorized. Email check intercepts intent without sending. [Operations](operations.md#verification-tools) owns private integration-runner procedures.

### Production-only lint

When lint authorized while tests stopped:

```sh
./gradlew --gradle-user-home /opt/android-shared/gradle/user-homes/mhmmd \
  -I .github/production-lint.init.gradle --offline --no-configuration-cache \
  --console=plain --warning-mode fail :app:lintStandardDebug :app:lintDemoDebug
```

[Helper](../.github/production-lint.init.gradle): test-source analysis off, HTML/XML on. Retain fresh reports/logs; reconcile selected tasks; lint reserves no code. Version notices informational. Launcher-shape exception targets `generated/branding/res/drawable-nodpi/aqaqeer_launcher.png` in app build dir. Arabic language splitting disabled; release enables minification/shrinking.

## Fresh initial Room export

Attribution-free Room v1 for fresh installs. [Checked-in export](../app/schemas/README.md) regenerated by hosted KSP at `7048c2c`, byte-compared across 4 jobs, copied verbatim ([validation](validation.md#hosted-completion-batch--2026-11-24)). Later compilation doesn't auto-replace/validate it. On authorized KSP compilation: retain generated export; review entities, attribution-free columns, exact publication-time column, price/currency exclusion, identity hash. Keep earlier evidence dated; never handwrite hashes, add conversions, or wipe incompatible DB. Pending verification: [plan](plan.md); provenance: [schema README](../app/schemas/README.md).

## Repository and release maintenance

<a id="manual-workflows-added"></a>

### Workflow implementation notes

[03 scopes/coverage](#tests-and-compilation-without-a-device) canonical above. Optional per-flavor JVM coverage: AGP JaCoCo 0.8.16, no % threshold/device execution. JVM Test workers only `-Xshare:off`; daemon/APK flags + heap/parallelism unchanged. [Cache policy](ci-free-tier.md#automatic-controls) owns restore/save rules.

07/08 default-branch-only. 08 inspects 3 production outputs + opens universal APK on owned hosted API 35/23 with throwaway signers (default); 30s observation = startup evidence only. Empty `pm path` exit-1 = expected absence; transport errors fail; phase progress/failure JSON identifies boundary. No local emulator/production credential.

Pinned setup-gradle validates wrapper JARs (policy forbids disabling). Workflow checks reject expressions in shell bodies; secrets only in explicit signing-step environments. Raw secret findings stay private; unsigned inspection ≠ distribution acceptance.

### Why hosted retries can download Gradle again

Check actual cache restore count/key first: corrected config can miss old exact key or request never-reached dependencies. SDK Manager metadata checks can occur while packages reused. Wrapper/dependency/SDK-image caches are separate scopes. [Current policy](ci-free-tier.md#automatic-controls) · [Dated observations](validation.md#evidence-custody-and-remaining-limits)

### History scans and cleanup

`python3 tools/scan_history.py --install` fetches missing checksum-pinned Linux x86_64 scanner, runs local history scan. Without `--install`, missing archive = prerequisite error. Existing archive preserved; checksum mismatch rejected, never replaced. Local findings/logs mode 0600 under `local/verification/security/`. Hosted: details temporary, counts only. Scanner execution separately authorized (adding entrypoint didn't run it).

Debug cleanup: defaults >30 days, keeps ≥5 newest identifiable releases + newest per flavor. Releases lacking ownership marker + drafts retained. Deletion rechecks release/assets/tag identity, confirms absence; failures stay failures. No `android-initial-build-*`/`v0.0.*` tag eligible; never scheduled. Release immutability not enabled here (asset/tag protections ≠ whole-release deletion; deleted immutable tag names unreusable). Unique debug tags avoid intended reuse; adoption is a separate decision.

### Keys, collaboration and repository settings

Per permanent identity: two separately stored protected backups; record access control + passphrase recovery; verify access to the original backup before relying on it. Locations/passphrases outside repo; public records hold only fingerprint + custody duties. Losing original key can end ordinary update continuity. Debug/production backups distinguishable. No extra signing-reviewer gate configured.

[Settings review](evidence/repository-review-20261114.md): observed controls/gaps. 2026-11-15: both rulesets in `.github/repository-settings/` applied+verified — shared reservations/production tags can't update/delete; default branch can't force-push/delete. Creation/direct pushes remain; no PR/signature/linear-history/second-person requirement; no bypass actors (intentional protected-history repair = temporarily change ruleset). Private vulnerability reporting, Dependabot alerts, security-update PRs enabled. Server-side full-SHA enforcement deferred; pins/policy remain.

Short-lived branches welcome; `type(scope): summary` commits. Production tags workflow-managed. Optional `.githooks/pre-push` (tree check, skips deletion-only pushes) activates deliberately via `git config core.hooksPath .githooks` — not done here. CODEOWNERS ≠ required approval. Dependency updates explicitly reviewed; nothing auto-merges.

Connection/backup `.aqz`, private-key formats, known workflow output paths ignored. Integrity checker rejects sensitive filenames without reading contents; only exact reviewed public fixture paths may be exempted (none added here).

Third-party notices preserve original runtime-family license texts incl. core-library desugaring + Unicode CLDR. Authorized release builds generate `assets/runtime-components.txt` from production runtime graph + pinned desugaring coordinate; inspection requires that coordinate + both license assets. Reconcile exact transitive coordinates/required notices before first production distribution.

## Shared workstation paths — 2026-11-14

`/opt/android-shared/AGENTS.md` + `/opt/android-shared/README.md` own machine paths. Registered common Gradle home, pinned wrapper/JDK, separate future work dirs; portable helpers keep CI defaults. Preserve outputs, `.idea`, exports, signing material, counters. Historical consolidation/receipts recorded once in [validation](validation.md#shared-workstation-paths--2026-11-14); storage checks don't establish IDE sync/cache performance/local runtime.

### Hosted recovery boundaries

Workflow **16** (fresh owned API-35 AVD `aqaqeer-recovery`, isolated `.verification.creation.debug` APKs, tracked [verification init](../.github/verification.init.gradle)): existing host-managed restore/export/simulated-maintenance cases on current source with actual SIGKILL + cold verifiers; `resources=true` adds two measured legacy History/heap-pressure cases. `scenarios` = comma-separated exact list from `tools/run_restore_process_death.py scenarios()` (retries only); blank = all; `scenarios=none` + `resources=true` + exact `resource_methods` retries resources alone; blank `resource_methods` = both. Prelaunch verifies owned AVD path/optional ID, writes `vm.heapSize=384` (runner's `heap-size` writes unrecognized `hw.heapSize` — [pinned implementation](https://github.com/ReactiveCircus/android-emulator-runner/blob/a421e43855164a8197daf9d8d40fe71c6996bb0d/src/emulator-manager.ts); emulator defines [vm.heapSize](https://android.googlesource.com/platform/external/qemu/+/refs/heads/master/android/avd/hardware-properties.ini)). API-35 guest properties can override AVD: large-history case re-verifies disposable userdebug AVD, reads previous `dalvik.vm.heapgrowthlimit`, sets `384m` with root, verifies fresh zygote + ready package service before fixtures — hosted recovery AVD + this case only, no production changes ([heap properties](https://android.googlesource.com/platform/frameworks/base/+/master/core/jni/AndroidRuntime.cpp)). Runtime max/precondition + guest-property/restart provenance retained (earlier 192-MiB run rejected under production guard). `resources=false` omits both checks on targeted retries. Physical mode keeps explicit-phone requirement; hosted rejects physical/local targets; AVD/user identity, package/signers/install ownership checked pre-mutation. Non-packaging tasks preserve counter. Public fixture evidence: 1-day retention; physical/live, OS low-memory, power loss not established.

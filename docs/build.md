<a id="building-aqaqeer"></a>

<a id="aqaqeer-build-signing-and-release-guide"></a>

# Building Aqaqeer

Use the pinned wrapper and preserve permanent signing identities and consumed version codes. [Numbering](release.md#numbering-and-installation-continuity) owns the current reservation rules; the [initial-baseline record](validation.md#initial-attribution-free-baseline--2026-11-16) documents the one-time reset, which must not be repeated.

## Compact summary

Use JDK 21, Python and the pinned Android SDK. Android Studio and a paid signing service are optional. Build through the wrapper and keep each consumed version code. Reuse the permanent key for updates.

- **Local APKs.** [Build debug](#setup-and-commands) or [build and sign production](release.md#build-and-sign-locally). Production, Standard debug and Demo debug have separate package IDs and storage.
- **Hosted APKs.** Workflow 06 builds debug, 08 inspects release output, 10 publishes debug and 11 packages/signs production. Workflow 11 defaults to the next available code and a draft, with an artifact-only option for signed inspection. [Workflow directory](#manual-quality-and-security-workflows)
- **Signing and updates.** Create keys only for new identities, keep independent backups, and compare the public certificate fingerprint in addition to the APK checksum. [Key setup](release.md#prepare-signing-once) · [Update procedure](release.md#installed-update-rehearsal)

## Reading routes

| What you want to do | Read next |
| --- | --- |
| Understand or prepare a computer without Android Studio | [Pinned toolchain](#pinned-toolchain), then [command-line setup](#set-up-a-computer-without-android-studio) |
| Build standard/demo debug APKs locally | [Setup and commands](#setup-and-commands) |
| Build or publish debug APKs on GitHub | [Manual workflows](#manual-quality-and-security-workflows), then [debug publication](release.md#publish-debug-apks-on-github-releases) |
| Repeat the complete key/signing setup walkthrough | [Prepare both keys and backups](release.md#prepare-signing-once), then [configure both GitHub environments](release.md#configure-github-signing) |
| See what we completed and what remains unverified | [Current signing checkpoint](validation.md), then [remaining signed APK checks](plan.md#rel1--signed-apk-acceptance--p1) |
| Make a signed production APK locally | [Build and sign locally](release.md#build-and-sign-locally) |
| Publish a signed production APK with GitHub | [Configure GitHub signing](release.md#configure-github-signing) |
| Release an update, recover from a failed run or solve a problem | [Updates and distribution](release.md#updates-and-distribution), then [release troubleshooting](release.md#release-troubleshooting) |

Workstation references are indexed at `/mnt/Common/General Pograming and IDE Related Guides/README.md`. The shared collection covers general Actions design, signing, toolchains and recovery. Use this guide and [signing and releases](release.md) for Aqaqeer’s commands and pins.

## Pinned toolchain

| Component | Version |
| --- | --- |
| Gradle wrapper | 9.8.2; official distribution SHA-256 pinned |
| Android Gradle plugin | 9.5.1 |
| Built-in Kotlin / Compose compiler | 2.4.21 |
| KSP / Hilt | 2.3.13 / 2.60.1 |
| Compose BOM / Room | 2026.09.00 / 2.8.5 |
| SQLCipher Community | 4.20.0 |
| DataStore Preferences | 1.2.1 |
| Compile / target / minimum SDK | 37 / 37 / 23 |
| Core library desugaring | 2.1.5 |
| Build JDK / Java bytecode target | 21 / 17 |

Use the pinned [catalog](../gradle/libs.versions.toml) and AGP built-in Kotlin; do not add the deprecated Android Kotlin plugin. The root buildscript explicitly selects patched KGP 2.4.21 using [AGP’s supported override](https://developer.android.com/build/releases/agp-9-0-0-release-notes#runtime-dependency-on-kotlin-gradle-plugin), aligned with Compose/serialization. KSP 2.3.13 retains shared Room/Hilt processor declarations through `ksp.allow.all.target.configuration=true`. Reviewed buildscript and processor constraints address reported transitive advisories; fresh resolved advisory status still needs a dependency scan. Compilation evidence is in [validation](validation.md). Commands below require applicable authorization; [plan](plan.md) records stops, [validation](validation.md) executed evidence.

DataStore 1.2.1 declares API 23 in the published Android manifests. The 1.3.0 Android core declares API 24. Gradle's vector support setting keeps themed illustrations as XML so Compose resolves their colors from the selected app theme. [DataStore releases](https://developer.android.com/jetpack/androidx/releases/datastore#1.2.1) · [Vector drawable compatibility](https://developer.android.com/develop/ui/views/graphics/vector-drawable-resources#backward-compatibility-solution)

## Setup and commands

The lightweight repository check is `python3 .github/scripts/check-repository.py --source-only` when test inspection is not authorized. It checks source/resource/document integrity and rejects UI dimension/hex-colour literals outside the exact UiTokens/Theme definition files, masking Kotlin comments, chars and strings. Add dimensions to named scale/role tokens and colours to palettes/resources; extend definition exceptions only for an explicitly reviewed definition file. Existing workflows already invoke this checker; triggers, dispatch inputs and execution permissions are unchanged. This check does not compile Kotlin, run tests/lint or establish Android behavior.


Local SDK: `/opt/android-shared/Sdk`; canonical Gradle home: `/opt/android-shared/gradle/user-homes/mhmmd`. The POSIX wrapper defaults to that existing cache unless an environment/CLI/system-property override is supplied; Windows uses normal Gradle defaults. Other machines set ignored `local.properties` to their SDK. Python 3.8+ is required by the wrapper version helper (`python3` on POSIX, `python` on Windows).

Diagnose cache ownership/group/ACL/chmod failures before repair; never create a replacement cache to bypass access. Preserve shared SDK/tools and unique downloads; do not merge active binary caches, change global PATH or add experimental AAPT2 overrides. Wrappers use HTTPS/checksums. Online resolution is normal; `--offline` fails on missing artifacts.

### Set up a computer without Android Studio

Use the existing shared JDK, SDK and Gradle cache on the supplied development machine. A machine that already builds this project does not need another SDK or cache. The following sequence is for a new computer or a proven missing prerequisite, not a repair by replacement.

1. Obtain a JDK 21 distribution for your operating system. A JRE alone does not provide all development tools. Point `JAVA_HOME` at that JDK and make its `bin` available in your current terminal session. `java -version` and `javac -version` should identify Java 21; `keytool -help` should open its command help. You do not install `keytool` separately.
2. Install Python 3.8 or newer. `python3 --version` is the POSIX command; Windows uses `python`. The wrapper calls the repository's Python helper before Gradle to reserve packaging versions.
3. Obtain Android SDK Command-line Tools from the official Android developer download page. On a new SDK, arrange the extracted tools so `cmdline-tools/latest/bin/sdkmanager` exists beneath the SDK root, alongside `cmdline-tools/latest/lib`. `ANDROID_HOME` names the SDK root, not the `bin` directory.
4. Install the exact SDK platform and build-tools packages shown below, accepting the SDK licenses yourself. Existing SDK installations should receive only missing packages after ownership and access checks. The SDK's `apksigner`, `zipalign`, `aapt` and `apkanalyzer` support the release helper; Android Studio's editor is not involved.
5. Obtain this repository with Git. Work from its root. Use its `gradlew` or `gradlew.bat`; do not install another Gradle version or invoke an unrelated global Gradle executable.

Example session settings on a new computer; replace both absolute paths with your real directories:

```bash
export JAVA_HOME=/absolute/path/to/jdk-21
export PATH="$JAVA_HOME/bin:$PATH"
export ANDROID_HOME=/absolute/path/to/android-sdk

"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" --licenses
"$ANDROID_HOME/cmdline-tools/latest/bin/sdkmanager" --sdk_root="$ANDROID_HOME" \
  "platforms;android-37.0" "build-tools;36.0.0"
```

These exports affect this shell and its child commands. They do not require editing global system settings. The supplied machine instead uses `ANDROID_HOME=/opt/android-shared/Sdk`; retain its shared cache path. A brand-new POSIX machine without this project's `/opt/android-shared` setup can explicitly select its normal user Gradle home with `export GRADLE_USER_HOME="$HOME/.gradle"`. Do not use that change to bypass permissions on an existing shared cache.

Gradle can locate the SDK through `ANDROID_HOME` or an ignored root `local.properties` containing `sdk.dir=/absolute/path/to/android-sdk`. The signing helper specifically reads `ANDROID_HOME`, so set it even when Gradle already has `local.properties`. Preserve any existing machine configuration. Initial tool/dependency downloads require network access; `--offline` is appropriate only when the required artifacts already exist.

On Windows, use the same JDK and SDK versions, the SDK's `.bat` commands, the project's `gradlew.bat`, and `python` for Python commands. The signing environment examples later are Bash examples; use Git Bash or translate the environment assignments and password prompts for your shell. Windows execution remains unverified. A GitHub-only build needs no local Gradle/Android SDK; creating the key still needs access to JDK `keytool`, and the keystore can be created on another trusted computer.

### Reusing dependencies from other projects

[Gradle properties](../gradle.properties) enable task-output/configuration caching; no remote build cache exists. Use `--no-build-cache` / `--no-configuration-cache` to disable them. Authorized local verification uses the canonical home and `--offline --no-configuration-cache`; historical consolidation/offline-build results belong in validation. Cache reuse/performance, Windows and locking remain unverified.

Signing-only jobs in workflows 06/10/11 set the shared setup's `setup-gradle: 'false'`: JDK/SDK preparation and isolated signer verification remain, while the unused Gradle action/cache restore is skipped. Build and verification jobs keep the default `true`, wrapper validation and existing cache policy. No cache entry is deleted.

Actions builds restore separate wrapper and dependency caches. Emulator jobs also restore an SDK system-image cache. Follow the [hosted cache policy](ci-free-tier.md#hosted-caches) for key shapes, restore order and default-branch saves. Hosted distribution obtains a [shared version reservation](release.md#shared-numbering-and-signing) before the checkout-local wrapper runs.

Gradle jobs set hosted JVM heap caps in the runner's Gradle user properties: 4 GiB for Gradle, 3 GiB for the Kotlin compiler daemon and 2 GiB for each JVM test process. Gradle retains two workers and tests retain one fork. Workstation defaults are 2 GiB for Gradle and 1,536 MiB for tests, with Kotlin's existing inheritance.

The POSIX wrapper optionally selects readable `/opt/android-shared/gradle/dependency-seeds/mukhtabir-v1` as `GRADLE_RO_DEP_CACHE`. Explicit nonempty values win; `AQAQEER_SHARED_DEPENDENCIES=0` disables automatic selection. Point to the parent of `modules-2`, never an active writable cache. Missing optional seeds are skipped without copying/merging. Older seed metadata (`2.106` versus `2.107`) may still require repository resolution; no download-free guarantee follows. [Read-only cache contract](https://docs.gradle.org/current/userguide/dependency_caching.html#sub:shared-readonly-cache).

Prefer targeted compilation when requested:

```sh
./gradlew --gradle-user-home /opt/android-shared/gradle/user-homes/mhmmd \
  :app:compileStandardDebugKotlin :app:compileDemoDebugKotlin
```

Packaging, when requested, selects `standard`, `demo` or `both` explicitly:

```sh
# Pick the flavor to build; no Gradle runs until this command is invoked.
python3 tools/build_debug.py standard --offline
```

Use `demo` for the psychiatry sample app, or `both` for separate sequential wrapper invocations. `--offline` uses existing dependencies and disables configuration-cache reuse for the authorized local check. Omit it when online dependency resolution is authorized. On Windows use `python tools/build_debug.py demo`; the selector uses `gradlew.bat`. `--no-export` disables Desktop copies. `--print-command` prints the selected commands without starting Gradle or reserving a code.

The equivalent individual wrapper tasks are `:app:assembleStandardDebug` and `:app:assembleDemoDebug`. A local `both` request attempts each even if the other Gradle invocation fails and returns nonzero if either failed; each packaging invocation reserves its normal code. Existing shared SDK/cache paths are preserved by the wrapper. This source change does not authorize running any build.

Outputs are `app/build/outputs/apk/standard/debug/app-standard-debug.apk` and `app/build/outputs/apk/demo/debug/app-demo-debug.apk`. Packages are `com.aqaqeer.app.debug`, `com.aqaqeer.app.demo.debug` and production `com.aqaqeer.app`. Demo is labeled **عقاقير — عرض تجريبي** and supplies 40 [verified psychiatry/supportive-care sample records](demo-data.md), two fictional sections and fictional availability/expiry. It opens the local sample catalog; standard opens real setup until configured. Demo release is disabled. Debug APKs are not production releases.

Tests/lint require an explicit request: relevant tasks are `:app:testStandardDebugUnitTest`, `:app:testDemoDebugUnitTest`, flavor-specific `connected…DebugAndroidTest` and the production-only lint command below. Device/integration prerequisites need separate authorization; do not substitute a delivered preview for fresh instrumentation artifacts.

### Desktop APK copies

`assembleDebug` exports both APKs; flavor-specific assemble/install exports only that variant. Standard release has its own directory. Export depends on the artifact producer, preventing failed packaging from copying stale output. Prior copies and original build outputs remain.

- `Desktop/Aqaqeer/standardDebug/Aqaqeer-v0.0.<code>-app-standard-debug.apk`
- `Desktop/Aqaqeer/demoDebug/Aqaqeer-v0.0.<code>-app-demo-debug.apk`

Linux reads `XDG_DESKTOP_DIR` from `${XDG_CONFIG_HOME:-$HOME/.config}/user-dirs.dirs`, expands `$HOME`/`${HOME}`, then falls back to `Desktop`. Override the full export root with `-Paqaqeer.apkExportDir=/absolute/path` or `AQAQEER_APK_EXPORT_DIR` (property wins). Disable copying with `-Paqaqeer.exportApks=false`, including isolated/CI packaging. Compile/sync/lint/bundle alone do not export; release copying does not configure signing. Default Linux export has historical evidence; Windows/overrides remain unverified.

## Manual GitHub Actions build

Once the workflow is on the default branch, select **Actions → workflow name → Run workflow**. Review the selected ref, the exact input values and the defaults shown in the form. See [CI controls](ci-free-tier.md) for billing, retention and signing safeguards.

For workstation-specific VS Code picker setup, see `/mnt/Common/General Pograming and IDE Related Guides/VS Code GitHub Actions - Hints and Pickers.md`. Completing the last prompt can dispatch immediately. Escape cancels the customized input loop.

All sixteen workflows retain manual dispatch; cleanup alone also runs on its approved daily schedule. Jobs are public-repository-only, standard Ubuntu 24.04, with reviewed full action pins and non-cancelling workflow/ref concurrency. Shared [Android setup](../.github/actions/setup-android/action.yml) runs after checkout, selects JDK 21, verifies the Gradle wrapper and restores the separate wrapper and dependency caches. Default-branch runs can save caches; other branches remain read-only. No cache allowance is increased. Each debug APK flavor uses its wrapper assemble task through `tools/build_debug.py`, with Desktop exports disabled. Workflow 11 separately builds/signs the standard release APK. Distribution workflows 06/10 reserve shared version codes and sign in the separate debug-signing environment; workflow 11 automatically selects the next code from the same registry, with an optional production-code override and its permanent release identity. Verification-only unsigned builds do not claim distribution/update continuity. Installed-update acceptance remains unverified. Workflow 10 separately offers manual GitHub Release publication of debug APKs; this does not change their Android build type or signing.

API 37 installs as **`platforms;android-37.0`**, plus build tools `36.0.0`. The [SDK reader](../.github/scripts/android_config.py) derives compile/minimum/target expectations from the current literal module declarations and rejects ambiguous/unsupported DSL; [CI toolchain configuration](../.github/android-toolchain.json) owns the shared build-tools version. No Gradle execution is needed to read these values. Shared setup verifies that Git tracks `gradlew` as executable (`100755`). If SDK setup reports a missing platform, compare the configured package ID with the SDK catalog, including the minor API suffix, before changing the app's SDK targets. Execution status is recorded in [validation](validation.md#ci-quality-security-and-diagnostics--2026-11-13). [AGP compatibility](https://developer.android.com/build/releases/agp-9-2-0-release-notes).

### Manual quality and security workflows

Titles show the suggested review order: **01–05 Checks → 06 Build → 07–08 Verify → 09 Maintenance → 10–11 Publish**. Checks/build/verify remain independent manual workflows; the numbers do not create prerequisites or automatic chaining. Only cleanup also runs daily at 03:23 UTC (06:23 Asia/Damascus). GitHub-managed Dependabot updates are outside this numbering.

| Workflow | Purpose |
| --- | --- |
| [01 - Checks - Repository integrity](../.github/workflows/repository.yml) | Links/configuration/redacted credential patterns and CI policy |
| [02 - Checks - Dependency vulnerabilities](../.github/workflows/dependencies.yml) | Resolve runtime/desugaring/build-plugin/KSP coordinates and review OSV with expiring exceptions |
| [03 - Checks - Tests and compilation](../.github/workflows/verification.yml) | JVM flavors (`scope=jvm`) or JVM plus debug/instrumentation/release compilation (`scope=all`, default); public JDK vectors in both |
| [04 - Checks - Android quality](../.github/workflows/quality.yml) | Workflow actionlint and both production lint flavors |
| [05 - Checks - Security analysis](../.github/workflows/security.yml) | Java/Kotlin, Python and Actions CodeQL; alerts under Security → Code scanning |
| [06 - Build - Debug APKs](../.github/workflows/android.yml) | Choose standard, demo or both; independent APK jobs/checksums/diagnostics |
| [07 - Verify - Emulator with visual evidence](../.github/workflows/emulator.yml) | API 29/35 Demo and Android 6 checks by default, with optional API 35 Standard regressions |
| [08 - Verify - Release output](../.github/workflows/release.yml) | R8, resource, native and signature inspection, with API 35 and API 23 startup by default |
| [09 - Maintenance - Clear workflow runs and logs](../.github/workflows/cleanup-evidence.yml) | Daily seven-day completed-run retention, plus manual preview/clear; includes run APK artifacts |
| [10 - Publish - Debug APKs to GitHub Releases](../.github/workflows/publish-debug.yml) | Build selected standard/demo/both debug APKs, then attach them to a regular release, prerelease or draft |
| [11 - Publish - Release APK to GitHub Releases](../.github/workflows/publish-release.yml) | Automatically reserve the next code (optional override), build/sign standard release, then retain artifacts or publish a release/prerelease/draft |
| [12 - Checks - Build tooling](../.github/workflows/build-tooling.yml) | Two `help` invocations/configuration-cache reuse check and packaging dry-run; counter must remain unchanged |
| [13 - Checks - Secret history](../.github/workflows/secret-history.yml) | Pinned full-history Gitleaks scan; public output contains counts only, never a raw findings artifact |
| [14 - Maintenance - Debug release cleanup](../.github/workflows/cleanup-debug.yml) | Preview by default; explicit deletion of identifiable publisher-owned debug releases/tags only |
| [15 - Maintenance - Actionlint updates](../.github/workflows/actionlint-updates.yml) | Stable upstream version/SHA-256 proposal as a patch; never executes or applies the candidate |
| [16 - Verify - Recovery boundaries](../.github/workflows/recovery.yml) | Isolated hosted current-format restore/export/simulated-maintenance SIGKILL and cold verification; optional measured resource checks |

Workflow 06's **Run workflow → flavor** choice defaults to `standard`; choose `demo` or `both` explicitly. Both expands to independent standard/demo jobs, `fail-fast=false`, serialized with `max-parallel=1`. Each job calls the same local selector for its single flavor, publishes only that APK and retains separately named flavor diagnostics. A demo compilation failure does not prevent a standard job from producing its APK. Other workflows keep their existing scope.

Artifacts upload automatically with one-day retention, subject to quota. Reports/summaries retain command outcome and public provenance; `pipefail` preserves failures through `tee`. Ordinary failures attempt diagnostics, cancellation/runner loss may prevent them. Checksums identify output bytes, not runtime/signing acceptance.

Actionlint v1.7.12 is checksum-pinned through one shared installer; workflows 01 and 04 remain independently runnable and retain plain-text logs/summaries. Workflow 01 installs checksum-pinned PyYAML before structural policy checks, including local composite actions. Production lint preserves approved severities/suppressions, reports warnings and fails errors; `--continue` permits independent flavor completion without ignoring failures. CodeQL v4.39.3 uses manual `java-kotlin` extraction for both production flavors, plus no-build Python/Actions analysis with separate categories/artifacts. Java/Kotlin and Python use extended security queries; job-scoped `security-events: write` remains minimal. A successful scan/upload does not mean zero alerts. Current hosted evidence and remaining checks are separated in the plan and validation.

[Dependabot](../.github/dependabot.yml) proposes weekly action-pin and Gradle updates, with at most five PRs per ecosystem and no auto-merge. Action coverage includes workflows and local composite actions. Gradle proposals have a seven-day cooldown; AGP/Kotlin/KSP/Hilt toolchain changes are grouped for coordinated review, with AndroidX proposals grouped separately. Proposals do not authorize upgrades, builds or tests; pinned application dependencies are unchanged by this CI hardening.

### APK signing and publication

Use the [release guide](release.md) for these procedures.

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

[Workflow 03](../.github/workflows/verification.yml) has two explicit scopes, with `coverage=false` by default:

| Input | Selected checks |
| --- | --- |
| `scope=jvm` | Standard and demo JVM unit tests, plus the public JDK crypto-vector verifier. |
| `scope=all` (default) | The JVM/vector checks above, debug and instrumentation-source compilation for both flavors, and standard-release compilation. |
| `coverage=true` | Add per-flavor JVM coverage reports; no coverage percentage gate or device execution. |

For the 2026-11-23 availability/pin/demo test-alignment batch, select the ref containing the source changes, use **scope = all** and **coverage = false**, then run workflow 03 manually. The added JVM tests are discovered automatically; Android additions are compiled only. Authoring this batch did not run any checks or dispatch this workflow.

Unit-test JVMs preload the Byte Buddy agent already selected by MockK's resolved runtime graph through a tracked @Classpath command-line argument provider. They retain -Xshare:off and disable dynamic attachment with -XX:-EnableDynamicAgentLoading; the shared startup regression checks that instrumentation is available. This avoids adding a second agent version or suppressing future-JVM attachment warnings. Agents remain test-only and coexist with the optional coverage agent. This source configuration still needs an authorized workflow-03 run; no local Gradle execution was used to validate it.

Workflow 03 also retains build/reports/problems/ when Gradle generates it. The informational Problems-report notice is not itself a failed check. For the warning-fix follow-up, use **scope = all**, **coverage = true** to verify the same coverage-enabled mode as run 45167699776. It compiles Compose v2 test sources but does not execute their Android scheduling checks.

The matrix uses `fail-fast: false` and exact `:app:` tasks. The JDK job uses the existing [vector verifier](../tools/VerifyCryptoVectors.java) and standard-library exporter. No connected tasks, packaging/version reservation or signing credentials occur here. JVM XML totals distinguish failures/errors/skips and reject missing, malformed, empty or all-skipped results. Partial skips remain visible without an arbitrary failure percentage. Compilation is separate from runtime acceptance; exact task lists live in the workflow and executed outcomes in [validation](validation.md#current-verification-checkpoint--2026-11-16).

### Hosted emulator screenshots and recordings

To run only the Android 6 profiles in workflow 07, keep `android6_checks=true` (default), set `demo_checks=false`, keep `standard_functional=false` and `android7_boundary=false`, and leave the retry fields blank. The focused jobs merge and package both app and instrumentation manifests per flavor. The selection is 13 Demo cases and 17 Standard cases, including the Standard exchange on fresh API 23, 35, and 23 AVDs. Download `emulator-android6-*-api23-*` within one day. [Selection, phases and coverage](test-coverage.md#android-6-preview)

For a backup exchange retry, set `android6_checks=true`, `android6_exchange_only=true`, `demo_checks=false`, `standard_functional=false` and `android7_boundary=false`. Leave the retry fields blank. This selects one Standard job with three invocations on fresh API 23, 35 and 23 AVDs. It generates a fresh outbound sample, restores it on API 35 and exports a return sample, then restores on API 23. The `android6_exchange_only` input defaults to `false`.

For the separate Android 7 boundary, set `android7_boundary=true`, `android6_checks=false`, `android6_exchange_only=false`, `demo_checks=false` and `standard_functional=false`. Leave `android7_retry_methods` blank to select all seven Standard methods on one API 24 AVD. For a targeted retry, enter exact comma-separated `Class#method` selectors from the API 24 allowlist. The `android7_boundary` input defaults to `false`. When selected, it replaces the Android 6 profiles and leaves the regular API 29/35 selections controlled by their own inputs. The runner uses `adb install --no-streaming` for both APKs on API 24, with a two-minute limit per install. On failure it saves the installer output, boot and package-service state, package path and relevant logcat entries. Download `emulator-android7-standard-api24-*` within one day. [ADB install options](https://android.googlesource.com/platform/packages/modules/adb/+/refs/heads/main/docs/user/adb.1.md)

Workflow 08 defaults to `android6_startup=true` and a blank `expected_certificate_sha256`. Set `android6_startup=false` for API 35 startup only. Its `release-startup-<run-id>-api23` artifact records v1 verification with a throwaway signer, launch survival and owned cleanup. For the distributable preview use workflow 11 with `publication=draft` and blank `version_code`. Inspect the signed universal, ARM32 and ARM64 outputs and each API 23 v1 result before publishing that draft as a prerelease. The universal output is the default download when the phone ABI is unknown.

Run **07 - Verify - Emulator with visual evidence** on the default branch. `demo_checks=true` (default) selects 24 invocations of 20 distinct methods per fresh API 29/35 emulator, one at a time. `standard_functional=true` (default false) selects four serialized API 35 batches with 117 Standard functional, 45 storage, 64 sharing and 68 UI methods. Standard and Demo together select 342 invocations of 312 distinct regular-profile methods. Android 6 adds 30 selections with its own phases. Reader process-death and reboot cases run a setup and verification phase. Each job retains its 45-minute bound and uses standard Ubuntu runners with one-day artifacts. Download `emulator-evidence-api29-*`, `emulator-evidence-api35-*` and `emulator-<batch>-functional-api35-*` within one day.

For a targeted API 29/35 Demo retry, set `android6_checks=false`, `demo_checks=true`, `standard_functional=false` and `demo_retry_methods` to exact comma-separated demo `Class#method` selectors. Both API 29/35 run only matching invocations; repeated theme variants remain selected together. Blank selects all demo checks. Flavor allowlists are separate.

For a targeted API 35 Standard retry, set `android6_checks=false`, `demo_checks=false`, `standard_functional=true` and `retry_methods` to comma-separated exact `Class#method` selectors from the standard allowlist, without spaces or duplicates. Unknown methods fail before device mutation. Selectors are validated before Android setup. An explicitly targeted retry with no methods in a particular batch skips tooling, packaging, KVM and emulator startup and records zero selected invocations. Default and full batches fail before setup if they select zero. Blank `retry_methods` selects the entire opted-in standard set. Use `results.json` to confirm each nonempty batch executed and passed every selected invocation. Workflow 16 owns restore, export, maintenance and resource campaigns. Workflow 07 owns the two Reader lifecycle cases and retains their process or boot evidence alongside the Android assertions. Both use offline fixtures. [CI guidance](ci-free-tier.md#emulator-presentation-and-assertion-evidence) owns ownership/capture limits.

The [catalog UX acceptance selection](test-coverage.md#catalog-ux-acceptance-automation) runs 17 Standard cases on API 35 and the three large-text Demo theme cases on each of APIs 29 and 35. Download both Demo evidence artifacts to review the removed-medication card and the full-list dialog.

Workflows 02/03/04/05/07/12 use `.github/scripts/run-gradle-ci.py` for their selected Gradle checks with the original task arguments. Workflow 12 gives each invocation a 600-second total budget including retry waits and still checks its second configuration-cache invocation for reuse. CodeQL retains `--no-build-cache --rerun-tasks` for extraction. Packaging workflows 06/08/10/11 set `AQAQEER_CI_RETRY_LOG`: the POSIX wrapper reserves its normal code once, then passes its fully constructed Java command (including that code) to the helper's `--command` mode. Dependency-only retries reuse that command; a new dispatch after exhausted retries retains normal new-code reservation. Local wrapper and Windows behavior are unchanged. Confirmed dependency-only HTTP 429 can use up to three attempts with 120- and 240-second waits. A first attempt that stops before any task with only the Kotlin Compose plugin marker resolution diagnostic gets one retry after 30 seconds. Compiler/assertion failures, mixed failures and signal termination stop immediately. The existing log retains the full sequence; adjacent `*.attempt-N.log` files retain each attempt under the same one-day diagnostic upload. It does not change repositories/dependency versions, reset caches, rerun instrumentation, dispatch workflows or override version counters. Workflow 03's standard-unit job first selects six offline mocked retry-boundary methods in `.github/scripts/tests/test_gradle_ci.py`; those never invoke Gradle/network. Their authoring is not an execution result.


Emulator workflows 07/08/16 cache downloaded system-image packages through `.github/actions/cache-system-image`, while recreating their AVDs for every run. Image-cache scope, refresh and storage limits are described in [CI guidance](ci-free-tier.md). Cache setup performs no emulator launch or SDK installation itself.

### Clear older CI evidence manually

Cleanup runs daily at 03:23 UTC (06:23 Asia/Damascus) after its workflow reaches the default branch. It deletes completed runs older than seven days from all workflows, including Dependabot, with their attempts, logs, summaries and attached artifacts. Scheduled runs can be delayed by GitHub; public-repository schedules can be disabled after 60 days without repository activity ([event behavior](https://docs.github.com/en/actions/reference/workflows-and-actions/events-that-trigger-workflows#schedule)).

The manual clear button is **Actions → 09 - Maintenance - Clear workflow runs and logs → Run workflow**, on the default branch. Choose `older_than_days` (0–365, default 7), `scope=all-workflows|emulator` and `dry_run=true` to preview. Set `dry_run=false` to delete; **days=0 clears all completed runs in scope**. A zero-day input is preserved as the string `0`, rather than replaced through a false-value fallback.

```sh
gh workflow run cleanup-evidence.yml -f older_than_days=0 -f scope=all-workflows -f dry_run=false
```

This is a remote deletion command for the reader, not an execution record. Per the user's explicit choice, run deletion includes APK artifacts and check history. Download selected APKs or attach them to a GitHub Release first if they must survive. Cleanup never calls release/repository/cache deletion endpoints. Repository identity, completed status, age, attempt and updated time are rechecked before deletion, pagination completes before mutations, and absence is confirmed afterward with up to six GETs and 31 seconds of bounded backoff for delayed GitHub deletion visibility. Confirmation never repeats DELETE. A still-unconfirmed run is reported accurately while other eligible runs continue; the final job fails if any confirmations remain unresolved. Active/current runs are excluded; API/confirmation failures remain failures.

### Read remote logs with GitHub CLI

Machine-local read authentication was previously verified but may expire; it is not embedded in workflows. From this checkout:

```sh
gh run list --workflow android.yml --limit 5
gh run view RUN_ID --log-failed
gh run view RUN_ID --log
gh run download RUN_ID --dir ./ci-output/downloads
```

Use the chosen workflow filename and a real run ID. Logs can remain available without artifact upload. Inspect raw output before sharing; ignored `ci-output/` holds public diagnostics only. No background monitoring exists.

## Isolated verification tools

Ignored verification init (local-only: `../local/verification/tools/verification.init.gradle`) supplies `.verification.creation.debug`; preview init (local-only: `../local/verification/tools/preview.init.gradle`) supplies `.preview.debug` and resolves its labels (local-only: `../local/verification/tools/preview-res/values/strings.xml`) relative to itself. Supply exactly one, from repository root. An authorized standard preview uses:

```sh
./gradlew --gradle-user-home /opt/android-shared/gradle/user-homes/mhmmd \
  -I local/verification/tools/preview.init.gradle --offline --no-configuration-cache \
  -Paqaqeer.exportApks=false :app:assembleStandardDebug
```

This reserves a normal code. Verify artifact/signer and the physical serial before `adb -s <serial> install -r <apk>`; stop on identity conflict. Verification `package…Debug`/`package…DebugAndroidTest` preserve the counter. Fresh app/test IDs, random storage/Keystore namespaces and owned cleanup are mandatory when checks are authorized. The email check intercepts its intent without sending. [Operations](operations.md#verification-tools) owns private integration-runner procedures.

### Production-only lint

When lint is authorized while tests remain stopped:

```sh
./gradlew --gradle-user-home /opt/android-shared/gradle/user-homes/mhmmd \
  -I .github/production-lint.init.gradle --offline --no-configuration-cache \
  --console=plain --warning-mode fail :app:lintStandardDebug :app:lintDemoDebug
```

The [helper](../.github/production-lint.init.gradle) disables both test-source analysis flags and enables HTML/XML. Retain fresh reports/logs and reconcile selected tasks; lint does not reserve a code. Version notices remain informational. The launcher shape exception targets `generated/branding/res/drawable-nodpi/aqaqeer_launcher.png` within the app build directory. Arabic language splitting is disabled; release enables minification/resource shrinking.

## Fresh initial Room export

Production models define attribution-free Room version 1 for fresh installations. The [checked-in export](../app/schemas/README.md) was regenerated by hosted KSP at `7048c2c`, compared byte-for-byte across four jobs and copied verbatim. See [validation](validation.md#hosted-completion-batch--2026-11-24). Later compilation does not automatically replace or validate the tracked file.

On a separately authorized KSP compilation, retain the generated export and review its entities, attribution-free columns, exact publication-time column, price/currency exclusion and generated identity hash. Keep earlier delivery evidence dated; do not handwrite hashes, introduce conversions or wipe an incompatible database. Use the [current plan](plan.md) for any pending verification and the [schema provenance](../app/schemas/README.md) for the checked-in export.

## Repository and release maintenance

<a id="manual-workflows-added"></a>

### Workflow implementation notes

[Workflow 03 scopes and coverage](#tests-and-compilation-without-a-device) are canonical above. Optional per-flavor JVM coverage uses AGP JaCoCo 0.8.16, with no percentage threshold or device execution. JVM Test workers alone use `-Xshare:off`; daemon/APK flags and existing heap/parallelism settings stay unchanged. See the [hosted cache policy](ci-free-tier.md#automatic-controls) for restore and save rules.

Verification APK workflows 07/08 are default-branch-only. Workflow 08 inspects the three production outputs and separately opens the universal APK on owned hosted API 35 and API 23 emulators with throwaway signers by default. Its 30-second process observation is startup evidence only. Empty Android `pm path` exit-1 is expected absence; transport errors remain failures, and phase progress/failure JSON identifies the boundary. No local emulator or production signing credential is used.

The pinned setup-gradle action validates wrapper JARs; policy forbids disabling it. Workflow checks reject expressions inside shell bodies and permit secrets only in explicit signing-step environments. Keep raw secret findings private and unsigned inspection separate from distribution/update acceptance.

### Why hosted retries can download Gradle again

Check the actual cache restore count and key. A corrected configuration can miss an old exact key or request dependencies that an earlier failed job never reached. SDK Manager metadata checks can occur while installed packages are reused. Wrapper, dependency and SDK/image caches have separate scopes. [Current caching policy](ci-free-tier.md#automatic-controls) · [Dated cache observations](validation.md#evidence-custody-and-remaining-limits)

### History scans and cleanup

`python3 tools/scan_history.py --install` explicitly obtains the missing checksum-pinned Linux x86_64 scanner and runs the local history scan. Without `--install`, a missing archive is a prerequisite error. It preserves an existing archive and rejects checksum mismatches instead of replacing it. Local findings/logs have mode 0600 under a private run directory in `local/verification/security/`. Hosted mode keeps detailed findings temporary and prints counts only. Scanner execution is separately authorized; adding this entrypoint did not run it.

Debug cleanup defaults to older than 30 days, keeping at least five newest identifiable releases and the newest for each flavor. Legacy releases lacking the new ownership marker and drafts are retained. Deletion rechecks release/assets/tag identity and confirms absence; failures remain failures. No `android-initial-build-*` or `v0.0.*` tag is eligible. It never runs on a schedule. GitHub release immutability is not enabled by this change: asset/tag protections differ from whole-release deletion, and deleted immutable tag names cannot be reused. Unique debug tags avoid intended reuse, but setting adoption remains a separate decision.

### Keys, collaboration and repository settings

For each permanent signing identity, maintain two separately stored protected backups, record who controls access and how the passphrase is recovered, and verify access to the original backup before relying on it. Keep locations/passphrases outside the repository. Record only the public fingerprint and custody responsibilities in public records. Loss of the original key can end ordinary update continuity. Debug and production backups must remain distinguishable. No additional signing reviewer gate is configured.

The [settings review](evidence/repository-review-20261114.md) records observed controls and gaps. On 2026-11-15 the two rulesets in `.github/repository-settings/` were applied and verified: shared reservations/production tags cannot be updated/deleted, and the default branch cannot be force-pushed/deleted. Creation/direct pushes remain available. They do not require PRs, signatures, linear history or another person's review. There are no bypass actors; intentional protected-history repairs require temporarily changing the affected ruleset. Private vulnerability reporting, Dependabot alerts and security-update PRs are enabled. Server-side full-SHA enforcement remains deferred; existing action pins and source policy remain in place.

Use short-lived branches when useful and `type(scope): summary` commit titles. Production tags are workflow-managed. The optional `.githooks/pre-push` checks the working tree and skips deletion-only pushes; activation is a deliberate local choice (`git config core.hooksPath .githooks`), not performed by this change. CODEOWNERS does not imply required approval. Dependency updates retain explicit review; nothing auto-merges.

Connection/backup `.aqz` files, private-key formats and known workflow output paths are ignored. The integrity checker rejects sensitive filenames without reading contents; only exact explicitly reviewed public fixture paths may be exempted. No new fixture exemptions are established by this change.

The third-party notices preserve original runtime-family license texts and include the core library desugaring and Unicode CLDR licenses. Authorized release builds generate `assets/runtime-components.txt` from the production runtime graph and add the pinned desugaring coordinate. Release inspection requires that coordinate and both license assets. Reconcile exact transitive runtime coordinates and any additional required notices before first production distribution.

## Shared workstation paths — 2026-11-14

`/opt/android-shared/AGENTS.md` and `/opt/android-shared/README.md` own machine paths. Use the registered common Gradle home, pinned wrapper/JDK and separate future work directories; portable helpers retain CI defaults. Preserve current outputs, `.idea`, exports, signing material and version counters. Historical cache consolidation and retained-data receipts are recorded once in [validation](validation.md#shared-workstation-paths--2026-11-14); storage checks do not establish IDE sync, cache performance or local runtime behavior.

### Hosted recovery boundaries

Workflow **16 - Verify - Recovery boundaries** uses a fresh owned API-35 AVD named `aqaqeer-recovery`, isolated `.verification.creation.debug` APKs and the tracked [verification init](../.github/verification.init.gradle). It runs the existing host-managed restore/export/simulated-maintenance cases against current source with actual SIGKILL and cold verifiers; `resources=true` also runs the two measured legacy History/heap-pressure cases. Optional `scenarios` is a comma-separated exact list from `tools/run_restore_process_death.py scenarios()` for failed/unexecuted retries; blank selects all current scenarios. `scenarios=none`, `resources=true` and an exact `resource_methods` selection retry resources without repeating recovery scenarios. Blank `resource_methods` selects both. The prelaunch helper verifies the owned AVD registration path and any optional AVD ID and writes `vm.heapSize=384` in its fresh config. The pinned runner's `heap-size` option writes the unrecognized `hw.heapSize` key ([pinned implementation](https://github.com/ReactiveCircus/android-emulator-runner/blob/a421e43855164a8197daf9d8d40fe71c6996bb0d/src/emulator-manager.ts)); the emulator defines [vm.heapSize](https://android.googlesource.com/platform/external/qemu/+/refs/heads/master/android/avd/hardware-properties.ini). API-35 guest properties can override the AVD setting: the large-history case therefore verifies the owned disposable userdebug AVD again, reads its previous growth limit, sets `dalvik.vm.heapgrowthlimit=384m` with root, and verifies a fresh zygote and ready package service before installing fixtures. This is restricted to the hosted recovery AVD and this resource case; no production manifest/guard changes. The runtime consumes the [Dalvik heap properties](https://android.googlesource.com/platform/frameworks/base/+/master/core/jni/AndroidRuntime.cpp). Guest properties, runtime-restart provenance and the fixture's actual runtime maximum/precondition are retained. The earlier 192-MiB run rejected the large-history case under the production memory guard. `resources=false` omits those two checks on targeted retries. Physical mode keeps its explicit phone requirement; hosted mode rejects physical/local targets and checks AVD/user identity, package/signers/install ownership before mutations. Non-packaging tasks must preserve the counter. Public fixture evidence has one-day retention; physical/live, OS low-memory termination and power loss are not established by this workflow.

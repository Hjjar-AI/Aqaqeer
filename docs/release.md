# Aqaqeer APK signing and releases

Use the permanent signer and preserve consumed version codes. Review the [build toolchain](build.md#pinned-toolchain) first. The [build guide](build.md#manual-quality-and-security-workflows) lists the workflow files and exact inputs. [CI controls](ci-free-tier.md) cover runner, billing and storage policy. [Validation](validation.md) records which revisions and artifacts passed particular checks.

| Task | Go to |
| --- | --- |
| Set up or recover the signing identities | [Prepare signing once](#prepare-signing-once) |
| Select the next version | [Local and hosted numbering](#numbering-and-installation-continuity) |
| Build and sign production on this workstation | [Build and sign locally](#build-and-sign-locally) |
| Sign and publish production through Actions | [Configure GitHub signing](#configure-github-signing) |
| Publish debug APKs | [Workflow 10](#publish-debug-apks-on-github-releases) |
| Distribute or rehearse an update | [Updates and distribution](#updates-and-distribution) · [Installed-update rehearsal](#installed-update-rehearsal) |
| Recover from a failed build, signing job or publication | [Release troubleshooting](#release-troubleshooting) |

## Numbering and installation continuity

Each full wrapper `assemble*`, `bundle*`, `install*`, `build`, `buildNeeded` or `buildDependents` invocation atomically reserves a locked `local/versioning/last-code.txt` code before Gradle/configuration-cache lookup. The counter is shared across local invocations; independently selected flavors reserve separately, and demo adds `-demo`. Failed packaging consumes the code, even before Gradle starts. Clean does not reset it; compile/test/lint/sync/help/version/dry-run do not advance it. A fresh checkout starts at 1.

Use full task names; abbreviations are unsupported. Preserve the [Python helper](../gradle/build_version.py) integration when regenerating wrappers. It supplies reserved `aqaqeer.buildCode`; never override/reset it manually. For coordinated production numbering, `AQAQEER_MIN_BUILD_CODE` may raise the next wrapper reservation without replacing its lock/counter; non-packaging commands ignore the floor. Run in this checkout or select it with `-p`. Direct Gradle/IDE packaging without reservation is rejected; sync/non-packaging uses a read-only provider. New versions normally invalidate packaging configuration-cache reuse; task-output caching is separate. Cross-machine release coordination, Windows and concurrent locking remain unverified.

Updates require the original package and signer. No release key is supplied. Never uninstall/clear existing data or substitute a fresh identity to bypass a signer conflict.

## Publish debug APKs on GitHub Releases

Open **Actions → 10 - Publish - Debug APKs to GitHub Releases → Run workflow** on the default branch. Choose `flavor=standard|demo|both` (default standard) and `publication=release|prerelease|draft` (default prerelease). Workflow 06 produces temporary Actions artifacts; workflow 10 also publishes the signed bundles to a GitHub Release.

The workflow reserves a shared `android-initial-build-N` code, builds selected flavors independently with fail-fast off, and signs through the isolated permanent `debug-signing` identity. After all selected signed bundles pass checksum/receipt checks, the publisher creates `debug-<run number>-<attempt>` at the exact source SHA and attaches APKs, metadata and checksums. All three debug publication modes set **Latest=false**; draft remains unpublished. Release assets survive workflow-run cleanup, while intermediate artifacts expire after one day. A failed signing/publishing job can reuse successful same-run bundles within retention; a new packaging attempt needs a fresh dispatch/reservation. Do not delete failed reservations or overwrite an existing Release.

These are debuggable APKs with distinct standard/demo packages; preserve the signer for future updates and never uninstall/clear pharmacy data to bypass a mismatch. The tag/run number is separate from the embedded version; new release titles and notes show the reserved APK version code. [Signing setup](#prepare-signing-once) and [shared reservation rules](#shared-numbering-and-signing) are canonical. Reservation/publication jobs alone receive their scoped write permissions; the built-in token remains subject to repository rules.

## Signed release APKs: local and GitHub

Workflow 11 produces the production **standard** package `com.aqaqeer.app`, with shrinking enabled and debugging disabled. Demo release remains disabled. Workflow 10 continues to publish debug packages. Android release signing requires a permanent private key, its alias/passwords, and the expected public certificate SHA-256 fingerprint. Reuse the original key for any existing production installation; the debug packages have different package names and cannot be updated into production in place. Keep an independent secure backup of the key/passwords; see [Android signing guidance](https://developer.android.com/studio/publish/app-signing).

### Understand the files and names

| Item | Meaning | What you do with it |
| --- | --- | --- |
| Signing private key | The cryptographic identity used to sign app updates | Create once for a new production app; preserve it for later releases |
| Keystore | The private file containing the key and its certificate; this guide uses `release.jks` | Keep it in protected ignored storage and back it up securely |
| Alias | The name of the key entry inside the keystore; the example is `aqaqeer` | Use the same value in local settings and GitHub's alias secret |
| Store password / key password | Passwords used to unlock the keystore and key entry | Keep them private; PKCS12 commonly uses the same password for both |
| Certificate SHA-256 fingerprint | A public identifier for the signing certificate | Read it with `keytool -list -v`; configure it as the expected signing identity |
| APK SHA-256 checksum | A public identifier for one exact APK file | Compare it with the release's checksum list; it is not the certificate fingerprint |
| `versionCode` | Android's numeric update version | Choose a higher production code for the next release |
| `versionName` | The version shown to users | This project's current format is `0.0.<versionCode>` |
| Git tag | A repository reference to a source commit | Hosted reservation uses `android-initial-build-N`; production Release publication uses `v0.0.N` |
| GitHub Release | A page with a tag, notes and downloadable files | Publish it normally, label it prerelease, or save it as a draft |

A file extension such as `.jks` does not determine the actual keystore format. The command below explicitly creates PKCS12 content; the filename remains `release.jks` to match this guide's examples. Existing JKS/PKCS12 stores can be used with their existing aliases and passwords. The release keystore is separate from Android Keystore keys used internally by the installed app to protect pharmacy storage. It is also separate from the pharmacy admin PIN and Telegram connection keys.

An Android **release build** and a GitHub **Release page** are separate choices. A GitHub Release page can contain a debug APK. Selecting `release` in workflow 10 changes the page label, while the attached APK remains a debug build. Workflow 11 builds the Android release variant before signing it. Draft versus prerelease versus release changes visibility/labeling; it does not create or replace a signing key.

### Prepare signing once

For an existing installation, recover the original production or debug key and skip key creation. Use the creation steps only for a new signing identity.

**1. Open the project in a Bash terminal.** The examples use Linux/JDK `keytool`; Android Studio is optional. Run the commands from the repository root, not the shared key store.

```bash
cd "/mnt/Common/IT Projects/Aqaqeer"
umask 077
mkdir -p local/signing
```

`umask 077` requests restrictive creation permissions for this terminal and its child commands: normally files are owner-readable/writable (`600`) and directories owner-accessible (`700`). It does not encrypt files, change existing permissions or persist across new terminals. Inherited ACLs or tool-specific creation modes can affect the result; explicitly protect the finished files below.

**2. Create the production key once, only if `local/signing/release.jks` does not exist.**

```bash
keytool -genkeypair -v \
  -keystore local/signing/release.jks \
  -storetype PKCS12 \
  -alias aqaqeer \
  -keyalg RSA -keysize 3072 \
  -validity 10000 \
  -dname "CN=Aqaqeer Release"
```

Choose and confirm a password at the hidden terminal prompts; typing shows no characters. Save it in a password manager, never in this document or a command argument. This creates a PKCS12 keystore despite the `.jks` filename. For these PKCS12 commands, use the same password for the store and key password fields later. `3072` is the RSA key size and `10000` is certificate validity in days. The certificate subject is public metadata, not a pharmacy login.

**3. Create the separate debug key once, only if `local/signing/debug.jks` does not exist.**

```bash
keytool -genkeypair -v \
  -keystore local/signing/debug.jks \
  -storetype PKCS12 \
  -alias aqaqeer-debug \
  -keyalg RSA -keysize 3072 \
  -validity 10000 \
  -dname "CN=Aqaqeer Debug"
```

Choose a different password and save it separately. This identity is permanent for future hosted debug updates; it is not the disposable runner-generated debug key and must not be substituted for the production identity.

**4. Protect the original files and back them up.**

```bash
chmod 700 local/signing
chmod 600 local/signing/release.jks local/signing/debug.jks
```

Use a private store outside the checkout, organized as `keys/<Project>/release.jks` and `keys/<Project>/debug.jks`, with a separate subfolder per project. Retain the original files under ignored `local/signing/`. Copy without overwriting an existing different key; compare copies byte-for-byte without printing or hashing private key contents. Protect store/project directories with mode `700` and key files with mode `600`. Keep aliases/passwords in the password manager and public fingerprints with the signing configuration. Record actual private backup locations outside the repository.

The shared store used in this setup is on the same drive as the project. It is useful organization and a second copy; keep protected backups on separate storage as well. Current backup completion is recorded in validation. `.gitignore` protects against accidental tracking; it does not encrypt files or provide recovery.

**5. Obtain each public certificate SHA-256 fingerprint.**

```bash
keytool -list -v \
  -keystore local/signing/release.jks \
  -alias aqaqeer

keytool -list -v \
  -keystore local/signing/debug.jks \
  -alias aqaqeer-debug
```

Enter the corresponding password locally for each command. Under **Certificate fingerprints**, copy **SHA256**, not SHA1 or an APK checksum. Each key has its own fingerprint; do not swap them. Fingerprints are public; private keys and passwords remain private. The helpers accept colon-separated or plain hexadecimal SHA-256 and normalize case/colons. Record the actual values in GitHub environment variables, not in this walkthrough.

If `keytool` is absent, check the existing JDK tools/PATH first. If an alias already exists, preserve that keystore and inspect the existing alias; do not delete or regenerate it to bypass the message.

### Choose and coordinate the version code

A version code is a whole number between 1 and 2099999999 for this project. It does not come from Google, a certificate authority or a purchase. You choose the next coordinated production number, and the wrapper records it when packaging starts. The current app version string follows that integer: code `41` produces `0.0.41`.

Before selecting a number, compare the latest distributed production code, the local packaging counter and all hosted `android-initial-build-N` reservations. The local counter is `local/versioning/last-code.txt`; it includes this checkout's debug packaging as well. Read it without editing it. Hosted reservations are visible in GitHub's tag list. If the highest relevant number is 40, use 41 or a higher unused number. If a failed hosted run already reserved 41, use at least 42. Gaps are valid. Do not lower a counter or delete a tag to fill a gap.

There is no universal first-release number. Code 1 is possible only if there is no higher relevant version or reservation to preserve. When moving existing pharmacy data between packages, also respect any retained minimum-app-version requirement; rebuilding at a lower code does not bypass it. A GitHub workflow's run number is not automatically the embedded APK version. Debug tags such as `debug-7-1` are not production version codes.

The wrapper advances its local counter while holding its lock before Gradle starts. A failed local packaging command consumes that code. A floor can raise the next reservation, but cannot force it below an existing counter. For example, with a local counter of 50 and a floor of 41, the actual next code is 51. Read the build output/metadata for the actual number instead of assuming the floor was used verbatim.

Workflow 11 creates its durable hosted reservation before starting the unsigned build. It rejects an input at or below the highest existing hosted reservation. It cannot discover a local release that you have never recorded/shared with GitHub. Coordinate local and hosted distributions yourself and do not run them concurrently. Each new code on either side must be chosen with the other side's history in mind; the workflow does not merge local counters automatically.

### Build and sign locally

Use the pinned JDK/SDK/Python setup above. Select a production code greater than every locally distributed production version and hosted `android-initial-build-N` reservation. Do not distribute releases from local and hosted workflows concurrently. The optional `AQAQEER_MIN_BUILD_CODE` is a floor for the wrapper's next normal reservation, not a forced version override: it chooses `max(previous counter + 1, floor)`, keeps the lock/counter, and never decreases or resets it. Example `123` below must be replaced with your chosen code; omit the variable for ordinary next-local-code packaging when the local counter already includes all distributed production codes.

```bash
AQAQEER_MIN_BUILD_CODE=123 ./gradlew --no-daemon --console=plain \
  --no-configuration-cache -Paqaqeer.exportApks=false -Paqaqeer.releaseApkSet=distribution :app:assembleStandardRelease
```

A successful build creates the unsigned APK, `output-metadata.json` and fresh R8/resource evidence. Then configure signing in the same Bash session, reading passwords without putting them in command history:

The unsigned build is normally under `app/build/outputs/apk/standard/release/`; its exact APK filename is listed in `output-metadata.json`. It is not the installable signed result. Building only `:app:assembleStandardRelease` does not ask for the keystore or sign the APK in this repository. The signing helper needs the APK metadata and fresh mapping/resource files from the successful build. Do not mix a copied old APK with another build's metadata/mappings.

```bash
export ANDROID_HOME=/opt/android-shared/Sdk
export AQAQEER_RELEASE_KEYSTORE="$PWD/local/signing/release.jks"
export AQAQEER_RELEASE_KEY_ALIAS=aqaqeer
export AQAQEER_RELEASE_CERT_SHA256=YOUR_PUBLIC_CERTIFICATE_SHA256
read -r -s -p 'Keystore password: ' AQAQEER_RELEASE_STORE_PASSWORD
export AQAQEER_RELEASE_STORE_PASSWORD
read -r -s -p 'Key password: ' AQAQEER_RELEASE_KEY_PASSWORD
export AQAQEER_RELEASE_KEY_PASSWORD
python3 tools/sign_release.py
unset AQAQEER_RELEASE_STORE_PASSWORD AQAQEER_RELEASE_KEY_PASSWORD
```

Replace `YOUR_PUBLIC_CERTIFICATE_SHA256` with the fingerprint you recorded. That placeholder is deliberately invalid and will not sign successfully. The private local keystore path is supplied through `AQAQEER_RELEASE_KEYSTORE`; do not also set `AQAQEER_RELEASE_KEYSTORE_BASE64` in a local session. The helper accepts exactly one source. Re-enter passwords after opening a new terminal; the guide does not save them in source, command history or a generated settings file.

Use your installed SDK path if it differs. For a PKCS12 keystore, the key password is normally the store password. The [signing helper](../tools/sign_release.py) checks alignment, signs a temporary copy using password environment references, then runs the existing [release inspector](../.github/scripts/check-release.py) with the expected certificate and actual version. It rejects a debug/wrong signer, wrong package/version, debuggable manifest, missing shrinker/license/resource evidence and native/alignment failures. It preserves the unsigned original and existing output directories. Successful signed output goes to `local/release/v0.0.<code>/` with `release-info.json` and `SHA256SUMS.txt`; choose a different parent via `--output-directory` to retain another copy. `ci-output/release/` contains public inspection evidence. This performs artifact inspection, not app runtime/update installation acceptance. [apksigner reference](https://developer.android.com/tools/apksigner).

For a successful code-41 signing operation, the retained distribution directory contains:

```text
local/release/v0.0.41/
  Aqaqeer-v0.0.41-release.apk
  release-info.json
  SHA256SUMS.txt
```

Check the receipt's `versionCode`, `versionName`, `certificateSha256` and APK hash. Only the public receipt and package files are intended for sharing. `SHA256SUMS.txt` covers the signed APK and receipt, not the keystore. The helper does not overwrite an existing version directory. If signing failed before producing a retained directory, fix the signing configuration and sign the same successful unsigned build again; that does not package or reserve another code. If you run Gradle packaging again, its normal counter advances.

You can verify the public output's checksums from inside its directory:

```bash
cd local/release/v0.0.41
sha256sum --check SHA256SUMS.txt
```

Replace 41 with the actual code and return to the project root before another project command. These checks confirm matching bytes, not successful installation or clinical correctness. The signing helper's signature/certificate check is a separate step already performed before these files were retained.

Share the signed APK directly, or attach the signed APK, release-info and checksum files to a GitHub Release at its actual source commit. A local APK does not require GitHub, Telegram credentials, Play Console or a paid signing service.

### Configure GitHub signing

The workflow signing references already exist; creating keys does not automatically upload them. No private key/password belongs in Gradle, YAML, tracked `.properties`, chat or issue text. Use the original production key for local and hosted releases. For local signing, `AQAQEER_RELEASE_KEYSTORE` selects its protected file; the shared backup location requires no source-code path change.

**6. Confirm the repository and default branch.** This setup targets [Hjjar-AI/Aqaqeer](https://github.com/Hjjar-AI/Aqaqeer), whose verified default branch is **`Final`**. Both signing environments now allow `Final`. For another repository or a later rename, use its actual default branch. The workflows read `github.event.repository.default_branch` automatically, but environment branch rules must be kept aligned separately.

**7. Create the two environments under [Settings → Environments](https://github.com/Hjjar-AI/Aqaqeer/settings/environments).**

- Name them exactly **`release-signing`** and **`debug-signing`**.
- In each, choose **Deployment branches and tags → Selected branches and tags** and add a **Branch** rule for **`Final`**.
- Leave required reviewers unset, as chosen for this project. Keep any other existing safeguards unless intentionally changing them.

**8. Add the fingerprint as an Environment variable in each environment.** Use **Add variable**, not **Add secret**, for these public values.

| Environment | Variable | Value |
| --- | --- | --- |
| `release-signing` | `AQAQEER_RELEASE_CERT_SHA256` | SHA256 from `release.jks`, alias `aqaqeer` |
| `debug-signing` | `AQAQEER_DEBUG_CERT_SHA256` | SHA256 from `debug.jks`, alias `aqaqeer-debug` |

**9. Add three Environment secrets in each environment.** Use **Add environment secret**, not **Add variable**. Enter passwords directly in GitHub's secret UI; their values are not documented here.

| Environment | Secret | Value |
| --- | --- | --- |
| `release-signing` | `AQAQEER_RELEASE_KEY_ALIAS` | `aqaqeer` |
| `release-signing` | `AQAQEER_RELEASE_STORE_PASSWORD` | Production keystore password |
| `release-signing` | `AQAQEER_RELEASE_KEY_PASSWORD` | Same production password for this PKCS12 setup |
| `debug-signing` | `AQAQEER_DEBUG_KEY_ALIAS` | `aqaqeer-debug` |
| `debug-signing` | `AQAQEER_DEBUG_STORE_PASSWORD` | Debug keystore password |
| `debug-signing` | `AQAQEER_DEBUG_KEY_PASSWORD` | Same debug password for this PKCS12 setup |

**10. Upload each keystore directly as the fourth Environment secret.** These commands perform remote secret writes when explicitly run. Use them only for the intended existing keys/environments after authenticating GitHub CLI to the intended account. The GNU/Linux Base64 pipeline avoids displaying the encoded key or creating another private file. Base64 is encoding, not encryption; GitHub stores the result as an encrypted secret.

```bash
cd "/mnt/Common/IT Projects/Aqaqeer"
set -o pipefail

test -s local/signing/release.jks &&
  base64 -w0 local/signing/release.jks |
  gh secret set AQAQEER_RELEASE_KEYSTORE_BASE64 \
    --repo Hjjar-AI/Aqaqeer --env release-signing

test -s local/signing/debug.jks &&
  base64 -w0 local/signing/debug.jks |
  gh secret set AQAQEER_DEBUG_KEYSTORE_BASE64 \
    --repo Hjjar-AI/Aqaqeer --env debug-signing
```

Wait for success on each command. If authentication or upload fails, resolve it before proceeding. Do not run `base64` alone in a logged/shared terminal. A different OS needs its equivalent no-wrap encoding command. No personal access token is required by the workflows themselves. Keep repository Actions permissions compatible with pinned actions and scoped token writes; tag rules must permit creation of `android-initial-build-N` / `v0.0.N`.

**11. Verify configuration presence without exposing values.** Each environment should have **four secrets**, **one certificate variable** and the **`Final` branch rule**. Name/rule checks do not retrieve secret values or prove that uploaded keys, aliases, passwords and fingerprints agree. That boundary is established by an authorized signing run and artifact inspection.

If VS Code still shows `Value 'release-signing' is not valid` / `Value 'debug-signing' is not valid` or unknown secret/variable context warnings after the configuration is confirmed, run **Ctrl+Shift+P → Developer: Reload Window**, then reopen the workflow. **GitHub Actions: Refresh** is also available in the installed extension. If warnings persist, check the extension's signed-in account and access to the same repository. Do not replace valid secret references with literal credentials.

**12. Start with the manual repository check.** Open [01 - Checks - Repository integrity](https://github.com/Hjjar-AI/Aqaqeer/actions/workflows/repository.yml), click **Run workflow**, select **`Final`**, and wait for its result. This checks source/configuration/workflow integrity without building or signing an APK. Use the current results in [validation](validation.md) before deciding whether another run is needed; setup instructions do not authorize dispatch, publication or installation.

For a later explicitly requested production publication, push the workflow/helper changes to the default branch, then open **Actions → 11 - Publish - Release APK to GitHub Releases → Run workflow**:

1. Select the **default branch**; all other branches are refused before mutation.
2. Leave `version_code` blank to select the next shared code automatically when the reservation job runs. No number needs to be remembered or updated after a push. To coordinate a locally distributed build unknown to the registry, optionally enter a positive whole number below 2100000000 that exceeds every local distributed code and hosted reservation.
3. Choose `publication=release|prerelease|draft`; default **draft**. Release marks Latest, prerelease publishes with its label, draft remains unpublished.

The three jobs appear in order as **reserve**, **build** and **publish**. The build job packages unsigned output without receiving the signing secrets. The publish job downloads that exact run's unsigned output and shrinker evidence, signs it, checks the expected public certificate and version, and only then invokes GitHub Release creation. The signing job may wait at your configured environment approval gate. Passing reservation alone does not mean a build or publication succeeded.

After a successful published run, open the repository's **Releases** page and find `v0.0.<code>`. Under its downloadable assets, use `Aqaqeer-v0.0.<code>-universal-release.apk`. GitHub's automatically generated source-code ZIP/tar archives are not Android apps. A draft is visible only to users with the relevant repository access until published. You can review the attached files/notes and publish that same draft from the Releases page; this action does not rebuild or re-sign the APK.

Workflows 10 and 11 show the previous shared reservation, selected version and source commit in the **APK version** run summary. Their downstream job names include the selected version. Selection reads the live registry under the shared reservation lock; the dispatch form has no hardcoded current version. Pushing commits alone does not consume a version code. Each run still builds its own exact source commit, even if you push more commits while it is queued or running.

The reservation job records `android-initial-build-<code>` at the exact source SHA before packaging, rejecting codes at or below any existing reservation. Preserve these tags after failures, draft deletion and workflow cleanup. Repository rules must allow the workflow token to create these tags and the final `v0.0.<code>` tag/Release. A failed reservation/API response is not blindly retried. If reservation or packaging fails/interruption occurs, start a new dispatch with a higher code; re-running packaging is refused. A failed **signing/publishing job only** can be rerun against the same successful unsigned bundle while its one-day retention lasts. Expired bundles require a new full dispatch/code. Local releases are not registered automatically: coordinate them and use the optional higher override when local distribution is ahead of the registry.

The build job has contents-read and no signing secrets. Only the final job uses the `release-signing` environment; the helper decodes the key into a private temporary directory, removes its temporary material on normal completion/failure, and never uploads it or puts it in Gradle caches. Ordinary cancellation/runner loss can interrupt cleanup; GitHub-hosted runners are ephemeral. Reservation and publication alone receive contents-write; the publisher also needs Actions-read to fetch the exact run's artifact. Missing/invalid secrets or a certificate mismatch fail before publication. No unsigned APK is attached to a Release. Existing Release assets are not overwritten; an interrupted asset upload may leave a draft for explicit review.

Published assets are the universal/ARM32/ARM64 signed APKs, public inspection receipts, SHA-256 list and matching compressed R8 mapping. Unsigned builds and diagnostics remain one-day Actions artifacts. Release assets and version-reservation tags survive workflow cleanup. See [validation](validation.md#private-release-preparation) for observed build, signing and publication results. The [plan](plan.md#rel1--signed-apk-acceptance--p1) tracks installed-update acceptance and current authorization boundaries.

### Updates and distribution

For the first production distribution, retain the signed APK, its public receipt/checksums, the exact source revision, the actual production version code, and the permanent key backup. For a hosted run, source/run identities are recorded in the release receipt/notes. For a local run, record the actual source commit and any uncommitted source changes separately; the local helper does not populate GitHub run provenance. Retain the matching published R8 mapping with the release for future crash deobfuscation.

For each later update, use the same production package and signing identity, choose a higher coordinated code, build/sign it, and share the new signed APK. Do not regenerate the key for an update. Do not try to solve a version conflict by resetting the local counter or removing reservation tags. Switching between local and hosted builds is possible when both use the same permanent key, the same expected certificate and a coordinated version sequence. It is not automatic synchronization between computers.

The production package installs separately from standard/demo debug because their package names differ. It does not inherit the debug app's database, keys or authorization. If you need to move a real pharmacy from a debug installation, use the documented encrypted backup/restore or same-pharmacy connection setup as appropriate; preserve the source installation and its data until the move is verified. Restored admin authorization is not transferred. Demo data is fictional and does not become a real production pharmacy. See [operations](operations.md) and [requirements](requirements.md#11-backup-and-restore) for restore/live-PIN and publication rules.

Recipients can receive the signed APK through file sharing or GitHub Release assets. On a phone, opening the APK may require allowing installation from the specific browser/file-manager source under Android settings. Review the app identity/version and use the normal install/update flow. A signing mismatch is not repaired by uninstalling a pharmacy app or clearing its storage. Keep the existing app/data and obtain an APK with the correct package, key and version.

Record APK inspection, publication, installation, retained data, app behavior and human acceptance as separate results. Follow the [current plan](plan.md) for the scope of authorized verification.

### Installed-update rehearsal

Use two approved, signed Standard release APKs and an explicitly authorized, owned, fresh emulator. Verify both APK hashes against their receipts. Verify the exact package `com.aqaqeer.app`, original production certificate, and a higher candidate version code. Use `publication=artifacts` for an authorized workflow 11 signing run when a candidate needs producing. If there is no eligible previous APK, keep installed-update acceptance pending.

1. Record the selected serial, emulator identity, Android API and package absence. Keep the emulator offline. Install the approved previous APK and create a synthetic local pharmacy, make a distinctive stock edit, and record the visible catalog, history, pending work, publication status and an installation-local preference. Record the installed APK path and hash, package UID and first-install time.
2. Recheck the same emulator and owned installation. With the selected serial bound explicitly, apply the candidate using `adb -s "$serial" install -r "$candidate_apk"`. Keep the existing package and storage in place. A failed install is a failed or blocked rehearsal with its observed state retained.
3. Verify the installed candidate version, hash, original signer, unchanged UID and first-install time. Cold-start it and compare the catalog, history, pending changes and preference to the baseline. Verify the draft stays unpublished without a user action and that the app can still access the stored data. This offline rehearsal establishes Android install continuity and retained local behavior. In-app UUID continuity and live remote effects need their own observable evidence.
4. Retain both source revisions and APK receipts, the emulator and install identities, and before/after results. End the owned emulator session only after rechecking ownership. Record a cleanup failure if the owned session cannot be retired.

### Release troubleshooting

Locate the first failed step and retain its public diagnostics. For signing, the helper deliberately suppresses raw subprocess output that could include private paths/aliases. Failures are reported generically; `ci-output/release/` contains public artifact-inspection evidence when inspection was reached. It may be absent or incomplete when failure happened earlier. Never add password/key printing to diagnose a failure.

| Symptom or question | Meaning and next action |
| --- | --- |
| Do I need Android Studio? | No. Use JDK `keytool`, the pinned SDK command-line tools, Python and the project wrapper. Studio is an optional interface. |
| `keytool` is not found | Check that you installed a JDK and selected its `bin` in the current session. Do not install another Android SDK to fix a missing JDK tool. |
| SDK location or `ANDROID_HOME` is missing | Set the SDK root correctly. The signing helper needs `ANDROID_HOME` even if Gradle has `local.properties`. Preserve an existing shared SDK. |
| A pinned SDK package is missing | Install only that package after verifying it is actually absent and the SDK is accessible. Do not replace an SDK because a directory permission is wrong. |
| Gradle cache is inaccessible | Check ownership, groups, ACLs and the affected path. Do not create a fresh cache or use another Gradle home to bypass the failure. |
| `--offline` cannot resolve dependencies | Required artifacts are missing. Use normal resolution when authorized; offline mode cannot create them. |
| Alias already exists during key generation | Inspect and preserve the existing key entry. Repeated releases do not need repeated key generation. |
| Environment allows `main`, workflow default branch is `Final` | Set the environment's selected **Branch** rule to the actual default branch; changing the rule does not rename Git branches. |
| VS Code still flags configured environments/secrets | Verify names/access, reload the window and refresh GitHub Actions; editor diagnostics can retain stale metadata. |
| Build dependency discovery creates `generate…ComposePreviewRunfiles` and rejects its unit-test prerequisites | AGP 9.5 requires both included Android unit-test resources and an enabled unit-test host component for the active variant. The module enables resources globally and explicitly enables the standard-release `hostTests[HostTestBuilder.UNIT_TEST_TYPE]` builder; demo release remains disabled. Code 3 cleared the earlier debug-resource error but exposed the disabled release component. The host-component correction passed standard-debug compilation/packaging and signing in workflow 06 code 4; production/demo builds remain separate checks. |
| Signing settings are missing | Supply the local keystore path or the hosted Base64 secret, plus alias/passwords and expected certificate. Use exactly one key source. |
| Password/alias error | Check the saved key alias and passwords. For PKCS12, use the store password for the key password unless your existing store requires otherwise. Do not substitute a new key. |
| Certificate mismatch or debug signer rejected | Compare the public fingerprint from the original production key/APK. Use that original key and fingerprint; do not change the expected value just to accept a different identity. |
| APK metadata or R8 evidence is missing | Complete the standard release build and use its matching APK, metadata and mapping/resource evidence. A debug APK or a copied file alone is insufficient. |
| Output version directory already exists | Preserve it. To sign the same successful build into another retained location, choose a new `--output-directory` parent; do not overwrite the old evidence. |
| Workflow 11 is missing from Actions | Push its workflow and helpers to the default branch. A local file alone does not register a manual workflow on GitHub. |
| All production jobs are skipped | Confirm the repository is public and the selected ref is its default branch. Those guards are intentional. |
| Publish job is waiting | Check the `release-signing` environment's reviewer/deployment settings. An owner-configured approval can pause signing. |
| Secret is present but signing says it is missing | Check exact names, environment placement, environment access and that the fingerprint is a variable. Do not print the secret to confirm it. |
| Tag reservation fails | Check the requested integer, existing reservations, token permissions, rulesets and default branch. Start a new dispatch with a higher code after a consumed/uncertain reservation; do not delete old reservations. |
| Build failed or runner was interrupted | Preserve the reservation tag and diagnostics. A new packaging attempt requires a new dispatch/code. The one-day bundle may not exist if upload was never reached. |
| Only signing/publishing failed | Fix that stage and rerun the failed job while the successful same-run unsigned bundle remains available. Do not rebuild just to retry signing. |
| Intermediate artifact expired | Start a new full workflow with a higher code. Releases retain published signed outputs and mappings separately, but cannot recreate expired unsigned build bundles. |
| Release creation says the tag/Release already exists | Inspect the existing page/assets and the prior run. The workflow does not overwrite Releases or automatically delete a partial draft. Reconcile the existing output before another publication attempt. |
| I selected draft and cannot find a public download | Open repository Releases with suitable access. Review and publish the draft when ready; selecting draft intentionally keeps it unpublished. |
| Workflow cleanup removed the run | Release assets and `android-initial-build-N` tags are separate and preserved. Attached Actions artifacts/logs are subject to the configured retention/deletion. |
| APK cannot update an installed app | Compare package, signing certificate and version code. Production/debug have different packages. Preserve app data and get the correct signed build. |
| The private key or its password was lost | Recover the original secure backup. An APK/public fingerprint cannot recover the private key. This repository has no signing-key recovery/rotation bypass; a new unrelated key does not preserve ordinary update continuity. |

For repeated use, keep a short release record with source, code, package, public certificate fingerprint, APK checksum, publication link and actual validation status. Keep private keys and passwords in separate protected storage. This record prevents confusing a hosted tag, app version, certificate fingerprint and APK checksum during the next release.

## Shared numbering and signing

Workflows 06, 10 and 11 reserve the next `android-initial-build-N` on the default branch under the `aqaqeer-version-reservations` concurrency group. Workflow 11 accepts a higher explicit override. Preserve consumed reservations after failures and use a new dispatch for another packaging attempt. A newer pending job can replace a queued reservation job.

`python3 tools/next_release_code.py --distributed-maximum N` reads the local counter and hosted tags without reserving a code. Include any code already distributed outside the hosted registry. The helper accepts successive pages from `gh api --paginate` without `--slurp`. Malformed or missing pages and failed API access produce no suggestion. Coordinate local packaging with hosted dispatches.

Workflow 11 with `publication=artifacts` signs and inspects the production APKs and uploads `production-signed-<run_id>` for one day. This mode consumes a reservation and requires packaging/signing authorization. [GitHub signing](#configure-github-signing)

The signed production set contains universal, ARM32 and ARM64 APKs with the same version and certificate, individual inspections, `release-info.json`, `mapping.txt.gz` and `SHA256SUMS.txt`. The universal APK also supports x86 and x86_64. Publish the three selected APKs together with their receipts and mapping. Debug packaging uses universal APKs. [Local packaging](#build-and-sign-locally) · [Debug publication](#publish-debug-apks-on-github-releases)

For an existing debug installation signed by a former runner key, preserve its data and use [pharmacy export/restore](operations.md#backuprestore) to move to the permanent debug identity. Retain release receipts with their source commit and run ID because Actions links may expire under [run retention](ci-free-tier.md#run-retention).

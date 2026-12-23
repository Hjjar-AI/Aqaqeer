# Aqaqeer APK signing and releases

Permanent signer; preserve consumed version codes. See [toolchain](build.md#pinned-toolchain), [workflow directory](build.md#manual-quality-and-security-workflows), [CI controls](ci-free-tier.md), [validation](validation.md) for per-revision results.

| Task | Go to |
| --- | --- |
| Set up / recover signing identities | [Prepare signing once](#prepare-signing-once) |
| Select next version | [Local and hosted numbering](#numbering-and-installation-continuity) |
| Build+sign production locally | [Build and sign locally](#build-and-sign-locally) |
| Sign+publish production via Actions | [Configure GitHub signing](#configure-github-signing) |
| Publish debug APKs | [Workflow 10](#publish-debug-apks-on-github-releases) |
| Distribute / rehearse update | [Updates and distribution](#updates-and-distribution) · [Installed-update rehearsal](#installed-update-rehearsal) |
| Failed build/signing/publication | [Release troubleshooting](#release-troubleshooting) |

## Numbering and installation continuity

Each full wrapper `assemble*`/`bundle*`/`install*`/`build`/`buildNeeded`/`buildDependents` invocation atomically reserves a locked code from `local/versioning/last-code.txt` before Gradle/config-cache lookup. Counter shared across local invocations; flavors reserve separately, demo adds `-demo`. Failed packaging consumes the code (even pre-Gradle); clean doesn't reset; compile/test/lint/sync/help/version/dry-run don't advance. Fresh checkout starts at 1. Full task names only (abbreviations unsupported). Preserve [Python helper](../gradle/build_version.py) integration (supplies reserved `aqaqeer.buildCode`; never override/reset manually). `AQAQEER_MIN_BUILD_CODE` may raise the next reservation (floor only; lock/counter intact; non-packaging ignores it). Run in this checkout or `-p`. Direct Gradle/IDE packaging without reservation rejected; sync/non-packaging uses read-only provider. New versions normally invalidate packaging config-cache reuse (task-output cache separate). Cross-machine coordination, Windows, concurrent locking unverified.

Branch-preview exception (workflow 06 `branch_preview=true`, non-default refs only): ephemeral CI runners use the wrapper floor `AQAQEER_MIN_BUILD_CODE=2000000001` to yield fake static code `2000000001` (`0.0.2000000001`) with no shared reservation/tag consumed and AGP's ephemeral debug certificate. Test-only artifacts (1-day retention): never distribute, update from, or use for signing/update continuity; real codes remain registry-serialized on `Final`.

Updates require original package + signer; no release key supplied. Never uninstall/clear data or substitute a fresh identity to bypass a signer conflict.

## Publish debug APKs on GitHub Releases

**Actions → 10 → Run workflow** (default branch): `flavor=standard|demo|both` (default standard), `publication=release|prerelease|draft` (default prerelease). 06 produces temporary artifacts; 10 publishes signed bundles to a GitHub Release.

10 reserves shared `android-initial-build-N`, builds flavors independently (`fail-fast` off), signs via isolated permanent `debug-signing`. After checksum/receipt checks pass, creates `debug-<run number>-<attempt>` at exact source SHA with APKs/metadata/checksums. All modes set **Latest=false**; draft stays unpublished. Release assets survive run cleanup; intermediate artifacts expire after 1 day. Failed signing/publishing may reuse same-run bundles within retention; new packaging needs fresh dispatch/reservation. Don't delete failed reservations or overwrite an existing Release.

Debuggable APKs, distinct standard/demo packages; preserve signer for updates; never uninstall/clear pharmacy data over a mismatch. Tag/run number ≠ embedded version (titles/notes show reserved code). Canonical: [signing setup](#prepare-signing-once), [shared reservations](#shared-numbering-and-signing). Write permissions scoped to reservation/publication jobs; token still subject to repo rules.

## Signed release APKs: local and GitHub

Workflow 11 produces production **standard** `com.aqaqeer.app` (shrinking on, debugging off; demo release disabled). 10 still publishes debug. Signing needs permanent private key + alias/passwords + expected certificate SHA-256. Reuse original key for existing production installs (debug packages can't update into production). Independent secure key/password backup required: [Android signing guidance](https://developer.android.com/studio/publish/app-signing).

### Understand the files and names

| Item | Meaning | Action |
| --- | --- | --- |
| Signing private key | Identity signing app updates | Create once (new app); preserve for all releases |
| Keystore | Private file holding key+certificate (`release.jks` here) | Protected ignored storage + secure backup |
| Alias | Key entry name (`aqaqeer`) | Same value locally + GitHub alias secret |
| Store/key passwords | Unlock keystore / key entry (PKCS12: usually same) | Private; password manager |
| Certificate SHA-256 | Public signer identifier | `keytool -list -v`; configure as expected identity |
| APK SHA-256 | Public identifier of one APK file | Compare with release checksum list (≠ certificate fingerprint) |
| `versionCode` | Android numeric update version | Higher coordinated code per release |
| `versionName` | User-visible version | `0.0.<versionCode>` |
| Git tag | Source-commit reference | Hosted reservation `android-initial-build-N`; production `v0.0.N` |
| GitHub Release | Tag + notes + downloadable files | Release / prerelease / draft |

`.jks` extension doesn't determine format: commands below explicitly create PKCS12 content named `release.jks`. Existing JKS/PKCS12 stores usable as-is. Release keystore ≠ installed app's Android Keystore keys ≠ admin PIN ≠ Telegram connection keys.

Android **release build** ≠ GitHub **Release page**: a Release page can hold a debug APK (10's `publication=release` only relabels). 11 builds the Android release variant before signing. Draft/prerelease/release changes visibility only; never creates/replaces a key.

### Prepare signing once

Existing installation: recover original key, skip creation. Creation steps only for a new identity.

**1. Bash terminal at repo root** (Linux/JDK `keytool`; Studio optional):

```bash
cd "/mnt/Common/IT Projects/Aqaqeer"
umask 077
mkdir -p local/signing
```

`umask 077`: new files `600`, dirs `700` for this terminal/children. Doesn't encrypt, change existing perms, or persist to new terminals; ACLs/tool modes may affect result — protect finished files explicitly (step 4).

**2. Production key once, only if `local/signing/release.jks` absent:**

```bash
keytool -genkeypair -v \
  -keystore local/signing/release.jks \
  -storetype PKCS12 \
  -alias aqaqeer \
  -keyalg RSA -keysize 3072 \
  -validity 10000 \
  -dname "CN=Aqaqeer Release"
```

Password at hidden prompts (password manager; never document/argv). PKCS12 despite `.jks` name; store password = key password for these commands. `3072` = RSA bits, `10000` = validity days. Certificate subject is public metadata, not a login.

**3. Separate debug key once, only if `local/signing/debug.jks` absent:**

```bash
keytool -genkeypair -v \
  -keystore local/signing/debug.jks \
  -storetype PKCS12 \
  -alias aqaqeer-debug \
  -keyalg RSA -keysize 3072 \
  -validity 10000 \
  -dname "CN=Aqaqeer Debug"
```

Different password, saved separately. Permanent for hosted debug updates — not the disposable runner key, never substitute for production.

**4. Protect + back up originals:**

```bash
chmod 700 local/signing
chmod 600 local/signing/release.jks local/signing/debug.jks
```

Private store outside checkout: `keys/<Project>/release.jks` + `keys/<Project>/debug.jks` (subfolder per project); retain originals under ignored `local/signing/`. Copy without overwriting a different existing key; compare byte-for-byte without printing/hashing private contents. Dirs `700`, key files `600`. Aliases/passwords in password manager; public fingerprints with signing config; actual backup locations recorded outside repo. Shared store is same-drive organization + second copy — also keep separate-storage backups. Completion recorded in validation. `.gitignore` prevents accidental tracking only (no encryption/recovery).

**5. Public certificate fingerprints:**

```bash
keytool -list -v \
  -keystore local/signing/release.jks \
  -alias aqaqeer

keytool -list -v \
  -keystore local/signing/debug.jks \
  -alias aqaqeer-debug
```

Password locally per command. Copy **SHA256** (not SHA1/APK checksum); each key has its own — don't swap. Fingerprints public; keys/passwords private. Helpers accept colon-separated or plain hex, normalize case/colons. Record values in GitHub environment variables, not here. No `keytool`: check existing JDK/PATH first. Alias exists: preserve keystore, inspect alias — never delete/regenerate to bypass.

### Choose and coordinate the version code

Code = integer 1–2099999999, chosen by you (not Google/CA/purchase); wrapper records it at packaging start. `0.0.<code>` (code 41 → `0.0.41`).

Before selecting: compare latest distributed production code, local counter (`local/versioning/last-code.txt`, includes this checkout's debug packaging; read-only), and all hosted `android-initial-build-N` tags. Highest relevant 40 → use 41+ unused; failed run reserving 41 → ≥42. Gaps valid; never lower counter/delete tag to fill. No universal first number: code 1 only if nothing higher to preserve. Data moves between packages must also respect retained minimum-app-version (lower rebuild doesn't bypass). Workflow run number ≠ embedded version; `debug-7-1` tags aren't production codes.

Wrapper advances counter under lock before Gradle; failed packaging consumes code. Floor raises next reservation, never below existing counter (counter 50 + floor 41 → next 51). Read actual number from build output/metadata.

11 creates durable hosted reservation before unsigned build; rejects input ≤ highest existing reservation; cannot discover unrecorded local releases. Coordinate local/hosted yourself; don't run concurrently; no automatic merging of local counters.

### Build and sign locally

Pinned JDK/SDK/Python (above). Code must exceed every locally distributed production code + hosted reservation. Don't distribute local+hosted concurrently. `AQAQEER_MIN_BUILD_CODE` = floor: next = `max(previous+1, floor)`, lock/counter kept, never decreases/resets. Replace `123` with chosen code; omit when local counter already includes all distributed codes.

```bash
AQAQEER_MIN_BUILD_CODE=123 ./gradlew --no-daemon --console=plain \
  --no-configuration-cache -Paqaqeer.exportApks=false -Paqaqeer.releaseApkSet=distribution :app:assembleStandardRelease
```

Success creates unsigned APK + `output-metadata.json` + fresh R8/resource evidence (exact filename in metadata; usually `app/build/outputs/apk/standard/release/`). Not installable. `:app:assembleStandardRelease` alone never signs here. Sign in same session, passwords out of history:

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

Replace placeholder fingerprint (deliberately invalid). Local path via `AQAQEER_RELEASE_KEYSTORE` only — don't also set `..._BASE64` locally (helper accepts exactly one source). Re-enter passwords per new terminal; guide saves none. PKCS12: key password normally = store password. [Signing helper](../tools/sign_release.py): alignment check → sign temp copy (password env refs) → [release inspector](../.github/scripts/check-release.py) with expected cert + actual version. Rejects debug/wrong signer, wrong package/version, debuggable manifest, missing shrinker/license/resource evidence, native/alignment failures. Unsigned original + existing output dirs preserved. Signed output → `local/release/v0.0.<code>/` (`release-info.json`, `SHA256SUMS.txt`; `--output-directory` for another parent). `ci-output/release/` = public inspection evidence. Artifact inspection only — not runtime/update acceptance. [apksigner](https://developer.android.com/tools/apksigner).

Successful code-41 layout:

```text
local/release/v0.0.41/
  Aqaqeer-v0.0.41-release.apk
  release-info.json
  SHA256SUMS.txt
```

Check receipt `versionCode`/`versionName`/`certificateSha256`/APK hash. Only public receipt + package files are shareable. `SHA256SUMS.txt` covers APK+receipt, not keystore. Helper never overwrites existing version dir: signing failure (no dir) → fix config, re-sign same unsigned build (no new code); re-running packaging advances counter normally.

```bash
cd local/release/v0.0.41
sha256sum --check SHA256SUMS.txt
```

Replace 41 with actual code; return to repo root after. Byte-match checks only — not installation/clinical correctness (signature/cert already checked pre-retention). Share signed APK directly or attach APK+receipt+checksums to a GitHub Release at actual source commit. No GitHub/Telegram/Play/paid service needed locally.

### Configure GitHub signing

References exist; key creation uploads nothing. No private key/password in Gradle/YAML/tracked `.properties`/chat/issues. Same original production key local + hosted (`AQAQEER_RELEASE_KEYSTORE` selects local file).

**6. Confirm repo/default branch:** [Hjjar-AI/Aqaqeer](https://github.com/Hjjar-AI/Aqaqeer), default **`Final`** (both environments allow it). Other repo/rename: use its actual default branch (workflows read `github.event.repository.default_branch`; environment rules aligned separately).

**7. Environments** ([Settings → Environments](https://github.com/Hjjar-AI/Aqaqeer/settings/environments)): exactly **`release-signing`** + **`debug-signing`**; each: **Deployment branches and tags → Selected branches and tags** + **Branch** rule **`Final`**; required reviewers unset (project choice); keep other safeguards unless intentionally changing.

**8. Fingerprint variables** (**Add variable**, not secret — public values):

| Environment | Variable | Value |
| --- | --- | --- |
| `release-signing` | `AQAQEER_RELEASE_CERT_SHA256` | SHA256 from `release.jks`, alias `aqaqeer` |
| `debug-signing` | `AQAQEER_DEBUG_CERT_SHA256` | SHA256 from `debug.jks`, alias `aqaqeer-debug` |

**9. Three environment secrets each** (**Add environment secret**; passwords only in GitHub UI):

| Environment | Secret | Value |
| --- | --- | --- |
| `release-signing` | `AQAQEER_RELEASE_KEY_ALIAS` | `aqaqeer` |
| `release-signing` | `AQAQEER_RELEASE_STORE_PASSWORD` | Production keystore password |
| `release-signing` | `AQAQEER_RELEASE_KEY_PASSWORD` | Same (PKCS12 setup) |
| `debug-signing` | `AQAQEER_DEBUG_KEY_ALIAS` | `aqaqeer-debug` |
| `debug-signing` | `AQAQEER_DEBUG_STORE_PASSWORD` | Debug keystore password |
| `debug-signing` | `AQAQEER_DEBUG_KEY_PASSWORD` | Same (PKCS12 setup) |

**10. Keystore as fourth secret each** (remote writes when run; intended keys/environments only, authenticated `gh`): GNU/Linux no-display Base64 pipeline (encoding, not encryption; GitHub stores encrypted):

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

Wait for success each; fix auth/upload before proceeding. Never bare `base64` in logged/shared terminal; other OSes need no-wrap equivalent. Workflows need no PAT. Keep Actions permissions compatible with pinned actions + scoped token writes; tag rules must permit `android-initial-build-N`/`v0.0.N`.

**11. Verify presence without exposing values:** each environment = **4 secrets + 1 certificate variable + `Final` rule**. Presence doesn't prove key/alias/password/fingerprint agreement — an authorized signing run + inspection does. VS Code `Value 'release-signing' is not valid` etc. after confirmation: **Ctrl+Shift+P → Developer: Reload Window**, reopen workflow (**GitHub Actions: Refresh** available); persisting → check signed-in account/repo access. Never replace valid secret refs with literals.

**12. Start with manual repo check:** [01](https://github.com/Hjjar-AI/Aqaqeer/actions/workflows/repository.yml) → Run workflow → **`Final`**. Checks integrity without building/signing. Setup authorizes no dispatch/publication/installation.

Later production publication (explicitly requested): push workflow/helper changes to default branch, then **Actions → 11 → Run workflow**:

1. Default branch only (others refused pre-mutation).
2. Blank `version_code` = auto next shared code. Optional positive integer <2100000000 exceeding every local distributed code + hosted reservation (coordinates locally-distributed builds unknown to registry).
3. `publication=release|prerelease|draft` (default **draft**). Release marks Latest; draft unpublished.

Jobs in order: **reserve → build → publish**. Build packages unsigned without signing secrets; publish downloads exact run's unsigned output + shrinker evidence, signs, checks cert+version, only then creates Release. Signing job may wait at environment approval. Passing reservation ≠ build/publication success.

Published run: **Releases → `v0.0.<code>`**, download `Aqaqeer-v0.0.<code>-universal-release.apk` (generated source ZIP/tar aren't apps). Draft visible only with repo access; publishing it from Releases page doesn't rebuild/re-sign. 10/11 summaries show previous reservation, selected version, source commit; job names include version. Selection reads live registry under shared lock (no hardcoded version in form). Pushes alone consume no code; each run builds its exact source commit.

Reservation records `android-initial-build-<code>` at exact source SHA pre-packaging, rejecting ≤ existing. Preserve tags after failures/draft deletion/cleanup. Rules must let workflow token create these + final `v0.0.<code>`/Release. Reservation/API failure isn't blindly retried: new dispatch with higher code (packaging rerun refused). Failed **signing/publishing job only** may rerun on same unsigned bundle within 1-day retention; expired → new full dispatch/code. Local releases aren't auto-registered: coordinate + optional higher override.

Build job: contents-read, no secrets. Only final job uses `release-signing`; helper decodes key to private temp dir, removes temp material on normal completion/failure, never uploads or caches in Gradle (cancellation/runner loss can interrupt cleanup; runners ephemeral). Reservation+publication alone get contents-write; publisher also needs Actions-read for exact run artifact. Invalid secrets/cert mismatch fail pre-publication. No unsigned APK ever attaches to a Release; existing assets never overwritten; interrupted upload may leave a draft for explicit review.

Published assets: universal/ARM32/ARM64 signed APKs + inspection receipts + SHA-256 list + compressed R8 mapping. Unsigned/diagnostics: 1-day artifacts. Assets + reservation tags survive cleanup. Observed results: [validation](validation.md#private-release-preparation). Installed-update acceptance: [plan](plan.md#rel1--signed-apk-acceptance--p1).

### Updates and distribution

First distribution: retain signed APK, public receipt/checksums, exact source revision, actual production code, permanent key backup (+matching R8 mapping for deobfuscation). Hosted runs record source/run in receipt/notes; local runs: record source commit + uncommitted changes yourself (helper doesn't populate GitHub provenance).

Later updates: same package + signer, higher coordinated code, build/sign, share new APK. Never regenerate key; never "fix" conflicts by resetting counter/deleting reservation tags. Local↔hosted switching works with same key/cert + coordinated sequence — not automatic cross-computer sync.

Production installs separately from debug (different packages; no inherited DB/keys/authorization). Moving a real pharmacy from debug: documented encrypted backup/restore or same-pharmacy connection setup ([operations](operations.md), [requirements](requirements.md#11-backup-and-restore)); preserve source installation until move verified. Restored admin authorization never transfers. Demo data never becomes production.

Recipients: APK via file sharing or Release assets; phone may require allowing install from that browser/file-manager source. Signer mismatch is never fixed by uninstalling/clearing a pharmacy app — get correct package/key/version APK. Record inspection, publication, installation, retained data, behavior, human acceptance as separate results ([plan](plan.md) scopes authorized verification).

### Installed-update rehearsal

Two approved signed Standard APKs + explicitly authorized owned fresh emulator (offline). Verify both hashes vs receipts, exact package `com.aqaqeer.app`, original production cert, higher candidate code. Produce candidate via workflow 11 `publication=artifacts` if needed. No eligible previous APK → acceptance stays pending.

1. Record serial, emulator identity, API, package absence. Install approved previous APK; create synthetic local pharmacy + distinctive stock edit; record catalog, history, pending work, publication status, an installation-local preference, APK path+hash, package UID, first-install time.
2. Recheck same emulator/installation. `adb -s "$serial" install -r "$candidate_apk"` (serial bound explicitly). Keep package+storage. Failed install = failed/blocked rehearsal, observed state retained.
3. Verify candidate version/hash/original signer/unchanged UID+first-install time. Cold-start; compare catalog/history/pending/preference to baseline; draft stays unpublished without user action; stored data accessible. Offline rehearsal proves Android install continuity + retained local behavior only — in-app UUID continuity + live remote effects need own evidence.
4. Retain both source revisions + receipts, emulator/install identities, before/after results. End owned session only after ownership recheck; record cleanup failure if it can't retire.

### Release troubleshooting

First failed step locates the problem; retain public diagnostics. Signing helper suppresses raw subprocess output (private paths/aliases); failures generic; `ci-output/release/` holds inspection evidence when reached (may be absent/incomplete earlier). Never add password/key printing to diagnose.

| Symptom | Meaning / next action |
| --- | --- |
| Need Android Studio? | No — JDK `keytool`, pinned SDK cmdline tools, Python, wrapper. Studio optional |
| `keytool` not found | JDK installed + its `bin` in session PATH; don't install another SDK for a JDK tool |
| SDK location / `ANDROID_HOME` missing | Set SDK root; signing helper needs `ANDROID_HOME` even with `local.properties`. Preserve shared SDK |
| Pinned SDK package missing | Install only that package after verifying absence+access; don't replace SDK over a permission error |
| Gradle cache inaccessible | Ownership/groups/ACLs/affected path; never fresh cache or another Gradle home to bypass |
| `--offline` can't resolve | Artifacts missing; resolve online when authorized (offline creates nothing) |
| Alias already exists | Inspect+preserve existing entry; releases never need regeneration |
| Environment allows `main`, default is `Final` | Set env Branch rule to actual default; rule change doesn't rename branches |
| VS Code flags configured env/secrets | Verify names/access, reload window, refresh Actions (stale metadata) |
| `generate…ComposePreviewRunfiles` rejects unit-test prerequisites | AGP 9.5 needs included unit-test resources + enabled unit-test host for active variant. Module enables resources globally + standard-release `hostTests[HostTestBuilder.UNIT_TEST_TYPE]`; demo release disabled. Fixed code 3 debug error exposed disabled release component; correction passed standard-debug compile/package + workflow 06 code-4 signing. Production/demo builds separate checks |
| Signing settings missing | Local keystore path or hosted Base64 secret + alias/passwords + expected cert; exactly one key source |
| Password/alias error | Check saved alias/passwords; PKCS12 key password = store password unless store requires otherwise. No new key |
| Certificate mismatch / debug signer rejected | Compare public fingerprint of original production key/APK; use original key+fingerprint — never adjust expected value to accept another identity |
| APK metadata/R8 evidence missing | Complete standard release build; use its matching APK+metadata+mapping/resources |
| Output version dir exists | Preserve it; sign same build elsewhere via new `--output-directory` parent |
| Workflow 11 missing in Actions | Push workflow+helpers to default branch (local file doesn't register it) |
| All production jobs skipped | Repo must be public + selected ref its default branch (intentional guards) |
| Publish job waiting | `release-signing` reviewer/deployment settings (owner approval can pause) |
| Secret present, signing says missing | Exact names, environment placement/access, fingerprint is a *variable*; never print secret to confirm |
| Tag reservation fails | Integer, existing reservations, token permissions, rulesets, default branch; new dispatch higher code; never delete old reservations |
| Build failed / runner interrupted | Preserve reservation tag + diagnostics; new packaging = new dispatch/code; bundle may not exist if upload never reached |
| Only signing/publishing failed | Fix stage; rerun failed job on same-run unsigned bundle while retained; don't rebuild to retry signing |
| Intermediate artifact expired | New full workflow, higher code. Published signed outputs/mappings retained separately; expired unsigned bundles unrecoverable |
| Tag/Release already exists | Inspect existing page/assets + prior run; workflow never overwrites or auto-deletes partial draft. Reconcile before re-publishing |
| Selected draft, no public download | Open Releases with access; publish draft when ready (draft intentionally unpublished) |
| Cleanup removed the run | Release assets + `android-initial-build-N` tags preserved separately; attached artifacts/logs subject to retention |
| APK can't update installed app | Compare package/cert/version (production≠debug packages). Preserve data; get correct signed build |
| Private key/password lost | Recover secure backup only — APK/fingerprint can't recover private key; no bypass exists; new unrelated key breaks update continuity |

Release record per release: source, code, package, public cert fingerprint, APK checksum, publication link, actual validation status. Keys/passwords separate protected storage. Prevents confusing tag/version/fingerprint/checksum next release.

## Shared numbering and signing

06/10/11 reserve next `android-initial-build-N` on default branch under `aqaqeer-version-reservations` concurrency. 11 accepts higher explicit override. Preserve consumed reservations after failures; new dispatch for another packaging attempt. Newer pending job can replace queued reservation job.

`python3 tools/next_release_code.py --distributed-maximum N` reads local counter + hosted tags without reserving (include codes distributed outside registry). Accepts successive `gh api --paginate` pages (no `--slurp`); malformed/missing pages or API failure → no suggestion. Coordinate local packaging with hosted dispatches.

11 `publication=artifacts`: signs+inspects production APKs, uploads `production-signed-<run_id>` (1 day). Consumes reservation; needs packaging/signing authorization. [GitHub signing](#configure-github-signing)

Signed set: universal/ARM32/ARM64 APKs (same version/cert) + individual inspections + `release-info.json` + `mapping.txt.gz` + `SHA256SUMS.txt`. Universal also supports x86/x86_64. Publish 3 APKs with receipts+mapping. Debug uses universal APKs. [Local packaging](#build-and-sign-locally) · [Debug publication](#publish-debug-apks-on-github-releases)

Former runner-signed debug install: preserve data; move to permanent debug identity via [export/restore](operations.md#backuprestore). Retain receipts with source commit + run ID (Actions links may expire under [run retention](ci-free-tier.md#run-retention)).

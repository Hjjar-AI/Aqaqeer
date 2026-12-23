# Repository instructions

## Scope and authorization

- Read applicable AGENTS files + current work records first; include `.github/AGENTS.md` for hidden workflow/helper paths. Verify production source before trusting historical findings; distinguish confirmed defects, intentional product/security policies, unverified concerns. Preserve settled user decisions. `docs/requirements.md` authoritative; `docs/architecture.md` mechanisms, `docs/plan.md` remaining work, `docs/validation.md` executed evidence. Crypto under `docs/crypto/`.
- No inspecting/creating/modifying/executing tests without explicit request. No inspecting/changing migrations without explicit migration request. Ask before Gradle/compilation/packaging/lint unless already authorized this session. Manual version changes need authorization; authorized build may reserve its normal wrapper code.
- Reuse authorization within scope; don't repeatedly request. Test development: lint off. Final lint only after other authorized work/cleanup finishes + explicit lint authorization; new stop/approval gate takes precedence.
- Test-authoring authorization ≠ compilation/execution/dispatch. If user will run Actions later: finish authorized source batch + selector/policy/document updates, report exact workflow/input needed, leave execution to them. Static checks ≠ compilation/runtime success.
- Identifier-only test/reference authorization: relevant reference inspection/replacements only — no assertion/fixture/behavior changes, broader inspection, or execution. Edited files must differ only by approved substitutions.
- Track authorization/stops by activity + environment: hosted CI ≠ local builds/lint/physical tests/live integration. Stop only the stopped activity; clean up owned resources; preserve checkpoint; continue independent authorized work. Reuse explicit authorization in scope; instructions/workflow definitions alone ≠ execution permission.
- Waiting for a running job is the only remaining action → stop monitoring, report last known status + resume checkpoint. Leave hosted runs active unless cancellation requested. Monitor to completion only when user explicitly asks you to wait.
- Preserve unrelated edits. Track starting revision; recheck current source if HEAD changes (concurrent user commits can shrink diff w/o losing implementation). Never blindly revert/recreate those changes. Fix evidenced problems; reuse existing components/interfaces; no speculative rewrites. During tests, production changes need evidenced blocking bug in scope or explicit test-seam authorization. Never weaken behavioral assertions for passes.

## Toolchain and device ownership

- `app/` Kotlin/Compose; `docs/` canonical guidance; `assets/branding/` selected artwork; `tools/` public utilities; `local/` ignored machine state/private evidence. Pinned versions + `docs/build.md`; JDK 21 targets Java 17.
- Preserve shared SDK/tools + working caches. Diagnose ownership/groups/ACLs/ownership-only ops before repairs/downloads. Repair only affected paths; download only proven-missing artifacts. Never fresh cache to bypass access failures.
- Packaging via wrappers. Preserve `local/versioning/last-code.txt` + lock; non-packaging checks must not advance it; authorized packaging reserves normal code. Never reset/manually override counter over failed build.
- Every ADB command bound to authorized target serial. Physical campaigns need identified phone; hosted emulator helpers verify owned ephemeral emulator + refuse physical devices. Serialize shared namespaces. Record package/signer/artifact/UID/install identity/run ownership pre-mutation; recheck pre-delayed-cleanup. Package name alone ≠ ownership.
- Preserve existing phone apps/data + private signing/Keystore keys. Never uninstall/clear data to bypass signer conflict. Remove only owned temp packages/resources; confirm absence; retain cleanup failures accurately. Integration tools need authorization for device/network effects.

## Verification and records

- Authorized batch: finish planned test files before first run. Check dependencies/constructors/result contracts/real cleanup semantics pre-fixture. Validate fault/pressure preconditions with observations. Retain valid passes; retry only failed/unexecuted or change-invalidated checks.
- Defaults: production call-site/state/semantics review, whitespace, changed-document local links. Docs-only = link/integrity checks (no builds/tests/lint/devices/network).
- Credentials in ignored protected storage only: `local/verification/credentials/telegram-test-config.local.json`, mode 0600. Never print secrets/token URLs/credential hashes; never embed in source/APKs/logs. Public crypto fixtures ≠ production credentials.
- Remaining work in plan; completed evidence/limits in validation. Distinguish source/compilation/runtime/human acceptance; count scenarios separately from phase invocations. Missing instrumentation/interrupted hosts/missing prerequisites ≠ app passes (nor automatic app bugs).
- `local/verification/manifest.json` inventories essential public evidence. Pre-cleanup: follow manifest/document/result references; verify retained hashes. Keep useful preview, source/artifact/device provenance, fresh results, original per-case evidence for failures/interruption. Prune only confirmed-unused generated/redundant files; preserve unique downloads/credentials/keys/counters/reusable tooling. Never hash protected credentials.
- Authorized public-evidence retirement: record original path, SHA-256, run/source revision, reason, confirmed removal in manifest. Fix-dependent retirement: verify later pass covers same check+environment; record passing run + source revision.
- Compressing retained public evidence: verify decompressed bytes vs original SHA-256 pre-removing uncompressed copy. Both hashes in manifest; confirm resolver finds archive from original path. Local entry point: `local/verification/README.md`.

## Shared Android workstation

Android toolchain/build-path work: read `/opt/android-shared/AGENTS.md` + its README before changing configuration. Project rules + explicit session authorization still apply; guide ≠ execution authorization. Registered common Gradle home + separate per-checkout work dirs. Preserve `.idea`, useful downloads, keys, original evidence. Inspect recreated `.gradle`/`.kotlin` contents before cleanup (names alone ≠ disposable). Consult current shared records before historical paths; no automatic cleanup/additional execution authorization.

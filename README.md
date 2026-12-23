# Aqaqeer · عقاقير

<p align="center">
  <img src="assets/branding/aqaqeer-logo-matte.png" width="144" alt="Aqaqeer deep-blue, light-grey and white logo">
</p>

**Medication availability by pharmacy section, with offline viewing and encrypted Telegram sharing.**

عقاقير — توافر الأدوية حسب القسم، مع عرض دون اتصال ومشاركة مشفرة.

[Download APKs](https://github.com/Hjjar-AI/Aqaqeer/releases) · [دليل المستخدم](docs/user-guide-ar.md) · [Build and signing guide](docs/build.md) · [Verification evidence](docs/validation.md)

Android app, Arabic RTL, Arabic+English medication names. One pharmacy per phone, independent availability across 1–5 sections. Offline browsing/admin; connected phones exchange encrypted snapshots via dedicated private Telegram group + bot.

Tracks availability only — no quantities, inventory transactions, patients, prescribing, billing. Public `0.0.13` APK passed signing/package inspection; Android 6.0 support = preview (earlier emulator checks). Unsure of ARM version? Choose universal. [Release 0.0.13](https://github.com/Hjjar-AI/Aqaqeer/releases/tag/v0.0.13) · [Verification status](docs/validation.md#private-release-preparation)

## What you can do

- **Browse/find:** search AR/EN names, trade names, strengths; filter category/availability/expiry/unpublished/fetched.
- **Read comfortably:** compact/expanded cards, adaptive/single-column, collapsible groups, bar placement, light/dark/AMOLED, optional secondary Hijri dates.
- **Administer:** medications, sections, categories, forms; immediate single availability saves or previewed+confirmed bulk changes.
- **Share/reconcile:** publish pending work, refresh cache, review conflicts (publication/recovery safeguards retained).
- **Import/report/recover:** previewed CSV import, customizable Excel/PDF reports, encrypted backups, explicit-reconciliation restore.
- **Review locally:** before/after History (pharmacy-local dates/filters), no editor names collected.

## Get started

| Your situation | Start here |
| --- | --- |
| Joining an existing pharmacy | Admin's encrypted `.aqz` + password → import, verify, activate. Starts Reader. |
| Creating a pharmacy | Name, timezone, first section, confirmed admin PIN. Add meds offline; configure Telegram + publish when ready. |
| Recovering a pharmacy | Import encrypted `.aqbak` + passphrase; review restored state; reconcile with live data before publication. |
| Exploring the interface | Demo app: local sample pharmacy, Reader + simulated Admin, no Telegram. |

Screen-by-screen: [Arabic user guide](docs/user-guide-ar.md). Telegram setup/backups/recovery: [operations](docs/operations.md).

## Download and verify

1. [GitHub Releases](https://github.com/Hjjar-AI/Aqaqeer/releases): check **production** vs **debug**. Production: universal APK unless ARM32/ARM64 specifically needed.
2. Download `SHA256SUMS.txt` + listed assets into one folder, verify:

   ```sh
   sha256sum --check SHA256SUMS.txt
   ```

   Missing listed asset = incomplete bundle (not a successful full-bundle verification).
3. Inspect signer; compare certificate fingerprint with published fingerprint:

   ```sh
   apksigner verify --print-certs Aqaqeer.apk
   ```

Replace `Aqaqeer.apk` with your filename. Checksums verify bytes; certificate identifies signer. Updates must retain package + signing identity. Debug/production = separate packages/storage (no automatic pharmacy transfer).

## Build

**JDK 21** + Python + pinned SDK/Gradle ([build guide](docs/build.md)); Android Studio optional. From repo root:

```sh
# Normal app: starts with pharmacy setup.
python3 tools/build_debug.py standard

# Demo app: opens a local sample pharmacy.
python3 tools/build_debug.py demo
```

`both` builds flavors independently. `--offline` only when deps already cached. Packaging reserves a version via locked counter; preserve consumed codes.

| Variant | Package | Initial state |
| --- | --- | --- |
| Standard debug | `com.aqaqeer.app.debug` | Unconfigured pharmacy |
| Demo debug | `com.aqaqeer.app.demo.debug` | Sample pharmacy: Reader / simulated Admin |
| Production | `com.aqaqeer.app` | Unconfigured pharmacy |

Demo: [40 psychiatry/supportive-care samples](docs/demo-data.md), fictional availability/expiry. Settings demo mode: simulated Admin edits temporary samples, reviews, History; Reader normal visibility. Reset restores samples; fresh process discards edits. No real sync/publication. Demo never in standard builds; demo release disabled.

### GitHub Actions

**06** debug artifacts · **10** debug Releases · **11** production. [Workflow directory](docs/build.md#manual-quality-and-security-workflows) · [signing/releases](docs/release.md).

## Data and sharing model

- **Encrypted local storage:** Room/SQLCipher, Keystore-protected keys. Explicit encrypted backups separate from connection files.
- **Coordinated publication:** admins coordinate. No distributed lock / guaranteed atomic concurrent writes (Telegram).
- **Trusted participants:** shared Telegram credentials + snapshot key; reader/admin enforced by app, not cryptographically by Telegram.
- **Local History:** stays on recording phone. Joined/restored phones start without other phones' History.
- **Initial v1 formats:** fresh-install targets. Earlier dev DBs/files: no conversion; incompatible data rejected without automatic wiping.

Exact rules: [requirements](docs/requirements.md) · [file contracts](docs/crypto/READERS.md).

## Verification status

[Validation](docs/validation.md) by revision; [release plan](docs/plan.md) remaining checks; [backup evidence map](docs/validation.md#backuprestore-requirement-to-evidence-audit--2026-11-22).

## Documentation

[Documentation index](docs/README.md) · contributors: [AGENTS.md](AGENTS.md).

## License and contact

Project code [Apache-2.0](LICENSE); third-party terms in [license notices](licenses/THIRD-PARTY-NOTICES.txt); security via [private reporting](SECURITY.md).

Created by **محمد علي حجار**. About screen opens an email composer for **hjjarmhmmdali@gmail.com** (never auto-sends).

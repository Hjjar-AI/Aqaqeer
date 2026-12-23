# Aqaqeer documentation

| If you want to | Start here |
| --- | --- |
| Install an APK and check checksum/signer | [Download and verify](../README.md#download-and-verify) |
| Set up, join or use a pharmacy | [دليل المستخدم](user-guide-ar.md) |
| Configure Telegram, restore data or rotate credentials | [Operations](operations.md) |
| Build locally or choose a workflow | [Build](build.md) · [Workflow directory](build.md#manual-quality-and-security-workflows) |
| Prepare keys, sign APKs or rehearse an update | [Signing and releases](release.md) |
| Review runner policy, retention or signing safeguards | [CI controls](ci-free-tier.md) |
| Review shipped changes, results or pending work | [Changelog](../CHANGELOG.md) · [Validation](validation.md) · [Plan](plan.md) |

## Product and implementation references

| Reference | Owns |
| --- | --- |
| [Requirements](requirements.md) | Product behavior, security constraints, acceptance |
| [Architecture](architecture.md) | Implemented storage, sync, recovery, UI mechanisms |
| [Encrypted formats](crypto/FORMATS.md) · [Reader/wire contracts](crypto/READERS.md) | Envelope fields, limits, validation, public vectors |
| [Initial Room export](../app/schemas/README.md) | Checked-in schema provenance |
| [Verification scope](test-coverage.md) | Selected checks by revision/environment/outcome |
| [Demo catalog](demo-data.md) | Sample identities + fictional pharmacy state |
| [Branding](branding.md) · [Artwork provenance](../assets/branding/launcher-revision.md) | Placement, selected artwork, source |
| [Font provenance](../assets/fonts/README.md) · [Dosage-form artwork](../assets/reference/dosage-forms/README.md) | Typefaces/license/illustration references |
| [Repository settings review](evidence/repository-review-20261114.md) | Dated GitHub control observations |
| [Security reporting](../SECURITY.md) | Private report channel |

Contributors: [repository instructions](../AGENTS.md) + [documentation ownership](AGENTS.md) first. Local evidence/workstation prerequisites: [operations](operations.md#verification-tools); optional shared tutorials in [build](build.md).

## Shared references on this workstation

Root: `/mnt/Common/General Pograming and IDE Related Guides`.

- Android toolchains/signing/API compatibility: `Android/README.md`
- Android workflow kit: `Git/Workflows/Android/README.md`
- Workflow YAML loader: `Git/Workflows/yaml-validation.md`
- Synthetic demo/verification boundaries: `Verification and Recovery/isolated-demos-and-client-parity.md`

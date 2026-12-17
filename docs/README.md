# Aqaqeer documentation

| If you want to | Start here |
| --- | --- |
| Install an APK and check its checksum and signer | [Download and verify](../README.md#download-and-verify) |
| Set up, join or use a pharmacy | [دليل المستخدم](user-guide-ar.md) |
| Configure Telegram, restore data or rotate credentials | [Operations](operations.md) |
| Build locally or choose a GitHub Actions workflow | [Build and verification](build.md) · [Workflow directory](build.md#manual-quality-and-security-workflows) |
| Prepare permanent keys, sign APKs or rehearse an update | [Signing and releases](release.md) |
| Review runner policy, artifact retention or signing safeguards | [CI controls](ci-free-tier.md) |
| Review shipped changes, current results or pending work | [Changelog](../CHANGELOG.md) · [Validation](validation.md) · [Plan](plan.md) |

## Product and implementation references

| Reference | What it owns |
| --- | --- |
| [Requirements](requirements.md) | Product behavior, security constraints and acceptance criteria |
| [Architecture](architecture.md) | Implemented storage, synchronization, recovery and UI mechanisms |
| [Encrypted formats](crypto/FORMATS.md) · [Reader and wire contracts](crypto/READERS.md) | Exact envelope fields, limits, input validation and public vectors |
| [Initial Room export](../app/schemas/README.md) | Provenance of the checked-in schema |
| [Verification scope](test-coverage.md) | Selected checks by revision, environment and outcome |
| [Demo catalog](demo-data.md) | Sample identities and fictional pharmacy state |
| [Branding](branding.md) · [Artwork provenance](../assets/branding/launcher-revision.md) | Current placement, selected artwork and its source |
| [Font provenance](../assets/fonts/README.md) · [Dosage-form artwork](../assets/reference/dosage-forms/README.md) | Typeface files, license and illustration references |
| [Repository settings review](evidence/repository-review-20261114.md) | Dated observations about GitHub repository controls |
| [Security reporting](../SECURITY.md) | How to send a private report |

Contributors should read the [repository instructions](../AGENTS.md) and [documentation ownership rules](AGENTS.md) before editing. Local evidence and workstation prerequisites are discoverable through [operations](operations.md#verification-tools). The build guide also identifies the optional shared workstation tutorials.

## Shared references on this workstation

The shared guide root is `/mnt/Common/General Pograming and IDE Related Guides`. Paths below start there.

- Android toolchains, signing and API compatibility at `Android/README.md`.
- Android workflow kit at `Git/Workflows/Android/README.md`.
- Workflow YAML loader at `Git/Workflows/yaml-validation.md`.
- Synthetic demo and verification boundaries at `Verification and Recovery/isolated-demos-and-client-parity.md`.

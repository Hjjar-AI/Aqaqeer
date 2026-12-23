# Security reporting

Use [GitHub private vulnerability reporting](https://github.com/Hjjar-AI/Aqaqeer/security/advisories/new) for suspected vulnerabilities; unavailable form → email [hjjarmhmmdali@gmail.com](mailto:hjjarmhmmdali@gmail.com). Never post sensitive details publicly.

Never attach PINs, bot tokens, passwords, connection files/links, private signing keys or pharmacy backups. Describe affected version, expected/observed behavior, sanitized reproduction. No response-time guarantee.

Android 6 preview relies on device OS + certificate store (unsupported OS versions may carry unpatched issues). Android 6–9: background apps can read clipboard-copied connection passwords — share file + password via separate channels. [Android clipboard security](https://developer.android.com/privacy-and-security/risks/secure-clipboard-handling)

Only current development line maintained; older builds may lack fixes. Reader/admin = trusted-user model ([requirements](docs/requirements.md)), not cryptographic permission separation.

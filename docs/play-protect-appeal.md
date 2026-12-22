# Play Protect appeal

Ready-to-paste text for appealing a Play Protect false positive on the Bitstream
APK. Copy the relevant blocks below into Google's appeal form:

https://support.google.com/googleplay/android-developer/contact/protectappeals

Fill in the placeholders in `[brackets]` (APK version, SHA-256 digest, release
link) before submitting.

Play Protect evaluates every APK hash separately. A new release can show a scan
warning even when the previous release installed cleanly, so first check which
prompt users see:

- **App scan recommended / Play Protect hasn't seen this app** is an unknown-hash
  prompt, not a malware verdict. The user taps **Scan app** and installs; appeals
  do not remove it.
- **Harmful app blocked** is the classification this appeal is for.
- **Unverified developer** is Android developer verification, not a malware
  verdict. Register the package using `docs/developer-verification.md` instead.

## Short version (when the form has one small text box)

Bitstream is an open source (GPL-3.0) Android media center whose source lives at
https://github.com/itswill00/bitstream. It loads CloudStream `.cs3` extensions at
runtime with `PathClassLoader`, which is why Play Protect flags it: that is the
same pattern malware droppers use, but here it is a documented plugin feature,
not hidden behaviour. The APK is signed with one stable release key, is not
debuggable, and contains no spyware, adware or obfuscation. Please review the
public source and restore normal install behaviour.

## Long version

**App:** Bitstream `[version]`
**Package:** com.bitstream.app
**APK SHA-256 digest:** `[apk-sha256]`
**Release:** `[link to the GitHub release page for this version]`
**Source code:** https://github.com/itswill00/bitstream

### Why Play Protect flagged this build

Bitstream is an extension-based media center. It runs third-party CloudStream
extensions (`.cs3` files, which package dalvik bytecode with a manifest) by loading
them at runtime with `PathClassLoader`. This is the mechanism the app is built on and is
fully documented in the repository (`app/src/main/java/com/lagradost/cloudstream3/plugins/PluginManager.kt`).

Play Protect recognises this pattern as characteristic of a dropper, because
"download a file and execute it" is also what malware does. In Bitstream the
loaded files are community extensions installed from documented repositories,
not hidden payloads.

The APK also declares `REQUEST_INSTALL_PACKAGES` for its in-app updater and
permits cleartext HTTP because some video providers serve streams over plain
`http://`. These are functional requirements, not abuse.

### What is not happening

- The app does not execute hidden or encrypted code beyond the extension API it
  documents.
- There is no obfuscation, reflection-driven payload unpacking, or app cloning.
- The APK is signed with a single, stable release key (APK Signature Scheme v2
  and v3; v1 is unnecessary at minSdk 24), is not `debuggable`, and its signature
  can be verified with `apksigner`.
- Bitstream ships no media sources. All content comes from community extensions
  installed from the repositories the user configures.

### How to verify

1. Download the APK from the release link above.
2. Verify the signing certificate:
   ```bash
   apksigner verify --print-certs bitstream-<version>-release.apk
   ```
3. Inspect the source. The extension loader, network configuration and updater
   are all in the open repository.
4. Build the APK from source and compare (`scripts/build.sh -t release -s`).

### Request

Please treat this as a false positive and allow the APK to install without
blocking. If more information is needed, contact the maintainers through the
repository.

## Also useful: certificate identity

The current release signing certificate is:

```
Subject: CN=Bitstream, O=Bitstream, C=ID
SHA-256: ad25f0316b2fdc2108034442aa3584831795b4692e9616ad6b6377db1c96f07f
```

Note: the digest changes when the signing key rotates. Always use the digest
printed by `apksigner verify --print-certs` for the exact APK under review.

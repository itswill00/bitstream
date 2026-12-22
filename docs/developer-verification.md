# Android developer verification

Google's Android developer verification is separate from a Play Protect malware
warning. It checks whether an app's package name is registered to a verified
developer before Android allows an install. Enforcement started on 30 September
2026 for participating stores in Brazil, Indonesia, Singapore and Thailand, and
expands globally from January 2027.

Registering now avoids an "unverified developer" block later, even though
Bitstream is distributed directly from GitHub rather than a participating store.

## What to register

| Field | Value |
|:--|:--|
| Package name | `com.bitstream.app` |
| Signing certificate SHA-256 | `ad25f0316b2fdc2108034442aa3584831795b4692e9616ad6b6377db1c96f07f` |
| Console | https://android.google.com/developerconsole |

The certificate is the same one used by every release. Never rotate the release
key after registration without registering the new key first.

## Steps

1. Sign in to the Android Developer Console with the maintainer account and
   complete identity verification.
2. Open **Packages**, enter `com.bitstream.app`, and add the certificate
   fingerprint above.
3. For an existing package name, the console may ask for proof of ownership.
   It provides an `adi-registration.properties` challenge file. Put that file in
   `app/src/main/assets/`, build an APK signed with the release key, and upload
   it through the console. Remove the challenge file from the working tree after
   the package is registered; do not commit it.
4. Wait for the status to become **Registered**.
5. Install a fresh release on a device in an enforced region and confirm there
   is no "unverified developer" block.

## How this differs from a Play Protect warning

- **"Play Protect hasn't seen this app before" / "App scan recommended"**: the
  APK hash is new to Google. Tap **Scan app**, then install. Every new build can
  show this again; it is not a malware classification.
- **"Harmful app blocked"**: Google classified the APK as a potentially harmful
  application. Use `docs/play-protect-appeal.md` and appeal the exact SHA-256.
- **"App from an unverified developer" / install blocked by developer
  verification**: register the package as described above. Users can also use
  Android's one-time advanced flow or ADB while registration is pending.

Registration does not remove Play Protect's install-time scan, and it does not
change the app's permissions. It only proves that the package and signing key
belong to a verified developer.
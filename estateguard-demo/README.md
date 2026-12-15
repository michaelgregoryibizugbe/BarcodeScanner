# EstateGuard Demo APK

A standalone demo Android app (separate from this repository's Kotlin barcode scanner) showing how an estate security patrol app would look and behave.

## Install

1. Download `EstateGuard-Demo.apk` from this folder.
2. Copy it to an Android 7.0+ phone and tap to install (allow "Install unknown apps" for your browser/file manager).
3. It installs as **"EstateGuard Demo"** — a signed, self-contained demo (no internet access required).

## What to try

| Tab | Demo behaviour |
|---|---|
| Dashboard | Shift status, patrol progress, alarms; Residents get the red **SOS** button (3s countdown → alarm appears with location, vibration) |
| Scan | Guards "scan" QR checkpoints CP-01…CP-08 — each scan logs GPS coordinates + timestamp; "Attach photo" opens the real camera |
| History | Patrol log with coordinates; tap an entry to open the location in Google Maps |
| Chat | Residents forum — send text, simulated voice notes and file attachments |
| Settings | Profile, 2FA demo toggle, notifications, logout |

Sign in as **Guard** to scan checkpoints; sign in as **Resident** to raise SOS alarms. Any email/password is accepted in the demo.

## Simulated vs real

- **Real:** GPS capture, camera photo attach, Google Maps deep links, vibration/alarm flow, chat, on-device persistence.
- **Simulated (production TODO):** actual QR decode via camera (ML Kit/ZXing), cloud sync of daily patrol logs, real email + 2FA accounts, admin console.

## Build from source

`source/` contains the complete app (Java, plain Android SDK — no Gradle/AndroidX needed):

```bash
# requires JDK 17 + Android build-tools 34 + platform android-34
bash source/build.sh   # -> EstateGuard-Demo.apk
```

`source/build.sh` runs aapt2 → javac → d8 → zipalign → apksigner with a demo keystore.

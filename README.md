# Hacker Z24

**Brand-new, clean, professional rebuild (not the old code).** Jetpack Compose + Material 3 + MVVM.

## Idea
Device-binding **Proof of Concept** for **your own account + your own device + with permission**:
capture & replay `mdk`, `device_id`, cookies, `Set-Cookie`, User-Agent (+ optional `num_id`/`password`)
from `https://student.metmans.edu.eg`. **Local-only. No off-device. No clipboard/Smart-Paste.**

## Features
- Embedded `WebView` + automatic capture (no manual entry). 
- **Built-in VPN (MITM) + app-generated CA + external Chrome capture** (`TODO(verify)`, see docs). 
- **Camera permission + WebView camera** (whole app). 
- **ChromeSkin mode** (whole app: Chrome-like UI + Chrome UA + open external Chrome). 
- Encrypted local store; no backups; hardened. 
- Clear steps; smooth Material 3; dark/light; dynamic color; custom icon.

## Icon
`icon_source.jpg` (renamed) → adaptive `ic_launcher`/`ic_launcher_round`. **Model can't view it; verify visually.**

## Build (NOT verified here; no Android SDK)
```bash
export JAVA_HOME=/opt/jdk-17            # JDK17, NOT Kali JDK25
# Android SDK + platform-35 + build-tools
cp local.properties.example local.properties && printf 'sdk.dir=%s\n' "$ANDROID_HOME" >> local.properties
./gradlew clean testDebugUnitTest assembleDebug --no-daemon
```
**VPN `TODO(verify)`; needs native `tun2socks` + TLS-MITM + manual CA.** Personal use + permission.

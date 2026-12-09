# Zyne Mouse v0.9.0 — Shizuku Integration Preview

Zyne Mouse is an original Android input utility. This project uses its own source, branding, and interface. It does not copy Nebula Mouse Pro source code, assets, or UI.

## Included in this source build

- Five game profiles: Free Fire, Free Fire MAX, PUBG Mobile, Call of Duty Mobile, and Other.
- Six keyboard-to-screen-tap mapping slots per profile.
- Local profile settings with text import/export.
- Basic one-pass macro list: up to 10 screen taps, 300–5000 ms delay.
- Macro step deletion, reordering, playback, and stop.
- Mouse movement/button/wheel test surface and received-event-rate estimate.
- Pointer-capture test while Zyne is the focused app window (Android 8.0+).
- Analog vector test pad inside Zyne only.
- Draggable floating panel (requires overlay permission).
- Accessibility foreground-app event detection.
- CPU/RAM diagnostics and cleanup limited to Zyne's own cache/process.
- Shizuku API integration: status, permission request, and read-only diagnostics.
- GitHub Actions workflow for debug and release APK builds.

## Important: gameplay capability status

This is **not yet a full Nebula Mouse Pro replacement** and must not be represented as ready for full gameplay mapping.

| Capability | Current status |
|---|---|
| Save keyboard-to-coordinate mappings | Implemented |
| Accessibility key event to screen tap | Basic implementation; compatibility varies by game/device |
| Mouse click-to-touch mapping | Not implemented |
| Sustained touch / hold and release mapping | Not implemented |
| WASD continuous virtual joystick injection | Not implemented |
| Relative mouse-look injection into another game | Not implemented |
| Multi-touch game mapping editor | Not implemented |
| Full macro recorder / hold / loop engine | Not implemented |
| Hardware polling-rate setter | Not implemented; only event-rate estimate in Zyne's test view |
| Global native input grab | Not implemented; pointer capture is limited to Zyne's focused window |
| Shizuku privileged input injection | Not implemented; Shizuku is currently used for status and read-only diagnostics |
| System-wide RAM/CPU/GPU boost | Not implemented; Android manages system resources |
| Anti-cheat bypass | Not included |

Accessibility gesture dispatch may be ignored or blocked by some games. Shizuku does not automatically grant root, native input-driver functionality, or permission to inject input into arbitrary games. Wireless Debugging pairing and permission grants must be performed by the device owner. No feature should be marked complete until it has been built and tested on target hardware.

## Permissions and setup

1. Install Shizuku from its official distribution channel and start it using the supported method for the device.
2. Grant Zyne permission inside Shizuku when prompted.
3. Enable Zyne's Accessibility service only if you understand and accept its permissions.
4. Grant overlay permission only if you want the floating panel.

Zyne does not silently enable Wireless Debugging or grant itself privileged access.

## Build APK with GitHub Actions

1. Upload the contents of this project folder to a GitHub repository.
2. Open the **Actions** tab and enable workflows if requested.
3. Run **Build Zyne Mouse APK** manually, or push to `main`/`master`.
4. Download the artifact named `zyne-mouse-v0.9.0-apks`.

The workflow builds debug and release APKs using JDK 17, Android SDK platform 35, Android Gradle Plugin 8.9.1, Kotlin 2.1.0, and Gradle 8.11.1.

## Verification status

- Source ZIP archive integrity: checked.
- Android Gradle compilation: **not run in this environment**.
- Physical-device testing: **not performed**.
- Therefore, this ZIP is a source package for GitHub Actions, not a verified APK.

## Version history

- v0.7.0: foreground-app event detection and macro step editing.
- v0.8.0: in-app pointer capture test, analog vector test, and process-memory trim request.
- v0.9.0: Shizuku API integration, permission/status UI, read-only diagnostics, and corrected release documentation.
- v1.0.0: reserved for a release candidate after successful build and device testing; it is not considered final yet.

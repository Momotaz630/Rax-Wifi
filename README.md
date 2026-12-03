# RAX WiFi Auditor (Android)

Root-enabled Android Wi-Fi security auditing starter app. It provides nearby Wi-Fi scan results, advertised security-mode labeling, a root permission check, and router-hardening guidance. It is intentionally a defensive/passive auditor, not a password cracker or access-control bypass tool.

## Build APK with GitHub Actions (phone-only)
1. Extract this ZIP.
2. Create a GitHub repository and upload/commit all project files to its `main` branch.
3. Open GitHub → repository → Actions → **Build RAX WiFi Auditor APK**.
4. Select **Run workflow** if it did not run automatically.
5. When complete, open the workflow run and download artifact `RAX-WiFi-Auditor-debug-apk`.
6. Extract artifact ZIP; install `app-debug.apk` on your Android device. Allow install from that source when prompted.

## Local build
Requires JDK 17 and Gradle 8.14.3 (Android Gradle Plugin 8.10.1). Run:
`gradle assembleDebug`
APK output: `app/build/outputs/apk/debug/app-debug.apk`

## Use
- Install and launch.
- Enable Wi-Fi.
- Grant nearby Wi-Fi/location permissions when requested (Android version/vendor behavior varies).
- Tap **Scan Wi-Fi** to display visible networks and their advertised security type.
- Tap **Check Root** and approve the `su` prompt in Magisk/your root manager.
- Use the router-hardening checklist only for routers you own or are authorized to administer.

## Limits
Android may throttle scans, require location services, or restrict results. Root status does not automatically enable monitor mode or packet injection; those require compatible chipset/driver support. This app does not crack Wi-Fi credentials, exploit routers, or connect to networks without permission.

## Project
- Kotlin + Jetpack Compose
- minSdk 26 / targetSdk 35
- GitHub Actions debug APK workflow

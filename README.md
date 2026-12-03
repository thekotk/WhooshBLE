# Whoosh BLE Controller — Android Studio project

Version 1.1 includes a reference panel for the GATT profile reported from the user's nRF Connect inspection.

## Observed GATT profile
- Service reported as `FEEO` in text (possibly `FEE0`; previous screenshot appeared to show `FFE0`): characteristic `FEE1`, READ / WRITE / NOTIFY / INDICATE.
- Service `1C18`: characteristics `3D2A`, `9F2A`, `572A`, all READ / WRITE / NOTIFY / INDICATE.
- Service `E018`: characteristic `DD1A` (WRITE), characteristic `DD2A` (READ / WRITE / NOTIFY / INDICATE).

The app scans, connects, discovers services, reads readable characteristics, enables notifications when a characteristic is selected, and allows manual HEX writes to writable characteristics.

## Build
1. Open this folder in Android Studio.
2. Allow Gradle sync.
3. Build > Build Bundle(s) / APK(s) > Build APK(s).
4. Install the APK and grant Nearby devices permission.

## Safety and protocol status
This is a BLE diagnostic client, not a verified Whoosh command implementation. The characteristic UUIDs and properties do not reveal the command format or authorization requirements. No command is sent automatically. Do not write unknown bytes to a scooter/controller or safety-critical module. Use only a device and account you are authorized to service.

## Build APK using GitHub Actions (phone-friendly, no Android Studio required)
1. Create a GitHub account and a new empty repository.
2. Upload the contents of this project ZIP to the repository (keep the `.github/workflows/build-apk.yml` file).
3. Open the repository's **Actions** tab and run **Build Whoosh BLE APK** (or wait for the automatic build after uploading to `main`).
4. Open the completed workflow run, scroll to **Artifacts**, and download `Whoosh-BLE-Controller-debug-apk`.
5. Extract the downloaded artifact ZIP on Android and install `app-debug.apk`. Android may ask you to allow installation from that browser/file manager.

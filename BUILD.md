# Build guide

## Requirements

- JDK 17
- Android SDK 36
- Android Studio or the checked-in Gradle wrapper

Set the Android SDK path in `local.properties` when Android Studio has not created it:

```properties
sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk
```

Keep `local.properties` out of version control.

## Debug build

Windows:

```powershell
.\gradlew.bat :app:assembleDebug --no-daemon
```

macOS or Linux:

```bash
./gradlew :app:assembleDebug --no-daemon
```

Output: `app/build/outputs/apk/debug/app-debug.apk`

Install the debug build on a connected device:

```powershell
.\gradlew.bat :app:installDebug
```

## Verification

```powershell
.\gradlew.bat :app:testDebugUnitTest :app:lintDebug --no-daemon
```

Run instrumentation tests with an emulator or device attached:

```powershell
.\gradlew.bat :app:connectedDebugAndroidTest --no-daemon
```

## Release bundle

Create the local upload key once with `.\scripts\create-upload-keystore.ps1` (or `./scripts/create-upload-keystore.sh`). That writes gitignored `release/campalette-upload.jks` and `keystore.properties`. Use the guarded task below for anything intended for Play: it fails when the keystore is missing, incomplete, or the generated bundle does not carry a verifiable JAR signature.

```powershell
.\gradlew.bat clean :app:testDebugUnitTest :app:lintRelease :app:signedBundleRelease --no-daemon
```

Output: `app/build/outputs/bundle/release/app-release.aab`

To verify release compilation without an owner key, use `:app:assembleRelease`. That task produces an unsigned APK for local inspection and must not be uploaded.

Release builds target API 36, enable R8, and remove unused resources. Follow [PUBLISHING.md](PUBLISHING.md) before uploading a bundle.

## Automatic builds

[`.github/workflows/android.yml`](.github/workflows/android.yml) runs the unit tests and lint, then builds the release APK, on every update of `main` and on pull requests into it. To download an APK, sign in to GitHub, open the run under **Actions**, and choose the file under **Artifacts**. GitHub deletes it after 90 days.

Without a signing key in the repository's secrets, each APK is signed with a temporary key. Android then refuses to install one build over another, and uninstalling the old one deletes its palettes. To sign every build of `main` with your own key, create it with `./scripts/create-upload-keystore.sh` and store it once:

```bash
base64 -i release/campalette-upload.jks | gh secret set SIGNING_KEYSTORE
gh secret set SIGNING_PROPERTIES < keystore.properties
```

Pull requests never use that key.

The device tests need an emulator or phone, so run them locally before you push:

```bash
./gradlew :app:connectedDebugAndroidTest --no-daemon
```

## Benchmark build

The `benchmark` module contains startup, scroll, and baseline-profile journeys. It needs a connected emulator or physical device:

```powershell
.\gradlew.bat :app:generateBaselineProfile --no-daemon
```

The benchmark variant uses the debug signing key and must not be uploaded to Google Play.

## Troubleshooting

- Dependency downloads require access to Google's Maven repository and Maven Central.
- Run `adb devices` when Gradle cannot find a target device.
- Wait for `adb shell getprop sys.boot_completed` to return `1` before installing on a newly started emulator.
- Check camera permission and the AVD camera source when the preview does not start.

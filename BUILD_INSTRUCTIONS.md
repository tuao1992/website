# Build instructions

## Requirements

| Tool | Version |
|---|---|
| JDK | 21 (17 or later works) |
| Android SDK | Platform `android-37.2`, Build-Tools 37.0.0, Platform-Tools |
| Android Studio | A current release that supports AGP 9.5 (Help › Check for Updates) |
| Gradle | Provided by the wrapper (`./gradlew`, 9.9.2, checksum-verified) |

The first build downloads dependencies from Google Maven and Maven Central, and the first test run downloads
Robolectric's Android runtime, so both need network access.

## Open in Android Studio

1. **File › Open** and choose the repository root (the folder with `settings.gradle.kts`).
2. Let Gradle sync. Studio writes `local.properties` with your SDK path; on the command line, create it
   yourself: `sdk.dir=/path/to/Android/sdk`.
3. Run the **app** configuration on a device or emulator. The debug build installs as
   `com.weldrite.app.debug`, next to the release app.

## Build from the command line

```bash
./gradlew :app:assembleDebug      # app/build/outputs/apk/debug/app-debug.apk
./gradlew :app:assembleRelease    # app/build/outputs/apk/release/app-release.apk (signed if configured)
./gradlew :app:bundleRelease      # app/build/outputs/bundle/release/app-release.aab (for Google Play)
```

The release build runs R8 (code shrinking and obfuscation) and resource shrinking. Without signing
configuration it produces an unsigned APK rather than silently signing with the debug key.

Install on a connected device:

```bash
adb install -r apk/app-release.apk
```

If an earlier Weldrite build signed with a different key is installed, uninstall it first:
`adb uninstall com.weldrite.app`.

## Release signing

The release key is never committed. The build reads it from **`keystore.properties`** in the repository root
(gitignored), or from environment variables.

```properties
# keystore.properties (copy keystore.properties.example)
storeFile=weldrite-release.jks       # relative to the repository root, or an absolute path
storePassword=…
keyAlias=weldrite
keyPassword=…
```

| Environment variable | Property |
|---|---|
| `WELDRITE_KEYSTORE` | `storeFile` |
| `WELDRITE_KEYSTORE_PASSWORD` | `storePassword` |
| `WELDRITE_KEY_ALIAS` | `keyAlias` |
| `WELDRITE_KEY_PASSWORD` | `keyPassword` |

The environment variables suit CI: store the keystore as a base64 secret, decode it to a file in the job,
then point `WELDRITE_KEYSTORE` at it.

The release key used for `apk/app-release.apk`:
- 4096-bit RSA, valid until 2054
- alias `weldrite`
- certificate SHA-256: `A1:3E:AE:7F:44:40:91:93:2D:C6:C0:B5:79:CD:8C:33:5C:10:64:9D:BE:08:84:24:A9:3A:AD:D1:C0:99:70:32`

**Back up the keystore and its password.** Without them, a sideloaded app can never be updated.

**On Google Play, enrol in Play App Signing** (the default for new apps). Google then holds the app signing
key, and this keystore becomes your *upload key*, which Google can reset if it is ever lost or leaked.

To create a new key instead:

```bash
keytool -genkeypair -keystore weldrite-release.jks -storetype PKCS12 -alias weldrite \
  -keyalg RSA -keysize 4096 -validity 10000 \
  -dname "CN=Weldrite, O=Sindhucon Products & Services Pvt. Ltd., L=Navi Mumbai, ST=Maharashtra, C=IN"
```

Verify a signed APK:

```bash
$ANDROID_HOME/build-tools/37.0.0/apksigner verify --verbose --print-certs apk/app-release.apk
```

## Tests, screenshots and lint

```bash
./gradlew :content:test :app:testDebugUnitTest   # all JVM tests
./gradlew :app:verifyRoborazziDebug              # screenshot tests compared with app/src/test/screenshots
./gradlew :app:recordRoborazziDebug              # re-record the golden images after an intended UI change
./gradlew :app:lintDebug                         # Android lint
```

When a screenshot differs, Roborazzi writes `*_compare.png` (reference, diff and new side by side) to
`app/build/outputs/roborazzi/`.

To fetch Robolectric's runtime jars from an internal mirror, set `ROBOLECTRIC_REPO_URL`.

## Refreshing the bundled catalogue

The APK ships a snapshot of weldrite.in so the app works offline from the first launch. Refresh it before each
release:

```bash
./gradlew :tools:content-sync:run --args="--check"     # report changes on the site, exit 1 if stale
./gradlew :tools:content-sync:run                      # rebuild content.json, images and test fixtures
./gradlew :tools:content-sync:run --args="--offline"   # rebuild from the saved API data after editing curated.json
```

Then run the tests. The screenshot goldens change when products change, so review the diffs and re-record.

## Firebase Cloud Messaging

1. In the [Firebase console](https://console.firebase.google.com/), create a project and add Android apps
   `com.weldrite.app` and `com.weldrite.app.debug`.
2. Save `google-services.json` as `app/google-services.json`. It is gitignored, and the Google Services
   plugin is applied automatically when the file exists.
3. Rebuild. Send messages to the topic `weldrite-updates`. An optional data field `link` (for example
   `weldrite://product/<slug>`, `weldrite://group/<slug>` or `weldrite://downloads`) opens that screen.

## Verified links to weldrite.in

The app handles `https://weldrite.in/product/<slug>/`. For Android to open those links in the app without
asking, weldrite.in must serve `https://weldrite.in/.well-known/assetlinks.json`:

```json
[{
  "relation": ["delegate_permission/common.handle_all_urls"],
  "target": {
    "namespace": "android_app",
    "package_name": "com.weldrite.app",
    "sha256_cert_fingerprints": [
      "A1:3E:AE:7F:44:40:91:93:2D:C6:C0:B5:79:CD:8C:33:5C:10:64:9D:BE:08:84:24:A9:3A:AD:D1:C0:99:70:32"
    ]
  }
}]
```

With Play App Signing, use the **app signing key** fingerprint from Play Console › Test and release › App
integrity instead (or list both). Until the file is published, product links open in the browser and
`weldrite://` links still work.

## Raising targetSdk

The app targets API 36, which Google Play requires for new apps and updates until 31 Aug 2027. Before moving
to 37 (Android 17):

1. Read the [Android 17 behaviour changes for apps targeting 37](https://developer.android.com/about/versions/17/behavior-changes-17).
2. Set `targetSdk = 37` in `app/build.gradle.kts`. When Robolectric supports SDK 37, raise
   `@Config(sdk = …)` in the screenshot tests too.
3. Run the tests, then check on an Android 17 device:
   - edge-to-edge and predictive back
   - tablet orientation and resizing
   - notifications
   - opening and sharing downloaded PDFs
   - WhatsApp and email hand-off

## Updating dependencies

Versions live in `gradle/libs.versions.toml`. Lint's "newer version available" checks are off so that
reports stay focused on code. To list available updates, run:

```bash
./gradlew :app:lintDebug -PversionChecks
```

On 12 Dec 2026 these updates were available but less than two weeks old, so the tested versions were kept:
Kotlin 2.5.0, Compose BOM 2026.12.00, Firebase BOM 35.3.0, Coil 3.7.0, Roborazzi 1.81.0 and Gradle 9.9.4.
After upgrading, run the full test suite and `verifyRoborazziDebug`.

## Troubleshooting

| Symptom | Fix |
|---|---|
| `SDK location not found` | Create `local.properties` with `sdk.dir=…` or set `ANDROID_HOME`. |
| `Failed to find target android-37.2` | Install it: `sdkmanager "platforms;android-37.2" "build-tools;37.0.0"`. |
| Release APK is unsigned | `keystore.properties` or the `WELDRITE_*` variables are missing or wrong. |
| `INSTALL_FAILED_UPDATE_INCOMPATIBLE` | The installed app has a different signing key: uninstall it first. |
| Out of memory in tests | Tests run with a 3 GB heap. Close other Gradle daemons (`./gradlew --stop`). |

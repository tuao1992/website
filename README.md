# Weldrite for Android

The Weldrite catalogue as a native Android app. It covers every product, brochure and contact route on
[weldrite.in](https://weldrite.in), works on phones and tablets, and keeps working without a connection.

| | |
|---|---|
| Version | 2.0.0 (versionCode 3) |
| Package | `com.weldrite.app` (debug build: `com.weldrite.app.debug`, installs alongside) |
| Android | 7.0 and later (minSdk 24); targets API 36, compiled against API 37.2 |
| Download | [`apk/app-release.apk`](apk/app-release.apk) (signed release, 6.1 MB) · [`apk/app-debug.apk`](apk/app-debug.apk) |
| Build | See [BUILD_INSTRUCTIONS.md](BUILD_INSTRUCTIONS.md) |
| Website analysis | See [SITEMAP.md](SITEMAP.md) |

> **Upgrading from an earlier test build?** Version 2.0.0 is signed with a new release key, so uninstall
> the old app first. Android refuses to update an app across signing keys.

## Screenshots

The JVM screenshot tests render these images from the real screens, ViewModels and bundled data, so they
always match the code. All 33 are in [`app/src/test/screenshots`](app/src/test/screenshots).

<table>
  <tr>
    <td><img src="app/src/test/screenshots/home_1_top.png" width="200" alt="Home"></td>
    <td><img src="app/src/test/screenshots/products.png" width="200" alt="Products"></td>
    <td><img src="app/src/test/screenshots/product_upvc542_1.png" width="200" alt="Product details"></td>
    <td><img src="app/src/test/screenshots/search_cpvc.png" width="200" alt="Search"></td>
  </tr>
  <tr>
    <td align="center">Home</td><td align="center">Products</td><td align="center">Product details</td><td align="center">Search</td>
  </tr>
  <tr>
    <td><img src="app/src/test/screenshots/dealers.png" width="200" alt="Dealers"></td>
    <td><img src="app/src/test/screenshots/downloads.png" width="200" alt="Downloads"></td>
    <td><img src="app/src/test/screenshots/contact_1.png" width="200" alt="Contact"></td>
    <td><img src="app/src/test/screenshots/inquiry_product.png" width="200" alt="Product inquiry"></td>
  </tr>
  <tr>
    <td align="center">Dealers</td><td align="center">Downloads</td><td align="center">Contact</td><td align="center">Inquiry</td>
  </tr>
  <tr>
    <td><img src="app/src/test/screenshots/home_dark.png" width="200" alt="Dark theme"></td>
    <td><img src="app/src/test/screenshots/certifications.png" width="200" alt="Certifications"></td>
    <td><img src="app/src/test/screenshots/profile.png" width="200" alt="Profile"></td>
    <td><img src="app/src/test/screenshots/settings.png" width="200" alt="Settings"></td>
  </tr>
  <tr>
    <td align="center">Dark theme</td><td align="center">Certifications</td><td align="center">Profile</td><td align="center">Settings</td>
  </tr>
</table>

Tablets get a navigation rail, wider grids and a two-pane product page:

<img src="app/src/test/screenshots/tablet_home.png" width="49%" alt="Tablet home"> <img src="app/src/test/screenshots/tablet_product.png" width="49%" alt="Tablet product">

## Features

Bottom navigation (a rail on tablets): **Home · Products · Dealers · Downloads · Contact**. The other screens
are Splash, Category, Product details, Search, About, Certifications, Product inquiry, Become a distributor,
Profile, Settings and the in-app PDF reader.

- **Home** has the hero slider (the site's all-products banner plus its five range slides) and the stats
  17+ years, 200+ distributors, Pan India and ISO. Below them: the certified-quality highlight (NSF/ANSI 14),
  product ranges, new launches, "Why Weldrite?", "Why choose us?", the site's call-back form (name,
  phone, role, pincode), and a footer with address, phone and email.
- **Products** lists all 37 products in the site's 6 ranges and 11 categories. It has range and category
  chips, a paged grid, sorting (recommended, A–Z, Z–A, newest) and pull-to-refresh.
- **Product details** has a zoomable photo, highlights, how to apply, description, a specifications and
  packaging table, applications, certifications, a brochure link and related products. You can also send an
  inquiry (WhatsApp or email), share the product or open it on weldrite.in.
- **Search** finds products as you type, across names, SKUs, categories, ranges, pack sizes and
  highlights (e.g. "cpvc 118"). It keeps recent searches and offers range shortcuts.
- **Dealers** has state and city pickers covering all 36 states and UTs. The head office card offers call,
  WhatsApp and directions. A one-tap WhatsApp request asks for the nearest dealer in the chosen area.
- **Downloads** carries the four brochures published on the site. Each one downloads with progress and
  cancel, then stays available offline in the in-app PDF reader. You can also open it in another app, share
  it or delete it.
- **Contact** offers call, WhatsApp, email and map, plus an inquiry form (Name, Company, Mobile, Email, City,
  State, Message) with field validation. **Become a distributor** follows the site's form: name, email,
  phone, firm, GSTIN, address, state, pincode and description.
- **Profile** stores your details on the phone to pre-fill forms and keeps a history of sent inquiries with
  "send again".
- **Settings** covers the theme (system, light or dark), notifications, catalogue refresh, storage
  (brochures, image cache, search history), open-source licences and the version.
- **Push notifications** use Firebase Cloud Messaging on the topic `weldrite-updates`. A message can deep-link
  to a product, a range or Downloads.
- **Deep links:** `weldrite://product/<slug>`, `weldrite://group/<slug>`, `weldrite://downloads` and
  `https://weldrite.in/product/<slug>/`.

## How it works

**Offline first.** The APK ships a complete snapshot of the site: products, categories, packaging tables,
copy and images, in [`assets/content.json`](app/src/main/assets/content.json) plus
[`assets/images`](app/src/main/assets/images). It is loaded into Room on first launch, so the app is fully
usable before it ever reaches the network.

**Live refresh.** The catalogue refreshes from weldrite.in's public, read-only WooCommerce Store API
(`/wp-json/wc/store/v1`):
- on launch, when the cache is older than 6 hours
- on pull-to-refresh
- every 12 hours in the background via WorkManager, only on a network connection

Pages are fetched in full and applied in one database transaction, and products removed from the site are
pruned. A failed refresh never empties the catalogue. Product photos are cached on disk (Coil) for offline
browsing.

**Inquiries go out via WhatsApp or email.** The app builds the message, then opens WhatsApp or the email app
addressed to Weldrite, and the user taps send there. It does not post to the website's Contact Form 7
forms: those reuse one field name for several inputs and lose data (see
[SITEMAP.md › Website issues](SITEMAP.md#website-issues)). Sent inquiries are kept in Profile.

**Dealers.** weldrite.in does not publish a dealer list. The app shows the head office and a WhatsApp
"nearest dealer" request carrying the chosen state and city. Once Weldrite has a list, set
`Config.DEALERS_FEED_URL` to a JSON feed and the app lists dealers by state and city.

## Architecture

```
:app                    Android app: Compose UI, ViewModels, Room cache, refresh, downloads, FCM
 └─ :content            Pure Kotlin: catalogue model, weldrite.in HTML parser, Store API mappers
:tools:content-sync     JVM tool that rebuilds the bundled snapshot from the live site
 └─ :content            (the same parser, so the app and the snapshot can never disagree)
```

- **MVVM with unidirectional data flow.** Compose screens observe `StateFlow`s from ViewModels; ViewModels
  call repositories; repositories own the data sources (Room, Retrofit, DataStore, files).
- **Manual dependency injection.** [`AppContainer`](app/src/main/java/com/weldrite/app/core/AppContainer.kt)
  builds every singleton once and needs no annotation processing or reflection.
- **Navigation.** Type-safe Navigation Compose routes, `NavigationSuiteScaffold` for the bottom bar or rail,
  and window size classes for the layouts.
- **Data.** Room (catalogue, inquiries) with Paging 3, DataStore (settings, profile), Retrofit with
  kotlinx.serialization, OkHttp with an HTTP cache, and WorkManager.

| Area | Libraries (versions in [`gradle/libs.versions.toml`](gradle/libs.versions.toml)) |
|---|---|
| Language and build | Kotlin 2.4.21, AGP 9.5.3 (built-in Kotlin), Gradle 9.9.2 (Kotlin DSL, version catalogue), KSP |
| UI | Jetpack Compose (BOM 2026.11.01), Material 3, Material 3 Adaptive, Navigation Compose, Splash Screen |
| Data | Room 2.8.5, Paging 3.5.3, DataStore 1.3.0, WorkManager 2.12.0 |
| Network and images | Retrofit 3.0.0, OkHttp 5.5.1, kotlinx.serialization, Coil 3.6.3 |
| Push | Firebase Cloud Messaging (Firebase BOM 35.2.0) |
| Tests | JUnit 4, Robolectric 4.18.1, Roborazzi 1.79.0, Turbine, MockWebServer, Room and Paging testing |

```
app/src/main/java/com/weldrite/app/
  core/            Config, AppContainer, validation, search tokens, network monitor, intents
  data/local/      Room entities, DAOs, database
  data/remote/     Retrofit service, OkHttp client, certificate pinner
  data/repository/ Catalogue, brochures, dealers, inquiries
  data/seed/       Bundled snapshot loader
  data/sync/       Background catalogue sync worker
  notifications/   FCM service, notification channel, topic subscription
  ui/              Theme, shared components, navigation, one package per screen
content/           Model + parser (unit-tested against the real site HTML)
tools/content-sync/curated.json   Editorial content: company copy, contact, slides, ranges, brochures,
                                  certifications, dealers
```

## Configuration

Settings live in two places:
- **Technical settings** are in [`Config.kt`](app/src/main/java/com/weldrite/app/core/Config.kt): endpoints,
  cache ages, sync interval, page size, dealer feed, notification topic, timeouts, cache sizes and
  certificate pinning.
- **Editorial content** is in [`tools/content-sync/curated.json`](tools/content-sync/curated.json): company
  text, contact details, hero slides, ranges, applications, brochures, certifications and dealers. Edit it,
  then rebuild the snapshot with `./gradlew :tools:content-sync:run --args="--offline"`.

The product catalogue itself always comes from weldrite.in. To refresh the bundled snapshot before a release:

```bash
./gradlew :tools:content-sync:run --args="--check"   # what changed on the site; writes nothing
./gradlew :tools:content-sync:run                    # rebuild content.json, images and test fixtures
```

## Push notifications

FCM is wired in but stays inactive until a Firebase config is added:

1. Create a Firebase project and add Android apps `com.weldrite.app` and `com.weldrite.app.debug`.
2. Download `google-services.json` into `app/`. It is gitignored, and the build applies the Google Services
   plugin automatically when the file exists.
3. Rebuild. Each installation with notifications on subscribes to the topic `weldrite-updates`.
4. Send to that topic from the Firebase console. An optional data field `link` such as
   `weldrite://product/cpvc-hd-yellow-956` opens that screen when the notification is tapped.

Until then, Settings tells users announcements will start once Weldrite turns on push messaging.

## Security

- **No secrets in the repository.** Release signing reads `keystore.properties` or `WELDRITE_*` environment
  variables. Both, the keystore and `google-services.json` are gitignored.
- **HTTPS only.** The network security config disables cleartext traffic and trusts system CAs only (debug
  builds also trust user CAs, for QA proxies). The app only reads public catalogue data and sends nothing to
  the website.
- **Certificate pinning is implemented but off by default.** weldrite.in's certificates rotate between
  certificate authorities: Certificate Transparency logs show Google Trust Services (Sep and Nov 2026),
  Sectigo (Sep 2026) and Let's Encrypt (Oct 2026). Any pin would break the catalogue refresh at the next
  rotation. To enable it once the site keeps one CA:
  - set `CERTIFICATE_PINNING_ENABLED = true`
  - list the issuing CA's SPKI hash plus a backup in `CERTIFICATE_PINS` (`"sha256/<base64>"`)
  - [`CertificatePinningTest`](app/src/test/java/com/weldrite/app/data/CertificatePinningTest.kt) covers
    the pinner
- **R8 code shrinking, obfuscation and resource shrinking** apply to the release build. Verbose and debug
  logs are stripped.
- **Input validation:** Indian mobile numbers, email, GSTIN and required fields, all unit-tested.
- **Minimal surface.** Only the launcher activity is exported. PDFs are shared through a scoped FileProvider.
  Backups include only settings and the saved profile.

## Testing

```bash
./gradlew :content:test :app:testDebugUnitTest   # 68 JVM tests (incl. screenshot tests)
./gradlew :app:verifyRoborazziDebug              # compare every screen against the 33 golden images
./gradlew :app:recordRoborazziDebug              # re-record goldens after an intended UI change
./gradlew :app:lintDebug                         # Android lint (clean: no errors or warnings)
```

The tests cover:
- the HTML parser against real product pages
- the Store API mapping, plus a guard that the bundled snapshot matches the parser
- the repositories (seeding, refresh, pruning, failure handling) against an in-memory Room database and
  MockWebServer
- validation, search tokenisation, inquiry text and form state, and certificate pinning
- phone and tablet screenshots of every screen

The screenshots render on the JVM through Robolectric. This build has not been run on a physical device or
emulator, so test it on a few real phones before publishing.

## Notes

- **Prices:** weldrite.in shows none, and neither does the app.
- **targetSdk 36:** this is the Google Play requirement until 31 Aug 2027. Raise it to 37 after testing on
  Android 17 ([how](BUILD_INSTRUCTIONS.md#raising-targetsdk)).
- **Certifications:** they appear as stated on weldrite.in and on product labels. NSF/ANSI 14, ASTM, ANSI
  and Lo-VOC are shown on solvent cements only.
- **Fonts:** Outfit and DM Sans, bundled under the SIL Open Font License (texts in
  [`assets/licenses`](app/src/main/assets/licenses)).
- **Content:** product information and images © Sindhucon Products & Services Pvt. Ltd.

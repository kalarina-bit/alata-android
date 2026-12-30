<p align="center">
  <img src="assets/icon-rounded.png" width="104" alt="Alata icon">
</p>

<h1 align="center">Alata</h1>

<p align="center">
  <b>Indie games from their creators — discover, install and follow on Android</b><br>
  <sub>The official app for <a href="https://alata.skysparkle.cc">alata.skysparkle.cc</a>: APKs straight from developers, devlogs, ratings and comments. No ads, no trackers.</sub>
</p>

<p align="center">
  <a href="https://alata.skysparkle.cc/g/alata"><img src="https://alata.skysparkle.cc/badge/alata.svg?type=version" alt="Version on Alata"></a>
  <a href="https://alata.skysparkle.cc/g/alata"><img src="https://alata.skysparkle.cc/badge/alata.svg?type=downloads" alt="Downloads on Alata"></a>
  <a href="https://alata.skysparkle.cc/g/alata"><img src="https://alata.skysparkle.cc/badge/alata.svg?type=rating" alt="Rating on Alata"></a>
</p>

<p align="center">
  <a href="https://alata.skysparkle.cc/g/alata"><img src="assets/badge_alata.png" height="60" alt="Get it on Alata"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/kalarina-bit/alata-android"><img src="assets/badge_obtainium.png" height="60" alt="Get it on Obtainium"></a>
  <a href="https://github.com/kalarina-bit/alata-android/releases/latest"><img src="assets/badge_github.png" height="60" alt="Get it on GitHub"></a>
</p>

<p align="center">
  <img src="assets/screenshots/1-discover.png" width="160" alt="For you">
  <img src="assets/screenshots/2-install.png" width="160" alt="One tap install">
  <img src="assets/screenshots/3-search.png" width="160" alt="Explore games">
  <img src="assets/screenshots/4-manage.png" width="160" alt="Manage apps">
</p>

## Features

- **Store** — a home screen where the feathers of a wing are game covers, editors' choice, top charts, new and updated games, genres and tags.
- **Search** with filters by sort, platform, genre and tags. 18+ stays hidden until you turn it on.
- **One-tap install** — APK, and split packages (APKS, XAPK) with only the parts your phone needs.
- **Auto-update** over Wi-Fi or any network; Android 12+ updates apps installed by Alata without extra prompts.
- **Safe files** — every file is checked on VirusTotal, and the app shows whether the APK matches the developer's published key.
- **Community** — ratings, reviews with developer replies, comments, devlogs and following creators, with direct links to support them.
- **Testing** — join open or closed tests, pre-register for upcoming games. New games go live after players confirm a build and a moderator approves it.
- **Private** — no third-party analytics, no Google Play Services; you can use your own Alata server. Paid placements are always marked *Sponsored*.
- **Light and dark theme**, English and Russian. Android 8.0 or newer.

## How it works

The app talks to the Alata web API (`/api/v1`). Sign-in and sign-up are native screens; the app gets a key for reading and social actions, which you can revoke in your account settings. Games are downloaded with Android's DownloadManager and installed by the system installer — Alata never installs anything silently.

Links to `https://alata.skysparkle.cc/g/…` and `/u/…` open in the app.

## Build

JDK 17+ and Android SDK 36:

```sh
./gradlew assembleRelease
```

<details>
<summary>Releasing</summary>

To sign, put `keystore.properties` next to `settings.gradle.kts` (it is ignored by git):

```properties
storeFile=/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

1. Bump `versionName` and `versionCode` in `app/build.gradle.kts` (`versionCode` goes up by one).
2. Add `fastlane/metadata/android/{en-US,ru-RU}/changelogs/<versionCode>.txt`.
3. Build with `./gradlew assembleRelease` — the APK is signed by Gradle. Don't re-sign it with `apksigner`: reproducible builds compare exactly this file.
4. Tag the commit as `v<versionName>` (e.g. `v1.2.1`) and upload the APK to the release as `Alata-v<versionName>.apk`.

</details>

<details>
<summary>Tests</summary>

```sh
./gradlew testDebugUnitTest -Proborazzi.test.record=true
```

Robolectric renders every screen without an emulator; screenshots land in `app/build/outputs/roborazzi`. Add `ALATA_TEST_NIGHT=1` for the dark theme. `ApiTest` and `RootTest` run against a live server (`ALATA_TEST_SERVER`, default `http://localhost:3000`) and are skipped when it isn't running.

</details>

<details>
<summary>Verify the APK</summary>

Every official APK is signed with the same key:

```sh
apksigner verify --print-certs Alata-v<version>.apk
```

```
56:0A:D8:71:B7:9C:50:93:66:4F:FC:83:65:80:52:2C
38:F0:D1:D4:B0:63:80:1F:35:A5:50:10:1F:7C:19:81
```

On Android, use [AppVerifier](https://github.com/soupslurpr/AppVerifier) with app ID `cc.skysparkle.alata`. The same fingerprint is published on the app's page at Alata.

</details>

## Contributing

Bug reports, feature ideas, translations and pull requests are welcome in the [issue tracker](https://github.com/kalarina-bit/alata-android/issues). Please read [CONTRIBUTING.md](CONTRIBUTING.md) first.

## Sponsor

<a href="https://skysparkle.cc"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/skysparkle-dark.svg"><img src="assets/skysparkle.svg" width="20" alt=""></picture></a> Sponsored by **[Skysparkle](https://skysparkle.cc)** — independent encrypted DNS from Lithuania and the project behind Alata. Help keep the servers running: [support Skysparkle](https://buy.stripe.com/00wcN48ak8ZHgdIghof7i00).

## Credits

Icons: [Phosphor Icons](https://phosphoricons.com) (MIT).

## License

[GPL-3.0-or-later](LICENSE). Commissioner font — SIL OFL 1.1 ([fonts-OFL.txt](fonts-OFL.txt)). Platform logos — [Simple Icons](https://simpleicons.org) (CC0).

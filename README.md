<p align="center">
  <img src="assets/icon-rounded.png" width="104" alt="Alata icon">
</p>

<h1 align="center">Alata</h1>

<p align="center">
  <b>Indie games from their creators — discover, install and follow on Android</b><br>
  <sub>The official app for <a href="https://alata.skysparkle.cc">alata.skysparkle.cc</a>: APKs straight from developers, devlogs, ratings and comments. No ads, no trackers.</sub>
</p>

<p align="center">
  <a href="https://github.com/kalarina-bit/alata-android/releases/latest"><img src="assets/badges/release.svg" alt="Latest release"></a>
  <img src="assets/badges/android.svg" alt="Android 8.0+">
  <a href="LICENSE"><img src="assets/badges/license.svg" alt="License: GPL-3.0"></a>
</p>

<p align="center">
  <a href="https://alata.skysparkle.cc/g/alata"><img src="assets/badge_alata.png" height="52" alt="Get it on Alata"></a>
  <a href="https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/kalarina-bit/alata-android"><img src="assets/badge_obtainium.png" height="52" alt="Get it on Obtainium"></a>
  <a href="https://github.com/kalarina-bit/alata-android/releases/latest"><img src="assets/badge_github.png" height="52" alt="Get it on GitHub"></a>
</p>

<p align="center">
  <img src="assets/screenshots/1-discover.png" width="160" alt="For you">
  <img src="assets/screenshots/2-install.png" width="160" alt="One tap install">
  <img src="assets/screenshots/3-search.png" width="160" alt="Explore games">
  <img src="assets/screenshots/4-manage.png" width="160" alt="Manage apps">
</p>

## Features

- **A wing of games** — the home screen opens with a wing whose feathers are game covers: tap one to open the game.
- **Light and dark theme** — follows the phone or set in *Settings → General*.
- **Store** — Games and Search tabs: editors' choice, recommendations, top charts, new and updated games, explore by genre.
- **Recommendations** — on by default, can be turned off. Long-press a card for *Not interested*.
- **Genres and tags** — one genre and up to ten tags per game.
- **Search and filters** — sort, platform, genre and tags; hide games with labels you don't want. 18+ stays hidden until you turn it on.
- **Auto-update** — over Wi-Fi or any network, or off; *Manage apps* shows available updates with *Update all*. Android 12+ updates apps installed by Alata without extra prompts.
- **Account menu** — manage apps, notifications, reviews, interests and settings.
- **One-tap install** — the file downloads with progress and the system installer opens by itself. Split packages (**APKS**, **XAPK**) are installed part by part: only the CPU architecture, screen density and languages your phone needs. The Library finds updates in one request.
- **Safe files** — the server checks every file on VirusTotal. When a developer publishes their signing key, the app shows whether the APK matches it.
- **Community** — sign in or create an account right in the app (the e-mail is confirmed with a code), then rate, review, like, comment and follow developers.
- **Reviews like a store** — rating histogram, written reviews, *helpful* votes and developer replies; *About this game* shows version, size and required Android.
- **Publication review** — new games go live only after players confirm a build works and a moderator approves it. The *Review* chip lists builds waiting for a check.
- **Testing and pre-registration** — join open or closed testing to install beta builds; pre-register for upcoming games and get an e-mail on release day.
- **Events** — posters with highlights for live events and updates. Paid placements are always marked *Sponsored*.
- **Creators** — devlogs, developer pages and direct support links: PayPal, Ko-fi, Patreon, Boosty and more.
- **Private** — no ads, no third-party analytics, no Google Play Services. You can use your own Alata server.
- **English and Russian**, picked from the device.

## How it works

The app talks to the Alata web API (`/api/v1`). Sign-in and sign-up are native screens; the app gets a key for reading and social actions, which you can revoke in your account settings. Games are downloaded with Android's DownloadManager and installed by the system installer — Alata never installs anything silently.

Links to `https://alata.skysparkle.cc/g/…` and `/u/…` open in the app.

## Verify the APK

Every official APK is signed with the same key:

```sh
apksigner verify --print-certs Alata-v<version>.apk
```

```
56:0A:D8:71:B7:9C:50:93:66:4F:FC:83:65:80:52:2C
38:F0:D1:D4:B0:63:80:1F:35:A5:50:10:1F:7C:19:81
```

On Android, use [AppVerifier](https://github.com/soupslurpr/AppVerifier) with app ID `cc.skysparkle.alata`. The same fingerprint is published on the app's page at Alata.

## Build

JDK 17+ and Android SDK 36:

```sh
./gradlew assembleRelease
```

To sign, put `keystore.properties` next to `settings.gradle.kts` (it is ignored by git):

```properties
storeFile=/path/to/release.jks
storePassword=…
keyAlias=…
keyPassword=…
```

<details>
<summary>Releasing</summary>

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

## Contributing

Bug reports, feature ideas, translations and pull requests are welcome in the [issue tracker](https://github.com/kalarina-bit/alata-android/issues). Please read [CONTRIBUTING.md](CONTRIBUTING.md) first.

## Sponsor

<a href="https://skysparkle.cc"><picture><source media="(prefers-color-scheme: dark)" srcset="assets/skysparkle-dark.svg"><img src="assets/skysparkle.svg" width="20" alt=""></picture></a> Sponsored by **[Skysparkle](https://skysparkle.cc)** — independent encrypted DNS from Lithuania and the project behind Alata. Help keep the servers running: [support Skysparkle](https://buy.stripe.com/00wcN48ak8ZHgdIghof7i00).

## Credits

Icons: [Phosphor Icons](https://phosphoricons.com) (MIT).

## License

[GPL-3.0-or-later](LICENSE). Commissioner font — SIL OFL 1.1 ([fonts-OFL.txt](fonts-OFL.txt)). Platform logos — [Simple Icons](https://simpleicons.org) (CC0).

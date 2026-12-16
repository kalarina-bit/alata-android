# Contributing to Nocturna

Thanks for wanting to help! This guide explains where to contribute, what fits the project and how to send changes.

## Where to contribute

Issues and pull requests go to the repository on [GitHub](https://github.com/kalarina-bit/nocturna-android).

## Ways to help

- **Report a bug** — use the *Bug report* template.
- **Suggest a feature** — use the *Feature request* template; check [Out of scope](#out-of-scope) first.
- **Fix a translation** — use the *Translation fix* template or send a pull request.
- **Write code** — see [Pull requests](#pull-requests).

Problems with a game itself (a broken build, wrong description, missing file) belong to its developer — use the links or comments on the game's page at Nocturna.

## Before you start

- **Small changes** (typos, obvious bugs, translation fixes): send a pull request directly.
- **Anything bigger** (new features, UI changes, new dependencies): open an issue first and wait for a go-ahead, so your work isn't wasted.

## Ground rules

- No ads, analytics, telemetry or trackers.
- The app only talks to the Nocturna server the user selected and to the download links of games the user chose.
- 18+ content stays hidden until the user turns it on and confirms their age.
- No Google Play Services, Firebase or other proprietary libraries — the app must stay buildable for F-Droid.
- New dependencies must be open source and justified in the pull request.
- Be respectful in issues and reviews.

## Out of scope

These will not be accepted:

- Installing or updating apps without the system installer's confirmation.
- Collecting or sharing data about what users browse or download.
- Features that require Google Play Services or a proprietary SDK.

## Translations

Nocturna is available in English and Russian. Fixes are welcome; for a new language, open a feature request first.

- App strings: `app/src/main/res/values-<lang>/strings.xml` (English is `values/`).
- Store listing: `fastlane/metadata/android/<locale>/`.

If your code adds new strings, add them to `values/strings.xml` and `values-ru/strings.xml` (a rough Russian translation is fine — mention it in the pull request).

## Pull requests

1. Fork the repository and create a branch from `main`.
2. Keep one topic per pull request.
3. Follow the existing Kotlin and Jetpack Compose style; keep comments short; don't reformat unrelated code.
4. Make sure `./gradlew assembleDebug testDebugUnitTest` passes, and test on a device or emulator.
5. Write short, plain commit messages in English (for example `Fix install button after download`).
6. Add screenshots for UI changes — `./gradlew testDebugUnitTest -Proborazzi.test.record=true` renders them without an emulator.

## Security

Please don't post details of security issues publicly. Open a short issue titled "Security contact" without any details, and the maintainer will reach out privately.

## License

By contributing, you agree that your contribution is licensed under the [GNU General Public License v3.0 or later](LICENSE), the same as the rest of the project.

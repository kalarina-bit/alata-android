# Alata SDK

Binds an Android game to the Alata store: the game starts only when it was installed through the Alata app.

- Gradle: `implementation("com.github.kalarina-bit.nocturna-android:sdk:v1.9.0")` with `maven("https://jitpack.io")`.
- No code needed — the check starts automatically. Manual mode: `cc.skysparkle.alata.auto = false` and `AlataLicense.enforce(activity, null)`.
- Debug builds always pass.

Full guide: https://nocturna.skysparkle.cc/developers/sdk

License: MIT (see LICENSE in this folder). The Alata app itself is GPL-3.0-or-later.

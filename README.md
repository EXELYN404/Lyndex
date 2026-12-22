# Lyndex

**Lyndex by Exelyn Research** is an independent, free and open-source client for
[Pixelfed](https://pixelfed.org/) and [Vernissage](https://joinvernissage.org/),
built with Compose Multiplatform for Android, iOS, desktop and the web.

Lyndex is a full rebrand and hard fork of the GPLv3-licensed Pixelix project. It
has its own application identity (`com.exelyn.lyndex`), launcher icon, splash
screen, colour system and About/Credits screen. All donation, tip-jar and
sponsorship features and links have been removed.

## Status

This repository is in active development. The core logic layer is being migrated
from Kotlin to **Lyn**, a small statically-checked language and compiler that
ships in this repository. The Compose UI remains the rendering layer. The preview
runs the compiled Lyn modules through a JavaScript bridge; the native Kotlin JNI
contract is in place for the next migration stage.

No production APK is built in this phase. UI validation happens through the web
preview.

## Screens

- Login / Register with one Lyndex account
- Home timeline feed
- Notifications
- Explore, search and trending
- Post detail and comments
- Upload media (post editor)
- Direct messages (inbox and chat)
- Settings and preferences
- Profile (own and other)
- About Lyndex

## Preview

The interactive UI preview mirrors the main screens with the new Lyndex theme:

```bash
python3 scripts/preview-server.py 12000
```

Then open `http://localhost:12000/`. The preview is a UI harness; it does not
build a production APK.

## Lyn core

The Lyn toolchain and the migrated core modules live under [`lyn/`](./lyn):

- `lyn/spec/LYN.md` - language specification
- `lyn/compiler/lync.py` - reference compiler (Lyn to JavaScript ES modules)
- `lyn/core/*.lyn` - models, ActivityPub/JSON parsing, API client, cache, DM
- `preview/lyn-dist/` - compiled output consumed by the UI bridge

Build the core and run its tests:

```bash
python3 lyn/compiler/lync.py build
node lyn/tests/run.mjs
```

## Building the apps

Requirements: JDK 21, Android SDK (compileSdk 37), and the Gradle wrapper.

```bash
./gradlew :androidApp:assembleDebug
```

Release signing reads `keystore.properties` (gitignored) or the
`KEYSTORE_PATH`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD` environment
variables. The default keystore file is `lyndex-release.jks`, which is gitignored.
Use `scripts/generate-keystore.sh` for a local development key and keep your real
production key offline.

## License

Lyndex is licensed under the **GNU General Public License v3.0 (GPL-3.0)**.

It is based on Pixelix, copyright (C) 2026 Daniel Hiebeler, Emanuel Hiebeler and
contributors. Those original copyright notices are preserved as required by the
GPL. See the [LICENSE](./LICENSE) file for details.

Lyndex modifications: copyright (C) 2026 Exelyn Research.

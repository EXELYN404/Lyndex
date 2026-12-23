<p align="center">
  <img src="assets/brand/lyndex-icon-512.png" width="112" alt="Lyndex app icon">
</p>

<h1 align="center">Lyndex</h1>

<p align="center">
  <strong>A quieter social space.</strong><br>
  Built by <a href="https://github.com/EXELYN404">Exelyn Research</a>.
</p>

<p align="center">
  <a href="#preview">Preview</a> ·
  <a href="#screens">Screens</a> ·
  <a href="#architecture">Architecture</a> ·
  <a href="#lyn-core">Lyn core</a> ·
  <a href="#build">Build</a> ·
  <a href="#license">License</a>
</p>

![Lyndex timeline](assets/screenshots/timeline.webp)

Lyndex is an independent, free and open-source photo community client for
Android, iOS, desktop and the web. It is built with Compose Multiplatform and a
new core written in **Lyn**, a small statically checked language that ships in
this repository.

The product is deliberately calm: one account, one timeline, no server picker,
no interruptions and no advertising surfaces. The visual system is
monochrome, the motion is restrained, and the content is the interface.

## Preview

The interactive UI harness mirrors every primary screen and runs on the compiled
Lyn core through a JavaScript bridge.

```bash
python3 scripts/preview-server.py 12000
```

Open <http://localhost:12000/>. The preview is for UI validation only; it does
not produce a production APK.

| Light and dark | Navigation | Composer |
| --- | --- | --- |
| The theme switch is live and persists locally. | Home, Explore, Create, Inbox, You. | Media picker, alt text, audience and draft state. |

## Screens

| | | |
| --- | --- | --- |
| ![Login](assets/screenshots/login.webp) | ![Timeline](assets/screenshots/timeline.webp) | ![Explore](assets/screenshots/explore.webp) |
| Login / Register | Timeline feed | Explore and search |
| ![Post](assets/screenshots/post.webp) | ![Upload](assets/screenshots/upload.webp) | ![Messages](assets/screenshots/messages.webp) |
| Post detail and comments | Upload media | Direct messages |
| ![Settings](assets/screenshots/settings.webp) | ![Profile](assets/screenshots/profile.webp) | ![About](assets/screenshots/about.webp) |
| Settings | Profile | About Lyndex |

## Identity

| Asset | Location |
| --- | --- |
| App icon (master) | `assets/brand/lyndex-icon.svg` |
| Transparent mark | `assets/brand/lyndex-mark.svg` |
| Wordmark | `assets/brand/lyndex-wordmark.svg` |
| Social card | `assets/social/lyndex-social.png` |
| Android adaptive icon | `sharedUI/src/androidMain/res/mipmap-anydpi-v26/` |
| Android splash mark | `sharedUI/src/androidMain/res/drawable/lyndex_splash_mark.xml` |
| iOS icon catalog | `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/` |

- Application ID and namespace: `com.exelyn.lyndex`
- Product name: `Lyndex`
- Publisher: `Exelyn Research`
- Palette: Obsidian, Graphite, Silver, Porcelain
- License: GNU GPL v3.0

## Architecture

```text
┌────────────────────────────────────────────────────────────┐
│ Compose Multiplatform UI                                   │
│ Android · iOS · Desktop · Web                              │
└───────────────────────────┬────────────────────────────────┘
                            │ bridge / FFI
┌───────────────────────────▼────────────────────────────────┐
│ Lyn core                                                   │
│ models · JSON · ActivityPub · API client · cache · DM      │
└───────────────────────────┬────────────────────────────────┘
                            │ HTTPS
┌───────────────────────────▼────────────────────────────────┐
│ Lyndex service and compatible social graph                 │
└────────────────────────────────────────────────────────────┘
```

The UI layer owns rendering, navigation and platform integration. The Lyn layer
owns deterministic logic: payload mapping, request construction, pagination,
cache policy and direct-message state. The Kotlin bridge exposes the same
contract to native targets, while the preview uses the compiled ES modules.

## Lyn core

The toolchain and migrated modules live under [`lyn/`](./lyn):

- `lyn/spec/LYN.md` — language specification
- `lyn/compiler/lync.py` — reference compiler (Lyn to JavaScript ES modules)
- `lyn/core/*.lyn` — models, ActivityPub/JSON parsing, API client, cache, DM
- `preview/lyn-dist/` — compiled output consumed by the preview bridge

```bash
python3 lyn/compiler/lync.py build
node lyn/tests/run.mjs
bash lyn/native/build.sh all
node lyn/tests/native-parity.mjs
# Android APK stage: ANDROID_NDK_HOME=... bash lyn/native/build-android.sh
```

The current core has **48 assertions** across five modules. The bridge exports
**32 functions** to the web UI. A native C backend now covers five deterministic
entry points through JNI — timeline mapping, cache keys, conversation titles,
mentions and hashtags — with **17 JS/native parity checks**. The shared
`LynCodec` uses the native core when it is present and falls back to equivalent
Kotlin on iOS and web.

## Build

Requirements: JDK 21, Android SDK with compileSdk 37, and the Gradle wrapper.

```bash
ANDROID_NDK_HOME=/path/to/ndk bash lyn/native/build-android.sh
./gradlew :androidApp:assembleDebug
```

Release builds need the native libraries first, then a signing key:

```bash
ANDROID_NDK_HOME=/path/to/ndk bash lyn/native/build-android.sh
./gradlew :androidApp:assembleRelease
```

Release builds read `keystore.properties` (gitignored) or these environment
variables:

```bash
KEYSTORE_PATH=lyndex-release.jks
KEYSTORE_PASSWORD=…
KEY_ALIAS=lyndex
KEY_PASSWORD=…
```

Generate a local development key with `scripts/generate-keystore.sh`. Keep the
real production key offline. CI builds and releases through GitHub Actions:

- `.github/workflows/ci.yml` — Lyn tests, Gradle checks, Android lint
- `.github/workflows/release.yml` — signed APK on a `v*` tag or manual dispatch

## Repository standards

- `CONTRIBUTING.md` — workflow, commit style and review expectations
- `CODE_OF_CONDUCT.md` — community expectations
- `SECURITY.md` — private vulnerability reporting
- `docs/architecture.md` — module boundaries and data flow
- `docs/brand.md` — logo, colour and motion rules
- `CHANGELOG.md` — release history

## License

Lyndex is distributed under the **GNU General Public License v3.0**. See
[`LICENSE`](./LICENSE) and [`NOTICE`](./NOTICE).

Copyright (C) 2026 Exelyn Research. Third-party components retain their own
licenses. Lyndex is derived from the GPLv3-licensed Pixelix project; the upstream
copyright and attribution notice is preserved in `NOTICE`. No payment or
promotional link is part of the product.

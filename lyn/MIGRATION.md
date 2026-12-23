# Core logic migration to Lyn

## Toolchain audit

The workspace has Python 3, Node.js, npm, git, curl, wget, a JVM and Gradle.
It has **no Android SDK and no pre-existing Lyn compiler**. No `lyn`, `lync`
or `lyn-lang` binary exists anywhere on the filesystem, and the repository does
not vendor one.

Because there was no compiler to target, this repository bootstraps one:
`lyn/compiler/lync.py`, plus a runtime in `lyn/runtime/lyn_rt.mjs` and a
specification in `lyn/spec/LYN.md`. This keeps the migration honest: the core is
authored in `.lyn`, checked, compiled and executed, rather than relabelled Kotlin.

## Migrated modules

| Module | Responsibility | Status |
| --- | --- | --- |
| `lyn/core/models.lyn` | API models and JSON mapping (accounts, media, posts, conversations, messages) | Migrated; timeline mapping in native bridge |
| `lyn/core/activitypub.lyn` | Mentions, hashtags, actor URLs, ActivityPub Note to Post mapping | Migrated; mentions/hashtags in native bridge |
| `lyn/core/api_client.lyn` | URL/header building, Link header parsing, status classification | Migrated |
| `lyn/core/cache.lyn` | Deterministic cache keys and LRU timeline cache | Migrated; cache key in native bridge |
| `lyn/core/direct_messages.lyn` | Conversation title/preview, sorting, folders, unread counts, merge | Migrated; title in native bridge |

## Still in Kotlin (next increments)

- Ktor engine and multipart upload transport
- Room database migrations and paging
- Push notification transport and UnifiedPush glue
- Platform file pickers and media processing
- Compose UI and navigation

These depend on platform APIs, so they stay behind Kotlin expect/actual
boundaries. The native backend now exists for the deterministic subset; the
remaining modules can move once their platform adapters are split out.

## Bridge

- Web: `preview/lyn-bridge.js` re-exports `preview/lyn-dist/index.mjs` and sets
  `window.LyndexCore`. The preview UI calls `postFromJson`, `timelinePageFromJson`,
  `filterFolder`, `sortConversations`, `conversationTitle`, `mergeMessage`,
  `buildTimelineRequest`, `classifyStatus` and `createTimelineCache`.
- Native: `lyn/native/lyndex_core.c` implements the deterministic contract in
  C, `lyndex_jni.c` exposes it to `com.exelyn.lyndex.lyn.LynCoreJni`, and
  `LynCoreNative`/`LynCoreAndroid` adapt the JNI strings to `LynCore`.
- The shared `LynCodec` chooses the native core when available and keeps an
  equivalent Kotlin fallback for iOS and web. `LyndexPostDto.toPost()` uses it
  to populate post hashtags and mentions.
- Build the JVM artifact with `lyn/native/build.sh all`; Gradle's
  `buildNativeLynCore` task also builds it before JVM tests.
- Build the Android `.so` files with `lyn/native/build-android.sh` after
  pointing `ANDROID_NDK_HOME` at an NDK. The generated `jniLibs/` directory is
  git-ignored and is packaged by the normal Android build.

## Verification

```bash
python3 lyn/compiler/lync.py check   # 5/5 modules pass
python3 lyn/compiler/lync.py build   # emits preview/lyn-dist
node lyn/tests/run.mjs               # 48 assertions pass
bash lyn/native/build.sh all         # CLI + liblyndex_core.so
node lyn/tests/native-parity.mjs     # 17 JS/native parity checks
./gradlew :sharedUI:jvmTest          # JNI contract tests
```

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
| `lyn/core/models.lyn` | API models and JSON mapping (accounts, media, posts, conversations, messages) | Migrated |
| `lyn/core/activitypub.lyn` | Mentions, hashtags, actor URLs, ActivityPub Note to Post mapping | Migrated |
| `lyn/core/api_client.lyn` | URL/header building, Link header parsing, status classification | Migrated |
| `lyn/core/cache.lyn` | Deterministic cache keys and LRU timeline cache | Migrated |
| `lyn/core/direct_messages.lyn` | Conversation title/preview, sorting, folders, unread counts, merge | Migrated |

## Still in Kotlin (next increments)

- Ktor engine and multipart upload transport
- Room database migrations and paging
- Push notification transport and UnifiedPush glue
- Platform file pickers and media processing
- Compose UI and navigation

These depend on platform APIs, so they stay behind Kotlin expect/actual
boundaries until the Lyn native backend exists.

## Bridge

- Web: `preview/lyn-bridge.js` re-exports `preview/lyn-dist/index.mjs` and sets
  `window.LyndexCore`. The preview UI calls `postFromJson`, `timelinePageFromJson`,
  `filterFolder`, `sortConversations`, `conversationTitle`, `mergeMessage`,
  `buildTimelineRequest`, `classifyStatus` and `createTimelineCache`.
- Native: `LynCoreJni.kt` declares the JNI contract for `liblyndex_core`. The
  interface in `LynCore.kt` is the shared shape both bridges implement. A native
  `liblyndex_core` binary is not built in this phase; the JNI object loads lazily
  so Android builds still start without it.

## Verification

```bash
python3 lyn/compiler/lync.py check   # 5/5 modules pass
python3 lyn/compiler/lync.py build   # emits preview/lyn-dist
node lyn/tests/run.mjs               # 48 assertions pass
```

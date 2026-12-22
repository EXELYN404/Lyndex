# Architecture

Lyndex is a Compose Multiplatform application with a small, portable core written
in Lyn. The split is intentional: rendering and platform integration stay in
Kotlin, while deterministic data logic can be tested and reused across targets.

## Modules

| Module | Responsibility |
| --- | --- |
| `androidApp` | Android application shell, manifest, signing and packaging. |
| `iosApp` | Xcode project, iOS app shell and notification extension. |
| `desktopApp` | JVM desktop entry point and native packaging. |
| `webApp` | Browser entry point and Wasm/JS build. |
| `sharedUI` | Compose screens, navigation, view models, theme and platform code. |
| `lyn` | Lyn compiler, specification, core modules and tests. |
| `preview` | Browser UI harness and compiled Lyn bridge. |
| `functions` | Same-origin request proxy for the web preview. |
| `supabase` | Lyndex service schema and migrations. |

## Data flow

```text
Screen ──> ViewModel ──> Service ──> API adapter ──> HTTPS
   ▲            │            │
   │            └── state ───┘
   └── Compose recomposition
```

The UI never parses raw payloads directly. Service classes normalise responses
into domain models and keep cache/session policy in one place. The Lyn core
mirrors the same mapping and request rules so the preview and native targets can
be verified against the same fixtures.

## Backend adapters

`BackendType` selects a capability set:

- `LYNDEX` — the first-party Lyndex service.
- `FEDERATION` — compatible social-graph servers.
- `ATELIER` — the richer gallery adapter.

All adapters share the same session, cache and error model. The UI reads
capabilities rather than branching on a server name.

## Preview

`preview/app.js` is a dependency-free browser harness. It imports compiled Lyn
modules from `preview/lyn-dist`, drives a small deterministic fixture set, and
renders the same screen inventory as the native app. It is the fastest way to
review spacing, typography, theme tokens and interaction states before an
emulator or device build.

## Build boundaries

- The Android application depends on `sharedUI`.
- `sharedUI` must not depend on `androidApp`, `iosApp` or `desktopApp`.
- `lyn` has no Kotlin or Compose dependency.
- Generated output under `build/` and `preview/lyn-dist/` is reproducible.

## Security boundaries

- Tokens live in platform storage, never in source or fixtures.
- The web proxy strips credentials and cookies before forwarding.
- Release signing material is read from environment variables or a gitignored
  `keystore.properties` file.
- The app does not ship analytics, advertising SDKs or payment SDKs.

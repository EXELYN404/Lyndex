# The Lyn language

Lyn is a small, statically-checked language for the Lyndex core logic layer.
It compiles to JavaScript ES modules and is consumed by the UI through a bridge.
The reference compiler is `lyn/compiler/lync.py` and has no third-party
dependencies.

## Goals

- Erase the accidental complexity of the UI framework from the domain layer.
- Keep the core pure, deterministic and testable without Android or Compose.
- Provide a stable, narrow bridge that native and web UIs can both call.

## File shape

```lyn
module lyndex.models

import { text, num, arr } from "lyn_rt"

type Account {
  id: string
  username: string
}

fn accountFromJson(raw: Json) -> Account {
  let source = raw ?? {}
  return {
    id: text(source.id),
    username: text(source.username)
  }
}
```

## Syntax

| Construct | Syntax | Notes |
| --- | --- | --- |
| Module | `module a.b` | Required, one per file |
| Import | `import { a, b } from "lyn_rt"` | `.lyn` imports become `.mjs` |
| Record type | `type Name { field: Type }` | Erased at compile time |
| Function | `fn name(a: Type) -> Type { ... }` | Exported automatically |
| Binding | `let x: Type = value` | Annotation is erased |
| Control flow | `if`, `while`, `for (const x of xs)` | JavaScript semantics |
| Literals | objects, arrays, strings, numbers, `??`, `?.` | JavaScript semantics |

Built-in types: `string`, `number`, `boolean`, `void`, `Json`, `any`, `Array<T>`.

## Compiler

```bash
python3 lyn/compiler/lync.py check   # static checks
python3 lyn/compiler/lync.py build   # emit preview/lyn-dist/*.mjs
```

The checker validates that every annotation references a declared record or a
built-in type, that braces are balanced, and that each module declares a name.
It is intentionally conservative: a passing check means the module is
well-formed, not that every runtime value is proven correct.

## Bridge

The compiled modules are re-exported from `preview/lyn-dist/index.mjs`. The web
UI imports them through `preview/lyn-bridge.js`, which also exposes
`window.LyndexCore` for non-module consumers.

For native builds, the deterministic subset is implemented by
`lyn/native/lyndex_core.c` and exposed through the JNI contract in
`sharedUI/src/*Main/kotlin/com/exelyn/lyndex/lyn/LynCoreJni.kt`. The library name
is `lyndex_core`. `lyn/tests/native-parity.mjs` checks the native output against
the compiled `.lyn` modules for timeline mapping, cache keys, conversation
titles, mentions and hashtags.

## Migration status

See [`../MIGRATION.md`](../MIGRATION.md).

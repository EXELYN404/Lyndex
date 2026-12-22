# Contributing to Lyndex

Thanks for taking the time to improve Lyndex. The project is maintained by
Exelyn Research and follows a small, review-first workflow.

## Before you start

- Search existing issues before opening a new one.
- For a large change, open an issue or discussion first so the design can be
  reviewed before implementation.
- Never commit signing material, API keys, `.env` files or local agent state.

## Local checks

```bash
python3 lyn/compiler/lync.py build
node lyn/tests/run.mjs
./gradlew :sharedUI:compileKotlinJvm
./gradlew :androidApp:assembleDebug
```

Run the checks that match the area you changed. UI changes should include a
preview screenshot in the pull request description.

## Code style

- Kotlin follows the official Kotlin style and the existing module layout.
- Lyn follows `lyn/spec/LYN.md`; keep core modules deterministic and free of UI
  or platform imports.
- Compose screens use the shared design tokens in `sharedUI` rather than
  hard-coded colours.
- Prefer small, focused changes. Do not mix refactors with behaviour changes.
- Comments should explain why a decision exists, not restate the code.

## Commit messages

Use a short imperative subject, then a body that explains the user-visible
change and any migration or compatibility impact.

```text
Add private account toggle to profile settings

The profile editor now exposes the private-account flag and persists it through
the session cache. Existing accounts keep their current visibility.
```

## Pull requests

- Keep one logical change per pull request.
- Link the issue or design note.
- Include test evidence and a screenshot for UI work.
- Update documentation when a public behaviour, build step or asset changes.
- Do not include generated build output or local editor files.

## Brand and legal

Lyndex is GPLv3 software. By contributing, you agree that your contribution is
licensed under the same terms. Preserve the notices in `LICENSE` and `NOTICE`.
Do not add payment or third-party promotional links to the product.

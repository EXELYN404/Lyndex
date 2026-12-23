# Changelog

All notable changes to Lyndex are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
semantic versioning once it reaches 1.0.

## [0.1.5] - 2026-12-22

### Added

- Instagram-style long-press sheet for direct messages: reactions, reply,
  copy, like and delete, with a quoted reply preview in the composer and bubble.
- Inline reply and like actions on Android DM notifications, plus a dedicated
  notification channel, unread counts and direct-message deep links.
- Story rail on the timeline with image/video stories, a full-screen viewer,
  24-hour expiry, viewer counts and owner deletion.
- Threaded comment replies with per-comment likes and reply targeting.
- Comment and comment-like activity in notifications, including Android widget
  and in-app notification copy.

### Changed

- Direct messages refresh every five seconds and keep delivery receipts in sync.
- Android notification permission state is surfaced in settings.

## [0.1.0] - 2026-12-18

### Added

- Monochrome design system with Obsidian, Graphite, Silver and Porcelain tokens.
- Full launcher icon set, adaptive icon, splash mark and iOS icon catalog.
- Lyndex core in Lyn: models, ActivityPub parsing, API client, cache and DMs.
- Interactive preview harness for login, timeline, explore, post, upload,
  messages, settings, profile and About.
- GitHub Actions for Lyn tests, Gradle checks, Android lint and signed releases.

### Changed

- Application identity is `com.exelyn.lyndex`; display name is `Lyndex`.
- About screen now presents Lyndex by Exelyn Research.
- Backend adapters use neutral internal names and the Lyndex API root.

### Removed

- All payment and promotional surfaces.
- Server picker and legacy platform-selection assets.
- Inherited release automation and vendor-specific packaging files.

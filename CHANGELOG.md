# Changelog

All notable changes to Lyndex are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
semantic versioning once it reaches 1.0.

## [Unreleased]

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

# Changelog

All notable changes to Lyndex are recorded here. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses
semantic versioning once it reaches 1.0.

## [0.1.16] - 2026-12-23

### Added

- Lyn Kata group rooms for 2–8 players. Everyone except the clue giver can
  guess, the first correct guess scores, and the clue giver rotates through the
  whole player list each round.

### Fixed

- The pre-room invite sheet no longer invents a second player called “Kamu” or
  labels the chat partner as the room creator. The creator is shown only after
  the room actually exists, and the roster uses real account names.

## [0.1.15] - 2026-12-23

### Added

- Server-backed realtime Lyn Kata rooms. A player creates a room from a chat,
  the other member sees a Lyn Kata banner in that chat, joins, readies up and
  plays the same five rounds with a shared timer and score. Secret words stay
  server-side until the round is revealed, and every clue, guess and turn is
  validated by Postgres RPCs.

## [0.1.14] - 2026-12-23

### Added

- Lyn Kata, a local in-chat word game. Open it from the gamepad button in a
  direct or group chat, join the room, ready up, then play five timed rounds.
  The clue giver alternates every round; the secret word and forbidden hints
  are validated before a clue can be sent.

## [0.1.13] - 2026-12-23

### Added

- @shiho997 now receives the same verified badge as @exelyn404.

## [0.1.12] - 2026-12-23

### Added

- Verified badge for the developer account @exelyn404: an Instagram-style blue
  check shown to everyone, next to the display name across the timeline, post
  detail, comments, profiles, chat headers and sender labels, notifications,
  inbox, member lists and Settings.

### Changed

- Chat photos now render as borderless rounded cards with a subtle shadow and a
  timestamp overlay, instead of a coloured message bubble. Tapping a photo opens
  a full-screen viewer with pinch zoom and double-tap reset.
- The compose field shows upload progress while a photo is being sent.
- Photo replies show a small thumbnail in the quote panel instead of a raw link.

### Fixed

- Reply metadata now carries the parent photo URL, and the client also reads the
  text-marker fallback, so quoted images stay images.

### Removed

- Voice notes, recording controls, microphone permission, platform recording
  APIs and voice-note mapping. Chats are text and photos only.
- All interface sounds and the uisfx asset pack. The app is silent.

## [0.1.11] - 2026-12-23

### Added

- Send photos in direct and group chats, with an image picker, upload, inline
  preview and a text-marker fallback for backends that have not applied the
  image-message migration yet.
- In-app update installer: Settings checks on tap, downloads the signed APK
  inside Lyndex, then opens the Android package installer to update over the
  current install. No browser or GitHub page is involved.

### Changed

- All interface sounds now use the MIT-licensed UI SFX "soft" pack (uisfx)
  instead of generated tones. Attribution is kept in `third_party/uisfx`.

### Removed

- The story feature, including the timeline rail, viewer, composer, service,
  models and backend mapping. Posts remain unchanged.

## [0.1.10] - 2026-12-23

### Fixed

- Reply context resolves against the timeline post as well as nested replies.

## [0.1.9] - 2026-12-23

### Fixed

- Story publishing no longer fails on the insert response; the created story is
  reloaded with its author before it is shown.
- Comment replies show `Replying to @username` inline, like a threaded reply.
- Voice notes are recorded as PCM WAV with a working send button; the X button
  now cancels a recording instead of sending it.
- Media uploads infer audio/image/video MIME types from the file extension when
  the picker returns no type, and the storage bucket accepts WAV voice notes.
- Profile photo and header crop now support pinch zoom, a zoom slider and 90°
  rotation in addition to dragging.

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

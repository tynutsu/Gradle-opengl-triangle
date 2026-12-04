# ADR 0005 — Asset database, importers and hot reload (Phase 11a, Issue 07)

Status: accepted (Phase 11a, Issue 07).

## Context

Chapter 13 of the plan splits Phase 11 in two: 11a (early) is the
asset database + texture/audio import + hot reload, and 11b (late)
is mesh/glTF import + prefabs. The split is a scheduling fact, not
two pipelines — one database, one id rule (§13.1a). The editor
(Phase 3) and audio (Phase 4) need assets before the renderer is
complete, so 11a ships now, before Phase 2.

## Decision

- **One id rule (§13.1a).** Asset ids are path-relative
  (`textures/brick.png`, `audio/sfx/door.ogg`); the prefixed forms
  (`primitive:*`, `material:white`, `audio:sfx/*`) are built-in ids
  only. `AssetId` enforces this and rejects absolute paths,
  backslashes and `..` segments.
- **The database is a cache.** `assets/.assetdb.json` is generated
  by scanning `assets/` and is git-ignored. Deleting it is safe:
  the engine rebuilds it on next start and logs the rebuild. A
  corrupt database file is rebuilt the same way, not a crash.
- **Single-writer + atomic rename** for the database file (§13.1a):
  write to a temp file in the same directory, rename over the
  target. A crash mid-write leaves the previous file intact.
  There is no merge — the game rebuilds at startup and the editor
  owns the file while it runs.
- **WatchService, not polling** (§13.4). The watcher is a JDK
  `WatchService` on `assets/`, recursive, with a 150 ms
  debounce **per (path, kind)**: an editor that saves by writing
  a temp file and renaming it produces a DELETE followed
  milliseconds later by a CREATE for the same path, and debouncing
  across kinds would swallow the CREATE and leave the asset
  deleted. A manual rescan (`AssetDatabase.rebuild()`) is the
  fallback when the watcher reports nothing. Determinism tests
  disable the watcher (the flag is in `config/engine.json`).
- **Jackson is reused** (ADR 0002): the database, scenes and
  config all use the one JSON library. No second parser.
- **OGG is validated by parsing the container, not decoded.**
  LWJGL's STB Vorbis bindings need the `lwjgl-stb` module, which
  is not a dependency yet (ADR 0010 lists it as arriving with the
  texture work). Rather than add a native dependency for metadata
  alone, the audio importer parses the OggS pages and the Vorbis
  identification header directly — channels, sample rate, granule
  duration — and does not check the page CRC (a stream whose CRC
  fails will fail at decode in Phase 4; import must not reject a
  file the decoder would accept). Full OGG PCM decode and
  streaming arrive with the audio system in Phase 4.
- **Texture downscale is recorded, not performed, at import.**
  A texture over 4096 px on a side is recorded with capped
  imported dimensions and a WARN; the actual resample happens at
  GPU upload in Phase 2, from the source file, so the source is
  never destroyed by an import.
- **Swap-then-delete is enforced at the data level now, and at
  the GPU level in Phase 2.** `HotReloadService` fully imports
  the new version before it replaces the old runtime form, and
  releases the old one only after the swap. There is no GPU
  texture to delete yet — the renderer still draws primitives —
  so "release" is currently dropping the reference; Phase 2 adds
  the GPU delete in the same place.

## What this phase honestly does not do

- **No Content Browser.** The acceptance criterion "20 mixed
  files appear in the Content Browser within 5 s" is verified
  against the database listing (the scan of 20 files, timed) —
  the browser itself is Issue 11 (Phase 3). The scan is the
  thing being timed; the browser is a view over the same list.
- **No GPU texture upload, no magenta placeholder, no audio
  playback.** A failed texture has no GPU form to replace yet,
  and a missing reference has no viewport to show a red badge in.
  What exists: the database records the failure, the missing
  reference is listed by `missingReferences()`, and hot reload
  keeps the previous version running. The placeholder and the
  badge arrive with the renderer (Phase 2) and the editor
  (Phase 3), consuming these APIs.
- **No mesh or font importer.** Mesh and font files are recorded
  in the database with type and hash, but their importers arrive
  with Issue 22 (mesh/glTF) and Phase 7 (fonts). Their records
  say so (`imported` is false) rather than pretending.
- **No texture compression.** Compression is owned by Chapter 13
  §13.6 but applied at packaging (Issue 35, Phase 14) — this
  phase records the source and the imported dimensions; it does
  not write compressed forms.

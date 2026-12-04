# Asset pipeline

Chapter 13 of the plan, as built in Phase 11a (Issue 07). The
decisions are in ADR 0005; this file is how it works in the code.

## Asset ids

One rule (Chapter 13 §13.1a): an asset id is the path of the file
relative to `assets/`, with forward slashes — `textures/brick.png`,
`audio/sfx/door.ogg`, `scenes/level.scene.json`. The prefixed
forms (`primitive:triangle`, `material:white`, `audio:sfx/click`)
are built-in ids only; a file asset never uses one. `AssetId`
enforces the rule and rejects absolute paths, backslashes and
`..` segments.

## The database: `assets/.assetdb.json`

A generated cache, not a source of truth. Every asset has an id,
a type (texture, audio, mesh, material, scene, script, font,
other), a source path, a SHA-256 hash of the source, a size, a
last-modified time, and a dependency list (a scene's meshes and
materials; a material's maps). The database is a single file,
written atomically (temp file + rename), deterministically sorted
by id, so a save with no changes produces no diff.

- **Deleting it is safe.** The engine rebuilds it by scanning
  `assets/` on next start and logs the rebuild. A corrupt file is
  rebuilt the same way.
- **It is git-ignored** (Chapter 13 §13.8), along with
  `assets/.thumbnails/`. Thumbnails and hidden files are ignored
  by the scan — a thumbnail write must never trigger a re-import
  loop.
- **A failed import is recorded, not hidden.** A corrupt texture
  or audio file gets a record with `valid: false` and an `error`
  naming the file and the reason.

## Importers

One per type, each with validation (Chapter 13 §13.3). Only
texture and audio importers exist in this phase.

**Texture (PNG, JPG).** Zero-size is a named error. Over 4096 px
on any side is downscaled with a WARN — the imported dimensions
are capped, and the resample happens at GPU upload in Phase 2.
Non-power-of-two sizes are allowed. JPG is accepted, with a note
that PNG is preferred for albedo.

**Audio (WAV, OGG).** Unknown format is a named error. Zero
duration is a named error. A stereo clip used as a positional
source is downmixed to mono with a WARN (OpenAL positional audio
requires mono). OGG is validated by parsing the Ogg container and
the Vorbis header (channels, sample rate, granule duration); full
decode arrives with the audio system in Phase 4.

**Everything else** is recorded with type and hash. Mesh and font
importers arrive with Issue 22 and Phase 7; scene, material and
script files need no importer — the file is the runtime form —
but they are typed so the database can list their dependencies.

## Hot reload

`HotReloadService` owns the database and a `WatchService` on
`assets/`. On a change it re-imports the file, updates the
database, and notifies listeners. The new version is fully
imported before it replaces the old one (swap-then-delete); if
re-import fails, the old version keeps running and the error is
reported with the file and the reason. Deleting a file removes
its record. Hot reload is controlled by the single flag
`engine.hotReload` in `config/engine.json` — on in development,
off in a shipped build. Determinism tests disable the watcher.

## Rename / move, with undo

Renaming through the database (`AssetDatabase.rename`) moves the
file on disk, rewrites every reference to it in scene and
material files, and updates the database — in one transaction.
If any step fails, every file already written is restored and the
database is untouched. The new id must keep the same file
extension. `undo()` reverses the last rename. A rename done in
the file manager instead breaks references; the database reports
them through `missingReferences()` — a red badge in the editor
and the magenta placeholder (or silence for audio) at runtime,
never a crash.

## What is not here yet

No Content Browser (Issue 11, Phase 3) — the "20 files in 5 s"
acceptance is verified against the database listing. No GPU
texture upload or magenta placeholder (Phase 2). No mesh/glTF
import or prefabs (Issue 22). No texture compression (Issue 35,
at packaging). No audio playback (Phase 4).

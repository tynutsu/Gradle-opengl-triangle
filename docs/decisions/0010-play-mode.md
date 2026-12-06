# ADR 0010 — Editor Phase 3c: play mode, snapshot restore, tooltips

Status: accepted (Issue 13, GitHub #18). Implemented on branch
`feature/issue-13-play-mode` from `main` 6910976.

## Context

Issue 13 finishes Phase 3: Play/Pause/Stop in the editor
viewport (Chapter 04 §4.7), with the 'byte-identical' claim
scoped to the scene file, and the Phase 3 Play scope documented
in the editor help/tooltips. It builds on the Issue 11 shell
and the Issue 12 undo/autosave work. There is no physics,
audio, scripting or input system on main yet — those arrive in
later issues — so Play can only run the game systems that
exist.

## Decision

- **Play is an in-memory snapshot, never a file write.**
  `editor.PlayMode` snapshots the scene's canonical JSON
  (`SceneSerializer.toJson`) at Play, and Stop parses it back
  (`fromJson`) — a restore can only produce a scene the loader
  accepts. The snapshot is text, so a corrupt snapshot is a
  loud failure, never a half-restored scene. A second Play is
  a no-op: overwriting the snapshot mid-play would lose the
  restore point.
- **Stop restores into the live scene object.** `Scene.copyFrom`
  replaces the live scene's contents (entities with their ids,
  components, unknown components, editor block, fog, id
  assignment) with the restored scene's. The selection and undo
  stack hold the live scene object, so they keep working after
  a Stop — swapping in a new scene object would have left the
  undo commands pointing at a discarded scene. The per-drag
  edit state (scrub starts, text edits, gizmo drag, pick) is
  cleared on Stop: it holds pre-Play component objects. The
  dirty flag is untouched by Play/Stop: Play does not dirty
  the scene, and Stop restores the pre-Play content.
- **Play is a preview: the game camera is fixed, there is no
  walking.** The viewport renders through
  `PlayMode.gameCamera`: the scene's main camera (or first
  camera, or the documented default) via `CameraSystem.resolve`
  — except that a scene with no camera at all renders from its
  `PlayerStart` marker when it has one, so the Chapter 04 §4.8
  worked example previews the room from the spawn point. The
  marker is a named Empty: its world position is the camera
  position and its world −Z is the view direction. An authored
  camera always wins over the marker. Walking arrives with
  input in Chapter 06 (Issue 15); Play enables no input,
  physics, audio or scripting because none of those systems
  exist yet — Play runs the transform system through the PBR
  renderer, the same scheduler the shipped game runs, and
  nothing else. The overlay says so while playing
  ("Playing - preview, fixed camera - Shift-F5 stops").
- **While playing, editing input is gated, not faked.**
  `EditorApp.handleInput` returns after Play/Pause/Stop while
  playing or paused: no picking, gizmo, outliner, browser drop,
  shortcut or save reaches the scene. The Outliner and Details
  show a "Playing - Stop to edit" banner; the toolbar shows
  only Play/Pause/Stop; the gizmo is not drawn. Saving is
  impossible while playing (no Save button, Ctrl-S gated), so
  a play session can never write a half-played scene to disk.
  Pause freezes `dt` at zero but keeps rendering, so a frozen
  frame can be inspected.
- **Tooltips are a ui-minimal feature, not editor text.**
  `UiContext.tooltip(text, rect)` records the text of the
  widget under the mouse for the frame; the editor draws it in
  a chip at the bottom of the viewport. It records nothing
  into the draw list, so a tooltip never changes the layout it
  describes. Every toolbar button has one (Save, Add Cube /
  Sphere / Light / Empty, view toggle, Undo, Redo, gizmo
  modes, snap, Play/Pause/Stop), and the Play tooltip states
  the scope: "preview the game from the player start. Fixed
  camera, no walking yet." ASCII only, like all UI text: the
  SDF atlas has no em-dash or ellipsis.
- **Keys:** F5 Play, Shift-F5 Stop, toolbar Pause (no key —
  the plan names none). F5 is now in `GlfwInputPoller`'s key
  map. A Play cannot start while the save prompt is open:
  the prompt owns the frame.

## Evidence

- `PlayModeTest` (unit): Stop restores the scene JSON
  byte-identically after a mid-play move and entity add;
  double Play keeps the first snapshot; pause freezes dt;
  empty-scene Play/Stop; the snapshot is in-memory only (the
  scene file on disk is untouched); the game camera comes from
  the main camera, from PlayerStart with no camera, and from
  the default with neither.
- `EditorInteractionTest`: F5 starts Play and Shift-F5 stops
  byte-identically through real frames; double F5; empty-scene
  Play; Delete and Ctrl-S ignored while playing; the toolbar
  Play/Pause/Stop buttons through real clicks.
- `EditorVisualTest`: a play-mode golden
  (`golden-editor-play-16x9.png`) — Pause/Stop in the toolbar,
  the banners, the overlay's Play line, the scene through the
  game camera. The first play golden caught the gizmo drawing
  over the game view; it is not drawn while playing now. The
  editing golden was regenerated for the Play button and read
  before committing.
- Full suite: 363 tests, 0 failures, 1 skipped (was 342 on
  main), plus a fresh-clone check.

## What is not done (honest)

- The Chapter 04 §4.8 worked example — a first-time user
  building a lit room (floor, walls, light, PlayerStart) and
  saving it in under 10 minutes using only tooltips — is a
  manual acceptance test for Tinu. The tooltips it needs
  exist; the timed run itself has not been done.
- No physics, audio, scripting or player input exists yet,
  so Play previews the scene but nothing in it moves, sounds
  or runs. That is the plan's Phase 3 scope, not a gap in
  this issue — Issues 14 (audio), 15 (input) and the physics
  work fill it in.
- Carried from ADR 0008/0009, unchanged: the scene renders
  fullscreen with panels over it; HiDPI cursor scaling;
  orthographic zoom is a deliberate no-op; rendering is
  non-deterministic across runs (the visual tests pass within
  tolerance).

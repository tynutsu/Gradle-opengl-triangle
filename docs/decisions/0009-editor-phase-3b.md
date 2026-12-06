# ADR 0009 — Editor Phase 3b: details, content browser, gizmos, undo, autosave

Status: accepted (Issue 12, GitHub #17). Implemented on branch
`feature/issue-12-editor-3b` from `main` c7636b4.

## Context

Issue 12 builds on the Issue 11 editor shell: the details panel
becomes editable, the content browser becomes a grid with
Reimport and drag-to-viewport, gizmos move/rotate/scale the
selection, and every mutation goes through an undo stack, with a
dirty flag, a save prompt and a 5-minute autosave. The plan is
Chapter 04 §§4.3–4.5 and the Issue 12 section of
`docs/ACTION_PLAN.md`.

## Decision

- **Every mutation is a command; one drag is one undo entry.**
  `editor.EditorCommand` (`execute`/`undo`/`redo`/`label`) and
  `editor.UndoStack` (100 deep, redo cleared by a new command)
  cover all of it: property edits, create/delete, reparent,
  add/remove component, multi-entity moves, gizmo drags. A scrub
  (drag) applies live and commits on release via
  `UndoStack.pushApplied` — a typed value commits on Enter via
  `execute`. The release frame's value already equals the live
  scene value, so the commit must be driven by the field's
  `committed` flag, not by "the value changed", or the drag
  leaves no undo entry. Undo/redo labels are shown in the
  viewport overlay and the status bar.
- **The details panel edits through commands only.** One
  collapsible section per component (Transform first, then Name,
  then the rest alphabetically). Vec3 is three drag-to-scrub
  number fields; colour is a swatch plus three linear fields
  plus a hex field; asset ids are a text field plus a Pick
  button; enums are dropdowns; booleans are checkboxes. Field
  commits clamp exactly like their live apply (a `Light` or
  `TextRenderer` constructor throws on an invalid value, so a
  commit that re-created it unclamped would throw). A rename to
  a taken name is refused; a zero scale is clamped to 0.0001
  with a warning (Chapter 02 rule). Multi-select shows the
  fields the selection shares ("—" where they differ) and moves
  every selected entity by the same delta.
- **Gizmos are world-space, axis-constrained, with Ctrl snap.**
  W/E/R switch translate/rotate/scale; the hovered axis
  highlights; a drag moves along that axis only (the centre
  square is a free move in the camera plane). Snap is 0.5 m /
  15° while Ctrl is held, with a toolbar cycler (0.1/0.25/0.5/1.0
  m) for the step. Axis colours are X red, Y green (up), Z blue.
  A gizmo drag applies world-space deltas to local transforms:
  exact for root entities and children of unrotated parents, and
  only approximate for a child of a rotated or scaled parent —
  the Details panel's Position fields are the exact route there.
  Escape cancels a drag with no undo entry; a drag that moved
  nothing leaves no entry.
- **Autosave is clock-driven and recoverable.** `editor.AutosaveManager`
  writes `.autosave/<name>.scene.json` the first time a dirty
  scene is seen, then at most once per interval (5 minutes by
  default, `editorAutosaveMinutes` in `config/engine.json`; 0
  disables it). Closing with unsaved changes — or opening
  another scene — shows a Save / Don't Save / Cancel prompt;
  answering Save writes the scene and discards the autosave.
  On startup, a newer autosave offers a "Restore autosave"
  button in the toolbar.
- **Thumbnails live in `assets/.thumbnails/` and never re-import.**
  `editor.ThumbnailCache` writes 128×128 PNGs (textures
  downscaled, other types a coloured placeholder) on sight.
  `AssetWatcher.isIgnored` ignores `.thumbnails/` and
  `AssetDatabase.rebuild` skips it, so a thumbnail write
  produces no watcher event — verified by an integration test
  with a positive control (a real asset change is reported).
- **ui-minimal text-field focus is per-field, not last-built.**
  The old `UiContext.textField` set `focusedTextField` to
  `hovered ? id : null` on every click, so every text field
  built after the clicked one stole the focus back — only the
  last field built in a frame (the browser search) could ever
  be focused, and the outliner search and all details text
  fields were unfocusable. Now a click focuses a field only
  when it lands in that field, and unfocuses it only when it
  was the focused one. (The number field's click-away commit
  was already correct and is unchanged.)

## Known limitations (carried, not fixed here)

- An expanded component section can overflow the 220 px details
  panel: the MeshRenderer material row renders below the panel's
  bottom edge (ui-minimal has no scrolling; the button still
  works, it just draws over the browser). A scrollable panel — or
  the Remove button moving onto the section header row — is a
  follow-up, not this issue.
- Gizmo drags on a child of a rotated/scaled parent are
  approximate (see above); the Details panel is exact.
- From ADR 0008, unchanged: the scene renders fullscreen with
  the panels over it (a viewport-sized render target is still a
  follow-up), HiDPI cursor scaling, ortho zoom a deliberate
  no-op, and rendering is non-deterministic across runs (the
  same drift appears on pure main, so the visual golden is a
  shape check, not a pixel proof).

## Verification

- Baseline on `main` (c7636b4): 275 tests, 0 failures, 1 skipped.
- After: 342 tests, 0 failures, 1 skipped (67 new: unit
  `UndoStackTest`, `EditorCommandsTest`, `GizmoTest`,
  `AutosaveManagerTest`, `ThumbnailCacheTest`,
  `ContentBrowserModelTest`; integration `DetailsPanelTest`,
  `EditorInteractionTest`, `ThumbnailWatcherTest`).
- `./gradlew test --tests '*Editor*'` passes; edit a transform,
  undo, redo returns the values exactly; a thumbnail write
  triggers no re-import.
- The editor golden (`golden-editor-16x9.png`) was regenerated
  and read: toolbar Undo/Redo and gizmo buttons, overlay undo
  labels, gizmo axes, details fields, browser cards. The
  `testVisual -DupdateGolden=true` run also rewrote the
  reference-pbr and SDF goldens (rendering drift, ADR 0008);
  those were restored, not committed.

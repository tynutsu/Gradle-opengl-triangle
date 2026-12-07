# Editor (Phase 3c, Issue 13)

Launch it with `./gradlew run --args="--editor"` (or `--editor
<scene>` for a scene other than the default triangle). It is the
same application as the game — same renderer, same scene — in
editor mode. See Chapter 04 of `ENGINE_PLAN.md` for the full
design; this file is the short version for the code as it stands.

## Layout

Five regions, fixed, with resizable splitters (Chapter 04
§4.2a). The toolbar is on top, the content browser at the
bottom, the outliner top-right, the details panel bottom-right,
the viewport in the centre. Drag a splitter bar to resize; sizes
clamp so a region cannot collapse.

## What works in Phase 3a

- **ui-minimal** (`ui.minimal`): button, slider, label, panel,
  text field. Immediate-mode, same call convention Chapter 08
  will use. Pure logic — the widgets record a draw list and
  `renderEngine.UiRenderer` draws it (quads + the SDF font
  atlas). No theming, no focus model beyond text fields.
- **Viewport**: the scene renders through the editor camera,
  with the viewport's aspect ratio. The scene is rendered
  fullscreen and the panels cover the rest, so the visible image
  is a crop, never a stretch (ADR 0008 — rendering into a
  viewport-sized target is a follow-up).
- **Editor camera**: orbit with middle-drag (or Alt +
  left-drag), pan with Shift + middle-drag (or right-drag), zoom
  with the wheel toward the cursor point. WASD + QE flies while
  the right mouse button is held. F focuses the selection, Home
  resets, `[` / `]` change the speed (0.1×–10×, slider in the
  toolbar too). The camera state is saved per scene in the
  `"editor"` sidecar of the scene file, on Save; the game loader
  ignores it.
- **Picking and selection**: click an entity to select it,
  Shift-click to add to the selection, click empty space to
  deselect, Ctrl-A to select all, Delete to delete the selection.
- **Outliner**: entities alphabetical, children under parents,
  with a search box (case-insensitive substring, ancestors kept
  for context), visibility eye (mesh entities), type icon and a
  warning dot for a missing mesh or a dangling parent. Drag an
  entity onto another row to reparent it; a reparent that would
  create a cycle is refused with a status message. Dragging a
  row out of the outliner reparents to the root.
- **Toolbar**: Save (Ctrl-S too — writes the scene and the
  editor sidecar), Add Cube / Sphere / Light / Empty (placed at
  the camera target), perspective/orthographic toggle, camera
  speed slider. Play, Pause and Stop are in the toolbar too
  (F5 / Shift-F5) — see "Play mode" below.
- **Details panel**: editable (ADR 0009). One collapsible
  section per component (Transform first, then Name, then the
  rest alphabetically). Vec3 is three drag-to-scrub number
  fields; colour is a swatch plus three linear fields plus a
  hex field; asset ids are a text field plus a Pick button
  (click it, then click a card in the content browser);
  enums are dropdowns; booleans are checkboxes. Rename to a
  taken name is refused; a zero scale is clamped to 0.0001
  with a warning. Multi-select shows the Transform fields
  the selection shares ("—" where they differ) and moves
  every selected entity by the same delta. Add Component
  adds a component (with defaults); Remove asks to confirm.
- **Content browser**: a grid with folders, breadcrumb,
  search, type and usage count per card, thumbnails in
  `assets/.thumbnails/` (128×128, textures downscaled,
  other types a coloured placeholder), Reimport for the
  selected asset, double-click a scene to open it. Drag a
  mesh or texture card onto the viewport to place it (a
  texture places a sprite); drag a material onto the
  viewport to apply it to the selected mesh; dragging onto
  empty space places nothing. A thumbnail write never
  triggers a re-import.
- **Gizmos**: W/E/R switch move/rotate/scale; drag an axis
  to move along it only (the centre square is a free move
  in the camera plane). Hold Ctrl while dragging to snap
  (0.5 m / 15°; the toolbar cycler changes the step).
  X is red, Y green (up), Z blue. Escape cancels a drag.
  A gizmo drag on a child of a rotated or scaled parent is
  approximate — the Details panel's Position fields are
  the exact route (ADR 0009).
- **Undo, dirty flag, save prompt, autosave**: every
  mutation is a command on a 100-deep undo stack
  (Ctrl-Z / Ctrl-Y / Ctrl-Shift-Z, toolbar Undo/Redo
  buttons, labels in the viewport overlay). One drag is
  one undo entry. The toolbar title shows `*` while the
  scene is dirty. Closing with unsaved changes — or
  opening another scene — asks Save / Don't Save /
  Cancel. A dirty scene is autosaved to
  `.autosave/<name>.scene.json` at most once every 5
  minutes (`editorAutosaveMinutes` in
  `config/engine.json`; 0 disables it); on startup a
  newer autosave offers a "Restore autosave" button.

## Play mode (Phase 3c, Issue 13)

Play (F5 or the toolbar Play button) previews the game in the
viewport: the scene is snapshotted in memory, the viewport
switches to the game camera, and the game loop runs — the same
scheduler the shipped game runs. Pause freezes the frame (dt
is zero, rendering continues); Stop (Shift-F5 or the toolbar
Stop button) restores the scene exactly as before Play — the
scene file is byte-identical, and the undo history survives.

**Play walks now (Issue 15).** The game camera is driven by
the player controller: WASD (or the left stick) walks at
4 m/s, Shift sprints at 7 m/s, Space jumps, the mouse (or
right stick) looks, Esc pauses. The controller attaches to
the scene's main camera (or first camera, or the
`PlayerStart` marker); a scene it cannot attach to falls
back to the fixed game camera above. There is still no
physics or scripting system, so Play walks on a flat floor
at eye height and nothing in the scene moves or runs; the
overlay says so while playing. The interact prompt under
the overlay follows the current binding — remap Interact
and the prompt changes with it.

While playing, the Outliner and Details show a "Playing -
Stop to edit" banner, the toolbar shows only Play/Pause/Stop,
and no editing input, gizmo or save reaches the scene — a play
session can never write a half-played scene to disk. A second
Play is a no-op; Play with an empty scene, or Play twice, never
crashes.

**Tooltips.** Every toolbar button has a tooltip: hover it and
the text appears in a chip at the bottom of the viewport. The
Play tooltip states the scope ("play the game from the player
start. WASD to walk, mouse to look, Esc pauses."). The worked
example in Chapter 04 §4.8 — build a lit room (floor, walls,
light, PlayerStart) and save it in under 10 minutes using only
tooltips — is a manual test; the tooltips it needs are here,
the timed run is still to be done (ADR 0010).

## What deliberately does not work yet

- Physics, audio triggers beyond footsteps, scripting.
- Full Chapter 08 screens/HUD (Issue 17).
- Orthographic zoom: the wheel is a no-op in the orthographic
  view (ADR 0008).
- High-DPI: the layout uses framebuffer pixels while GLFW
  reports the cursor in screen pixels; the two agree at scale 1
  and diverge otherwise (ADR 0008).
- An expanded component section can overflow the 220 px
  details panel — the MeshRenderer material row renders below
  the panel's bottom edge (ui-minimal has no scrolling; the
  button still works). See ADR 0009.
- A gizmo drag on a child of a rotated or scaled parent is
  approximate; use the Details panel's Position fields for
  the exact value (ADR 0009).

## Tests

- Unit: `UiContextTest`, `EditorLayoutTest`,
  `EditorCameraTest`, `EditorSelectionTest`,
  `OutlinerModelTest`, `EditorPickerTest`, `EditorSidecarTest`,
  `UndoStackTest`, `EditorCommandsTest`, `GizmoTest`,
  `AutosaveManagerTest`, `ThumbnailCacheTest`,
  `ContentBrowserModelTest`.
- Integration: `UiRendererIntegrationTest`, `DetailsPanelTest`
  (scrub, rename, typed value, multi-select, through real
  frames), `EditorInteractionTest` (delete and undo-delete,
  outliner reparent, gizmo drag, save prompt, content
  browser), `ThumbnailWatcherTest` (a thumbnail write
  triggers no re-import; a real asset change is reported).
- Visual: `EditorVisualTest` — one editor frame against
  `golden-editor-16x9.png`, plus point checks for the toolbar,
  outliner and viewport. Regenerate with
  `./gradlew testVisual -DupdateGolden=true` and review the image
  before committing it. The test sets `state.database` so the
  golden shows the real browser.
- Visual: `EditorVisualTest` — one editor frame against
  `golden-editor-16x9.png`, plus point checks for the toolbar,
  outliner and viewport. Regenerate with
  `./gradlew testVisual -DupdateGolden=true` and review the image
  before committing it.
- Smoke: `EditorAppTest` — `--editor` starts, draws, exits cleanly.

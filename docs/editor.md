# Editor (Phase 3a, Issue 11)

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
  speed slider. Play is shown disabled — it arrives in Issue 13.
- **Details panel**: read-only in Phase 3a — the selected
  entity's name and component list. Editing is Issue 12.
- **Content browser**: read-only in Phase 3a — the asset list.
  The grid and drag-to-viewport are Issue 12.

## What deliberately does not work yet

- Details editing, content-browser grid, gizmos, undo, autosave
  and the save prompt (Issue 12).
- Play mode (Issue 13).
- Full Chapter 08 screens/HUD (Issue 17).
- Orthographic zoom: the wheel is a no-op in the orthographic
  view (ADR 0008).
- High-DPI: the layout uses framebuffer pixels while GLFW
  reports the cursor in screen pixels; the two agree at scale 1
  and diverge otherwise (ADR 0008).

## Tests

- Unit: `UiContextTest`, `EditorLayoutTest`,
  `EditorCameraTest`, `EditorSelectionTest`,
  `OutlinerModelTest`, `EditorPickerTest`, `EditorSidecarTest`.
- Integration: `UiRendererIntegrationTest`.
- Visual: `EditorVisualTest` — one editor frame against
  `golden-editor-16x9.png`, plus point checks for the toolbar,
  outliner and viewport. Regenerate with
  `./gradlew testVisual -DupdateGolden=true` and review the image
  before committing it.
- Smoke: `EditorAppTest` — `--editor` starts, draws, exits cleanly.

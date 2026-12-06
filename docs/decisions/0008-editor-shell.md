# ADR 0008 — Editor shell: ui-minimal, layout, editor camera, picking, outliner

Status: accepted (Issue 11, GitHub #16). Implemented on branch
`feature/issue-11-editor-shell` from `main` 50e8fc9.

## Context

Issue 11 is the first editor: a five-region shell in the same
application (`--editor`), built on a minimal UI toolkit that ships
as part of the issue, with an orbit camera, picking, multi-select
and an outliner with search and reparent. The full Chapter 08
system stays in Issue 17; details panel, content browser,
gizmos and undo are Issue 12; play mode is Issue 13.

## Decision

- **ui-minimal is pure logic; rendering lives in `renderEngine`.**
  Package `ui.minimal` (`UiContext`, `UiInput`, `UiRect`,
  `UiDrawList`) never touches the GPU: widgets record rects and
  text into a draw list, and `renderEngine.UiRenderer` turns
  those into quads plus SDF text. That is the split Chapter 04
  §4.2 describes ("rendering is batched quads + the Chapter 03
  SDF font atlas"), and it keeps every widget unit-testable with
  scripted input. `renderEngine` now depends on `ui.minimal`
  (see `docs/architecture.md`); `ui.minimal` depends on nothing.
  The full Chapter 08 system replaces ui-minimal in Phase 7 with
  the same call convention, so the replacement is a swap, not a
  rewrite of every call site.
- **The editor reads GLFW input directly, in one place.**
  `RenderBackend.Context` gained a default `windowHandle()`
  method (returning -1 when the backend has no native window, as
  on GLES), overridden by `DesktopGlBackend`'s context.
  `editor.GlfwInputPoller` is the only class that calls GLFW
  input functions; everything else in the editor works on plain
  `InputSnapshot` records. This is the Phase 3 stand-in Chapter
  04 §4.3 blesses ("the fly camera reads GLFW input directly;
  action maps arrive in Phase 5").
- **The renderer takes a caller-supplied camera.**
  `PbrRenderer.render(scene, context, resolvedCamera, aspect)`
  renders through the editor's camera; the existing
  `render(scene, context)` delegates to it with the scene's own
  camera. No renderer internals changed — the editor camera is
  just a different `ResolvedCamera`.
- **The scene renders fullscreen; the panels cover the rest.**
  The post-processing pass resets the viewport to the full
  window (`bindDefaultFramebuffer`), so rendering the scene into
  a viewport-sized region would need a render-to-texture path.
  Instead the editor renders the scene fullscreen with the
  *viewport's* aspect ratio and draws the opaque panels over
  the parts outside the viewport. The visible image is a crop,
  never a stretch. Rendering into a viewport-sized target is a
  follow-up, not part of Issue 11.
- **The editor camera state lives in the scene file's sidecar.**
  `EditorCamera.toJson/fromJson` read and write
  `"editor": {"camera": {...}}`; the serializer already
  preserved that block verbatim (Chapter 02), and the game
  loader ignores it. The stored position is derived, not
  trusted: on load only target/yaw/pitch/distance/speed are
  read, so a hand-edited sidecar cannot put the camera in an
  inconsistent state. The camera is written on Save only —
  there is no autosave or close prompt yet; those are Issue 12.
- **Picking is ray vs world bounds, no matrix inverse.**
  `EditorPicker` builds the ray from the camera basis (no
  view-projection inverse — `Mat4` has none) and tests the
  eight world-space corners of each mesh's bounds. Entities
  without a mesh are not pickable by ray; select them in the
  outliner. An unknown mesh id tests against the magenta cube's
  bounds, the same fallback the renderer draws.
- **The scheduler runs before input, every frame.** Picking
  and focus read the cached world matrices, which only the
  scheduler recomputes — a fresh `Transform` starts with an
  identity world matrix, so handling input first would pick
  against last frame's (or, on frame one, identity) matrices.
  The editor loop is scheduler → input → UI → render.
- **Nothing clips the draw list, so panels must not overdraw.**
  `UiRenderer` has no scissor: anything a panel draws outside
  its own rect lands on the panel below it. The first editor
  golden caught this twice — the toolbar (32px) pushed its
  buttons onto the viewport, and the outliner drew all 11 rows
  over the details panel. Fixes: the toolbar is 48px tall
  (a panel's content starts below its 24px title bar plus
  padding), the outliner draws only the rows that fit and
  shows "…and N more", the status label is right-aligned at
  the toolbar's right edge (a fixed x overlapped the Play
  label), and the viewport overlay text sits on a dark chip
  (grey on the light sky was unreadable). The default details
  height dropped 240 → 160 so the outliner shows more rows.
  Row hit-testing also bounds-checks the rows rect, so a click
  on the details panel can no longer select an outliner row
  that was never drawn there.
- **UI text is ASCII only.** The SDF atlas covers ASCII 32–126
  plus Latin-1, so em-dashes and ellipses in editor strings
  rendered as replacement squares; editor UI strings use "-"
  and "..." (comments may still use them).
- **Details and content browser are regions, not features.**
  Issue 11's scope lists the five-region layout, and the details
  panel and content browser exist as regions with read-only
  content (selected entity's components; the asset list). The
  editable details panel, asset grid, gizmos and undo are Issue
  12, and the toolbar's Play button is shown disabled with
  "Play — Issue 13" rather than faked. Delete deletes
  immediately (undo is Issue 12); the status bar says so.

## Evidence

- Full suite on the branch: see the PR body (baseline on main
  50e8fc9 was 214 tests, 1 failed — the SmokeTest, which passes
  alone on re-run and is a pre-existing log-file race, not an
  Issue 11 regression — 1 skipped).
- New tests: `UiContextTest`, `EditorLayoutTest`,
  `EditorCameraTest`, `EditorSelectionTest`,
  `OutlinerModelTest`, `EditorPickerTest`,
  `EditorSidecarTest` (unit); `UiRendererIntegrationTest`
  (integration); `EditorVisualTest` (visual golden
  `golden-editor-16x9.png`, plus point checks for the toolbar,
  outliner and viewport); `EditorAppTest` (smoke: `--editor`
  starts, draws, exits cleanly).

## What is not proven

- The editor has not been driven by a person yet: the worked
  example in Chapter 04 §4.8 (a first-time user building the
  Lantern Hall room in under 10 minutes) is a manual acceptance
  test for Tinu, not something the suite can run.
- On a high-DPI display the layout uses framebuffer pixels
  while GLFW reports the cursor in screen pixels; the two agree
  at scale 1 (this sandbox, CI) and diverge otherwise. A HiDPI
  scale factor is a follow-up.
- Zoom toward the cursor is perspective-only: in the
  orthographic view the wheel is a deliberate no-op (moving an
  orthographic camera along its axis changes nothing, and
  sliding the target would be a confusing pan). Orthographic
  zoom — changing the half-height — is a follow-up.

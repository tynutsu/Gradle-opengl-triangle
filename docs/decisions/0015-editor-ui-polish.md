# ADR 0015: editor UI polish — the 2026-12-07 review's fix list

- **Status:** Accepted (implemented on `feature/editor-ui-polish`, unmerged)
- **Date:** 2026-12-07
- **Context:** Tinu ran the editor, called the UI "horrible" and "not
  very tidy organised", and asked for an independent review. Three
  reviewers agreed; the synthesis is in
  `docs/pre-merge-review-findings/2026-12-07-editor-ui-review.md`
  (16 findings, prioritised fix list, items 1–10). This ADR records
  how the fixes were implemented, and where they deliberately differ
  from the review's literal wording.

## Decisions

### Text is measured, panels are clipped (fix items 1, 2, 9)

- `SdfFontAtlas.textWidth(String, float)` measures from the glyph
  advances already in the atlas; `UiRenderer.textWidth` exposes it
  and the editor injects it into `UiContext` as `TextMetrics`, so
  buttons, sliders, the overlay chip, tooltips and the status line
  are all sized from real advances. Until metrics are injected (the
  headless tests) the old `length * sizePx * 0.57` estimate applies.
- `UiDrawList` gains `Clip` / `ClipClear` / `Image` commands;
  `RenderBackend` gains `setScissor` / `clearScissor` (GL scissor
  in `DesktopGlBackend`, `UnsupportedOperationException` in
  `GlesBackend`, per its pattern). `UiRenderer` applies the scissor
  in both passes and only calls the backend when the rect changes.
  Every `UiContext.panel()` / `panelPlain()` clips its content, so
  an over-long label or row can no longer spill onto the panel
  below. Dropdown popups and tooltips are drawn after the panels
  close, so they are not clipped by them.
- The toolbar is a title-less plain panel: the 24 px title bar plus
  padding pushed the 24 px buttons 8 px out of the 48 px toolbar.
  Its buttons are measured with 6 px side padding, 2 px gaps and
  6 px separators — at 1024 px wide the fifteen controls end at
  x ≈ 992, inside the window. The status line only draws when it
  fits after the buttons; it always shows in the status bar.
- The SDF smoothing scale is `sizePx / 42` (clamped 0.25–1) via a
  new `uSmoothScale` uniform in `text.frag`; `SceneTextRenderer`
  sets it to 1.0, since world-space text renders near the baked
  size. The uniform must be set by every user of that shader — an
  unset uniform is 0, which would harden every edge.
- Ellipsis is ASCII `"..."`, never U+2026 (the atlas has no such
  glyph — it rendered as a tofu box). `UiContext.ellipsize` keeps
  the file extension: `triangle.scene.json` becomes
  `triangle.sc....json`.

### The viewport is legible (fix item 4)

- The triangle scene's material is `material:orange`, a new
  built-in (`Material.ORANGE`, albedo 1, 0.45, 0) — orange against
  dark blue is the highest contrast the palette offers.
- The editor overrides the procedural sky to a dark pair
  (`PbrRenderer.setSkyColours`, `EDITOR_SKY_ZENITH`
  0.10/0.13/0.19, `EDITOR_SKY_HORIZON` 0.16/0.20/0.28). The clear
  colour was **not** the fix: the sky shader covers the whole
  target after the clear, so changing `CLEAR_COLOUR` would have
  changed nothing. The game keeps the light sky.
- A ground grid (±10 m, 1 m segments, X red / Z blue) and an axis
  triad in the viewport's bottom-left corner are drawn while
  editing, both clipped to the viewport (Liang-Barsky in
  `EditorApp.clipLineToViewport`); the gizmo's lines are clipped
  the same way. The grid is drawn as segments because a whole
  line projected in one piece cannot be clipped.
- A scene with no saved editor camera is auto-framed on open
  (`autoFrameIfNoSavedCamera`): the union of its mesh bounds,
  focused at radius × 1.4 so the content fills ~30% of the
  viewport height. A scene with a saved camera is left exactly
  as its author left it. The default triangle scene has no
  sidecar, so it now opens framed instead of nearly invisible.

### Toolbar, browser, outliner, status bar (fix items 3, 5–8, 10)

- The Speed slider is 170 px with a measured label, a bordered
  track, a larger handle and a numeric readout (`1x`).
- Toolbar groups are File | Add | View | Edit | Gizmo | Snap |
  Play, separated by 1 px dividers. Gizmo modes are a segmented
  `toggleButton` group (highlighted active mode, no `[ ]`
  brackets — brackets changed the label width and shifted the
  buttons after it). Play is an accent button (`ACCENT_BG`
  0xFF2E7D5B). The window title is `Triangle Engine - <scene>`
  (`Config.DEFAULT_WINDOW_TITLE` is now `Triangle Engine`, not
  the `Joy Application Tester` harness name; `RenderBackend.
  Context.setTitle` retitles on scene open).
- The content browser draws real 128×128 thumbnails
  (`UiRenderer` blits them via a new `image.frag` + texture
  cache; a missing file draws the type colour instead and warns
  once). Cards are 180 px with a background and border, names
  ellipsized with full-name tooltips, search fields labelled
  with placeholders (`Search assets...`, `Search outliner...`).
  Reimport is disabled with nothing selected. The `...and N
  more` line only draws when it fits entirely in the grid.
- Outliner rows use drawn glyphs (triangle = mesh, diamond =
  light, square = camera/empty; filled dot = visible, slashed
  square = hidden) with type tooltips; the eye hit area is
  24 px. Empty panels say what to do instead of sitting blank.
- A 22 px status bar along the bottom carries the status message
  (left) and the entity count (right); "Ready" no longer sits
  stranded at the toolbar's top-right. Splitter bars have grips
  (three short lines) and a "Drag to resize" tooltip.

### Known limitations (not silently skipped)

- **Details overflow (ADR 0009, still open):** an expanded
  component section is taller than the 220 px details panel, so
  its bottom rows are now *clipped* instead of spilling over the
  browser below. The MeshRenderer section's Pick button is
  reachable by coordinate (the tests drive it that way) but not
  visible when the section is expanded. Real fix is scrolling,
  which belongs to Issue 17 (Phase 7 UI, GitHub #22), not here.
- **Status bar vs toolbar at 1024 px:** the toolbar status text
  is skipped when the buttons fill the toolbar; it is always in
  the status bar, so nothing is lost.
- **The `...and N more` line** is hidden at the default browser
  height, where it cannot fit; it appears when the browser is
  dragged taller.

## Verification

- Full suite green: `test` 603 tests (591 on main + 12 new), 0
  failures, 1 skipped (the pre-existing env-gated perf test);
  `testUnit` 506, `testIntegration` 85, `testVisual` 11,
  `testSmoke` 2.
- New tests: `EditorToolbarLayoutTest` (toolbar containment in
  both modes, no bracket labels, accent Play, status bar) and six
  `UiContextTest` additions (measurement, ellipsize, label fits,
  slider fits, disabled button).
- The editor goldens were regenerated with
  `./gradlew testVisual -DupdateGolden=true --tests
  "editor.EditorVisualTest"` and **inspected by eye** before
  committing — the old goldens baked in the broken layout
  (toolbar spill, black Speed slider, identical green cards).
- Existing interaction tests were re-based on the new geometry
  (status bar moved the middle row up 22 px; toolbar buttons
  moved to y = 8; cards are 180 px in steps of 188) — no test
  logic changed.

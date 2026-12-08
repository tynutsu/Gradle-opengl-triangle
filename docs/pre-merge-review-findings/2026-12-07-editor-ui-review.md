# Editor UI review — Tinu's screenshot, 2026-12-07

Three independent UI reviewers looked at Tinu's screenshot of the editor
(`docs/pre-merge-review-findings/2026-12-07-editor-screenshot.png`,
1920×1080, "Joy Application Tester - Editor", default triangle scene)
and at `docs/editor.md` plus the editor layout code (`EditorApp`,
`EditorLayout`, `ContentBrowserView`, `ui/minimal`). Each reviewed alone;
this file synthesises the three reports. All three agree Tinu is right:
the functionality is there, but the top of the screen has real layout
bugs, not just taste issues.

- **Reviewed commit:** `main` at `6f15fe78` (ADR 0014 recorded, PR #76)
- **Screenshot:** `docs/pre-merge-review-findings/2026-12-07-editor-screenshot.png`
  (Tinu's own screenshot, sent 2026-12-07 16:21)
- **Verdict:** the five-region skeleton is sound and the scene renders —
  the work is a layout-and-typography pass, not a redesign. Do not delete
  an item when it is fixed — mark it done with the date and the PR/commit
  that addressed it.

## Status

| # | Finding | Status |
|---|---------|--------|
| 1 | Toolbar buttons spill 8 px below the toolbar and collide with the overlay chip — Critical | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 2 | The Speed slider is unreadable (black rectangle, label "Spee") — Critical/Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 3 | Nothing is measured or clipped, so labels overflow or are cut mid-word — Critical | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 4 | Both search fields are unlabelled black rectangles — Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 5 | Toolbar is 15 identical buttons in one flat run, no grouping, no real active state — Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 6 | Outliner row is cryptic: "[M] o Triangle" — Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 7 | The viewport looks empty — the triangle is nearly invisible (RGB delta 9, 4, 1) — Major/Critical | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 8 | Content-browser cards are identical flat green squares, no thumbnails — Major/Minor | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 9 | Right column and browser are mostly empty dark void, no empty states — Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 10 | Splitters are undiscoverable; status text is stranded — Minor | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 11 | Typography: one size, one weight, low contrast — Minor | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 12 | Three competing titles repeat the same information — Minor | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 13 | "Reimport" looks enabled when it can do nothing — Minor | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 14 | Text is blurry / smudged everywhere (SDF smoothing not scaled to rendered size) — Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 15 | The truncation character renders as a missing-glyph box (U+2026 not in the SDF atlas) — Major | Addressed — PR #77, merged 2026-12-08 (55b0b94) |
| 16 | The overlay chip duplicates the toolbar and shows noise ("1 entities", empty Undo/Redo dashes) — Minor | Addressed — PR #77, merged 2026-12-08 (55b0b94) |

## Verdict in one line

The five-region skeleton is sound and the scene renders — the work is a
layout-and-typography pass (measurement, clipping, grouping, empty
states), not a redesign. The single biggest structural fact, found
independently by two reviewers: **ui-minimal has no text measurement and
no clipping anywhere** (no `glScissor` in `UiRenderer`, no `measureText`
anywhere in `src/main/java`), so every width is a hard-coded guess and
every over-long label overflows silently.

## Findings all three reviewers agreed on

### 1. Toolbar buttons spill 8 px below the toolbar and collide with the overlay chip — Critical, 3/3
Every toolbar button (Save, + Cube, + Sphere, + Light, + Empty, Persp,
Speed slider, Undo, Redo, [Move], Rotate, Scale, Snap 0.5m, Play,
Controls) hangs ~8 px over the light viewport, and the black overlay
chip ("Triangle - 1 entities" / "Perspective | Move | Undo: - Redo: -")
starts immediately underneath, its top edge slicing across the buttons.
Root cause, same in all three reports: `EditorLayout.TOOLBAR_HEIGHT = 48`,
but `UiContext.panel()` puts toolbar content at y = 24 (title bar) + 8
(padding) = 32, plus a 24 px button row = 56. The `EditorLayout` comment
says 48 was already a fix for this exact bug on a 32 px toolbar — the
fix was incomplete.
Fix: either set `TOOLBAR_HEIGHT = 56–64`, or drop the panel title bar
from the toolbar and draw buttons directly in the toolbar rect with
8–12 px padding (one reviewer: 40 px toolbar, 28 px buttons, vertically
centred). Then give the overlay chip at least 8 px clearance below the
toolbar and size it from measured text width, not the hardcoded 430 px.
Add a regression test: no toolbar widget rect may extend past
`regions.toolbar().bottom()`.

### 2. The Speed slider is unreadable — Critical/Major, 3/3
A solid black rectangle with no visible track, fill or value; the label
reads "Spee" with the "d" sliced in half by the track (one reviewer
measured: "Speed" at 14 px needs ~42 px, the slot gives it 40 px via
`labelWidth = min(width * 0.4, 120)`). At default speed the fill is
~0–5 px wide, so only the near-black track (`0xFF1E2026`) shows.
Fix: widen the slot to ~170–220 px, measure the label with real font
metrics, draw the track after the label with a gap, give the track a
visible border and larger handle, and show the numeric value
("Speed 1.0×"). Alternative: a `− 1.0× +` stepper.

### 3. Nothing is measured or clipped, so labels overflow or are cut mid-word — Critical, 3/3
Content-browser cards read "three-triangles.s…" and "triangle.scene.js…"
(truncated mid-extension, so the two files are barely distinguishable);
"Snap 0.5m" fills its button edge-to-edge; "Ready" sits flush against
the right window edge; the code itself admits long status messages "run
off the right edge rather than over the buttons". Widths are guessed at
`length * 8` per character, card names cut with `substring(0, 17) + "…"`.
Fix: add `SdfFontAtlas.textWidth(text, sizePx)` (advances already exist
in the atlas), size every button as measured width + 16 px padding,
ellipsize to measured width with the extension preserved
(`triangle.scene….json` or two-line name + extension), add a scissor
rect per panel in `UiRenderer`, and reserve a fixed status area
(max ~40% of toolbar width, ellipsised) — or move status to a dedicated
bottom status bar.

### 4. Both search fields are unlabelled black rectangles — Major, 3/3
The outliner search field (empty black bar under "Outliner") and the
browser search box (far right, ~200 px, separated from "Reimport" by
~1,300 px of dead space) have no label, placeholder, border or icon.
Fix: add placeholder rendering to `textField` (dim text when empty:
"Search…" / "Search assets…", ASCII only per the atlas limitation),
a 1 px border, and put the browser search immediately right of
"Reimport" instead of flung to the far edge.

### 5. Toolbar is 15 identical buttons in one flat run, no grouping, no real active state — Major, 3/3
Same grey, same 24 px height, 6 px gaps, no separators or group labels.
"Play" looks identical to "Snap 0.5m". Active state is only "[ ]"
brackets in the label ("[Move]" vs "Rotate", "[Controls]"), which also
changes label width, so toggling a mode shifts the buttons after it;
"Persp" gives no indication it is a toggle at all.
Fix: group with separators and 12–16 px inter-group gaps — File (Save)
| Add (+ Cube/Sphere/Light/Empty) | View (Persp/Ortho, Speed) |
History (Undo/Redo) | Gizmo (Move/Rotate/Scale, Snap) | Play/Controls —
with fixed-width buttons, a segmented Move/Rotate/Scale control with a
highlighted background for the active mode, an accent fill for Play,
and "Perspective" in full (or icon + tooltip). Never encode state in
brackets.

### 6. Outliner row is cryptic: "[M] o Triangle" — Major, 3/3
"[M]" is a text type tag, "o" is a lowercase letter standing in for a
visibility eye. Nothing explains the codes; a new user cannot tell what
they mean, whether the eye is on, or how to hide the entity.
Fix: replace text tokens with drawn shapes (a small filled
triangle/circle for type, a real eye glyph or checkbox-style dot for
visibility), widen the eye hit-area to at least 24 px, add tooltips
("Mesh", "Visible — click to hide"), and verify the selected-row
background fill is actually reachable.

### 7. The viewport looks empty — the triangle is nearly invisible — Major/Critical, 3/3
A small pale blue-white triangle (~150 px tall) in the middle of a
near-white viewport, no grid, ground plane, axes or framing. One
reviewer measured it: triangle pixels RGB (211, 220, 225) against
background (220, 224, 226) — a difference of 9, 4, 1. At a glance the
viewport looks blank, as if the scene failed to load.
Fix: give the default scene a saturated material (not near-white) and
darken the viewport clear colour to a mid/dark grey matching the dark
UI (or a sky gradient), draw a ground grid + RGB axis triad, and
auto-frame the scene on open (equivalent of F) so the triangle fills
~30% of the viewport height. Also verify the triangle is truly centred
in the *visible* viewport, not just the fullscreen render (`editor.md`
admits the scene renders fullscreen and panels merely crop it — ADR 0008).

### 8. Content-browser cards are identical flat green squares — Major/Minor, 3/3
Both scene cards are the same solid 36×36 bright-green square
(`#4CAF50`) with no image, no card background or border, and the
truncated name floating on the panel background. `ContentBrowserView`
documents that ui-minimal "cannot blit an image yet" even though
128×128 thumbnails are generated in `assets/.thumbnails/`.
Fix: teach `UiRenderer` to blit a texture quad so cards show the real
thumbnails; until then, draw a card background + border and vary the
tile by type with a type label *on* the tile. Widen cards to ~180 px
so names fit. Also separate the folder column from the breadcrumb
("assets" stacked directly above "scenes" currently reads as one
wrapped breadcrumb) and disable/grey "Reimport" when nothing is
selected (with tooltip "Select an asset first").

### 9. Right column and browser are mostly empty dark void — Major, 3/3
The outliner (~600 px tall) holds one row; Details shows only
"Nothing selected"; the browser is 140 px tall with one row of two
cards. Roughly 80% of the side panels is blank.
Fix: add useful empty states — outliner hint ("1 entity — click to
select"), details hint ("Click an entity in the viewport or Outliner
to edit its Transform", or show scene-level properties when nothing is
selected). One reviewer dissents on shrinking the column: the empty
space itself is fine once the panels have content — don't shrink it
just to hide it.

### 10. Splitters are undiscoverable; status text is stranded — Minor, 3/3
The 8 px splitter bars (`0xFF3A3F4A` on `0xFF2A2D34`) are barely
distinguishable from panel backgrounds, with no grip or hover feedback.
"Ready" floats alone at the extreme top-right in dim grey, vertically
offset from the buttons.
Fix: draw a centred grip (three dots or a short line) on each splitter,
lighten on hover, change the cursor to a resize cursor over it; move
status to a dedicated status bar at the very bottom of the window (or
keep it top-right in full `TEXT` colour, not `TEXT_DIM`), and truncate
status text to the available width.

### 11. Typography: one size, one weight, low contrast — Minor, 3/3
Panel titles, button labels, overlay text and status are all the same
14 px DejaVu Sans, same weight; the only smaller text is the 11–12 px
card type ("scene") in dim grey, which is the least legible. Button
labels are left-aligned with 8 px padding so they hug the left edge.
Fix: introduce three text styles (title 13–14 px semibold/bright, body
13–14 px, caption 11–12 px with adequate contrast — raise `TEXT_DIM`
from `0xFFAAAAAA` on dark, or use it only for larger text / true
hints), centre button labels, and apply the styles consistently.

### 12. Three competing titles repeat the same information — Minor, 3/3
OS title bar "Joy Application Tester - Editor", toolbar panel title
"Editor - Triangle", overlay "Triangle - 1 entities". "Joy Application
Tester" is a test-harness leftover (`Config.DEFAULT_WINDOW_TITLE`),
not the product name, and the toolbar title consumes the 24 px title
bar that causes finding 1.
Fix: one title — window title to app + scene
("Triangle Engine — Editor — Triangle.scene.json", with `*` when
dirty), drop the "Editor - …" panel title from the toolbar entirely,
and keep the scene name + entity count only in the viewport overlay.

### 13. "Reimport" looks enabled when it can do nothing — Minor, 3/3
It renders as a normal active button with nothing selected; clicking it
only writes "Select an asset to reimport" to the far-away status text.
Fix: render it dimmed/disabled (and skip its click) when
`browserSelected == null`; same treatment for any other action that
needs a selection.

## Findings from a single reviewer (not contradicted by the others)

### 14. Text is blurry / smudged everywhere — Major, reviewer 1 only
All 14 px text looks fuzzy, with a pale halo/double-stroke around each
glyph; thin glyphs ("|", ":", "o") almost disappear. Probable cause:
the SDF atlas is baked at 42 px (`SdfFontAtlas.FONT_SIZE = 42`,
`DISTANCE_RANGE = 8`) and downscaled to 14 px, and the `text.frag`
smoothstep range is evidently not scaled to the rendered size.
Fix: scale the SDF smoothing width by `sizePx / 42` in the text
shader (or bake a second atlas nearer the UI size), raise the minimum
UI text size to 13–14 px, and verify at 100% zoom against a
screenshot — do not trust the golden, which passed with this rendering.

### 15. The truncation character renders as a missing-glyph box — Major, reviewer 3 only
The browser shows "three-triangles.s▯" and "triangle.scene.js▯": the
U+2026 "…" is not in the SDF atlas (the `UiContext.tooltip()` comment
says so), so it renders as a hollow tofu box. Names at 12 px
(~130 px wide) also spill past their 150 px cards.
Fix: replace "…" with ASCII "..." in `ContentBrowserView.drawCard()`
and `EditorApp.truncate()`; truncate to the *measured* pixel width of
the slot (card width − 42 px tile − padding), not a fixed 18
characters; add the full filename as a hover tooltip.

### 16. The overlay chip duplicates the toolbar and shows noise — Minor, reviewer 3 only (reviewer 2 agrees in substance)
"Triangle - 1 entities" (note: "1 entities", not "1 entity") and
"Perspective | Move | Undo: - Redo: -" — mode and gizmo repeat the
toolbar's Persp/[Move] buttons, and with an empty undo stack it
displays literal dashes. Reviewer 2 would delete the overlay or move
it to the bottom-left and show only non-default state; reviewer 3
would keep only what the toolbar doesn't already say (scene name +
entity count), fix the plural, hide the Undo/Redo segment when both
stacks are empty, and auto-size the chip to its text.
Fix: as reviewer 3 says, plus the repositioning from finding 1.

## What looks right (all three agree)

- The five-region structure is recognisable and in the right places:
  toolbar top, browser bottom, Outliner top-right, Details bottom-right,
  viewport centre. The skeleton is sound.
- The dark panel theme is consistent across Outliner, Details and
  browser; panel title bars are uniform.
- Buttons are labelled in plain words ("Save", "+ Cube", "Play") rather
  than mystery icons, and a "Ready" status is present.
- The scene renders, centred and undistorted, and the Outliner and
  browser show real data — this is a layout/typography problem, not a
  missing-feature problem.
- The outliner row pattern (type tag + visibility + name) is a sound
  design; only its glyphs need replacing. The Details panel correctly
  shows "Nothing selected" rather than stale data.

## Process notes (reviewers 2 and 3)

- `EditorVisualTest` only asserts pixel colours at a few points and a
  golden-image mismatch fraction — it cannot catch any of the above,
  which is presumably how the toolbar spill shipped. A layout test
  asserting "all toolbar buttons lie inside the toolbar rect" and "no
  label overflows its button" would have caught findings 1–3.
- The golden (`golden-editor-16x9.png`) currently bakes in findings
  1–4 — regenerate it *after* these fixes and review the image by eye
  before committing, or the test will keep certifying the broken layout.

## Prioritised fix list (synthesis of the three top-5 lists)

1. **Contain the toolbar and move the overlay** (finding 1): toolbar
   height/geometry fixed, no widget past `toolbar.bottom()`; overlay
   repositioned with 8 px clearance and auto-sized width. Removes the
   most obviously broken thing in the screenshot.
2. **Add text measurement + per-panel clipping** (findings 3, 15):
   `textWidth()` from the atlas, buttons sized from measured text,
   scissor rects in `UiRenderer`, ASCII "..." instead of the missing
   "…" glyph, extensions preserved when ellipsizing.
3. **Make the Speed slider legible** (finding 2): ~170–220 px wide,
   measured label, visible track border and handle, numeric readout
   ("Speed 1.0×").
4. **Make the viewport legible** (finding 7): saturated triangle
   material, darker viewport background, ground grid + axis triad,
   auto-frame on open so the triangle fills ~30% of viewport height.
5. **Group the toolbar and give toggles a real active state**
   (finding 5): separators, segmented Move/Rotate/Scale, accent Play,
   fixed widths, no bracket labels.
6. **Fix the content browser** (findings 4, 8): real thumbnails (or
   type-differentiated tiles), card backgrounds/borders, full names,
   labelled search boxes with placeholders — in the browser and the
   outliner.
7. **Fix the outliner glyphs and add empty states** (findings 6, 9):
   real eye/type icons, tooltips, hints in empty panels.
8. **Status bar, splitter grips, title naming** (findings 10, 12):
   dedicated bottom status bar, visible splitter grips with hover,
   one product title.
9. **Typography scale + SDF sharpness** (findings 11, 14): three text
   styles, centred button labels, smoothing scaled by rendered size.
10. **Disable Reimport with nothing selected** (finding 13).

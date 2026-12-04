# ADR 0007 — Rendering 2A: PBR renderer against RenderBackend

Status: accepted (Issue 08, GitHub #13). Implemented on branch
`feature/issue-08-rendering-2a` from `main` 6be60cf.

## Context

Issue 08 is the first real renderer: a camera, primitives with
normals and UVs, PBR materials, sRGB-correct textures, opaque
then sorted transparency, and minimal profiler instrumentation.
Spike 03 (ADR 0006) proved the `RenderBackend` interface on a
separate branch that was never merged to main, per spike rules —
so Issue 08 had to bring the interface into its feature branch
without merging the spike branch. Lighting, shadows and
image-based lighting are Issue 09; post-processing, sprites and
text are Issue 10. This ADR records the decisions Issue 08
made inside its own scope.

## Decision

- **The spike commit was cherry-picked, not merged.** The
  spike branch `spike/issue-03-renderbackend` (commit `8ae7e8c`)
  was cherry-picked onto the Issue 08 branch as `49383e0`
  (clean, no conflicts), so the branch contains the interface,
  both backends, the dialect and the spike tests, and the spike
  branch itself stays unmerged — main still does not contain
  `RenderBackend` until this issue merges. A merge of the spike
  branch would have mixed spike history into a feature branch
  and broken the one-branch-per-issue rule.
- **The renderer is written against `RenderBackend` only**
  (`renderEngine.PbrRenderer`). It never calls a GL function.
  The interface grew the methods the renderer needs: uniform
  setters (`setInt`, `setFloat`, `setVec3`), `bindTexture`,
  `setDepthTest`, `setDepthMask`, `setBlending`,
  `setFramebufferSrgb`, and `framebufferWidth` /
  `framebufferHeight` on the context. `clear()` now clears depth
  as well as colour. `GlesBackend` throws for every new method,
  as for the old ones — it is still not a working backend.
- **One fixed directional light** (a warm sun) plus a dim
  ambient fill, as constants on `PbrRenderer`. The light exists
  so the PBR maths has something to light with; it is not a
  lighting system, and Issue 09 replaces it. The constants are
  in one place so the calibration scene's expected pixels are
  reproducible.
- **Missing assets render magenta, never crash, never skip.**
  An unknown mesh id renders as a magenta cube; an unknown
  material renders magenta; an unknown texture renders as a
  magenta checkerboard (64×64, generated in code). Each logs a
  WARN once per id, naming the entity, at load time
  (`PbrRenderer.preload`) — so a typo reports once, up front,
  instead of once per frame.
- **The clear colour is specified in sRGB.** Verified against
  Mesa llvmpipe: `GL_FRAMEBUFFER_SRGB` converts fragment output
  but *not* clear values, so a linear clear colour comes back
  unconverted. The clear colour is therefore the sRGB colour the
  screen shows. The window must also be created sRGB-capable
  (`GLFW_SRGB_CAPABLE`), or the framebuffer conversion is a
  no-op and the picture comes out dark.
- **The normal matrix is the upper 3×3 of the model matrix.**
  Exact for the uniform scales the reference scenes use; a
  non-uniformly scaled mesh gets slightly wrong normals until
  the inverse-transpose normal matrix uniform arrives (Issue
  09). Documented in `pbr.vert`, not hidden.
- **The legacy renderer stays, renamed.** `Renderer` (white
  triangle, `#version 150 core`) is kept only for its golden
  visual test; its shaders are renamed `triangle-legacy.vert` /
  `.frag` so the names say what they are. `Main` no longer uses
  it: the window and context come from `DesktopGlBackend`
  (OpenGL 3.3 core), and the smoke test polls
  `Main.isDisplayCreated()` instead of
  `RenderManager.isDisplayCreated()`.
- **Wetness is a material field; weather raises it.**
  `Material.wetness` is the material's own wetness; the
  renderer's `weatherWetness` (Chapter 21's input) raises every
  material's effective wetness to at least the weather's. A
  puddle material stays wet on a dry day; rain makes everything
  at least as wet as the rain.
- **The profiler is minimal on purpose.** `FrameProfiler`
  keeps the last 60 frames and reports rolling averages for the
  frame and for the `opaque` / `transparent` passes. No CI
  gating, no GPU timers — those arrive with the profiler UI
  (Issue 17).

## What was verified, with evidence

Run in this sandbox (Mesa llvmpipe under `xvfb-run`, Gradle
9.9.3, JDK 21, 2026-12-04), on branch
`feature/issue-08-rendering-2a` from `main` 6be60cf:

- Full suite: **179 tests, 0 failures** (153 unit, 19
  integration, 1 smoke, 6 visual; baseline 109 on `main` + 70
  new), and a fresh-clone check passes 179/179 (see below).
- The reference scene (`assets/scenes/reference-pbr.scene.json`)
  renders at 16:9, 4:3 and 1:1 and matches golden images
  (`golden-reference-pbr-*.png`), inspected visually: sky,
  checkerboard ground, five calibration spheres (metallic 0 → 1),
  red cube, steel cylinder, emissive lantern, translucent glass
  pane. Point checks cover sky, ground, centre sphere, red cube,
  lantern, and the glass blend.
- The sRGB round-trip test renders a known sRGB-128 grey through
  the whole pipeline — texture decode, BRDF lighting,
  framebuffer encode — and matches the same maths computed in
  Java to ±5 per channel. The glass-blend test computes the
  expected blended pixel the same way, to ±6.
- The missing-mesh / missing-material / missing-texture rules
  are each verified by a rendered-pixel test, not just by a
  log assertion.
- The PBR shader pair prepares for both dialects (desktop
  `#version 330 core`, GLES `#version 300 es` + precision
  lines) at the source level, as the spike did. The ES pair has
  still not been compiled on a real ES compiler — Issue 36's
  acceptance test, unchanged.

## What was not proven

- **Hot reload's GPU swap was verified at the cache level
  only.** `invalidateTexture` drops the cached handle and the
  next frame re-uploads from disk (integration test), and
  `MaterialLibrary.reload` re-reads a changed file (unit test).
  A literal viewport update while the app runs — edit a texture
  in an editor and watch the scene change — was not observed
  in this sandbox, because it needs a running app and a human
  watching it. The wiring is in `Main` (`wireHotReload`); the
  visual confirmation is a manual check on Tinu's machine.
- **The ES pair was not compiled on a real ES compiler or
  device.** Same limitation as ADR 0006; Issue 36 owns it.
- **Non-uniform scale normals are approximate** (see above);
  the error is bounded by the scale ratio and only affects
  meshes scaled non-uniformly, which the reference scenes do
  not do.

## Consequences

- Issue 09 (Rendering 2B: lights, shadows, IBL) is unblocked,
  as are Issues 14, 16, 17, 18, 20, 21, 23, 28, 30, 32, 34, 36
  and 40 (Issue 22 was already unblocked by Issue 07).
- The engine now requires OpenGL 3.3 core. The README and
  `docs/architecture.md` say so; the legacy triangle is 3.2-era
  and is kept only for its golden test.
- `Main`'s vsync config value is logged but not honoured: the
  backend hardcodes `glfwSwapInterval(1)`. A vsync toggle on
  the backend context is a small follow-up, not part of Issue
  08.

## Alternatives rejected

- **Merging the spike branch into the feature branch:** would
  have mixed spike history into a feature branch and broken the
  one-branch-per-issue rule. Rejected: cherry-pick the one
  commit, keep the spike branch unmerged.
- **Re-applying the ADR 0006 design from scratch:** the spike
  commit applied cleanly, so re-typing the interface would only
  have introduced transcription errors. Rejected.
- **Keeping the legacy `Renderer` in `Main` and adding PBR
  beside it:** two renderers in the app, two shader programs,
  and the scene drawn twice or not at all depending on a flag.
  Rejected: Main uses the PBR renderer; the legacy renderer
  exists only for its golden test.
- **A second `glClearColor` conversion for the sky:** the
  driver does not convert clear values, so passing a linear
  clear colour and hoping is wrong; passing an sRGB clear colour
  is correct and is what the code does. Rejected as a
  non-solution.

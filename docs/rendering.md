# Rendering — Phase 2A

The renderer (Chapter 03 §3.2–§3.4, §3.7), as implemented in
Phase 2A (Issue 08). `renderEngine.PbrRenderer` draws a scene
through its main camera with PBR materials. It is written
against the `core.render.RenderBackend` interface only — it never
touches GLFW or GL calls directly — so the same renderer drives
the desktop backend and, later, the GLES backend (§3.1a, ADR
0006).

## One frame, in order

1. **Camera.** `scene.CameraSystem.resolve(scene, aspect)`
   finds the main camera (or the first camera, or the documented
   default camera when the scene has none). The aspect ratio
   comes from the framebuffer size, never the window size — on a
   high-DPI display the two differ.
2. **Clear and state.** Colour and depth are cleared, depth
   testing is enabled, and the sRGB framebuffer conversion is
   enabled (`GL_FRAMEBUFFER_SRGB`).
3. **Opaque pass.** Every visible entity whose material is
   opaque, in scene order. Depth testing decides what is visible;
   submission order does not matter.
4. **Transparent pass.** Every visible entity whose material is
   transparent (alpha below 1), sorted back to front by squared
   distance from the camera, with blending on
   (`SRC_ALPHA, ONE_MINUS_SRC_ALPHA`) and depth writes off — so a
   transparent surface never hides what is behind it.

The program is compiled lazily on the first frame, from the
shader bodies `src/main/resources/shaders/pbr.vert` /
`pbr.frag` (no `#version` line — the backend prepends its own).
Attribute locations are fixed by `constants.AttributeList`:
0 = position, 1 = normal, 2 = UV.

## Camera

`scene.Camera` holds the projection only; the position and
orientation come from the entity's `Transform`. Perspective
(vertical fov, default 60°) and orthographic (half-height,
default 5 m) are both supported; an isometric view is an
orthographic camera at a fixed angle. `near` must be greater
than 0 — a non-positive near is clamped to the default (0.1 m)
with a WARN at load time. The camera looks down its entity's
local −Z axis. The scene format for cameras is in
`docs/scene-format.md`.

## Primitives

Every primitive fits inside a unit cube centred on the origin —
a sphere is 1 metre across, a cube is 1 metre on a side — so a
scene scales them with the entity's `Transform`. All carry
normals and UVs (a mesh without normals cannot be lit, and one
without UVs cannot be textured) and cached axis-aligned bounds.

| Mesh id | Shape |
|---|---|
| `primitive:triangle` | Triangle in the XY plane, facing +Z |
| `primitive:quad` | Quad in the XY plane, facing +Z, 1 m on a side |
| `primitive:cube` | Cube, 1 m on a side, 24 vertices (4 per face) |
| `primitive:plane` | Plane in the XZ plane, facing +Y, 1 m on a side (1 segment by default) |
| `primitive:sphere` | Sphere, radius 0.5, 32 segments × 16 rings by default |
| `primitive:cylinder` | Cylinder, radius 0.5, height 1, axis Y, with flat caps, 32 segments by default |

A mesh id that is not a built-in primitive is a load-time WARN
(once per id, naming the entity) and the entity renders as a
**magenta cube** — never skipped, never a crash. `MeshCache`
resolves ids to GPU meshes and caches the handles; `Mesh`
(`renderEngine`) is the data and the factories. Real mesh
import (glTF) arrives with Issue 22.

## Materials and textures

The material format is documented in `docs/materials.md`. The
renderer resolves materials through `MaterialLibrary` and
textures through the backend: a texture file is loaded by
`TextureLoader` (PNG/JPEG, flipped vertically — image files
store row 0 at the top, OpenGL expects row 0 at the bottom),
uploaded as `SRGB8_ALPHA8` with mipmaps and up to 8× anisotropy,
and cached by asset id. A texture that cannot be read uploads
the **magenta checkerboard** instead (64×64, 8×8 cells of
magenta and black, generated in code), with a WARN once per id.
A changed texture file is re-uploaded by hot reload
(`PbrRenderer.invalidateTexture`); a changed material file is
re-read (`MaterialLibrary.reload`).

## Colour spaces (§3.7)

The engine works in linear space everywhere. Albedo colours in
material files are sRGB and are decoded to linear when the
material is parsed (`renderEngine.Srgb`); albedo textures are
uploaded as `SRGB8_ALPHA8`, so the sampler decodes them in
hardware — the shader must **not** decode the sample again.
The shader outputs linear colour and the framebuffer encodes it
to sRGB (`GL_FRAMEBUFFER_SRGB`, enabled by the renderer). The
window must be created sRGB-capable
(`GLFW_SRGB_CAPABLE`) for that conversion to happen at all —
without the hint the enable is a no-op and the picture comes
out dark.

One exception, verified against Mesa llvmpipe: `glClearColor`
values are **not** converted by the framebuffer, only fragment
output is. The clear colour (`PbrRenderer.CLEAR_COLOUR`) is
therefore specified in sRGB — the colour the screen shows —
not in linear. The sRGB round-trip test
(`PbrRendererIntegrationTest.srgbRoundTripThroughTextureLightingAndFramebuffer`)
renders a known sRGB grey through the whole pipeline — texture
decode, BRDF lighting, framebuffer encode — and compares the
pixel against the same maths computed in Java.

## Lighting (Issue 08 scope)

One fixed directional light — a warm sun from above and slightly
behind the camera — plus a dim ambient fill, so the PBR maths
has something to light with. The direction, colour and intensity
are constants on `PbrRenderer` (`LIGHT_DIRECTION`,
`LIGHT_COLOUR`, `LIGHT_INTENSITY`), chosen to match the
calibration scene. Real lights, shadows and image-based lighting
are Issue 09; this renderer must not grow them. The normal
matrix is the upper 3×3 of the model matrix, which is exact for
the uniform scales the reference scenes use; non-uniformly
scaled meshes get slightly wrong normals until the
inverse-transpose normal matrix uniform arrives (Issue 09).

## Profiler (Chapter 17 §17.2a)

`renderEngine.FrameProfiler` records each frame's time and each
named system's time within it (`opaque`, `transparent`), keeping
the last 60 frames (one second at 60 fps) and reporting the
rolling average. Deliberately minimal: no CI gating, no GPU
timers — those arrive with the profiler UI (Issue 17). Main logs
the averages at shutdown. `FrameProfiler.snapshot()` is the
frame-time graph's data; `averages()` is the per-system table.

## The calibration scene (§3.8)

`assets/scenes/reference-pbr.scene.json` is the scene the
renderer is verified against: a checkerboard ground plane, five
spheres with metallic 0 → 1 at roughness 0.5, a red plastic
cube, a steel cylinder, an emissive lantern orb, and a
transparent glass pane in front of the middle sphere. The
visual test (`ReferenceSceneVisualTest`) renders it at 16:9,
4:3 and 1:1, checks points (sky, ground, centre sphere, red
cube, lantern, glass blend) and compares against golden images
(`src/test/resources/renderEngine/golden-reference-pbr-*.png`).

## What is still legacy

The Phase 0–1 `Renderer` (white triangle, `#version 150 core`,
shaders `triangle-legacy.vert` / `triangle-legacy.frag`) is kept
only for its golden visual test, and is deleted with the legacy
triangle when the PBR renderer covers every scene (Issue 09).
`Main` no longer uses it: the window and GL context come from
the `DesktopGlBackend` (OpenGL 3.3 core), and rendering is
`PbrRenderer`. `RenderManager` remains for the legacy path.

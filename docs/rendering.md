# Rendering — Phase 2C

The renderer (Chapter 03 §3.2–§3.4, §3.7), as implemented in
Phases 2A–2C (Issues 08–10). `renderEngine.PbrRenderer` draws a scene
through its main camera with PBR materials, scene lights, shadows,
fog, sprites, SDF text and a procedural sky. The scene renders into
an HDR color target and a final presentation pass applies the selected
post effects. It is written
against the `core.render.RenderBackend` interface only — it never
touches GLFW or GL calls directly — so the same renderer drives
the desktop backend and, later, the GLES backend (§3.1a, ADR
0006).

## One frame, in order

1. **Camera and draw lists.** `scene.CameraSystem.resolve(scene, aspect)`
   finds the main camera (or the first camera, or the documented
   default camera when the scene has none). The aspect ratio
   comes from the framebuffer size, never the window size — on a
   high-DPI display the two differ. Mesh bounds are tested against
   the camera frustum; opaque items are sorted front-to-back.
2. **Shadows.** Scene lights are validated against the light
   budget and directional/spot shadow maps are rendered.
3. **HDR clear and sky.** The renderer binds a linear `RGBA16F`
   target, clears colour and depth, disables framebuffer sRGB
   conversion, then draws the procedural gradient sky and directional
   sun.
4. **Opaque pass.** Visible opaque entities render with depth
   testing and back-face culling.
5. **Transparent pass.** Every visible entity whose material is
   transparent (alpha below 1), sorted back to front by squared
   distance from the camera, with blending on
   (`SRC_ALPHA, ONE_MINUS_SRC_ALPHA`) and depth writes off — so a
   transparent surface never hides what is behind it. Transparent
   items are also frustum-culled.
6. **Sprites and text.** Visible `SpriteRenderer` quads and
   `TextRenderer` glyph meshes draw unlit, alpha blended, with depth
   writes disabled. Each pass sorts by layer and then back-to-front.
7. **Presentation.** Multisampled color is resolved when MSAA is
   selected. The fullscreen pass applies optional 3×3 threshold bloom,
   optional vignette, optional FXAA, exposure and ACES-style tone
   mapping, then enables `GL_FRAMEBUFFER_SRGB` for display output.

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

## Post-processing and colour spaces (§3.7)

The scene is rendered in linear space to an `RGBA16F` target.
`PostProcessingSettings.DEFAULT` uses exposure 1, bloom off,
vignette off, FXAA on and MSAA off. Bloom, vignette and FXAA can be
toggled independently; FXAA and MSAA are alternatives and cannot be
enabled together. MSAA uses a multisampled HDR target and resolves to
a single-sample texture before the presentation pass.

Albedo colours in
material files are sRGB and are decoded to linear when the
material is parsed (`renderEngine.Srgb`); albedo textures are
uploaded as `SRGB8_ALPHA8`, so the sampler decodes them in
hardware — the shader must **not** decode the sample again.
The PBR shader outputs linear colour to the HDR target. The
presentation shader applies exposure, optional effects and
ACES-style tone mapping, then the window framebuffer encodes its
linear output to sRGB (`GL_FRAMEBUFFER_SRGB`, enabled for that pass
only). The window must be created sRGB-capable
(`GLFW_SRGB_CAPABLE`) for that conversion to happen at all —
without the hint the enable is a no-op and the picture comes
out dark.

The HDR target clear is in linear space and is covered by the
procedural sky before geometry is drawn. The sRGB round-trip test
(`PbrRendererIntegrationTest.srgbRoundTripThroughTextureLightingAndFramebuffer`)
renders a known sRGB grey through the whole pipeline — texture
decode, BRDF lighting, framebuffer encode — and compares the
pixel against the same maths computed in Java.

## Sprites and SDF text

`SpriteRenderer` references a texture by its path relative to the
assets root, specifies `pixelsPerUnit`, and can be fixed in the
entity's local XY plane or billboard toward the camera. The renderer
derives quad dimensions from the image size and `pixelsPerUnit`; the
scene transform supplies placement and scale.

`TextRenderer` places a string on the entity's local XY plane. Its
`worldHeight` sets the line height in world units, `colour` is linear
RGB, and `billboard`, `visible` and `layer` have the same purpose as
on sprites. Text uses the bundled `/fonts/dejavu/DejaVuSans.ttf` to build a
signed-distance atlas for printable ASCII, Latin-1, Latin Extended-A,
and Romanian comma-below letters (`Ș`, `ș`, `Ț`, `ț`). Unknown glyphs
warn once and render as a replacement square. Newlines and tabs are
supported; complex-script shaping is outside this renderer. The
bundled font license notice is
`src/main/resources/fonts/dejavu/DejaVu-Font-License.txt`.
The other DejaVu TTF faces and variants are bundled in the same folder
for future use; the current renderer loads only regular DejaVu Sans.

The golden test renders `Școala înțeleaptă` through the desktop
backend at 512×288 and compares the result with
`golden-sdf-romanian.png`. Regenerate deliberately with:

```powershell
.\gradlew.bat testVisual --tests renderEngine.SdfTextVisualTest -DupdateGolden=true
```

Inspect the generated image before committing it. The optional
hardware benchmark renders the reference scene at 1920×1080 with
bloom, vignette and 4× MSAA (FXAA off), warms up first, and checks
the 60-FPS target. Run it on a machine with a desktop GL context:

```powershell
$env:RUN_RENDERER_PERFORMANCE_TEST = 'true'
.\gradlew.bat testIntegration --tests renderEngine.PbrRendererPerformanceTest
Remove-Item Env:RUN_RENDERER_PERFORMANCE_TEST
```

The latest local run measured 1767.0 FPS over 6000 frames on an
NVIDIA GeForce RTX 3090 with driver 581.80. This is a hardware-specific
baseline, not a portable performance guarantee.

## Lighting, shadows and environment (Issue 09)

`Light` is an entity component with directional, point and spot
types. Its linear-RGB colour, intensity, range and cone angles are
scene data; direction follows the entity transform's local −Z axis,
and position comes from its world transform. Point/spot attenuation
uses a smooth range fade and shaped `1 / (1 + distance²)` falloff.
Scenes support at most 16 lights, one shadowed directional light
and four shadowed spot lights. Point-light shadows are explicitly
unsupported in Phase 2. Invalid light values, unsupported point
shadows and over-budget scenes fail scene loading.

Directional shadow projections fit the active camera frustum and
snap their XY centre to shadow texels. Spot lights use perspective
shadow maps. Both use depth maps, 3×3 PCF, polygon offset and a
normal bias. The renderer currently gathers opaque geometry as
shadow casters; transparent materials do not cast shadows.

The dedicated review scene
([shadow-review.scene.json](../assets/scenes/shadow-review.scene.json))
contains a sphere-ground contact, a thin pole and a rotating cube.
Run `gradlew.bat testVisual --tests
renderEngine.ShadowArtifactsVisualTest` to capture the shadowed
scene at 0°, 30° and 60°, an unshadowed comparison and a pixel-diff
image. The PNGs are written under `build/test-screenshots/`; the
test checks that the frames differ but does not replace the required
human artifact review and sign-off for Issue 14.

The optional top-level scene `fog` object configures exponential
height fog (`density`, `heightFalloff`, `baseHeight` and linear-RGB
`colour`). The sky is a fullscreen procedural gradient with a sun
disc driven by the first directional light.

Image-based lighting currently uses a CPU-generated
cosine-convolved irradiance lookup for diffuse ambient lighting.
Environment specular is intentionally omitted: prefiltered specular
and its split-sum BRDF LUT are deferred to Phase 13. Direct-light
specular remains enabled.

Spatial irradiance probes store nine RGB spherical-harmonic
coefficients per probe and are blended by world-space distance for
each fragment. Probe influence fades smoothly to the existing global
irradiance, which remains the fallback outside probe coverage. Scenes
support up to eight probes, each placed on an entity with a
`Transform`, keeping the shader within the minimum fragment-uniform
budget.
Author probe locations in a scene, then bake to a separate output:

```powershell
.\gradlew.bat bakeIrradiance "-Pscene=assets\scenes\spatial-probes-source.scene.json" "-Poutput=assets\scenes\spatial-probes.scene.json"
.\gradlew.bat run --args="assets\scenes\spatial-probes.scene.json"
```

The deterministic CPU bake treats every visible opaque built-in mesh
at its current world transform as static and excludes transparent
meshes. It evaluates emissive response, direct directional/point/spot
lighting with ray-tested occlusion, and the procedural sky, then
projects the result into nine diffuse SH coefficients using a fixed
128-ray Fibonacci sphere. Sky lighting on surfaces uses a fixed
32-sample cosine hemisphere. Textured materials are sampled once at
each triangle's UV centroid; this is intentionally a coarse texture
approximation. Imported meshes are not yet supported and cause the
baker to report an error rather than silently omit geometry. This is
a deterministic one-bounce approximation, not real-time GI: changes
to static geometry, materials, lights, environment or probe placement
require rebaking, and probes do not update dynamically. The
inverse-transpose normal matrix handles non-uniform model scaling.
Opaque meshes are
frustum-culled and sorted front-to-back; transparent meshes are
sorted back-to-front.

The shadow maps, sky and lookup textures are owned by
`renderEngine.SceneLighting`. Desktop OpenGL implements these
operations; GLES still reports unsupported rendering operations
until its backend implementation phase.

## Profiler (Chapter 17 §17.2a)

`renderEngine.FrameProfiler` records each frame's time and each
named system's time within it (`shadows`, `sky`, `opaque`,
`transparent`, `sprites`, `text`, `post`), keeping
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
transparent glass pane in front of the middle sphere. It has a
point light at the lantern and a shadowed directional sun. The
visual test (`ReferenceSceneVisualTest`) renders it at 16:9,
4:3 and 1:1, checks points (sky, ground, centre sphere, red
cube, lantern, glass blend) and compares against golden images
(`src/test/resources/renderEngine/golden-reference-pbr-*.png`).

## What is still legacy

The Phase 0–1 `Renderer` (white triangle, `#version 150 core`,
shaders `triangle-legacy.vert` / `triangle-legacy.frag`) is kept
only for its golden visual test; its removal is tracked separately
from the Phase 2B lighting work.
`Main` no longer uses it: the window and GL context come from
the `DesktopGlBackend` (OpenGL 3.3 core), and rendering is
`PbrRenderer`. `RenderManager` remains for the legacy path.

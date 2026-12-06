# Architecture

The module map, kept in sync with the code. The full map is in the
plan (`docs/ENGINE_PLAN.md`, Chapter 00 §0.4 and Chapter 24 §24.1);
this file is the short version for the code as it stands today.

Dependency rule: **lower modules never import upper modules.**
`core` imports nothing engine-specific. `renderEngine` never imports
`editor`. A dependency that points the wrong way is a design bug,
caught in review, not a style preference.

## Packages today

| Package | Contents | May depend on |
|---|---|---|
| `core` | Config, JSON loading, logging setup (via SLF4J) — the foundations every phase uses | Nothing engine-specific; only JDK + Jackson + SLF4J |
| `core.render` | `RenderBackend` interface (context, shader compilation, texture upload, draw submission), `GlslDialect` (`#version 330 core` vs `#version 300 es` + precision lines), `DesktopGlBackend` (GLFW + OpenGL 3.3 core), `GlesBackend` (dialect-correct, GL calls unimplemented until Issue 36) | `core` (logging only) + JDK + LWJGL |
| `applicationMain` | `Main`: entry point, game-loop orchestration, startup/shutdown | `core`, `scene`, `renderEngine`, `loader` |
| `scene` | `Entity`, `Component`, `Scene`, `System`, `SystemScheduler`, `TransformSystem`, components (`Transform`, `Name`, `MeshRenderer`, `SpriteRenderer`, `TextRenderer`, `Parent`, `Camera`, `Light`), scene-level `Fog`, `CameraSystem`, `SceneSerializer`, `Vec3`, `Mat4` | `core` (logging only) + JDK + Jackson |
| `renderEngine` | `PbrRenderer` (PBR, HDR post-processing, sprites, SDF text, lighting, shadows, fog, sky, IBL, culling, profiler), `SceneLighting`, `SceneSpriteRenderer`, `SceneTextRenderer`, `SdfFontAtlas`, `PostProcessor`, `ShadowCamera`, `Frustum`, `IrradianceMap`, `Mesh`, `MeshCache`, `Material`, `MaterialLibrary`, `TextureLoader`, `Srgb`, `Brdf`, `FrameProfiler`, `UiRenderer` (draws a `ui.minimal` draw list: quads + SDF text); legacy: `RenderManager` (window/context), `Renderer`, `Model`, `ShaderManager`, `ShaderProgram`, `PrimitiveMeshes` | `core`, `loader`, `scene` (the PBR renderer reads the scene; the legacy `Renderer` does not), `ui.minimal` (the draw list only — `ui.minimal` itself depends on nothing) |
| `ui.minimal` | `UiContext` (button, slider, label, panel, text field — immediate-mode, pure logic), `UiInput`, `UiRect`, `UiDrawList` | Nothing (JDK only) |
| `editor` | `EditorApp` (`--editor` entry point and loop), `EditorCamera` (orbit/pan/zoom-to-cursor, fly, focus), `EditorLayout` (five regions + splitters), `EditorSelection`, `OutlinerModel` (tree, search, reparent), `EditorPicker` (ray vs world bounds), `GlfwInputPoller`, `InputSnapshot`, `DetailsPanel` (per-component editing), `ContentBrowserModel` + `ContentBrowserView` (grid, Reimport, drag-to-viewport, pick mode), `Gizmo` (W/E/R, axis-constrained, snap), `EditorCommand` + `UndoStack` (100 deep) + commands (set property, create/delete, reparent, add/remove component, multi-move, composite), `AutosaveManager` (`.autosave/`, 5 min), `ThumbnailCache` (`assets/.thumbnails/`), `PlayMode` (in-memory snapshot, game camera, pause) | `core`, `scene`, `renderEngine`, `assets`, `ui.minimal` |
| `loader` | `Loader` (VAOs/VBOs), `GpuResourceTracker` | `core` |
| `assets` | `AssetDatabase`, `AssetWatcher`, `HotReloadService`, importers (`TextureImporter`, `AudioImporter`), `AssetRecord`, `AssetId`, `AssetType` | `core` (logging only) + JDK + Jackson |
| `constants` | `AttributeList` (vertex attribute indices) | `core` |

The legacy `Renderer` does not import `scene`: it draws a
`Model` with a matrix it is given, and knows nothing about
entities. The PBR renderer (`PbrRenderer`) does import `scene`
— it resolves the camera, the entities and their materials
itself, which is its job (Chapter 03 §3.2). `scene` does not
import `renderEngine`: the scene holds asset ids, and the
renderer resolves them. That one-way direction is the rule;
the table above is the current map.

Packages not yet created — one per system, created in its phase:
`audio`, `input`, `physics`, `animation`,
`scripting`, `ui`, `persistence`, `platform`.

## What exists today (Phase 3a)

The editor shell (Issue 11, `docs/editor.md`, ADR 0008):
`--editor` opens the same application as a level editor —
five regions, an orbit camera, picking, multi-select, an
outliner with search and reparent, and Save. It is built on
`ui.minimal` (button, slider, label, panel, text field —
pure logic, drawn by `renderEngine.UiRenderer` from a draw
list) and renders the scene through the same `PbrRenderer` as
the game, through the editor's own camera.

## What exists today (Phase 3b)

The editor's editing layer (Issue 12, `docs/editor.md`, ADR
0009): an editable details panel (per-component sections,
drag-to-scrub numbers, colour/asset pickers, pick mode), a
content browser grid (folders, search, thumbnails,
Reimport, double-click to open a scene, drag-to-viewport
placement), gizmos (W/E/R, axis-constrained, Ctrl snap),
and an undo stack where every mutation is a command (100
deep, one entry per drag), with a dirty flag, a save prompt
and a 5-minute autosave to `.autosave/`.

## What exists today (Phase 3c)

Play mode (Issue 13, `docs/editor.md`, ADR 0010):
`editor.PlayMode` snapshots the scene in memory at Play and
restores it byte-identically at Stop, into the live scene
object (`Scene.copyFrom`) so selection and undo survive. The
viewport renders through the game camera (the scene's main
camera, or its `PlayerStart` marker when there is none);
Pause freezes `dt` at zero. While playing, editing input is
gated and the Outliner/Details show a "Playing - Stop to
edit" banner. Every toolbar button has a tooltip
(`UiContext.tooltip`), shown in a chip at the bottom of the
viewport. Play is a preview: the camera is fixed and there is
no physics, audio, scripting or walking yet.

## What exists today (Phase 2C)

A PBR renderer, not just a triangle. `Main` loads the config,
loads the asset database (`assets/.assetdb.json`, rebuilt by
scanning when it is missing), starts hot reload when
`engine.hotReload` is on, creates a GLFW window through the
`DesktopGlBackend` (OpenGL 3.3 core), loads a scene file
(default `assets/scenes/triangle.scene.json`, or a scene path
given as the first argument), pre-loads the meshes, materials,
textures and text glyph meshes the scene uses, and loops
scheduler → render → swap buffers until the window is asked to
close. Shutdown releases renderer programs, meshes, textures,
render targets and font resources before closing the window.
The renderer draws the scene through its main camera with PBR
materials (metallic-roughness, Cook-Torrance GGX), sRGB-correct
textures, scene-driven directional/point/spot lights,
directional and spot shadows, exponential height fog, a
procedural sky, global and spatial diffuse irradiance, BRDF
lookup lighting, frustum culling, sorted opaque/transparent
passes, fixed or camera-facing sprites, and SDF text. The scene
renders to an RGBA16F target and is presented through exposure,
ACES-style tone mapping, optional bloom/vignette, and FXAA or
MSAA. Prefiltered specular environment maps remain deferred to
Phase 13. The full pipeline is documented in
`docs/rendering.md`, the material format in `docs/materials.md`,
and the scene format (including `Camera`, `Light`,
`IrradianceProbe`, sprites, text and fog) in
`docs/scene-format.md`.
The reference scene is `assets/scenes/reference-pbr.scene.json`.
The legacy white triangle still exists — `Renderer` with
`#version 150 core` shaders, now named `triangle-legacy` — kept
only for its golden visual test. There is no audio,
no input mapping, no settings screen, no physics, no animation,
no scripting, no save system and no packaging.

## RenderBackend (spike Issue 03, ADR 0006)

The renderer will be written against `core.render.RenderBackend`,
not against LWJGL directly: context, shader, texture, mesh, state
and shadow-map operations are exposed through the interface, and
no code outside a backend implementation may call an OpenGL
function.
Shader bodies are written once, in the shared subset of GLSL 330
core and GLSL ES 3.00, with no `#version` line — the backend
prepends its own header, and `GlslDialect.prepare()` rejects a
body that breaks the subset. `DesktopGlBackend` (GLFW + OpenGL
3.3 core) is real and proven: the spike shader pair compiles and
links through it on a 3.3 core context. `GlesBackend` is
dialect-correct but its GL-calling methods throw until Issue 36
implements them on a real Android device — the ES pair has not
been compiled on a real ES compiler in this sandbox. The
interface is now wired in by Issues 08–09: `PbrRenderer` calls GL
only through it. The legacy `Renderer`, `ShaderProgram` and
`Loader` still call GL directly — they are the legacy triangle
path, kept only for its golden test (ADR 0007).

## Verified baseline (Phase 0, from `build.gradle`)

- Java 21, Gradle 9.9.3, LWJGL 3.4.1 (BOM), JUnit 5.11.4.
- LWJGL modules actually on the classpath: `lwjgl`, `lwjgl-glfw`,
  `lwjgl-opengl`, each with natives for Windows, Linux and macOS.
  The plan's Chapter 00 also names `lwjgl-openal` and `lwjgl-stb`;
  neither is a dependency yet — OpenAL arrives with Phase 4
  (audio), STB with the texture work. The list in `build.gradle`
  is the source of truth.
- JSON: Jackson Databind 2.18.2 (ADR 0002). Logging: SLF4J 2.0.17
  + Logback 1.5.18 (ADR 0001).
- Shaders live as files in `src/main/resources/shaders/`, never
  hardcoded in Java. `ShaderManager` (in `renderEngine`) owns
  shader program lifecycle.

## Naming conventions (binding)

Packages are lower-case single words. Classes are `PascalCase`
nouns (objects) or verb-nouns (`ShaderManager`, `Loader`). Methods
are `camelCase` verbs. Constants are `UPPER_SNAKE_CASE`. Test
classes are `<Class>Test` in the same package under `src/test`.
Resources are lower-case hyphenated
(`golden-triangle-16x9.png`). A class over ~400 lines is a smell —
split it. A method over ~40 lines is a smell — extract it.

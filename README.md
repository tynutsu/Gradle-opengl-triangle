# Gradle OpenGL Triangle

A Java 21 / LWJGL 3.4.1 OpenGL 3.3 engine in the making, grown
from a single triangle. It opens a window, loads a scene file,
and draws the scene with a PBR renderer — camera, primitives,
metallic-roughness materials, sRGB-correct textures, opaque
then sorted transparency — and exits cleanly. The legacy white
triangle (OpenGL 3.2, `#version 150 core`) is still there, kept
only for its golden test. Every later system (editor, audio,
physics) is built on top of this, in phases, without breaking
it. The full plan is in `docs/ENGINE_PLAN.md` and the
step-by-step action plan in `docs/ACTION_PLAN.md`.

Verified starting point: `main` at
`3f8d1b5efa89e64fae8e29e41b6fddcb1026900d` (30 November 2026).
Phase 0 (foundations) was built on branch
`feature/issue-05-phase-0-foundations` from that commit. Phase 1
(Scene & ECS) was built on branch `feature/issue-06-scene-ecs`
from `main` at `e1a4cc8d` (the Issue 05 merge). Phase 11a
(Asset DB) was built on branch `feature/issue-07-asset-db` from
`main` at `5b2dafe1` (the Issue 06 merge). Phase 2A (Rendering)
was built on branch `feature/issue-08-rendering-2a` from `main`
at `6be60cfb` (the Issue 07 merge), with the RenderBackend
interface from spike Issue 03 cherry-picked in (ADR 0006).

## Prerequisites

- **Java 21.** Check with `java -version` — it must report 21.
  Any JDK 21 works; CI uses Temurin 21.
- **Gradle wrapper.** No system Gradle is required: use `./gradlew`
  (Windows: `gradlew.bat`). The wrapper downloads Gradle 9.9.3
  on first use.
- **A GPU/driver supporting OpenGL 3.3.** The app requests an
  OpenGL 3.3 core-profile context with `#version 330 core`
  shaders (the renderer needs 3.3; the legacy triangle's
  `#version 150 core` shaders are kept only for its golden
  test).
- **Linux / Windows / macOS.** The build includes LWJGL natives
  for all three. On headless Linux, tests need a virtual display
  — see [Running the tests](#running-the-tests).

## Build and run

```sh
./gradlew run
./gradlew run --args="assets/scenes/three-triangles.scene.json"
./gradlew run --args="assets/scenes/reference-pbr.scene.json"
```

A window titled "Joy Application Tester" opens (1280×720 by
default). The default scene shows a white triangle on a blue
background; the reference PBR scene shows a checkerboard ground,
five calibration spheres (metallic 0 → 1), a red plastic cube, a
steel cylinder, an emissive lantern and a glass pane, lit by a
fixed directional light. Close the window to exit. The run is
logged to the console and to `logs/engine.log` — startup (Java
and LWJGL versions, window size, OpenGL version/vendor/renderer,
shader compile results) and shutdown (frames rendered, elapsed
time, profiler averages, leaked GPU resources, which must be
zero).

What is drawn comes from a scene file, not from code:
`./gradlew run` loads `assets/scenes/triangle.scene.json`; pass
a scene path as the first argument to load another one. The
format is documented in `docs/scene-format.md`; the renderer in
`docs/rendering.md`, the materials in `docs/materials.md`.

Window size, title, vsync and log level come from
`config/engine.json` (shipped defaults) and can be overridden in
`config/user-settings.json`, which is generated on first run. A
corrupt settings file falls back to defaults with a warning, it
never crashes the start.

## Running the tests

```sh
./gradlew test              # every layer
./gradlew testUnit          # fast layer only, while editing
./gradlew testIntegration   # needs a display (see below)
./gradlew testSmoke         # needs a display
./gradlew testVisual        # needs a display
```

On headless Linux, prefix with `xvfb-run -a`, e.g.
`xvfb-run -a ./gradlew test` — that is what CI does. The tests
are organised in layers (unit / integration / smoke / visual),
documented in `docs/testing.md`, including the golden-image
discipline for the visual tests. Expected output: all tests pass;
the unit layer finishes in under 5 seconds.

## Project layout

```text
.
├── build.gradle                 # Java 21, LWJGL BOM 3.4.1, test layers
├── settings.gradle
├── config/
│   ├── engine.json              # shipped defaults (window, vsync, log level)
│   └── user-settings.json       # generated on first run, git-ignored
├── assets/
│   ├── .assetdb.json            # generated asset database, git-ignored
│   ├── materials/               # .material.json files (PBR, see docs/materials.md)
│   ├── textures/                # texture PNGs
│   └── scenes/
│       ├── triangle.scene.json      # default scene: one triangle
│       ├── three-triangles.scene.json # three triangles, three scales
│       └── reference-pbr.scene.json # Phase 2A reference scene
├── docs/
│   ├── ENGINE_PLAN.md           # the game-engine plan (Draft 2)
│   ├── ACTION_PLAN.md           # the 49 issues, in order
│   ├── architecture.md          # module map, kept in sync
│   ├── testing.md               # test layers, golden images
│   ├── lifecycle.md             # creation/destruction order, leak tracker
│   ├── reference-hardware.md    # machines the triangle is verified on
│   ├── scene-format.md          # .scene.json format and rules
│   ├── rendering.md             # PBR renderer, camera, primitives, sRGB
│   ├── materials.md             # .material.json format and rules
│   ├── assets.md                # asset database, importers, hot reload
│   └── decisions/               # ADRs 0001–0007, 0010
├── src/main/java/
│   ├── applicationMain/         # Main: entry point and game loop
│   ├── constants/               # AttributeList (vertex attribute indices)
│   ├── assets/                  # AssetDatabase, AssetWatcher,
│   │                           # HotReloadService, texture/audio importers
│   ├── core/                    # Config, JSON loading
│   │   └── render/              # RenderBackend, DesktopGlBackend,
│   │                           # GlesBackend, GlslDialect (ADR 0006)
│   ├── loader/                  # Loader (VAOs/VBOs), GpuResourceTracker
│   ├── renderEngine/            # PbrRenderer, Mesh, MeshCache,
│   │                           # Material, MaterialLibrary, TextureLoader,
│   │                           # Srgb, Brdf, FrameProfiler; legacy:
│   │                           # RenderManager, Renderer, Model,
│   │                           # ShaderManager, ShaderProgram,
│   │                           # PrimitiveMeshes
│   └── scene/                   # Entity, Scene, System, SystemScheduler,
│                                # TransformSystem, components (incl. Camera),
│                                # CameraSystem, SceneSerializer, Vec3, Mat4
├── src/main/resources/
│   ├── logback.xml              # console + rotating file logging
│   └── shaders/                 # pbr.vert, pbr.frag (#version 330 core);
│                                # triangle-legacy.vert/.frag (#version 150)
├── src/test/java/               # tests, mirroring src/main, tagged by layer
└── src/test/resources/renderEngine/
    ├── golden-triangle-16x9.png # 512×288
    ├── golden-triangle-4x3.png  # 512×384
    ├── golden-triangle-1x1.png  # 256×256
    ├── golden-three-triangles-16x9.png # 512×288
    ├── golden-reference-pbr-16x9.png # 512×288
    ├── golden-reference-pbr-4x3.png  # 512×384
    └── golden-reference-pbr-1x1.png  # 256×256
```

## Versions

| Component | Version |
|---|---|
| Java | 21 |
| Gradle | 9.9.3 (via wrapper) |
| LWJGL | 3.4.1 (BOM; modules `lwjgl`, `lwjgl-glfw`, `lwjgl-opengl`) |
| OpenGL context | 3.3 core, GLSL `#version 330 core` (legacy triangle: 3.2, `#version 150 core`) |
| GLFW | via LWJGL 3.4.1 |
| SLF4J / Logback | 2.0.17 / 1.5.18 |
| Jackson Databind | 2.18.2 |
| JUnit | 5.11.4 (Jupiter) |

No line of this README contradicts `build.gradle`: if a version
changes, change it in both places (and in `docs/architecture.md`).

## Contributing a phase

Work on a feature branch named `feature/<phase>-<short-name>`
(one branch per issue), opened as a pull request to `main`.
Keep the triangle green: `./gradlew test` must pass, the golden
tests must pass within their documented tolerance, and the
application must start, show its frame and exit cleanly. Add a
test with every behaviour change, in the right layer
(`docs/testing.md`). Record decisions that later phases will need
in `docs/decisions/` as an ADR. Do not add a game feature in a
foundations change, and do not "clean up while you're here" —
Phase 0's temptation is every phase's temptation.

## Roadmap

The plan (`docs/ENGINE_PLAN.md`) turns this triangle into a full
game engine in phases: scene/ECS (Phase 1), rendering (Phase 2),
editor (Phase 3), audio, input and video settings (Phases 4–6),
UI (Phase 7), physics and particles (Phase 8), animation and
rigging (Phase 9), scripting and NPC/AI (Phase 10), assets
(Phase 11), save/localisation (Phase 12), profiling and CI
(Phase 13), publishing to Windows, Android and (as a decision)
iOS (Phase 14), with modelling, weather, terrain and vegetation
as stretch chapters after Windows ships. The work is tracked in
the GitHub Project "Game Engine — Gradle-opengl-triangle" with
one issue per plan item.
